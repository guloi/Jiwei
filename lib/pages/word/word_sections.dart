part of '../word_page.dart';

mixin _WordSections on _WordUiActions {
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
            icon: const Icon(Icons.edit_note_rounded, size: 16),
            label: Text(promptActive ? '提示词 · 已启用' : '提示词'),
            style: TextButton.styleFrom(
              visualDensity: VisualDensity.compact,
              padding: const EdgeInsets.symmetric(
                horizontal: 8,
                vertical: 4,
              ),
              textStyle: const TextStyle(fontSize: 12),
            ),
          ),
          FilledButton.tonalIcon(
            onPressed: _meaningGenerating ? null : _generateMeaning,
            icon: _meaningGenerating
                ? const SizedBox(
                    width: 13,
                    height: 13,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Icon(Icons.auto_awesome_rounded, size: 15),
            label: Text(
              _meaningGenerating
                  ? '生成中…'
                  : (hasMeaning ? 'AI 重写' : 'AI 生成'),
            ),
            style: FilledButton.styleFrom(
              visualDensity: VisualDensity.compact,
              padding: const EdgeInsets.symmetric(
                horizontal: 12,
                vertical: 6,
              ),
              textStyle: const TextStyle(fontSize: 12),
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
              style: Theme.of(context).textTheme.bodyMedium,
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
                    style: Theme.of(context).textTheme.bodySmall?.copyWith(
                          color: scheme.onSurfaceVariant,
                        ),
                  ),
                ),
                FilledButton.tonal(
                  onPressed: _translating ? null : _translateMissing,
                  style: FilledButton.styleFrom(
                    visualDensity: VisualDensity.compact,
                    padding: const EdgeInsets.symmetric(
                      horizontal: 12,
                      vertical: 6,
                    ),
                    textStyle: const TextStyle(fontSize: 12),
                  ),
                  child: Text(_translating ? '翻译中…' : '翻译词义'),
                ),
              ],
            ),
          if (_meaningTranslation != null &&
              _meaningTranslation!.trim().isNotEmpty) ...[
            const SizedBox(height: 10),
            Container(
              padding: const EdgeInsets.all(10),
              decoration: BoxDecoration(
                color: scheme.tertiaryContainer,
                borderRadius: BorderRadius.circular(10),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    '中文翻译',
                    style: Theme.of(context).textTheme.labelSmall?.copyWith(
                          color: scheme.onTertiaryContainer
                              .withValues(alpha: 0.75),
                        ),
                  ),
                  const SizedBox(height: 3),
                  SelectableText(
                    _meaningTranslation!,
                    style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                          color: scheme.onTertiaryContainer,
                        ),
                  ),
                ],
              ),
            ),
          ],
          if (hasMeaning) ...[
            const SizedBox(height: 6),
            Align(
              alignment: Alignment.centerLeft,
              child: TextButton(
                onPressed: _translatingMeaning ? null : _translateMeaning,
                style: TextButton.styleFrom(
                  visualDensity: VisualDensity.compact,
                  padding: const EdgeInsets.symmetric(
                    horizontal: 8,
                    vertical: 4,
                  ),
                  textStyle: const TextStyle(fontSize: 12),
                ),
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
            icon: const Icon(Icons.edit_note_rounded, size: 16),
            label: Text(promptActive ? '提示词 · 已启用' : '提示词'),
            style: TextButton.styleFrom(
              visualDensity: VisualDensity.compact,
              padding: const EdgeInsets.symmetric(
                horizontal: 8,
                vertical: 4,
              ),
              textStyle: const TextStyle(fontSize: 12),
            ),
          ),
          FilledButton.tonalIcon(
            onPressed: _noteGenerating ? null : _generateNote,
            icon: _noteGenerating
                ? const SizedBox(
                    width: 13,
                    height: 13,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Icon(Icons.auto_awesome_rounded, size: 15),
            label: Text(
              _noteGenerating ? '生成中…' : (hasNote ? 'AI 重写' : 'AI 生成'),
            ),
            style: FilledButton.styleFrom(
              visualDensity: VisualDensity.compact,
              padding: const EdgeInsets.symmetric(
                horizontal: 12,
                vertical: 6,
              ),
              textStyle: const TextStyle(fontSize: 12),
            ),
          ),
        ],
      ),
      child: hasNote
          ? SelectableText(
              display,
              style: Theme.of(context).textTheme.bodyMedium,
            )
          : _noteGenerating
              ? const _InlineLoading(label: '正在生成笔记…')
              : Text(
                  '还没有笔记，点击右上角 AI 生成。',
                  style: Theme.of(context).textTheme.bodySmall?.copyWith(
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
        icon: const Icon(Icons.open_in_full_rounded, size: 15),
        label: const Text('打开'),
        style: OutlinedButton.styleFrom(
          visualDensity: VisualDensity.compact,
          padding: const EdgeInsets.symmetric(
            horizontal: 10,
            vertical: 6,
          ),
          textStyle: const TextStyle(fontSize: 12),
        ),
      ),
      child: preview.trim().isEmpty
          ? Text(
              '还没有语法笔记，进入语法笔记页可以用 AI 生成。',
              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: scheme.onSurfaceVariant,
                  ),
            )
          : Text(
              preview,
              style: Theme.of(context).textTheme.bodySmall,
            ),
    );
  }
}