import 'package:file_selector/file_selector.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../app_routes.dart';
import '../data/models.dart';
import '../services/app_services.dart';
import '../state/library_controller.dart';
import '../ui/widgets.dart';
import '../util/errors.dart';

class HomePage extends StatefulWidget {
  const HomePage({super.key, required this.onOpenSettings});

  final VoidCallback onOpenSettings;

  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  bool _importing = false;

  @override
  Widget build(BuildContext context) {
    final library = context.watch<LibraryController>();
    final subjects = library.subjects;
    return Scaffold(
      appBar: AppBar(
        titleSpacing: 20,
        title: const Text('Jiwei'),
        actions: [
          IconButton(
            tooltip: '设置',
            onPressed: widget.onOpenSettings,
            icon: const Icon(Icons.tune_rounded),
          ),
          const SizedBox(width: 8),
        ],
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _importing ? null : _openImportDialog,
        backgroundColor: Theme.of(context).colorScheme.primaryContainer,
        foregroundColor: Theme.of(context).colorScheme.onPrimaryContainer,
        icon: _importing
            ? const SizedBox(
                width: 18,
                height: 18,
                child: CircularProgressIndicator(strokeWidth: 2),
              )
            : const Icon(Icons.add_rounded),
        label: Text(_importing ? '导入中…' : '导入 JSON'),
      ),
      body: subjects == null
          ? const LoadingPane(label: '正在读取 SQLite 词库…')
          : _HomeContent(
              subjects: subjects,
              onRefresh: context.read<LibraryController>().refresh,
            ),
    );
  }

  Future<void> _openImportDialog() async {
    if (_importing) return;
    final request = await showDialog<_ImportRequest>(
      context: context,
      builder: (_) => const _ImportDialog(),
    );
    if (request == null || !mounted) return;
    if (request.isFile) {
      await _pickAndImportFile();
    } else {
      await _runImport(
        () => context.read<AppServices>().library.importUrl(request.url),
        fromUrl: true,
      );
    }
  }

  Future<void> _pickAndImportFile() async {
    if (_importing) return;
    const group = XTypeGroup(
      label: 'JSON 或文本',
      extensions: ['json', 'txt'],
      mimeTypes: ['application/json', 'text/plain', 'application/octet-stream'],
    );
    XFile? file;
    try {
      file = await openFile(acceptedTypeGroups: const [group]);
    } catch (error) {
      _showMessage('选择文件失败：${readableMessage(error)}', error: true);
      return;
    }
    if (file == null || !mounted) return;
    final selected = file;
    final library = context.read<LibraryController>();
    await _runImport(
      () async {
        final text = await selected.readAsString();
        return library.importText(text, selected.name);
      },
      fromUrl: false,
    );
  }

  Future<void> _runImport(
    Future<Deck> Function() task, {
    required bool fromUrl,
  }) async {
    if (_importing) return;
    setState(() => _importing = true);
    try {
      final deck = await task();
      if (!mounted) return;
      _showMessage(
        fromUrl
            ? '已从 URL 导入：${deck.displayName}'
            : '已导入：${deck.displayName}',
      );
    } catch (error) {
      if (!mounted) return;
      _showMessage(
        '${fromUrl ? 'URL 导入失败' : '导入失败'}：${readableMessage(error)}',
        error: true,
      );
    } finally {
      if (mounted) setState(() => _importing = false);
    }
  }

  void _showMessage(String message, {bool error = false}) {
    final scheme = Theme.of(context).colorScheme;
    ScaffoldMessenger.of(context)
      ..hideCurrentSnackBar()
      ..showSnackBar(
        SnackBar(
          content: Text(message),
          backgroundColor: error ? scheme.error : null,
        ),
      );
  }
}

class _HomeContent extends StatelessWidget {
  const _HomeContent({required this.subjects, required this.onRefresh});

  final List<Subject> subjects;
  final Future<void> Function() onRefresh;

  @override
  Widget build(BuildContext context) {
    final totalDecks = subjects.fold<int>(
      0,
      (sum, subject) => sum + subject.decks.length,
    );
    final totalWords = subjects.fold<int>(
      0,
      (sum, subject) => sum + subject.wordCount,
    );
    return LayoutBuilder(
      builder: (context, constraints) {
        final horizontal = constraints.maxWidth > 1120
            ? (constraints.maxWidth - 1080) / 2
            : 20.0;
        return RefreshIndicator(
          onRefresh: onRefresh,
          child: ListView(
            physics: const AlwaysScrollableScrollPhysics(),
            padding: EdgeInsets.fromLTRB(horizontal, 8, horizontal, 120),
            children: [
              _HeroCard(deckCount: totalDecks, wordCount: totalWords),
              const SizedBox(height: 28),
              Row(
                children: [
                  Text(
                    '我的词库',
                    style: Theme.of(context).textTheme.titleMedium?.copyWith(
                          color: Theme.of(context).colorScheme.primary,
                          fontWeight: FontWeight.w700,
                        ),
                  ),
                  const Spacer(),
                  Text(
                    '$totalDecks 个词集',
                    style: Theme.of(context).textTheme.bodySmall?.copyWith(
                          color: Theme.of(context).colorScheme.onSurfaceVariant,
                        ),
                  ),
                ],
              ),
              const SizedBox(height: 12),
              if (subjects.isEmpty)
                const EmptyStateView(
                  icon: Icons.auto_stories_rounded,
                  title: '还没有英语词集',
                  description: '导入一份英语 JSON，或从链接获取。所有内容只保存在本机。',
                )
              else
                for (final subject in subjects) ...[
                  _SubjectCard(subject: subject),
                  const SizedBox(height: 14),
                ],
              const SizedBox(height: 18),
              const InfoBanner(
                text: '词库、设置、学习进度和书签都保存在本机 SQLite。'
                    '导入导出仍使用 JSON，方便备份与迁移。',
                icon: Icons.storage_rounded,
              ),
            ],
          ),
        );
      },
    );
  }
}

class _HeroCard extends StatelessWidget {
  const _HeroCard({required this.deckCount, required this.wordCount});

  final int deckCount;
  final int wordCount;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final textTheme = Theme.of(context).textTheme;
    return ClipRRect(
      borderRadius: BorderRadius.circular(34),
      child: Container(
        decoration: BoxDecoration(
          gradient: LinearGradient(
            colors: [
              scheme.primaryContainer,
              scheme.secondaryContainer,
              scheme.tertiaryContainer,
            ],
            begin: Alignment.topLeft,
            end: Alignment.bottomRight,
          ),
        ),
        child: Stack(
          children: [
            Positioned.fill(
              child: CustomPaint(
                painter: _HeroPatternPainter(
                  color: scheme.onSurface.withValues(alpha: 0.09),
                ),
              ),
            ),
            Padding(
              padding: const EdgeInsets.fromLTRB(26, 26, 26, 28),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Container(
                        width: 38,
                        height: 38,
                        decoration: BoxDecoration(
                          color: scheme.surface.withValues(alpha: 0.68),
                          borderRadius: BorderRadius.circular(14),
                        ),
                        child: Icon(
                          Icons.auto_awesome_rounded,
                          size: 20,
                          color: scheme.primary,
                        ),
                      ),
                      const SizedBox(width: 10),
                      Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 12,
                          vertical: 7,
                        ),
                        decoration: BoxDecoration(
                          color: scheme.surface.withValues(alpha: 0.55),
                          borderRadius: BorderRadius.circular(99),
                        ),
                        child: Text(
                          '本地优先 · 跨平台',
                          style: textTheme.labelSmall?.copyWith(
                            color: scheme.onSurfaceVariant,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 28),
                  Text(
                    '积微成著',
                    style: textTheme.displaySmall?.copyWith(
                      color: scheme.onSurface,
                      fontWeight: FontWeight.w800,
                      height: 1.05,
                    ),
                  ),
                  const SizedBox(height: 12),
                  Text(
                    '把每一个单词，慢慢积成自己的底气。',
                    style: textTheme.bodyLarge?.copyWith(
                      color: scheme.onSurfaceVariant,
                      height: 1.5,
                    ),
                  ),
                  const SizedBox(height: 28),
                  Wrap(
                    spacing: 12,
                    runSpacing: 12,
                    children: [
                      _HeroMetric(label: '词集', value: '$deckCount'),
                      _HeroMetric(label: '词条', value: '$wordCount'),
                    ],
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _HeroMetric extends StatelessWidget {
  const _HeroMetric({required this.label, required this.value});

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 13),
      decoration: BoxDecoration(
        color: scheme.surface.withValues(alpha: 0.72),
        borderRadius: BorderRadius.circular(22),
        border: Border.all(
          color: scheme.surface.withValues(alpha: 0.9),
        ),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisSize: MainAxisSize.min,
        children: [
          Text(
            value,
            style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                  fontWeight: FontWeight.w800,
                ),
          ),
          Text(
            label,
            style: Theme.of(context).textTheme.labelMedium?.copyWith(
                  color: scheme.onSurfaceVariant,
                ),
          ),
        ],
      ),
    );
  }
}

class _HeroPatternPainter extends CustomPainter {
  const _HeroPatternPainter({required this.color});
  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()..color = color;
    canvas.drawCircle(
      Offset(size.width * 0.86, size.height * 0.12),
      size.width * 0.23,
      paint,
    );
    canvas.drawCircle(
      Offset(size.width * 0.97, size.height * 0.66),
      size.width * 0.16,
      paint,
    );
    final path = Path()
      ..moveTo(size.width * 0.55, size.height)
      ..quadraticBezierTo(
        size.width * 0.60,
        size.height * 0.58,
        size.width * 0.86,
        size.height * 0.50,
      )
      ..quadraticBezierTo(
        size.width * 0.70,
        size.height * 0.80,
        size.width * 0.72,
        size.height,
      )
      ..close();
    canvas.drawPath(path, Paint()..color = color.withValues(alpha: 0.08));
  }

  @override
  bool shouldRepaint(covariant _HeroPatternPainter oldDelegate) {
    return oldDelegate.color != color;
  }
}

class _SubjectCard extends StatelessWidget {
  const _SubjectCard({required this.subject});

  final Subject subject;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final preview = subject.decks.take(3).toList();
    return PressableCard(
      onTap: () {
        Navigator.of(context).pushNamed(
          AppRoutes.subject,
          arguments: SubjectRouteArguments(subject.type),
        );
      },
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 56,
                height: 56,
                decoration: BoxDecoration(
                  color: scheme.primaryContainer,
                  borderRadius: BorderRadius.circular(20),
                ),
                alignment: Alignment.center,
                child: Text(
                  subject.displayName.isEmpty
                      ? '英'
                      : subject.displayName.substring(0, 1),
                  style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                        color: scheme.onPrimaryContainer,
                        fontWeight: FontWeight.w800,
                      ),
                ),
              ),
              const SizedBox(width: 16),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      subject.displayName,
                      style: Theme.of(context).textTheme.titleLarge,
                    ),
                    const SizedBox(height: 3),
                    Text(
                      '${subject.decks.length} 个词集 · ${subject.wordCount} 个词条',
                      style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                            color: scheme.onSurfaceVariant,
                          ),
                    ),
                  ],
                ),
              ),
              Icon(
                Icons.arrow_forward_rounded,
                color: scheme.onSurfaceVariant,
              ),
            ],
          ),
          if (preview.isNotEmpty) ...[
            const SizedBox(height: 18),
            Divider(color: scheme.outlineVariant.withValues(alpha: 0.55)),
            const SizedBox(height: 12),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [
                for (final deck in preview)
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 11,
                      vertical: 7,
                    ),
                    decoration: BoxDecoration(
                      color: scheme.surfaceContainerHighest.withValues(alpha: 0.6),
                      borderRadius: BorderRadius.circular(99),
                    ),
                    child: Text(
                      deck.displayName,
                      style: Theme.of(context).textTheme.labelSmall?.copyWith(
                            color: scheme.onSurfaceVariant,
                          ),
                    ),
                  ),
                if (subject.decks.length > preview.length)
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 11,
                      vertical: 7,
                    ),
                    child: Text(
                      '+${subject.decks.length - preview.length}',
                      style: Theme.of(context).textTheme.labelSmall?.copyWith(
                            color: scheme.onSurfaceVariant,
                          ),
                    ),
                  ),
              ],
            ),
          ],
        ],
      ),
    );
  }
}

class _ImportRequest {
  const _ImportRequest.file()
      : isFile = true,
        url = '';
  const _ImportRequest.url(this.url) : isFile = false;

  final bool isFile;
  final String url;
}

class _ImportDialog extends StatefulWidget {
  const _ImportDialog();

  @override
  State<_ImportDialog> createState() => _ImportDialogState();
}

class _ImportDialogState extends State<_ImportDialog> {
  final TextEditingController _urlController = TextEditingController();

  @override
  void dispose() {
    _urlController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return AlertDialog(
      title: const Text('导入 JSON'),
      content: SizedBox(
        width: 420,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            TextField(
              controller: _urlController,
              keyboardType: TextInputType.url,
              decoration: const InputDecoration(
                labelText: 'JSON 链接',
                hintText: 'https://...',
                prefixIcon: Icon(Icons.link_rounded),
              ),
            ),
            const SizedBox(height: 12),
            Text(
              '支持 http/https 链接，最大 20MB；也可以选择本机 JSON 文件。',
              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: scheme.onSurfaceVariant,
                  ),
            ),
            const SizedBox(height: 16),
            OutlinedButton.icon(
              onPressed: () {
                Navigator.of(context).pop(const _ImportRequest.file());
              },
              icon: const Icon(Icons.folder_open_rounded),
              label: const Text('从文件选择'),
            ),
          ],
        ),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(context).pop(),
          child: const Text('取消'),
        ),
        FilledButton.tonal(
          onPressed: () {
            final url = _urlController.text.trim();
            if (url.isEmpty) return;
            Navigator.of(context).pop(_ImportRequest.url(url));
          },
          child: const Text('从 URL 导入'),
        ),
      ],
    );
  }
}
