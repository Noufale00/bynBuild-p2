package com.adhanpro.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomNavTab(
    val route: String,
    val titleAr: String,
    val titleEn: String,
    val icon: ImageVector
) {
    data object Home : BottomNavTab("home", "الرئيسية", "Home", Icons.Filled.AccessTime)
    data object Qibla : BottomNavTab("qibla", "القبلة", "Qibla", Icons.Filled.Explore)
    data object Quran : BottomNavTab("quran", "القرآن", "Quran", Icons.Filled.MenuBook)
    data object Adhkar : BottomNavTab("adhkar", "الأذكار", "Adhkar", Icons.Filled.Favorite)
    data object Settings : BottomNavTab("settings", "الإعدادات", "Settings", Icons.Filled.Settings)

    fun localizedTitle(isArabic: Boolean): String = if (isArabic) titleAr else titleEn

    companion object {
        val allTabs = listOf(Home, Qibla, Quran, Adhkar, Settings)
    }
}

object AppRoutes {
    const val QURAN_READER = "quran_reader/{surahNumber}"
    fun quranReaderRoute(surahNumber: Int) = "quran_reader/$surahNumber"
    const val CITY_PICKER = "city_picker"
    const val ABOUT_PRIVACY = "about_privacy"
}
