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
) {
    SPEC_2021("SPEC 2021", 0.42f, 0.78f, 0.90f, 0.30f),
    SPEC_2025("SPEC 2025", 0.46f, 0.80f, 0.92f, 0.34f),
    SPEC_2026("SPEC 2026", 0.50f, 0.82f, 0.95f, 0.38f),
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
    DEFAULT_GREEN("默认绿", 0xFF88B028),
    PINK("粉红色", 0xFFFF7299),
    RED("红色", 0xFFF44336),
    ORANGE("橙色", 0xFFFF9800),
    GOLD("琥珀色", 0xFFFFC107),
    YELLOW("黄色", 0xFFFFEB3B),
    ACID("酸橙色", 0xFFCDDC39),
    LIGHT_GREEN("浅绿色", 0xFF8BC34A),
    GREEN("绿色", 0xFF4CAF50),
    TEAL("青色", 0xFF009688),
    CYAN("蓝绿色", 0xFF00BCD4),
    SKY("浅蓝色", 0xFF03A9F4),
    BLUE("蓝色", 0xFF2196F3),
    INDIGO("靛蓝色", 0xFF3F51B5),
    PURPLE("紫色", 0xFF9C27B0),
    DEEP_PURPLE("深紫色", 0xFF673AB7),
    BLUE_GREY("蓝灰色", 0xFF607D8B),
    BROWN("棕色", 0xFF795548),
    GREY("灰色", 0xFF9E9E9E),
    LIME("青柠", 0xFF5E7D17),
    OCEAN("海盐", 0xFF2F6F9F),
    SAKURA("樱粉", 0xFFB05A7A),
    AMBER("琥珀", 0xFFA66A1E),
    FOREST("苔绿", 0xFF3F6B4A),
    GRAPHITE("石墨", 0xFF6E7278),
    CUSTOM("自定义", 0xFF5E7D17),
    ;

    companion object {
        fun of(value: String?): AccentPreset =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LIME
    }
}
