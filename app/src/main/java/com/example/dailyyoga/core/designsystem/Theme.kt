package com.example.dailyyoga.core.designsystem

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Sage = Color(0xFF4F6F52)
private val SageLight = Color(0xFFB5D3B4)
private val Lavender = Color(0xFF6E5A8A)
private val LavenderLight = Color(0xFFD6C7EF)
private val Sand = Color(0xFF8A6B3E)
private val SandLight = Color(0xFFF0D9B5)

private val LightColors = lightColorScheme(
    primary = Sage,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1EBCF),
    onPrimaryContainer = Color(0xFF0C2010),
    secondary = Lavender,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBDDFF),
    onSecondaryContainer = Color(0xFF261643),
    tertiary = Sand,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDDB3),
    onTertiaryContainer = Color(0xFF2B1700),
    background = Color(0xFFF8FAF4),
    onBackground = Color(0xFF191C18),
    surface = Color(0xFFF8FAF4),
    onSurface = Color(0xFF191C18),
)

private val DarkColors = darkColorScheme(
    primary = SageLight,
    onPrimary = Color(0xFF213723),
    primaryContainer = Color(0xFF384E3A),
    onPrimaryContainer = Color(0xFFD1EBCF),
    secondary = LavenderLight,
    onSecondary = Color(0xFF3C2B59),
    secondaryContainer = Color(0xFF544271),
    onSecondaryContainer = Color(0xFFEBDDFF),
    tertiary = SandLight,
    onTertiary = Color(0xFF462B00),
    tertiaryContainer = Color(0xFF654116),
    onTertiaryContainer = Color(0xFFFFDDB3),
    background = Color(0xFF111410),
    onBackground = Color(0xFFE1E3DC),
    surface = Color(0xFF111410),
    onSurface = Color(0xFFE1E3DC),
)

@Composable
fun DailyYogaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colorScheme, typography = Typography(), content = content)
}
