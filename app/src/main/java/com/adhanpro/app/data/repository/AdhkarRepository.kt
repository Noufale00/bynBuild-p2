package com.adhanpro.app.data.repository

import android.content.Context
import com.adhanpro.app.domain.model.AdhkarCategory
import kotlinx.serialization.json.Json

class AdhkarRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    fun loadAdhkarCategories(): List<AdhkarCategory> {
        return try {
            val raw = context.assets.open("adhkar.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<AdhkarCategory>>(raw)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
