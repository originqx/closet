package com.example.closet.domain.usecase

import com.example.closet.domain.model.WeatherInfo
import com.example.closet.domain.weather.WeatherDataSource

class GetCurrentWeatherUseCase(
    private val weatherDataSource: WeatherDataSource
) {
    suspend operator fun invoke(cityCode: String): WeatherInfo = weatherDataSource.getCurrentWeather(cityCode)
}
