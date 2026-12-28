package com.shahidul.bolo.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Calm, refined teal-slate ink identity (distinct from default purple Material templates).
// Warning & Recording tones are tuned for WCAG contrast in both Light and Dark surfaces.
val BoloLightColorScheme = lightColorScheme(
    primary = Color(0xFF0E5F66),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCEEAE8),
    onPrimaryContainer = Color(0xFF062C30),
    secondary = Color(0xFF476364),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE7E7),
    onSecondaryContainer = Color(0xFF1A2F30),
    tertiary = Color(0xFF8C5319),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE1C2),
    onTertiaryContainer = Color(0xFF311800),
    background = Color(0xFFF6F7F5),
    onBackground = Color(0xFF161A1A),
    surface = Color(0xFFF6F7F5),
    onSurface = Color(0xFF161A1A),
    surfaceVariant = Color(0xFFE3E7E5),
    onSurfaceVariant = Color(0xFF434D4D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F2F0),
    surfaceContainer = Color(0xFFEAEEEC),
    surfaceContainerHigh = Color(0xFFE4E9E7),
    surfaceContainerHighest = Color(0xFFDDE3E1),
    outline = Color(0xFF727C7B),
    outlineVariant = Color(0xFFC9D1CF),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFADAD6),
    onErrorContainer = Color(0xFF410E0B),
)

val BoloDarkColorScheme = darkColorScheme(
    primary = Color(0xFF7AD0D6),
    onPrimary = Color(0xFF00363B),
    primaryContainer = Color(0xFF114B51),
    onPrimaryContainer = Color(0xFFBDEFEF),
    secondary = Color(0xFFB4CCCC),
    onSecondary = Color(0xFF1F3536),
    secondaryContainer = Color(0xFF304849),
    onSecondaryContainer = Color(0xFFD2E5E5),
    tertiary = Color(0xFFF2BE87),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF693B08),
    onTertiaryContainer = Color(0xFFFFE0BE),
    background = Color(0xFF0F1313),
    onBackground = Color(0xFFE2E6E5),
    surface = Color(0xFF0F1313),
    onSurface = Color(0xFFE2E6E5),
    surfaceVariant = Color(0xFF283030),
    onSurfaceVariant = Color(0xFFBCC5C4),
    surfaceContainerLowest = Color(0xFF0A0D0D),
    surfaceContainerLow = Color(0xFF151A1A),
    surfaceContainer = Color(0xFF1A2020),
    surfaceContainerHigh = Color(0xFF222929),
    surfaceContainerHighest = Color(0xFF2A3232),
    outline = Color(0xFF889291),
    outlineVariant = Color(0xFF364040),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF7A1F19),
    onErrorContainer = Color(0xFFF9DEDC),
)

// Semantic status accents (not raw literals scattered in components)
object BoloStatusColors {
    val RecordActiveLight = Color(0xFFB3261E)
    val RecordActiveDark = Color(0xFFFF897D)
    val WarnAmberLight = Color(0xFF9A5B00)
    val WarnAmberDark = Color(0xFFFFC166)
    val WarnAmberContainerLight = Color(0xFFFFE9C4)
    val WarnAmberContainerDark = Color(0xFF4A2F00)
    val SuccessLight = Color(0xFF1B6B45)
    val SuccessDark = Color(0xFF7CD9A6)
    val SuccessContainerLight = Color(0xFFD5F1E0)
    val SuccessContainerDark = Color(0xFF0F3F28)
}
