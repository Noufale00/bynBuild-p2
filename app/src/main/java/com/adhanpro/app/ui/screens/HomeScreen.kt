package com.adhanpro.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adhanpro.app.domain.model.PrayerName
import com.adhanpro.app.domain.model.PrayerStatus
import com.adhanpro.app.domain.model.PrayerTimeItem
import com.adhanpro.app.domain.model.UserSettings
import com.adhanpro.app.ui.HomeUiState
import com.adhanpro.app.ui.theme.*
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    settings: UserSettings,
    homeState: HomeUiState,
    onRefreshLocation: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onTogglePrayer: (PrayerName, Boolean) -> Unit
) {
    val isArabic = settings.language.isArabic
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header: Brand + Location + Refresh
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ADHAN PRO",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenCityPicker() }
                            .padding(vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = if (settings.useGpsLocation) Icons.Filled.GpsFixed else Icons.Filled.LocationCity,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = settings.localizedCityName(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onRefreshLocation,
                    enabled = !homeState.isRefreshingLocation,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    if (homeState.isRefreshingLocation) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = if (isArabic) "تحديث الموقع" else "Refresh Location"
                        )
                    }
                }
            }
        }

        // Location error banner if any
        if (!homeState.locationError.isNullOrBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StatusWarning.copy(alpha = 0.15f)),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusWarning)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) {
                                "تعذر تحديد موقع GPS. يمكنك اختيار المدينة يدوياً أو منح إذن الموقع."
                            } else {
                                "Could not fetch GPS location. Select a city manually or grant location permission."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Date Card (Hijri & Gregorian)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = homeState.hijriDate,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = homeState.gregorianDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Next Prayer Hero Card
        homeState.nextPrayer?.let { next ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, GoldPrimary.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        EmeraldCardElevated.copy(alpha = 0.95f),
                                        EmeraldSurface.copy(alpha = 0.95f)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isArabic) "الصلاة القادمة" else "NEXT PRAYER",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldBright
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = next.name.localizedName(isArabic),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimaryDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = next.dateTime.format(timeFormatter),
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldPrimary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                color = EmeraldDeepBg.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (isArabic) "الوقت المتبقي" else "Time Remaining",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark
                                    )
                                    Text(
                                        text = homeState.countdownText,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 2.sp
                                        ),
                                        color = GoldBright
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prayer Cards List
        items(homeState.prayerItems, key = { it.name.key }) { item ->
            PrayerTimeCard(
                item = item,
                isArabic = isArabic,
                timeFormatter = timeFormatter,
                onToggleAdhan = { enabled -> onTogglePrayer(item.name, enabled) }
            )
        }

        // Footer: Method & Last Updated
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isArabic) {
                            "طريقة الحساب: ${settings.calculationMethod.localizedName(true)}"
                        } else {
                            "Method: ${settings.calculationMethod.localizedName(false)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isArabic) {
                            "المذهب: ${settings.madhhab.localizedName(true)} • آخر تحديث: ${homeState.lastUpdatedText}"
                        } else {
                            "Madhhab: ${settings.madhhab.localizedName(false)} • Last updated: ${homeState.lastUpdatedText}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerTimeCard(
    item: PrayerTimeItem,
    isArabic: Boolean,
    timeFormatter: DateTimeFormatter,
    onToggleAdhan: (Boolean) -> Unit
) {
    val borderColor = if (item.isNext) GoldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val containerColor = if (item.isNext) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    val statusText = when (item.status) {
        PrayerStatus.NOW -> if (isArabic) "الآن" else "Now"
        PrayerStatus.UPCOMING -> if (isArabic) "قادمة" else "Upcoming"
        PrayerStatus.PASSED -> if (isArabic) "انتهت" else "Passed"
    }

    val statusColor = when (item.status) {
        PrayerStatus.NOW -> StatusSuccess
        PrayerStatus.UPCOMING -> GoldPrimary
        PrayerStatus.PASSED -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (item.isNext) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = item.name.localizedName(isArabic),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (item.isNext) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.dateTime.format(timeFormatter),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (item.isNext) GoldBright else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(10.dp))
                IconButton(
                    onClick = { onToggleAdhan(!item.adhanEnabled) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (item.adhanEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        tint = if (item.adhanEnabled) GoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
