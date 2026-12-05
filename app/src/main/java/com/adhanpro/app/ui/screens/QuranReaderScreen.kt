package com.adhanpro.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adhanpro.app.domain.model.UserSettings
import com.adhanpro.app.ui.QuranReaderUiState
import com.adhanpro.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderScreen(
    surahNumber: Int,
    settings: UserSettings,
    readerState: QuranReaderUiState,
    onLoadSurah: (Int) -> Unit,
    onBack: () -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onToggleNightMode: (Boolean) -> Unit,
    onBookmarkAyah: (Int, Int) -> Unit
) {
    val isArabic = settings.language.isArabic

    LaunchedEffect(surahNumber) {
        onLoadSurah(surahNumber)
    }

    val bgColor = if (settings.quranNightMode) EmeraldDeepBg else IvoryBg
    val cardColor = if (settings.quranNightMode) EmeraldSurface else IvorySurface
    val textColor = if (settings.quranNightMode) TextPrimaryDark else TextPrimaryLight
    val accentColor = if (settings.quranNightMode) GoldBright else EmeraldPrimaryLight

    Scaffold(
        containerColor = bgColor,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = cardColor,
                    titleContentColor = accentColor,
                    navigationIconContentColor = textColor,
                    actionIconContentColor = accentColor
                ),
                title = {
                    val title = readerState.surahContent?.let {
                        if (isArabic) it.arabicName else it.englishName
                    } ?: if (isArabic) "سورة رقم $surahNumber" else "Surah $surahNumber"
                    Text(text = title, fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = { onFontSizeChange(settings.quranFontSizeSp - 2f) }) {
                        Icon(Icons.Filled.TextDecrease, contentDescription = null)
                    }
                    IconButton(onClick = { onFontSizeChange(settings.quranFontSizeSp + 2f) }) {
                        Icon(Icons.Filled.TextIncrease, contentDescription = null)
                    }
                    IconButton(onClick = { onToggleNightMode(!settings.quranNightMode) }) {
                        Icon(
                            imageVector = if (settings.quranNightMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = null
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                readerState.isLoading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = accentColor)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isArabic) "جاري تحميل السورة من المصدر الموثوق..." else "Loading Surah...",
                            color = textColor
                        )
                    }
                }
                readerState.error != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.WifiOff, contentDescription = null, tint = StatusError, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isArabic) {
                                "تعذر تحميل السورة. تأكد من الاتصال بالإنترنت أو حمّل المصحف كاملاً للقراءة بدون إنترنت."
                            } else {
                                "Could not load Surah. Check your internet connection or download the full Quran for offline reading."
                            },
                            color = textColor,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { onLoadSurah(surahNumber) }) {
                            Text(if (isArabic) "إعادة المحاولة" else "Retry")
                        }
                    }
                }
                readerState.surahContent != null -> {
                    val surah = readerState.surahContent
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (surah.number != 1 && surah.number != 9) {
                            item {
                                Text(
                                    text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = (settings.quranFontSizeSp + 2).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                        }

                        items(surah.ayahs, key = { it.numberInSurah }) { ayah ->
                            val isBookmarked = settings.lastReadSurah == surah.number &&
                                settings.lastReadAyah == ayah.numberInSurah
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onBookmarkAyah(surah.number, ayah.numberInSurah) },
                                colors = CardDefaults.cardColors(containerColor = cardColor),
                                border = BorderStroke(
                                    width = if (isBookmarked) 1.5.dp else 0.5.dp,
                                    color = if (isBookmarked) GoldPrimary else Color.Gray.copy(alpha = 0.25f)
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Text(
                                        text = "${ayah.text} ﴿${ayah.numberInSurah}﴾",
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Start,
                                        fontSize = settings.quranFontSizeSp.sp,
                                        lineHeight = (settings.quranFontSizeSp * 1.75f).sp,
                                        color = textColor
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isArabic) "الجزء ${ayah.juz} • صفحة ${ayah.page}" else "Juz ${ayah.juz} • Page ${ayah.page}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textColor.copy(alpha = 0.6f)
                                        )
                                        if (isBookmarked) {
                                            Text(
                                                text = if (isArabic) "آخر موضع قراءة ✓" else "Bookmarked ✓",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
