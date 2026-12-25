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

private fun shiftColor(
    color: Color,
    hueShift: Float,
    saturationScale: Float,
    lightnessDelta: Float,
): Color {
    val hslArray = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hslArray)
    val hue = ((hslArray[0] + hueShift) % 360f + 360f) % 360f
    val saturation = (hslArray[1] * saturationScale).coerceIn(0.02f, 1f)
    val light = (hslArray[2] + lightnessDelta).coerceIn(0.02f, 0.98f)
    return Color(ColorUtils.HSLToColor(floatArrayOf(hue, saturation, light)))
}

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

/**
 * 莫奈动态取色：保留壁纸带来的中性色，只按色彩风格/标准调整强调色。
 */
fun restyle(
    base: ColorScheme,
    style: ColorStyle,
    spec: ColorSpec,
    dark: Boolean,
): ColorScheme {
    val delta = spec.restyleDelta
    val primary = shiftColor(base.primary, 0f, style.satScale, delta * 0.5f)
    val primaryContainer = shiftColor(base.primaryContainer, 0f, style.satScale, delta)
    val secondary = shiftColor(base.secondary, style.secondaryHue, style.satScale, 0f)
    val secondaryContainer = shiftColor(
        base.secondaryContainer,
        style.secondaryHue,
        style.satScale,
        delta,
    )
    val tertiary = shiftColor(base.tertiary, style.tertiaryHue, style.satScale, 0f)
    val tertiaryContainer = shiftColor(
        base.tertiaryContainer,
        style.tertiaryHue,
        style.satScale,
        delta,
    )

    return if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onColor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onColor(primaryContainer),
            inversePrimary = base.inversePrimary,
            secondary = secondary,
            onSecondary = onColor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onColor(secondaryContainer),
            tertiary = tertiary,
            onTertiary = onColor(tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onColor(tertiaryContainer),
            background = base.background,
            onBackground = base.onBackground,
            surface = base.surface,
            onSurface = base.onSurface,
            surfaceVariant = base.surfaceVariant,
            onSurfaceVariant = base.onSurfaceVariant,
            surfaceTint = primary,
            inverseSurface = base.inverseSurface,
            inverseOnSurface = base.inverseOnSurface,
            error = base.error,
            onError = base.onError,
            errorContainer = base.errorContainer,
            onErrorContainer = base.onErrorContainer,
            outline = base.outline,
            outlineVariant = base.outlineVariant,
            scrim = base.scrim,
            surfaceBright = base.surfaceBright,
            surfaceDim = base.surfaceDim,
            surfaceContainer = base.surfaceContainer,
            surfaceContainerHigh = base.surfaceContainerHigh,
            surfaceContainerHighest = base.surfaceContainerHighest,
            surfaceContainerLow = base.surfaceContainerLow,
            surfaceContainerLowest = base.surfaceContainerLowest,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onColor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onColor(primaryContainer),
            inversePrimary = base.inversePrimary,
            secondary = secondary,
            onSecondary = onColor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onColor(secondaryContainer),
            tertiary = tertiary,
            onTertiary = onColor(tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onColor(tertiaryContainer),
            background = base.background,
            onBackground = base.onBackground,
            surface = base.surface,
            onSurface = base.onSurface,
            surfaceVariant = base.surfaceVariant,
            onSurfaceVariant = base.onSurfaceVariant,
            surfaceTint = primary,
            inverseSurface = base.inverseSurface,
            inverseOnSurface = base.inverseOnSurface,
            error = base.error,
            onError = base.onError,
            errorContainer = base.errorContainer,
            onErrorContainer = base.onErrorContainer,
            outline = base.outline,
            outlineVariant = base.outlineVariant,
            scrim = base.scrim,
            surfaceBright = base.surfaceBright,
            surfaceDim = base.surfaceDim,
            surfaceContainer = base.surfaceContainer,
            surfaceContainerHigh = base.surfaceContainerHigh,
            surfaceContainerHighest = base.surfaceContainerHighest,
            surfaceContainerLow = base.surfaceContainerLow,
            surfaceContainerLowest = base.surfaceContainerLowest,
        )
    }
}
