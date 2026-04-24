package com.example.closet

import androidx.compose.ui.window.ComposeUIViewController
import com.example.closet.data.AmapLocationResolver
import com.example.closet.data.AmapWeatherDataSource
import com.example.closet.data.IOSGarmentImagePicker
import com.example.closet.location.IOSCurrentLocationProvider

private const val IOS_WEATHER_BASE_URL = "http://10.241.40.2:8080"

fun MainViewController() = ComposeUIViewController {
    App(
        imagePickerFactory = { IOSGarmentImagePicker() },
        weatherDataSourceFactory = { AmapWeatherDataSource(baseUrl = IOS_WEATHER_BASE_URL) },
        currentLocationProviderFactory = { IOSCurrentLocationProvider() },
    )
}
