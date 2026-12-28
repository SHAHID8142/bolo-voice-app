package com.shahidul.bolo.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Direction A: "Expressive Acoustic Studio"
// Warm mineral neutral grounds, deep slate ink primary, and Acoustic Vermilion strictly for live voice capture.
val BoloLightColorScheme = lightColorScheme(
    primary = Color(0xFF182226),
    onPrimary = Color(0xFFF7F7F5),
    primaryContainer = Color(0xFFD8E6E4),
    onPrimaryContainer = Color(0xFF0E2A2D),
    secondary = Color(0xFF3E5659),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE4E4),
    onSecondaryContainer = Color(0xFF152326),
    tertiary = Color(0xFF9E5900),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFF0D6),
    onTertiaryContainer = Color(0xFF3B2000),
    background = Color(0xFFF5F4F0),
    onBackground = Color(0xFF141718),
    surface = Color(0xFFF5F4F0),
    onSurface = Color(0xFF141718),
    surfaceVariant = Color(0xFFE6E4DD),
    onSurfaceVariant = Color(0xFF555C5E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFECEBE5),
    surfaceContainer = Color(0xFFE6E4DD),
    surfaceContainerHigh = Color(0xFFDFDDD5),
    surfaceContainerHighest = Color(0xFFD7D4CB),
    outline = Color(0xFF707574),
    outlineVariant = Color(0xFFD2D0C8),
    error = Color(0xFFD9381E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDE6E1),
    onErrorContainer = Color(0xFF5E160B),
)

val BoloDarkColorScheme = darkColorScheme(
    primary = Color(0xFFEDF0EE),
    onPrimary = Color(0xFF111618),
    primaryContainer = Color(0xFF1F3639),
    onPrimaryContainer = Color(0xFFD2E9E7),
    secondary = Color(0xFFA6BDBE),
    onSecondary = Color(0xFF17282A),
    secondaryContainer = Color(0xFF263234),
    onSecondaryContainer = Color(0xFFDCE7E8),
    tertiary = Color(0xFFFFB85C),
    onTertiary = Color(0xFF472800),
    tertiaryContainer = Color(0xFF3F2700),
    onTertiaryContainer = Color(0xFFFFDFB5),
    background = Color(0xFF0E1010),
    onBackground = Color(0xFFECEEEB),
    surface = Color(0xFF0E1010),
    onSurface = Color(0xFFECEEEB),
    surfaceVariant = Color(0xFF252B2B),
    onSurfaceVariant = Color(0xFFA4AEAD),
    surfaceContainerLowest = Color(0xFF131616),
    surfaceContainerLow = Color(0xFF181C1C),
    surfaceContainer = Color(0xFF1E2323),
    surfaceContainerHigh = Color(0xFF252B2B),
    surfaceContainerHighest = Color(0xFF2E3535),
    outline = Color(0xFF6B7473),
    outlineVariant = Color(0xFF2D3535),
    error = Color(0xFFFF7B66),
    onError = Color(0xFF4E1208),
    errorContainer = Color(0xFF4A1912),
    onErrorContainer = Color(0xFFFFDAD2),
)

// Semantic voice & status accents reserved for active recording, limits, and permission state.
object BoloStatusColors {
    val AcousticVermilionLight = Color(0xFFD9381E)
    val AcousticVermilionDark = Color(0xFFFF7B66)
    val AcousticVermilionContainerLight = Color(0xFFFDE6E1)
    val AcousticVermilionContainerDark = Color(0xFF4A1912)
    val WarnAmberLight = Color(0xFF9E5900)
    val WarnAmberDark = Color(0xFFFFB85C)
    val WarnAmberContainerLight = Color(0xFFFFF0D6)
    val WarnAmberContainerDark = Color(0xFF3F2700)
    val SuccessLight = Color(0xFF166B43)
    val SuccessDark = Color(0xFF6FD49E)
    val SuccessContainerLight = Color(0xFFD9F2E4)
    val SuccessContainerDark = Color(0xFF103523)
}
