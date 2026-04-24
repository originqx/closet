package com.example.closet.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.interop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSURL
import platform.UIKit.UIImage
import platform.UIKit.UIImageView
import platform.UIKit.UIViewContentMode

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformGarmentImage(
    imageUri: String,
    contentDescription: String,
    modifier: Modifier
) {
    UIKitView(
        modifier = modifier,
        factory = {
            UIImageView().apply {
                clipsToBounds = true
                contentMode = UIViewContentMode.UIViewContentModeScaleAspectFill
            }
        },
        update = { imageView ->
            val path = NSURL.URLWithString(imageUri)?.path
                ?: imageUri.removePrefix("file://")
            imageView.image = UIImage.imageWithContentsOfFile(path)
        }
    )
}
