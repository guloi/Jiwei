package com.kus.jiwei.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.kus.jiwei.model.AccentPreset
import com.kus.jiwei.model.AppSettings
import com.kus.jiwei.model.ThemeMode

val LocalAppSettings = compositionLocalOf { AppSettings() }

@Composable
fun JiweiTheme(
    settings: AppSettings,
    content: @Composable () -> Unit,
) {
    val dark = when (settings.appearance.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val style = settings.appearance.colorStyle
    val spec = settings.appearance.colorSpec

    val scheme = if (
        settings.appearance.dynamicColor &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        if (dark) {
            dynamicDarkColorScheme(context)
        } else {
            dynamicLightColorScheme(context)
        }
    } else {
        val accent = settings.appearance.accent
        val seed = if (accent == AccentPreset.CUSTOM) {
            Color(settings.appearance.customAccent)
        } else {
            Color(accent.seed)
        }
        seededScheme(
            seed = seed,
            style = style,
            spec = spec,
            dark = dark,
        )
    }

    SystemBarsEffect(dark)
    MaterialTheme(
        colorScheme = scheme,
        typography = JiweiTypography,
        shapes = JiweiShapes,
    ) {
        CompositionLocalProvider(
            LocalAppSettings provides settings,
            LocalMotionConfig provides MotionConfig(
                bouncePercent = settings.appearance.bouncePercent,
                pressPercent = settings.appearance.pressPercent,
                switchBouncePercent = settings.appearance.switchBouncePercent,
            ),
        ) {
            content()
        }
    }
}

@Composable
private fun SystemBarsEffect(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val activity = view.context.findActivity() ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(activity.window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
