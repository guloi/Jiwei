package com.kus.jiwei.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.kus.jiwei.feature.FeatureFlag
import com.kus.jiwei.ui.theme.LocalMotionConfig
import com.kus.jiwei.ui.theme.LocalAppSettings
import com.kus.jiwei.ui.theme.bouncySpring
import kotlinx.coroutines.delay

/**
 * 轻按缩一小下，按住超过 320ms 再加深，松手弹回来。
 * 缩多少跟着外观页的「按压弹动」走；幅度 0 时完全不缩。
 */
@Composable
fun rememberPressScale(pressed: Boolean, enabled: Boolean = true): Float {
    val config = LocalMotionConfig.current
    val target = 1f - 0.1f * config.pressScale
    val scale = remember { Animatable(1f) }
    var wasPressed by remember { mutableStateOf(false) }
    val pressSpec = remember {
        spring<Float>(dampingRatio = 0.5f, stiffness = 2600f)
    }
    val releaseSpring: SpringSpec<Float> = bouncySpring(stiffness = 900f)
    val settleSpring: SpringSpec<Float> = bouncySpring(stiffness = 700f)
    val pressSpring: SpringSpec<Float> = bouncySpring(stiffness = 900f)

    LaunchedEffect(pressed, enabled, target) {
        when {
            !enabled -> {
                wasPressed = false
                scale.animateTo(1f, pressSpring)
            }

            pressed -> {
                wasPressed = true
                val light = 1f - (1f - target) * 0.4f
                scale.animateTo(light, pressSpec)
                delay(320L)
                scale.animateTo(target, pressSpring)
            }

            wasPressed -> {
                wasPressed = false
                val overshoot = 1f + 0.4f * (1f - target)
                scale.animateTo(overshoot, releaseSpring)
                scale.animateTo(1f, settleSpring)
            }

            else -> scale.animateTo(1f, pressSpring)
        }
    }
    return scale.value
}

/** 按下去会缩一下再弹回来的卡片/行手势。 */
@Composable
fun Modifier.bouncyPress(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = rememberPressScale(pressed, enabled)
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** 选中 / 开关切换时的一次回弹缩放。第一次组合不播。 */
@Composable
fun rememberBouncePop(
    key: Any?,
    amount: Float = 0.2f,
    scaleWithBounce: Boolean = true,
): Float {
    val config = LocalMotionConfig.current
    val amp = if (scaleWithBounce) config.bounceScale else 1f
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    val startSpec = remember { spring<Float>(dampingRatio = 0.5f, stiffness = 1400f) }
    val settle: SpringSpec<Float> = bouncySpring(stiffness = 620f)

    LaunchedEffect(key) {
        if (first) {
            first = false
            return@LaunchedEffect
        }
        if (amp <= 0f || amount <= 0f) return@LaunchedEffect
        scale.snapTo(1f)
        scale.animateTo(1f + amount * amp, startSpec)
        scale.animateTo(1f, settle)
    }
    return scale.value
}

/** 统一的点击入口：按设置在点击前发一个轻触觉。 */
@Composable
fun rememberHapticClick(action: () -> Unit): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val settings = LocalAppSettings.current
    return {
        if (settings.featureEnabled(FeatureFlag.HAPTIC_FEEDBACK)) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        action()
    }
}
