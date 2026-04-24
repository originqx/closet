package com.example.closet.data

import com.example.closet.domain.model.WeatherInfo
import com.example.closet.domain.weather.WeatherDataSource
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText

class AmapWeatherDataSource(
    private val baseUrl: String,
    private val fallbackDataSource: WeatherDataSource = LocalFallbackWeatherDataSource(),
    private val httpClient: HttpClient = AmapKtorClientHolder.client
) : WeatherDataSource {

    override suspend fun getCurrentWeather(cityCode: String): WeatherInfo {
        val remote = runCatching {
            val response = httpClient.get("$baseUrl/api/v1/weather/realtime") {
                parameter("adcode", cityCode)
            }
            val body = response.bodyAsText()
            println("[Closet] AmapWeatherDataSource rawResponse=$body")
            parseWeather(body)
        }.onFailure {
            println("[Closet] AmapWeatherDataSource request failed cityCode=$cityCode reason=${it.message}")
        }.getOrNull()

        if (remote == null) {
            println("[Closet] AmapWeatherDataSource fallback: parse failed cityCode=$cityCode")
        } else {
            println("[Closet] AmapWeatherDataSource success city=${remote.cityName} cityCode=$cityCode")
        }
        return remote ?: fallbackDataSource.getCurrentWeather(cityCode)
    }

    private fun parseWeather(body: String): WeatherInfo? {
        val code = extractJsonString(body, "code")
        if (code != "0") return null

        val data = extractJsonObject(body, "data") ?: return null
        val city = extractJsonString(data, "city") ?: return null
        val condition = extractJsonString(data, "weather") ?: return null
        val temperature = extractJsonInt(data, "temperatureC") ?: return null

        return WeatherInfo(
            cityName = city,
            temperatureCelsius = temperature,
            condition = condition
        )
    }

    private fun extractJsonString(raw: String, key: String): String? {
        val escapedKey = Regex.escape(key)
        val regex = Regex("\"$escapedKey\"\\s*:\\s*\"([^\"]*)\"")
        return regex.find(raw)?.groupValues?.getOrNull(1)
    }

    private fun extractJsonInt(raw: String, key: String): Int? {
        val escapedKey = Regex.escape(key)
        val regex = Regex("\"$escapedKey\"\\s*:\\s*(-?\\d+)")
        return regex.find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun extractJsonObject(raw: String, key: String): String? {
        val escapedKey = Regex.escape(key)
        val regex = Regex("\"$escapedKey\"\\s*:\\s*(\\{.*?\\})")
        return regex.find(raw)?.groupValues?.getOrNull(1)
    }
}

private object AmapKtorClientHolder {
    val client: HttpClient by lazy { HttpClient() }
}

private class LocalFallbackWeatherDataSource : WeatherDataSource {
    override suspend fun getCurrentWeather(cityCode: String): WeatherInfo {
        val cityName = when (cityCode) {
            "420100" -> "武汉"
            "110000" -> "北京"
            "310000" -> "上海"
            "440100" -> "广州"
            "440300" -> "深圳"
            "330100" -> "杭州"
            "510100" -> "成都"
            "500000" -> "重庆"
            "810000" -> "香港"
            else -> "未知城市"
        }
        return WeatherInfo(
            cityName = cityName,
            temperatureCelsius = 23,
            condition = "多云"
        )
    }
}
