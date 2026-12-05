package com.adhanpro.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class DhikrItem(
    val id: String,
    val textAr: String,
    val textEn: String,
    val repeat: Int,
    val reference: String
)

@Serializable
data class AdhkarCategory(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val items: List<DhikrItem>
) {
    fun localizedTitle(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
}
