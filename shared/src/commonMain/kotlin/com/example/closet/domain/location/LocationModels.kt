package com.example.closet.domain.location

data class GeoCoordinate(
    val latitude: Double,
    val longitude: Double
)

data class ResolvedCity(
    val cityName: String,
    val cityCode: String
)
