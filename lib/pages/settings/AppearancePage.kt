@file:OptIn(ExperimentalLayoutApi::class)

package com.kus.jiwei.pages.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ToggleOn
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.kus.jiwei.main.LocalAppContainer
import com.kus.jiwei.model.AccentPreset
import com.kus.jiwei.model.ColorSpec
import com.kus.jiwei.model.ColorStyle
import com.kus.jiwei.model.ThemeMode
import com.kus.jiwei.ui.components.bouncyPress
import com.kus.jiwei.ui.components.rememberBouncePop
import com.kus.jiwei.ui.components.rememberPressScale
import com.kus.jiwei.ui.theme.LocalAppSettings
import com.kus.jiwei.ui.theme.LocalMotionConfig
import com.kus.jiwei.ui.theme.accentSwatch
import com.kus.jiwei.ui.theme.bouncySizeSpring
import com.kus.jiwei.ui.theme.bouncySpring
import java.util.Locale

private val ACCENT_CHOICES = listOf(
    AccentPreset.DEFAULT_GREEN,
    AccentPreset.PINK,
    AccentPreset.RED,
    AccentPreset.ORANGE,
    AccentPreset.GOLD,
    AccentPreset.YELLOW,
    AccentPreset.ACID,
    AccentPreset.LIGHT_GREEN,
    AccentPreset.GREEN,
    AccentPreset.TEAL,
    AccentPreset.CYAN,
    AccentPreset.SKY,
    AccentPreset.BLUE,
    AccentPreset.INDIGO,
    AccentPreset.PURPLE,
    AccentPreset.DEEP_PURPLE,
    AccentPreset.BLUE_GREY,
    AccentPreset.BROWN,
    AccentPreset.GREY,
)

@Composable
fun AppearancePage(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val settings = LocalAppSettings.current
    val appearance = settings.appearance
    val systemDark = isSystemInDarkTheme()
    val dark = when (appearance.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val updateAppearance: ((com.kus.jiwei.model.AppearanceSettings) -> com.kus.jiwei.model.AppearanceSettings) -> Unit =
        { transform ->
            container.settingsRepository.update { current ->
                current.copy(appearance = transform(current.appearance))
            }
        }

    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicActive = appearance.dynamicColor && dynamicSupported
    var pickStyle by remember { mutableStateOf(false) }
    var pickSpec by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppearanceTopBar(onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
        ) {
            item {
                SectionLabel("配色")
            }
            item {
                FlatCard {
                    SwitchRow(
                        title = "莫奈取色",
                        subtitle = "使用壁纸生成的 Material You 配色",
                        checked = dynamicActive,
                        enabled = dynamicSupported,
                        onCheckedChange = { checked ->
                            updateAppearance { it.copy(dynamicColor = checked) }
                        },
                    )
                    SectionBody(expanded = !dynamicActive) {
                        RowDivider()
                        AccentPicker(
                            appearance = appearance,
                            dark = dark,
                            onSelect = { preset ->
                                updateAppearance { it.copy(accent = preset) }
                            },
                            onCustom = { color ->
                                updateAppearance {
                                    it.copy(
                                        accent = AccentPreset.CUSTOM,
                                        customAccent = color,
                                    )
                                }
                            },
                        )
                    }
                    RowDivider()
                    ValueRow(
                        title = "色彩风格",
                        subtitle = if (dynamicActive) {
                            "动态取色时也使用的调色板方案"
                        } else {
                            "Material 调色板方案"
                        },
                        value = appearance.colorStyle.label,
                        onClick = { pickStyle = true },
                    )
                    RowDivider()
                    ValueRow(
                        title = "色彩标准",
                        subtitle = "Material 规范版本与对比度档位",
                        value = appearance.colorSpec.label,
                        onClick = { pickSpec = true },
                    )
                }
            }

            item {
                SectionLabel("底栏")
            }
            item {
                FlatCard {
                    SwitchRow(
                        title = "MD3 样式",
                        subtitle = "非悬浮时使用 Material3 底栏",
                        checked = appearance.bottomBarMd3,
                        onCheckedChange = { checked ->
                            updateAppearance { it.copy(bottomBarMd3 = checked) }
                        },
                    )
                    RowDivider()
                    SwitchRow(
                        title = "悬浮底栏",
                        subtitle = "浮在页面底部，选中项是圆角胶囊",
                        checked = appearance.floatingBottomBar,
                        onCheckedChange = { checked ->
                            updateAppearance { it.copy(floatingBottomBar = checked) }
                        },
                    )
                    RowDivider()
                    SwitchRow(
                        title = "显示文字",
                        subtitle = "关闭后只显示图标",
                        checked = appearance.bottomBarLabels,
                        onCheckedChange = { checked ->
                            updateAppearance { it.copy(bottomBarLabels = checked) }
                        },
                    )
                }
            }

            item {
                SectionLabel("动画")
            }
            item {
                FlatCard {
                    SwitchRow(
                        title = "首页背景渐变",
                        subtitle = "从主题色淡出到普通背景",
                        checked = appearance.homeGradient,
                        onCheckedChange = { checked ->
                            updateAppearance { it.copy(homeGradient = checked) }
                        },
                    )
                    RowDivider()
                    SwitchRow(
                        title = "标签切换动画",
                        subtitle = "首页和设置之间横向滑入并弹一下",
                        checked = appearance.tabAnimation,
                        onCheckedChange = { checked ->
                            updateAppearance { it.copy(tabAnimation = checked) }
                        },
                    )
                    RowDivider()
                    SwitchRow(
                        title = "页面过渡",
                        subtitle = "打开分类设置时滑动切入",
                        checked = appearance.pageTransition,
                        onCheckedChange = { checked ->
                            updateAppearance { it.copy(pageTransition = checked) }
                        },
                    )
                    RowDivider()
                    SliderRow(
                        title = "回弹幅度",
                        subtitle = "按钮、开关和选项弹一下的幅度，0 为关闭",
                        value = appearance.bouncePercent,
                        range = 0f..30f,
                        steps = 29,
                        display = if (appearance.bouncePercent <= 0) {
                            "关闭"
                        } else {
                            "${appearance.bouncePercent}%"
                        },
                        onChange = { value ->
                            updateAppearance { it.copy(bouncePercent = value.coerceIn(0, 30)) }
                        },
                    )
                    RowDivider()
                    SliderRow(
                        title = "按压弹动",
                        subtitle = "按下可点区域时缩一下再弹回来，0 为关闭",
                        value = appearance.pressPercent,
                        range = 0f..10f,
                        steps = 9,
                        display = if (appearance.pressPercent <= 0) {
                            "关闭"
                        } else {
                            "${appearance.pressPercent}%"
                        },
                        onChange = { value ->
                            updateAppearance { it.copy(pressPercent = value.coerceIn(0, 10)) }
                        },
                    )
                    RowDivider()
                    SliderRow(
                        title = "开关弹动",
                        subtitle = "切换开关时整行弹一下的幅度，0 为关闭",
                        value = appearance.switchBouncePercent,
                        range = 0f..20f,
                        steps = 19,
                        display = if (appearance.switchBouncePercent <= 0) {
                            "关闭"
                        } else {
                            "${appearance.switchBouncePercent}%"
                        },
                        onChange = { value ->
                            updateAppearance {
                                it.copy(switchBouncePercent = value.coerceIn(0, 20))
                            }
                        },
                    )
                }
            }
        }
    }

    if (pickStyle) {
        AppearanceChoiceDialog(
            title = "色彩风格",
            options = ColorStyle.entries.map { it.name to it.label },
            selected = appearance.colorStyle.name,
            onDismiss = { pickStyle = false },
            onSelect = { id ->
                updateAppearance { it.copy(colorStyle = ColorStyle.of(id)) }
            },
        )
    }
    if (pickSpec) {
        AppearanceChoiceDialog(
            title = "色彩标准",
            options = ColorSpec.entries.map { it.name to it.label },
            selected = appearance.colorSpec.name,
            onDismiss = { pickSpec = false },
            onSelect = { id ->
                updateAppearance { it.copy(colorSpec = ColorSpec.of(id)) }
            },
        )
    }
}

@Composable
private fun AppearanceTopBar(onBack: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 4.dp, end = 20.dp, top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                interactionSource = interaction,
                modifier = Modifier.bouncyPress(interaction),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("外观", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "配色、底栏样式和动画",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp),
    )
}

@Composable
private fun FlatCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = bouncySizeSpring()),
        content = content,
    )
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
    )
}

@Composable
private fun SectionBody(
    expanded: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = expanded
    AnimatedVisibility(
        visibleState = state,
        enter = expandVertically(animationSpec = bouncySizeSpring()) +
            fadeIn(animationSpec = bouncySpring()),
        exit = shrinkVertically(animationSpec = bouncySizeSpring()) +
            fadeOut(animationSpec = bouncySpring()),
    ) {
        Column(content = content)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val rowInteraction = remember { MutableInteractionSource() }
    val switchInteraction = remember { MutableInteractionSource() }
    val rowPressed by rowInteraction.collectIsPressedAsState()
    val switchPressed by switchInteraction.collectIsPressedAsState()
    val pressScale = rememberPressScale(rowPressed || switchPressed, enabled)
    val pop = rememberBouncePop(
        key = checked,
        amount = LocalMotionConfig.current.switchBounceScale,
        scaleWithBounce = false,
    )
    val titleColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(
        alpha = if (enabled) 1f else 0.38f,
    )
    val iconTint = if (enabled) {
        if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val scale = pressScale * pop
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                enabled = enabled,
            ) {
                onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = appearanceIcon(title),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor,
            )
        }
        Spacer(Modifier.width(14.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            interactionSource = switchInteraction,
            colors = SwitchDefaults.colors(
                checkedBorderColor = MaterialTheme.colorScheme.primary,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
            ),
            thumbContent = {
                val progress by animateFloatAsState(
                    targetValue = if (checked) 1f else 0f,
                    animationSpec = bouncySpring(),
                    label = "switch-thumb",
                )
                Box(Modifier.size(SwitchDefaults.IconSize)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = 1f - progress
                                rotationZ = -90f * progress
                                val scale = 0.6f + 0.4f * (1f - progress)
                                scaleX = scale
                                scaleY = scale
                            },
                    )
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = progress
                                rotationZ = 90f * (1f - progress)
                                val scale = 0.6f + 0.4f * progress
                                scaleX = scale
                                scaleY = scale
                            },
                    )
                }
            },
        )
    }
}

@Composable
private fun ValueRow(
    title: String,
    subtitle: String,
    value: String,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .bouncyPress(interaction)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = appearanceIcon(title),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SliderRow(
    title: String,
    subtitle: String,
    value: Int,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    display: String,
    onChange: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = appearanceIcon(title),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = display,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
        Slider(
            value = value.toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = { onChange(it.toInt()) },
            valueRange = range,
            steps = steps,
        )
    }
}

@Composable
private fun AccentPicker(
    appearance: com.kus.jiwei.model.AppearanceSettings,
    dark: Boolean,
    onSelect: (AccentPreset) -> Unit,
    onCustom: (Long) -> Unit,
) {
    var pickCustom by remember { mutableStateOf(false) }
    val currentColor = if (appearance.accent == AccentPreset.CUSTOM) {
        appearance.customAccent
    } else {
        appearance.accent.seed
    }
    val customSelected = ACCENT_CHOICES.none { it.seed == currentColor }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AccentSwatch(
                color = currentColor,
                label = "自定义",
                selected = customSelected,
                appearance = appearance,
                dark = dark,
                onClick = { pickCustom = true },
            )
            ACCENT_CHOICES.forEach { preset ->
                AccentSwatch(
                    color = preset.seed,
                    label = preset.label,
                    selected = currentColor == preset.seed,
                    appearance = appearance,
                    dark = dark,
                    onClick = { onSelect(preset) },
                )
            }
        }
    }

    if (pickCustom) {
        CustomAccentDialog(
            initialColor = currentColor,
            onDismiss = { pickCustom = false },
            onConfirm = { color ->
                onCustom(color)
                pickCustom = false
            },
        )
    }
}

@Composable
private fun AccentSwatch(
    color: Long,
    label: String,
    selected: Boolean,
    appearance: com.kus.jiwei.model.AppearanceSettings,
    dark: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val swatch = remember(color, appearance.colorStyle, appearance.colorSpec, dark) {
        runCatching {
            accentSwatch(
                seed = Color(color),
                style = appearance.colorStyle,
                spec = appearance.colorSpec,
                dark = dark,
            )
        }.getOrNull()
    }
    val fallback = Color(color)
    val primary = swatch?.first ?: fallback
    val tertiary = swatch?.second ?: fallback
    val container = swatch?.third ?: fallback
    val labelColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = bouncySpring(),
        label = "accent-label",
    )
    val pop = rememberBouncePop(selected)

    Column(
        modifier = Modifier
            .width(56.dp)
            .graphicsLayer {
                scaleX = pop
                scaleY = pop
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .bouncyPress(interaction),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.inverseOnSurface),
            ) {
                val pad = 6.dp.toPx()
                val radius = (size.minDimension - pad * 2f) / 2f
                val left = (size.width - radius * 2f) / 2f
                val top = (size.height - radius * 2f) / 2f
                val arcSize = Size(radius * 2f, radius * 2f)
                val topLeft = Offset(left, top)
                drawArc(primary, 180f, 180f, true, topLeft, arcSize)
                drawArc(tertiary, 90f, 90f, true, topLeft, arcSize)
                drawArc(container, 0f, 90f, true, topLeft, arcSize)
            }
            AnimatedVisibility(
                visible = selected,
                enter = androidx.compose.animation.scaleIn(
                    initialScale = 0.5f,
                    animationSpec = bouncySpring(),
                ) + androidx.compose.animation.fadeIn(animationSpec = bouncySpring()),
                exit = androidx.compose.animation.scaleOut(
                    targetScale = 0.5f,
                    animationSpec = bouncySpring(),
                ) + androidx.compose.animation.fadeOut(animationSpec = bouncySpring()),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "已选中",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        )
    }
}

@Composable
private fun AppearanceChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (id, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(id)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = id == selected,
                            onClick = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

@Composable
private fun CustomAccentDialog(
    initialColor: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val initial = remember(initialColor) {
        FloatArray(3).also { hsl ->
            ColorUtils.colorToHSL(Color(initialColor).toArgb(), hsl)
        }
    }
    var hue by remember(initialColor) { mutableFloatStateOf(initial[0]) }
    var saturation by remember(initialColor) { mutableFloatStateOf(initial[1]) }
    var lightness by remember(initialColor) { mutableFloatStateOf(initial[2]) }
    val preview = Color(
        ColorUtils.HSLToColor(floatArrayOf(hue, saturation, lightness)).toLong() and 0xFFFFFFFFL,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义颜色") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(preview),
                    )
                    Text(
                        text = String.format(Locale.US, "#%06X", preview.toArgb() and 0xFFFFFF),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text("色相", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = hue,
                    onValueChange = { hue = it },
                    valueRange = 0f..360f,
                )
                Text("饱和度", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = saturation,
                    onValueChange = { saturation = it },
                    valueRange = 0f..1f,
                )
                Text("明度", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = lightness,
                    onValueChange = { lightness = it },
                    valueRange = 0f..1f,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(preview.toArgb().toLong() and 0xFFFFFFFFL)
                },
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

private fun appearanceIcon(title: String): ImageVector = when {
    title.contains("取色") || title.contains("色彩") || title.contains("配色") ->
        Icons.Outlined.Palette
    title.contains("MD3") || title.contains("样式") -> Icons.Outlined.Style
    title.contains("底栏") -> Icons.Outlined.Dock
    title.contains("显示文字") -> Icons.Outlined.TextFields
    title.contains("首页") || title.contains("背景") -> Icons.Outlined.Wallpaper
    title.contains("标签切换") -> Icons.Outlined.Animation
    title.contains("页面") || title.contains("过渡") -> Icons.Outlined.AutoAwesomeMotion
    title.contains("回弹") -> Icons.Outlined.Waves
    title.contains("按压") -> Icons.Outlined.TouchApp
    title.contains("开关弹动") -> Icons.Outlined.ToggleOn
    else -> Icons.Outlined.Palette
}
