package com.adhanpro.app.ui.screens

import android.view.HapticFeedbackConstants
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adhanpro.app.domain.model.AdhkarCategory
import com.adhanpro.app.domain.model.UserSettings
import com.adhanpro.app.ui.theme.*

@Composable
fun AdhkarScreen(
    settings: UserSettings,
    categories: List<AdhkarCategory>,
    onIncrementTasbih: () -> Unit,
    onResetTasbih: () -> Unit,
    onSelectTasbihTarget: (Int) -> Unit,
    onSelectTasbihPhrase: (Int) -> Unit
) {
    val isArabic = settings.language.isArabic
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Adhkar, 1 = Tasbih

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(if (isArabic) "الأذكار" else "Adhkar", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(if (isArabic) "المسبحة الإلكترونية" else "Digital Tasbih", fontWeight = FontWeight.Bold) }
            )
        }

        if (selectedTab == 0) {
            AdhkarListContent(isArabic = isArabic, categories = categories)
        } else {
            TasbihContent(
                settings = settings,
                isArabic = isArabic,
                onIncrement = onIncrementTasbih,
                onReset = onResetTasbih,
                onSelectTarget = onSelectTasbihTarget,
                onSelectPhrase = onSelectTasbihPhrase
            )
        }
    }
}

@Composable
private fun AdhkarListContent(
    isArabic: Boolean,
    categories: List<AdhkarCategory>
) {
    var selectedCatId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id ?: "") }
    val countsMap = remember { mutableStateMapOf<String, Int>() }
    val view = LocalView.current

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories, key = { it.id }) { cat ->
                FilterChip(
                    selected = selectedCatId == cat.id,
                    onClick = { selectedCatId = cat.id },
                    label = { Text(cat.localizedTitle(isArabic)) }
                )
            }
        }

        val currentCategory = categories.find { it.id == selectedCatId }
        val items = currentCategory?.items ?: emptyList()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.id }) { item ->
                val currentCount = countsMap[item.id] ?: 0
                val isDone = currentCount >= item.repeat
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (currentCount < item.repeat) {
                                countsMap[item.id] = currentCount + 1
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDone) {
                            StatusSuccess.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isDone) StatusSuccess else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = item.textAr,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 19.sp,
                                lineHeight = 32.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!isArabic) {
                            Text(
                                text = item.textEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.reference,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (currentCount > 0) {
                                    IconButton(
                                        onClick = { countsMap[item.id] = 0 },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Surface(
                                    color = if (isDone) StatusSuccess else MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "$currentCount / ${item.repeat}",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDone) MaterialTheme.colorScheme.onPrimary else GoldBright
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

@Composable
private fun TasbihContent(
    settings: UserSettings,
    isArabic: Boolean,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onSelectTarget: (Int) -> Unit,
    onSelectPhrase: (Int) -> Unit
) {
    val view = LocalView.current
    val phrases = listOf(
        "سُبْحَانَ اللَّهِ" to "SubhanAllah",
        "الْحَمْدُ لِلَّهِ" to "Alhamdulillah",
        "اللَّهُ أَكْبَرُ" to "Allahu Akbar",
        "لَا إِلَهَ إِلَّا اللَّهُ" to "La ilaha illallah",
        "أَسْتَغْفِرُ اللَّهَ" to "Astaghfirullah"
    )
    val selectedPhrase = phrases.getOrElse(settings.tasbihPhraseIndex) { phrases[0] }
    val targets = listOf(33, 99, 100, 0) // 0 = unlimited

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Phrase selector
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(phrases.indices.toList()) { idx ->
                val p = phrases[idx]
                FilterChip(
                    selected = settings.tasbihPhraseIndex == idx,
                    onClick = { onSelectPhrase(idx) },
                    label = { Text(if (isArabic) p.first else p.second) }
                )
            }
        }

        // Active Phrase + Target chips
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = selectedPhrase.first,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            if (!isArabic) {
                Text(
                    text = selectedPhrase.second,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                targets.forEach { t ->
                    FilterChip(
                        selected = settings.tasbihTarget == t,
                        onClick = { onSelectTarget(t) },
                        label = { Text(if (t == 0) "∞" else "$t") }
                    )
                }
            }
        }

        // Big Circular Tap Counter
        Box(
            modifier = Modifier
                .size(220.dp)
                .clip(CircleShape)
                .background(EmeraldCardElevated)
                .clickable {
                    if (settings.tasbihHapticEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    }
                    onIncrement()
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.size(204.dp),
                shape = CircleShape,
                color = EmeraldSurface,
                border = BorderStroke(3.dp, GoldPrimary)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${settings.tasbihCount}",
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldBright
                    )
                    if (settings.tasbihTarget > 0) {
                        Text(
                            text = "/ ${settings.tasbihTarget}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondaryDark
                        )
                    }
                }
            }
        }

        // Bottom Controls & Lifetime Total
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isArabic) {
                    "المجموع الكلي: ${settings.tasbihLifetimeTotal}"
                } else {
                    "Total: ${settings.tasbihLifetimeTotal}"
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onReset,
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.7f))
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isArabic) "إعادة ضبط" else "Reset")
            }
        }
    }
}
