package com.ecosnap.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImagePreprocessor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val INPUT_WIDTH = 224
        const val INPUT_HEIGHT = 224
        const val CHANNELS = 3
        const val FLOAT_BYTE_SIZE = 4
    }

    /**
     * Loads an image URI cleanly, normalizes EXIF orientation, resizes to 224x224,
     * preserves RGB order, and normalizes pixel values to [0.0f, 1.0f] WITHOUT double scaling.
     */
    fun preprocessUri(uri: Uri): Pair<ByteBuffer, Pair<Int, Int>> {
        val original = decodeBitmapWithExif(uri)
            ?: throw IllegalArgumentException("Unable to decode image at $uri")
        val origWidth = original.width
        val origHeight = original.height
        val resized = if (origWidth == INPUT_WIDTH && origHeight == INPUT_HEIGHT) {
            original
        } else {
            Bitmap.createScaledBitmap(original, INPUT_WIDTH, INPUT_HEIGHT, true)
        }
        val buffer = bitmapToFloat32RgbBuffer(resized)
        if (resized !== original) resized.recycle()
        original.recycle()
        return buffer to (origWidth to origHeight)
    }

    fun preprocessBitmap(bitmap: Bitmap): ByteBuffer {
        val resized = if (bitmap.width == INPUT_WIDTH && bitmap.height == INPUT_HEIGHT) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, INPUT_WIDTH, INPUT_HEIGHT, true)
        }
        val buffer = bitmapToFloat32RgbBuffer(resized)
        if (resized !== bitmap) resized.recycle()
        return buffer
    }

    /**
     * Pure pixel array -> RGB [0.0f, 1.0f] Float32 buffer helper (unit-testable without Bitmap native calls).
     */
    fun argbPixelsToRgbNormalizedFloatBuffer(argbPixels: IntArray): ByteBuffer {
        require(argbPixels.size == INPUT_WIDTH * INPUT_HEIGHT) {
            "Expected ${INPUT_WIDTH * INPUT_HEIGHT} pixels, got ${argbPixels.size}"
        }
        val buffer = ByteBuffer.allocateDirect(
            1 * INPUT_WIDTH * INPUT_HEIGHT * CHANNELS * FLOAT_BYTE_SIZE
        ).order(ByteOrder.nativeOrder())

        for (pixel in argbPixels) {
            val r = ((pixel shr 16) and 0xFF) / 255.0f
            val g = ((pixel shr 8) and 0xFF) / 255.0f
            val b = (pixel and 0xFF) / 255.0f
            buffer.putFloat(r)
            buffer.putFloat(g)
            buffer.putFloat(b)
        }
        buffer.rewind()
        return buffer
    }

    private fun bitmapToFloat32RgbBuffer(bitmap: Bitmap): ByteBuffer {
        val pixels = IntArray(INPUT_WIDTH * INPUT_HEIGHT)
        bitmap.getPixels(pixels, 0, INPUT_WIDTH, 0, 0, INPUT_WIDTH, INPUT_HEIGHT)
        return argbPixelsToRgbNormalizedFloatBuffer(pixels)
    }

    private fun decodeBitmapWithExif(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val rotationDegrees = try {
            val stream = if (uri.scheme == "file" || uri.scheme == null) {
                File(uri.path ?: uri.toString()).inputStream()
            } else {
                resolver.openInputStream(uri)
            }
            stream?.use { input ->
                val exif = ExifInterface(input)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }

        // First bounds pass to prevent OOM on large camera captures
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openUriStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 1024) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = openUriStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            ?: return null

        if (rotationDegrees == 0f) return decoded
        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    private fun openUriStream(uri: Uri) =
        if (uri.scheme == "file" || uri.scheme == null) {
            val file = File(uri.path ?: uri.toString())
            if (file.exists()) file.inputStream() else null
        } else {
            context.contentResolver.openInputStream(uri)
        }
}
