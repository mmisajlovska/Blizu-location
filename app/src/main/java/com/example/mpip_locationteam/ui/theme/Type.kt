package mk.ukim.finki.blizu.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Montserrat (SIL OFL 1.1) — res/font/montserrat_regular.ttf, res/font/montserrat_bold.ttf */
val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_bold, FontWeight.Bold),
)

private fun style(size: Int, line: Int, weight: FontWeight) = TextStyle(
    fontFamily = Montserrat,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
)

/**
 * Скала од системот (во sp, ја почитува системската големина на фонт):
 * display 40/48 · headline 28/36 · title 22/30 · body-lg 20/30 · body 18/26 · label 20/24 · caption 16/22
 */
val FinkiTypography = Typography(
    displayLarge = style(40, 48, FontWeight.Bold),
    displayMedium = style(40, 48, FontWeight.Bold),
    displaySmall = style(40, 48, FontWeight.Bold),          // display
    headlineLarge = style(28, 36, FontWeight.Bold),
    headlineMedium = style(28, 36, FontWeight.Bold),        // headline
    headlineSmall = style(28, 36, FontWeight.Bold),
    titleLarge = style(22, 30, FontWeight.Bold),            // title
    titleMedium = style(20, 26, FontWeight.Bold),
    titleSmall = style(18, 24, FontWeight.Bold),
    bodyLarge = style(20, 30, FontWeight.Normal),           // body-lg
    bodyMedium = style(18, 26, FontWeight.Normal),          // body
    bodySmall = style(16, 22, FontWeight.Normal),           // caption
    labelLarge = style(20, 24, FontWeight.Bold),            // label
    labelMedium = style(18, 24, FontWeight.Bold),
    labelSmall = style(16, 22, FontWeight.Bold),
)
