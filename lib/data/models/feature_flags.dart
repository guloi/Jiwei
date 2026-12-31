class FeatureFlag {
  const FeatureFlag({
    required this.id,
    required this.title,
    required this.description,
    required this.defaultEnabled,
  });

  final String id;
  final String title;
  final String description;
  final bool defaultEnabled;

  static const autoTranslate = FeatureFlag(
    id: 'auto_translate',
    title: '自动翻译单词释义',
    description: '打开单词时用 B 站免费翻译生成单词旁的中文释义，不改原 meaning',
    defaultEnabled: true,
  );

  static const aiExplain = FeatureFlag(
    id: 'ai_explain',
    title: 'AI 解释',
    description: '在单词页显示 AI 解释入口',
    defaultEnabled: true,
  );

  static const showMeaning = FeatureFlag(
    id: 'show_meaning',
    title: '列表显示词义',
    description: '在词集列表里显示每条的释义',
    defaultEnabled: true,
  );

  static const hapticFeedback = FeatureFlag(
    id: 'haptic_feedback',
    title: '触感反馈',
    description: '点击卡片时给出轻触反馈',
    defaultEnabled: true,
  );

  static const motion = FeatureFlag(
    id: 'motion',
    title: '界面动效',
    description: '关闭后减少页面过渡与弹动效果',
    defaultEnabled: true,
  );

  static const all = <FeatureFlag>[
    autoTranslate,
    aiExplain,
    showMeaning,
    hapticFeedback,
    motion,
  ];

  static Map<String, bool> get defaults => {
        for (final feature in all) feature.id: feature.defaultEnabled,
      };
}
