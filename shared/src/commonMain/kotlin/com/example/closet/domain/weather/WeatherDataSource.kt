package com.example.closet.domain.weather

import com.example.closet.domain.model.WeatherInfo

interface WeatherDataSource {
    suspend fun getCurrentWeather(cityCode: String): WeatherInfo
}
