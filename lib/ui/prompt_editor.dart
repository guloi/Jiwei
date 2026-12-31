import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../data/models.dart';
import '../network/bilibili_translator.dart';
import '../state/settings_controller.dart';
import 'widgets.dart';

enum PromptKind { meaningWord, meaning, note, grammar, explain }

/// Quick editor for the per-word translator prompts. It writes to the same
/// settings row as the full settings page.
class TranslatorPromptDialog extends StatelessWidget {
  const TranslatorPromptDialog({super.key, required this.kind});

  final PromptKind kind;

  @override
  Widget build(BuildContext context) {
    final settings = context.watch<SettingsController>().settings;
    final translator = settings.translator;
    final values = promptValues(kind, translator);
    return AlertDialog(
      title: Text(promptTitle(kind)),
      content: SizedBox(
        width: 440,
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text(
                '模型',
                style: Theme.of(context).textTheme.labelLarge?.copyWith(
                      color: Theme.of(context).colorScheme.onSurfaceVariant,
                    ),
              ),
              const SizedBox(height: 8),
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: [
                  for (final model in BilibiliTranslator.availableModels)
                    ChoiceChip(
                      label: Text(model.label),
                      selected: translator.model == model.id,
                      onSelected: (_) {
                        context.read<SettingsController>().update(
                              (current) => current.copyWith(
                                translator:
                                    current.translator.copyWith(model: model.id),
                              ),
                            );
                      },
                    ),
                ],
              ),
              const SizedBox(height: 10),
              SettingsSwitchRow(
                title: '使用自定义提示词',
                description: '开启后，下方内容会以最高优先级发送给翻译模型',
                checked: values.useCustom,
                onChanged: (value) {
                  context.read<SettingsController>().update(
                        (current) => current.copyWith(
                          translator: setPromptUse(
                            kind,
                            current.translator,
                            value,
                          ),
                        ),
                      );
                },
              ),
              SyncedTextField(
                value: values.customPrompt,
                onChanged: (value) {
                  context.read<SettingsController>().update(
                        (current) => current.copyWith(
                          translator: setPromptText(
                            kind,
                            current.translator,
                            value,
                          ),
                        ),
                      );
                },
                label: values.label,
                helper: values.hint,
                minLines: 3,
                maxLines: 6,
              ),
            ],
          ),
        ),
      ),
      actions: [
        FilledButton.tonal(
          onPressed: () => Navigator.of(context).pop(),
          child: const Text('完成'),
        ),
      ],
    );
  }
}

String promptTitle(PromptKind kind) {
  return switch (kind) {
    PromptKind.meaningWord => '单词短释义提示词',
    PromptKind.meaning => '释义提示词',
    PromptKind.note => '笔记提示词',
    PromptKind.grammar => '语法笔记提示词',
    PromptKind.explain => 'AI 解释提示词（B 站模式）',
  };
}

({bool useCustom, String customPrompt, String label, String hint})
    promptValues(PromptKind kind, TranslatorSettings settings) {
  return switch (kind) {
    PromptKind.meaningWord => (
        useCustom: settings.useCustomPrompt,
        customPrompt: settings.customPrompt,
        label: '短释义提示词',
        hint: '例如：只给词性和最常用的 2 个义项；输入内容后会自动启用',
      ),
    PromptKind.meaning => (
        useCustom: settings.useMeaningPrompt,
        customPrompt: settings.meaningPrompt,
        label: '释义提示词',
        hint: '例如：结合词根词缀给出释义；输出 2~3 个常用义项',
      ),
    PromptKind.note => (
        useCustom: settings.useNotePrompt,
        customPrompt: settings.notePrompt,
        label: '笔记提示词',
        hint: '例如：列出 3 个常用搭配和 1 个记忆技巧',
      ),
    PromptKind.grammar => (
        useCustom: settings.useGrammarPrompt,
        customPrompt: settings.grammarPrompt,
        label: '语法笔记提示词',
        hint: '例如：重点说明时态用法、句型搭配和易错点',
      ),
    PromptKind.explain => (
        useCustom: settings.useExplainPrompt,
        customPrompt: settings.explainPrompt,
        label: 'AI 解释提示词',
        hint: '例如：详细解释词源和例句；补充考研高频搭配',
      ),
  };
}

TranslatorSettings setPromptUse(
  PromptKind kind,
  TranslatorSettings settings,
  bool value,
) {
  return switch (kind) {
    PromptKind.meaningWord => settings.copyWith(useCustomPrompt: value),
    PromptKind.meaning => settings.copyWith(useMeaningPrompt: value),
    PromptKind.note => settings.copyWith(useNotePrompt: value),
    PromptKind.grammar => settings.copyWith(useGrammarPrompt: value),
    PromptKind.explain => settings.copyWith(useExplainPrompt: value),
  };
}

TranslatorSettings setPromptText(
  PromptKind kind,
  TranslatorSettings settings,
  String value,
) {
  final enableIfNonEmpty = value.trim().isNotEmpty;
  return switch (kind) {
    PromptKind.meaningWord => settings.copyWith(
        customPrompt: value,
        useCustomPrompt: enableIfNonEmpty ? true : settings.useCustomPrompt,
      ),
    PromptKind.meaning => settings.copyWith(
        meaningPrompt: value,
        useMeaningPrompt: enableIfNonEmpty ? true : settings.useMeaningPrompt,
      ),
    PromptKind.note => settings.copyWith(
        notePrompt: value,
        useNotePrompt: enableIfNonEmpty ? true : settings.useNotePrompt,
      ),
    PromptKind.grammar => settings.copyWith(
        grammarPrompt: value,
        useGrammarPrompt: enableIfNonEmpty ? true : settings.useGrammarPrompt,
      ),
    PromptKind.explain => settings.copyWith(
        explainPrompt: value,
        useExplainPrompt: enableIfNonEmpty ? true : settings.useExplainPrompt,
      ),
  };
}
