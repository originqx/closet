package com.example.closet

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import com.example.closet.data.AmapLocationResolver
import com.example.closet.data.AmapWeatherDataSource
import com.example.closet.data.AndroidGarmentImagePicker
import com.example.closet.data.createAndroidSqlDelightRepository
import com.example.closet.location.AndroidCurrentLocationProvider

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val androidImagePicker = AndroidGarmentImagePicker(this@MainActivity)

        setContent {
            App(
                repositoryFactory = { createAndroidSqlDelightRepository(this@MainActivity) },
                weatherDataSourceFactory = {
                    AmapWeatherDataSource(
                        baseUrl = "http://10.0.2.2:8080"
                    )
                },
                imagePickerFactory = { androidImagePicker }
            )
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
