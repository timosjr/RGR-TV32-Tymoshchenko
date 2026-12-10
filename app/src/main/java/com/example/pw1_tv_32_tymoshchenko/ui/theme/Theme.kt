package com.example.pw1_tv_32_tymoshchenko.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = MicrogridTealDark,
    onPrimary = MicrogridOnTealDark,
    primaryContainer = MicrogridTealContainerDark,
    onPrimaryContainer = MicrogridOnTealContainerDark,
    secondary = MicrogridSlateDark,
    onSecondary = MicrogridOnSlateDark,
    secondaryContainer = MicrogridSlateContainerDark,
    onSecondaryContainer = MicrogridOnSlateContainerDark,
    tertiary = MicrogridAmberDark,
    onTertiary = MicrogridOnAmberDark,
    tertiaryContainer = MicrogridAmberContainerDark,
    onTertiaryContainer = MicrogridOnAmberContainerDark,
    background = MicrogridBackgroundDark,
    surface = MicrogridSurfaceDark,
    surfaceContainerLow = MicrogridSurfaceContainerLowDark,
    surfaceContainerHigh = MicrogridSurfaceContainerHighDark,
    onSurface = MicrogridOnSurfaceDark,
    onSurfaceVariant = MicrogridOnSurfaceVariantDark
)

private val LightColorScheme = lightColorScheme(
    primary = MicrogridTealLight,
    onPrimary = MicrogridOnTealLight,
    primaryContainer = MicrogridTealContainerLight,
    onPrimaryContainer = MicrogridOnTealContainerLight,
    secondary = MicrogridSlateLight,
    onSecondary = MicrogridOnSlateLight,
    secondaryContainer = MicrogridSlateContainerLight,
    onSecondaryContainer = MicrogridOnSlateContainerLight,
    tertiary = MicrogridAmberLight,
    onTertiary = MicrogridOnAmberLight,
    tertiaryContainer = MicrogridAmberContainerLight,
    onTertiaryContainer = MicrogridOnAmberContainerLight,
    background = MicrogridBackgroundLight,
    surface = MicrogridSurfaceLight,
    surfaceContainerLow = MicrogridSurfaceContainerLowLight,
    surfaceContainerHigh = MicrogridSurfaceContainerHighLight,
    onSurface = MicrogridOnSurfaceLight,
    onSurfaceVariant = MicrogridOnSurfaceVariantLight
)

@Composable
fun PW1_TV32_TymoshchenkoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}