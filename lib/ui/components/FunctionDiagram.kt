@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.kus.jiwei.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kus.jiwei.math.MathExpression
import com.kus.jiwei.model.ArrowCommand
import com.kus.jiwei.model.CircleCommand
import com.kus.jiwei.model.DiagramSpec
import com.kus.jiwei.model.DiagramTextAlign
import com.kus.jiwei.model.DrawCommand
import com.kus.jiwei.model.FunctionPlotCommand
import com.kus.jiwei.model.LineCommand
import com.kus.jiwei.model.PointCommand
import com.kus.jiwei.model.PolygonCommand
import com.kus.jiwei.model.RectCommand
import com.kus.jiwei.model.TextCommand
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private data class SampledFunction(
    val points: List<Pair<Double, Double>>,
    val color: String?,
    val width: Float?,
)

private data class PreparedDiagram(
    val functions: List<SampledFunction>,
)

@Composable
fun FunctionDiagram(
    spec: DiagramSpec,
    modifier: Modifier = Modifier,
) {
    val safeSpec = remember(spec) { sanitizeSpec(spec) }
    val prepared = remember(safeSpec) { prepareDiagram(safeSpec) }
    val textMeasurer = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLowest,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp),
        ) {
            drawDiagram(
                spec = safeSpec,
                prepared = prepared,
                textMeasurer = textMeasurer,
                functionColor = colors.primary,
                lineColor = colors.onSurface,
                axisColor = colors.outline,
                gridColor = colors.outlineVariant.copy(alpha = 0.45f),
                textColor = colors.onSurface,
            )
        }
    }
}

private fun DrawScope.drawDiagram(
    spec: DiagramSpec,
    prepared: PreparedDiagram,
    textMeasurer: TextMeasurer,
    functionColor: Color,
    lineColor: Color,
    axisColor: Color,
    gridColor: Color,
    textColor: Color,
) {
    val padding = 18.dp.toPx()
    val left = padding
    val top = padding
    val right = size.width - padding
    val bottom = size.height - padding
    if (right <= left || bottom <= top) return

    val xRange = spec.xMax - spec.xMin
    val yRange = spec.yMax - spec.yMin
    fun mapX(x: Double): Float = left + ((x - spec.xMin) / xRange * (right - left)).toFloat()
    fun mapY(y: Double): Float = bottom - ((y - spec.yMin) / yRange * (bottom - top)).toFloat()

    fun drawGridLines() {
        if (!spec.showGrid) return
        val xStep = niceStep(xRange)
        var x = ceil(spec.xMin / xStep) * xStep
        while (x <= spec.xMax + 1e-9) {
            val px = mapX(x)
            drawLine(
                color = gridColor,
                start = Offset(px, top),
                end = Offset(px, bottom),
                strokeWidth = 1.dp.toPx(),
            )
            x += xStep
        }
        val yStep = niceStep(yRange)
        var y = ceil(spec.yMin / yStep) * yStep
        while (y <= spec.yMax + 1e-9) {
            val py = mapY(y)
            drawLine(
                color = gridColor,
                start = Offset(left, py),
                end = Offset(right, py),
                strokeWidth = 1.dp.toPx(),
            )
            y += yStep
        }
    }

    fun drawAxes() {
        if (!spec.showAxes) return
        val xAxisValue = 0.0.coerceIn(spec.yMin, spec.yMax)
        val yAxisValue = 0.0.coerceIn(spec.xMin, spec.xMax)
        val xAxisY = mapY(xAxisValue)
        val yAxisX = mapX(yAxisValue)
        val axisWidth = 1.4.dp.toPx()
        drawLine(axisColor, Offset(left, xAxisY), Offset(right, xAxisY), axisWidth)
        drawLine(axisColor, Offset(yAxisX, bottom), Offset(yAxisX, top), axisWidth)
        drawArrowHead(
            end = Offset(right, xAxisY),
            angle = 0f,
            color = axisColor,
            strokeWidth = axisWidth,
            headLength = 9.dp.toPx(),
        )
        drawArrowHead(
            end = Offset(yAxisX, top),
            angle = -Math.PI.toFloat() / 2f,
            color = axisColor,
            strokeWidth = axisWidth,
            headLength = 9.dp.toPx(),
        )
    }

    drawGridLines()
    drawAxes()

    clipRect(left = left, top = top, right = right, bottom = bottom) {
        var functionIndex = 0
        spec.commands.forEach { command ->
            when (command) {
                is FunctionPlotCommand -> {
                    val sampled = prepared.functions.getOrNull(functionIndex)
                    functionIndex++
                    if (sampled != null) {
                        drawFunction(
                            command = command,
                            sampled = sampled,
                            xMin = spec.xMin,
                            xMax = spec.xMax,
                            yMin = spec.yMin,
                            yMax = spec.yMax,
                            mapX = ::mapX,
                            mapY = ::mapY,
                            defaultColor = functionColor,
                            strokeWidth = 2.dp.toPx(),
                        )
                    }
                }

                is LineCommand -> {
                    if (command.x1.isFinite() && command.y1.isFinite() &&
                        command.x2.isFinite() && command.y2.isFinite()
                    ) {
                        drawLine(
                            color = parseColor(command.color, lineColor),
                            start = Offset(mapX(command.x1), mapY(command.y1)),
                            end = Offset(mapX(command.x2), mapY(command.y2)),
                            strokeWidth = strokeWidth(command.width).dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }

                is ArrowCommand -> {
                    if (command.x1.isFinite() && command.y1.isFinite() &&
                        command.x2.isFinite() && command.y2.isFinite()
                    ) {
                        val start = Offset(mapX(command.x1), mapY(command.y1))
                        val end = Offset(mapX(command.x2), mapY(command.y2))
                        val color = parseColor(command.color, lineColor)
                        val width = strokeWidth(command.width).dp.toPx()
                        drawLine(color, start, end, width, cap = StrokeCap.Round)
                        drawArrowHead(
                            end = end,
                            angle = atan2(end.y - start.y, end.x - start.x),
                            color = color,
                            strokeWidth = width,
                            headLength = max(9.dp.toPx(), width * 3.5f),
                        )
                    }
                }

                is CircleCommand -> {
                    if (command.cx.isFinite() && command.cy.isFinite() && command.r.isFinite()) {
                        val centerX = mapX(command.cx)
                        val centerY = mapY(command.cy)
                        val radiusX = abs(mapX(command.cx + command.r) - centerX)
                        val radiusY = abs(mapY(command.cy + command.r) - centerY)
                        drawOval(
                            color = parseColor(command.color, functionColor),
                            topLeft = Offset(centerX - radiusX, centerY - radiusY),
                            size = Size(radiusX * 2f, radiusY * 2f),
                            style = shapeStyle(command.fill, command.width),
                        )
                    }
                }

                is RectCommand -> {
                    if (command.x.isFinite() && command.y.isFinite() &&
                        command.width.isFinite() && command.height.isFinite()
                    ) {
                        val x1 = mapX(command.x)
                        val x2 = mapX(command.x + command.width)
                        val y1 = mapY(command.y)
                        val y2 = mapY(command.y + command.height)
                        drawRect(
                            color = parseColor(command.color, lineColor),
                            topLeft = Offset(min(x1, x2), min(y1, y2)),
                            size = Size(abs(x2 - x1), abs(y2 - y1)),
                            style = shapeStyle(command.fill, command.width),
                        )
                    }
                }

                is PolygonCommand -> {
                    if (command.points.size >= 2) {
                        val path = Path()
                        command.points.forEachIndexed { index, point ->
                            if (point.x.isFinite() && point.y.isFinite()) {
                                val px = mapX(point.x)
                                val py = mapY(point.y)
                                if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                        }
                        if (command.closed) path.close()
                        val color = parseColor(command.color, lineColor)
                        if (command.fill) {
                            drawPath(path, color)
                        } else {
                            drawPath(
                                path,
                                color,
                                style = Stroke(
                                    width = strokeWidth(command.width).dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }
                    }
                }

                is PointCommand -> {
                    if (command.x.isFinite() && command.y.isFinite()) {
                        drawCircle(
                            color = parseColor(command.color, functionColor),
                            radius = (command.r ?: 4f).coerceIn(1f, 16f).dp.toPx(),
                            center = Offset(mapX(command.x), mapY(command.y)),
                        )
                    }
                }

                is TextCommand -> Unit
            }
        }
    }

    if (spec.showAxes) {
        val xAxisY = mapY(0.0.coerceIn(spec.yMin, spec.yMax))
        val yAxisX = mapX(0.0.coerceIn(spec.xMin, spec.xMax))
        drawTopLeftText(
            textMeasurer = textMeasurer,
            text = "x",
            topLeft = Offset(right - 6.dp.toPx(), xAxisY - 20.dp.toPx()),
            color = axisColor,
            sizeSp = 12f,
        )
        drawTopLeftText(
            textMeasurer = textMeasurer,
            text = "y",
            topLeft = Offset(yAxisX + 6.dp.toPx(), top),
            color = axisColor,
            sizeSp = 12f,
        )
    }

    spec.commands.forEach { command ->
        if (command is TextCommand && command.text.isNotBlank()) {
            drawLabel(
                textMeasurer = textMeasurer,
                text = command.text,
                point = Offset(mapX(command.x), mapY(command.y)),
                align = command.align,
                color = parseColor(command.color, textColor),
                sizeSp = (command.size ?: 14f).coerceIn(8f, 48f),
            )
        }
    }
}

private fun DrawScope.drawFunction(
    command: FunctionPlotCommand,
    sampled: SampledFunction,
    xMin: Double,
    xMax: Double,
    yMin: Double,
    yMax: Double,
    mapX: (Double) -> Float,
    mapY: (Double) -> Float,
    defaultColor: Color,
    strokeWidth: Float,
) {
    if (sampled.points.isEmpty()) return
    val path = Path()
    var started = false
    val yMargin = (yMax - yMin) * 4.0
    sampled.points.forEach { (x, y) ->
        val plottable = x.isFinite() && y.isFinite() &&
            y >= yMin - yMargin && y <= yMax + yMargin
        if (!plottable) {
            started = false
            return@forEach
        }
        val px = mapX(x)
        val py = mapY(y)
        if (!px.isFinite() || !py.isFinite()) {
            started = false
            return@forEach
        }
        if (started) {
            path.lineTo(px, py)
        } else {
            path.moveTo(px, py)
            started = true
        }
    }
    drawPath(
        path = path,
        color = parseColor(command.color, defaultColor),
        style = Stroke(
            width = strokeWidth(command.width).dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

private fun DrawScope.drawArrowHead(
    end: Offset,
    angle: Float,
    color: Color,
    strokeWidth: Float,
    headLength: Float,
) {
    val spread = 0.45f
    val first = Offset(
        x = end.x - cos(angle - spread) * headLength,
        y = end.y - sin(angle - spread) * headLength,
    )
    val second = Offset(
        x = end.x - cos(angle + spread) * headLength,
        y = end.y - sin(angle + spread) * headLength,
    )
    drawLine(color, end, first, strokeWidth, cap = StrokeCap.Round)
    drawLine(color, end, second, strokeWidth, cap = StrokeCap.Round)
}

private fun DrawScope.drawLabel(
    textMeasurer: TextMeasurer,
    text: String,
    point: Offset,
    align: DiagramTextAlign,
    color: Color,
    sizeSp: Float,
) {
    val layout = textMeasurer.measure(
        text = text,
        style = TextStyle(color = color, fontSize = sizeSp.sp),
    )
    val width = layout.size.width.toFloat()
    val height = layout.size.height.toFloat()
    val left = when (align) {
        DiagramTextAlign.LEFT -> point.x
        DiagramTextAlign.CENTER -> point.x - width / 2f
        DiagramTextAlign.RIGHT -> point.x - width
    }
    drawText(
        textLayoutResult = layout,
        topLeft = Offset(left, point.y - height / 2f),
    )
}

private fun DrawScope.drawTopLeftText(
    textMeasurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    color: Color,
    sizeSp: Float,
) {
    val layout = textMeasurer.measure(
        text = text,
        style = TextStyle(color = color, fontSize = sizeSp.sp),
    )
    drawText(textLayoutResult = layout, topLeft = topLeft)
}

private fun parseColor(value: String?, fallback: Color): Color {
    val text = value?.trim().orEmpty()
    if (text.isEmpty()) return fallback
    return runCatching {
        Color(AndroidColor.parseColor(text).toLong() and 0xFFFFFFFFL)
    }.getOrDefault(fallback)
}

private fun strokeWidth(value: Float?): Float = (value ?: 2f).coerceIn(0.5f, 12f)

private fun DrawScope.shapeStyle(fill: Boolean, width: Float?) = if (fill) {
    Fill
} else {
    Stroke(
        width = strokeWidth(width).dp.toPx(),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )
}

private fun sanitizeSpec(spec: DiagramSpec): DiagramSpec {
    val xMin = if (spec.xMax > spec.xMin) spec.xMin else -5.0
    val xMax = if (spec.xMax > spec.xMin) spec.xMax else 5.0
    val yMin = if (spec.yMax > spec.yMin) spec.yMin else -5.0
    val yMax = if (spec.yMax > spec.yMin) spec.yMax else 5.0
    return if (xMin == spec.xMin && xMax == spec.xMax &&
        yMin == spec.yMin && yMax == spec.yMax
    ) {
        spec
    } else {
        spec.copy(xMin = xMin, xMax = xMax, yMin = yMin, yMax = yMax)
    }
}

private fun prepareDiagram(spec: DiagramSpec): PreparedDiagram {
    val functions = spec.commands
        .filterIsInstance<FunctionPlotCommand>()
        .map { command ->
            val expression = runCatching { MathExpression.parse(command.expr) }.getOrNull()
            if (expression == null) {
                SampledFunction(emptyList(), command.color, command.width)
            } else {
                val start = command.xMin ?: spec.xMin
                val end = command.xMax ?: spec.xMax
                val from = if (end > start) start else spec.xMin
                val to = if (end > start) end else spec.xMax
                val samples = 360
                val points = List(samples) { index ->
                    val x = from + (to - from) * index / (samples - 1)
                    x to expression.evaluate(x)
                }
                SampledFunction(points, command.color, command.width)
            }
        }
    return PreparedDiagram(functions)
}

private fun niceStep(range: Double): Double {
    val raw = (range / 8.0).coerceAtLeast(1e-9)
    val exponent = floor(log10(raw))
    val scale = 10.0.pow(exponent)
    val fraction = raw / scale
    val nice = when {
        fraction <= 1.0 -> 1.0
        fraction <= 2.0 -> 2.0
        fraction <= 5.0 -> 5.0
        else -> 10.0
    }
    return nice * scale
}
