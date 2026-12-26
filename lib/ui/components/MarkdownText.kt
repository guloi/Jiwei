package com.kus.jiwei.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val linkColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val quoteColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val baseStyle = when (block.level) {
                        1 -> MaterialTheme.typography.headlineSmall
                        2 -> MaterialTheme.typography.titleLarge
                        3 -> MaterialTheme.typography.titleMedium
                        4 -> MaterialTheme.typography.titleSmall
                        else -> MaterialTheme.typography.bodyLarge
                    }.copy(fontWeight = FontWeight.Bold)
                    Text(
                        text = rememberInlineMarkdown(block.text, linkColor, codeBg),
                        style = baseStyle,
                        color = color,
                    )
                }

                is MdBlock.Paragraph -> {
                    Text(
                        text = rememberInlineMarkdown(block.text, linkColor, codeBg),
                        style = style,
                        color = color,
                    )
                }

                is MdBlock.Quote -> {
                    val quoteBlocks = remember(block.text) { parseMarkdownBlocks(block.text) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(quoteColor),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            quoteBlocks.forEach { inner ->
                                when (inner) {
                                    is MdBlock.Paragraph -> Text(
                                        text = rememberInlineMarkdown(
                                            inner.text,
                                            linkColor,
                                            codeBg,
                                        ),
                                        style = style,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    is MdBlock.Heading -> Text(
                                        text = rememberInlineMarkdown(
                                            inner.text,
                                            linkColor,
                                            codeBg,
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    else -> Text(
                                        text = rememberInlineMarkdown(
                                            inner.plainText(),
                                            linkColor,
                                            codeBg,
                                        ),
                                        style = style,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                is MdBlock.CodeBlock -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (!block.lang.isNullOrBlank()) {
                                Text(
                                    text = block.lang,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                            Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                Text(
                                    text = block.code,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                MdBlock.Divider -> {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                is MdBlock.ListBlock -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        block.items.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (item.indent) 16.dp else 0.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = item.marker,
                                    style = style,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.widthIn(min = 18.dp),
                                )
                                Text(
                                    text = rememberInlineMarkdown(item.text, linkColor, codeBg),
                                    style = style,
                                    color = color,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                is MdBlock.Table -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            val colCount = maxOf(
                                block.header.size,
                                block.rows.maxOfOrNull { it.size } ?: 0,
                            )
                            if (colCount > 0) {
                                Row(
                                    modifier = Modifier.background(
                                        MaterialTheme.colorScheme.surfaceContainerHighest,
                                    ),
                                ) {
                                    for (c in 0 until colCount) {
                                        val cell = block.header.getOrElse(c) { "" }
                                        TableCell(
                                            text = cell,
                                            header = true,
                                            style = style,
                                            linkColor = linkColor,
                                            codeBg = codeBg,
                                        )
                                    }
                                }
                                block.rows.forEach { row ->
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                    )
                                    Row {
                                        for (c in 0 until colCount) {
                                            val cell = row.getOrElse(c) { "" }
                                            TableCell(
                                                text = cell,
                                                header = false,
                                                style = style,
                                                linkColor = linkColor,
                                                codeBg = codeBg,
                                            )
                                        }
                                    }
                                }
                            }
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
    linkColor: Color,
    codeBg: Color,
) {
    Box(
        modifier = Modifier
            .width(120.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(
            text = rememberInlineMarkdown(text, linkColor, codeBg),
            style = if (header) style.copy(fontWeight = FontWeight.Bold) else style,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun rememberInlineMarkdown(
    text: String,
    linkColor: Color,
    codeBg: Color,
): AnnotatedString = remember(text, linkColor, codeBg) {
    buildAnnotatedString {
        parseInlineInto(
            text = text,
            start = 0,
            end = text.length,
            builder = this,
            parentStyle = null,
            linkColor = linkColor,
            codeBg = codeBg,
        )
    }
}

private fun parseInlineInto(
    text: String,
    start: Int,
    end: Int,
    builder: AnnotatedString.Builder,
    parentStyle: SpanStyle?,
    linkColor: Color,
    codeBg: Color,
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

        if (c == '\\' && i + 1 < end && text[i + 1] in "\\`*_{}[]()#+-.!~|>") {
            plain.append(text[i + 1])
            i += 2
            continue
        }

        if (c == '`') {
            val close = text.indexOf('`', i + 1)
            if (close in (i + 1) until end) {
                flushPlain()
                val code = text.substring(i + 1, close)
                val merged = (parentStyle ?: SpanStyle()).merge(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBg,
                    ),
                )
                builder.pushStyle(merged)
                builder.append(code)
                builder.pop()
                i = close + 1
                continue
            }
        }

        if ((c == '*' || c == '_') && i + 1 < end && text[i + 1] == c) {
            val marker = text.substring(i, i + 2)
            val close = text.indexOf(marker, i + 2)
            if (close in (i + 2)..end) {
                flushPlain()
                val merged = (parentStyle ?: SpanStyle()).merge(
                    SpanStyle(fontWeight = FontWeight.Bold),
                )
                parseInlineInto(
                    text = text,
                    start = i + 2,
                    end = close,
                    builder = builder,
                    parentStyle = merged,
                    linkColor = linkColor,
                    codeBg = codeBg,
                )
                i = close + 2
                continue
            }
        }

        if (c == '~' && i + 1 < end && text[i + 1] == '~') {
            val close = text.indexOf("~~", i + 2)
            if (close in (i + 2)..end) {
                flushPlain()
                val merged = (parentStyle ?: SpanStyle()).merge(
                    SpanStyle(textDecoration = TextDecoration.LineThrough),
                )
                parseInlineInto(
                    text = text,
                    start = i + 2,
                    end = close,
                    builder = builder,
                    parentStyle = merged,
                    linkColor = linkColor,
                    codeBg = codeBg,
                )
                i = close + 2
                continue
            }
        }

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
                        parseInlineInto(
                            text = text,
                            start = i + 1,
                            end = close,
                            builder = builder,
                            parentStyle = merged,
                            linkColor = linkColor,
                            codeBg = codeBg,
                        )
                        i = close + 1
                        continue
                    }
                }
            }
        }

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
                            color = linkColor,
                            textDecoration = TextDecoration.Underline,
                        ),
                    )
                    parseInlineInto(
                        text = text,
                        start = i + 1,
                        end = closeBracket,
                        builder = builder,
                        parentStyle = merged,
                        linkColor = linkColor,
                        codeBg = codeBg,
                    )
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

        if (trimmed.startsWith("```")) {
            val lang = trimmed.removePrefix("```").trim().takeIf { it.isNotEmpty() }
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size) {
                val current = lines[i]
                if (current.trim().startsWith("```")) {
                    i++
                    break
                }
                codeLines.add(current)
                i++
            }
            blocks.add(MdBlock.CodeBlock(codeLines.joinToString("\n"), lang))
            continue
        }

        if (DIVIDER_REGEX.matches(trimmed)) {
            blocks.add(MdBlock.Divider)
            i++
            continue
        }

        val headingMatch = HEADING_REGEX.matchEntire(trimmed)
        if (headingMatch != null) {
            val level = headingMatch.groupValues[1].length
            val text = headingMatch.groupValues[2].trim()
            blocks.add(MdBlock.Heading(level, text))
            i++
            continue
        }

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