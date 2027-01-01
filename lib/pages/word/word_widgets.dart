part of '../word_page.dart';

class _InlineLoading extends StatelessWidget {
  const _InlineLoading({required this.label});
  final String label;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        const SizedBox(
          width: 14,
          height: 14,
          child: CircularProgressIndicator(strokeWidth: 2),
        ),
        const SizedBox(width: 8),
        Text(
          label,
          style: Theme.of(context).textTheme.bodySmall?.copyWith(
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
          Row(
            crossAxisAlignment: CrossAxisAlignment.center,
            children: [
              Expanded(
                child: Wrap(
                  crossAxisAlignment: WrapCrossAlignment.center,
                  spacing: 8,
                  runSpacing: 6,
                  children: [
                    Text(
                      word,
                      style: textTheme.headlineSmall?.copyWith(
                        fontWeight: FontWeight.w700,
                        height: 1.1,
                      ),
                    ),
                    if (meaningText != null && meaningText.isNotEmpty)
                      Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 8,
                          vertical: 3,
                        ),
                        decoration: BoxDecoration(
                          color: scheme.tertiaryContainer,
                          borderRadius: BorderRadius.circular(6),
                        ),
                        child: Text(
                          meaningText,
                          style: textTheme.labelMedium?.copyWith(
                            color: scheme.onTertiaryContainer,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      )
                    else if (meaningWordLoading)
                      Container(
                        width: 34,
                        height: 22,
                        alignment: Alignment.center,
                        decoration: BoxDecoration(
                          color: scheme.tertiaryContainer,
                          borderRadius: BorderRadius.circular(6),
                        ),
                        child: const SizedBox(
                          width: 12,
                          height: 12,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        ),
                      ),
                  ],
                ),
              ),
              IconButton(
                tooltip: '重新翻译单词短释义',
                onPressed: meaningWordLoading ? null : onRetranslate,
                visualDensity: VisualDensity.compact,
                icon: meaningWordLoading
                    ? const SizedBox(
                        width: 14,
                        height: 14,
                        child: CircularProgressIndicator(strokeWidth: 2),
                      )
                    : Icon(
                        Icons.refresh_rounded,
                        size: 18,
                        color: scheme.onSurfaceVariant,
                      ),
              ),
            ],
          ),
          if (phonetic != null && phonetic!.trim().isNotEmpty) ...[
            const SizedBox(height: 3),
            Text(
              phonetic!,
              style: textTheme.bodySmall?.copyWith(
                color: scheme.onSurfaceVariant,
              ),
            ),
          ],
          const SizedBox(height: 12),
          Wrap(
            spacing: 6,
            runSpacing: 6,
            children: [
              FilledButton.tonalIcon(
                onPressed: speaking ? null : onSpeak,
                icon: speaking
                    ? const SizedBox(
                        width: 13,
                        height: 13,
                        child: CircularProgressIndicator(strokeWidth: 2),
                      )
                    : const Icon(Icons.volume_up_rounded, size: 15),
                label: Text(speaking ? '正在朗读…' : '朗读'),
                style: FilledButton.styleFrom(
                  visualDensity: VisualDensity.compact,
                  padding: const EdgeInsets.symmetric(
                    horizontal: 12,
                    vertical: 6,
                  ),
                  textStyle: const TextStyle(fontSize: 12),
                ),
              ),
              OutlinedButton.icon(
                onPressed: onStartDictation,
                icon: const Icon(Icons.keyboard_rounded, size: 15),
                label: const Text('默写'),
                style: OutlinedButton.styleFrom(
                  visualDensity: VisualDensity.compact,
                  padding: const EdgeInsets.symmetric(
                    horizontal: 12,
                    vertical: 6,
                  ),
                  textStyle: const TextStyle(fontSize: 12),
                ),
              ),
              OutlinedButton.icon(
                onPressed: onOpenGrammar,
                icon: const Icon(Icons.article_outlined, size: 15),
                label: const Text('语法笔记'),
                style: OutlinedButton.styleFrom(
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
        ],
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
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: scheme.primaryContainer,
        borderRadius: BorderRadius.circular(12),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text(
            '默写',
            style: Theme.of(context).textTheme.titleMedium?.copyWith(
                  color: scheme.onPrimaryContainer,
                  fontWeight: FontWeight.w700,
                ),
          ),
          const SizedBox(height: 3),
          Text(
            '看下方释义，写出对应的英语单词。',
            style: Theme.of(context).textTheme.bodySmall?.copyWith(
                  color: scheme.onPrimaryContainer.withValues(alpha: 0.78),
                ),
          ),
          const SizedBox(height: 10),
          TextField(
            controller: controller,
            autofocus: true,
            textInputAction: TextInputAction.done,
            onSubmitted: (_) => onCheck(),
            decoration: const InputDecoration(
              isDense: true,
              labelText: '输入单词',
              prefixIcon: Icon(Icons.keyboard_rounded),
            ),
          ),
          const SizedBox(height: 10),
          Wrap(
            spacing: 6,
            runSpacing: 6,
            children: [
              FilledButton.tonal(
                onPressed: onCheck,
                style: FilledButton.styleFrom(
                  visualDensity: VisualDensity.compact,
                  padding: const EdgeInsets.symmetric(
                    horizontal: 12,
                    vertical: 6,
                  ),
                  textStyle: const TextStyle(fontSize: 12),
                ),
                child: const Text('核对'),
              ),
              TextButton(
                onPressed: onReveal,
                style: TextButton.styleFrom(
                  visualDensity: VisualDensity.compact,
                  padding: const EdgeInsets.symmetric(
                    horizontal: 10,
                    vertical: 6,
                  ),
                  textStyle: const TextStyle(fontSize: 12),
                ),
                child: const Text('显示答案'),
              ),
              TextButton(
                onPressed: onExit,
                style: TextButton.styleFrom(
                  visualDensity: VisualDensity.compact,
                  padding: const EdgeInsets.symmetric(
                    horizontal: 10,
                    vertical: 6,
                  ),
                  textStyle: const TextStyle(fontSize: 12),
                ),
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
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: background,
        borderRadius: BorderRadius.circular(10),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            title,
            style: Theme.of(context).textTheme.titleSmall?.copyWith(
                  color: foreground,
                  fontWeight: FontWeight.w600,
                ),
          ),
          const SizedBox(height: 4),
          if (result == 2) ...[
            Text(
              '你的答案：$input',
              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: foreground,
                  ),
            ),
            const SizedBox(height: 1),
            Text(
              '正确答案：$answer',
              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: foreground,
                  ),
            ),
          ] else if (result == 0)
            Text(
              '正确答案：$answer',
              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: foreground,
                  ),
            )
          else
            Text(
              '拼写正确。',
              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: foreground,
                  ),
            ),
          const SizedBox(height: 6),
          Wrap(
            spacing: 4,
            children: [
              TextButton(
                onPressed: onRetry,
                style: TextButton.styleFrom(
                  visualDensity: VisualDensity.compact,
                  padding: const EdgeInsets.symmetric(
                    horizontal: 8,
                    vertical: 4,
                  ),
                  textStyle: const TextStyle(fontSize: 12),
                ),
                child: const Text('再默写一次'),
              ),
              TextButton(
                onPressed: onExit,
                style: TextButton.styleFrom(
                  visualDensity: VisualDensity.compact,
                  padding: const EdgeInsets.symmetric(
                    horizontal: 8,
                    vertical: 4,
                  ),
                  textStyle: const TextStyle(fontSize: 12),
                ),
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
          padding: const EdgeInsets.fromLTRB(12, 6, 12, 6),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(
                '${wordIndex + 1} / $totalWords',
                style: Theme.of(context).textTheme.labelSmall?.copyWith(
                      color: scheme.onSurfaceVariant,
                    ),
              ),
              const SizedBox(height: 4),
              Row(
                children: [
                  Expanded(
                    child: FilledButton.tonalIcon(
                      onPressed: onPrevious,
                      icon: const Icon(Icons.chevron_left_rounded, size: 18),
                      label: const Text('上一个'),
                      style: FilledButton.styleFrom(
                        visualDensity: VisualDensity.compact,
                        padding: const EdgeInsets.symmetric(
                          horizontal: 8,
                          vertical: 6,
                        ),
                        textStyle: const TextStyle(fontSize: 12),
                      ),
                    ),
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: FilledButton.tonalIcon(
                      onPressed: onNext,
                      icon: const Icon(Icons.chevron_right_rounded, size: 18),
                      iconAlignment: IconAlignment.end,
                      label: const Text('下一个'),
                      style: FilledButton.styleFrom(
                        visualDensity: VisualDensity.compact,
                        padding: const EdgeInsets.symmetric(
                          horizontal: 8,
                          vertical: 6,
                        ),
                        textStyle: const TextStyle(fontSize: 12),
                      ),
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