package com.example.closet.data

import com.example.closet.domain.location.GeoCoordinate
import com.example.closet.domain.location.ResolvedCity
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText

class AmapLocationResolver(
    private val apiKey: String,
    private val httpClient: HttpClient = AmapLocationKtorClientHolder.client
) {

    suspend fun resolveCity(coordinate: GeoCoordinate): ResolvedCity? {
        if (apiKey.isBlank()) {
            println("[Closet] AmapLocationResolver skipped: empty apiKey")
            return null
        }
        val body = runCatching {
            httpClient.get("https://restapi.amap.com/v3/geocode/regeo") {
                parameter("location", "${coordinate.longitude},${coordinate.latitude}")
                parameter("key", apiKey)
                parameter("extensions", "base")
            }.bodyAsText()
        }.onFailure {
            println("[Closet] AmapLocationResolver request failed: ${it.message}")
        }.getOrNull() ?: return null

        val status = extractJsonString(body, "status")
        if (status != "1") {
            val info = extractJsonString(body, "info") ?: "unknown"
            println("[Closet] AmapLocationResolver invalid status=$status info=$info")
            return null
        }
        val cityCode = extractJsonString(body, "adcode") ?: return null
        val cityName = extractJsonString(body, "city")
            ?.takeIf { it.isNotBlank() }
            ?: extractJsonString(body, "province")
            ?: "当前位置"

        println("[Closet] AmapLocationResolver success city=$cityName adcode=$cityCode")
        return ResolvedCity(cityName = cityName, cityCode = cityCode)
    }

    private fun extractJsonString(raw: String, key: String): String? {
        val escapedKey = Regex.escape(key)
        val regex = Regex("\"$escapedKey\"\\s*:\\s*\"([^\"]*)\"")
        return regex.find(raw)?.groupValues?.getOrNull(1)
    }
}

private object AmapLocationKtorClientHolder {
    val client: HttpClient by lazy { HttpClient() }
}
