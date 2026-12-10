package kz.lakmus.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kz.lakmus.app.data.ThemeMode
import kz.lakmus.app.data.Verdict

/** Цвета лакмуса: безопасно / подозрительно / мошенничество. */
@Immutable
data class LitmusColors(
    val safe: Color,
    val warn: Color,
    val danger: Color,
    val safeContainer: Color,
    val warnContainer: Color,
    val dangerContainer: Color,
    val ai: Color,
    val aiContainer: Color,
) {
    fun of(v: Verdict) = when (v) {
        Verdict.SAFE -> safe
        Verdict.SUSPICIOUS -> warn
        Verdict.FRAUD -> danger
    }

    fun containerOf(v: Verdict) = when (v) {
        Verdict.SAFE -> safeContainer
        Verdict.SUSPICIOUS -> warnContainer
        Verdict.FRAUD -> dangerContainer
    }

    fun severity(s: Int) = when (s) {
        3 -> danger
        2 -> warn
        else -> safe
    }
}

private val LightLitmus = LitmusColors(
    safe = Color(0xFF1FA463), warn = Color(0xFFE0A000), danger = Color(0xFFE5484D),
    safeContainer = Color(0xFFE3F6EC), warnContainer = Color(0xFFFFF4D6), dangerContainer = Color(0xFFFDE7E8),
    ai = Color(0xFF6C4BE0), aiContainer = Color(0xFFEDE8FF),
)
private val DarkLitmus = LitmusColors(
    safe = Color(0xFF4CD38F), warn = Color(0xFFF5C842), danger = Color(0xFFFF6B6E),
    safeContainer = Color(0xFF173528), warnContainer = Color(0xFF3A3115), dangerContainer = Color(0xFF3F1C1F),
    ai = Color(0xFFB7A6FF), aiContainer = Color(0xFF2C2550),
)

val LocalLitmus = staticCompositionLocalOf { LightLitmus }

private val LightScheme = lightColorScheme(
    primary = Color(0xFF6C4BE0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE8FF),
    onPrimaryContainer = Color(0xFF241466),
    secondary = Color(0xFF5E5A72),
    secondaryContainer = Color(0xFFE6E1F5),
    onSecondaryContainer = Color(0xFF1C1930),
    background = Color(0xFFF7F6FB),
    onBackground = Color(0xFF1B1A22),
    surface = Color(0xFFF7F6FB),
    onSurface = Color(0xFF1B1A22),
    surfaceVariant = Color(0xFFECEAF3),
    onSurfaceVariant = Color(0xFF5F5C6E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF1EFF8),
    surfaceContainerHigh = Color(0xFFEBE9F3),
    surfaceContainerHighest = Color(0xFFE5E3EE),
    outline = Color(0xFFC9C6D6),
    outlineVariant = Color(0xFFE2E0EA),
    error = Color(0xFFE5484D),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFB7A6FF),
    onPrimary = Color(0xFF2A1A78),
    primaryContainer = Color(0xFF41309A),
    onPrimaryContainer = Color(0xFFE8E1FF),
    secondary = Color(0xFFC9C3DC),
    secondaryContainer = Color(0xFF39364A),
    onSecondaryContainer = Color(0xFFE6E1F5),
    background = Color(0xFF121118),
    onBackground = Color(0xFFE6E3EE),
    surface = Color(0xFF121118),
    onSurface = Color(0xFFE6E3EE),
    surfaceVariant = Color(0xFF2A2833),
    onSurfaceVariant = Color(0xFFADA9BC),
    surfaceContainerLowest = Color(0xFF0E0D13),
    surfaceContainerLow = Color(0xFF1C1A23),
    surfaceContainer = Color(0xFF211F29),
    surfaceContainerHigh = Color(0xFF2A2833),
    surfaceContainerHighest = Color(0xFF35333E),
    outline = Color(0xFF4A4757),
    outlineVariant = Color(0xFF34323D),
    error = Color(0xFFFF6B6E),
)

private val base = Typography()
private val AppTypography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(lineHeight = 24.sp),
    bodyMedium = base.bodyMedium.copy(lineHeight = 21.sp),
)

@Composable
fun LakmusTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalLitmus provides if (dark) DarkLitmus else LightLitmus) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = AppTypography,
            content = content,
        )
    }
}

object Litmus {
    val colors: LitmusColors
        @Composable get() = LocalLitmus.current
}

val MonoNumber = TextStyle(fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
