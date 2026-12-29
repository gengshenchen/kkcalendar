package com.karl.kkcalendar.widget

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.updateAll
import androidx.glance.color.DynamicThemeColorProviders
import androidx.glance.material3.ColorProviders
import com.karl.kkcalendar.domain.model.ThemeMode
import com.karl.kkcalendar.ui.theme.KenyaHaraDarkScheme
import com.karl.kkcalendar.ui.theme.KenyaHaraLightScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun CalendarGlanceTheme(
    context: Context,
    useDynamicColor: Boolean,
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val colors = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        when (themeMode) {
            ThemeMode.SYSTEM -> DynamicThemeColorProviders
            ThemeMode.LIGHT -> ColorProviders(dynamicLightColorScheme(context))
            ThemeMode.DARK -> ColorProviders(dynamicDarkColorScheme(context))
        }
    } else {
        when (themeMode) {
            ThemeMode.SYSTEM -> ColorProviders(
                light = KenyaHaraLightScheme,
                dark = KenyaHaraDarkScheme
            )
            ThemeMode.LIGHT -> ColorProviders(KenyaHaraLightScheme)
            ThemeMode.DARK -> ColorProviders(KenyaHaraDarkScheme)
        }
    }
    GlanceTheme(colors = colors, content = content)
}

object WidgetUpdater {
    suspend fun refreshAll(context: Context) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        runCatching { MonthCalendarWidget().updateAll(appCtx) }
        runCatching { TodayDashboardWidget().updateAll(appCtx) }
    }
}
