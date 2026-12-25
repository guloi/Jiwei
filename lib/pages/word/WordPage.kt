package com.kus.jiwei.pages.word

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MenuBook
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
import com.kus.jiwei.ui.theme.LocalAppSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordPage(
    type: String,
    fileName: String,
    wordIndex: Int,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: WordViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                WordViewModel(
                    subjectRepository = container.subjectRepository,
                    settingsRepository = container.settingsRepository,
                    aiClient = container.aiClient,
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
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    WordHero(word = word.word, phonetic = word.phonetic)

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
private fun WordHero(
    word: String,
    phonetic: String?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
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
        }
    }
}

@Composable
private fun WordSection(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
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
