package mk.ukim.finki.blizu.core.designsystem

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ───────────────────────── Фокус ─────────────────────────

/** Рамка за фокус од 3dp во бојата `focus` (тастатура, прекинувачи, D-pad). */
@Composable
private fun Modifier.finkiFocusRing(interactionSource: MutableInteractionSource, shape: Shape): Modifier {
    val focused by interactionSource.collectIsFocusedAsState()
    return if (focused) this.border(3.dp, FinkiTheme.extra.focus, shape) else this
}

// ───────────────────────── Копчиња ─────────────────────────

@Composable
private fun FinkiButtonImpl(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    icon: ImageVector?,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    border: BorderStroke?,
    minHeight: Dp,
) {
    val extra = FinkiTheme.extra
    val shape = RoundedCornerShape(FinkiDimens.RadiusMd)
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = minHeight)
            .widthIn(min = FinkiDimens.TargetMin)
            .finkiFocusRing(interaction, shape),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = extra.surfaceSunken,
            disabledContentColor = extra.inkMuted,
        ),
        border = if (enabled) border else BorderStroke(2.dp, extra.border),
        contentPadding = PaddingValues(horizontal = FinkiDimens.Space5, vertical = FinkiDimens.Space3),
        interactionSource = interaction,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(FinkiDimens.IconMd))
            Spacer(Modifier.width(FinkiDimens.Space2))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/** Главната акција на екранот — една по екран. */
@Composable
fun FinkiPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) = FinkiButtonImpl(
    text, onClick, modifier, icon, enabled,
    containerColor = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
    border = null,
    minHeight = FinkiDimens.TargetMin,
)

/** Втора акција со полнење (на пр. „Одложи“). */
@Composable
fun FinkiSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) = FinkiButtonImpl(
    text, onClick, modifier, icon, enabled,
    containerColor = MaterialTheme.colorScheme.secondary,
    contentColor = MaterialTheme.colorScheme.onSecondary,
    border = null,
    minHeight = FinkiDimens.TargetMin,
)

/** Трета акција или „Откажи“. */
@Composable
fun FinkiOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) = FinkiButtonImpl(
    text, onClick, modifier, icon, enabled,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor = FinkiTheme.extra.link,
    border = BorderStroke(2.dp, FinkiTheme.extra.border),
    minHeight = FinkiDimens.TargetMin,
)

/** SOS и итни повици. Висина 72dp. */
@Composable
fun FinkiSosButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = Icons.Rounded.Call,
    enabled: Boolean = true,
) = FinkiButtonImpl(
    text, onClick, modifier, icon, enabled,
    containerColor = FinkiTheme.extra.danger,
    contentColor = FinkiTheme.extra.onDanger,
    border = null,
    minHeight = FinkiDimens.TargetLarge,
)

// ───────────────────────── Статус ─────────────────────────

/** Исходите од заедничкиот договор за набљудувања + отворен инцидент. Зборовите се фиксни. */
enum class ObservationStatus(val label: String) {
    NoConcern("Нема загриженост"),          // NO_CONFIGURED_CONCERN
    ReviewRequested("Потребна проверка"),   // REVIEW_REQUESTED
    UnableToAssess("Не може да се процени"),// UNABLE_TO_ASSESS
    Interrupted("Прекинато"),               // INTERRUPTED
    Incident("Потребна е помош"),           // отворен инцидент / SOS
}

@Composable
fun StatusBadge(status: ObservationStatus, modifier: Modifier = Modifier) {
    val x = FinkiTheme.extra
    val (fg, bg, icon) = when (status) {
        ObservationStatus.NoConcern -> Triple(x.statusOk, x.statusOkBg, Icons.Rounded.CheckCircle)
        ObservationStatus.ReviewRequested -> Triple(x.statusReview, x.statusReviewBg, Icons.Rounded.Warning)
        ObservationStatus.UnableToAssess -> Triple(x.statusUnknown, x.statusUnknownBg, Icons.Rounded.Info)
        ObservationStatus.Interrupted -> Triple(x.statusUnknown, x.statusUnknownBg, Icons.Rounded.Close)
        ObservationStatus.Incident -> Triple(x.danger, x.dangerBg, Icons.Rounded.Notifications)
    }
    Row(
        modifier = modifier
            .heightIn(min = 40.dp)
            .background(bg, RoundedCornerShape(percent = 50))
            .padding(start = FinkiDimens.Space3, end = FinkiDimens.Space4, top = 6.dp, bottom = 6.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FinkiDimens.Space2),
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(FinkiDimens.IconMd))
        Text(status.label, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

// ───────────────────────── Плочка и картичка ─────────────────────────

/** Голема плочка за почетниот екран на пациентот (мрежа од 2 колони). */
@Composable
fun ActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emergency: Boolean = false,
) {
    val x = FinkiTheme.extra
    val shape = RoundedCornerShape(FinkiDimens.RadiusLg)
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        modifier = modifier.finkiFocusRing(interaction, shape),
        shape = shape,
        color = if (emergency) x.danger else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (emergency) x.onDanger else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(2.dp, if (emergency) x.danger else x.border),
        shadowElevation = if (emergency) 0.dp else 1.dp,
        interactionSource = interaction,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 136.dp)
                .padding(FinkiDimens.Space3),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (emergency) x.onDanger else x.link,
                modifier = Modifier.size(FinkiDimens.IconLg),
            )
            Spacer(Modifier.height(FinkiDimens.Space4))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Картичка за набљудување, потсетник или инцидент. */
@Composable
fun InfoCard(
    status: ObservationStatus,
    title: String,
    body: String,
    meta: String,
    modifier: Modifier = Modifier,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val x = FinkiTheme.extra
    val incident = status == ObservationStatus.Incident
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(FinkiDimens.RadiusMd),
        color = if (incident) x.dangerBg else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (incident) 2.dp else 1.dp, if (incident) x.danger else x.divider),
        shadowElevation = if (incident) 0.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(FinkiDimens.Space4),
            verticalArrangement = Arrangement.spacedBy(FinkiDimens.Space3),
        ) {
            StatusBadge(status)
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Text(body, style = MaterialTheme.typography.bodyMedium)
            Text(meta, style = MaterialTheme.typography.bodySmall, color = x.inkMuted)
            if (actions != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(FinkiDimens.Space4), content = actions)
            }
        }
    }
}

// ───────────────────────── Лого, подножје, почетен екран ─────────────────────────

/** Знакот на Близу. Ја следи темата на FinkiTheme (и кога темната тема е форсирана). */
@Composable
fun BlizuMark(
    modifier: Modifier = Modifier.size(120.dp),
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(if (FinkiTheme.extra.isDark) R.drawable.blizu_mark_dark else R.drawable.blizu_mark),
        contentDescription = contentDescription,
        modifier = modifier,
    )
}

const val FINKI_LOGO_DESCRIPTION =
    "Лого на ФИНКИ – Факултет за информатички науки и компјутерско инженерство, " +
        "Универзитет „Св. Кирил и Методиј“ во Скопје"

/** Однос ширина/висина на finki_logo.png (3534 × 600). */
private const val LOGO_ASPECT = 3534f / 600f

/** Логото на ФИНКИ на светла плочка (`logo-plate`), во оригиналните бои. */
@Composable
fun FinkiLogo(
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier.width(FinkiDimens.LogoSplashWidth).aspectRatio(LOGO_ASPECT),
) {
    Box(
        modifier
            .background(FinkiTheme.extra.logoPlate, RoundedCornerShape(FinkiDimens.RadiusMd))
            .padding(FinkiDimens.Space3),
    ) {
        Image(
            painter = painterResource(R.drawable.finki_logo),
            contentDescription = FINKI_LOGO_DESCRIPTION,
            modifier = imageModifier,
        )
    }
}

/** Подножје за „За апликацијата“, „Поставки“, најава и почетниот екран на негувателот. */
@Composable
fun FinkiFooter(modifier: Modifier = Modifier) {
    val x = FinkiTheme.extra
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(color = x.divider)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(x.surfaceSunken)
                .padding(horizontal = FinkiDimens.Space5, vertical = FinkiDimens.Space4),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(FinkiDimens.Space2),
        ) {
            FinkiLogo(
                imageModifier = Modifier
                    .height(FinkiDimens.LogoFooterHeight)
                    .aspectRatio(LOGO_ASPECT, matchHeightConstraintsFirst = true),
            )
            Text(
                "Студентски проект · ФИНКИ, УКИМ",
                style = MaterialTheme.typography.bodySmall,
                color = x.inkMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Почетен екран: знакот и името Близу, модулот на тимот и логото на ФИНКИ при дното.
 * Прикажувајте го само додека апликацијата навистина се вчитува.
 */
@Composable
fun FinkiSplashScreen(
    moduleName: String?,
    modifier: Modifier = Modifier,
    appName: String = "Близу",
    showProgress: Boolean = false,
) {
    val x = FinkiTheme.extra
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = FinkiDimens.Space5, vertical = FinkiDimens.Space7),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            BlizuMark(Modifier.size(120.dp))
            Spacer(Modifier.height(FinkiDimens.Space4))
            Text(
                appName,
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            if (moduleName != null) {
                Spacer(Modifier.height(FinkiDimens.Space2))
                Text(moduleName, style = MaterialTheme.typography.bodyLarge, color = x.inkMuted, textAlign = TextAlign.Center)
            }
            if (showProgress) {
                Spacer(Modifier.height(FinkiDimens.Space5))
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(FinkiDimens.Space2))
                Text("Се вчитува…", style = MaterialTheme.typography.bodyMedium, color = x.inkMuted)
            }
            Spacer(Modifier.weight(1f))
            FinkiLogo()
            Spacer(Modifier.height(FinkiDimens.Space3))
            Text(
                "Мобилни платформи и програмирање",
                style = MaterialTheme.typography.bodySmall,
                color = x.inkMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// ───────────────────────── Прегледи (Android Studio) ─────────────────────────

@Preview(name = "Splash – светла", widthDp = 360, heightDp = 640)
@Preview(name = "Splash – темна", widthDp = 360, heightDp = 640, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SplashPreview() = FinkiTheme { FinkiSplashScreen(moduleName = "Потсетници и известувања") }

@Preview(name = "Компоненти – светла", widthDp = 360)
@Preview(name = "Компоненти – темна", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ComponentsPreview() = FinkiTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(Modifier.padding(FinkiDimens.Space5), verticalArrangement = Arrangement.spacedBy(FinkiDimens.Space4)) {
            FinkiPrimaryButton("Го зедов лекот", onClick = {})
            FinkiOutlinedButton("Подоцна", onClick = {})
            FinkiSosButton("Повикај помош", onClick = {})
            StatusBadge(ObservationStatus.ReviewRequested)
            InfoCard(
                status = ObservationStatus.NoConcern,
                title = "Ноќна проверка",
                body = "Камерата и микрофонот снимаа 2 минути.",
                meta = "10 декември, 02:30 · Тим 7",
            )
            FinkiFooter()
        }
    }
}
