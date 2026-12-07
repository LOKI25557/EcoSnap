package com.ecosnap.app.camera

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

data class BarcodeScanOutcome(
    val formatLabel: String,
    val rawValue: String
)

@Singleton
class BarcodeScannerHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scanner by lazy {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    suspend fun scanFromUri(uri: Uri): BarcodeScanOutcome? {
        return runCatching {
            val image = InputImage.fromFilePath(context, uri)
            val barcodes = scanner.process(image).await()
            val first = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() } ?: return@runCatching null
            BarcodeScanOutcome(
                formatLabel = formatName(first.format),
                rawValue = first.rawValue.orEmpty()
            )
        }.getOrNull()
    }

    suspend fun scanFromImage(image: InputImage): BarcodeScanOutcome? {
        return runCatching {
            val barcodes = scanner.process(image).await()
            val first = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() } ?: return@runCatching null
            BarcodeScanOutcome(
                formatLabel = formatName(first.format),
                rawValue = first.rawValue.orEmpty()
            )
        }.getOrNull()
    }

    private fun formatName(format: Int): String = when (format) {
        Barcode.FORMAT_QR_CODE -> "QR Code"
        Barcode.FORMAT_EAN_13 -> "EAN-13"
        Barcode.FORMAT_EAN_8 -> "EAN-8"
        Barcode.FORMAT_UPC_A -> "UPC-A"
        Barcode.FORMAT_UPC_E -> "UPC-E"
        Barcode.FORMAT_CODE_128 -> "Code 128"
        else -> "Barcode"
    }
}
