package com.kus.jiwei.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * AI 输出的函数/示意图描述。
 * 坐标是数学坐标：x 向右，y 向上；xMin...yMax 指定可视范围。
 */
@Serializable
data class DiagramSpec(
    val xMin: Double = -5.0,
    val xMax: Double = 5.0,
    val yMin: Double = -5.0,
    val yMax: Double = 5.0,
    val showAxes: Boolean = true,
    val showGrid: Boolean = false,
    val commands: List<DrawCommand> = emptyList(),
)

@Serializable
data class DiagramPoint(
    val x: Double,
    val y: Double,
)

@Serializable
enum class DiagramTextAlign {
    @SerialName("left")
    LEFT,

    @SerialName("center")
    CENTER,

    @SerialName("right")
    RIGHT,
}

@Serializable
sealed interface DrawCommand

@Serializable
@SerialName("function")
data class FunctionPlotCommand(
    val expr: String,
    val xMin: Double? = null,
    val xMax: Double? = null,
    val color: String? = null,
    val strokeWidth: Float? = null,
) : DrawCommand

@Serializable
@SerialName("line")
data class LineCommand(
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double,
    val color: String? = null,
    val strokeWidth: Float? = null,
) : DrawCommand

@Serializable
@SerialName("arrow")
data class ArrowCommand(
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double,
    val color: String? = null,
    val strokeWidth: Float? = null,
) : DrawCommand

@Serializable
@SerialName("circle")
data class CircleCommand(
    val cx: Double,
    val cy: Double,
    val r: Double,
    val color: String? = null,
    val fill: Boolean = false,
    val strokeWidth: Float? = null,
) : DrawCommand

@Serializable
@SerialName("rect")
data class RectCommand(
    val x: Double,
    val y: Double,
    val width: Double,
    val height: Double,
    val color: String? = null,
    val fill: Boolean = false,
    val strokeWidth: Float? = null,
) : DrawCommand

@Serializable
@SerialName("polygon")
data class PolygonCommand(
    val points: List<DiagramPoint>,
    val closed: Boolean = true,
    val color: String? = null,
    val fill: Boolean = false,
    val strokeWidth: Float? = null,
) : DrawCommand

@Serializable
@SerialName("point")
data class PointCommand(
    val x: Double,
    val y: Double,
    val color: String? = null,
    val r: Float? = null,
) : DrawCommand

@Serializable
@SerialName("text")
data class TextCommand(
    val x: Double,
    val y: Double,
    val text: String,
    val color: String? = null,
    val size: Float? = null,
    val align: DiagramTextAlign = DiagramTextAlign.CENTER,
) : DrawCommand
