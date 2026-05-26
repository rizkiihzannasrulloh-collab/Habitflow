package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val OnyxDarkColorScheme = darkColorScheme(
    primary = Color.White,
    secondary = AccentSilver,
    tertiary = AccentTeal,
    background = DeepOnyxBg,
    surface = OnyxCard,
    surfaceVariant = OnyxSubCard,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = AccentSilver,
    outline = GrayBorder
)

private val LightColorSchemeCustom = lightColorScheme(
    primary = Color.Black,
    secondary = TextDark,
    tertiary = AccentTeal,
    background = LightPureBg,
    surface = LightCard,
    surfaceVariant = Color(0xF0F4F4F4),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color.Black,
    onSurface = Color.Black,
    onSurfaceVariant = TextDark,
    outline = LightBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    visualTheme: String = "ONYX",
    content: @Composable () -> Unit
) {
    val activeColorScheme = when {
        !darkTheme || visualTheme == "LIGHT" -> LightColorSchemeCustom
        else -> OnyxDarkColorScheme
    }

    MaterialTheme(
        colorScheme = activeColorScheme,
        typography = Typography,
        content = content
    )
}
