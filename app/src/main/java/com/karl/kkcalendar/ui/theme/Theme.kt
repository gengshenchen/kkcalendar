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
import com.karl.kkcalendar.domain.model.AccentPreset
import com.karl.kkcalendar.domain.model.ThemeMode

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
    val jiBadgeBg: Color,
    val jiBadgeText: Color,
    val cardBorder: Color,
    val hairline: Color,
    val navBg: Color,
    val todayRing: Color,
    val selectionFill: Color,
    val selectionBorder: Color,
    val useSerifTitle: Boolean
)

private data class ArtistPalette(
    val scheme: ColorScheme,
    val semantics: CalendarSemanticColors
)

private fun buildArtistPalette(preset: AccentPreset, isDark: Boolean): ArtistPalette {
    return when (preset) {
        AccentPreset.MORANDI, AccentPreset.DYNAMIC -> if (!isDark) {
            // 方案四亮色：石膏鼠尾草
            val bg = Color(0xFFF5F1EB)
            val card = Color(0xFFFBF9F5)
            val text = Color(0xFF3A3531)
            val sub = Color(0xFF958D84)
            val muted = Color(0xFFC8C1B8)
            val sage = Color(0xFF6D8276)
            val terracotta = Color(0xFFB57367)
            val divider = Color(0xFFE8E2D9)
            ArtistPalette(
                scheme = lightColorScheme(
                    primary = sage,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFE5ECE7),
                    onPrimaryContainer = Color(0xFF2D3C34),
                    secondary = terracotta,
                    onSecondary = Color.White,
                    secondaryContainer = Color(0xFFE5ECE7),
                    onSecondaryContainer = Color(0xFF2D3C34),
                    background = bg,
                    onBackground = text,
                    surface = card,
                    onSurface = text,
                    surfaceVariant = Color(0xFFEDE8E0),
                    onSurfaceVariant = sub,
                    outline = Color(0xFFD9D2C8),
                    outlineVariant = divider,
                    error = Color(0xFFB55D52),
                    errorContainer = Color(0xFFF6E6E3),
                    onErrorContainer = Color(0xFF6E2D26)
                ),
                semantics = CalendarSemanticColors(
                    restBadgeBg = Color(0x1AB57367),
                    restBadgeText = terracotta,
                    workBadgeBg = Color(0x186A645E),
                    workBadgeText = Color(0xFF7B746C),
                    festivalText = terracotta,
                    solarTermText = sage,
                    weekendText = terracotta,
                    mutedDayText = muted,
                    yiBadgeBg = Color(0x1A6D8276),
                    yiBadgeText = sage,
                    jiBadgeBg = Color(0x1AB57367),
                    jiBadgeText = terracotta,
                    cardBorder = Color(0x0D3A3531),
                    hairline = divider,
                    navBg = Color(0xFFF8F5F0),
                    todayRing = sage,
                    selectionFill = sage.copy(alpha = 0.14f),
                    selectionBorder = Color.Transparent,
                    useSerifTitle = true
                )
            )
        } else {
            // 方案四暗夜：暮色陶土
            val bg = Color(0xFF171513)
            val card = Color(0xFF201D1A)
            val text = Color(0xFFEDE7DF)
            val sub = Color(0xFF8D857C)
            val muted = Color(0xFF4F4A44)
            val sage = Color(0xFF93AE9E)
            val terracotta = Color(0xFFCF8D81)
            val divider = Color(0xFF2C2824)
            ArtistPalette(
                scheme = darkColorScheme(
                    primary = sage,
                    onPrimary = Color(0xFF161D19),
                    primaryContainer = Color(0xFF25302A),
                    onPrimaryContainer = Color(0xFFD5E6DC),
                    secondary = terracotta,
                    onSecondary = Color(0xFF261714),
                    secondaryContainer = Color(0xFF25302A),
                    onSecondaryContainer = Color(0xFFD5E6DC),
                    background = bg,
                    onBackground = text,
                    surface = card,
                    onSurface = text,
                    surfaceVariant = Color(0xFF292521),
                    onSurfaceVariant = sub,
                    outline = Color(0xFF453F39),
                    outlineVariant = divider,
                    error = Color(0xFFDC867A),
                    errorContainer = Color(0xFF3E2420),
                    onErrorContainer = Color(0xFFF7D6D0)
                ),
                semantics = CalendarSemanticColors(
                    restBadgeBg = Color(0x22CF8D81),
                    restBadgeText = terracotta,
                    workBadgeBg = Color(0x228D857C),
                    workBadgeText = sub,
                    festivalText = terracotta,
                    solarTermText = sage,
                    weekendText = terracotta,
                    mutedDayText = muted,
                    yiBadgeBg = Color(0x2293AE9E),
                    yiBadgeText = sage,
                    jiBadgeBg = Color(0x22CF8D81),
                    jiBadgeText = terracotta,
                    cardBorder = Color(0x10EDE7DF),
                    hairline = divider,
                    navBg = Color(0xFF1B1816),
                    todayRing = sage,
                    selectionFill = sage.copy(alpha = 0.16f),
                    selectionBorder = Color.Transparent,
                    useSerifTitle = true
                )
            )
        }

        AccentPreset.WU_GUANZHONG -> if (!isDark) {
            // 方案一亮色：粉墙黛瓦与朱砂点睛
            val bg = Color(0xFFF9F7F3)
            val card = Color(0xFFFFFFFF)
            val text = Color(0xFF282A2C)
            val sub = Color(0xFF8B8F8C)
            val muted = Color(0xFFC5C2BC)
            val vermilion = Color(0xFFC2493A)
            val bamboo = Color(0xFF467969)
            val divider = Color(0xFFECE8E0)
            ArtistPalette(
                scheme = lightColorScheme(
                    primary = vermilion,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFF8E7E4),
                    onPrimaryContainer = Color(0xFF6B2219),
                    secondary = bamboo,
                    onSecondary = Color.White,
                    secondaryContainer = Color(0xFFF8E7E4),
                    onSecondaryContainer = Color(0xFF6B2219),
                    background = bg,
                    onBackground = text,
                    surface = card,
                    onSurface = text,
                    surfaceVariant = Color(0xFFF1EDE6),
                    onSurfaceVariant = sub,
                    outline = Color(0xFFDAD5CC),
                    outlineVariant = divider
                ),
                semantics = CalendarSemanticColors(
                    restBadgeBg = Color(0x18C2493A),
                    restBadgeText = vermilion,
                    workBadgeBg = Color(0x165A5E61),
                    workBadgeText = Color(0xFF6D7174),
                    festivalText = vermilion,
                    solarTermText = bamboo,
                    weekendText = Color(0xFFB85C50),
                    mutedDayText = muted,
                    yiBadgeBg = Color(0x18467969),
                    yiBadgeText = bamboo,
                    jiBadgeBg = Color(0x18C2493A),
                    jiBadgeText = vermilion,
                    cardBorder = Color(0x0A282A2C),
                    hairline = divider,
                    navBg = Color(0xFFFAF8F5),
                    todayRing = vermilion,
                    selectionFill = vermilion.copy(alpha = 0.09f),
                    selectionBorder = vermilion,
                    useSerifTitle = true
                )
            )
        } else {
            // 方案一暗夜：夜雨玄墨
            val bg = Color(0xFF121314)
            val card = Color(0xFF1A1B1D)
            val text = Color(0xFFEAE7E0)
            val sub = Color(0xFF838886)
            val muted = Color(0xFF4A4D4E)
            val vermilion = Color(0xFFDE6E5E)
            val bamboo = Color(0xFF75AE9B)
            val divider = Color(0xFF26282A)
            ArtistPalette(
                scheme = darkColorScheme(
                    primary = vermilion,
                    onPrimary = Color(0xFF1E1210),
                    primaryContainer = Color(0xFF3A211E),
                    onPrimaryContainer = Color(0xFFFAD8D2),
                    secondary = bamboo,
                    onSecondary = Color(0xFF11201B),
                    secondaryContainer = Color(0xFF3A211E),
                    onSecondaryContainer = Color(0xFFFAD8D2),
                    background = bg,
                    onBackground = text,
                    surface = card,
                    onSurface = text,
                    surfaceVariant = Color(0xFF242628),
                    onSurfaceVariant = sub,
                    outline = Color(0xFF3F4245),
                    outlineVariant = divider
                ),
                semantics = CalendarSemanticColors(
                    restBadgeBg = Color(0x24DE6E5E),
                    restBadgeText = vermilion,
                    workBadgeBg = Color(0x22838886),
                    workBadgeText = sub,
                    festivalText = vermilion,
                    solarTermText = bamboo,
                    weekendText = Color(0xFFC97D72),
                    mutedDayText = muted,
                    yiBadgeBg = Color(0x2275AE9B),
                    yiBadgeText = bamboo,
                    jiBadgeBg = Color(0x22DE6E5E),
                    jiBadgeText = vermilion,
                    cardBorder = Color(0x0DFFFFFF),
                    hairline = divider,
                    navBg = Color(0xFF151618),
                    todayRing = vermilion,
                    selectionFill = vermilion.copy(alpha = 0.14f),
                    selectionBorder = vermilion,
                    useSerifTitle = true
                )
            )
        }

        AccentPreset.SONG_RUYAO -> if (!isDark) {
            // 方案二亮色：汝窑天青
            val bg = Color(0xFFF5F3EC)
            val card = Color(0xFFFCFBF7)
            val text = Color(0xFF2D3838)
            val sub = Color(0xFF828E8D)
            val muted = Color(0xFFC1C3BC)
            val celadon = Color(0xFF557D82)
            val moss = Color(0xFF587D6B)
            val seal = Color(0xFFB55D50)
            val divider = Color(0xFFE5E2D9)
            ArtistPalette(
                scheme = lightColorScheme(
                    primary = celadon,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFE1ECEE),
                    onPrimaryContainer = Color(0xFF1E373A),
                    secondary = moss,
                    onSecondary = Color.White,
                    secondaryContainer = Color(0xFFE1ECEE),
                    onSecondaryContainer = Color(0xFF1E373A),
                    background = bg,
                    onBackground = text,
                    surface = card,
                    onSurface = text,
                    surfaceVariant = Color(0xFFEBE8DF),
                    onSurfaceVariant = sub,
                    outline = Color(0xFFD5D2C7),
                    outlineVariant = divider
                ),
                semantics = CalendarSemanticColors(
                    restBadgeBg = Color(0x18B55D50),
                    restBadgeText = seal,
                    workBadgeBg = Color(0x165A6666),
                    workBadgeText = Color(0xFF6B7878),
                    festivalText = seal,
                    solarTermText = moss,
                    weekendText = seal,
                    mutedDayText = muted,
                    yiBadgeBg = Color(0x18587D6B),
                    yiBadgeText = moss,
                    jiBadgeBg = Color(0x18B55D50),
                    jiBadgeText = seal,
                    cardBorder = Color(0x14557D82),
                    hairline = divider,
                    navBg = Color(0xFFF8F6F0),
                    todayRing = celadon,
                    selectionFill = celadon.copy(alpha = 0.13f),
                    selectionBorder = Color.Transparent,
                    useSerifTitle = true
                )
            )
        } else {
            // 方案二暗夜：青瓷寒山
            val bg = Color(0xFF111617)
            val card = Color(0xFF182022)
            val text = Color(0xFFE7ECEB)
            val sub = Color(0xFF7E8F90)
            val muted = Color(0xFF445153)
            val celadon = Color(0xFF80AEB3)
            val moss = Color(0xFF7DB098)
            val seal = Color(0xFFD48073)
            val divider = Color(0xFF232E30)
            ArtistPalette(
                scheme = darkColorScheme(
                    primary = celadon,
                    onPrimary = Color(0xFF0F1C1E),
                    primaryContainer = Color(0xFF1F3033),
                    onPrimaryContainer = Color(0xFFD0E6E8),
                    secondary = moss,
                    onSecondary = Color(0xFF102019),
                    secondaryContainer = Color(0xFF1F3033),
                    onSecondaryContainer = Color(0xFFD0E6E8),
                    background = bg,
                    onBackground = text,
                    surface = card,
                    onSurface = text,
                    surfaceVariant = Color(0xFF212B2D),
                    onSurfaceVariant = sub,
                    outline = Color(0xFF39494C),
                    outlineVariant = divider
                ),
                semantics = CalendarSemanticColors(
                    restBadgeBg = Color(0x24D48073),
                    restBadgeText = seal,
                    workBadgeBg = Color(0x227E8F90),
                    workBadgeText = sub,
                    festivalText = seal,
                    solarTermText = moss,
                    weekendText = seal,
                    mutedDayText = muted,
                    yiBadgeBg = Color(0x227DB098),
                    yiBadgeText = moss,
                    jiBadgeBg = Color(0x22D48073),
                    jiBadgeText = seal,
                    cardBorder = Color(0x1780AEB3),
                    hairline = divider,
                    navBg = Color(0xFF141A1C),
                    todayRing = celadon,
                    selectionFill = celadon.copy(alpha = 0.16f),
                    selectionBorder = Color.Transparent,
                    useSerifTitle = true
                )
            )
        }

        AccentPreset.KENYA_HARA -> if (!isDark) {
            // 方案三亮色：原研哉素白
            val bg = Color(0xFFFAFAFA)
            val card = Color(0xFFFFFFFF)
            val text = Color(0xFF1F1F1F)
            val sub = Color(0xFF959590)
            val muted = Color(0xFFCDCDC7)
            val red = Color(0xFFB84A3E)
            val green = Color(0xFF537568)
            val divider = Color(0xFFECECE8)
            ArtistPalette(
                scheme = lightColorScheme(
                    primary = red,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFF6EBE9),
                    onPrimaryContainer = Color(0xFF69231C),
                    secondary = green,
                    onSecondary = Color.White,
                    secondaryContainer = Color(0xFFF6EBE9),
                    onSecondaryContainer = Color(0xFF69231C),
                    background = bg,
                    onBackground = text,
                    surface = card,
                    onSurface = text,
                    surfaceVariant = Color(0xFFF2F2EE),
                    onSurfaceVariant = sub,
                    outline = Color(0xFFDDDDD8),
                    outlineVariant = divider
                ),
                semantics = CalendarSemanticColors(
                    restBadgeBg = Color.Transparent,
                    restBadgeText = red,
                    workBadgeBg = Color.Transparent,
                    workBadgeText = Color(0xFF70706B),
                    festivalText = red,
                    solarTermText = green,
                    weekendText = Color(0xFFA65349),
                    mutedDayText = muted,
                    yiBadgeBg = Color(0x14537568),
                    yiBadgeText = green,
                    jiBadgeBg = Color(0x14B84A3E),
                    jiBadgeText = red,
                    cardBorder = Color(0xFFEFEFEB),
                    hairline = divider,
                    navBg = Color(0xFFFFFFFF),
                    todayRing = red,
                    selectionFill = Color.Transparent,
                    selectionBorder = red,
                    useSerifTitle = false
                )
            )
        } else {
            // 方案三暗夜：黑纸白墨
            val bg = Color(0xFF0F0F0F)
            val card = Color(0xFF161616)
            val text = Color(0xFFECECE8)
            val sub = Color(0xFF777772)
            val muted = Color(0xFF42423F)
            val red = Color(0xFFDA6C5F)
            val green = Color(0xFF7FA596)
            val divider = Color(0xFF242422)
            ArtistPalette(
                scheme = darkColorScheme(
                    primary = red,
                    onPrimary = Color(0xFF1A100F),
                    primaryContainer = Color(0xFF331E1C),
                    onPrimaryContainer = Color(0xFFF5D5D0),
                    secondary = green,
                    onSecondary = Color(0xFF111D18),
                    secondaryContainer = Color(0xFF331E1C),
                    onSecondaryContainer = Color(0xFFF5D5D0),
                    background = bg,
                    onBackground = text,
                    surface = card,
                    onSurface = text,
                    surfaceVariant = Color(0xFF20201E),
                    onSurfaceVariant = sub,
                    outline = Color(0xFF3A3A36),
                    outlineVariant = divider
                ),
                semantics = CalendarSemanticColors(
                    restBadgeBg = Color.Transparent,
                    restBadgeText = red,
                    workBadgeBg = Color.Transparent,
                    workBadgeText = sub,
                    festivalText = red,
                    solarTermText = green,
                    weekendText = Color(0xFFC4766C),
                    mutedDayText = muted,
                    yiBadgeBg = Color(0x1A7FA596),
                    yiBadgeText = green,
                    jiBadgeBg = Color(0x1ADA6C5F),
                    jiBadgeText = red,
                    cardBorder = Color(0xFF232321),
                    hairline = divider,
                    navBg = Color(0xFF121212),
                    todayRing = red,
                    selectionFill = Color.Transparent,
                    selectionBorder = red,
                    useSerifTitle = false
                )
            )
        }
    }
}

val LocalCalendarColors = staticCompositionLocalOf {
    buildArtistPalette(AccentPreset.MORANDI, isDark = false).semantics
}

private fun buildKkTypography(useSerifTitle: Boolean): Typography {
    val titleFamily = if (useSerifTitle) FontFamily.Serif else FontFamily.SansSerif
    return Typography(
        headlineSmall = TextStyle(
            fontFamily = titleFamily,
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 28.sp,
            letterSpacing = 0.8.sp
        ),
        titleLarge = TextStyle(
            fontFamily = titleFamily,
            fontSize = 19.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 25.sp,
            letterSpacing = 0.6.sp
        ),
        titleMedium = TextStyle(
            fontFamily = titleFamily,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 22.sp,
            letterSpacing = 0.4.sp
        ),
        titleSmall = TextStyle(
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 19.sp,
            letterSpacing = 0.3.sp
        ),
        bodyLarge = TextStyle(
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 22.sp,
            letterSpacing = 0.3.sp
        ),
        bodyMedium = TextStyle(
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 20.sp,
            letterSpacing = 0.25.sp
        ),
        bodySmall = TextStyle(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 16.sp,
            letterSpacing = 0.2.sp
        ),
        labelLarge = TextStyle(
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 18.sp,
            letterSpacing = 0.4.sp
        ),
        labelMedium = TextStyle(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 15.sp,
            letterSpacing = 0.3.sp
        ),
        labelSmall = TextStyle(
            fontSize = 10.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 13.sp,
            letterSpacing = 0.2.sp
        )
    )
}

@Composable
fun KkCalendarTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.MORANDI,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val basePalette = buildArtistPalette(accentPreset, isDark)
    val colorScheme = if (accentPreset == AccentPreset.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        basePalette.scheme
    }
    val semantics = if (accentPreset == AccentPreset.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        basePalette.semantics.copy(
            todayRing = colorScheme.primary,
            selectionFill = colorScheme.primary.copy(alpha = 0.14f)
        )
    } else {
        basePalette.semantics
    }

    CompositionLocalProvider(LocalCalendarColors provides semantics) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildKkTypography(semantics.useSerifTitle),
            content = content
        )
    }
}
