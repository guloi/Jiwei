import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../app_routes.dart';
import '../data/models.dart';
import '../state/library_controller.dart';
import '../ui/widgets.dart';

class SubjectPage extends StatelessWidget {
  const SubjectPage({super.key, required this.type});

  final String type;

  @override
  Widget build(BuildContext context) {
    final library = context.watch<LibraryController>();
    Subject? subject;
    for (final item in library.subjects ?? const <Subject>[]) {
      if (item.type == type) {
        subject = item;
        break;
      }
    }
    return Scaffold(
      appBar: AppBar(
        titleSpacing: 0,
        title: Text(subject?.displayName ?? subjectDisplayName(type)),
      ),
      body: library.loading
          ? const LoadingPane()
          : subject == null
              ? EmptyStateView(
                  icon: Icons.auto_stories_rounded,
                  title: '找不到这个科目',
                  description: '它可能已经被移除。返回首页看看其他词库。',
                  actionText: '返回首页',
                  onAction: () => Navigator.of(context).maybePop(),
                )
              : _DeckList(subject: subject),
    );
  }
}

class _DeckList extends StatelessWidget {
  const _DeckList({required this.subject});

  final Subject subject;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return LayoutBuilder(
      builder: (context, constraints) {
        final horizontal = constraints.maxWidth > 1080
            ? (constraints.maxWidth - 1040) / 2
            : 16.0;
        return ListView(
          padding: EdgeInsets.fromLTRB(horizontal, 8, horizontal, 32),
          children: [
            Row(
              children: [
                Container(
                  width: 50,
                  height: 50,
                  decoration: BoxDecoration(
                    color: scheme.primaryContainer,
                    borderRadius: BorderRadius.circular(12),
                  ),
                  alignment: Alignment.center,
                  child: Text(
                    subject.displayName.isEmpty
                        ? '英'
                        : subject.displayName.substring(0, 1),
                    style: Theme.of(context).textTheme.titleLarge?.copyWith(
                          color: scheme.onPrimaryContainer,
                          fontWeight: FontWeight.w700,
                        ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        subject.displayName,
                        style: Theme.of(context).textTheme.titleLarge?.copyWith(
                              fontWeight: FontWeight.w600,
                            ),
                      ),
                      const SizedBox(height: 2),
                      Text(
                        '${subject.decks.length} 个词集 · ${subject.wordCount} 个词条',
                        style: Theme.of(context).textTheme.bodySmall?.copyWith(
                              color: scheme.onSurfaceVariant,
                            ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
            const SizedBox(height: 16),
            for (final deck in subject.decks) ...[
              _DeckCard(deck: deck),
              const SizedBox(height: 8),
            ],
            if (subject.decks.isEmpty)
              EmptyStateView(
                icon: Icons.library_books_rounded,
                title: '这个科目还没有词集',
                description: '返回首页，导入一份英语 JSON。',
                actionText: '返回首页',
                onAction: () => Navigator.of(context).pop(),
              ),
          ],
        );
      },
    );
  }
}

class _DeckCard extends StatelessWidget {
  const _DeckCard({required this.deck});

  final Deck deck;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final preview = deck.firstWords.join(' · ');
    return PressableCard(
      padding: const EdgeInsets.all(12),
      borderRadius: BorderRadius.circular(12),
      onTap: () {
        Navigator.of(context).pushNamed(
          AppRoutes.deck,
          arguments: DeckRouteArguments(deck.type, deck.fileName),
        );
      },
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  deck.displayName,
                  maxLines: 2,
                  overflow: TextOverflow.ellipsis,
                  style: Theme.of(context).textTheme.titleMedium?.copyWith(
                        fontWeight: FontWeight.w600,
                      ),
                ),
                if (deck.description != null &&
                    deck.description!.trim().isNotEmpty) ...[
                  const SizedBox(height: 4),
                  Text(
                    deck.description!,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: Theme.of(context).textTheme.bodySmall?.copyWith(
                          color: scheme.onSurfaceVariant,
                        ),
                  ),
                ],
                const SizedBox(height: 8),
                Wrap(
                  spacing: 6,
                  runSpacing: 6,
                  children: [
                    AppTag(
                      text: '${deck.wordCount} 个词条',
                      icon: Icons.format_list_numbered_rounded,
                    ),
                    if (deck.missingMeanings > 0)
                      AppTag(
                        text: '${deck.missingMeanings} 个待翻译',
                        icon: Icons.translate_rounded,
                        background: scheme.tertiaryContainer,
                        foreground: scheme.onTertiaryContainer,
                      ),
                  ],
                ),
                if (preview.isNotEmpty) ...[
                  const SizedBox(height: 8),
                  Text(
                    preview,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: Theme.of(context).textTheme.bodySmall?.copyWith(
                          color: scheme.onSurfaceVariant,
                        ),
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(width: 8),
          Padding(
            padding: const EdgeInsets.only(top: 2),
            child: Icon(
              Icons.chevron_right_rounded,
              size: 20,
              color: scheme.onSurfaceVariant,
            ),
          ),
        ],
      ),
    );
  }
}