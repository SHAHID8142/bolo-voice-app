package com.shahidul.bolo.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

val LocalBoloDarkTheme = staticCompositionLocalOf { false }

@Composable
fun BoloTheme(
    themeMode: BoloThemeMode = BoloThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        BoloThemeMode.SYSTEM -> systemDark
        BoloThemeMode.LIGHT -> false
        BoloThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = remember(dynamicColor, useDark, context) {
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            useDark -> BoloDarkColorScheme
            else -> BoloLightColorScheme
        }
    }

    CompositionLocalProvider(LocalBoloDarkTheme provides useDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BoloTypography,
            content = content,
        )
    }
}
