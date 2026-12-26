package com.kus.jiwei.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.SpringSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import com.kus.jiwei.pages.home.HomePage
import com.kus.jiwei.pages.settings.SettingsPage
import com.kus.jiwei.ui.components.AppBottomBar
import com.kus.jiwei.ui.theme.LocalAppSettings
import com.kus.jiwei.ui.theme.bouncySpring

/** 首页 / 设置两个底栏标签，标签切换和底栏样式都来自外观设置。 */
@Composable
fun MainScreen(
    onOpenSubject: (String) -> Unit,
    onOpenAppearance: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(0) }
    val tabAnimation = LocalAppSettings.current.appearance.tabAnimation
    val bouncyOffset: SpringSpec<IntOffset> = bouncySpring()
    val bouncyFloat: SpringSpec<Float> = bouncySpring()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AppBottomBar(
                selected = tab,
                onSelect = { tab = it },
            )
        },
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    if (!tabAnimation) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val direction = if (targetState > initialState) 1 else -1
                        val enter = slideInHorizontally(animationSpec = bouncyOffset) {
                            it * direction / 10
                        } +
                            fadeIn(animationSpec = bouncyFloat) +
                            scaleIn(initialScale = 0.94f, animationSpec = bouncyFloat)
                        val exit = slideOutHorizontally(animationSpec = bouncyOffset) {
                            -it * direction / 14
                        } + fadeOut(animationSpec = bouncyFloat)
                        enter togetherWith exit
                    }
                },
                label = "main-tabs",
            ) { current ->
                when (current) {
                    0 -> HomePage(onOpenSubject = onOpenSubject)
                    else -> SettingsPage(
                        onBack = {},
                        showBack = false,
                        nestedInMain = true,
                        onOpenAppearance = onOpenAppearance,
                    )
                }
            }
        }
    }
}
