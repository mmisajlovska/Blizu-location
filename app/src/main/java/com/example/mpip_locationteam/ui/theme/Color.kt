package mk.ukim.finki.blizu.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** FINKI палета — точни вредности. Не додавајте бои надвор од овој систем. */
object FinkiPalette {
    val Cream = Color(0xFFFFFEF7)
    val Purple = Color(0xFF381969)
    val Ink = Color(0xFF1F1F1F)
    val Indigo = Color(0xFF303184)
    val Blue = Color(0xFF2993D1)   // само фокус, икони, илустрации, текст ≥ 24sp
    val Steel = Color(0xFF4380B6)  // само декоративно (графикони, напредок)
    val Navy = Color(0xFF334E8A)
}

/** Семантички бои што Material 3 ги нема (статуси, лого, фокус). */
@Immutable
data class FinkiExtraColors(
    val isDark: Boolean,
    val surfaceSunken: Color,
    val inkMuted: Color,
    val border: Color,
    val divider: Color,
    val link: Color,
    val focus: Color,
    val logoPlate: Color,
    val statusOk: Color,
    val statusOkBg: Color,
    val statusReview: Color,
    val statusReviewBg: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerBg: Color,
    val statusUnknown: Color,
    val statusUnknownBg: Color,
)

val FinkiLightExtra = FinkiExtraColors(
    isDark = false,
    surfaceSunken = Color(0xFFF6F3EA),
    inkMuted = Color(0xFF4A4858),
    border = Color(0xFF7D7A88),
    divider = Color(0xFFE4E0D2),
    link = FinkiPalette.Indigo,
    focus = FinkiPalette.Blue,
    logoPlate = FinkiPalette.Cream,
    statusOk = FinkiPalette.Navy,
    statusOkBg = Color(0xFFE6EDF8),
    statusReview = Color(0xFF8A4B00),
    statusReviewBg = Color(0xFFFDE7C2),
    danger = Color(0xFFB3261E),
    onDanger = FinkiPalette.Cream,
    dangerBg = Color(0xFFFBE3E1),
    statusUnknown = Color(0xFF4A4858),
    statusUnknownBg = Color(0xFFECEBEF),
)

val FinkiDarkExtra = FinkiExtraColors(
    isDark = true,
    surfaceSunken = Color(0xFF0F0C1F),
    inkMuted = Color(0xFFC9C6D9),
    border = Color(0xFF8A86A3),
    divider = Color(0xFF2E2750),
    link = Color(0xFF8EC5EA),
    focus = FinkiPalette.Blue,
    logoPlate = FinkiPalette.Cream,
    statusOk = Color(0xFFA9C4F5),
    statusOkBg = Color(0xFF1F2A4A),
    statusReview = Color(0xFFF2B866),
    statusReviewBg = Color(0xFF3A2A10),
    danger = Color(0xFFFFB4AB),
    onDanger = Color(0xFF16122B),
    dangerBg = Color(0xFF3D1714),
    statusUnknown = Color(0xFFC9C6D9),
    statusUnknownBg = Color(0xFF2A2540),
)

val FinkiLightColorScheme: ColorScheme = lightColorScheme(
    primary = FinkiPalette.Purple,
    onPrimary = FinkiPalette.Cream,
    secondary = FinkiPalette.Navy,
    onSecondary = FinkiPalette.Cream,
    tertiary = FinkiPalette.Indigo,
    onTertiary = FinkiPalette.Cream,
    background = FinkiPalette.Cream,
    onBackground = FinkiPalette.Ink,
    surface = FinkiPalette.Cream,
    onSurface = FinkiPalette.Ink,
    surfaceVariant = Color(0xFFF6F3EA),
    onSurfaceVariant = Color(0xFF4A4858),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF6F3EA),
    surfaceContainerHighest = Color(0xFFF6F3EA),
    outline = Color(0xFF7D7A88),
    outlineVariant = Color(0xFFE4E0D2),
    error = Color(0xFFB3261E),
    onError = FinkiPalette.Cream,
    errorContainer = Color(0xFFFBE3E1),
    onErrorContainer = Color(0xFFB3261E),
)

val FinkiDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF8EC5EA),
    onPrimary = Color(0xFF16122B),
    secondary = Color(0xFFC9D6F2),
    onSecondary = Color(0xFF16122B),
    tertiary = Color(0xFF8EC5EA),
    onTertiary = Color(0xFF16122B),
    background = Color(0xFF16122B),
    onBackground = FinkiPalette.Cream,
    surface = Color(0xFF16122B),
    onSurface = FinkiPalette.Cream,
    surfaceVariant = Color(0xFF0F0C1F),
    onSurfaceVariant = Color(0xFFC9C6D9),
    surfaceContainerLowest = Color(0xFF0F0C1F),
    surfaceContainerLow = Color(0xFF221C3D),
    surfaceContainer = Color(0xFF221C3D),
    surfaceContainerHigh = Color(0xFF221C3D),
    surfaceContainerHighest = Color(0xFF2A2540),
    outline = Color(0xFF8A86A3),
    outlineVariant = Color(0xFF2E2750),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF16122B),
    errorContainer = Color(0xFF3D1714),
    onErrorContainer = Color(0xFFFFB4AB),
)

val LocalFinkiExtraColors = staticCompositionLocalOf { FinkiLightExtra }
