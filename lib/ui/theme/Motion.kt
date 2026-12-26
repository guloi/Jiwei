package com.kus.jiwei.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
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

/** 外观页的动画参数：滑动条按百分比保存。 */
data class MotionConfig(
    val bouncePercent: Int = 18,
    val pressPercent: Int = 5,
    val switchBouncePercent: Int = 10,
) {
    /** 0..1 的回弹幅度 */
    val bounceScale: Float get() = (bouncePercent / 30f).coerceIn(0f, 1f)

    /** 0..1 的按压幅度，10 就是缩 10% */
    val pressScale: Float get() = (pressPercent / 10f).coerceIn(0f, 1f)

    /** 0..0.2 的开关弹动幅度 */
    val switchBounceScale: Float
        get() = (switchBouncePercent / 100f).coerceIn(0f, 0.2f)
}

val LocalMotionConfig = compositionLocalOf { MotionConfig() }

/** 回弹幅度为 0 时是临界阻尼，不弹；越大过冲越明显。 */
@Composable
fun <T> bouncySpring(stiffness: Float = 520f): SpringSpec<T> {
    val config = LocalMotionConfig.current
    return spring(
        dampingRatio = 1f - 0.45f * config.bounceScale,
        stiffness = stiffness,
    )
}

/** 卡片/折叠区域高度变化的弹簧。 */
@Composable
fun bouncySizeSpring(stiffness: Float = 900f): SpringSpec<IntSize> {
    val config = LocalMotionConfig.current
    return spring(
        dampingRatio = 1f - 0.45f * config.bounceScale,
        stiffness = stiffness,
    )
}
