package com.example.closet.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import coil.compose.AsyncImage

@Composable
actual fun PlatformGarmentImage(
    imageUri: String,
    contentDescription: String,
    modifier: Modifier
) {
    AsyncImage(
        model = imageUri,
        contentDescription = contentDescription,
        modifier = modifier
    )
}
