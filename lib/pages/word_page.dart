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

class _WordPageState extends State<WordPage> {
  final TextEditingController _dictationController = TextEditingController();
  late final AppServices _services;

  bool _loading = true;
  WordEntry? _word;
  String? _error;
  bool _meaningWordLoading = false;
  String? _meaningWordStreaming;
  bool _translating = false;
  bool _translatingMeaning = false;
  String? _meaningTranslation;
  bool _meaningGenerating = false;
  String? _meaningStreaming;
  bool _noteGenerating = false;
  String? _noteStreaming;
  bool _explaining = false;
  String? _explanationStreaming;
  bool _dictationActive = false;
  bool _dictationRevealed = false;
  int _dictationResult = 0;
  String? _lastBalanceSignature;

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

  Future<void> _loadWord({bool initial = false}) async {
    if (initial && !_loading && mounted) {
      setState(() => _loading = true);
    }
    try {
      final word = await context.read<LibraryController>().wordAt(
            widget.type,
            widget.fileName,
            widget.wordIndex,
          );
      if (!mounted) return;
      setState(() {
        _word = word;
        _loading = false;
        if (word == null) _error = '找不到这个词条';
      });
      if (word != null) {
        context.read<ProgressController>().record(
              widget.type,
              widget.fileName,
              widget.wordIndex,
              word.word,
            );
        if (initial) _maybeAutoTranslateMeaningWord(word);
      }
    } catch (error) {
      if (!mounted) return;
      setState(() {
        _loading = false;
        _error = readableMessage(error);
      });
    }
  }

  Future<void> _reloadWord() async {
    try {
      final word = await context.read<LibraryController>().wordAt(
            widget.type,
            widget.fileName,
            widget.wordIndex,
          );
      if (!mounted) return;
      setState(() => _word = word);
    } catch (error) {
      if (mounted) setState(() => _error = readableMessage(error));
    }
  }

  void _maybeAutoTranslateMeaningWord(WordEntry word) {
    final settings = context.read<SettingsController>().settings;
    if (!settings.featureEnabled(FeatureFlag.autoTranslate)) return;
    if (word.meaningWord?.trim().isNotEmpty ?? false) return;
    _translateMeaningWord(auto: true);
  }

  Future<void> _translateMeaningWord({bool auto = false}) async {
    final word = _word;
    if (word == null || _meaningWordLoading) return;
    final library = context.read<LibraryController>();
    setState(() {
      _meaningWordLoading = true;
      _meaningWordStreaming = '';
      _error = null;
    });
    final buffer = StringBuffer();
    try {
      final result = await library.translateWordMeaning(
        word.word,
        onDelta: (delta) {
          buffer.write(delta);
          if (!mounted || _word?.word != word.word) return;
          setState(() => _meaningWordStreaming = buffer.toString());
        },
      );
      if (!mounted) return;
      final value = result.trim();
      if (value.isNotEmpty) {
        await library.setMeaningWord(
          widget.type,
          widget.fileName,
          widget.wordIndex,
          value,
        );
        if (!mounted || _word?.word != word.word) return;
        setState(() {
          _word = _word?.copyWith(meaningWord: value);
          _meaningWordStreaming = null;
        });
      } else if (mounted) {
        setState(() => _meaningWordStreaming = null);
      }
    } catch (error) {
      if (mounted) {
        setState(() {
          _error =
              '${auto ? '自动翻译单词释义失败' : '重新翻译单词释义失败'}：${readableMessage(error)}';
          _meaningWordStreaming = null;
        });
      }
    } finally {
      if (mounted) {
        setState(() {
          _meaningWordLoading = false;
          _meaningWordStreaming = null;
        });
      }
    }
  }

  Future<void> _translateMissing() async {
    if (_translating) return;
    final library = context.read<LibraryController>();
    setState(() {
      _translating = true;
      _error = null;
    });
    try {
      await library.translateMissing(
        widget.type,
        widget.fileName,
        position: widget.wordIndex,
      );
      if (!mounted) return;
      await _reloadWord();
    } catch (error) {
      if (mounted) setState(() => _error = readableMessage(error));
    } finally {
      if (mounted) setState(() => _translating = false);
    }
  }

  Future<void> _translateMeaning() async {
    final word = _word;
    if (word == null || _translatingMeaning) return;
    final meaning = word.meaning?.trim() ?? '';
    if (meaning.isEmpty) {
      setState(() => _error = '这个单词还没有可翻译的英文释义');
      return;
    }
    final library = context.read<LibraryController>();
    setState(() {
      _translatingMeaning = true;
      _error = null;
    });
    try {
      final translated = await library.translateText(meaning);
      if (!mounted) return;
      setState(() {
        _meaningTranslation =
            translated.trim().isEmpty ? null : translated.trim();
      });
    } catch (error) {
      if (mounted) {
        setState(() => _error = '释义翻译失败：${readableMessage(error)}');
      }
    } finally {
      if (mounted) setState(() => _translatingMeaning = false);
    }
  }

  Future<void> _generateMeaning() async {
    final word = _word;
    if (word == null || _meaningGenerating) return;
    final library = context.read<LibraryController>();
    final settings = context.read<SettingsController>().settings;
    setState(() {
      _meaningGenerating = true;
      _meaningStreaming = '';
      _error = null;
    });
    final buffer = StringBuffer();
    try {
      final text = await library.translator.generateMeaning(
        word.word,
        word.meaning,
        settings.translator,
        onDelta: (delta) {
          buffer.write(delta);
          if (!mounted || _word?.word != word.word) return;
          setState(() => _meaningStreaming = buffer.toString());
        },
      );
      if (!mounted) return;
      final saved = await library.setMeaning(
        widget.type,
        widget.fileName,
        widget.wordIndex,
        text,
      );
      if (!mounted) return;
      if (saved) {
        setState(() {
          _word = _word?.copyWith(meaning: text);
          _meaningStreaming = null;
          _meaningTranslation = null;
        });
      } else {
        setState(() => _error = '释义写入失败');
      }
    } catch (error) {
      if (mounted) {
        setState(() {
          _meaningStreaming = null;
          _error = '生成释义失败：${readableMessage(error)}';
        });
      }
    } finally {
      if (mounted) {
        setState(() {
          _meaningGenerating = false;
          _meaningStreaming = null;
        });
      }
    }
  }

  Future<void> _generateNote() async {
    final word = _word;
    if (word == null || _noteGenerating) return;
    final library = context.read<LibraryController>();
    final settings = context.read<SettingsController>().settings;
    setState(() {
      _noteGenerating = true;
      _noteStreaming = '';
      _error = null;
    });
    final buffer = StringBuffer();
    try {
      final text = await library.translator.generateNote(
        word.word,
        word.meaning,
        settings.translator,
        onDelta: (delta) {
          buffer.write(delta);
          if (!mounted || _word?.word != word.word) return;
          setState(() => _noteStreaming = buffer.toString());
        },
      );
      if (!mounted) return;
      final saved = await library.setNote(
        widget.type,
        widget.fileName,
        widget.wordIndex,
        text,
      );
      if (!mounted) return;
      if (saved) {
        setState(() {
          _word = _word?.copyWith(note: text);
          _noteStreaming = null;
        });
      } else {
        setState(() => _error = '笔记写入失败');
      }
    } catch (error) {
      if (mounted) {
        setState(() {
          _noteStreaming = null;
          _error = '生成笔记失败：${readableMessage(error)}';
        });
      }
    } finally {
      if (mounted) {
        setState(() {
          _noteGenerating = false;
          _noteStreaming = null;
        });
      }
    }
  }

  Future<void> _explain() async {
    if (_explaining) return;
    final word = _word;
    if (word == null) {
      setState(() => _error = '找不到这个词条');
      return;
    }
    final settings = context.read<SettingsController>().settings;
    if (!settings.featureEnabled(FeatureFlag.aiExplain)) {
      setState(() => _error = 'AI 解释已在设置中关闭');
      return;
    }
    if (settings.ai.explainSource == AiExplainSource.bilibili) {
      await _explainWithBilibili(word, settings);
    } else if (settings.ai.answerMode == AiAnswerMode.client) {
      setState(() => _error = '当前是 DeepSeek 客户端模式，请复制提示词后到客户端提问');
    } else {
      await _explainWithApi(word, settings);
    }
  }

  Future<void> _explainWithApi(
    WordEntry word,
    AppSettings settings,
  ) async {
    final services = context.read<AppServices>();
    setState(() {
      _explaining = true;
      _error = null;
    });
    try {
      final result = await services.aiClient.explain(
        word.word,
        word.meaning,
        settings.ai,
      );
      if (!mounted) return;
      final diagram = result.diagram == null
          ? null
          : jsonEncode(result.diagram!.toJson());
      final saved = await services.library.setAiExplanation(
        widget.type,
        widget.fileName,
        widget.wordIndex,
        result.text,
        diagram,
      );
      if (!mounted) return;
      if (!saved) {
        setState(() => _error = 'AI 解释写入失败');
      } else {
        await _reloadWord();
      }
    } catch (error) {
      if (mounted) setState(() => _error = readableMessage(error));
    } finally {
      if (mounted) setState(() => _explaining = false);
    }
  }

  Future<void> _explainWithBilibili(
    WordEntry word,
    AppSettings settings,
  ) async {
    final library = context.read<LibraryController>();
    setState(() {
      _explaining = true;
      _explanationStreaming = '';
      _error = null;
    });
    final buffer = StringBuffer();
    try {
      final text = await library.translator.explainWord(
        word.word,
        word.meaning,
        word.note,
        settings.translator,
        onDelta: (delta) {
          buffer.write(delta);
          if (!mounted || _word?.word != word.word) return;
          setState(() => _explanationStreaming = buffer.toString());
        },
      );
      if (!mounted) return;
      final saved = await library.setAiExplanation(
        widget.type,
        widget.fileName,
        widget.wordIndex,
        text,
        null,
      );
      if (!mounted) return;
      setState(() => _explanationStreaming = null);
      if (!saved) {
        setState(() => _error = 'AI 解释写入失败');
      } else {
        await _reloadWord();
      }
    } catch (error) {
      if (mounted) {
        setState(() {
          _explanationStreaming = null;
          _error = readableMessage(error);
        });
      }
    } finally {
      if (mounted) {
        setState(() {
          _explaining = false;
          _explanationStreaming = null;
        });
      }
    }
  }

  Future<void> _speak() async {
    final word = _word;
    if (word == null) return;
    final services = context.read<AppServices>();
    final settings = context.read<SettingsController>().settings;
    try {
      await services.speech.speak(word.word, settings.speech.voice);
    } catch (error) {
      if (mounted) setState(() => _error = readableMessage(error));
    }
  }

  void _toggleBookmark() {
    final word = _word;
    if (word == null) return;
    context.read<BookmarkController>().toggle(
          widget.type,
          widget.fileName,
          widget.wordIndex,
          word.word,
        );
  }

  void _startDictation() {
    _dictationController.clear();
    setState(() {
      _dictationActive = true;
      _dictationRevealed = false;
      _dictationResult = 0;
    });
  }

  void _checkDictation() {
    final word = _word;
    if (word == null) return;
    final input = _dictationController.text.trim();
    if (input.isEmpty) return;
    setState(() {
      _dictationResult =
          input.toLowerCase() == word.word.trim().toLowerCase() ? 1 : 2;
      _dictationRevealed = true;
    });
  }

  void _revealDictation() {
    setState(() {
      _dictationResult = 0;
      _dictationRevealed = true;
    });
  }

  void _resetDictation() {
    _dictationController.clear();
    setState(() {
      _dictationActive = false;
      _dictationRevealed = false;
      _dictationResult = 0;
    });
  }

  void _retryDictation() {
    _dictationController.clear();
    setState(() {
      _dictationRevealed = false;
      _dictationResult = 0;
    });
  }

  Future<void> _openGrammarSheet() async {
    final word = _word;
    if (word == null) return;
    await showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      backgroundColor: Colors.transparent,
      builder: (context) => GrammarNoteSheet(
        type: widget.type,
        fileName: widget.fileName,
        word: word,
        onSaved: (text) {
          if (!mounted) return;
          setState(() => _word = _word?.copyWith(grammarNote: text));
        },
      ),
    );
    if (!mounted) return;
    await _reloadWord();
  }

  void _openPromptEditor(PromptKind kind) {
    showDialog<void>(
      context: context,
      builder: (_) => TranslatorPromptDialog(kind: kind),
    );
  }

  Future<void> _openDeepSeek() async {
    final word = _word;
    if (word == null) return;
    final settings = context.read<SettingsController>().settings;
    try {
      final prompt = AiPrompts.deepSeekText(
        settings.ai,
        word.word,
        word.meaning,
      );
      await Clipboard.setData(ClipboardData(text: prompt));
      if (!mounted) return;
      var launched = false;
      try {
        launched = await launchUrl(
          Uri.parse('dpsk://chat/new'),
          mode: LaunchMode.externalApplication,
        );
      } catch (_) {
        launched = false;
      }
      if (!launched) {
        try {
          launched = await launchUrl(
            Uri.parse('https://chat.deepseek.com/'),
            mode: LaunchMode.externalApplication,
          );
        } catch (_) {
          launched = false;
        }
      }
      if (!mounted) return;
      ScaffoldMessenger.of(context)
        ..hideCurrentSnackBar()
        ..showSnackBar(
          SnackBar(
            content: Text(
              launched ? '提示词已复制，已打开 DeepSeek' : '提示词已复制，请手动打开 DeepSeek',
            ),
          ),
        );
    } catch (error) {
      if (mounted) setState(() => _error = readableMessage(error));
    }
  }

  void _openSearch() {
    Navigator.of(context).pushNamed(
      AppRoutes.search,
      arguments: SearchRouteArguments(widget.type, widget.fileName),
    );
  }

  void _navigateWord(int index) {
    if (index < 0) return;
    Navigator.of(context).pushReplacementNamed(
      AppRoutes.word,
      arguments: WordRouteArguments(widget.type, widget.fileName, index),
    );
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
          const SizedBox(width: 6),
        ],
      ),
      bottomNavigationBar: word != null && totalWords > 0
          ? _WordNavBar(
              wordIndex: widget.wordIndex,
              totalWords: totalWords,
              onPrevious:
                  widget.wordIndex > 0 ? () => _navigateWord(widget.wordIndex - 1) : null,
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
            : 20.0;
        return ListView(
          padding: EdgeInsets.fromLTRB(horizontal, 8, horizontal, 30),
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
                  padding: const EdgeInsets.only(bottom: 16),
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
                const SizedBox(height: 16),
                InfoBanner(
                  text: _error!,
                  tone: BannerTone.error,
                  icon: Icons.error_outline_rounded,
                ),
              ],
              const SizedBox(height: 16),
              _meaningSection(context, word, settings),
              if (word.example != null && word.example!.trim().isNotEmpty) ...[
                const SizedBox(height: 16),
                SectionCard(
                  title: '例句',
                  child: SelectableText(
                    word.example!,
                    style: Theme.of(context).textTheme.bodyLarge,
                  ),
                ),
              ],
              const SizedBox(height: 16),
              _noteSection(context, word, settings),
              const SizedBox(height: 16),
              _grammarSection(context, word),
              const SizedBox(height: 16),
              _aiSection(context, word, settings, balance),
            ],
            if (hideDetails && _error != null) ...[
              const SizedBox(height: 16),
              InfoBanner(
                text: _error!,
                tone: BannerTone.error,
                icon: Icons.error_outline_rounded,
              ),
            ],
            const SizedBox(height: 20),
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

  Widget _meaningSection(
    BuildContext context,
    WordEntry word,
    AppSettings settings,
  ) {
    final scheme = Theme.of(context).colorScheme;
    final display = (_meaningStreaming?.isNotEmpty ?? false)
        ? _meaningStreaming!
        : (word.meaning ?? '');
    final hasMeaning = display.trim().isNotEmpty;
    final promptActive = settings.translator.useMeaningPrompt &&
        settings.translator.meaningPrompt.trim().isNotEmpty;
    return SectionCard(
      title: '释义',
      trailing: Wrap(
        spacing: 4,
        runSpacing: 4,
        crossAxisAlignment: WrapCrossAlignment.center,
        children: [
          TextButton.icon(
            onPressed: () => _openPromptEditor(PromptKind.meaning),
            icon: const Icon(Icons.edit_note_rounded, size: 17),
            label: Text(promptActive ? '提示词 · 已启用' : '提示词'),
          ),
          FilledButton.tonalIcon(
            onPressed: _meaningGenerating ? null : _generateMeaning,
            icon: _meaningGenerating
                ? const SizedBox(
                    width: 15,
                    height: 15,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Icon(Icons.auto_awesome_rounded, size: 17),
            label: Text(
              _meaningGenerating
                  ? '生成中…'
                  : (hasMeaning ? 'AI 重写' : 'AI 生成'),
            ),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          if (hasMeaning)
            SelectableText(
              display,
              style: Theme.of(context).textTheme.bodyLarge,
            )
          else if (_meaningGenerating)
            const _InlineLoading(label: '正在生成释义…')
          else if (_translating)
            const _InlineLoading(label: '正在翻译…')
          else
            Row(
              children: [
                Expanded(
                  child: Text(
                    '还没有释义。',
                    style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                          color: scheme.onSurfaceVariant,
                        ),
                  ),
                ),
                FilledButton.tonal(
                  onPressed: _translating ? null : _translateMissing,
                  child: Text(_translating ? '翻译中…' : '翻译词义'),
                ),
              ],
            ),
          if (_meaningTranslation != null &&
              _meaningTranslation!.trim().isNotEmpty) ...[
            const SizedBox(height: 12),
            Container(
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(
                color: scheme.tertiaryContainer,
                borderRadius: BorderRadius.circular(18),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    '中文翻译',
                    style: Theme.of(context).textTheme.labelMedium?.copyWith(
                          color: scheme.onTertiaryContainer
                              .withValues(alpha: 0.75),
                        ),
                  ),
                  const SizedBox(height: 4),
                  SelectableText(
                    _meaningTranslation!,
                    style: Theme.of(context).textTheme.bodyLarge?.copyWith(
                          color: scheme.onTertiaryContainer,
                        ),
                  ),
                ],
              ),
            ),
          ],
          if (hasMeaning) ...[
            const SizedBox(height: 8),
            Align(
              alignment: Alignment.centerLeft,
              child: TextButton(
                onPressed: _translatingMeaning ? null : _translateMeaning,
                child: Text(_translatingMeaning ? '翻译中…' : '翻译成中文'),
              ),
            ),
          ],
        ],
      ),
    );
  }

  Widget _noteSection(
    BuildContext context,
    WordEntry word,
    AppSettings settings,
  ) {
    final scheme = Theme.of(context).colorScheme;
    final display = (_noteStreaming?.isNotEmpty ?? false)
        ? _noteStreaming!
        : (word.note ?? '');
    final hasNote = display.trim().isNotEmpty;
    final promptActive = settings.translator.useNotePrompt &&
        settings.translator.notePrompt.trim().isNotEmpty;
    return SectionCard(
      title: '笔记',
      trailing: Wrap(
        spacing: 4,
        runSpacing: 4,
        crossAxisAlignment: WrapCrossAlignment.center,
        children: [
          TextButton.icon(
            onPressed: () => _openPromptEditor(PromptKind.note),
            icon: const Icon(Icons.edit_note_rounded, size: 17),
            label: Text(promptActive ? '提示词 · 已启用' : '提示词'),
          ),
          FilledButton.tonalIcon(
            onPressed: _noteGenerating ? null : _generateNote,
            icon: _noteGenerating
                ? const SizedBox(
                    width: 15,
                    height: 15,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Icon(Icons.auto_awesome_rounded, size: 17),
            label: Text(
              _noteGenerating ? '生成中…' : (hasNote ? 'AI 重写' : 'AI 生成'),
            ),
          ),
        ],
      ),
      child: hasNote
          ? SelectableText(
              display,
              style: Theme.of(context).textTheme.bodyLarge,
            )
          : _noteGenerating
              ? const _InlineLoading(label: '正在生成笔记…')
              : Text(
                  '还没有笔记，点击右上角 AI 生成。',
                  style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                        color: scheme.onSurfaceVariant,
                      ),
                ),
    );
  }

  Widget _grammarSection(
    BuildContext context,
    WordEntry word,
  ) {
    final scheme = Theme.of(context).colorScheme;
    final preview = markdownToPlainPreview(word.grammarNote ?? '', 120);
    return SectionCard(
      title: '语法笔记',
      trailing: OutlinedButton.icon(
        onPressed: _openGrammarSheet,
        icon: const Icon(Icons.open_in_full_rounded, size: 17),
        label: const Text('打开'),
      ),
      child: preview.trim().isEmpty
          ? Text(
              '还没有语法笔记，进入语法笔记页可以用 AI 生成。',
              style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                    color: scheme.onSurfaceVariant,
                  ),
            )
          : Text(
              preview,
              style: Theme.of(context).textTheme.bodyMedium,
            ),
    );
  }

  Widget _aiSection(
    BuildContext context,
    WordEntry word,
    AppSettings settings,
    AiBalanceController balance,
  ) {
    final scheme = Theme.of(context).colorScheme;
    final aiFeature = settings.featureEnabled(FeatureFlag.aiExplain);
    final source = settings.ai.explainSource;
    final isBilibili = source == AiExplainSource.bilibili;
    final aiReady = settings.ai.baseUrl.trim().isNotEmpty &&
        settings.ai.apiKey.trim().isNotEmpty &&
        settings.ai.model.trim().isNotEmpty;
    final customReady = settings.ai.explanationMode != ExplanationMode.custom ||
        settings.ai.customPrompt.trim().isNotEmpty;
    final streaming = _explanationStreaming?.isNotEmpty ?? false;
    final display =
        streaming ? _explanationStreaming! : word.aiExplanation;
    final diagram = streaming ? null : DiagramSpec.parse(word.aiDiagram);
    final hasContent = (display != null && display.trim().isNotEmpty) ||
        diagram != null;
    final generationVisible = isBilibili ||
        settings.ai.answerMode == AiAnswerMode.api;
    final generationEnabled = isBilibili || (aiReady && customReady);
    final promptActive = settings.translator.useExplainPrompt &&
        settings.translator.explainPrompt.trim().isNotEmpty;
    return SectionCard(
      title: 'AI 解释',
      trailing: _balanceChip(context, balance, settings.ai),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          if (!aiFeature)
            Text(
              'AI 解释已在设置中关闭。',
              style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                    color: scheme.onSurfaceVariant,
                  ),
            )
          else ...[
            Text(
              '解释来源',
              style: Theme.of(context).textTheme.labelLarge?.copyWith(
                    color: scheme.onSurfaceVariant,
                  ),
            ),
            const SizedBox(height: 8),
            SegmentedChoice<AiExplainSource>(
              selected: source,
              options: const [
                (AiExplainSource.api, '自己的 API'),
                (AiExplainSource.bilibili, 'B 站翻译'),
              ],
              onChanged: (value) {
                context.read<SettingsController>().update(
                      (current) => current.copyWith(
                        ai: current.ai.copyWith(explainSource: value),
                      ),
                    );
              },
            ),
            const SizedBox(height: 14),
            if (isBilibili) ...[
              const InfoBanner(
                text: 'B 站 Index-Translate 免费模型只生成纯文本解释，不生成函数图；'
                    '如需函数图请切换到「自己的 API」。',
                icon: Icons.translate_rounded,
              ),
              const SizedBox(height: 12),
              Align(
                alignment: Alignment.centerLeft,
                child: TextButton.icon(
                  onPressed: () =>
                      _openPromptEditor(PromptKind.explain),
                  icon: const Icon(Icons.edit_note_rounded, size: 18),
                  label: Text(promptActive ? '解释提示词 · 已启用' : '解释提示词'),
                ),
              ),
            ] else ...[
              Text(
                '解释风格',
                style: Theme.of(context).textTheme.labelLarge?.copyWith(
                      color: scheme.onSurfaceVariant,
                    ),
              ),
              const SizedBox(height: 8),
              SegmentedChoice<ExplanationMode>(
                selected: settings.ai.explanationMode,
                options: const [
                  (ExplanationMode.brief, '简略'),
                  (ExplanationMode.detailed, '详细'),
                  (ExplanationMode.custom, '自定义'),
                ],
                onChanged: (value) {
                  context.read<SettingsController>().update(
                        (current) => current.copyWith(
                          ai: current.ai.copyWith(explanationMode: value),
                        ),
                      );
                },
              ),
              if (settings.ai.explanationMode == ExplanationMode.custom) ...[
                const SizedBox(height: 12),
                SyncedTextField(
                  value: settings.ai.customPrompt,
                  onChanged: (value) {
                    context.read<SettingsController>().update(
                          (current) => current.copyWith(
                            ai: current.ai.copyWith(customPrompt: value),
                          ),
                        );
                  },
                  label: '自定义要求',
                  helper: '追加到基础提示词后面',
                  minLines: 2,
                  maxLines: 4,
                ),
              ],
              const SizedBox(height: 14),
              Text(
                '回答方式',
                style: Theme.of(context).textTheme.labelLarge?.copyWith(
                      color: scheme.onSurfaceVariant,
                    ),
              ),
              const SizedBox(height: 8),
              SegmentedChoice<AiAnswerMode>(
                selected: settings.ai.answerMode,
                options: const [
                  (AiAnswerMode.api, 'API 回答'),
                  (AiAnswerMode.client, 'DeepSeek 客户端'),
                ],
                onChanged: (value) {
                  context.read<SettingsController>().update(
                        (current) => current.copyWith(
                          ai: current.ai.copyWith(answerMode: value),
                        ),
                      );
                },
              ),
              if (settings.ai.answerMode == AiAnswerMode.api) ...[
                if (!aiReady) ...[
                  const SizedBox(height: 12),
                  const InfoBanner(
                    text: '还没有配置完整的 AI Base URL、模型和 API Key，请到设置里填写。',
                    icon: Icons.key_rounded,
                    tone: BannerTone.tertiary,
                  ),
                ] else if (!customReady) ...[
                  const SizedBox(height: 12),
                  const InfoBanner(
                    text: '「自定义」解释风格需要先填写自定义要求。',
                    icon: Icons.edit_note_rounded,
                    tone: BannerTone.tertiary,
                  ),
                ],
              ] else ...[
                const SizedBox(height: 12),
                const InfoBanner(
                  text: '会先生成一份解释提示词并复制到剪贴板，再尝试打开 DeepSeek。'
                      '在客户端里粘贴后发送即可。',
                  icon: Icons.open_in_new_rounded,
                ),
                const SizedBox(height: 12),
                Align(
                  alignment: Alignment.centerLeft,
                  child: FilledButton.tonalIcon(
                    onPressed: _openDeepSeek,
                    icon: const Icon(Icons.copy_rounded),
                    label: const Text('复制提示词并打开 DeepSeek'),
                  ),
                ),
              ],
            ],
            if (generationVisible) ...[
              const SizedBox(height: 14),
              Align(
                alignment: Alignment.centerLeft,
                child: FilledButton.icon(
                  onPressed:
                      _explaining || !generationEnabled ? null : _explain,
                  icon: _explaining
                      ? const SizedBox(
                          width: 16,
                          height: 16,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        )
                      : const Icon(Icons.auto_awesome_rounded),
                  label: Text(
                    _explaining
                        ? '正在生成…'
                        : (isBilibili ? '用 B 站生成解释' : '生成 AI 解释'),
                  ),
                ),
              ),
            ],
            const SizedBox(height: 16),
            if (hasContent) ...[
              if (display != null && display.trim().isNotEmpty)
                AppMarkdown(
                  markdown: display,
                  style: Theme.of(context).textTheme.bodyLarge,
                ),
              if (diagram != null) ...[
                if (display != null && display.trim().isNotEmpty)
                  const SizedBox(height: 14),
                FunctionDiagram(spec: diagram),
              ],
              if (_explaining && streaming)
                const Padding(
                  padding: EdgeInsets.only(top: 10),
                  child: _InlineLoading(label: '正在生成解释…'),
                ),
            ] else if (_explaining)
              const _InlineLoading(label: '正在生成解释…')
            else
              Text(
                '还没有 AI 解释。选择来源和风格后生成。',
                style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                      color: scheme.onSurfaceVariant,
                    ),
              ),
            if (_explaining && !streaming && hasContent)
              const Padding(
                padding: EdgeInsets.only(top: 12),
                child: _InlineLoading(label: '正在更新解释…'),
              ),
          ],
        ],
      ),
    );
  }

  Widget? _balanceChip(
    BuildContext context,
    AiBalanceController balance,
    AiSettings ai,
  ) {
    final scheme = Theme.of(context).colorScheme;
    void refresh() => balance.refresh(ai, force: true);
    switch (balance.status) {
      case AiBalanceStatus.idle:
        return null;
      case AiBalanceStatus.loading:
        return const Chip(
          avatar: SizedBox(
            width: 14,
            height: 14,
            child: CircularProgressIndicator(strokeWidth: 2),
          ),
          label: Text('余额查询中…'),
        );
      case AiBalanceStatus.available:
        return ActionChip(
          onPressed: refresh,
          label: Text('余额 ${balance.display ?? '—'}'),
        );
      case AiBalanceStatus.unsupported:
        return const Chip(label: Text('余额不可用'));
      case AiBalanceStatus.error:
        return ActionChip(
          onPressed: refresh,
          backgroundColor: scheme.errorContainer,
          labelStyle: TextStyle(color: scheme.onErrorContainer),
          label: const Text('余额重试'),
        );
    }
  }
}

class _InlineLoading extends StatelessWidget {
  const _InlineLoading({required this.label});
  final String label;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        const SizedBox(
          width: 18,
          height: 18,
          child: CircularProgressIndicator(strokeWidth: 2),
        ),
        const SizedBox(width: 10),
        Text(
          label,
          style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                color: Theme.of(context).colorScheme.onSurfaceVariant,
              ),
        ),
      ],
    );
  }
}

class _WordHero extends StatelessWidget {
  const _WordHero({
    required this.word,
    required this.phonetic,
    required this.meaningWord,
    required this.meaningWordLoading,
    required this.speaking,
    required this.onSpeak,
    required this.onStartDictation,
    required this.onRetranslate,
    required this.onOpenGrammar,
  });

  final String word;
  final String? phonetic;
  final String? meaningWord;
  final bool meaningWordLoading;
  final bool speaking;
  final VoidCallback onSpeak;
  final VoidCallback onStartDictation;
  final VoidCallback onRetranslate;
  final VoidCallback onOpenGrammar;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final textTheme = Theme.of(context).textTheme;
    final meaningText = meaningWord?.trim();
    return ClipRRect(
      borderRadius: BorderRadius.circular(32),
      child: Container(
        decoration: BoxDecoration(
          gradient: LinearGradient(
            colors: [scheme.primaryContainer, scheme.secondaryContainer],
            begin: Alignment.topLeft,
            end: Alignment.bottomRight,
          ),
        ),
        padding: const EdgeInsets.all(24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Wrap(
              crossAxisAlignment: WrapCrossAlignment.center,
              spacing: 12,
              runSpacing: 10,
              children: [
                Text(
                  word,
                  style: textTheme.displaySmall?.copyWith(
                    color: scheme.onPrimaryContainer,
                    fontWeight: FontWeight.w800,
                    height: 1.05,
                  ),
                ),
                if (meaningText != null && meaningText.isNotEmpty)
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 13,
                      vertical: 7,
                    ),
                    decoration: BoxDecoration(
                      color: scheme.tertiaryContainer,
                      borderRadius: BorderRadius.circular(18),
                    ),
                    child: Text(
                      meaningText,
                      style: textTheme.titleMedium?.copyWith(
                        color: scheme.onTertiaryContainer,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  )
                else if (meaningWordLoading)
                  Container(
                    width: 46,
                    height: 36,
                    alignment: Alignment.center,
                    decoration: BoxDecoration(
                      color: scheme.tertiaryContainer,
                      borderRadius: BorderRadius.circular(18),
                    ),
                    child: const SizedBox(
                      width: 18,
                      height: 18,
                      child: CircularProgressIndicator(strokeWidth: 2),
                    ),
                  ),
                IconButton(
                  tooltip: '重新翻译单词短释义',
                  onPressed: meaningWordLoading ? null : onRetranslate,
                  icon: meaningWordLoading
                      ? const SizedBox(
                          width: 18,
                          height: 18,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        )
                      : Icon(Icons.refresh_rounded, color: scheme.onPrimaryContainer),
                ),
              ],
            ),
            if (phonetic != null && phonetic!.trim().isNotEmpty) ...[
              const SizedBox(height: 6),
              Text(
                phonetic!,
                style: textTheme.titleMedium?.copyWith(
                  color: scheme.onPrimaryContainer.withValues(alpha: 0.76),
                ),
              ),
            ],
            const SizedBox(height: 20),
            Wrap(
              spacing: 10,
              runSpacing: 9,
              children: [
                FilledButton.tonalIcon(
                  onPressed: speaking ? null : onSpeak,
                  icon: speaking
                      ? const SizedBox(
                          width: 16,
                          height: 16,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        )
                      : const Icon(Icons.volume_up_rounded, size: 18),
                  label: Text(speaking ? '正在朗读…' : '朗读'),
                ),
                OutlinedButton.icon(
                  onPressed: onStartDictation,
                  icon: const Icon(Icons.keyboard_rounded, size: 18),
                  label: const Text('默写'),
                ),
                OutlinedButton.icon(
                  onPressed: onOpenGrammar,
                  icon: const Icon(Icons.article_outlined, size: 18),
                  label: const Text('语法笔记'),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

class _DictationPromptCard extends StatelessWidget {
  const _DictationPromptCard({
    required this.controller,
    required this.onCheck,
    required this.onReveal,
    required this.onExit,
  });

  final TextEditingController controller;
  final VoidCallback onCheck;
  final VoidCallback onReveal;
  final VoidCallback onExit;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Container(
      padding: const EdgeInsets.all(24),
      decoration: BoxDecoration(
        color: scheme.primaryContainer,
        borderRadius: BorderRadius.circular(32),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text(
            '默写',
            style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                  color: scheme.onPrimaryContainer,
                  fontWeight: FontWeight.w800,
                ),
          ),
          const SizedBox(height: 6),
          Text(
            '看下方释义，写出对应的英语单词。',
            style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                  color: scheme.onPrimaryContainer.withValues(alpha: 0.78),
                ),
          ),
          const SizedBox(height: 16),
          TextField(
            controller: controller,
            autofocus: true,
            textInputAction: TextInputAction.done,
            onSubmitted: (_) => onCheck(),
            decoration: const InputDecoration(
              labelText: '输入单词',
              prefixIcon: Icon(Icons.keyboard_rounded),
            ),
          ),
          const SizedBox(height: 14),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              FilledButton.tonal(
                onPressed: onCheck,
                child: const Text('核对'),
              ),
              TextButton(
                onPressed: onReveal,
                child: const Text('显示答案'),
              ),
              TextButton(
                onPressed: onExit,
                child: const Text('退出'),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _DictationResultCard extends StatelessWidget {
  const _DictationResultCard({
    required this.result,
    required this.answer,
    required this.input,
    required this.onRetry,
    required this.onExit,
  });

  final int result;
  final String answer;
  final String input;
  final VoidCallback onRetry;
  final VoidCallback onExit;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final Color background;
    final Color foreground;
    final String title;
    if (result == 1) {
      background = scheme.secondaryContainer;
      foreground = scheme.onSecondaryContainer;
      title = '答对了';
    } else if (result == 2) {
      background = scheme.errorContainer;
      foreground = scheme.onErrorContainer;
      title = '拼写不对';
    } else {
      background = scheme.surfaceContainerLow;
      foreground = scheme.onSurface;
      title = '答案已显示';
    }
    return Container(
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(
        color: background,
        borderRadius: BorderRadius.circular(24),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            title,
            style: Theme.of(context).textTheme.titleMedium?.copyWith(
                  color: foreground,
                ),
          ),
          const SizedBox(height: 6),
          if (result == 2) ...[
            Text(
              '你的答案：$input',
              style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                    color: foreground,
                  ),
            ),
            const SizedBox(height: 2),
            Text(
              '正确答案：$answer',
              style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                    color: foreground,
                  ),
            ),
          ] else if (result == 0)
            Text(
              '正确答案：$answer',
              style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                    color: foreground,
                  ),
            )
          else
            Text(
              '拼写正确。',
              style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                    color: foreground,
                  ),
            ),
          const SizedBox(height: 8),
          Wrap(
            spacing: 6,
            children: [
              TextButton(
                onPressed: onRetry,
                child: const Text('再默写一次'),
              ),
              TextButton(
                onPressed: onExit,
                child: const Text('退出默写'),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _WordNavBar extends StatelessWidget {
  const _WordNavBar({
    required this.wordIndex,
    required this.totalWords,
    required this.onPrevious,
    required this.onNext,
  });

  final int wordIndex;
  final int totalWords;
  final VoidCallback? onPrevious;
  final VoidCallback? onNext;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Material(
      color: scheme.surfaceContainer,
      child: SafeArea(
        top: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(20, 10, 20, 10),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(
                '${wordIndex + 1} / $totalWords',
                style: Theme.of(context).textTheme.labelMedium?.copyWith(
                      color: scheme.onSurfaceVariant,
                    ),
              ),
              const SizedBox(height: 8),
              Row(
                children: [
                  Expanded(
                    child: FilledButton.tonalIcon(
                      onPressed: onPrevious,
                      icon: const Icon(Icons.chevron_left_rounded),
                      label: const Text('上一个'),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: FilledButton.tonalIcon(
                      onPressed: onNext,
                      icon: const Icon(Icons.chevron_right_rounded),
                      iconAlignment: IconAlignment.end,
                      label: const Text('下一个'),
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}
