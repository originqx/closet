package com.example.closet.location

import com.example.closet.domain.location.GeoCoordinate

interface CurrentLocationProvider {
    suspend fun getCurrentCoordinate(): GeoCoordinate?
}

class NoopCurrentLocationProvider : CurrentLocationProvider {
    override suspend fun getCurrentCoordinate(): GeoCoordinate? = null
}
