package com.ecosnap.app.ai

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import com.ecosnap.app.domain.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.round

@Singleton
class WasteClassifierEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val imagePreprocessor: ImagePreprocessor,
    private val labelLoader: LabelLoader
) {
    companion object {
        private const val TAG = "WasteClassifierEngine"
        const val MODEL_ASSET_PATH = "models/waste_classifier.tflite"
        const val EXPECTED_CLASSES = 8
        const val MIN_CONFIDENCE_THRESHOLD = 0.30f
    }

    private val mutex = Mutex()
    private var interpreter: Interpreter? = null

    suspend fun classifyUri(uri: Uri): DetectionResponse = withContext(Dispatchers.Default) {
        val totalStart = SystemClock.elapsedRealtime()
        val preprocessStart = SystemClock.elapsedRealtime()
        val (inputBuffer, dims) = imagePreprocessor.preprocessUri(uri)
        val preprocessingMs = SystemClock.elapsedRealtime() - preprocessStart

        val rawOutput = mutex.withLock {
            val interp = getOrLoadInterpreter()
            val inferStart = SystemClock.elapsedRealtime()
            val output = Array(1) { FloatArray(EXPECTED_CLASSES) }
            interp.run(inputBuffer, output)
            val inferenceMs = SystemClock.elapsedRealtime() - inferStart
            output[0] to inferenceMs
        }

        val probabilities = rawOutput.first
        val inferenceMs = rawOutput.second
        val labels = labelLoader.getLabels()
        val detected = postProcessProbabilities(probabilities, labels)
        val totalMs = SystemClock.elapsedRealtime() - totalStart

        DetectionResponse(
            result = detected,
            metadata = InferenceMetadata(
                inferenceTimeMs = inferenceMs,
                preprocessingTimeMs = preprocessingMs,
                totalLatencyMs = totalMs,
                modelVersion = "v1.0.0-litert",
                imageWidth = dims.first,
                imageHeight = dims.second,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    /**
     * Pure post-processing method matching TypeScript inferenceEngine + detectionService logic:
     * - Validates 8 finite probability classes
     * - Maps raw model labels (e.g. "E-waste", "Cardboard", "Battery") to WasteCategory
     * - Applies MIN_CONFIDENCE_THRESHOLD (0.30f) -> UNKNOWN fallback if low confidence
     */
    fun postProcessProbabilities(
        probabilities: FloatArray,
        labels: List<String> = LabelLoader.DEFAULT_LABELS
    ): DetectedWaste {
        require(probabilities.size == EXPECTED_CLASSES) {
            "Expected $EXPECTED_CLASSES output probabilities, got ${probabilities.size}"
        }
        probabilities.forEach { v ->
            require(v.isFinite()) { "Model output contains non-finite value: $v" }
        }

        val sortedTop3 = probabilities
            .mapIndexed { idx, prob ->
                val rawLabel = labels.getOrElse(idx) { "Unknown" }
                val cat = WasteCategory.fromModelLabel(rawLabel)
                val pct = round(prob * 1000f) / 10f
                PredictionResult(
                    category = cat,
                    rawLabel = rawLabel,
                    confidence = prob,
                    confidencePercent = pct
                )
            }
            .sortedByDescending { it.confidence }
            .take(3)

        val top = sortedTop3.first()
        val primaryCategory = if (top.category == WasteCategory.UNKNOWN || top.confidence < MIN_CONFIDENCE_THRESHOLD) {
            WasteCategory.UNKNOWN
        } else {
            top.category
        }

        return DetectedWaste(
            primaryCategory = primaryCategory,
            confidence = top.confidence,
            confidencePercent = top.confidencePercent,
            topPredictions = sortedTop3
        )
    }

    private fun getOrLoadInterpreter(): Interpreter {
        interpreter?.let { return it }
        val buffer = loadModelBuffer(MODEL_ASSET_PATH)
        val options = Interpreter.Options().apply {
            setNumThreads(4)
        }
        val created = Interpreter(buffer, options)
        interpreter = created
        Log.i(TAG, "Loaded TFLite model from $MODEL_ASSET_PATH")
        return created
    }

    private fun loadModelBuffer(assetPath: String): MappedByteBuffer {
        val fd = context.assets.openFd(assetPath)
        FileInputStream(fd.fileDescriptor).use { fis ->
            val channel = fis.channel
            return channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        }
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }
}
