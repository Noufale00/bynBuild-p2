package com.adhanpro.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val AdhanDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = EmeraldDeepBg,
    primaryContainer = EmeraldCardElevated,
    onPrimaryContainer = GoldBright,
    secondary = GoldBright,
    onSecondary = EmeraldDeepBg,
    secondaryContainer = EmeraldCard,
    onSecondaryContainer = TextPrimaryDark,
    background = EmeraldDeepBg,
    onBackground = TextPrimaryDark,
    surface = EmeraldSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = EmeraldCard,
    onSurfaceVariant = TextSecondaryDark,
    outline = EmeraldBorder,
    error = StatusError
)

private val AdhanLightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = IvorySurface,
    primaryContainer = IvoryCard,
    onPrimaryContainer = EmeraldPrimaryLight,
    secondary = GoldPrimary,
    onSecondary = TextPrimaryLight,
    secondaryContainer = IvoryCard,
    onSecondaryContainer = TextPrimaryLight,
    background = IvoryBg,
    onBackground = TextPrimaryLight,
    surface = IvorySurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = IvoryCard,
    onSurfaceVariant = TextSecondaryLight,
    outline = Color(0xFFC8D6CF),
    error = StatusError
)

@Composable
fun AdhanProTheme(
    darkTheme: Boolean = true,
    isArabic: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AdhanDarkColorScheme else AdhanLightColorScheme
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
