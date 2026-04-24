package com.example.closet.data

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.example.closet.db.ClosetDatabase
import com.example.closet.domain.repository.WardrobeRepository

fun createAndroidSqlDelightRepository(context: Context): WardrobeRepository {
    val driver = AndroidSqliteDriver(
        schema = ClosetDatabase.Schema,
        context = context,
        name = "closet.db"
    )
    return SqlDelightWardrobeRepository(driver)
}
