package com.shahidul.bolo

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.shahidul.bolo.ui.preview.PreviewShowcaseScreen
import com.shahidul.bolo.ui.theme.BoloTheme
import com.shahidul.bolo.ui.theme.BoloThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            var themeMode by rememberSaveable { mutableStateOf(BoloThemeMode.SYSTEM) }
            var dynamicColor by rememberSaveable { mutableStateOf(true) }
            val systemDark = isSystemInDarkTheme()
            val useDark = when (themeMode) {
                BoloThemeMode.SYSTEM -> systemDark
                BoloThemeMode.LIGHT -> false
                BoloThemeMode.DARK -> true
            }

            // Keep status & navigation bar icons readable whenever System/Light/Dark switches.
            LaunchedEffect(useDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
            }

            BoloTheme(
                themeMode = themeMode,
                dynamicColor = dynamicColor,
            ) {
                PreviewShowcaseScreen(
                    themeMode = themeMode,
                    dynamicColor = dynamicColor,
                    onThemeModeChange = { themeMode = it },
                    onDynamicColorChange = { dynamicColor = it },
                )
            }
        }
    }
}
