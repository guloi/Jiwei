@file:OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3Api::class,
)

package com.kus.jiwei.pages.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kus.jiwei.BuildConfig
import com.kus.jiwei.feature.FeatureRegistry
import com.kus.jiwei.main.LocalAppContainer
import com.kus.jiwei.model.AccentPreset
import com.kus.jiwei.model.AppSettings
import com.kus.jiwei.model.ColorSpec
import com.kus.jiwei.model.ColorStyle
import com.kus.jiwei.model.ThemeMode
import com.kus.jiwei.ui.components.SettingSwitchRow
import com.kus.jiwei.ui.components.SettingsCard
import com.kus.jiwei.ui.components.MotionVisibility
import com.kus.jiwei.ui.components.ExplanationModeSelector
import com.kus.jiwei.network.BilibiliTranslator
import com.kus.jiwei.model.AiExplainSource
import java.util.Locale
import kotlinx.coroutines.flow.collect

@Composable
fun SettingsPage(
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { SettingsViewModel(container.settingsRepository) }
        },
    )
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message.text)
        }
    }

    var showAiKey by rememberSaveable { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportSettings(context.contentResolver, uri)
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importSettings(context.contentResolver, uri)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                SettingsSection(title = "外观") {
                    Column {
                        ThemeModeSelector(
                            current = settings.appearance.themeMode,
                            onSelect = { mode ->
                                viewModel.update {
                                    it.copy(appearance = it.appearance.copy(themeMode = mode))
                                }
                            },
                        )
                        Spacer(Modifier.height(14.dp))
                        val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        val dynamicActive = settings.appearance.dynamicColor && dynamicSupported
                        SettingSwitchRow(
                            title = "莫奈动态取色",
                            description = if (dynamicSupported) {
                                "使用壁纸颜色；颜色标准与预设会自动收起"
                            } else {
                                "需要 Android 12 及以上"
                            },
                            checked = dynamicActive,
                            enabled = dynamicSupported,
                            onCheckedChange = { checked ->
                                viewModel.update {
                                    it.copy(
                                        appearance = it.appearance.copy(dynamicColor = checked),
                                    )
                                }
                            },
                        )
                        MotionVisibility(visible = !dynamicActive) {
                            Column(
                                modifier = Modifier.padding(top = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                ColorSpecSelector(
                                    current = settings.appearance.colorSpec,
                                    onSelect = { spec ->
                                        viewModel.update {
                                            it.copy(
                                                appearance = it.appearance.copy(colorSpec = spec),
                                            )
                                        }
                                    },
                                )
                                Text(
                                    text = "色彩风格",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ColorStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = settings.appearance.colorStyle == style,
                                            onClick = {
                                                viewModel.update {
                                                    it.copy(
                                                        appearance = it.appearance.copy(
                                                            colorStyle = style,
                                                        ),
                                                    )
                                                }
                                            },
                                            label = { Text(style.label) },
                                        )
                                    }
                                }
                                Text(
                                    text = "强调色预设",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                AccentChips(
                                    current = settings.appearance.accent,
                                    customAccent = settings.appearance.customAccent,
                                    onSelect = { preset ->
                                        viewModel.update {
                                            it.copy(
                                                appearance = it.appearance.copy(accent = preset),
                                            )
                                        }
                                    },
                                )
                                if (settings.appearance.accent == AccentPreset.CUSTOM) {
                                    CustomAccentEditor(
                                        colorValue = settings.appearance.customAccent,
                                        onChange = { color ->
                                            viewModel.update {
                                                it.copy(
                                                    appearance = it.appearance.copy(
                                                        accent = AccentPreset.CUSTOM,
                                                        customAccent = color,
                                                    ),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = "功能开关") {
                    Column {
                        FeatureRegistry.all.forEach { feature ->
                            SettingSwitchRow(
                                title = feature.title,
                                description = feature.description,
                                checked = settings.featureEnabled(feature),
                                onCheckedChange = { checked ->
                                    viewModel.update { it.withFeature(feature, checked) }
                                },
                            )
                        }
                    }
                }
            }

            item {
    SettingsSection(title = "翻译") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "使用 B 站 Index-Translate 免费接口补全缺失的英语释义，" +
                    "不需要填写 API Key。公共接口可能限流。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = settings.translator.targetLanguage,
                onValueChange = { value ->
                    viewModel.update {
                        it.copy(
                            translator = it.translator.copy(targetLanguage = value),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("目标语言") },
                supportingText = { Text("例如 zh-Hans、zh-Hant、ja") },
                singleLine = true,
            )
            Text(
                text = "模型",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BilibiliTranslator.AVAILABLE_MODELS.forEach { (id, label) ->
                    FilterChip(
                        selected = settings.translator.model == id,
                        onClick = {
                            viewModel.update {
                                it.copy(translator = it.translator.copy(model = id))
                            }
                        },
                        label = { Text(label) },
                    )
                }
            }

            Text(
                text = "单词短释义（meaning-word）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            SettingSwitchRow(
                title = "使用自定义提示词",
                description = "影响单词旁的中文短释义",
                checked = settings.translator.useCustomPrompt,
                onCheckedChange = { checked ->
                    viewModel.update {
                        it.copy(translator = it.translator.copy(useCustomPrompt = checked))
                    }
                },
            )
            OutlinedTextField(
                value = settings.translator.customPrompt,
                onValueChange = { value ->
                    viewModel.update {
                        it.copy(
                            translator = it.translator.copy(
                                customPrompt = value,
                                useCustomPrompt = if (value.isNotBlank()) {
                                    true
                                } else {
                                    it.translator.useCustomPrompt
                                },
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("短释义提示词") },
                supportingText = { Text("输入内容后会自动启用") },
                minLines = 2,
                maxLines = 5,
            )

            Text(
                text = "单词释义（meaning）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            SettingSwitchRow(
                title = "使用自定义提示词",
                description = "影响单词页“释义”卡片里由 AI 生成的 meaning",
                checked = settings.translator.useMeaningPrompt,
                onCheckedChange = { checked ->
                    viewModel.update {
                        it.copy(translator = it.translator.copy(useMeaningPrompt = checked))
                    }
                },
            )
            OutlinedTextField(
                value = settings.translator.meaningPrompt,
                onValueChange = { value ->
                    viewModel.update {
                        it.copy(
                            translator = it.translator.copy(
                                meaningPrompt = value,
                                useMeaningPrompt = if (value.isNotBlank()) {
                                    true
                                } else {
                                    it.translator.useMeaningPrompt
                                },
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("释义提示词") },
                supportingText = { Text("例如：结合词根词缀给出释义；输出 2~3 个常用义项") },
                minLines = 2,
                maxLines = 5,
            )

            Text(
                text = "学习笔记（note）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            SettingSwitchRow(
                title = "使用自定义提示词",
                description = "影响单词页“笔记”卡片里由 AI 生成的 note",
                checked = settings.translator.useNotePrompt,
                onCheckedChange = { checked ->
                    viewModel.update {
                        it.copy(translator = it.translator.copy(useNotePrompt = checked))
                    }
                },
            )
            OutlinedTextField(
                value = settings.translator.notePrompt,
                onValueChange = { value ->
                    viewModel.update {
                        it.copy(
                            translator = it.translator.copy(
                                notePrompt = value,
                                useNotePrompt = if (value.isNotBlank()) {
                                    true
                                } else {
                                    it.translator.useNotePrompt
                                },
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("笔记提示词") },
                supportingText = { Text("例如：列出 3 个常用搭配和 1 个记忆技巧") },
                minLines = 2,
                maxLines = 5,
            )

            Text(
                text = "语法笔记（grammarNote）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            SettingSwitchRow(
                title = "使用自定义提示词",
                description = "影响语法笔记页里由 AI 生成的 grammarNote",
                checked = settings.translator.useGrammarPrompt,
                onCheckedChange = { checked ->
                    viewModel.update {
                        it.copy(translator = it.translator.copy(useGrammarPrompt = checked))
                    }
                },
            )
            OutlinedTextField(
                value = settings.translator.grammarPrompt,
                onValueChange = { value ->
                    viewModel.update {
                        it.copy(
                            translator = it.translator.copy(
                                grammarPrompt = value,
                                useGrammarPrompt = if (value.isNotBlank()) {
                                    true
                                } else {
                                    it.translator.useGrammarPrompt
                                },
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("语法笔记提示词") },
                supportingText = { Text("例如：重点说明时态用法、句型搭配和易错点") },
                minLines = 2,
                maxLines = 5,
            )

            Text(
                text = "AI 解释（B 站翻译模式）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            SettingSwitchRow(
                title = "使用自定义提示词",
                description = "仅在 AI 解释来源为「B 站翻译」时生效",
                checked = settings.translator.useExplainPrompt,
                onCheckedChange = { checked ->
                    viewModel.update {
                        it.copy(translator = it.translator.copy(useExplainPrompt = checked))
                    }
                },
            )
            OutlinedTextField(
                value = settings.translator.explainPrompt,
                onValueChange = { value ->
                    viewModel.update {
                        it.copy(
                            translator = it.translator.copy(
                                explainPrompt = value,
                                useExplainPrompt = if (value.isNotBlank()) {
                                    true
                                } else {
                                    it.translator.useExplainPrompt
                                },
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("AI 解释提示词") },
                supportingText = { Text("例如：详细解释词源和例句；补充考研高频搭配") },
                minLines = 2,
                maxLines = 5,
            )
        }
    }
}

            item {
    SettingsSection(title = "AI 解释") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "兼容 OpenAI 的 /chat/completions 接口；Base URL 填到 /v1 为止。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = settings.ai.baseUrl,
                onValueChange = { value ->
                    viewModel.update {
                        it.copy(ai = it.ai.copy(baseUrl = value))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Base URL") },
                supportingText = { Text("必填") },
                singleLine = true,
            )
            OutlinedTextField(
                value = settings.ai.model,
                onValueChange = { value ->
                    viewModel.update { it.copy(ai = it.ai.copy(model = value)) }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("模型") },
                supportingText = { Text("必填") },
                singleLine = true,
            )
            SecretField(
                value = settings.ai.apiKey,
                onValueChange = { value ->
                    viewModel.update { it.copy(ai = it.ai.copy(apiKey = value)) }
                },
                label = "API Key",
                visible = showAiKey,
                onToggleVisible = { showAiKey = !showAiKey },
            )

            Text(
                text = "解释来源",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.ai.explainSource == AiExplainSource.API,
                    onClick = {
                        viewModel.update {
                            it.copy(ai = it.ai.copy(explainSource = AiExplainSource.API))
                        }
                    },
                    label = { Text("自己的 API") },
                )
                FilterChip(
                    selected = settings.ai.explainSource == AiExplainSource.BILIBILI,
                    onClick = {
                        viewModel.update {
                            it.copy(ai = it.ai.copy(explainSource = AiExplainSource.BILIBILI))
                        }
                    },
                    label = { Text("B 站翻译") },
                )
            }
            MotionVisibility(
                visible = settings.ai.explainSource == AiExplainSource.BILIBILI,
            ) {
                Text(
                    text = "B 站翻译模式使用免费的 Index-Translate 接口，" +
                        "不生成函数图；上方的 Base URL / 模型 / API Key 只在使用" +
                        "「自己的 API」时生效。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // 以下原有内容保持不变：解释风格、自定义要求、基础提示词
            Text(
                text = "解释风格",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ExplanationModeSelector(
                current = settings.ai.explanationMode,
                onSelect = { mode ->
                    viewModel.update {
                        it.copy(ai = it.ai.copy(explanationMode = mode))
                    }
                },
            )
            MotionVisibility(
                visible = settings.ai.explanationMode ==
                    com.kus.jiwei.model.ExplanationMode.CUSTOM,
            ) {
                OutlinedTextField(
                    value = settings.ai.customPrompt,
                    onValueChange = { value ->
                        viewModel.update {
                            it.copy(ai = it.ai.copy(customPrompt = value))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("自定义要求") },
                    supportingText = { Text("选择「自定义」风格时追加到基础提示词后面") },
                    minLines = 2,
                    maxLines = 6,
                )
            }
            OutlinedTextField(
                value = settings.ai.systemPrompt,
                onValueChange = { value ->
                    viewModel.update {
                        it.copy(ai = it.ai.copy(systemPrompt = value))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("基础提示词") },
                supportingText = { Text("所有解释风格共用") },
                minLines = 4,
                maxLines = 8,
            )
        }
    }
}

            item {
                SettingsSection(title = "朗读") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "使用微软 Edge TTS 免费接口，无需 API Key。" +
                                "音色名称需符合 Azure 语音命名规范，例如 " +
                                "zh-CN-XiaoxiaoNeural、zh-CN-YunxiNeural、en-US-JennyNeural。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = settings.speech.voice,
                            onValueChange = { value ->
                                viewModel.update {
                                    it.copy(speech = it.speech.copy(voice = value))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("音色") },
                            supportingText = {
                                Text("留空默认使用 zh-CN-XiaoxiaoNeural")
                            },
                            singleLine = true,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val presets = listOf(
                                "zh-CN-XiaoxiaoNeural" to "晓晓（中文女声）",
                                "zh-CN-YunxiNeural" to "云希（中文男声）",
                                "zh-CN-YunjianNeural" to "云健（中文男声）",
                                "zh-CN-XiaoyiNeural" to "晓伊（中文女声）",
                                "en-US-JennyNeural" to "Jenny（英文女声）",
                                "en-US-GuyNeural" to "Guy（英文男声）",
                            )
                            presets.forEach { (voiceId, label) ->
                                FilterChip(
                                    selected = settings.speech.voice == voiceId,
                                    onClick = {
                                        viewModel.update {
                                            it.copy(speech = it.speech.copy(voice = voiceId))
                                        }
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = "数据") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "英语词集存放在 data/subjects/english/ 下，" +
                                "设置存放在 data/settings/setting.json，续读位置在 " +
                                "data/progress/progress.json。API Key 为明文保存，" +
                                "请勿把导出的设置文件发给别人。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!busy) {
                                        importLauncher.launch(
                                            arrayOf("application/json", "*/*"),
                                        )
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("导入设置")
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (!busy) {
                                        exportLauncher.launch("jiwei-settings.json")
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("导出设置")
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = "关于") {
                    val uriHandler = LocalUriHandler.current
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Jiwei · 积微",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "版本 ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "积微成著，学而时习。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = {
                                    uriHandler.openUri("https://docs-jiwei.kusilk.de5.net/")
                                },
                            ) {
                                Text("在线文档")
                            }
                            TextButton(
                                onClick = { uriHandler.openUri("https://github.com/guloi/Jiwei") },
                            ) {
                                Text("GitHub 仓库")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp),
        )
        SettingsCard(content = content)
    }
}

@Composable
private fun ThemeModeSelector(
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "主题",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val modes = ThemeMode.entries
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            modes.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = current == mode,
                    onClick = { onSelect(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                    label = { Text(mode.label) },
                )
            }
        }
    }
}

@Composable
private fun ColorSpecSelector(
    current: ColorSpec,
    onSelect: (ColorSpec) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "色彩标准（SPEC）",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val specs = ColorSpec.entries
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            specs.forEachIndexed { index, spec ->
                SegmentedButton(
                    selected = current == spec,
                    onClick = { onSelect(spec) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = specs.size),
                    label = { Text(spec.label.removePrefix("SPEC ")) },
                )
            }
        }
    }
}

@Composable
private fun AccentChips(
    current: AccentPreset,
    customAccent: Long,
    onSelect: (AccentPreset) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AccentPreset.entries.forEach { preset ->
            val swatchColor = if (preset == AccentPreset.CUSTOM) {
                Color(customAccent)
            } else {
                Color(preset.seed)
            }
            FilterChip(
                selected = current == preset,
                onClick = { onSelect(preset) },
                label = { Text(preset.label) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(swatchColor),
                    )
                },
            )
        }
    }
}

@Composable
private fun CustomAccentEditor(
    colorValue: Long,
    onChange: (Long) -> Unit,
) {
    val initial = remember(colorValue) {
        FloatArray(3).also { hsl ->
            ColorUtils.colorToHSL(Color(colorValue).toArgb(), hsl)
        }
    }
    var hue by remember(colorValue) { mutableFloatStateOf(initial[0]) }
    var saturation by remember(colorValue) { mutableFloatStateOf(initial[1]) }
    var lightness by remember(colorValue) { mutableFloatStateOf(initial[2]) }
    val preview = Color(
        ColorUtils.HSLToColor(floatArrayOf(hue, saturation, lightness)).toLong() and 0xFFFFFFFFL,
    )

    fun commit() {
        onChange(preview.toArgb().toLong() and 0xFFFFFFFFL)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(preview),
            )
            Text(
                text = String.format(Locale.US, "#%06X", preview.toArgb() and 0xFFFFFF),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = "色相",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = hue,
            onValueChange = { hue = it },
            onValueChangeFinished = { commit() },
            valueRange = 0f..360f,
        )
        Text(
            text = "饱和度",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = saturation,
            onValueChange = { saturation = it },
            onValueChangeFinished = { commit() },
            valueRange = 0f..1f,
        )
        Text(
            text = "明度",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = lightness,
            onValueChange = { lightness = it },
            onValueChangeFinished = { commit() },
            valueRange = 0f..1f,
        )
    }
}

@Composable
private fun SecretField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    imageVector = if (visible) {
                        Icons.Filled.VisibilityOff
                    } else {
                        Icons.Filled.Visibility
                    },
                    contentDescription = if (visible) "隐藏" else "显示",
                )
            }
        },
    )
}