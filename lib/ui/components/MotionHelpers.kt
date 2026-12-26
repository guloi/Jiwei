package com.kus.jiwei.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.kus.jiwei.feature.FeatureFlag
import com.kus.jiwei.ui.theme.JiweiMotion
import com.kus.jiwei.ui.theme.LocalAppSettings
import com.kus.jiwei.ui.theme.LocalMotionEnabled

/** 按下去会弹一下的卡片缩放手势，动效关闭时不参与动画。 */
@Composable
fun Modifier.bouncyPress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f,
): Modifier {
    if (!LocalMotionEnabled.current) return this

    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = JiweiMotion.BouncySpring,
        label = "bouncyPress",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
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
