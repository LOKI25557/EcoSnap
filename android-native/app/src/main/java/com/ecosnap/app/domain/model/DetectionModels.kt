package com.ecosnap.app.domain.model

data class PredictionResult(
    val category: WasteCategory,
    val rawLabel: String,
    val confidence: Float,
    val confidencePercent: Float
)

data class DetectedWaste(
    val primaryCategory: WasteCategory,
    val confidence: Float,
    val confidencePercent: Float,
    val topPredictions: List<PredictionResult>
)

data class InferenceMetadata(
    val inferenceTimeMs: Long,
    val preprocessingTimeMs: Long,
    val totalLatencyMs: Long,
    val modelVersion: String = "v1.0.0",
    val imageWidth: Int? = null,
    val imageHeight: Int? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class DetectionResponse(
    val result: DetectedWaste,
    val metadata: InferenceMetadata
)

data class WasteItem(
    val id: String,
    val userId: String,
    val category: WasteCategory,
    val confidenceScore: Float,
    val imageUri: String? = null,
    val detectedAtMillis: Long = System.currentTimeMillis(),
    val pointsAwarded: Int,
    val barcodeData: String? = null,
    val isSynced: Boolean = false
)

data class WasteRecord(
    val id: String,
    val userId: String,
    val category: WasteCategory,
    val confidence: Float,
    val binRecommendation: String,
    val disposalInstructions: String,
    val imagePath: String = "",
    val imageUrl: String = "",
    val detectedAtMillis: Long = System.currentTimeMillis(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
