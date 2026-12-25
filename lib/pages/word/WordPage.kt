package com.kus.jiwei.pages.word

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kus.jiwei.feature.FeatureFlag
import com.kus.jiwei.main.LocalAppContainer
import com.kus.jiwei.ui.components.EmptyState
import com.kus.jiwei.ui.components.MotionVisibility
import com.kus.jiwei.ui.theme.JiweiMotion
import com.kus.jiwei.ui.theme.LocalAppSettings
import com.kus.jiwei.ui.theme.LocalMotionEnabled

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordPage(
    type: String,
    fileName: String,
    wordIndex: Int,
    onBack: () -> Unit,
    onNavigateWord: (Int) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: WordViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                WordViewModel(
                    subjectRepository = container.subjectRepository,
                    settingsRepository = container.settingsRepository,
                    progressRepository = container.progressRepository,
                    aiClient = container.aiClient,
                    speechClient = container.speechClient,
                    speechPlayer = container.newSpeechPlayer(),
                    type = type,
                    fileName = fileName,
                    wordIndex = wordIndex,
                )
            }
        },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = LocalAppSettings.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.word?.word ?: "单词",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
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
        bottomBar = {
            if (state.word != null && state.totalWords > 0) {
                WordNavBar(
                    wordIndex = wordIndex,
                    totalWords = state.totalWords,
                    onPrevious = { onNavigateWord(wordIndex - 1) },
                    onNext = { onNavigateWord(wordIndex + 1) },
                )
            }
        },
    ) { innerPadding ->
        val word = state.word
        when {
            state.loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            word == null -> {
                EmptyState(
                    icon = Icons.Filled.MenuBook,
                    title = "找不到这个词条",
                    description = "词集可能被改动过，返回上一页再试试。",
                    modifier = Modifier.padding(innerPadding),
                    actionText = "返回",
                    onAction = onBack,
                )
            }

            else -> {
                val translatorReady = settings.translator.apiKey.isNotBlank()
                val aiFeature = settings.featureEnabled(FeatureFlag.AI_EXPLAIN)
                val aiReady = settings.ai.apiKey.isNotBlank() &&
                    settings.ai.baseUrl.isNotBlank() &&
                    settings.ai.model.isNotBlank()
                val explanation = word.aiExplanation

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    WordHero(
                        word = word.word,
                        phonetic = word.phonetic,
                        speaking = state.speaking,
                        onSpeak = viewModel::speak,
                    )

                    MotionVisibility(visible = !state.error.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ) {
                            Text(
                                text = state.error.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }

                    WordSection(title = "释义") {
                        val meaning = word.meaning
                        if (!meaning.isNullOrBlank()) {
                            Text(
                                text = meaning,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        } else {
                            when {
                                state.translating -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "正在翻译…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                !translatorReady -> {
                                    Text(
                                        text = "还没有填写微软翻译 Key，填好后可以补全词义。",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    TextButton(onClick = onOpenSettings) {
                                        Text("去设置")
                                    }
                                }

                                else -> {
                                    FilledTonalButton(onClick = viewModel::translate) {
                                        Text("翻译词义")
                                    }
                                }
                            }
                        }
                    }

                    if (!word.example.isNullOrBlank()) {
                        WordSection(title = "例句") {
                            Text(
                                text = word.example,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }

                    if (!word.note.isNullOrBlank()) {
                        WordSection(title = "笔记") {
                            Text(
                                text = word.note,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }

                    WordSection(
                        title = "AI 解释",
                        trailing = {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            ) {
                                Text(
                                    text = "AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        },
                    ) {
                        if (!aiFeature) {
                            Text(
                                text = "AI 解释已在设置中关闭。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            MotionVisibility(visible = !explanation.isNullOrBlank()) {
                                Column {
                                    SelectionContainer {
                                        Text(
                                            text = explanation.orEmpty(),
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                }
                            }

                            when {
                                state.explaining -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "AI 正在思考…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                !explanation.isNullOrBlank() -> {
                                    FilledTonalButton(onClick = viewModel::explain) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("重新生成")
                                    }
                                }

                                !aiReady -> {
                                    Text(
                                        text = "在设置里填写 OpenAI 兼容接口的 Base URL、模型和 API Key 后即可使用。",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    TextButton(onClick = onOpenSettings) {
                                        Text("去设置")
                                    }
                                }

                                else -> {
                                    FilledTonalButton(onClick = viewModel::explain) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("AI 解释")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordNavBar(
    wordIndex: Int,
    totalWords: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "${wordIndex + 1} / $totalWords",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = onPrevious,
                    enabled = wordIndex > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("上一个")
                }
                FilledTonalButton(
                    onClick = onNext,
                    enabled = wordIndex + 1 < totalWords,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("下一个")
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WordHero(
    word: String,
    phonetic: String?,
    speaking: Boolean,
    onSpeak: () -> Unit,
) {
    val motion = LocalMotionEnabled.current
    val baseModifier = Modifier.fillMaxWidth()
    val heroModifier = if (motion) {
        baseModifier.animateContentSize(animationSpec = JiweiMotion.SizeSpring)
    } else {
        baseModifier
    }
    Surface(
        modifier = heroModifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = word,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            if (!phonetic.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = phonetic,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f),
                )
            }
            Spacer(Modifier.height(18.dp))
            FilledTonalButton(
                onClick = onSpeak,
                enabled = !speaking,
            ) {
                if (speaking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(if (speaking) "正在朗读…" else "朗读")
            }
        }
    }
}

@Composable
private fun WordSection(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val motion = LocalMotionEnabled.current
    val baseModifier = Modifier.fillMaxWidth()
    val sectionModifier = if (motion) {
        baseModifier.animateContentSize(animationSpec = JiweiMotion.SizeSpring)
    } else {
        baseModifier
    }
    Surface(
        modifier = sectionModifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                trailing?.invoke()
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
