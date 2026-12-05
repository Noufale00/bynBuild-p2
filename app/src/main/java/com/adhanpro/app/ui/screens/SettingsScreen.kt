package com.adhanpro.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adhanpro.app.adhan.AdhanAlarmScheduler
import com.adhanpro.app.domain.model.*
import com.adhanpro.app.ui.theme.GoldPrimary
import com.adhanpro.app.ui.theme.StatusWarning
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (Boolean) -> Unit,
    onOpenCityPicker: () -> Unit,
    onRefreshGps: () -> Unit,
    onMethodChange: (CalculationMethod) -> Unit,
    onMadhhabChange: (Madhhab) -> Unit,
    onTogglePrayer: (PrayerName, Boolean) -> Unit,
    onAdhanModeChange: (AdhanMode) -> Unit,
    onMuezzinVoiceChange: (MuezzinVoice) -> Unit,
    onCustomAudioSelected: (String) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onRespectDndChange: (Boolean) -> Unit,
    onTestAdhan: () -> Unit,
    onStopAdhan: () -> Unit,
    onQuranFontSizeChange: (Float) -> Unit,
    onQuranNightModeChange: (Boolean) -> Unit,
    onTasbihHapticChange: (Boolean) -> Unit,
    onOpenAboutPrivacy: () -> Unit
) {
    val context = LocalContext.current
    val isArabic = settings.language.isArabic

    var showMethodDialog by remember { mutableStateOf(false) }
    var showMadhhabDialog by remember { mutableStateOf(false) }
    var showAdhanModeDialog by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onCustomAudioSelected(it.toString())
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isArabic) "الإعدادات" else "Settings",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Exact Alarm warning on Android 12+ if not granted
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !AdhanAlarmScheduler.canScheduleExactAlarms(context)) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StatusWarning.copy(alpha = 0.15f)),
                    border = BorderStroke(1.dp, StatusWarning),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.clickable {
                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Alarm, contentDescription = null, tint = StatusWarning)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isArabic) {
                                "اضغط هنا لمنح إذن المنبهات الدقيقة لضمان عمل الأذان في وقته بالثانية."
                            } else {
                                "Tap here to grant Exact Alarm permission for on-time Adhan alerts."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // 1. General: Language & Theme
        item {
            SettingsSectionCard(title = if (isArabic) "المظهر واللغة" else "Appearance & Language") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isArabic) "اللغة" else "Language", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.language == AppLanguage.ARABIC,
                            onClick = { onLanguageChange(AppLanguage.ARABIC) },
                            label = { Text("العربية") }
                        )
                        FilterChip(
                            selected = settings.language == AppLanguage.ENGLISH,
                            onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                            label = { Text("English") }
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isArabic) "الوضع الليلي الداكن" else "Dark Theme", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = settings.isDarkTheme,
                        onCheckedChange = onThemeChange
                    )
                }
            }
        }

        // 2. Location & Prayer Calculation
        item {
            SettingsSectionCard(title = if (isArabic) "الموقع وحساب المواقيت" else "Location & Prayer Calculation") {
                SettingsRowItem(
                    label = if (isArabic) "المدينة الحالية" else "Current City",
                    value = "${settings.localizedCityName()} (${if (settings.useGpsLocation) "GPS" else if (isArabic) "يدوي" else "Manual"})",
                    onClick = onOpenCityPicker
                )
                TextButton(onClick = onRefreshGps) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isArabic) "تحديث الموقع تلقائياً (GPS)" else "Update via GPS")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(
                    label = if (isArabic) "طريقة الحساب" else "Calculation Method",
                    value = settings.calculationMethod.localizedName(isArabic),
                    onClick = { showMethodDialog = true }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SettingsRowItem(
                    label = if (isArabic) "المذهب الفقهي (العصر)" else "Madhhab (Asr)",
                    value = settings.madhhab.localizedName(isArabic),
                    onClick = { showMadhhabDialog = true }
                )
            }
        }

        // 3. Adhan & Notifications
        item {
            SettingsSectionCard(title = if (isArabic) "الأذان والتنبيهات" else "Adhan & Notifications") {
                SettingsRowItem(
                    label = if (isArabic) "نوع التنبيه" else "Alert Mode",
                    value = settings.adhanMode.localizedName(isArabic),
                    onClick = { showAdhanModeDialog = true }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SettingsRowItem(
                    label = if (isArabic) "صوت المؤذن / النغمة" else "Muezzin / Sound",
                    value = settings.muezzinVoice.localizedName(isArabic),
                    onClick = { showVoiceDialog = true }
                )
                if (settings.muezzinVoice == MuezzinVoice.CUSTOM_AUDIO) {
                    TextButton(onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) }) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isArabic) "اختيار ملف صوتي من الجهاز" else "Pick Audio File from Device")
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Text(
                    text = if (isArabic) {
                        "مستوى صوت الأذان: ${(settings.adhanVolume * 100).roundToInt()}%"
                    } else {
                        "Adhan Volume: ${(settings.adhanVolume * 100).roundToInt()}%"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = settings.adhanVolume,
                    onValueChange = onVolumeChange,
                    valueRange = 0.1f..1.0f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "احترام وضع الصامت وعدم الإزعاج" else "Respect Silent & DND Mode",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.respectSilentAndDnd,
                        onCheckedChange = onRespectDndChange
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onTestAdhan, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isArabic) "تجربة الأذان" else "Test Adhan")
                    }
                    OutlinedButton(onClick = onStopAdhan, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isArabic) "إيقاف" else "Stop")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Text(
                    text = if (isArabic) "تفعيل الأذان لكل صلاة" else "Per-Prayer Alerts",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = GoldPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                PrayerName.entries.forEach { prayer ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(prayer.localizedName(isArabic), style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.isPrayerEnabled(prayer),
                            onCheckedChange = { onTogglePrayer(prayer, it) }
                        )
                    }
                }
            }
        }

        // 4. Quran & Tasbih Settings
        item {
            SettingsSectionCard(title = if (isArabic) "القرآن والمسبحة" else "Quran & Tasbih") {
                Text(
                    text = if (isArabic) {
                        "حجم خط القرآن: ${settings.quranFontSizeSp.roundToInt()} sp"
                    } else {
                        "Quran Font Size: ${settings.quranFontSizeSp.roundToInt()} sp"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = settings.quranFontSizeSp,
                    onValueChange = onQuranFontSizeChange,
                    valueRange = 16f..40f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isArabic) "وضع القراءة الليلية للقرآن" else "Quran Night Reading Mode")
                    Switch(checked = settings.quranNightMode, onCheckedChange = onQuranNightModeChange)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isArabic) "اهتزاز عند التسبيح" else "Tasbih Haptic Feedback")
                    Switch(checked = settings.tasbihHapticEnabled, onCheckedChange = onTasbihHapticChange)
                }
            }
        }

        // 5. About & Privacy Policy
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAboutPrivacy() },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = GoldPrimary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isArabic) "معلومات التطبيق وسياسة الخصوصية" else "About App & Privacy Policy",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null)
                }
            }
        }
    }

    // Dialogs
    if (showMethodDialog) {
        AlertDialog(
            onDismissRequest = { showMethodDialog = false },
            title = { Text(if (isArabic) "طريقة الحساب" else "Calculation Method") },
            text = {
                Column {
                    CalculationMethod.entries.forEach { method ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onMethodChange(method)
                                    showMethodDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.calculationMethod == method,
                                onClick = {
                                    onMethodChange(method)
                                    showMethodDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(method.localizedName(isArabic), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMethodDialog = false }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            }
        )
    }

    if (showMadhhabDialog) {
        AlertDialog(
            onDismissRequest = { showMadhhabDialog = false },
            title = { Text(if (isArabic) "المذهب الفقهي" else "Madhhab") },
            text = {
                Column {
                    Madhhab.entries.forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onMadhhabChange(m)
                                    showMadhhabDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.madhhab == m,
                                onClick = {
                                    onMadhhabChange(m)
                                    showMadhhabDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(m.localizedName(isArabic), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMadhhabDialog = false }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            }
        )
    }

    if (showAdhanModeDialog) {
        AlertDialog(
            onDismissRequest = { showAdhanModeDialog = false },
            title = { Text(if (isArabic) "نوع التنبيه" else "Alert Mode") },
            text = {
                Column {
                    AdhanMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAdhanModeChange(mode)
                                    showAdhanModeDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.adhanMode == mode,
                                onClick = {
                                    onAdhanModeChange(mode)
                                    showAdhanModeDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(mode.localizedName(isArabic), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAdhanModeDialog = false }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            }
        )
    }

    if (showVoiceDialog) {
        AlertDialog(
            onDismissRequest = { showVoiceDialog = false },
            title = { Text(if (isArabic) "صوت الأذان" else "Muezzin / Sound") },
            text = {
                Column {
                    MuezzinVoice.entries.forEach { voice ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onMuezzinVoiceChange(voice)
                                    showVoiceDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.muezzinVoice == voice,
                                onClick = {
                                    onMuezzinVoiceChange(voice)
                                    showVoiceDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(voice.localizedName(isArabic), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVoiceDialog = false }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsRowItem(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
