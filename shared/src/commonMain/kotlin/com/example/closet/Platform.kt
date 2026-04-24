package com.example.closet

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform