package com.adhanpro.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adhanpro.app.domain.model.QuranDownloadState
import com.adhanpro.app.domain.model.SurahMetadata
import com.adhanpro.app.domain.model.UserSettings
import com.adhanpro.app.ui.theme.GoldPrimary
import com.adhanpro.app.ui.theme.StatusSuccess

@Composable
fun QuranScreen(
    settings: UserSettings,
    surahs: List<SurahMetadata>,
    downloadState: QuranDownloadState,
    onOpenSurah: (Int) -> Unit,
    onDownloadFullQuran: () -> Unit
) {
    val isArabic = settings.language.isArabic
    var searchQuery by remember { mutableStateOf("") }
    var selectedJuz by remember { mutableIntStateOf(0) } // 0 = All

    val filteredSurahs = remember(surahs, searchQuery, selectedJuz) {
        surahs.filter { s ->
            val matchesJuz = selectedJuz == 0 || s.startJuz == selectedJuz
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                s.arabicName.contains(q, ignoreCase = true) ||
                s.englishName.contains(q, ignoreCase = true) ||
                s.englishTranslation.contains(q, ignoreCase = true) ||
                s.number.toString() == q
            matchesJuz && matchesQuery
        }
    }

    val lastSurah = surahs.find { it.number == settings.lastReadSurah }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            placeholder = {
                Text(if (isArabic) "ابحث عن سورة بالاسم أو الرقم..." else "Search surah by name or number...")
            },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Clear, contentDescription = null)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        // Juz Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedJuz == 0,
                    onClick = { selectedJuz = 0 },
                    label = { Text(if (isArabic) "كل السور (114)" else "All (114)") }
                )
            }
            items((1..30).toList()) { juz ->
                FilterChip(
                    selected = selectedJuz == juz,
                    onClick = { selectedJuz = if (selectedJuz == juz) 0 else juz },
                    label = { Text(if (isArabic) "جزء $juz" else "Juz $juz") }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Continue Reading Card
            if (lastSurah != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSurah(lastSurah.number) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (isArabic) "متابعة القراءة" else "Continue Reading",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldPrimary
                                )
                                Text(
                                    text = if (isArabic) {
                                        "سورة ${lastSurah.arabicName} • الآية ${settings.lastReadAyah}"
                                    } else {
                                        "${lastSurah.englishName} • Ayah ${settings.lastReadAyah}"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdded,
                                contentDescription = null,
                                tint = GoldPrimary
                            )
                        }
                    }
                }
            }

            // Offline Full Quran Download Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "المصحف العثماني الكامل (AlQuran Cloud)" else "Full Uthmani Quran (AlQuran Cloud)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val subtitle = when (downloadState) {
                                is QuranDownloadState.Downloaded -> if (isArabic) {
                                    "محفوظ محلياً (${downloadState.surahCount} سورة، ${downloadState.ayahCount} آية)"
                                } else {
                                    "Saved offline (${downloadState.surahCount} surahs, ${downloadState.ayahCount} ayahs)"
                                }
                                is QuranDownloadState.Downloading -> if (isArabic) "جاري تحميل المصحف كاملاً..." else "Downloading full Quran..."
                                is QuranDownloadState.Error -> downloadState.message
                                is QuranDownloadState.NotDownloaded -> if (isArabic) {
                                    "حمّل جميع السور الـ114 للقراءة بدون إنترنت"
                                } else {
                                    "Download all 114 surahs for offline reading"
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (downloadState is QuranDownloadState.Downloaded) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        when (downloadState) {
                            is QuranDownloadState.Downloaded -> {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StatusSuccess)
                            }
                            is QuranDownloadState.Downloading -> {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            }
                            else -> {
                                FilledTonalButton(onClick = onDownloadFullQuran) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isArabic) "تحميل" else "Download")
                                }
                            }
                        }
                    }
                }
            }

            // 114 Surahs List
            items(filteredSurahs, key = { it.number }) { surah ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSurah(surah.number) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${surah.number}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = GoldPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isArabic) "سورة ${surah.arabicName}" else surah.englishName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val typeLabel = if (isArabic) {
                                    if (surah.revelationType == "Meccan") "مكية" else "مدنية"
                                } else {
                                    surah.revelationType
                                }
                                Text(
                                    text = if (isArabic) {
                                        "$typeLabel • ${surah.ayahCount} آية • الجزء ${surah.startJuz}"
                                    } else {
                                        "${surah.englishTranslation} • $typeLabel • ${surah.ayahCount} Ayahs"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!isArabic) {
                            Text(
                                text = surah.arabicName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = GoldPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
