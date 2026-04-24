package com.example.closet.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun PlatformGarmentImage(
    imageUri: String,
    contentDescription: String,
    modifier: Modifier = Modifier
)
