part of '../word_page.dart';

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
