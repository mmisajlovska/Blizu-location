package mk.ukim.finki.blizu.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Простор, големини и агли од токените на системот. */
object FinkiDimens {
    // spacing
    val Space1 = 4.dp
    val Space2 = 8.dp
    val Space3 = 12.dp
    val Space4 = 16.dp
    val Space5 = 24.dp
    val Space6 = 32.dp
    val Space7 = 48.dp

    // size
    val TargetMin = 56.dp      // најмала контрола на екраните на пациентот
    val TargetLarge = 72.dp    // SOS и главната акција
    val IconMd = 28.dp
    val IconLg = 40.dp
    val LogoFooterHeight = 40.dp
    val LogoSplashWidth = 280.dp

    // radius
    val RadiusSm = 8.dp
    val RadiusMd = 12.dp
    val RadiusLg = 20.dp
}

val FinkiShapes = Shapes(
    extraSmall = RoundedCornerShape(FinkiDimens.RadiusSm),
    small = RoundedCornerShape(FinkiDimens.RadiusSm),
    medium = RoundedCornerShape(FinkiDimens.RadiusMd),
    large = RoundedCornerShape(FinkiDimens.RadiusLg),
    extraLarge = RoundedCornerShape(FinkiDimens.RadiusLg),
)
