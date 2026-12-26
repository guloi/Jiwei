package com.kus.jiwei.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.kus.jiwei.model.ColorSpec
import com.kus.jiwei.model.ColorStyle

private fun hsl(
    seed: Color,
    lightness: Float,
    hueShift: Float = 0f,
    saturationScale: Float = 1f,
): Color {
    val out = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), out)
    val hue = (out[0] + hueShift + 360f) % 360f
    val saturation = (out[1] * saturationScale).coerceIn(0.05f, 1f)
    val light = lightness.coerceIn(0.03f, 0.98f)
    return Color(ColorUtils.HSLToColor(floatArrayOf(hue, saturation, light)))
}

private fun onColor(background: Color): Color =
    if (background.luminance() > 0.5f) Color(0xFF1B1B1F) else Color.White

/**
 * 预设配色：种子色 → 主色/次色/三色 + 带一点色相的中性色。
 * SPEC 通过主色和容器明度档位起作用，ColorStyle 通过色相偏移和饱和度起作用。
 */
fun seededScheme(
    seed: Color,
    style: ColorStyle,
    spec: ColorSpec,
    dark: Boolean,
): ColorScheme {
    val sat = style.satScale
    val secondarySat = 0.65f * sat
    val primary = hsl(
        seed = seed,
        lightness = if (dark) spec.darkPrimary else spec.lightPrimary,
        saturationScale = sat,
    )
    val container = hsl(
        seed = seed,
        lightness = if (dark) spec.darkContainer else spec.lightContainer,
        saturationScale = sat,
    )
    val secondary = hsl(
        seed = seed,
        lightness = if (dark) 0.74f else 0.40f,
        hueShift = style.secondaryHue,
        saturationScale = secondarySat,
    )
    val secondaryContainer = hsl(
        seed = seed,
        lightness = if (dark) spec.darkContainer else spec.lightContainer,
        hueShift = style.secondaryHue,
        saturationScale = secondarySat,
    )
    val tertiary = hsl(
        seed = seed,
        lightness = if (dark) 0.76f else 0.36f,
        hueShift = style.tertiaryHue,
        saturationScale = sat,
    )
    val tertiaryContainer = hsl(
        seed = seed,
        lightness = if (dark) spec.darkContainer else spec.lightContainer,
        hueShift = style.tertiaryHue,
        saturationScale = sat,
    )

    return if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onColor(primary),
            primaryContainer = container,
            onPrimaryContainer = onColor(container),
            inversePrimary = hsl(seed, 0.40f, saturationScale = sat),
            secondary = secondary,
            onSecondary = onColor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onColor(secondaryContainer),
            tertiary = tertiary,
            onTertiary = onColor(tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onColor(tertiaryContainer),
            background = hsl(seed, 0.07f, saturationScale = 0.18f),
            onBackground = hsl(seed, 0.92f, saturationScale = 0.15f),
            surface = hsl(seed, 0.07f, saturationScale = 0.16f),
            onSurface = hsl(seed, 0.92f, saturationScale = 0.15f),
            surfaceVariant = hsl(seed, 0.16f, saturationScale = 0.25f),
            onSurfaceVariant = hsl(seed, 0.78f, saturationScale = 0.30f),
            surfaceTint = primary,
            inverseSurface = hsl(seed, 0.92f, saturationScale = 0.15f),
            inverseOnSurface = hsl(seed, 0.12f, saturationScale = 0.25f),
            outline = hsl(seed, 0.55f, saturationScale = 0.30f),
            outlineVariant = hsl(seed, 0.30f, saturationScale = 0.30f),
            scrim = Color.Black,
            surfaceBright = hsl(seed, 0.20f, saturationScale = 0.22f),
            surfaceDim = hsl(seed, 0.04f, saturationScale = 0.15f),
            surfaceContainerLowest = hsl(seed, 0.04f, saturationScale = 0.15f),
            surfaceContainerLow = hsl(seed, 0.08f, saturationScale = 0.17f),
            surfaceContainer = hsl(seed, 0.12f, saturationScale = 0.19f),
            surfaceContainerHigh = hsl(seed, 0.16f, saturationScale = 0.21f),
            surfaceContainerHighest = hsl(seed, 0.20f, saturationScale = 0.23f),
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onColor(primary),
            primaryContainer = container,
            onPrimaryContainer = onColor(container),
            inversePrimary = hsl(seed, 0.80f, saturationScale = sat),
            secondary = secondary,
            onSecondary = onColor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onColor(secondaryContainer),
            tertiary = tertiary,
            onTertiary = onColor(tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onColor(tertiaryContainer),
            background = hsl(seed, 0.98f, saturationScale = 0.18f),
            onBackground = hsl(seed, 0.12f, saturationScale = 0.35f),
            surface = hsl(seed, 0.985f, saturationScale = 0.16f),
            onSurface = hsl(seed, 0.12f, saturationScale = 0.35f),
            surfaceVariant = hsl(seed, 0.93f, saturationScale = 0.25f),
            onSurfaceVariant = hsl(seed, 0.35f, saturationScale = 0.30f),
            surfaceTint = primary,
            inverseSurface = hsl(seed, 0.18f, saturationScale = 0.20f),
            inverseOnSurface = hsl(seed, 0.95f, saturationScale = 0.15f),
            outline = hsl(seed, 0.55f, saturationScale = 0.25f),
            outlineVariant = hsl(seed, 0.80f, saturationScale = 0.25f),
            scrim = Color.Black,
            surfaceBright = hsl(seed, 0.99f, saturationScale = 0.12f),
            surfaceDim = hsl(seed, 0.86f, saturationScale = 0.20f),
            surfaceContainerLowest = hsl(seed, 0.99f, saturationScale = 0.10f),
            surfaceContainerLow = hsl(seed, 0.97f, saturationScale = 0.14f),
            surfaceContainer = hsl(seed, 0.95f, saturationScale = 0.18f),
            surfaceContainerHigh = hsl(seed, 0.93f, saturationScale = 0.22f),
            surfaceContainerHighest = hsl(seed, 0.91f, saturationScale = 0.25f),
        )
    }
}

/** 取色盘色块：主色 / 三色 / 主色容器色。 */
fun accentSwatch(
    seed: Color,
    style: ColorStyle,
    spec: ColorSpec,
    dark: Boolean,
): Triple<Color, Color, Color> {
    val scheme = seededScheme(seed, style, spec, dark)
    return Triple(scheme.primary, scheme.tertiary, scheme.primaryContainer)
}
