package com.kus.jiwei.pages.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kus.jiwei.main.LocalAppContainer
import com.kus.jiwei.model.Subject
import com.kus.jiwei.ui.components.EmptyState
import com.kus.jiwei.ui.components.MetricChip
import com.kus.jiwei.ui.components.bouncyPress
import com.kus.jiwei.ui.components.rememberHapticClick
import com.kus.jiwei.ui.theme.LocalAppSettings
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomePage(
    onOpenSubject: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer { HomeViewModel(container.subjectRepository) }
        },
    )
    val library by viewModel.library.collectAsStateWithLifecycle()
    val importing by viewModel.importing.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }
    var importUrl by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message.text)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importSubject(context.contentResolver, uri)
        }
    }
    val launchImport = { picker.launch(arrayOf("*/*")) }

    val homeGradient = LocalAppSettings.current.appearance.homeGradient
    val backgroundBrush = if (homeGradient) {
        Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                MaterialTheme.colorScheme.background,
            ),
        )
    } else {
        null
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (backgroundBrush != null) Modifier.background(backgroundBrush) else Modifier,
            ),
        containerColor = if (homeGradient) Color.Transparent else MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Jiwei",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (homeGradient) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.background
                    },
                    scrolledContainerColor = if (homeGradient) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.background
                    },
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (!importing) showImportDialog = true },
                icon = {
                    if (importing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(Icons.Filled.Add, contentDescription = null)
                    }
                },
                text = { Text(if (importing) "导入中…" else "导入 JSON") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val subjects = library
        if (subjects == null) {
            HomeLoading(Modifier.padding(innerPadding))
        } else {
            HomeContent(
                subjects = subjects,
                modifier = Modifier.padding(innerPadding),
                onOpenSubject = onOpenSubject,
                onImport = launchImport,
            )
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { if (!importing) showImportDialog = false },
            title = { Text("导入 JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = importUrl,
                        onValueChange = { importUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("JSON 链接") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        enabled = !importing,
                    )
                    Text(
                        text = "支持 http/https 链接，最大 20MB。也可以选择本机文件。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = {
                            showImportDialog = false
                            launchImport()
                        },
                        enabled = !importing,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("从文件选择")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val url = importUrl.trim()
                        showImportDialog = false
                        viewModel.importSubjectFromUrl(url)
                    },
                    enabled = !importing && importUrl.isNotBlank(),
                ) {
                    Text("从 URL 导入")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showImportDialog = false },
                    enabled = !importing,
                ) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun HomeLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(14.dp))
            Text(
                text = "正在读取英语词集…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HomeContent(
    subjects: List<Subject>,
    modifier: Modifier = Modifier,
    onOpenSubject: (String) -> Unit,
    onImport: () -> Unit,
) {
    val totalWords = subjects.sumOf { it.wordCount }
    val totalDecks = subjects.sumOf { it.decks.size }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            HeroCard(
                deckCount = totalDecks,
                wordCount = totalWords,
            )
        }

        if (subjects.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.MenuBook,
                    title = "还没有英语词集",
                    description = "从外部导入一份英语 JSON，开始今天的积累。",
                    actionText = "导入 JSON",
                    onAction = onImport,
                )
            }
        } else {
            item {
                Text(
                    text = "我的英语",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                )
            }
            items(
                items = subjects,
                key = { it.type },
            ) { subject ->
                SubjectCard(
                    subject = subject,
                    onClick = { onOpenSubject(subject.type) },
                )
            }
        }
    }
}

@Composable
private fun HeroCard(
    deckCount: Int,
    wordCount: Int,
) {
    val shape = MaterialTheme.shapes.extraLarge
    val brush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.tertiaryContainer,
        ),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(brush)
            .padding(24.dp),
    ) {
        Column {
            Text(
                text = "积微成著",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "每一个单词，都积成自己的底气。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricChip(label = "词集", value = deckCount.toString())
                MetricChip(label = "词条", value = wordCount.toString())
            }
        }
    }
}

@Composable
private fun SubjectCard(
    subject: Subject,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hapticClick = rememberHapticClick(onClick)
    Card(
        onClick = hapticClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPress(interactionSource),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subject.displayName,
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${subject.decks.size} 个词集 · ${subject.wordCount} 个词条",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
