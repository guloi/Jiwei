import 'dart:async';

import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../app_routes.dart';
import '../data/models.dart';
import '../state/bookmark_controller.dart';
import '../state/library_controller.dart';
import '../ui/widgets.dart';
import '../util/errors.dart';

class SearchPage extends StatefulWidget {
  const SearchPage({
    super.key,
    required this.type,
    required this.fileName,
    required this.initialBookmarkMode,
  });

  final String type;
  final String fileName;
  final bool initialBookmarkMode;

  @override
  State<SearchPage> createState() => _SearchPageState();
}

class _SearchPageState extends State<SearchPage> {
  final TextEditingController _queryController = TextEditingController();
  Timer? _debounce;
  late bool _bookmarkMode = widget.initialBookmarkMode;
  String _query = '';
  bool _loading = false;
  String? _error;
  List<SearchResult> _results = const [];
  int _requestId = 0;

  @override
  void dispose() {
    _debounce?.cancel();
    _queryController.dispose();
    super.dispose();
  }

  void _onQueryChanged(String value) {
    setState(() => _query = value);
    _debounce?.cancel();
    if (_bookmarkMode) return;
    _debounce = Timer(const Duration(milliseconds: 180), () {
      _search(value);
    });
  }

  void _onModeChanged(bool bookmarkMode) {
    if (_bookmarkMode == bookmarkMode) return;
    setState(() => _bookmarkMode = bookmarkMode);
    if (!bookmarkMode) {
      _search(_query);
    } else {
      _debounce?.cancel();
      setState(() {
        _loading = false;
        _error = null;
      });
    }
  }

  Future<void> _search(String value) async {
    final query = value.trim();
    final requestId = ++_requestId;
    if (query.isEmpty) {
      if (!mounted) return;
      setState(() {
        _loading = false;
        _error = null;
        _results = const [];
      });
      return;
    }
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final results = await context.read<LibraryController>().searchWords(
            widget.type,
            widget.fileName,
            query,
          );
      if (!mounted || requestId != _requestId) return;
      setState(() {
        _results = results;
        _loading = false;
      });
    } catch (error) {
      if (!mounted || requestId != _requestId) return;
      setState(() {
        _loading = false;
        _error = readableMessage(error);
      });
    }
  }

  void _openWord(int index) {
    Navigator.of(context).pushNamed(
      AppRoutes.word,
      arguments: WordRouteArguments(widget.type, widget.fileName, index),
    );
  }

  @override
  Widget build(BuildContext context) {
    final library = context.watch<LibraryController>();
    final bookmarks = context.watch<BookmarkController>();
    final deck = library.findDeck(widget.type, widget.fileName);
    final trimmed = _query.trim();
    final bookmarkResults = bookmarks
        .forDeck(widget.type, widget.fileName)
        .where(
          (entry) =>
              trimmed.isEmpty ||
              entry.word.toLowerCase().contains(trimmed.toLowerCase()),
        )
        .map(
          (entry) => SearchResult(
            position: entry.wordIndex,
            word: entry.word,
          ),
        )
        .toList();
    final visible = _bookmarkMode ? bookmarkResults : _results;

    return Scaffold(
      appBar: AppBar(
        titleSpacing: 0,
        title: Text(_bookmarkMode ? '书签' : '搜索单词'),
      ),
      body: library.loading
          ? const LoadingPane()
          : deck == null
              ? EmptyStateView(
                  icon: Icons.search_off_rounded,
                  title: '找不到这份词集',
                  description: '词集可能已经被删除。',
                  actionText: '返回',
                  onAction: () => Navigator.of(context).maybePop(),
                )
              : LayoutBuilder(
                  builder: (context, constraints) {
                    final horizontal = constraints.maxWidth > 980
                        ? (constraints.maxWidth - 920) / 2
                        : 16.0;
                    return Padding(
                      padding: EdgeInsets.symmetric(horizontal: horizontal),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          const SizedBox(height: 8),
                          SegmentedChoice<bool>(
                            selected: _bookmarkMode,
                            options: const [
                              (false, '搜索'),
                              (true, '书签'),
                            ],
                            onChanged: _onModeChanged,
                          ),
                          const SizedBox(height: 10),
                          TextField(
                            controller: _queryController,
                            onChanged: _onQueryChanged,
                            decoration: InputDecoration(
                              isDense: true,
                              labelText: _bookmarkMode ? '筛选书签' : '搜索当前词集',
                              prefixIcon: const Icon(Icons.search_rounded),
                              suffixIcon: _query.isEmpty
                                  ? null
                                  : IconButton(
                                      tooltip: '清除',
                                      onPressed: () {
                                        _queryController.clear();
                                        _onQueryChanged('');
                                      },
                                      icon: const Icon(Icons.close_rounded),
                                    ),
                            ),
                          ),
                          const SizedBox(height: 6),
                          Text(
                            '${deck.displayName} · ${deck.wordCount} 个词条',
                            style: Theme.of(context)
                                .textTheme
                                .bodySmall
                                ?.copyWith(
                                  color: Theme.of(context)
                                      .colorScheme
                                      .onSurfaceVariant,
                                ),
                          ),
                          const SizedBox(height: 10),
                          if (_error != null)
                            Padding(
                              padding: const EdgeInsets.only(bottom: 8),
                              child: InfoBanner(
                                text: _error!,
                                tone: BannerTone.error,
                                icon: Icons.error_outline_rounded,
                              ),
                            ),
                          Expanded(
                            child: _buildResults(
                              visible: visible,
                              bookmarks: bookmarks,
                              bookmarkResults: bookmarkResults,
                            ),
                          ),
                        ],
                      ),
                    );
                  },
                ),
    );
  }

  Widget _buildResults({
    required List<SearchResult> visible,
    required BookmarkController bookmarks,
    required List<SearchResult> bookmarkResults,
  }) {
    if (_loading && !_bookmarkMode) {
      return const LoadingPane();
    }
    if (_bookmarkMode && bookmarks.forDeck(widget.type, widget.fileName).isEmpty) {
      return const EmptyStateView(
        icon: Icons.bookmark_border_rounded,
        title: '还没有书签',
        description: '在单词页点右上角的书签按钮即可收藏。',
      );
    }
    if (!_bookmarkMode && _query.trim().isEmpty) {
      return const EmptyStateView(
        icon: Icons.search_rounded,
        title: '搜索当前词集',
        description: '输入字母即可匹配单词，点击结果打开对应单词。',
      );
    }
    if (visible.isEmpty) {
      return EmptyStateView(
        icon: _bookmarkMode
            ? Icons.bookmark_border_rounded
            : Icons.search_off_rounded,
        title: _bookmarkMode ? '没有匹配的书签' : '没有找到匹配的单词',
        description: '换个更短的关键词试试。',
      );
    }
    return ListView.separated(
      padding: const EdgeInsets.only(bottom: 24),
      itemCount: visible.length,
      separatorBuilder: (context, index) => const SizedBox(height: 6),
      itemBuilder: (context, index) {
        final result = visible[index];
        final bookmarked = bookmarks.isBookmarked(
          widget.type,
          widget.fileName,
          result.position,
        );
        final subtitle = (result.meaningWord ?? result.meaning)?.trim();
        return PressableCard(
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
          borderRadius: BorderRadius.circular(10),
          onTap: () => _openWord(result.position),
          child: Row(
            children: [
              Container(
                width: 32,
                height: 32,
                alignment: Alignment.center,
                decoration: BoxDecoration(
                  color: Theme.of(context).colorScheme.primaryContainer,
                  borderRadius: BorderRadius.circular(8),
                ),
                child: Text(
                  '${result.position + 1}',
                  style: Theme.of(context).textTheme.labelSmall?.copyWith(
                        color: Theme.of(context)
                            .colorScheme
                            .onPrimaryContainer,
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
                      result.word,
                      style: Theme.of(context).textTheme.titleSmall?.copyWith(
                            fontWeight: FontWeight.w600,
                          ),
                    ),
                    if (subtitle != null && subtitle.isNotEmpty) ...[
                      const SizedBox(height: 1),
                      Text(
                        subtitle,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                        style: Theme.of(context).textTheme.bodySmall?.copyWith(
                              color: Theme.of(context)
                                  .colorScheme
                                  .onSurfaceVariant,
                            ),
                      ),
                    ],
                  ],
                ),
              ),
              IconButton(
                tooltip: bookmarked ? '取消书签' : '添加书签',
                onPressed: () {
                  bookmarks.toggle(
                    widget.type,
                    widget.fileName,
                    result.position,
                    result.word,
                  );
                },
                icon: Icon(
                  bookmarked
                      ? Icons.bookmark_rounded
                      : Icons.bookmark_border_rounded,
                  size: 20,
                  color: bookmarked
                      ? Theme.of(context).colorScheme.primary
                      : Theme.of(context).colorScheme.onSurfaceVariant,
                ),
              ),
            ],
          ),
        );
      },
    );
  }
}