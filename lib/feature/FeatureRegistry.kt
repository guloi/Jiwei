package com.kus.jiwei.feature

/**
 * 功能开关的唯一注册处。
 * 设置页直接遍历这个列表渲染，关闭状态保存在 setting.json 的 features 字段。
 */
enum class FeatureFlag(
    val id: String,
    val title: String,
    val description: String,
    val defaultEnabled: Boolean,
) {
    AUTO_TRANSLATE(
        id = "auto_translate",
        title = "自动翻译单词释义",
        description = "打开单词时用 B 站免费翻译生成单词旁的中文释义，不改原 meaning",
        defaultEnabled = true,
    ),
    AI_EXPLAIN(
        id = "ai_explain",
        title = "AI 解释",
        description = "在单词页显示 AI 解释入口",
        defaultEnabled = true,
    ),
    SHOW_MEANING(
        id = "show_meaning",
        title = "列表显示词义",
        description = "在词集列表里显示每条的释义",
        defaultEnabled = true,
    ),
    HAPTIC_FEEDBACK(
        id = "haptic_feedback",
        title = "触感反馈",
        description = "点击卡片时给出轻触反馈",
        defaultEnabled = true,
    ),
    MOTION(
        id = "motion",
        title = "界面动效",
        description = "关闭后减少页面过渡与弹动效果",
        defaultEnabled = true,
    ),
    ;

    companion object {
        fun of(id: String?): FeatureFlag? = entries.firstOrNull { it.id == id }
    }
}

object FeatureRegistry {
    val all: List<FeatureFlag> = FeatureFlag.entries

    fun defaults(): Map<String, Boolean> = all.associate { it.id to it.defaultEnabled }
}
