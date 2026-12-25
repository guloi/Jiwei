package com.kus.jiwei.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import com.kus.jiwei.ui.theme.JiweiMotion
import com.kus.jiwei.ui.theme.LocalMotionEnabled

@Composable
fun MotionVisibility(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    if (LocalMotionEnabled.current) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(JiweiMotion.FastDurationMs)) +
                expandVertically(animationSpec = JiweiMotion.SizeSpring),
            exit = fadeOut(tween(JiweiMotion.FastDurationMs)) +
                shrinkVertically(animationSpec = JiweiMotion.SizeSpring),
        ) {
            content()
        }
    } else if (visible) {
        content()
    }
}
