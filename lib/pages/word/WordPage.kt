package com.kus.jiwei.pages.word

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kus.jiwei.data.AiBalanceState
import com.kus.jiwei.data.fileJson
import com.kus.jiwei.feature.FeatureFlag
import com.kus.jiwei.main.LocalAppContainer
import com.kus.jiwei.model.AiAnswerMode
import com.kus.jiwei.model.AiExplainSource
import com.kus.jiwei.model.DiagramSpec
import com.kus.jiwei.model.ExplanationMode
import com.kus.jiwei.model.WordEntry
import com.kus.jiwei.network.BilibiliTranslator
import com.kus.jiwei.ui.components.EmptyState
import com.kus.jiwei.ui.components.ExplanationModeSelector
import com.kus.jiwei.ui.components.FunctionDiagram
import com.kus.jiwei.ui.components.MarkdownText
import com.kus.jiwei.ui.components.MotionVisibility
import com.kus.jiwei.ui.components.SettingSwitchRow
import com.kus.jiwei.ui.components.markdownToPlainPreview
import com.kus.jiwei.ui.theme.LocalAppSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordPage(
    type: String,
    fileName: String,
    wordIndex: Int,
    onBack: () -> Unit,
    onNavigateWord: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: WordViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                WordViewModel(
                    subjectRepository = container.subjectRepository,
                    settingsRepository = container.settingsRepository,
                    progressRepository = container.progressRepository,
                    bookmarkRepository = container.bookmarkRepository,
                    aiClient = container.aiClient,
                    aiBalanceRepository = container.aiBalanceRepository,
                    speechClient = container.speechClient,
                    speechPlayer = container.newSpeechPlayer(),
                    translator = container.translator,
                    type = type,
                    fileName = fileName,
                    wordIndex = wordIndex,
                )
            }
        },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val balance by viewModel.balance.collectAsStateWithLifecycle()
    val settings = LocalAppSettings.current
    val context = LocalContext.current

    var dictationActive by rememberSaveable(type, fileName, wordIndex) { mutableStateOf(false) }
    var dictationRevealed by rememberSaveable(type, fileName, wordIndex) { mutableStateOf(false) }
    var dictationInput by rememberSaveable(type, fileName, wordIndex) { mutableStateOf("") }
    var dictationResult by rememberSaveable(type, fileName, wordIndex) { mutableIntStateOf(0) }
    var showTranslatorPromptEditor by rememberSaveable(type, fileName, wordIndex) {
        mutableStateOf(false)
    }
    var showExplainPromptEditor by rememberSaveable(type, fileName, wordIndex) {
        mutableStateOf(false)
    }
    var showMeaningPromptEditor by rememberSaveable(type, fileName, wordIndex) {
        mutableStateOf(false)
    }
    var showNotePromptEditor by rememberSaveable(type, fileName, wordIndex) {
        mutableStateOf(false)
    }
    var showGrammarPromptEditor by rememberSaveable(type, fileName, wordIndex) {
        mutableStateOf(false)
    }
    var showGrammarPage by rememberSaveable(type, fileName, wordIndex) {
        mutableStateOf(false)
    }

    BackHandler(enabled = showGrammarPage) {
        showGrammarPage = false
    }

    LaunchedEffect(settings.ai.baseUrl, settings.ai.apiKey) {
        viewModel.refreshBalance(force = false)
    }

    val currentWord = state.word
    if (showGrammarPage && currentWord != null) {
        GrammarNotePage(
            word = currentWord,
            generating = state.grammarGenerating,
            streamingText = state.grammarStreaming,
            grammarPromptActive = settings.translator.useGrammarPrompt &&
                settings.translator.grammarPrompt.isNotBlank(),
            onBack = { showGrammarPage = false },
            onGenerate = viewModel::generateGrammarNote,
            onEditPrompt = { showGrammarPromptEditor = true },
        )
        if (showGrammarPromptEditor) {
            TranslatorPromptDialog(
                title = "语法笔记提示词设置",
                model = settings.translator.model,
                useCustomPrompt = settings.translator.useGrammarPrompt,
                customPrompt = settings.translator.grammarPrompt,
                promptLabel = "语法笔记提示词",
                promptHint = "例如：重点说明时态用法、句型搭配和易错点；输入后自动启用",
                onModelSelect = viewModel::setTranslatorModel,
                onUseCustomPromptChange = viewModel::setGrammarPromptEnabled,
                onCustomPromptChange = viewModel::setGrammarPrompt,
                onDismiss = { showGrammarPromptEditor = false },
            )
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (dictationActive && !dictationRevealed) {
                            "默写"
                        } else {
                            state.word?.word ?: "单词"
                        },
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
                actions = {
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "搜索单词",
                        )
                    }
                    IconButton(onClick = viewModel::toggleBookmark) {
                        Icon(
                            imageVector = if (state.bookmarked) {
                                Icons.Filled.Bookmark
                            } else {
                                Icons.Outlined.BookmarkBorder
                            },
                            contentDescription = if (state.bookmarked) "取消书签" else "添加书签",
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
                val aiFeature = settings.featureEnabled(FeatureFlag.AI_EXPLAIN)
                val explainSource = settings.ai.explainSource
                val isBilibiliSource = explainSource == AiExplainSource.BILIBILI
                val aiReady = settings.ai.apiKey.isNotBlank() &&
                    settings.ai.baseUrl.isNotBlank() &&
                    settings.ai.model.isNotBlank()
                val savedExplanation = word.aiExplanation
                val explanationDisplay = state.explanationStreaming
                    ?.takeIf { it.isNotEmpty() }
                    ?: savedExplanation
                val diagram = remember(word.aiDiagram) {
                    word.aiDiagram?.takeIf { it.isNotBlank() }?.let { raw ->
                        runCatching {
                            fileJson.decodeFromString(DiagramSpec.serializer(), raw)
                        }.getOrNull()
                    }
                }
                val hasAiContent = !explanationDisplay.isNullOrBlank() || diagram != null
                val answerMode = settings.ai.answerMode
                val customPromptReady = settings.ai.explanationMode != ExplanationMode.CUSTOM ||
                    settings.ai.customPrompt.isNotBlank()
                val hideDetails = dictationActive && !dictationRevealed

                val meaningWordDisplay = state.meaningWordStreaming
                    ?.takeIf { it.isNotEmpty() }
                    ?: word.meaningWord
                val meaningWordLoadingDisplay = state.meaningWordLoading &&
                    meaningWordDisplay.isNullOrBlank()

                val translatorPromptActive = settings.translator.useCustomPrompt &&
                    settings.translator.customPrompt.isNotBlank()
                val explainPromptActive = settings.translator.useExplainPrompt &&
                    settings.translator.explainPrompt.isNotBlank()
                val meaningPromptActive = settings.translator.useMeaningPrompt &&
                    settings.translator.meaningPrompt.isNotBlank()
                val notePromptActive = settings.translator.useNotePrompt &&
                    settings.translator.notePrompt.isNotBlank()

                val meaningDisplay = state.meaningStreaming
                    ?.takeIf { it.isNotEmpty() }
                    ?: word.meaning
                val noteDisplay = state.noteStreaming
                    ?.takeIf { it.isNotEmpty() }
                    ?: word.note

                fun startDictation() {
                    dictationActive = true
                    dictationRevealed = false
                    dictationInput = ""
                    dictationResult = 0
                }

                fun resetDictation() {
                    dictationActive = false
                    dictationRevealed = false
                    dictationInput = ""
                    dictationResult = 0
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (hideDetails) {
                        DictationPromptCard(
                            input = dictationInput,
                            onInputChange = { dictationInput = it },
                            onCheck = {
                                val answer = word.word.trim()
                                dictationResult = if (
                                    dictationInput.trim().equals(answer, ignoreCase = true)
                                ) {
                                    1
                                } else {
                                    2
                                }
                                dictationRevealed = true
                            },
                            onReveal = {
                                dictationRevealed = true
                                dictationResult = 0
                            },
                            onExit = ::resetDictation,
                        )
                    } else {
                        WordHero(
                            word = word.word,
                            phonetic = word.phonetic,
                            meaningWord = meaningWordDisplay,
                            meaningWordLoading = meaningWordLoadingDisplay,
                            speaking = state.speaking,
                            onSpeak = viewModel::speak,
                            onStartDictation = if (!dictationActive) ::startDictation else null,
                            onRetranslateMeaningWord = viewModel::retranslateMeaningWord,
                            onOpenGrammarNote = { showGrammarPage = true },
                        )
                    }

                    if (dictationActive && dictationRevealed) {
                        DictationResultCard(
                            result = dictationResult,
                            answer = word.word,
                            input = dictationInput,
                            onRetry = {
                                dictationRevealed = false
                                dictationInput = ""
                                dictationResult = 0
                            },
                            onExit = ::resetDictation,
                        )
                    }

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

                    WordSection(
                        title = "释义",
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TextButton(onClick = { showMeaningPromptEditor = true }) {
                                    Text(
                                        if (meaningPromptActive) "释义提示词·已启用" else "释义提示词",
                                    )
                                }
                                TextButton(onClick = { showTranslatorPromptEditor = true }) {
                                    Text(
                                        if (translatorPromptActive) "短释义·已启用" else "短释义提示词",
                                    )
                                }
                                FilledTonalButton(
                                    onClick = viewModel::generateMeaning,
                                    enabled = !state.meaningGenerating,
                                ) {
                                    if (state.meaningGenerating) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (meaningDisplay.isNullOrBlank()) "AI 生成" else "AI 重写",
                                        )
                                    }
                                }
                            }
                        },
                    ) {
                        val translatedMeaning = state.meaningTranslation
                        if (!meaningDisplay.isNullOrBlank()) {
                            SelectionContainer {
                                Text(
                                    text = meaningDisplay,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                            if (!translatedMeaning.isNullOrBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "中文翻译",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                                .copy(alpha = 0.75f),
                                        )
                                        Text(
                                            text = translatedMeaning,
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                    }
                                }
                            }
                        } else {
                            when {
                                state.meaningGenerating -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "正在生成释义…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                state.translating -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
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

                                else -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "还没有释义。",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        FilledTonalButton(onClick = viewModel::translate) {
                                            Text("翻译词义")
                                        }
                                    }
                                }
                            }
                        }
                        if (!meaningDisplay.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = viewModel::translateMeaning,
                                    enabled = !state.translatingMeaning,
                                ) {
                                    Text(if (state.translatingMeaning) "翻译中…" else "翻译")
                                }
                            }
                        }
                    }

                    if (!hideDetails && !word.example.isNullOrBlank()) {
                        WordSection(title = "例句") {
                            Text(
                                text = word.example,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }

                    if (!hideDetails) {
                        WordSection(
                            title = "笔记",
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    TextButton(onClick = { showNotePromptEditor = true }) {
                                        Text(
                                            if (notePromptActive) "笔记提示词·已启用" else "笔记提示词",
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = viewModel::generateNote,
                                        enabled = !state.noteGenerating,
                                    ) {
                                        if (state.noteGenerating) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                if (noteDisplay.isNullOrBlank()) "AI 生成" else "AI 重写",
                                            )
                                        }
                                    }
                                }
                            },
                        ) {
                            when {
                                !noteDisplay.isNullOrBlank() -> {
                                    SelectionContainer {
                                        Text(
                                            text = noteDisplay,
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                    }
                                }

                                state.noteGenerating -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "正在生成笔记…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                else -> {
                                    Text(
                                        text = "还没有笔记，点击右上角 AI 生成。",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (!hideDetails) {
                        WordSection(
                            title = "语法笔记",
                            trailing = {
                                OutlinedButton(onClick = { showGrammarPage = true }) {
                                    Text("打开语法笔记页")
                                }
                            },
                        ) {
                            val grammarPreview = remember(word.grammarNote) {
                                word.grammarNote?.takeIf { it.isNotBlank() }?.let {
                                    markdownToPlainPreview(it, 120)
                                }
                            }
                            if (grammarPreview.isNullOrBlank()) {
                                Text(
                                    text = "还没有语法笔记，进入语法笔记页可以用 AI 生成。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Text(
                                    text = grammarPreview,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }

                    if (!hideDetails) {
                        WordSection(
                            title = "AI 解释",
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AiBalanceChip(
                                        state = balance,
                                        onRefresh = { viewModel.refreshBalance() },
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    ) {
                                        Text(
                                            text = "AI",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(
                                                horizontal = 8.dp,
                                                vertical = 3.dp,
                                            ),
                                        )
                                    }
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
                                Text(
                                    text = "解释来源",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = explainSource == AiExplainSource.API,
                                        onClick = {
                                            viewModel.setExplainSource(AiExplainSource.API)
                                        },
                                        label = { Text("自己的 API") },
                                    )
                                    FilterChip(
                                        selected = explainSource == AiExplainSource.BILIBILI,
                                        onClick = {
                                            viewModel.setExplainSource(AiExplainSource.BILIBILI)
                                        },
                                        label = { Text("B 站翻译") },
                                    )
                                }

                                if (isBilibiliSource) {
                                    Text(
                                        text = "将使用 B 站 Index-Translate 免费模型生成纯文本解释，" +
                                            "不生成函数图；如需函数图请切换到「自己的 API」。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { showExplainPromptEditor = true },
                                        ) {
                                            Text(
                                                if (explainPromptActive) {
                                                    "B 站解释设置·已启用"
                                                } else {
                                                    "B 站解释设置"
                                                },
                                            )
                                        }
                                    }
                                    if (explainPromptActive) {
                                        Text(
                                            text = "当前自定义提示词：${settings.translator.explainPrompt.take(60)}" +
                                                if (settings.translator.explainPrompt.length > 60) "…" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "解释风格",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    ExplanationModeSelector(
                                        current = settings.ai.explanationMode,
                                        onSelect = viewModel::setExplanationMode,
                                    )
                                    if (settings.ai.explanationMode == ExplanationMode.CUSTOM) {
                                        OutlinedTextField(
                                            value = settings.ai.customPrompt,
                                            onValueChange = viewModel::setCustomPrompt,
                                            modifier = Modifier.fillMaxWidth(),
                                            label = { Text("自定义要求") },
                                            minLines = 2,
                                            maxLines = 5,
                                        )
                                    }

                                    Text(
                                        text = "回答方式",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = answerMode == AiAnswerMode.API,
                                            onClick = {
                                                viewModel.setAnswerMode(AiAnswerMode.API)
                                            },
                                            label = { Text("API 回答") },
                                        )
                                        FilterChip(
                                            selected = answerMode == AiAnswerMode.CLIENT,
                                            onClick = {
                                                viewModel.setAnswerMode(AiAnswerMode.CLIENT)
                                            },
                                            label = { Text("DeepSeek 客户端") },
                                        )
                                    }
                                }

                                MotionVisibility(visible = hasAiContent) {
                                    Column {
                                        if (!explanationDisplay.isNullOrBlank()) {
                                            SelectionContainer {
                                                MarkdownText(
                                                    markdown = explanationDisplay,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                )
                                            }
                                        }
                                        if (diagram != null) {
                                            if (!explanationDisplay.isNullOrBlank()) {
                                                Spacer(Modifier.height(16.dp))
                                            }
                                            FunctionDiagram(spec = diagram)
                                        }
                                        Spacer(Modifier.height(14.dp))
                                    }
                                }

                                when {
                                    state.explaining -> {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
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

                                    isBilibiliSource -> {
                                        FilledTonalButton(onClick = viewModel::explain) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                if (hasAiContent) "重新生成" else "用 B 站翻译解释",
                                            )
                                        }
                                    }

                                    answerMode == AiAnswerMode.CLIENT -> {
                                        Text(
                                            text = "将把提示词与单词发送到 DeepSeek 客户端；" +
                                                "未安装时会打开分享面板。",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (customPromptReady) {
                                            FilledTonalButton(
                                                onClick = {
                                                    val prompt = viewModel.deepSeekPrompt()
                                                    if (prompt != null) {
                                                        launchDeepSeek(context, prompt)
                                                    }
                                                },
                                            ) {
                                                Text("用 DeepSeek 打开")
                                            }
                                        } else {
                                            Text(
                                                text = "自定义风格需要先填写自定义要求。",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }

                                    !customPromptReady -> {
                                        Text(
                                            text = "自定义风格需要先填写自定义要求。",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error,
                                        )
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

                                    hasAiContent -> {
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

                if (showTranslatorPromptEditor) {
                    TranslatorPromptDialog(
                        title = "B 站短释义设置",
                        model = settings.translator.model,
                        useCustomPrompt = settings.translator.useCustomPrompt,
                        customPrompt = settings.translator.customPrompt,
                        promptLabel = "短释义提示词",
                        promptHint = "已启用：会覆盖默认的短释义格式约束",
                        onModelSelect = viewModel::setTranslatorModel,
                        onUseCustomPromptChange = viewModel::setTranslatorPromptEnabled,
                        onCustomPromptChange = viewModel::setTranslatorPrompt,
                        onDismiss = { showTranslatorPromptEditor = false },
                    )
                }

                if (showExplainPromptEditor) {
                    TranslatorPromptDialog(
                        title = "B 站 AI 解释设置",
                        model = settings.translator.model,
                        useCustomPrompt = settings.translator.useExplainPrompt,
                        customPrompt = settings.translator.explainPrompt,
                        promptLabel = "AI 解释提示词",
                        promptHint = "例如：用中文详细解释词源和例句；补充考研高频搭配",
                        onModelSelect = viewModel::setTranslatorModel,
                        onUseCustomPromptChange = viewModel::setTranslatorExplainPromptEnabled,
                        onCustomPromptChange = viewModel::setTranslatorExplainPrompt,
                        onDismiss = { showExplainPromptEditor = false },
                    )
                }

                if (showMeaningPromptEditor) {
                    TranslatorPromptDialog(
                        title = "释义提示词设置",
                        model = settings.translator.model,
                        useCustomPrompt = settings.translator.useMeaningPrompt,
                        customPrompt = settings.translator.meaningPrompt,
                        promptLabel = "释义提示词",
                        promptHint = "影响 AI 生成释义（meaning）；输入后自动启用",
                        onModelSelect = viewModel::setTranslatorModel,
                        onUseCustomPromptChange = viewModel::setMeaningPromptEnabled,
                        onCustomPromptChange = viewModel::setMeaningPrompt,
                        onDismiss = { showMeaningPromptEditor = false },
                    )
                }

                if (showNotePromptEditor) {
                    TranslatorPromptDialog(
                        title = "笔记提示词设置",
                        model = settings.translator.model,
                        useCustomPrompt = settings.translator.useNotePrompt,
                        customPrompt = settings.translator.notePrompt,
                        promptLabel = "笔记提示词",
                        promptHint = "影响 AI 生成笔记（note）；输入后自动启用",
                        onModelSelect = viewModel::setTranslatorModel,
                        onUseCustomPromptChange = viewModel::setNotePromptEnabled,
                        onCustomPromptChange = viewModel::setNotePrompt,
                        onDismiss = { showNotePromptEditor = false },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GrammarNotePage(
    word: WordEntry,
    generating: Boolean,
    streamingText: String?,
    grammarPromptActive: Boolean,
    onBack: () -> Unit,
    onGenerate: () -> Unit,
    onEditPrompt: () -> Unit,
) {
    val displayText = streamingText
        ?.takeIf { it.isNotEmpty() }
        ?: word.grammarNote

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "语法笔记 · ${word.word}",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                actions = {
                    TextButton(onClick = onEditPrompt) {
                        Text(
                            if (grammarPromptActive) "提示词·已启用" else "提示词",
                        )
                    }
                    TextButton(
                        onClick = onGenerate,
                        enabled = !generating,
                    ) {
                        Text(
                            if (generating) {
                                "生成中…"
                            } else if (displayText.isNullOrBlank()) {
                                "生成"
                            } else {
                                "重新生成"
                            },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = word.word,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!word.phonetic.isNullOrBlank()) {
                        Text(
                            text = word.phonetic,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f),
                        )
                    }
                    val summary = word.meaningWord?.takeIf { it.isNotBlank() }
                        ?: word.meaning?.takeIf { it.isNotBlank() }
                    if (!summary.isNullOrBlank()) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = bouncySizeSpring()),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "语法笔记",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (generating) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "生成中…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    when {
                        !displayText.isNullOrBlank() -> {
                            SelectionContainer {
                                MarkdownText(
                                    markdown = displayText,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }

                        generating -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "正在生成语法笔记…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        else -> {
                            Text(
                                text = "还没有语法笔记。点击右上角「生成」，用 B 站翻译模型生成词性、句型、搭配和易错点说明。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onGenerate,
                enabled = !generating,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        generating -> "正在生成…"
                        displayText.isNullOrBlank() -> "AI 生成语法笔记"
                        else -> "重新生成语法笔记"
                    },
                )
            }
        }
    }
}

@Composable
private fun TranslatorPromptDialog(
    title: String,
    model: String,
    useCustomPrompt: Boolean,
    customPrompt: String,
    promptLabel: String,
    promptHint: String,
    onModelSelect: (String) -> Unit,
    onUseCustomPromptChange: (Boolean) -> Unit,
    onCustomPromptChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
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
                            selected = model == id,
                            onClick = { onModelSelect(id) },
                            label = { Text(label) },
                        )
                    }
                }
                SettingSwitchRow(
                    title = "使用自定义提示词",
                    description = "开启后，下方内容会以最高优先级发送给翻译模型",
                    checked = useCustomPrompt,
                    onCheckedChange = onUseCustomPromptChange,
                )
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { value ->
                        onCustomPromptChange(value)
                        if (value.isNotBlank() && !useCustomPrompt) {
                            onUseCustomPromptChange(true)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(promptLabel) },
                    supportingText = { Text(promptHint) },
                    minLines = 3,
                    maxLines = 6,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成")
            }
        },
    )
}

@Composable
private fun DictationPromptCard(
    input: String,
    onInputChange: (String) -> Unit,
    onCheck: () -> Unit,
    onReveal: () -> Unit,
    onExit: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "默写",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "看下方释义，写出对应的英语单词。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
            )
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                label = { Text("输入单词") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { if (input.isNotBlank()) onCheck() },
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onCheck,
                    enabled = input.isNotBlank(),
                ) {
                    Text("核对")
                }
                TextButton(onClick = onReveal) {
                    Text("显示答案")
                }
                TextButton(onClick = onExit) {
                    Text("退出")
                }
            }
        }
    }
}

@Composable
private fun DictationResultCard(
    result: Int,
    answer: String,
    input: String,
    onRetry: () -> Unit,
    onExit: () -> Unit,
) {
    val container = when (result) {
        1 -> MaterialTheme.colorScheme.secondaryContainer
        2 -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val content = when (result) {
        1 -> MaterialTheme.colorScheme.onSecondaryContainer
        2 -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val title = when (result) {
        1 -> "答对了"
        2 -> "拼写不对"
        else -> "答案已显示"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = container,
        contentColor = content,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            when (result) {
                2 -> {
                    Text(
                        text = "你的答案：$input",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "正确答案：$answer",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                0 -> {
                    Text(
                        text = "正确答案：$answer",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                else -> {
                    Text(
                        text = "拼写正确。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onRetry) {
                    Text("再默写一次")
                }
                TextButton(onClick = onExit) {
                    Text("退出默写")
                }
            }
        }
    }
}

@Composable
private fun AiBalanceChip(
    state: AiBalanceState,
    onRefresh: () -> Unit,
) {
    val (text, error, clickable) = when (state) {
        AiBalanceState.Idle -> return
        AiBalanceState.Loading -> Triple("余额查询中…", false, false)
        is AiBalanceState.Available -> Triple("余额 ${state.display}", false, true)
        AiBalanceState.Unsupported -> Triple("余额不可用", false, false)
        is AiBalanceState.Error -> Triple("余额重试", true, true)
    }
    val container = if (error) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val contentColor = if (error) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    if (clickable) {
        Surface(
            onClick = onRefresh,
            shape = CircleShape,
            color = container,
            contentColor = contentColor,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            )
        }
    } else {
        Surface(
            shape = CircleShape,
            color = container,
            contentColor = contentColor,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordHero(
    word: String,
    phonetic: String?,
    meaningWord: String?,
    meaningWordLoading: Boolean,
    speaking: Boolean,
    onSpeak: () -> Unit,
    onStartDictation: (() -> Unit)?,
    onRetranslateMeaningWord: (() -> Unit)? = null,
    onOpenGrammarNote: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = bouncySizeSpring()),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = word,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
                if (!meaningWord.isNullOrBlank() || meaningWordLoading) {
                    val meaningText = meaningWord.orEmpty()
                    val meaningStyle = when {
                        meaningText.length <= 8 -> MaterialTheme.typography.headlineSmall
                        meaningText.length <= 24 -> MaterialTheme.typography.titleLarge
                        else -> MaterialTheme.typography.titleMedium
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    ) {
                        if (meaningWordLoading && meaningText.isBlank()) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        } else {
                            Text(
                                text = meaningText,
                                style = meaningStyle,
                                fontWeight = FontWeight.Bold,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                if (onRetranslateMeaningWord != null) {
                    IconButton(
                        onClick = onRetranslateMeaningWord,
                        enabled = !meaningWordLoading,
                        modifier = Modifier.size(40.dp),
                    ) {
                        if (meaningWordLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "重新翻译单词释义",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
            if (!phonetic.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = phonetic,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f),
                )
            }
            Spacer(Modifier.height(18.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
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
                if (onStartDictation != null) {
                    OutlinedButton(onClick = onStartDictation) {
                        Text("默写")
                    }
                }
                if (onOpenGrammarNote != null) {
                    OutlinedButton(onClick = onOpenGrammarNote) {
                        Text("语法笔记")
                    }
                }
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
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = bouncySizeSpring()),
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

private fun bouncySizeSpring() = spring<IntSize>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessLow,
)

private const val DEEPSEEK_PACKAGE = "com.deepseek.chat"

private fun launchDeepSeek(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }

    try {
        context.startActivity(Intent(send).setPackage(DEEPSEEK_PACKAGE))
        return
    } catch (_: ActivityNotFoundException) {
    } catch (_: SecurityException) {
    }

    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("DeepSeek 提示词", text))

    val deepLink = Intent(Intent.ACTION_VIEW, Uri.parse("dpsk://chat/new"))
    try {
        context.startActivity(deepLink)
        Toast.makeText(
            context,
            "提示词已复制，可在 DeepSeek 中粘贴",
            Toast.LENGTH_LONG,
        ).show()
        return
    } catch (_: ActivityNotFoundException) {
    } catch (_: SecurityException) {
    }

    val launchIntent = context.packageManager.getLaunchIntentForPackage(DEEPSEEK_PACKAGE)
    if (launchIntent != null) {
        try {
            context.startActivity(launchIntent)
            Toast.makeText(
                context,
                "提示词已复制，可在 DeepSeek 中粘贴",
                Toast.LENGTH_LONG,
            ).show()
            return
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }
    }

    try {
        context.startActivity(Intent.createChooser(send, "选择 DeepSeek 或其他应用"))
        Toast.makeText(context, "提示词已复制", Toast.LENGTH_SHORT).show()
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "没有找到可接收文本的应用", Toast.LENGTH_SHORT).show()
    }
}