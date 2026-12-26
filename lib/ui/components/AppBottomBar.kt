package com.kus.jiwei.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kus.jiwei.ui.theme.LocalAppSettings
import com.kus.jiwei.ui.theme.bouncySpring

/** 底栏：支持 MD3 样式、悬浮样式、经典样式和是否显示文字。 */
@Composable
fun AppBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val appearance = LocalAppSettings.current.appearance
    val labels = appearance.bottomBarLabels
    val homeLabel: (@Composable () -> Unit)? = if (labels) ({ Text("首页") }) else null
    val settingsLabel: (@Composable () -> Unit)? = if (labels) ({ Text("设置") }) else null

    if (appearance.floatingBottomBar) {
        Box(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 4.dp,
            ) {
                NavigationBar(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                ) {
                    NavItem(
                        selected = selected == 0,
                        icon = Icons.Filled.Home,
                        label = homeLabel,
                        onClick = { onSelect(0) },
                    )
                    NavItem(
                        selected = selected == 1,
                        icon = Icons.Filled.Settings,
                        label = settingsLabel,
                        onClick = { onSelect(1) },
                    )
                }
            }
        }
        return
    }

    if (appearance.bottomBarMd3) {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            NavItem(
                selected = selected == 0,
                icon = Icons.Filled.Home,
                label = homeLabel,
                onClick = { onSelect(0) },
            )
            NavItem(
                selected = selected == 1,
                icon = Icons.Filled.Settings,
                label = settingsLabel,
                onClick = { onSelect(1) },
            )
        }
        return
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ClassicItem(
                selected = selected == 0,
                icon = Icons.Filled.Home,
                label = "首页",
                showLabel = labels,
                onClick = { onSelect(0) },
            )
            ClassicItem(
                selected = selected == 1,
                icon = Icons.Filled.Settings,
                label = "设置",
                showLabel = labels,
                onClick = { onSelect(1) },
            )
        }
    }
}

@Composable
private fun RowScope.NavItem(
    selected: Boolean,
    icon: ImageVector,
    label: (@Composable () -> Unit)?,
    onClick: () -> Unit,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = null) },
        label = label,
    )
}

@Composable
private fun ClassicItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    showLabel: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val color by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = bouncySpring(),
        label = "bottom-bar-item-color",
    )
    val indicator by animateDpAsState(
        targetValue = if (selected) 18.dp else 0.dp,
        animationSpec = bouncySpring(),
        label = "bottom-bar-indicator",
    )
    val pop by animateFloatAsState(
        targetValue = if (selected) 1.15f else 1f,
        animationSpec = bouncySpring(),
        label = "bottom-bar-icon-pop",
    )
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .bouncyPress(interaction)
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .width(indicator)
                .height(3.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.height(3.dp))
        Icon(
            icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.graphicsLayer {
                scaleX = pop
                scaleY = pop
            },
        )
        if (showLabel) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        }
    }
}
