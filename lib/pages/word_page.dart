import 'dart:convert';

import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import 'package:url_launcher/url_launcher.dart';

import '../app_routes.dart';
import '../data/models.dart';
import '../network/ai_prompts.dart';
import '../network/speech_service.dart';
import '../services/app_services.dart';
import '../state/ai_balance_controller.dart';
import '../state/bookmark_controller.dart';
import '../state/library_controller.dart';
import '../state/progress_controller.dart';
import '../state/settings_controller.dart';
import '../ui/function_diagram.dart';
import '../ui/markdown.dart';
import '../ui/prompt_editor.dart';
import '../ui/widgets.dart';
import '../util/errors.dart';
import 'grammar_sheet.dart';

part 'word/word_state.dart';
part 'word/word_data_actions.dart';
part 'word/word_ai_actions.dart';
part 'word/word_ui_actions.dart';
part 'word/word_sections.dart';
part 'word/word_ai_section.dart';
part 'word/word_widgets.dart';

class WordPage extends StatefulWidget {
  const WordPage({
    super.key,
    required this.type,
    required this.fileName,
    required this.wordIndex,
  });

  final String type;
  final String fileName;
  final int wordIndex;

  @override
  State<WordPage> createState() => _WordPageState();
}

class _WordPageState extends State<WordPage>
    with
        _WordState,
        _WordDataActions,
        _WordAiActions,
        _WordUiActions,
        _WordSections,
        _WordAiSection {
  @override
  void initState() {
    super.initState();
    _services = context.read<AppServices>();
    _loadWord(initial: true);
  }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    final ai = context.read<SettingsController>().settings.ai;
    final signature = '${ai.baseUrl.trim()}|${ai.apiKey.trim()}';
    if (signature == _lastBalanceSignature) return;
    _lastBalanceSignature = signature;
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted) return;
      context.read<AiBalanceController>().refresh(ai);
    });
  }

  @override
  void dispose() {
    _dictationController.dispose();
    _services.speech.stop();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final settings = context.watch<SettingsController>().settings;
    final library = context.watch<LibraryController>();
    final bookmarks = context.watch<BookmarkController>();
    final balance = context.watch<AiBalanceController>();
    final speech = _services.speech;
    final word = _word;
    final deck = library.findDeck(widget.type, widget.fileName);
    final totalWords = deck?.wordCount ?? 0;
    final bookmarked = word != null &&
        bookmarks.isBookmarked(widget.type, widget.fileName, widget.wordIndex);
    final hideDetails = _dictationActive && !_dictationRevealed;

    return Scaffold(
      appBar: AppBar(
        titleSpacing: 0,
        title: Text(
          hideDetails ? '默写' : (word?.word ?? '单词'),
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
        ),
        actions: [
          IconButton(
            tooltip: '搜索单词',
            onPressed: _openSearch,
            icon: const Icon(Icons.search_rounded),
          ),
          IconButton(
            tooltip: bookmarked ? '取消书签' : '添加书签',
            onPressed: word == null ? null : _toggleBookmark,
            icon: Icon(
              bookmarked
                  ? Icons.bookmark_rounded
                  : Icons.bookmark_border_rounded,
              color: bookmarked
                  ? Theme.of(context).colorScheme.primary
                  : null,
            ),
          ),
          const SizedBox(width: 4),
        ],
      ),
      bottomNavigationBar: word != null && totalWords > 0
          ? _WordNavBar(
              wordIndex: widget.wordIndex,
              totalWords: totalWords,
              onPrevious: widget.wordIndex > 0
                  ? () => _navigateWord(widget.wordIndex - 1)
                  : null,
              onNext: widget.wordIndex + 1 < totalWords
                  ? () => _navigateWord(widget.wordIndex + 1)
                  : null,
            )
          : null,
      body: _loading
          ? const LoadingPane(label: '正在读取单词…')
          : word == null
              ? EmptyStateView(
                  icon: Icons.auto_stories_rounded,
                  title: '找不到这个词条',
                  description: '词集可能被改动过，返回上一页再试试。',
                  actionText: '返回',
                  onAction: () => Navigator.of(context).maybePop(),
                )
              : _buildBody(
                  context,
                  word,
                  settings,
                  balance,
                  speech,
                  hideDetails,
                ),
    );
  }

  Widget _buildBody(
    BuildContext context,
    WordEntry word,
    AppSettings settings,
    AiBalanceController balance,
    SpeechService speech,
    bool hideDetails,
  ) {
    final scheme = Theme.of(context).colorScheme;
    final meaningWord = (_meaningWordStreaming?.isNotEmpty ?? false)
        ? _meaningWordStreaming
        : word.meaningWord;
    return LayoutBuilder(
      builder: (context, constraints) {
        final horizontal = constraints.maxWidth > 1080
            ? (constraints.maxWidth - 920) / 2
            : 16.0;
        return ListView(
          padding: EdgeInsets.fromLTRB(horizontal, 8, horizontal, 24),
          children: [
            if (hideDetails)
              _DictationPromptCard(
                controller: _dictationController,
                onCheck: _checkDictation,
                onReveal: _revealDictation,
                onExit: _resetDictation,
              )
            else ...[
              if (_dictationActive && _dictationRevealed)
                Padding(
                  padding: const EdgeInsets.only(bottom: 12),
                  child: _DictationResultCard(
                    result: _dictationResult,
                    answer: word.word,
                    input: _dictationController.text,
                    onRetry: _retryDictation,
                    onExit: _resetDictation,
                  ),
                ),
              ValueListenableBuilder<bool>(
                valueListenable: speech.playing,
                builder: (context, speaking, _) => _WordHero(
                  word: word.word,
                  phonetic: word.phonetic,
                  meaningWord: meaningWord,
                  meaningWordLoading:
                      _meaningWordLoading && (meaningWord?.isEmpty ?? true),
                  speaking: speaking,
                  onSpeak: _speak,
                  onStartDictation: _startDictation,
                  onRetranslate: _translateMeaningWord,
                  onOpenGrammar: _openGrammarSheet,
                ),
              ),
              if (_error != null) ...[
                const SizedBox(height: 12),
                InfoBanner(
                  text: _error!,
                  tone: BannerTone.error,
                  icon: Icons.error_outline_rounded,
                ),
              ],
              const SizedBox(height: 12),
              _meaningSection(context, word, settings),
              if (word.example != null && word.example!.trim().isNotEmpty) ...[
                const SizedBox(height: 12),
                SectionCard(
                  title: '例句',
                  child: SelectableText(
                    word.example!,
                    style: Theme.of(context).textTheme.bodyMedium,
                  ),
                ),
              ],
              const SizedBox(height: 12),
              _noteSection(context, word, settings),
              const SizedBox(height: 12),
              _grammarSection(context, word),
              const SizedBox(height: 12),
              _aiSection(context, word, settings, balance),
            ],
            if (hideDetails && _error != null) ...[
              const SizedBox(height: 12),
              InfoBanner(
                text: _error!,
                tone: BannerTone.error,
                icon: Icons.error_outline_rounded,
              ),
            ],
            const SizedBox(height: 16),
            Center(
              child: Text(
                '所有修改都会立即写入本机 SQLite',
                style: Theme.of(context).textTheme.bodySmall?.copyWith(
                      color: scheme.onSurfaceVariant,
                    ),
              ),
            ),
          ],
        );
      },
    );
  }
}