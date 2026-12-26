package com.kus.jiwei.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.IntSize

/** 全应用共用的动效参数：缓动、弹簧、时长。 */
object JiweiMotion {
    val BouncySpring: SpringSpec<Float> = spring(
        dampingRatio = 0.52f,
        stiffness = Spring.StiffnessMediumLow,
    )

    val GentleSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessMediumLow,
    )

    /** 卡片/折叠区域的高度变化：带一点回弹。 */
    val SizeSpring: SpringSpec<IntSize> = spring(
        dampingRatio = 0.62f,
        stiffness = Spring.StiffnessMediumLow,
    )

    val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val DecelerateEasing = CubicBezierEasing(0.1f, 0.9f, 0.2f, 1f)
    val StandardEasing = FastOutSlowInEasing

    const val FastDurationMs = 180
    const val MediumDurationMs = 320
    const val SlowDurationMs = 480
}

val LocalMotionEnabled = compositionLocalOf { true }
