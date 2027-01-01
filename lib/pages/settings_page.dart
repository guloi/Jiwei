import 'dart:convert';
import 'dart:io';
import 'dart:typed_data';

import 'package:file_selector/file_selector.dart';
import 'package:material_ui/material_ui.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';
import 'package:provider/provider.dart';
import 'package:share_plus/share_plus.dart';
import 'package:url_launcher/url_launcher.dart';

import '../data/models.dart';
import '../network/bilibili_translator.dart';
import '../state/settings_controller.dart';
import '../ui/prompt_editor.dart';
import '../ui/widgets.dart';
import '../util/errors.dart';

class SettingsPage extends StatefulWidget {
  const SettingsPage({super.key, this.embedded = false});

  final bool embedded;

  @override
  State<SettingsPage> createState() => _SettingsPageState();
}

class _SettingsPageState extends State<SettingsPage> {
  final ScrollController _scroll = ScrollController();
  final Map<String, GlobalKey> _sectionKeys = {
    'appearance': GlobalKey(),
    'features': GlobalKey(),
    'translator': GlobalKey(),
    'ai': GlobalKey(),
    'speech': GlobalKey(),
    'data': GlobalKey(),
    'about': GlobalKey(),
  };
  static const _sections = <(String, String)>[
    ('appearance', '外观'),
    ('features', '功能'),
    ('translator', '翻译'),
    ('ai', 'AI 解释'),
    ('speech', '朗读'),
    ('data', '数据'),
    ('about', '关于'),
  ];
  String _active = 'appearance';
  bool _busy = false;
  bool _showAiKey = false;

  @override
  void dispose() {
    _scroll.dispose();
    super.dispose();
  }

  void _scrollTo(String id) {
    final key = _sectionKeys[id];
    if (key?.currentContext == null) return;
    setState(() => _active = id);
    Scrollable.ensureVisible(
      key!.currentContext!,
      duration: const Duration(milliseconds: 280),
      curve: Curves.easeOutCubic,
      alignment: 0.05,
    );
  }

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<SettingsController>();
    final settings = controller.settings;
    final appearance = settings.appearance;
    final scheme = Theme.of(context).colorScheme;

    return Scaffold(
      appBar: AppBar(
        automaticallyImplyLeading: !widget.embedded,
        titleSpacing: 0,
        title: const Text('设置'),
      ),
      body: Column(
        children: [
          _SettingsIndexBar(
            sections: _sections,
            active: _active,
            onSelected: _scrollTo,
          ),
          Expanded(
            child: LayoutBuilder(
              builder: (context, constraints) {
                final horizontal = constraints.maxWidth > 1080
                    ? (constraints.maxWidth - 920) / 2
                    : 16.0;
                return ListView(
                  controller: _scroll,
                  padding: EdgeInsets.fromLTRB(horizontal, 4, horizontal, 32),
                  children: [
                    _SettingsSection(
                      key: _sectionKeys['appearance'],
                      title: '外观',
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          Text(
                            '主题',
                            style: Theme.of(context).textTheme.labelMedium?.copyWith(
                                  color: scheme.onSurfaceVariant,
                                ),
                          ),
                          const SizedBox(height: 6),
                          SegmentedChoice<AppThemeMode>(
                            selected: appearance.themeMode,
                            options: [
                              for (final mode in AppThemeMode.values)
                                (mode, mode.label),
                            ],
                            onChanged: (value) {
                              controller.update(
                                (current) => current.copyWith(
                                  appearance: current.appearance.copyWith(
                                    themeMode: value,
                                  ),
                                ),
                              );
                            },
                          ),
                          const SizedBox(height: 6),
                          SettingsSwitchRow(
                            title: '莫奈动态取色',
                            description: '使用系统壁纸/强调色；开启后隐藏下方的手动配色',
                            checked: appearance.dynamicColor,
                            onChanged: (value) {
                              controller.update(
                                (current) => current.copyWith(
                                  appearance: current.appearance.copyWith(
                                    dynamicColor: value,
                                  ),
                                ),
                              );
                            },
                          ),
                          if (!appearance.dynamicColor) ...[
                            const SizedBox(height: 8),
                            Text(
                              '色彩标准（SPEC）',
                              style: Theme.of(context).textTheme.labelMedium?.copyWith(
                                    color: scheme.onSurfaceVariant,
                                  ),
                            ),
                            const SizedBox(height: 6),
                            SegmentedChoice<ColorSpec>(
                              selected: appearance.colorSpec,
                              options: [
                                for (final spec in ColorSpec.values)
                                  (
                                    spec,
                                    spec.label.replaceFirst('SPEC ', ''),
                                  ),
                              ],
                              onChanged: (value) {
                                controller.update(
                                  (current) => current.copyWith(
                                    appearance: current.appearance.copyWith(
                                      colorSpec: value,
                                    ),
                                  ),
                                );
                              },
                            ),
                            const SizedBox(height: 10),
                            Text(
                              '色彩风格',
                              style: Theme.of(context).textTheme.labelMedium?.copyWith(
                                    color: scheme.onSurfaceVariant,
                                  ),
                            ),
                            const SizedBox(height: 6),
                            ChipWrap<ColorStyle>(
                              selected: appearance.colorStyle,
                              options: ColorStyle.values,
                              labelOf: (value) => value.label,
                              onChanged: (value) {
                                controller.update(
                                  (current) => current.copyWith(
                                    appearance: current.appearance.copyWith(
                                      colorStyle: value,
                                    ),
                                  ),
                                );
                              },
                            ),
                            const SizedBox(height: 10),
                            Text(
                              '强调色预设',
                              style: Theme.of(context).textTheme.labelMedium?.copyWith(
                                    color: scheme.onSurfaceVariant,
                                  ),
                            ),
                            const SizedBox(height: 6),
                            ChipWrap<AccentPreset>(
                              selected: appearance.accent,
                              options: AccentPreset.values,
                              labelOf: (value) => value.label,
                              swatchOf: (value) => Color(
                                value == AccentPreset.custom
                                    ? appearance.customAccent
                                    : value.seed,
                              ),
                              onChanged: (value) {
                                controller.update(
                                  (current) => current.copyWith(
                                    appearance: current.appearance.copyWith(
                                      accent: value,
                                    ),
                                  ),
                                );
                              },
                            ),
                            if (appearance.accent == AccentPreset.custom) ...[
                              const SizedBox(height: 12),
                              _CustomAccentEditor(
                                colorValue: appearance.customAccent,
                                onChanged: (value) {
                                  controller.update(
                                    (current) => current.copyWith(
                                      appearance: current.appearance.copyWith(
                                        accent: AccentPreset.custom,
                                        customAccent: value,
                                      ),
                                    ),
                                  );
                                },
                              ),
                            ],
                          ],
                        ],
                      ),
                    ),
                    _SettingsSection(
                      key: _sectionKeys['features'],
                      title: '功能开关',
                      child: Column(
                        children: [
                          for (final feature in FeatureFlag.all)
                            SettingsSwitchRow(
                              title: feature.title,
                              description: feature.description,
                              checked: settings.featureEnabled(feature),
                              onChanged: (value) {
                                controller.update(
                                  (current) => current.withFeature(feature, value),
                                );
                              },
                            ),
                        ],
                      ),
                    ),
                    _SettingsSection(
                      key: _sectionKeys['translator'],
                      title: '翻译',
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          const InfoBanner(
                            text: '使用 B 站 Index-Translate 免费接口补全缺失的英语释义，'
                                '不需要 API Key。公共接口可能限流。',
                            icon: Icons.translate_rounded,
                          ),
                          const SizedBox(height: 12),
                          SyncedTextField(
                            value: settings.translator.targetLanguage,
                            onChanged: (value) {
                              controller.update(
                                (current) => current.copyWith(
                                  translator: current.translator.copyWith(
                                    targetLanguage: value,
                                  ),
                                ),
                              );
                            },
                            label: '目标语言',
                            helper: '例如 zh-Hans、zh-Hant、ja',
                          ),
                          const SizedBox(height: 12),
                          Text(
                            '模型',
                            style: Theme.of(context).textTheme.labelMedium?.copyWith(
                                  color: scheme.onSurfaceVariant,
                                ),
                          ),
                          const SizedBox(height: 6),
                          Wrap(
                            spacing: 6,
                            runSpacing: 6,
                            children: [
                              for (final model in BilibiliTranslator.availableModels)
                                ChoiceChip(
                                  selected: settings.translator.model == model.id,
                                  onSelected: (_) {
                                    controller.update(
                                      (current) => current.copyWith(
                                        translator: current.translator.copyWith(
                                          model: model.id,
                                        ),
                                      ),
                                    );
                                  },
                                  label: Text(model.label),
                                  visualDensity: VisualDensity.compact,
                                ),
                            ],
                          ),
                          const SizedBox(height: 8),
                          for (final kind in const [
                            PromptKind.meaningWord,
                            PromptKind.meaning,
                            PromptKind.note,
                            PromptKind.grammar,
                            PromptKind.explain,
                          ]) ...[
                            const Divider(height: 1),
                            _PromptBlock(kind: kind),
                          ],
                        ],
                      ),
                    ),
                    _SettingsSection(
                      key: _sectionKeys['ai'],
                      title: 'AI 解释',
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          const InfoBanner(
                            text: '兼容 OpenAI 的 /chat/completions 接口；Base URL 填到 /v1 为止。'
                                'API Key 明文保存在本机 SQLite，请勿分享导出的设置文件。',
                            icon: Icons.key_rounded,
                          ),
                          const SizedBox(height: 12),
                          SyncedTextField(
                            value: settings.ai.baseUrl,
                            onChanged: (value) {
                              controller.update(
                                (current) => current.copyWith(
                                  ai: current.ai.copyWith(baseUrl: value),
                                ),
                              );
                            },
                            label: 'Base URL',
                            hint: 'https://api.example.com/v1',
                          ),
                          const SizedBox(height: 10),
                          SyncedTextField(
                            value: settings.ai.model,
                            onChanged: (value) {
                              controller.update(
                                (current) => current.copyWith(
                                  ai: current.ai.copyWith(model: value),
                                ),
                              );
                            },
                            label: '模型',
                            hint: '例如 deepseek-chat',
                          ),
                          const SizedBox(height: 10),
                          SyncedTextField(
                            value: settings.ai.apiKey,
                            onChanged: (value) {
                              controller.update(
                                (current) => current.copyWith(
                                  ai: current.ai.copyWith(apiKey: value),
                                ),
                              );
                            },
                            label: 'API Key',
                            obscureText: !_showAiKey,
                            suffixIcon: IconButton(
                              tooltip: _showAiKey ? '隐藏' : '显示',
                              onPressed: () {
                                setState(() => _showAiKey = !_showAiKey);
                              },
                              icon: Icon(
                                _showAiKey
                                    ? Icons.visibility_off_rounded
                                    : Icons.visibility_rounded,
                              ),
                            ),
                          ),
                          const SizedBox(height: 12),
                          Text(
                            '解释来源',
                            style: Theme.of(context).textTheme.labelMedium?.copyWith(
                                  color: scheme.onSurfaceVariant,
                                ),
                          ),
                          const SizedBox(height: 6),
                          SegmentedChoice<AiExplainSource>(
                            selected: settings.ai.explainSource,
                            options: const [
                              (AiExplainSource.api, '自己的 API'),
                              (AiExplainSource.bilibili, 'B 站翻译'),
                            ],
                            onChanged: (value) {
                              controller.update(
                                (current) => current.copyWith(
                                  ai: current.ai.copyWith(explainSource: value),
                                ),
                              );
                            },
                          ),
                          const SizedBox(height: 12),
                          Text(
                            '解释风格',
                            style: Theme.of(context).textTheme.labelMedium?.copyWith(
                                  color: scheme.onSurfaceVariant,
                                ),
                          ),
                          const SizedBox(height: 6),
                          SegmentedChoice<ExplanationMode>(
                            selected: settings.ai.explanationMode,
                            options: [
                              for (final mode in ExplanationMode.values)
                                (mode, mode.label),
                            ],
                            onChanged: (value) {
                              controller.update(
                                (current) => current.copyWith(
                                  ai: current.ai.copyWith(explanationMode: value),
                                ),
                              );
                            },
                          ),
                          if (settings.ai.explanationMode ==
                              ExplanationMode.custom) ...[
                            const SizedBox(height: 10),
                            SyncedTextField(
                              value: settings.ai.customPrompt,
                              onChanged: (value) {
                                controller.update(
                                  (current) => current.copyWith(
                                    ai: current.ai.copyWith(customPrompt: value),
                                  ),
                                );
                              },
                              label: '自定义要求',
                              helper: '选择「自定义」风格时追加到基础提示词后面',
                              minLines: 2,
                              maxLines: 5,
                            ),
                          ],
                          const SizedBox(height: 12),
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
                              controller.update(
                                (current) => current.copyWith(
                                  ai: current.ai.copyWith(answerMode: value),
                                ),
                              );
                            },
                          ),
                          const SizedBox(height: 12),
                          SyncedTextField(
                            value: settings.ai.systemPrompt,
                            onChanged: (value) {
                              controller.update(
                                (current) => current.copyWith(
                                  ai: current.ai.copyWith(systemPrompt: value),
                                ),
                              );
                            },
                            label: '基础提示词',
                            helper: '所有解释风格共用',
                            minLines: 4,
                            maxLines: 8,
                          ),
                        ],
                      ),
                    ),
                    _SettingsSection(
                      key: _sectionKeys['speech'],
                      title: '朗读',
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          const InfoBanner(
                            text: '使用微软 Edge TTS 免费接口，无需 API Key。'
                                '音色名称需符合 Azure 语音命名规范。',
                            icon: Icons.volume_up_rounded,
                          ),
                          const SizedBox(height: 12),
                          SyncedTextField(
                            value: settings.speech.voice,
                            onChanged: (value) {
                              controller.update(
                                (current) => current.copyWith(
                                  speech: current.speech.copyWith(voice: value),
                                ),
                              );
                            },
                            label: '音色',
                            helper: '留空默认使用 $defaultSpeechVoice',
                          ),
                          const SizedBox(height: 10),
                          Wrap(
                            spacing: 6,
                            runSpacing: 6,
                            children: [
                              for (final preset in _speechPresets)
                                ChoiceChip(
                                  selected: settings.speech.voice == preset.$1,
                                  onSelected: (_) {
                                    controller.update(
                                      (current) => current.copyWith(
                                        speech: current.speech.copyWith(
                                          voice: preset.$1,
                                        ),
                                      ),
                                    );
                                  },
                                  label: Text(preset.$2),
                                  visualDensity: VisualDensity.compact,
                                ),
                            ],
                          ),
                        ],
                      ),
                    ),
                    _SettingsSection(
                      key: _sectionKeys['data'],
                      title: '数据',
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          const InfoBanner(
                            text: '词库、设置、学习进度、浏览历史和书签都保存在本机 SQLite 数据库 '
                                'jiwei.db 中。设置仍可导出为 JSON，方便备份与迁移。'
                                'API Key 为明文保存，请勿把导出的设置文件发给别人。',
                            icon: Icons.storage_rounded,
                          ),
                          const SizedBox(height: 12),
                          Wrap(
                            spacing: 8,
                            runSpacing: 8,
                            children: [
                              OutlinedButton.icon(
                                onPressed: _busy ? null : _importSettings,
                                icon: const Icon(Icons.upload_file_rounded, size: 18),
                                label: const Text('导入设置'),
                              ),
                              FilledButton.tonalIcon(
                                onPressed: _busy ? null : _exportSettings,
                                icon: _busy
                                    ? const SizedBox(
                                        width: 14,
                                        height: 14,
                                        child: CircularProgressIndicator(
                                          strokeWidth: 2,
                                        ),
                                      )
                                    : const Icon(Icons.ios_share_rounded, size: 18),
                                label: Text(_busy ? '处理中…' : '导出设置'),
                              ),
                            ],
                          ),
                          const SizedBox(height: 6),
                          Text(
                            Platform.isAndroid || Platform.isIOS
                                ? '导出会打开系统的分享面板，可保存到文件或发送到其他应用。'
                                : '导出会打开系统的保存对话框。',
                            style: Theme.of(context).textTheme.bodySmall?.copyWith(
                                  color: scheme.onSurfaceVariant,
                                ),
                          ),
                        ],
                      ),
                    ),
                    _SettingsSection(
                      key: _sectionKeys['about'],
                      title: '关于',
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            'Jiwei · 积微',
                            style: Theme.of(context).textTheme.titleMedium?.copyWith(
                                  fontWeight: FontWeight.w600,
                                ),
                          ),
                          const SizedBox(height: 2),
                          Text(
                            '版本 0.2.0',
                            style: Theme.of(context).textTheme.bodySmall?.copyWith(
                                  color: scheme.onSurfaceVariant,
                                ),
                          ),
                          const SizedBox(height: 6),
                          Text(
                            '积微成著，学而时习。',
                            style: Theme.of(context).textTheme.bodySmall?.copyWith(
                                  color: scheme.onSurfaceVariant,
                                ),
                          ),
                          const SizedBox(height: 8),
                          Wrap(
                            spacing: 2,
                            children: [
                              TextButton.icon(
                                onPressed: () => _openLink(
                                  'https://docs-jiwei.kusilk.de5.net/',
                                ),
                                icon: const Icon(Icons.menu_book_rounded, size: 16),
                                label: const Text('在线文档'),
                              ),
                              TextButton.icon(
                                onPressed: () => _openLink(
                                  'https://github.com/guloi/Jiwei',
                                ),
                                icon: const Icon(Icons.code_rounded, size: 16),
                                label: const Text('GitHub 仓库'),
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                  ],
                );
              },
            ),
          ),
        ],
      ),
    );
  }

  Future<void> _importSettings() async {
    if (_busy) return;
    final controller = context.read<SettingsController>();
    setState(() => _busy = true);
    try {
      const group = XTypeGroup(
        label: 'Jiwei 设置 JSON',
        extensions: ['json'],
        mimeTypes: ['application/json', 'text/plain'],
      );
      final file = await openFile(acceptedTypeGroups: const [group]);
      if (file == null) return;
      final text = await file.readAsString();
      await controller.importText(text);
      if (mounted) _showMessage('设置已导入');
    } catch (error) {
      if (mounted) {
        _showMessage('导入失败：${readableMessage(error)}', isError: true);
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _exportSettings() async {
    if (_busy) return;
    final controller = context.read<SettingsController>();
    final text = controller.exportText();
    setState(() => _busy = true);
    try {
      if (Platform.isAndroid || Platform.isIOS) {
        final directory = await getTemporaryDirectory();
        final file = File(p.join(directory.path, 'jiwei-settings.json'));
        await file.writeAsString(text, flush: true);
        await SharePlus.instance.share(
          ShareParams(
            files: [XFile(file.path, mimeType: 'application/json')],
            subject: 'Jiwei 设置',
            title: 'Jiwei 设置',
            text: 'Jiwei 设置备份',
          ),
        );
        if (mounted) _showMessage('已打开分享面板');
      } else {
        final location = await getSaveLocation(
          suggestedName: 'jiwei-settings.json',
          acceptedTypeGroups: const [
            XTypeGroup(
              label: 'Jiwei 设置 JSON',
              extensions: ['json'],
              mimeTypes: ['application/json'],
            ),
          ],
        );
        if (location == null) return;
        final data = XFile.fromData(
          Uint8List.fromList(utf8.encode(text)),
          mimeType: 'application/json',
          name: 'jiwei-settings.json',
        );
        await data.saveTo(location.path);
        if (mounted) _showMessage('设置已导出');
      }
    } catch (error) {
      if (mounted) {
        _showMessage('导出失败：${readableMessage(error)}', isError: true);
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _openLink(String url) async {
    try {
      final launched = await launchUrl(
        Uri.parse(url),
        mode: LaunchMode.externalApplication,
      );
      if (!launched && mounted) {
        _showMessage('无法打开链接', isError: true);
      }
    } catch (error) {
      if (mounted) {
        _showMessage('无法打开链接：${readableMessage(error)}', isError: true);
      }
    }
  }

  void _showMessage(String message, {bool isError = false}) {
    ScaffoldMessenger.of(context)
      ..hideCurrentSnackBar()
      ..showSnackBar(
        SnackBar(
          content: Text(message),
          backgroundColor:
              isError ? Theme.of(context).colorScheme.error : null,
        ),
      );
  }
}

class _SettingsIndexBar extends StatelessWidget {
  const _SettingsIndexBar({
    required this.sections,
    required this.active,
    required this.onSelected,
  });

  final List<(String, String)> sections;
  final String active;
  final ValueChanged<String> onSelected;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Container(
      height: 44,
      decoration: BoxDecoration(
        color: scheme.surface,
        border: Border(
          bottom: BorderSide(
            color: scheme.outlineVariant,
            width: 0.5,
          ),
        ),
      ),
      child: ListView.separated(
        scrollDirection: Axis.horizontal,
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
        itemCount: sections.length,
        separatorBuilder: (_, __) => const SizedBox(width: 6),
        itemBuilder: (context, index) {
          final (id, label) = sections[index];
          final selected = id == active;
          return GestureDetector(
            onTap: () => onSelected(id),
            child: AnimatedContainer(
              duration: const Duration(milliseconds: 160),
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
              decoration: BoxDecoration(
                color: selected
                    ? scheme.secondaryContainer
                    : scheme.surfaceContainerHighest.withValues(alpha: 0.5),
                borderRadius: BorderRadius.circular(8),
              ),
              alignment: Alignment.center,
              child: Text(
                label,
                style: Theme.of(context).textTheme.labelMedium?.copyWith(
                      color: selected
                          ? scheme.onSecondaryContainer
                          : scheme.onSurfaceVariant,
                      fontWeight:
                          selected ? FontWeight.w700 : FontWeight.w500,
                    ),
              ),
            ),
          );
        },
      ),
    );
  }
}

const _speechPresets = <(String, String)>[
  ('zh-CN-XiaoxiaoNeural', '晓晓（中文女声）'),
  ('zh-CN-YunxiNeural', '云希（中文男声）'),
  ('zh-CN-YunjianNeural', '云健（中文男声）'),
  ('zh-CN-XiaoyiNeural', '晓伊（中文女声）'),
  ('en-US-JennyNeural', 'Jenny（英文女声）'),
  ('en-US-GuyNeural', 'Guy（英文男声）'),
];

class _SettingsSection extends StatelessWidget {
  const _SettingsSection({
    super.key,
    required this.title,
    required this.child,
  });

  final String title;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Padding(
      padding: const EdgeInsets.only(bottom: 16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Padding(
            padding: const EdgeInsets.only(left: 2, top: 4, bottom: 6),
            child: Text(
              title,
              style: Theme.of(context).textTheme.titleSmall?.copyWith(
                    color: scheme.primary,
                    fontWeight: FontWeight.w700,
                  ),
            ),
          ),
          Container(
            padding: const EdgeInsets.all(12),
            decoration: BoxDecoration(
              color: scheme.surfaceContainerLow,
              borderRadius: BorderRadius.circular(12),
              border: Border.all(
                color: scheme.outlineVariant,
                width: 0.5,
              ),
            ),
            child: child,
          ),
        ],
      ),
    );
  }
}

class _PromptBlock extends StatelessWidget {
  const _PromptBlock({required this.kind});

  final PromptKind kind;

  @override
  Widget build(BuildContext context) {
    final settings = context.watch<SettingsController>().settings;
    final values = promptValues(kind, settings.translator);
    final scheme = Theme.of(context).colorScheme;
    return ExpansionTile(
      tilePadding: EdgeInsets.zero,
      childrenPadding: const EdgeInsets.only(bottom: 8),
      shape: const Border(),
      collapsedShape: const Border(),
      dense: true,
      title: Text(
        promptTitle(kind),
        style: Theme.of(context).textTheme.titleSmall,
      ),
      subtitle: Text(
        values.useCustom ? '已启用自定义提示词' : '使用默认提示词',
        style: Theme.of(context).textTheme.bodySmall?.copyWith(
              color: values.useCustom ? scheme.primary : scheme.onSurfaceVariant,
            ),
      ),
      children: [
        SettingsSwitchRow(
          title: '使用自定义提示词',
          description: '开启后，下方内容会以最高优先级发送给翻译模型',
          checked: values.useCustom,
          onChanged: (value) {
            context.read<SettingsController>().update(
                  (current) => current.copyWith(
                    translator: setPromptUse(kind, current.translator, value),
                  ),
                );
          },
        ),
        SyncedTextField(
          value: values.customPrompt,
          onChanged: (value) {
            context.read<SettingsController>().update(
                  (current) => current.copyWith(
                    translator: setPromptText(kind, current.translator, value),
                  ),
                );
          },
          label: values.label,
          helper: values.hint,
          minLines: 2,
          maxLines: 5,
        ),
      ],
    );
  }
}

class _CustomAccentEditor extends StatefulWidget {
  const _CustomAccentEditor({
    required this.colorValue,
    required this.onChanged,
  });

  final int colorValue;
  final ValueChanged<int> onChanged;

  @override
  State<_CustomAccentEditor> createState() => _CustomAccentEditorState();
}

class _CustomAccentEditorState extends State<_CustomAccentEditor> {
  late double _hue;
  late double _saturation;
  late double _lightness;
  bool _dragging = false;

  @override
  void initState() {
    super.initState();
    _read(widget.colorValue);
  }

  void _read(int value) {
    final hsl = HSLColor.fromColor(Color(value));
    _hue = hsl.hue;
    _saturation = hsl.saturation;
    _lightness = hsl.lightness;
  }

  @override
  void didUpdateWidget(covariant _CustomAccentEditor oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (!_dragging && widget.colorValue != oldWidget.colorValue) {
      setState(() => _read(widget.colorValue));
    }
  }

  Color get _color =>
      HSLColor.fromAHSL(1, _hue, _saturation, _lightness).toColor();

  void _commit() {
    _dragging = false;
    widget.onChanged(_color.toARGB32());
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final hex =
        '#${(_color.toARGB32() & 0xFFFFFF).toRadixString(16).padLeft(6, '0').toUpperCase()}';
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          children: [
            Container(
              width: 30,
              height: 30,
              decoration: BoxDecoration(
                color: _color,
                shape: BoxShape.circle,
                border: Border.all(
                  color: scheme.outlineVariant,
                ),
              ),
            ),
            const SizedBox(width: 8),
            Text(
              hex,
              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: scheme.onSurfaceVariant,
                  ),
            ),
          ],
        ),
        const SizedBox(height: 6),
        Text(
          '色相',
          style: Theme.of(context).textTheme.labelSmall?.copyWith(
                color: scheme.onSurfaceVariant,
              ),
        ),
        SliderTheme(
          data: SliderTheme.of(context).copyWith(
            trackHeight: 3,
            thumbShape: const RoundSliderThumbShape(enabledThumbRadius: 7),
          ),
          child: Slider(
            value: _hue,
            min: 0,
            max: 360,
            onChanged: (value) {
              _dragging = true;
              setState(() => _hue = value);
            },
            onChangeEnd: (_) => _commit(),
          ),
        ),
        Text(
          '饱和度',
          style: Theme.of(context).textTheme.labelSmall?.copyWith(
                color: scheme.onSurfaceVariant,
              ),
        ),
        SliderTheme(
          data: SliderTheme.of(context).copyWith(
            trackHeight: 3,
            thumbShape: const RoundSliderThumbShape(enabledThumbRadius: 7),
          ),
          child: Slider(
            value: _saturation,
            onChanged: (value) {
              _dragging = true;
              setState(() => _saturation = value);
            },
            onChangeEnd: (_) => _commit(),
          ),
        ),
        Text(
          '明度',
          style: Theme.of(context).textTheme.labelSmall?.copyWith(
                color: scheme.onSurfaceVariant,
              ),
        ),
        SliderTheme(
          data: SliderTheme.of(context).copyWith(
            trackHeight: 3,
            thumbShape: const RoundSliderThumbShape(enabledThumbRadius: 7),
          ),
          child: Slider(
            value: _lightness,
            onChanged: (value) {
              _dragging = true;
              setState(() => _lightness = value);
            },
            onChangeEnd: (_) => _commit(),
          ),
        ),
      ],
    );
  }
}