package com.example.closet.domain.model

enum class GarmentImageSource {
    CAMERA,
    ALBUM
}

data class PickedGarmentImage(
    val source: GarmentImageSource,
    val localUri: String,
    val capturedAtMillis: Long
)

data class ColorRecognitionResult(
    val color: ColorTag,
    val confidence: Int
)

data class ProcessedGarmentImage(
    val source: GarmentImageSource,
    val originalUri: String,
    val segmentedUri: String,
    val recognizedColor: ColorRecognitionResult
)
