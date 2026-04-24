package com.example.closet.domain.image

import com.example.closet.domain.model.ColorRecognitionResult
import com.example.closet.domain.model.GarmentImageSource
import com.example.closet.domain.model.PickedGarmentImage
import com.example.closet.domain.model.ProcessedGarmentImage

/**
 * 平台图片输入能力（拍照/相册）。
 * 第二阶段可在 Android/iOS 分别提供真实实现并注入。
 */
interface GarmentImagePicker {
    suspend fun pick(source: GarmentImageSource): PickedGarmentImage?
}

/**
 * 抠图能力抽象。
 * 当前可先接云端 API，后续可替换为端侧模型（TFLite/CoreML）。
 */
interface BackgroundRemovalProcessor {
    fun removeBackground(image: PickedGarmentImage): String?
}

/**
 * 主色识别能力抽象。
 * 当前用于自动回填颜色标签，支持后续升级为多颜色/占比识别。
 */
interface GarmentColorClassifier {
    fun classifyDominantColor(segmentedUri: String): ColorRecognitionResult
}

class ProcessGarmentImageUseCase(
    private val imagePicker: GarmentImagePicker,
    private val backgroundRemovalProcessor: BackgroundRemovalProcessor,
    private val colorClassifier: GarmentColorClassifier
) {
    suspend operator fun invoke(source: GarmentImageSource): ProcessedGarmentImage? {
        val picked = imagePicker.pick(source) ?: return null
        val segmentedUri = backgroundRemovalProcessor.removeBackground(picked) ?: picked.localUri
        val recognizedColor = colorClassifier.classifyDominantColor(segmentedUri)
        return ProcessedGarmentImage(
            source = source,
            originalUri = picked.localUri,
            segmentedUri = segmentedUri,
            recognizedColor = recognizedColor
        )
    }
}
