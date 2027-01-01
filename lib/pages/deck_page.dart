import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../app_routes.dart';
import '../data/models.dart';
import '../services/app_services.dart';
import '../state/bookmark_controller.dart';
import '../state/library_controller.dart';
import '../state/progress_controller.dart';
import '../state/settings_controller.dart';
import '../ui/widgets.dart';
import '../util/errors.dart';
import '../util/format.dart';

class DeckPage extends StatefulWidget {
  const DeckPage({super.key, required this.type, required this.fileName});

  final String type;
  final String fileName;

  @override
  State<DeckPage> createState() => _DeckPageState();
}

class _DeckPageState extends State<DeckPage> {
  final ScrollController _scrollController = ScrollController();
  List<WordEntry> _words = [];
  bool _loadingWindow = true;
  bool _translating = false;
  bool _deleting = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _scrollController.addListener(_onScroll);
    _loadInitial();
  }

  @override
  void dispose() {
    _scrollController
      ..removeListener(_onScroll)
      ..dispose();
    super.dispose();
  }

  void _onScroll() {
    if (!_scrollController.hasClients) return;
    final position = _scrollController.position;
    if (position.maxScrollExtent - position.pixels < 520) {
      _loadNext();
    }
  }

  Future<void> _loadInitial() async {
    if (!mounted) return;
    if (_loadingWindow == false) {
      setState(() => _loadingWindow = true);
    }
    try {
      final window = await context.read<LibraryController>().windowAt(
            widget.type,
            widget.fileName,
            start: 0,
            count: 80,
          );
      if (!mounted) return;
      setState(() {
        _words = window.words;
        _loadingWindow = false;
        _error = null;
      });
    } catch (error) {
      if (!mounted) return;
      setState(() {
        _loadingWindow = false;
        _error = readableMessage(error);
      });
    }
  }

  Future<void> _loadNext() async {
    if (_loadingWindow || _translating || _deleting) return;
    final deck = context.read<LibraryController>().findDeck(
          widget.type,
          widget.fileName,
        );
    if (deck == null || _words.length >= deck.wordCount) return;
    setState(() => _loadingWindow = true);
    try {
      final window = await context.read<LibraryController>().windowAt(
            widget.type,
            widget.fileName,
            start: _words.length,
            count: 80,
          );
      if (!mounted) return;
      setState(() {
        _words = [..._words, ...window.words];
        _loadingWindow = false;
        _error = null;
      });
    } catch (error) {
      if (!mounted) return;
      setState(() {
        _loadingWindow = false;
        _error = readableMessage(error);
      });
    }
  }

  Future<void> _reloadLoaded() async {
    if (_loadingWindow) return;
    final count = _words.length < 80 ? 80 : _words.length;
    setState(() => _loadingWindow = true);
    try {
      final window = await context.read<LibraryController>().windowAt(
            widget.type,
            widget.fileName,
            start: 0,
            count: count,
          );
      if (!mounted) return;
      setState(() {
        _words = window.words;
        _loadingWindow = false;
        _error = null;
      });
    } catch (error) {
      if (!mounted) return;
      setState(() {
        _loadingWindow = false;
        _error = readableMessage(error);
      });
    }
  }

  Future<void> _openWord(int index) async {
    await Navigator.of(context).pushNamed(
      AppRoutes.word,
      arguments: WordRouteArguments(widget.type, widget.fileName, index),
    );
    if (!mounted) return;
    if (context.read<LibraryController>().findDeck(widget.type, widget.fileName) ==
        null) {
      return;
    }
    await _reloadLoaded();
  }

  Future<void> _translateMissing() async {
    if (_translating) return;
    setState(() {
      _translating = true;
      _error = null;
    });
    try {
      final count = await context.read<LibraryController>().translateMissing(
            widget.type,
            widget.fileName,
          );
      if (!mounted) return;
      await _reloadLoaded();
      if (!mounted) return;
      _showMessage(count > 0 ? '已补全 $count 个释义' : '没有补全任何释义');
    } catch (error) {
      if (mounted) {
        setState(() => _error = readableMessage(error));
      }
    } finally {
      if (mounted) setState(() => _translating = false);
    }
  }

  Future<void> _confirmDelete() async {
    if (_deleting) return;
    final deck = context.read<LibraryController>().findDeck(
          widget.type,
          widget.fileName,
        );
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('删除词集？'),
        content: Text(
          '将删除「${deck?.displayName ?? '这份词集'}」及其中的全部词条、'
          '学习进度和书签，无法恢复。',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(context).pop(false),
            child: const Text('取消'),
          ),
          TextButton(
            onPressed: () => Navigator.of(context).pop(true),
            style: TextButton.styleFrom(
              foregroundColor: Theme.of(context).colorScheme.error,
            ),
            child: const Text('删除'),
          ),
        ],
      ),
    );
    if (confirmed != true || !mounted) return;
    setState(() {
      _deleting = true;
      _error = null;
    });
    try {
      await context.read<AppServices>().deleteDeck(
            widget.type,
            widget.fileName,
          );
      if (!mounted) return;
      final subjectExists = context
              .read<LibraryController>()
              .subjects
              ?.any((subject) => subject.type == widget.type) ??
          false;
      if (subjectExists) {
        Navigator.of(context).pop();
      } else {
        Navigator.of(context).popUntil((route) => route.isFirst);
      }
    } catch (error) {
      if (!mounted) return;
      setState(() {
        _deleting = false;
        _error = readableMessage(error);
      });
    }
  }

  void _showMessage(String text) {
    ScaffoldMessenger.of(context)
      ..hideCurrentSnackBar()
      ..showSnackBar(SnackBar(content: Text(text)));
  }

  void _openSearch({required bool bookmarkMode}) {
    Navigator.of(context).pushNamed(
      AppRoutes.search,
      arguments: SearchRouteArguments(
        widget.type,
        widget.fileName,
        bookmarkMode: bookmarkMode,
      ),
    );
  }

  Future<void> _openHistory() async {
    final deck = context.read<LibraryController>().findDeck(
          widget.type,
          widget.fileName,
        );
    await showDialog<void>(
      context: context,
      builder: (_) => _HistoryDialog(
        type: widget.type,
        fileName: widget.fileName,
        deckTitle: deck?.displayName ?? '词集',
        onOpen: _openWord,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final library = context.watch<LibraryController>();
    final progress = context.watch<ProgressController>();
    final settings = context.watch<SettingsController>().settings;
    final bookmarks = context.watch<BookmarkController>();
    final deck = library.findDeck(widget.type, widget.fileName);
    final showMeaning = settings.featureEnabled(FeatureFlag.showMeaning);
    final resume = progress.lastWord(widget.type, widget.fileName);
    final bookmarkCount = bookmarks.forDeck(widget.type, widget.fileName).length;

    return Scaffold(
      appBar: AppBar(
        titleSpacing: 0,
        title: Text(
          deck?.displayName ?? '词集',
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
        ),
        actions: [
          IconButton(
            tooltip: '搜索单词',
            onPressed: deck == null ? null : () => _openSearch(bookmarkMode: false),
            icon: const Icon(Icons.search_rounded),
          ),
          IconButton(
            tooltip: '书签',
            onPressed: deck == null ? null : () => _openSearch(bookmarkMode: true),
            icon: Badge(
              isLabelVisible: bookmarkCount > 0,
              label: Text('$bookmarkCount'),
              child: const Icon(Icons.bookmark_border_rounded),
            ),
          ),
          IconButton(
            tooltip: '删除词集',
            onPressed: deck == null || _deleting ? null : _confirmDelete,
            icon: _deleting
                ? const SizedBox(
                    width: 18,
                    height: 18,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Icon(Icons.delete_outline_rounded),
          ),
          const SizedBox(width: 4),
        ],
      ),
      body: library.loading && deck == null
          ? const LoadingPane()
          : deck == null
              ? EmptyStateView(
                  icon: Icons.auto_stories_rounded,
                  title: '找不到这份词集',
                  description: '它可能已经被删除，或者 SQLite 里还没有这份数据。',
                  actionText: '返回',
                  onAction: () => Navigator.of(context).maybePop(),
                )
              : _buildDeck(context, deck, resume, showMeaning),
    );
  }

  Widget _buildDeck(
    BuildContext context,
    Deck deck,
    int? resume,
    bool showMeaning,
  ) {
    if (_words.isEmpty && _loadingWindow) {
      return const LoadingPane(label: '正在载入单词…');
    }
    final validResume = resume != null &&
            resume >= 0 &&
            resume < deck.wordCount
        ? resume
        : null;
    return LayoutBuilder(
      builder: (context, constraints) {
        final horizontal = constraints.maxWidth > 1080
            ? (constraints.maxWidth - 1040) / 2
            : 16.0;
        final itemCount = 1 + _words.length + (_loadingWindow ? 1 : 0);
        return ListView.builder(
          controller: _scrollController,
          padding: EdgeInsets.fromLTRB(horizontal, 8, horizontal, 40),
          itemCount: itemCount,
          itemBuilder: (context, index) {
            if (index == 0) {
              return Padding(
                padding: const EdgeInsets.only(bottom: 10),
                child: _buildHeader(
                  context,
                  deck,
                  validResume,
                ),
              );
            }
            final wordIndex = index - 1;
            if (wordIndex < _words.length) {
              final entry = _words[wordIndex];
              return Padding(
                padding: const EdgeInsets.only(bottom: 6),
                child: _WordRow(
                  entry: entry,
                  showMeaning: showMeaning,
                  onTap: () => _openWord(entry.position),
                ),
              );
            }
            return const Padding(
              padding: EdgeInsets.symmetric(vertical: 16),
              child: Center(
                child: SizedBox(
                  width: 20,
                  height: 20,
                  child: CircularProgressIndicator(strokeWidth: 2),
                ),
              ),
            );
          },
        );
      },
    );
  }

  Widget _buildHeader(BuildContext context, Deck deck, int? resume) {
    final scheme = Theme.of(context).colorScheme;
    final total = deck.wordCount;
    final translated = total - deck.missingMeanings;
    final ratio = total <= 0 ? 0.0 : translated / total;
    final history = context.read<ProgressController>().historyFor(
          widget.type,
          widget.fileName,
        );
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: scheme.surfaceContainerLow,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: scheme.outlineVariant, width: 0.5),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            deck.displayName,
            style: Theme.of(context).textTheme.titleLarge?.copyWith(
                  fontWeight: FontWeight.w600,
                ),
          ),
          if (deck.description != null && deck.description!.trim().isNotEmpty) ...[
            const SizedBox(height: 4),
            Text(
              deck.description!,
              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: scheme.onSurfaceVariant,
                  ),
            ),
          ],
          const SizedBox(height: 14),
          ClipRRect(
            borderRadius: BorderRadius.circular(99),
            child: LinearProgressIndicator(
              value: ratio,
              minHeight: 5,
              backgroundColor: scheme.surfaceContainerHighest,
            ),
          ),
          const SizedBox(height: 6),
          Row(
            children: [
              Text(
                '$translated / $total 个释义已补齐',
                style: Theme.of(context).textTheme.labelSmall?.copyWith(
                      color: scheme.onSurfaceVariant,
                    ),
              ),
              const Spacer(),
              if (deck.missingMeanings > 0)
                AppTag(
                  text: '${deck.missingMeanings} 个待翻译',
                  icon: Icons.translate_rounded,
                  background: scheme.tertiaryContainer,
                  foreground: scheme.onTertiaryContainer,
                ),
            ],
          ),
          const SizedBox(height: 14),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              if (resume != null)
                FilledButton.icon(
                  onPressed: () => _openWord(resume),
                  icon: const Icon(Icons.play_arrow_rounded, size: 18),
                  label: Text('继续学习 · 第 ${resume + 1} 个'),
                )
              else
                FilledButton.icon(
                  onPressed: total > 0 ? () => _openWord(0) : null,
                  icon: const Icon(Icons.play_arrow_rounded, size: 18),
                  label: const Text('开始学习'),
                ),
              if (deck.missingMeanings > 0)
                FilledButton.tonalIcon(
                  onPressed: _translating ? null : _translateMissing,
                  icon: _translating
                      ? const SizedBox(
                          width: 14,
                          height: 14,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        )
                      : const Icon(Icons.translate_rounded, size: 18),
                  label: Text(_translating ? '正在翻译…' : '补全缺失释义'),
                ),
              OutlinedButton.icon(
                onPressed: _openHistory,
                icon: const Icon(Icons.history_rounded, size: 18),
                label: Text(
                  history.isEmpty ? '浏览历史' : '浏览历史 · ${history.length}',
                ),
              ),
            ],
          ),
          if (_error != null) ...[
            const SizedBox(height: 12),
            InfoBanner(
              text: _error!,
              tone: BannerTone.error,
              icon: Icons.error_outline_rounded,
            ),
          ],
          if (_translating) ...[
            const SizedBox(height: 10),
            Text(
              '正在通过 B 站免费翻译补全缺失释义，词条较多时需要一点时间。',
              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: scheme.onSurfaceVariant,
                  ),
            ),
          ],
        ],
      ),
    );
  }
}

class _WordRow extends StatelessWidget {
  const _WordRow({
    required this.entry,
    required this.showMeaning,
    required this.onTap,
  });

  final WordEntry entry;
  final bool showMeaning;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final meaning = (entry.meaningWord ?? entry.meaning)?.trim();
    return PressableCard(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
      borderRadius: BorderRadius.circular(10),
      onTap: onTap,
      child: Row(
        children: [
          Container(
            width: 32,
            height: 32,
            alignment: Alignment.center,
            decoration: BoxDecoration(
              color: scheme.primaryContainer,
              borderRadius: BorderRadius.circular(8),
            ),
            child: Text(
              '${entry.position + 1}',
              style: Theme.of(context).textTheme.labelSmall?.copyWith(
                    color: scheme.onPrimaryContainer,
                    fontWeight: FontWeight.w700,
                  ),
            ),
          ),
          const SizedBox(width: 10),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  entry.word,
                  style: Theme.of(context).textTheme.titleSmall?.copyWith(
                        fontWeight: FontWeight.w600,
                      ),
                ),
                if (showMeaning) ...[
                  const SizedBox(height: 1),
                  Text(
                    meaning == null || meaning.isEmpty ? '暂无释义' : meaning,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: Theme.of(context).textTheme.bodySmall?.copyWith(
                          color: meaning == null || meaning.isEmpty
                              ? scheme.onSurfaceVariant.withValues(alpha: 0.6)
                              : scheme.onSurfaceVariant,
                        ),
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(width: 4),
          Icon(Icons.chevron_right_rounded, size: 18, color: scheme.onSurfaceVariant),
        ],
      ),
    );
  }
}

class _HistoryDialog extends StatelessWidget {
  const _HistoryDialog({
    required this.type,
    required this.fileName,
    required this.deckTitle,
    required this.onOpen,
  });

  final String type;
  final String fileName;
  final String deckTitle;
  final ValueChanged<int> onOpen;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Consumer<ProgressController>(
      builder: (context, progress, _) {
        final history = progress.historyFor(type, fileName);
        return AlertDialog(
          title: Row(
            children: [
              Icon(Icons.history_rounded, size: 20, color: scheme.primary),
              const SizedBox(width: 8),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    const Text('浏览历史'),
                    Text(
                      deckTitle,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: Theme.of(context).textTheme.bodySmall?.copyWith(
                            color: scheme.onSurfaceVariant,
                          ),
                    ),
                  ],
                ),
              ),
            ],
          ),
          content: SizedBox(
            width: 420,
            height: 330,
            child: history.isEmpty
                ? Center(
                    child: Text(
                      '还没有浏览记录。打开过的单词会记录在这里。',
                      textAlign: TextAlign.center,
                      style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                            color: scheme.onSurfaceVariant,
                          ),
                    ),
                  )
                : ListView.separated(
                    itemCount: history.length,
                    separatorBuilder: (context, index) =>
                        const SizedBox(height: 6),
                    itemBuilder: (context, index) {
                      final entry = history[index];
                      return InkWell(
                        onTap: () {
                          Navigator.of(context).pop();
                          onOpen(entry.wordIndex);
                        },
                        borderRadius: BorderRadius.circular(10),
                        child: Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 10,
                            vertical: 8,
                          ),
                          decoration: BoxDecoration(
                            color: scheme.surfaceContainerLow,
                            borderRadius: BorderRadius.circular(10),
                            border: Border.all(
                              color: scheme.outlineVariant,
                              width: 0.5,
                            ),
                          ),
                          child: Row(
                            children: [
                              Container(
                                width: 26,
                                height: 26,
                                alignment: Alignment.center,
                                decoration: BoxDecoration(
                                  color: scheme.primaryContainer,
                                  borderRadius: BorderRadius.circular(7),
                                ),
                                child: Text(
                                  '${entry.wordIndex + 1}',
                                  style: Theme.of(context)
                                      .textTheme
                                      .labelSmall
                                      ?.copyWith(
                                        color: scheme.onPrimaryContainer,
                                        fontWeight: FontWeight.w700,
                                      ),
                                ),
                              ),
                              const SizedBox(width: 10),
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(
                                      entry.word.isEmpty
                                          ? '第 ${entry.wordIndex + 1} 个词条'
                                          : entry.word,
                                      maxLines: 1,
                                      overflow: TextOverflow.ellipsis,
                                      style: Theme.of(context)
                                          .textTheme
                                          .titleSmall,
                                    ),
                                    if (entry.visitedAt > 0)
                                      Text(
                                        formatVisitedAt(entry.visitedAt),
                                        style: Theme.of(context)
                                            .textTheme
                                            .labelSmall
                                            ?.copyWith(
                                              color: scheme.onSurfaceVariant,
                                            ),
                                      ),
                                  ],
                                ),
                              ),
                              IconButton(
                                tooltip: '移除记录',
                                onPressed: () {
                                  progress.removeHistoryEntry(
                                    type,
                                    fileName,
                                    entry.wordIndex,
                                  );
                                },
                                icon: const Icon(Icons.close_rounded, size: 16),
                                visualDensity: VisualDensity.compact,
                              ),
                            ],
                          ),
                        ),
                      );
                    },
                  ),
          ),
          actions: [
            if (history.isNotEmpty)
              TextButton.icon(
                onPressed: () => progress.clearHistory(type, fileName),
                icon: const Icon(Icons.delete_sweep_outlined, size: 16),
                label: const Text('清空历史'),
              ),
            FilledButton.tonal(
              onPressed: () => Navigator.of(context).pop(),
              child: const Text('关闭'),
            ),
          ],
        );
      },
    );
  }
}