package com.adhanpro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adhanpro.app.BuildConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutPrivacyScreen(
    isArabic: Boolean,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isArabic) "حول التطبيق وسياسة الخصوصية" else "About & Privacy Policy",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ADHAN PRO v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isArabic) {
                            "تطبيق إسلامي متكامل لمواقيت الصلاة الدقيقة، الأذان، اتجاه القبلة، القرآن الكريم بالرسم العثماني، والأذكار والمسبحة."
                        } else {
                            "A complete Islamic companion app for accurate prayer times, Adhan alerts, Qibla compass, Uthmani Quran, Adhkar, and Digital Tasbih."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "مصادر البيانات الموثوقة" else "Verified Data Sources",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isArabic) {
                            "• مواقيت الصلاة: تُحسب فلكياً محلياً على جهازك دون الحاجة لإنترنت.\n" +
                                "• النص القرآني: الرسم العثماني (Tanzil Uthmani) عبر واجهة AlQuran Cloud API مع التحقق من سلامة السور الـ114 والآيات الـ6236.\n" +
                                "• الأذان: يدعم نغمات النظام أو اختيار ملف صوتي من جهازك أو النغمة الهادئة المدمجة."
                        } else {
                            "• Prayer Times: Calculated astronomically offline on your device.\n" +
                                "• Quran Text: Authentic Tanzil Uthmani script via AlQuran Cloud API with 114 surah / 6,236 ayah integrity verification.\n" +
                                "• Adhan Audio: Supports system alarm/notification sounds, built-in gentle chime, or custom local audio files."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "سياسة الخصوصية" else "Privacy Policy",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isArabic) {
                            "تطبيق ADHAN PRO يحترم خصوصيتك بالكامل:\n" +
                                "• لا يجمع التطبيق أي بيانات شخصية ولا يرسل موقعك الجغرافي إلى أي خادم خارجي.\n" +
                                "• يُستخدم الموقع الجغرافي (GPS) محلياً فقط لحساب مواقيت الصلاة واتجاه القبلة.\n" +
                                "• تُحفظ جميع تفضيلاتك وتقدمك في القرآن والمسبحة محلياً على جهازك."
                        } else {
                            "ADHAN PRO respects your privacy completely:\n" +
                                "• No personal data is collected or transmitted to any external server.\n" +
                                "• GPS location is used strictly on-device to calculate prayer times and Qibla direction.\n" +
                                "• All preferences, Quran bookmarks, and Tasbih progress are stored locally on your device."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
