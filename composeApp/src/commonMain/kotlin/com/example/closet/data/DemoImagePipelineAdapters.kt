package com.example.closet.data

import com.example.closet.domain.image.BackgroundRemovalProcessor
import com.example.closet.domain.image.GarmentColorClassifier
import com.example.closet.domain.image.GarmentImagePicker
import com.example.closet.domain.model.ColorRecognitionResult
import com.example.closet.domain.model.ColorTag
import com.example.closet.domain.model.GarmentImageSource
import com.example.closet.domain.model.PickedGarmentImage
import com.example.closet.nowMillis

// 演示实现：用于第二阶段前期联调，后续替换为平台真实相机/相册实现。
class DemoGarmentImagePicker : GarmentImagePicker {
    override suspend fun pick(source: GarmentImageSource): PickedGarmentImage {
        val ts = nowMillis()
        val prefix = if (source == GarmentImageSource.CAMERA) "camera" else "album"
        return PickedGarmentImage(
            source = source,
            localUri = "${prefix}://garment/$ts",
            capturedAtMillis = ts
        )
    }
}

class DemoBackgroundRemovalProcessor : BackgroundRemovalProcessor {
    override fun removeBackground(image: PickedGarmentImage): String {
        // 当前未接入真实抠图服务，先回传原图 URI，确保 UI 可正常显示真实照片。
        return image.localUri
    }
}

class DemoGarmentColorClassifier : GarmentColorClassifier {
    override fun classifyDominantColor(segmentedUri: String): ColorRecognitionResult {
        val hash = segmentedUri.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) }
        val color = ColorTag.entries[hash % ColorTag.entries.size]
        val confidence = 70 + (hash % 25)
        return ColorRecognitionResult(color = color, confidence = confidence)
    }
}
