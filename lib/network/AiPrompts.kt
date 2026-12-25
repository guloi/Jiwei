package com.kus.jiwei.network

import com.kus.jiwei.model.AiSettings
import com.kus.jiwei.model.DEFAULT_AI_PROMPT
import com.kus.jiwei.model.ExplanationMode

/** AI 请求里的系统/用户提示词，API 和 DeepSeek 客户端共用同一套。 */
object AiPrompts {

    fun systemPrompt(settings: AiSettings): String {
        val base = settings.systemPrompt.trim().ifBlank { DEFAULT_AI_PROMPT }
        val style = when (settings.explanationMode) {
            ExplanationMode.BRIEF ->
                "解释要求（优先于上文的篇幅要求）：简略回答，只保留最核心的含义或定义和一条关键信息；" +
                    "总字数控制在 80 字以内。"

            ExplanationMode.DETAILED ->
                "解释要求（优先于上文的篇幅要求）：详细回答，尽量展开核心含义/定义、关键性质或用法、" +
                    "常见搭配或易混点，并至少给出一个例子。"

            ExplanationMode.CUSTOM -> {
                val custom = settings.customPrompt.trim()
                require(custom.isNotEmpty()) { "自定义解释需要先填写自定义要求" }
                "解释要求（优先于上文的篇幅要求）：$custom"
            }
        }
        return buildString {
            append(base)
            append("\n\n")
            append(style)
            append("\n\n")
            append(DIAGRAM_INSTRUCTIONS)
        }
    }

    fun userPrompt(word: String, meaning: String?): String = buildString {
        append("请解释这个英语单词：")
        append(word)
        if (!meaning.isNullOrBlank()) {
            append("\n已有释义：")
            append(meaning)
        }
    }

    fun deepSeekText(
        settings: AiSettings,
        word: String,
        meaning: String?,
    ): String = buildString {
        append(systemPrompt(settings))
        append("\n\n")
        append(userPrompt(word, meaning))
    }

    private val DIAGRAM_INSTRUCTIONS =
        """
        【示意图格式】
        如果讲解适合配图（函数、几何、物理过程、数据结构等），请在正文之后追加一个 ```jiwei-diagram 代码块，里面只能放一个合法 JSON 对象，不要写注释或尾逗号：
        {
          "xMin": -5, "xMax": 5, "yMin": -5, "yMax": 5,
          "showAxes": true, "showGrid": false,
          "commands": [
            {"type":"function","expr":"x^2","xMin":-3,"xMax":3,"color":"#5e7d17","strokeWidth":2},
            {"type":"line","x1":-3,"y1":0,"x2":3,"y2":0},
            {"type":"arrow","x1":0,"y1":0,"x2":0,"y2":3},
            {"type":"circle","cx":0,"cy":0,"r":1,"fill":false},
            {"type":"rect","x":-1,"y":-1,"width":2,"height":2},
            {"type":"polygon","points":[{"x":0,"y":0},{"x":2,"y":1},{"x":1,"y":3}],"closed":true},
            {"type":"point","x":1,"y":1},
            {"type":"text","x":0,"y":2,"text":"顶点","size":14,"align":"center"}
          ]
        }
        规则：
        - 坐标 x 向右、y 向上；xMin/xMax/yMin/yMax 是显示范围，showAxes 控制坐标轴，showGrid 控制网格。
        - function 用 expr 画 y=f(x)，支持 x、数字、+ - * / ^、括号，以及 sin/cos/tan/sqrt/abs/exp/ln/log/log10/log2/floor/ceil/round 等函数和 pi/e 常量；乘法写成 *（如 2*x）。xMin/xMax 可覆盖该条曲线的绘制范围。
        - line/arrow 给起点和终点；circle 给 cx/cy/r；rect 的 x/y 是左下角；polygon 默认闭合；point 画点；text 在坐标处显示文字，x/y 是文字中心，align 可选 left/center/right。
        - color 用 #RRGGBB，可省略；strokeWidth 是线宽，size 是字号；省略时用主题默认值。rect 的 width/height 是矩形尺寸。
        - 每道题最多一个示意图；不需要图时不要输出这个代码块。正文仍然保持纯文本，示意图代码块是唯一例外。
        """.trimIndent()
}
