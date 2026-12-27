package com.kus.jiwei.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class MdColors(
    val primary: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val codeBg: Color,
    val codeBorder: Color,
    val inlineCodeBg: Color,
    val inlineCodeText: Color,
    val tableHeaderBg: Color,
    val tableBg: Color,
    val quoteBg: Color,
    val jsonKey: Color,
    val jsonString: Color,
    val jsonNumber: Color,
    val jsonKeyword: Color,
    val comment: Color,
    val punct: Color,
)

@Composable
private fun rememberMdColors(): MdColors {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f

    val primary = scheme.primary
    val codeBg = if (isDark) {
        scheme.surfaceContainerLow
    } else {
        scheme.primaryContainer.copy(alpha = 0.34f)
    }
    val codeBorder = if (isDark) {
        scheme.outlineVariant.copy(alpha = 0.5f)
    } else {
        scheme.primary.copy(alpha = 0.14f)
    }
    val inlineCodeBg = if (isDark) {
        scheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        scheme.primaryContainer.copy(alpha = 0.85f)
    }
    val inlineCodeText = if (isDark) {
        scheme.onPrimaryContainer
    } else {
        Color(0xFF3A4A12)
    }
    val tableHeaderBg = if (isDark) {
        scheme.surfaceContainerHigh
    } else {
        scheme.primaryContainer.copy(alpha = 0.52f)
    }
    val tableBg = if (isDark) {
        scheme.surfaceContainerLowest
    } else {
        Color(0xFFFAFDF5)
    }
    val tableBorder = if (isDark) {
        scheme.outlineVariant.copy(alpha = 0.65f)
    } else {
        scheme.primary.copy(alpha = 0.18f)
    }
    val quoteBg = if (isDark) {
        scheme.surfaceContainerLow
    } else {
        scheme.primaryContainer.copy(alpha = 0.22f)
    }

    return remember(scheme, isDark) {
        MdColors(
            primary = primary,
            text = scheme.onSurface,
            muted = scheme.onSurfaceVariant,
            border = scheme.outlineVariant,
            codeBg = codeBg,
            codeBorder = codeBorder,
            inlineCodeBg = inlineCodeBg,
            inlineCodeText = inlineCodeText,
            tableHeaderBg = tableHeaderBg,
            tableBg = tableBg,
            quoteBg = quoteBg,
            jsonKey = if (isDark) Color(0xFF8AB4F8) else Color(0xFF2B5B9E),
            jsonString = if (isDark) Color(0xFF81C995) else Color(0xFF234E2B),
            jsonNumber = if (isDark) Color(0xFFFDD663) else Color(0xFF9A5B00),
            jsonKeyword = if (isDark) Color(0xFFC58AF9) else Color(0xFF7B3FA0),
            comment = if (isDark) Color(0xFF8E9E88) else Color(0xFF6E8266),
            punct = if (isDark) Color(0xFFB8C2B4) else Color(0xFF37423A),
        )
    }
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val colors = rememberMdColors()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> HeadingBlock(block, colors)
                is MdBlock.Paragraph -> ParagraphBlock(block, style, color, colors)
                is MdBlock.CodeBlock -> CodeBlockView(block, colors)
                is MdBlock.Quote -> QuoteBlock(block, style, colors)
                is MdBlock.ListBlock -> ListBlockView(block, style, color, colors)
                is MdBlock.Table -> TableBlockView(block, style, color, colors)
                MdBlock.Divider -> HorizontalDivider(
                    color = colors.border.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun HeadingBlock(
    block: MdBlock.Heading,
    colors: MdColors,
) {
    val text = rememberInlineMarkdown(block.text, colors)
    when (block.level) {
        1 -> {
            Text(
                text = text,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.text,
            )
        }

        2 -> {
            // 截图风格：左侧圆角绿色竖条 + 粗体标题
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.primary),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.text,
                )
            }
        }

        3 -> {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.text,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        4 -> {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.text,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        else -> {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.text,
            )
        }
    }
}

@Composable
private fun ParagraphBlock(
    block: MdBlock.Paragraph,
    style: TextStyle,
    color: Color,
    colors: MdColors,
) {
    Text(
        text = rememberInlineMarkdown(block.text, colors),
        style = style.copy(lineHeight = style.fontSize * 1.55f),
        color = color,
    )
}

@Composable
private fun CodeBlockView(
    block: MdBlock.CodeBlock,
    colors: MdColors,
) {
    // jiwei-diagram 由 FunctionDiagram 单独渲染，这里跳过避免重复显示原始 JSON
    if (block.lang.equals("jiwei-diagram", ignoreCase = true)) return

    val highlighted = remember(block.code, block.lang, colors) {
        highlightCode(block.code, block.lang, colors)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.codeBg,
        border = BorderStroke(1.dp, colors.codeBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            if (!block.lang.isNullOrBlank() && !block.lang.equals("text", true)) {
                Text(
                    text = block.lang.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.muted,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Text(
                    text = highlighted,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.5.sp,
                        lineHeight = 21.sp,
                    ),
                )
            }
        }
    }
}

@Composable
private fun QuoteBlock(
    block: MdBlock.Quote,
    style: TextStyle,
    colors: MdColors,
) {
    val quoteBlocks = remember(block.text) { parseMarkdownBlocks(block.text) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = colors.quoteBg,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(colors.primary.copy(alpha = 0.75f)),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                quoteBlocks.forEach { inner ->
                    when (inner) {
                        is MdBlock.Paragraph -> Text(
                            text = rememberInlineMarkdown(inner.text, colors),
                            style = style,
                            color = colors.muted,
                        )

                        is MdBlock.Heading -> Text(
                            text = rememberInlineMarkdown(inner.text, colors),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colors.text,
                        )

                        is MdBlock.ListBlock -> ListBlockView(inner, style, colors.text, colors)
                        is MdBlock.CodeBlock -> CodeBlockView(inner, colors)
                        else -> Text(
                            text = rememberInlineMarkdown(inner.plainText(), colors),
                            style = style,
                            color = colors.muted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListBlockView(
    block: MdBlock.ListBlock,
    style: TextStyle,
    color: Color,
    colors: MdColors,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        block.items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (item.indent) 18.dp else 0.dp),
            ) {
                Text(
                    text = item.marker,
                    style = style.copy(fontWeight = FontWeight.Medium),
                    color = colors.primary,
                    modifier = Modifier.widthIn(min = 20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = rememberInlineMarkdown(item.text, colors),
                    style = style.copy(lineHeight = style.fontSize * 1.5f),
                    color = color,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TableBlockView(
    block: MdBlock.Table,
    style: TextStyle,
    color: Color,
    colors: MdColors,
) {
    val colCount = maxOf(
        block.header.size,
        block.rows.maxOfOrNull { it.size } ?: 0,
    )
    if (colCount == 0) return

    val weights = remember(block) { computeColumnWeights(block, colCount) }
    val shape = RoundedCornerShape(6.dp)
    val borderStroke = BorderStroke(1.dp, colors.tableBorder)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.tableBg)
            .border(borderStroke, shape),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 表头
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .background(colors.tableHeaderBg),
            ) {
                for (c in 0 until colCount) {
                    val cell = block.header.getOrElse(c) { "" }
                    TableCell(
                        text = cell,
                        header = true,
                        style = style,
                        color = colors.text,
                        colors = colors,
                        modifier = Modifier
                            .weight(weights[c])
                            .fillMaxHeight(),
                    )
                    if (c < colCount - 1) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(colors.tableBorder),
                        )
                    }
                }
            }

            // 数据行
            block.rows.forEach { row ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.tableBorder),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    for (c in 0 until colCount) {
                        val cell = row.getOrElse(c) { "" }
                        TableCell(
                            text = cell,
                            header = false,
                            style = style,
                            color = color,
                            colors = colors,
                            modifier = Modifier
                                .weight(weights[c])
                                .fillMaxHeight(),
                        )
                        if (c < colCount - 1) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(colors.tableBorder),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableCell(
    text: String,
    header: Boolean,
    style: TextStyle,
    color: Color,
    colors: MdColors,
    modifier: Modifier = Modifier,
) {
    val annotated = rememberInlineMarkdown(text, colors)
    Box(
        modifier = modifier.padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = annotated,
            style = style.copy(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
            ),
            color = color,
        )
    }
}

private fun computeColumnWeights(table: MdBlock.Table, colCount: Int): List<Float> {
    val weights = FloatArray(colCount) { 0.5f }
    fun measure(text: String): Float {
        var score = 0f
        for (ch in text) {
            score += if (ch.code > 255) 1.8f else 1f
        }
        return score
    }
    for (c in 0 until colCount) {
        var maxLen = measure(table.header.getOrElse(c) { "" })
        table.rows.forEach { row ->
            val len = measure(row.getOrElse(c) { "" })
            if (len > maxLen) maxLen = len
        }
        weights[c] = maxLen.coerceIn(3f, 28f)
    }
    // 如果某列特别短（如“必填”），但其他列很长，保持窄列不坍塌
    val total = weights.sum().coerceAtLeast(1f)
    return weights.map { (it / total * colCount).coerceIn(0.65f, 3.5f) }
}

@Composable
private fun rememberInlineMarkdown(
    text: String,
    colors: MdColors,
): AnnotatedString = remember(text, colors) {
    buildAnnotatedString {
        parseInlineInto(
            text = text,
            start = 0,
            end = text.length,
            builder = this,
            parentStyle = null,
            colors = colors,
        )
    }
}

private fun parseInlineInto(
    text: String,
    start: Int,
    end: Int,
    builder: AnnotatedString.Builder,
    parentStyle: SpanStyle?,
    colors: MdColors,
) {
    var i = start
    val plain = StringBuilder()

    fun flushPlain() {
        if (plain.isNotEmpty()) {
            if (parentStyle != null) builder.pushStyle(parentStyle)
            builder.append(plain.toString())
            if (parentStyle != null) builder.pop()
            plain.clear()
        }
    }

    while (i < end) {
        val c = text[i]

        // 转义
        if (c == '\\' && i + 1 < end && text[i + 1] in "\\`*_{}[]()#+-.!~|>") {
            plain.append(text[i + 1])
            i += 2
            continue
        }

        // 行内代码 `code`
        if (c == '`') {
            val close = text.indexOf('`', i + 1)
            if (close in (i + 1) until end) {
                flushPlain()
                val code = text.substring(i + 1, close)
                val merged = (parentStyle ?: SpanStyle()).merge(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = colors.inlineCodeBg,
                        color = colors.inlineCodeText,
                        fontSize = 13.5.sp,
                    ),
                )
                builder.pushStyle(merged)
                builder.append(" $code ")
                builder.pop()
                i = close + 1
                continue
            }
        }

        // 粗体+斜体 ***text***
        if (
            c == '*' &&
            i + 2 < end &&
            text[i + 1] == '*' &&
            text[i + 2] == '*'
        ) {
            val close = text.indexOf("***", i + 3)
            if (close in (i + 3)..end) {
                flushPlain()
                val merged = (parentStyle ?: SpanStyle()).merge(
                    SpanStyle(
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                    ),
                )
                parseInlineInto(text, i + 3, close, builder, merged, colors)
                i = close + 3
                continue
            }
        }

        // 粗体 **text** 或 __text__
        if ((c == '*' || c == '_') && i + 1 < end && text[i + 1] == c) {
            val marker = text.substring(i, i + 2)
            val close = text.indexOf(marker, i + 2)
            if (close in (i + 2)..end) {
                flushPlain()
                val merged = (parentStyle ?: SpanStyle()).merge(
                    SpanStyle(fontWeight = FontWeight.Bold),
                )
                parseInlineInto(text, i + 2, close, builder, merged, colors)
                i = close + 2
                continue
            }
        }

        // 删除线 ~~text~~
        if (c == '~' && i + 1 < end && text[i + 1] == '~') {
            val close = text.indexOf("~~", i + 2)
            if (close in (i + 2)..end) {
                flushPlain()
                val merged = (parentStyle ?: SpanStyle()).merge(
                    SpanStyle(textDecoration = TextDecoration.LineThrough),
                )
                parseInlineInto(text, i + 2, close, builder, merged, colors)
                i = close + 2
                continue
            }
        }

        // 斜体 *text* 或 _text_
        if (c == '*' || c == '_') {
            val prevIsBoundary = if (c == '_' && i > start) {
                !text[i - 1].isLetterOrDigit()
            } else {
                true
            }
            if (prevIsBoundary) {
                val close = text.indexOf(c, i + 1)
                if (close in (i + 1) until end && close > i + 1) {
                    val innerFirst = text[i + 1]
                    val innerLast = text[close - 1]
                    if (!innerFirst.isWhitespace() && !innerLast.isWhitespace()) {
                        flushPlain()
                        val merged = (parentStyle ?: SpanStyle()).merge(
                            SpanStyle(fontStyle = FontStyle.Italic),
                        )
                        parseInlineInto(text, i + 1, close, builder, merged, colors)
                        i = close + 1
                        continue
                    }
                }
            }
        }

        // 图片 ![alt](url) —— 纯原生样式占位
        if (c == '!' && i + 1 < end && text[i + 1] == '[') {
            val closeBracket = text.indexOf(']', i + 2)
            if (
                closeBracket in (i + 2) until end &&
                closeBracket + 1 < end &&
                text[closeBracket + 1] == '('
            ) {
                val closeParen = text.indexOf(')', closeBracket + 2)
                if (closeParen in (closeBracket + 2)..end) {
                    flushPlain()
                    val alt = text.substring(i + 2, closeBracket).ifBlank { "图片" }
                    val merged = (parentStyle ?: SpanStyle()).merge(
                        SpanStyle(
                            color = colors.muted,
                            background = colors.quoteBg,
                            fontStyle = FontStyle.Italic,
                        ),
                    )
                    builder.pushStyle(merged)
                    builder.append("[ $alt ]")
                    builder.pop()
                    i = closeParen + 1
                    continue
                }
            }
        }

        // 链接 [text](url)
        if (c == '[') {
            val closeBracket = text.indexOf(']', i + 1)
            if (
                closeBracket in (i + 1) until end &&
                closeBracket + 1 < end &&
                text[closeBracket + 1] == '('
            ) {
                val closeParen = text.indexOf(')', closeBracket + 2)
                if (closeParen in (closeBracket + 2)..end) {
                    flushPlain()
                    val merged = (parentStyle ?: SpanStyle()).merge(
                        SpanStyle(
                            color = colors.primary,
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    parseInlineInto(text, i + 1, closeBracket, builder, merged, colors)
                    i = closeParen + 1
                    continue
                }
            }
        }

        plain.append(c)
        i++
    }
    flushPlain()
}

// ---------------- 代码块语法高亮 ----------------

private fun highlightCode(
    code: String,
    lang: String?,
    colors: MdColors,
): AnnotatedString = buildAnnotatedString {
    val lines = code.split('\n')
    lines.forEachIndexed { lineIndex, line ->
        highlightCodeLine(line, colors, this)
        if (lineIndex < lines.lastIndex) append('\n')
    }
}

private val KEYWORDS = setOf(
    "true", "false", "null",
    "fun", "val", "var", "class", "object", "interface", "if", "else", "when",
    "for", "while", "return", "import", "package", "data", "enum", "sealed",
    "override", "private", "public", "internal", "suspend", "const",
    "def", "lambda", "None", "True", "False", "import", "from", "as",
    "function", "let", "const", "export", "default", "async", "await", "new",
)

private fun highlightCodeLine(
    line: String,
    colors: MdColors,
    builder: AnnotatedString.Builder,
) {
    var i = 0
    val n = line.length
    val plain = StringBuilder()

    fun flushPlain() {
        if (plain.isNotEmpty()) {
            builder.pushStyle(SpanStyle(color = colors.text))
            builder.append(plain.toString())
            builder.pop()
            plain.clear()
        }
    }

    while (i < n) {
        val c = line[i]

        // 注释 // 或 #
        if (
            (c == '/' && i + 1 < n && line[i + 1] == '/') ||
            (c == '#' && (i == 0 || line[i - 1].isWhitespace()))
        ) {
            flushPlain()
            builder.pushStyle(SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic))
            builder.append(line.substring(i))
            builder.pop()
            return
        }

        // 字符串 "..."
        if (c == '"') {
            flushPlain()
            val start = i
            i++
            var escaped = false
            while (i < n) {
                val ch = line[i]
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    i++
                    break
                }
                i++
            }
            val str = line.substring(start, i)
            // 判断是否为 JSON key（后面（忽略空白）紧跟冒号）
            var j = i
            while (j < n && line[j] == ' ') j++
            val isKey = j < n && line[j] == ':'
            val color = if (isKey) colors.jsonKey else colors.jsonString
            builder.pushStyle(SpanStyle(color = color))
            builder.append(str)
            builder.pop()
            continue
        }

        // 数字
        if (c.isDigit() || (c == '-' && i + 1 < n && line[i + 1].isDigit())) {
            val prevIsWord = i > 0 && (line[i - 1].isLetterOrDigit() || line[i - 1] == '_')
            if (!prevIsWord) {
                flushPlain()
                val start = i
                i++
                while (i < n && (line[i].isDigit() || line[i] == '.')) i++
                builder.pushStyle(SpanStyle(color = colors.jsonNumber))
                builder.append(line.substring(start, i))
                builder.pop()
                continue
            }
        }

        // 标识符 / 关键字
        if (c.isLetter() || c == '_') {
            val start = i
            i++
            while (i < n && (line[i].isLetterOrDigit() || line[i] == '_')) i++
            val token = line.substring(start, i)
            if (token in KEYWORDS) {
                flushPlain()
                builder.pushStyle(SpanStyle(color = colors.jsonKeyword, fontWeight = FontWeight.Medium))
                builder.append(token)
                builder.pop()
            } else {
                plain.append(token)
            }
            continue
        }

        // 标点
        if (c in "{}[]:,()=<>+-*/;") {
            flushPlain()
            builder.pushStyle(SpanStyle(color = colors.punct))
            builder.append(c)
            builder.pop()
            i++
            continue
        }

        plain.append(c)
        i++
    }
    flushPlain()
}

// ---------------- 块级解析 ----------------

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class CodeBlock(val code: String, val lang: String?) : MdBlock
    data class ListBlock(val items: List<MdListItem>) : MdBlock
    data class Table(val header: List<String>, val rows: List<List<String>>) : MdBlock
    data object Divider : MdBlock

    fun plainText(): String = when (this) {
        is Heading -> text
        is Paragraph -> text
        is Quote -> text
        is CodeBlock -> code
        is ListBlock -> items.joinToString(" ") { it.marker + " " + it.text }
        is Table -> (listOf(header) + rows).joinToString("\n") { it.joinToString(" | ") }
        Divider -> "---"
    }
}

private data class MdListItem(
    val marker: String,
    val text: String,
    val indent: Boolean = false,
)

private val HEADING_REGEX = Regex("^(#{1,6})\\s+(.*)$")
private val DIVIDER_REGEX = Regex("^\\s*(?:-{3,}|\\*{3,}|_{3,})\\s*$")
private val QUOTE_REGEX = Regex("^\\s*>\\s?(.*)$")
private val UL_REGEX = Regex("^(\\s*)([-*+•])\\s+(.*)$")
private val OL_REGEX = Regex("^(\\s*)(\\d+)[.)]\\s+(.*)$")
private val TABLE_SEP_REGEX =
    Regex("^\\s*\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)*\\|?\\s*$")

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
    if (normalized.isBlank()) return emptyList()
    val lines = normalized.split('\n')
    val blocks = mutableListOf<MdBlock>()
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // 代码块 ```
        if (trimmed.startsWith("```")) {
            val lang = trimmed.removePrefix("```").trim().takeIf { it.isNotEmpty() }
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size) {
                if (lines[i].trim().startsWith("```")) {
                    i++
                    break
                }
                codeLines.add(lines[i])
                i++
            }
            blocks.add(MdBlock.CodeBlock(codeLines.joinToString("\n"), lang))
            continue
        }

        // 分隔线
        if (DIVIDER_REGEX.matches(trimmed)) {
            blocks.add(MdBlock.Divider)
            i++
            continue
        }

        // 标题
        val headingMatch = HEADING_REGEX.matchEntire(trimmed)
        if (headingMatch != null) {
            val level = headingMatch.groupValues[1].length
            val text = headingMatch.groupValues[2].trim()
            blocks.add(MdBlock.Heading(level, text))
            i++
            continue
        }

        // 引用
        if (QUOTE_REGEX.matches(line)) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size) {
                val m = QUOTE_REGEX.matchEntire(lines[i])
                if (m != null) {
                    quoteLines.add(m.groupValues[1])
                    i++
                } else if (
                    lines[i].isBlank() &&
                    i + 1 < lines.size &&
                    QUOTE_REGEX.matches(lines[i + 1])
                ) {
                    quoteLines.add("")
                    i++
                } else {
                    break
                }
            }
            blocks.add(MdBlock.Quote(quoteLines.joinToString("\n").trim()))
            continue
        }

        // 表格
        if (
            trimmed.contains('|') &&
            i + 1 < lines.size &&
            TABLE_SEP_REGEX.matches(lines[i + 1].trim())
        ) {
            val header = parseTableRow(line)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().contains('|') && lines[i].isNotBlank()) {
                rows.add(parseTableRow(lines[i]))
                i++
            }
            blocks.add(MdBlock.Table(header, rows))
            continue
        }

        // 列表
        if (UL_REGEX.matches(line) || OL_REGEX.matches(line)) {
            val items = mutableListOf<MdListItem>()
            while (i < lines.size) {
                val current = lines[i]
                val ul = UL_REGEX.matchEntire(current)
                val ol = OL_REGEX.matchEntire(current)
                if (ul != null) {
                    val indent = ul.groupValues[1].length >= 2
                    var text = ul.groupValues[3].trim()
                    var marker = "•"
                    if (text.startsWith("[ ] ")) {
                        marker = "☐"
                        text = text.removePrefix("[ ] ").trim()
                    } else if (text.startsWith("[x] ") || text.startsWith("[X] ")) {
                        marker = "☑"
                        text = text.substring(4).trim()
                    }
                    items.add(MdListItem(marker, text, indent))
                    i++
                } else if (ol != null) {
                    val indent = ol.groupValues[1].length >= 2
                    val number = ol.groupValues[2]
                    val text = ol.groupValues[3].trim()
                    items.add(MdListItem("$number.", text, indent))
                    i++
                } else if (
                    current.isNotBlank() &&
                    current.startsWith(" ") &&
                    items.isNotEmpty()
                ) {
                    val last = items.removeAt(items.size - 1)
                    items.add(last.copy(text = last.text + "\n" + current.trim()))
                    i++
                } else {
                    break
                }
            }
            blocks.add(MdBlock.ListBlock(items))
            continue
        }

        // 段落
        val paraLines = mutableListOf<String>()
        while (i < lines.size) {
            val current = lines[i]
            val currentTrimmed = current.trim()
            if (currentTrimmed.isEmpty()) break
            if (paraLines.isNotEmpty()) {
                if (
                    currentTrimmed.startsWith("```") ||
                    DIVIDER_REGEX.matches(currentTrimmed) ||
                    HEADING_REGEX.matches(currentTrimmed) ||
                    QUOTE_REGEX.matches(current) ||
                    UL_REGEX.matches(current) ||
                    OL_REGEX.matches(current) ||
                    (
                        currentTrimmed.contains('|') &&
                            i + 1 < lines.size &&
                            TABLE_SEP_REGEX.matches(lines[i + 1].trim())
                        )
                ) {
                    break
                }
            }
            paraLines.add(currentTrimmed)
            i++
        }
        if (paraLines.isNotEmpty()) {
            blocks.add(MdBlock.Paragraph(paraLines.joinToString("\n")))
        }
    }
    return blocks
}

private fun parseTableRow(line: String): List<String> {
    var s = line.trim()
    if (s.startsWith("|")) s = s.removePrefix("|")
    if (s.endsWith("|")) s = s.removeSuffix("|")
    return s.split('|').map { it.trim() }
}

fun markdownToPlainPreview(markdown: String, maxChars: Int = 120): String {
    val plain = markdown
        .replace(Regex("```[\\s\\S]*?```"), " [代码] ")
        .replace(Regex("`([^`]*)`"), "$1")
        .replace(Regex("!\\[[^\\]]*\\]\\([^)]*\\)"), "[图片]")
        .replace(Regex("\\[([^\\]]*)\\]\\([^)]*\\)"), "$1")
        .replace(Regex("^\\s{0,3}#{1,6}\\s+", RegexOption.MULTILINE), "")
        .replace(Regex("^\\s*>\\s?", RegexOption.MULTILINE), "")
        .replace(Regex("^\\s*[-*+•]\\s+", RegexOption.MULTILINE), "")
        .replace(Regex("^\\s*\\d+[.)]\\s+", RegexOption.MULTILINE), "")
        .replace("**", "")
        .replace("__", "")
        .replace("~~", "")
        .replace(Regex("\\s+"), " ")
        .trim()
    return if (plain.length > maxChars) plain.take(maxChars) + "…" else plain
}