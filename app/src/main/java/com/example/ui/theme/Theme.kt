package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = MusicMagenta,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = PremiumSurface,
    onPrimaryContainer = PrimaryWhiteText,
    secondary = AccentIceBlue,
    onSecondary = DarkNavyText,
    tertiary = MusicPurple,
    background = PremiumBg,
    onBackground = PrimaryWhiteText,
    surface = PremiumBg,
    onSurface = PrimaryWhiteText,
    surfaceVariant = PremiumSurface,
    onSurfaceVariant = SecondaryMuted
  )

private val LightColorScheme = DarkColorScheme // Default both to the gorgeous dark theme for a premium look

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark theme for premium music aesthetics
  dynamicColor: Boolean = false, // Use our handcrafted design tokens over dynamic OS colors
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
