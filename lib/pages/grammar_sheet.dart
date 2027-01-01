import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../data/models.dart';
import '../state/library_controller.dart';
import '../state/settings_controller.dart';
import '../ui/markdown.dart';
import '../ui/prompt_editor.dart';
import '../ui/widgets.dart';
import '../util/errors.dart';

class GrammarNoteSheet extends StatefulWidget {
  const GrammarNoteSheet({
    super.key,
    required this.type,
    required this.fileName,
    required this.word,
    required this.onSaved,
  });

  final String type;
  final String fileName;
  final WordEntry word;
  final ValueChanged<String> onSaved;

  @override
  State<GrammarNoteSheet> createState() => _GrammarNoteSheetState();
}

class _GrammarNoteSheetState extends State<GrammarNoteSheet> {
  late String _text = widget.word.grammarNote ?? '';
  String? _streaming;
  String? _error;
  bool _generating = false;

  Future<void> _generate() async {
    if (_generating) return;
    final settings = context.read<SettingsController>().settings;
    final library = context.read<LibraryController>();
    setState(() {
      _generating = true;
      _streaming = '';
      _error = null;
    });
    final buffer = StringBuffer();
    try {
      final text = await library.translator.generateGrammarNote(
        widget.word.word,
        widget.word.meaning,
        widget.word.note,
        settings.translator,
        onDelta: (delta) {
          buffer.write(delta);
          if (!mounted) return;
          setState(() => _streaming = buffer.toString());
        },
      );
      if (!mounted) return;
      final saved = await library.setGrammarNote(
        widget.type,
        widget.fileName,
        widget.word.position,
        text,
      );
      if (!mounted) return;
      if (saved) {
        setState(() => _text = text);
        widget.onSaved(text);
      } else {
        setState(() => _error = '语法笔记写入 SQLite 失败');
      }
    } catch (error) {
      if (mounted) setState(() => _error = readableMessage(error));
    } finally {
      if (mounted) {
        setState(() {
          _generating = false;
          _streaming = null;
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final settings = context.watch<SettingsController>().settings;
    final displayText = (_streaming?.isNotEmpty ?? false) ? _streaming! : _text;
    final promptActive = settings.translator.useGrammarPrompt &&
        settings.translator.grammarPrompt.trim().isNotEmpty;
    return SizedBox(
      height: MediaQuery.sizeOf(context).height * 0.9,
      child: Material(
        color: scheme.surface,
        borderRadius: const BorderRadius.vertical(top: Radius.circular(18)),
        clipBehavior: Clip.antiAlias,
        child: SafeArea(
          top: false,
          child: Column(
            children: [
              const SizedBox(height: 8),
              Container(
                width: 40,
                height: 4,
                decoration: BoxDecoration(
                  color: scheme.outlineVariant,
                  borderRadius: BorderRadius.circular(99),
                ),
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(8, 6, 12, 6),
                child: Row(
                  children: [
                    IconButton(
                      tooltip: '关闭',
                      onPressed: () => Navigator.of(context).pop(),
                      icon: const Icon(Icons.keyboard_arrow_down_rounded),
                      visualDensity: VisualDensity.compact,
                    ),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            '语法笔记',
                            style: Theme.of(context).textTheme.titleMedium?.copyWith(
                                  fontWeight: FontWeight.w600,
                                ),
                          ),
                          Text(
                            widget.word.word,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: Theme.of(context)
                                .textTheme
                                .bodySmall
                                ?.copyWith(color: scheme.onSurfaceVariant),
                          ),
                        ],
                      ),
                    ),
                    TextButton.icon(
                      onPressed: () {
                        showDialog<void>(
                          context: context,
                          builder: (_) => const TranslatorPromptDialog(
                            kind: PromptKind.grammar,
                          ),
                        );
                      },
                      icon: const Icon(Icons.edit_note_rounded, size: 16),
                      label: Text(promptActive ? '提示词 · 已启用' : '提示词'),
                    ),
                  ],
                ),
              ),
              Divider(
                height: 0.5,
                thickness: 0.5,
                color: scheme.outlineVariant,
              ),
              Expanded(
                child: SingleChildScrollView(
                  padding: const EdgeInsets.fromLTRB(16, 14, 16, 20),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      if (displayText.trim().isNotEmpty)
                        AppMarkdown(
                          markdown: displayText,
                          style: Theme.of(context).textTheme.bodyMedium,
                        )
                      else if (!_generating)
                        Text(
                          '还没有语法笔记。点击下方按钮，用 B 站翻译模型生成'
                          '词性、常见搭配、句型和易错点说明。',
                          style: Theme.of(context)
                              .textTheme
                              .bodySmall
                              ?.copyWith(color: scheme.onSurfaceVariant),
                        )
                      else
                        Row(
                          children: [
                            const SizedBox(
                              width: 16,
                              height: 16,
                              child: CircularProgressIndicator(strokeWidth: 2),
                            ),
                            const SizedBox(width: 8),
                            Text(
                              '正在生成语法笔记…',
                              style: Theme.of(context)
                                  .textTheme
                                  .bodySmall
                                  ?.copyWith(color: scheme.onSurfaceVariant),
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
                    ],
                  ),
                ),
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 6, 16, 12),
                child: SizedBox(
                  width: double.infinity,
                  child: FilledButton.icon(
                    onPressed: _generating ? null : _generate,
                    icon: _generating
                        ? const SizedBox(
                            width: 14,
                            height: 14,
                            child: CircularProgressIndicator(strokeWidth: 2),
                          )
                        : const Icon(Icons.auto_awesome_rounded, size: 18),
                    label: Text(
                      _generating
                          ? '正在生成…'
                          : (_text.trim().isEmpty ? 'AI 生成语法笔记' : '重新生成语法笔记'),
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}