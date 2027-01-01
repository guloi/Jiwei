part of '../word_page.dart';

mixin _WordAiSection on _WordSections {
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
    final display = streaming ? _explanationStreaming! : word.aiExplanation;
    final diagram = streaming ? null : DiagramSpec.parse(word.aiDiagram);
    final hasContent =
        (display != null && display.trim().isNotEmpty) || diagram != null;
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
              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: scheme.onSurfaceVariant,
                  ),
            )
          else ...[
            Text(
              '解释来源',
              style: Theme.of(context).textTheme.labelMedium?.copyWith(
                    color: scheme.onSurfaceVariant,
                  ),
            ),
            const SizedBox(height: 6),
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
            const SizedBox(height: 10),
            if (isBilibili) ...[
              const InfoBanner(
                text: 'B 站 Index-Translate 免费模型只生成纯文本解释，不生成函数图；'
                    '如需函数图请切换到「自己的 API」。',
                icon: Icons.translate_rounded,
              ),
              const SizedBox(height: 8),
              Align(
                alignment: Alignment.centerLeft,
                child: TextButton.icon(
                  onPressed: () => _openPromptEditor(PromptKind.explain),
                  icon: const Icon(Icons.edit_note_rounded, size: 16),
                  label: Text(promptActive ? '解释提示词 · 已启用' : '解释提示词'),
                  style: TextButton.styleFrom(
                    visualDensity: VisualDensity.compact,
                    padding: const EdgeInsets.symmetric(
                      horizontal: 10,
                      vertical: 4,
                    ),
                  ),
                ),
              ),
            ] else ...[
              Text(
                '解释风格',
                style: Theme.of(context).textTheme.labelMedium?.copyWith(
                      color: scheme.onSurfaceVariant,
                    ),
              ),
              const SizedBox(height: 6),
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
                const SizedBox(height: 8),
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
              const SizedBox(height: 10),
              Text(
                '回答方式',
                style: Theme.of(context).textTheme.labelMedium?.copyWith(
                      color: scheme.onSurfaceVariant,
                    ),
              ),
              const SizedBox(height: 6),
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
                  const SizedBox(height: 10),
                  const InfoBanner(
                    text: '还没有配置完整的 AI Base URL、模型和 API Key，请到设置里填写。',
                    icon: Icons.key_rounded,
                    tone: BannerTone.tertiary,
                  ),
                ] else if (!customReady) ...[
                  const SizedBox(height: 10),
                  const InfoBanner(
                    text: '「自定义」解释风格需要先填写自定义要求。',
                    icon: Icons.edit_note_rounded,
                    tone: BannerTone.tertiary,
                  ),
                ],
              ] else ...[
                const SizedBox(height: 10),
                const InfoBanner(
                  text: '会先生成一份解释提示词并复制到剪贴板，再尝试打开 DeepSeek。'
                      '在客户端里粘贴后发送即可。',
                  icon: Icons.open_in_new_rounded,
                ),
                const SizedBox(height: 8),
                Align(
                  alignment: Alignment.centerLeft,
                  child: FilledButton.tonalIcon(
                    onPressed: _openDeepSeek,
                    icon: const Icon(Icons.copy_rounded, size: 16),
                    label: const Text('复制提示词并打开 DeepSeek'),
                    style: FilledButton.styleFrom(
                      visualDensity: VisualDensity.compact,
                      padding: const EdgeInsets.symmetric(
                        horizontal: 14,
                        vertical: 6,
                      ),
                    ),
                  ),
                ),
              ],
            ],
            if (generationVisible) ...[
              const SizedBox(height: 10),
              Align(
                alignment: Alignment.centerLeft,
                child: FilledButton.icon(
                  onPressed:
                      _explaining || !generationEnabled ? null : _explain,
                  icon: _explaining
                      ? const SizedBox(
                          width: 14,
                          height: 14,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        )
                      : const Icon(Icons.auto_awesome_rounded, size: 16),
                  label: Text(
                    _explaining
                        ? '正在生成…'
                        : (isBilibili ? '用 B 站生成解释' : '生成 AI 解释'),
                  ),
                  style: FilledButton.styleFrom(
                    visualDensity: VisualDensity.compact,
                    padding: const EdgeInsets.symmetric(
                      horizontal: 14,
                      vertical: 6,
                    ),
                  ),
                ),
              ),
            ],
            const SizedBox(height: 12),
            if (hasContent) ...[
              if (display != null && display.trim().isNotEmpty)
                AppMarkdown(
                  markdown: display,
                  style: Theme.of(context).textTheme.bodyMedium,
                ),
              if (diagram != null) ...[
                if (display != null && display.trim().isNotEmpty)
                  const SizedBox(height: 10),
                FunctionDiagram(spec: diagram),
              ],
              if (_explaining && streaming)
                const Padding(
                  padding: EdgeInsets.only(top: 8),
                  child: _InlineLoading(label: '正在生成解释…'),
                ),
            ] else if (_explaining)
              const _InlineLoading(label: '正在生成解释…')
            else
              Text(
                '还没有 AI 解释。选择来源和风格后生成。',
                style: Theme.of(context).textTheme.bodySmall?.copyWith(
                      color: scheme.onSurfaceVariant,
                    ),
              ),
            if (_explaining && !streaming && hasContent)
              const Padding(
                padding: EdgeInsets.only(top: 8),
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
          visualDensity: VisualDensity.compact,
          materialTapTargetSize: MaterialTapTargetSize.shrinkWrap,
          avatar: SizedBox(
            width: 12,
            height: 12,
            child: CircularProgressIndicator(strokeWidth: 2),
          ),
          label: Text('余额查询中…'),
          labelStyle: TextStyle(fontSize: 11),
        );
      case AiBalanceStatus.available:
        return ActionChip(
          visualDensity: VisualDensity.compact,
          materialTapTargetSize: MaterialTapTargetSize.shrinkWrap,
          onPressed: refresh,
          label: Text(
            '余额 ${balance.display ?? '—'}',
            style: const TextStyle(fontSize: 11),
          ),
        );
      case AiBalanceStatus.unsupported:
        return const Chip(
          visualDensity: VisualDensity.compact,
          materialTapTargetSize: MaterialTapTargetSize.shrinkWrap,
          label: Text('余额不可用'),
          labelStyle: TextStyle(fontSize: 11),
        );
      case AiBalanceStatus.error:
        return ActionChip(
          visualDensity: VisualDensity.compact,
          materialTapTargetSize: MaterialTapTargetSize.shrinkWrap,
          onPressed: refresh,
          backgroundColor: scheme.errorContainer,
          labelStyle: TextStyle(
            color: scheme.onErrorContainer,
            fontSize: 11,
          ),
          label: const Text('余额重试'),
        );
    }
  }
}