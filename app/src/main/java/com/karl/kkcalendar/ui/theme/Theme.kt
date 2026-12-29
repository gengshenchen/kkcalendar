package com.karl.kkcalendar.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.karl.kkcalendar.domain.model.ThemeMode

/**
 * KK Calendar 专属视觉体系 —— 「原研哉 · 素白极简 × Google Material 3 高可读双模式」
 * 亮色：素白 (#FAFAFA) + 纯白表面 (#FFFFFF) + 浓墨黑 (#1B1B1B) + 高可读次字 (#5F5F5A) + 朱砂红 (#B84A3E)
 * 暗夜：抬升暖黑纸 (#161615) + 卡片层 (#232321) + 容器层 (#2F2F2C) + 白墨主字 (#F5F5F0) + 暖灰次字 (#C2C2BC) + 亮朱红 (#EA7F72)
 */
@Immutable
data class CalendarSemanticColors(
    val restBadgeBg: Color,
    val restBadgeText: Color,
    val workBadgeBg: Color,
    val workBadgeText: Color,
    val festivalText: Color,
    val solarTermText: Color,
    val weekendText: Color,
    val mutedDayText: Color,
    val yiBadgeBg: Color,
    val yiBadgeText: Color,
    val yiAccent: Color,
    val jiBadgeBg: Color,
    val jiBadgeText: Color,
    val jiAccent: Color,
    val cardBorder: Color,
    val hairline: Color,
    val navBg: Color,
    val todayRing: Color,
    val selectionFill: Color,
    val selectionBorder: Color,
    val useSerifTitle: Boolean
)

internal val KenyaHaraLightScheme = lightColorScheme(
    primary = Color(0xFFB84A3E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6EBE9),
    onPrimaryContainer = Color(0xFF69231C),
    secondary = Color(0xFF476B5E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7F0EC),
    onSecondaryContainer = Color(0xFF1D352C),
    tertiary = Color(0xFF476B5E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE7F0EC),
    onTertiaryContainer = Color(0xFF1D352C),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF1B1B1B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1B1B),
    surfaceVariant = Color(0xFFF0F0EC),
    onSurfaceVariant = Color(0xFF5F5F5A),
    outline = Color(0xFFCACAC4),
    outlineVariant = Color(0xFFE6E6E1),
    error = Color(0xFFB84A3E),
    errorContainer = Color(0xFFF6EBE9),
    onErrorContainer = Color(0xFF69231C)
)

internal val KenyaHaraDarkScheme = darkColorScheme(
    primary = Color(0xFFEA7F72),
    onPrimary = Color(0xFF1A100F),
    primaryContainer = Color(0xFF422623),
    onPrimaryContainer = Color(0xFFFBE0DC),
    secondary = Color(0xFF94BAAB),
    onSecondary = Color(0xFF111D18),
    secondaryContainer = Color(0xFF24352E),
    onSecondaryContainer = Color(0xFFD8EDE4),
    tertiary = Color(0xFF94BAAB),
    onTertiary = Color(0xFF111D18),
    tertiaryContainer = Color(0xFF24352E),
    onTertiaryContainer = Color(0xFFD8EDE4),
    background = Color(0xFF161615),
    onBackground = Color(0xFFF5F5F0),
    surface = Color(0xFF232321),
    onSurface = Color(0xFFF5F5F0),
    surfaceVariant = Color(0xFF2F2F2C),
    onSurfaceVariant = Color(0xFFC2C2BC),
    outline = Color(0xFF5E5E58),
    outlineVariant = Color(0xFF3A3A36),
    error = Color(0xFFEA7F72),
    errorContainer = Color(0xFF422623),
    onErrorContainer = Color(0xFFFBE0DC)
)

private val LightSemantics = CalendarSemanticColors(
    restBadgeBg = Color(0x16B84A3E),
    restBadgeText = Color(0xFFB84A3E),
    workBadgeBg = Color(0x145F5F5A),
    workBadgeText = Color(0xFF5F5F5A),
    festivalText = Color(0xFFB84A3E),
    solarTermText = Color(0xFF476B5E),
    weekendText = Color(0xFFA64B41),
    mutedDayText = Color(0xFFA6A69F),
    yiBadgeBg = Color(0x18476B5E),
    yiBadgeText = Color(0xFF476B5E),
    yiAccent = Color(0xFF476B5E),
    jiBadgeBg = Color(0x18B84A3E),
    jiBadgeText = Color(0xFFB84A3E),
    jiAccent = Color(0xFFB84A3E),
    cardBorder = Color(0xFFE6E6E1),
    hairline = Color(0xFFE6E6E1),
    navBg = Color(0xFFFFFFFF),
    todayRing = Color(0xFFB84A3E),
    selectionFill = Color(0x0FB84A3E),
    selectionBorder = Color(0xFFB84A3E),
    useSerifTitle = false
)

private val DarkSemantics = CalendarSemanticColors(
    restBadgeBg = Color(0x24EA7F72),
    restBadgeText = Color(0xFFEA7F72),
    workBadgeBg = Color(0x22C2C2BC),
    workBadgeText = Color(0xFFC2C2BC),
    festivalText = Color(0xFFEA7F72),
    solarTermText = Color(0xFF94BAAB),
    weekendText = Color(0xFFE08C82),
    mutedDayText = Color(0xFF80807A),
    yiBadgeBg = Color(0x2494BAAB),
    yiBadgeText = Color(0xFF94BAAB),
    yiAccent = Color(0xFF94BAAB),
    jiBadgeBg = Color(0x24EA7F72),
    jiBadgeText = Color(0xFFEA7F72),
    jiAccent = Color(0xFFEA7F72),
    cardBorder = Color(0xFF363632),
    hairline = Color(0xFF3A3A36),
    navBg = Color(0xFF1C1C1A),
    todayRing = Color(0xFFEA7F72),
    selectionFill = Color(0x1AEA7F72),
    selectionBorder = Color(0xFFEA7F72),
    useSerifTitle = false
)

val LocalCalendarColors = staticCompositionLocalOf { LightSemantics }

private val KenyaHaraTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 22.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 28.sp,
        letterSpacing = 0.6.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 19.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 25.sp,
        letterSpacing = 0.4.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.5.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 22.sp,
        letterSpacing = 0.3.sp
    ),
    titleSmall = TextStyle(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 19.sp,
        letterSpacing = 0.25.sp
    ),
    bodyLarge = TextStyle(
        fontSize = 14.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 22.sp,
        letterSpacing = 0.25.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 17.sp,
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 18.sp,
        letterSpacing = 0.35.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp
    ),
    labelSmall = TextStyle(
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

private fun dynamicSemanticsFrom(
    colorScheme: ColorScheme,
    isDark: Boolean
): CalendarSemanticColors = CalendarSemanticColors(
    restBadgeBg = colorScheme.primaryContainer,
    restBadgeText = colorScheme.primary,
    workBadgeBg = colorScheme.surfaceVariant,
    workBadgeText = colorScheme.onSurfaceVariant,
    festivalText = colorScheme.primary,
    solarTermText = colorScheme.tertiary,
    weekendText = colorScheme.primary,
    mutedDayText = colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
    yiBadgeBg = colorScheme.tertiaryContainer,
    yiBadgeText = colorScheme.onTertiaryContainer,
    yiAccent = colorScheme.tertiary,
    jiBadgeBg = colorScheme.primaryContainer,
    jiBadgeText = colorScheme.onPrimaryContainer,
    jiAccent = colorScheme.primary,
    cardBorder = colorScheme.outlineVariant,
    hairline = colorScheme.outlineVariant,
    navBg = colorScheme.surfaceContainer,
    todayRing = colorScheme.primary,
    selectionFill = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.65f),
    selectionBorder = colorScheme.primary,
    useSerifTitle = false
)

@Composable
fun KkCalendarTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme: ColorScheme
    val semantics: CalendarSemanticColors
    if (useDynamic) {
        val context = LocalContext.current
        val raw = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        colorScheme = if (isDark) {
            raw.copy(
                background = raw.surface,
                surface = raw.surfaceContainer,
                surfaceVariant = raw.surfaceContainerHigh
            )
        } else {
            raw.copy(
                background = raw.surfaceContainerLow,
                surface = raw.surfaceContainerLowest,
                surfaceVariant = raw.surfaceContainerHigh
            )
        }
        semantics = dynamicSemanticsFrom(colorScheme, isDark)
    } else {
        colorScheme = if (isDark) KenyaHaraDarkScheme else KenyaHaraLightScheme
        semantics = if (isDark) DarkSemantics else LightSemantics
    }

    CompositionLocalProvider(LocalCalendarColors provides semantics) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KenyaHaraTypography,
            content = content
        )
    }
}
