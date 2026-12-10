package mk.ukim.finki.blizu.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/**
 * Единствената тема за сите модули. Dynamic color (Material You) е намерно исклучен,
 * за сите тимови да ги имаат истите FINKI бои на секој уред.
 *
 * Тим 7 може да ја форсира темната тема за време на ноќна сесија: FinkiTheme(darkTheme = true) { … }
 */
@Composable
fun FinkiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val extra = if (darkTheme) FinkiDarkExtra else FinkiLightExtra
    CompositionLocalProvider(LocalFinkiExtraColors provides extra) {
        MaterialTheme(
            colorScheme = if (darkTheme) FinkiDarkColorScheme else FinkiLightColorScheme,
            typography = FinkiTypography,
            shapes = FinkiShapes,
            content = content,
        )
    }
}

/** Пристап до дополнителните бои: FinkiTheme.extra.statusOk итн. */
object FinkiTheme {
    val extra: FinkiExtraColors
        @Composable @ReadOnlyComposable
        get() = LocalFinkiExtraColors.current
}
