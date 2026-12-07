package com.ecosnap.app

import android.content.Context
import com.ecosnap.app.ai.ImagePreprocessor
import com.ecosnap.app.ai.LabelLoader
import com.ecosnap.app.ai.WasteClassifierEngine
import com.ecosnap.app.domain.model.WasteCategory
import io.mockk.mockk
import org.junit.Assert.*
import org.junit.Test

class WasteCategoryAndAiPipelineTest {

    private val mockContext = mockk<Context>(relaxed = true)
    private val preprocessor = ImagePreprocessor(mockContext)
    private val labelLoader = LabelLoader(mockContext)
    private val engine = WasteClassifierEngine(mockContext, preprocessor, labelLoader)

    @Test
    fun `maps all 8 model labels accurately including E-waste with hyphen and Cardboard`() {
        assertEquals(WasteCategory.PLASTIC, WasteCategory.fromModelLabel("Plastic"))
        assertEquals(WasteCategory.PAPER, WasteCategory.fromModelLabel("Paper"))
        assertEquals(WasteCategory.GLASS, WasteCategory.fromModelLabel("Glass"))
        assertEquals(WasteCategory.METAL, WasteCategory.fromModelLabel("Metal"))
        assertEquals(WasteCategory.PAPER, WasteCategory.fromModelLabel("Cardboard"))
        assertEquals(WasteCategory.ORGANIC, WasteCategory.fromModelLabel("Organic"))
        assertEquals(WasteCategory.E_WASTE, WasteCategory.fromModelLabel("Battery"))
        assertEquals(WasteCategory.E_WASTE, WasteCategory.fromModelLabel("E-waste"))
        assertEquals(WasteCategory.E_WASTE, WasteCategory.fromModelLabel("e_waste"))
        assertEquals(WasteCategory.UNKNOWN, WasteCategory.fromModelLabel("SomethingRandom"))
    }

    @Test
    fun `argbPixelsToRgbNormalizedFloatBuffer preserves RGB ordering and normalizes to 0_1 once`() {
        val totalPixels = ImagePreprocessor.INPUT_WIDTH * ImagePreprocessor.INPUT_HEIGHT
        val pixels = IntArray(totalPixels) { 0xFFFF8000.toInt() } // R=255, G=128, B=0

        val buffer = preprocessor.argbPixelsToRgbNormalizedFloatBuffer(pixels)
        assertEquals(totalPixels * 3 * 4, buffer.capacity())

        val r = buffer.getFloat(0)
        val g = buffer.getFloat(4)
        val b = buffer.getFloat(8)

        assertEquals(1.0f, r, 0.0001f)
        assertEquals(128f / 255.0f, g, 0.0001f)
        assertEquals(0.0f, b, 0.0001f)
    }

    @Test
    fun `postProcessProbabilities returns top 3 sorted and maps E-waste accurately`() {
        // Indices: 0=Plastic, 1=Paper, 2=Glass, 3=Metal, 4=Cardboard, 5=Organic, 6=Battery, 7=E-waste
        val probs = floatArrayOf(0.05f, 0.02f, 0.01f, 0.08f, 0.02f, 0.01f, 0.11f, 0.70f)
        val detected = engine.postProcessProbabilities(probs, LabelLoader.DEFAULT_LABELS)

        assertEquals(WasteCategory.E_WASTE, detected.primaryCategory)
        assertEquals(70.0f, detected.confidencePercent, 0.05f)
        assertEquals(3, detected.topPredictions.size)
        assertEquals("E-waste", detected.topPredictions[0].rawLabel)
        assertEquals("Battery", detected.topPredictions[1].rawLabel)
        assertEquals("Metal", detected.topPredictions[2].rawLabel)
    }

    @Test
    fun `postProcessProbabilities marks category UNKNOWN when below 0_30 threshold`() {
        val lowConfidenceProbs = floatArrayOf(0.25f, 0.20f, 0.15f, 0.10f, 0.10f, 0.10f, 0.05f, 0.05f)
        val detected = engine.postProcessProbabilities(lowConfidenceProbs, LabelLoader.DEFAULT_LABELS)

        assertEquals(WasteCategory.UNKNOWN, detected.primaryCategory)
        assertEquals(25.0f, detected.confidencePercent, 0.05f)
        assertEquals(WasteCategory.PLASTIC, detected.topPredictions[0].category)
    }
}
