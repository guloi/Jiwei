package com.kus.jiwei.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("系统"),
    LIGHT("浅色"),
    DARK("深色"),
}

/**
 * 色彩标准。数字越大，主色越亮、容器越接近纯色。
 * 2021 是经典 M3，2025 是 Expressive，2026 是更鲜明的一档。
 */
@Serializable
enum class ColorSpec(
    val label: String,
    val lightPrimary: Float,
    val darkPrimary: Float,
    val lightContainer: Float,
    val darkContainer: Float,
    val restyleDelta: Float,
) {
    SPEC_2021("SPEC 2021", 0.42f, 0.78f, 0.90f, 0.30f, 0.00f),
    SPEC_2025("SPEC 2025", 0.46f, 0.80f, 0.92f, 0.34f, 0.02f),
    SPEC_2026("SPEC 2026", 0.50f, 0.82f, 0.95f, 0.38f, 0.04f),
    ;

    companion object {
        fun of(value: String?): ColorSpec =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SPEC_2025
    }
}

/**
 * 色彩风格：种子色如何映射到主色、次色、三色。
 * 这里用 HSL 色相偏移近似 Material 的 tonal 风格，避免额外依赖。
 */
@Serializable
enum class ColorStyle(
    val label: String,
    val secondaryHue: Float,
    val tertiaryHue: Float,
    val satScale: Float,
) {
    TONAL("柔和", 0f, 60f, 0.85f),
    VIBRANT("鲜明", 15f, 75f, 1.10f),
    EXPRESSIVE("表达", 45f, -45f, 1.15f),
    FIDELITY("忠实", 0f, 0f, 1.00f),
    MONO("单色", 0f, 0f, 0.18f),
    ;

    companion object {
        fun of(value: String?): ColorStyle =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: EXPRESSIVE
    }
}

@Serializable
enum class AccentPreset(val label: String, val seed: Long) {
    LIME("青柠", 0xFF5E7D17),
    OCEAN("海盐", 0xFF2F6F9F),
    SAKURA("樱粉", 0xFFB05A7A),
    AMBER("琥珀", 0xFFA66A1E),
    FOREST("苔绿", 0xFF3F6B4A),
    GRAPHITE("石墨", 0xFF6E7278),
    ;

    companion object {
        fun of(value: String?): AccentPreset =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LIME
    }
}
