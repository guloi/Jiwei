package com.kus.jiwei.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import com.kus.jiwei.ui.theme.bouncySizeSpring
import com.kus.jiwei.ui.theme.bouncySpring

@Composable
fun MotionVisibility(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = bouncySpring()) +
            expandVertically(animationSpec = bouncySizeSpring()),
        exit = fadeOut(animationSpec = bouncySpring()) +
            shrinkVertically(animationSpec = bouncySizeSpring()),
    ) {
        content()
    }
}
