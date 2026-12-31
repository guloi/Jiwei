import 'dart:convert';

const defaultAiPrompt =
    '你是一位耐心的英语老师。请用简体中文解释用户给出的英语单词：给出词性、核心含义、常见搭配、易混点和一句例句；控制在 200 字以内，可以使用简洁的 Markdown（小标题、列表、加粗等）提升可读性。';

const defaultTranslatorModel = 'Index-Translate-35B-A3B';
const defaultSpeechVoice = 'zh-CN-XiaoxiaoNeural';

enum AppThemeMode {
  system('SYSTEM', '系统'),
  light('LIGHT', '浅色'),
  dark('DARK', '深色');

  const AppThemeMode(this.wire, this.label);
  final String wire;
  final String label;

  static AppThemeMode fromWire(String? value) {
    final normalized = value?.trim().toUpperCase();
    return AppThemeMode.values.firstWhere(
      (item) => item.wire == normalized,
      orElse: () => AppThemeMode.system,
    );
  }
}

enum ColorSpec {
  spec2021('SPEC_2021', 'SPEC 2021', 0.42, 0.78, 0.90, 0.30),
  spec2025('SPEC_2025', 'SPEC 2025', 0.46, 0.80, 0.92, 0.34),
  spec2026('SPEC_2026', 'SPEC 2026', 0.50, 0.82, 0.95, 0.38);

  const ColorSpec(
    this.wire,
    this.label,
    this.lightPrimary,
    this.darkPrimary,
    this.lightContainer,
    this.darkContainer,
  );

  final String wire;
  final String label;
  final double lightPrimary;
  final double darkPrimary;
  final double lightContainer;
  final double darkContainer;

  static ColorSpec fromWire(String? value) {
    final normalized = value?.trim().toUpperCase();
    return ColorSpec.values.firstWhere(
      (item) => item.wire == normalized,
      orElse: () => ColorSpec.spec2025,
    );
  }
}

enum ColorStyle {
  tonal('TONAL', '柔和', 0, 60, 0.85),
  vibrant('VIBRANT', '鲜明', 15, 75, 1.10),
  expressive('EXPRESSIVE', '表达', 45, -45, 1.15),
  fidelity('FIDELITY', '忠实', 0, 0, 1.00),
  mono('MONO', '单色', 0, 0, 0.18);

  const ColorStyle(
    this.wire,
    this.label,
    this.secondaryHue,
    this.tertiaryHue,
    this.satScale,
  );

  final String wire;
  final String label;
  final double secondaryHue;
  final double tertiaryHue;
  final double satScale;

  static ColorStyle fromWire(String? value) {
    final normalized = value?.trim().toUpperCase();
    return ColorStyle.values.firstWhere(
      (item) => item.wire == normalized,
      orElse: () => ColorStyle.expressive,
    );
  }
}

enum AccentPreset {
  lime('LIME', '青柠', 0xFF5E7D17),
  ocean('OCEAN', '海盐', 0xFF2F6F9F),
  sakura('SAKURA', '樱粉', 0xFFB05A7A),
  amber('AMBER', '琥珀', 0xFFA66A1E),
  forest('FOREST', '苔绿', 0xFF3F6B4A),
  graphite('GRAPHITE', '石墨', 0xFF6E7278),
  custom('CUSTOM', '自定义', 0xFF5E7D17);

  const AccentPreset(this.wire, this.label, this.seed);
  final String wire;
  final String label;
  final int seed;

  static AccentPreset fromWire(String? value) {
    final normalized = value?.trim().toUpperCase();
    return AccentPreset.values.firstWhere(
      (item) => item.wire == normalized,
      orElse: () => AccentPreset.lime,
    );
  }
}

enum ExplanationMode {
  brief('BRIEF', '简略'),
  detailed('DETAILED', '详细'),
  custom('CUSTOM', '自定义');

  const ExplanationMode(this.wire, this.label);
  final String wire;
  final String label;

  static ExplanationMode fromWire(String? value) {
    final normalized = value?.trim().toUpperCase();
    return ExplanationMode.values.firstWhere(
      (item) => item.wire == normalized,
      orElse: () => ExplanationMode.detailed,
    );
  }
}

enum AiAnswerMode {
  api('API', 'API 直接回答'),
  client('CLIENT', 'DeepSeek 客户端');

  const AiAnswerMode(this.wire, this.label);
  final String wire;
  final String label;

  static AiAnswerMode fromWire(String? value) {
    final normalized = value?.trim().toUpperCase();
    return AiAnswerMode.values.firstWhere(
      (item) => item.wire == normalized,
      orElse: () => AiAnswerMode.api,
    );
  }
}

enum AiExplainSource {
  api('API', '自己的 API'),
  bilibili('BILIBILI', 'B 站翻译');

  const AiExplainSource(this.wire, this.label);
  final String wire;
  final String label;

  static AiExplainSource fromWire(String? value) {
    final normalized = value?.trim().toUpperCase();
    return AiExplainSource.values.firstWhere(
      (item) => item.wire == normalized,
      orElse: () => AiExplainSource.api,
    );
  }
}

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

class AppearanceSettings {
  const AppearanceSettings({
    this.themeMode = AppThemeMode.system,
    this.colorSpec = ColorSpec.spec2025,
    this.colorStyle = ColorStyle.expressive,
    this.accent = AccentPreset.lime,
    this.customAccent = 0xFF5E7D17,
    this.dynamicColor = false,
  });

  final AppThemeMode themeMode;
  final ColorSpec colorSpec;
  final ColorStyle colorStyle;
  final AccentPreset accent;
  final int customAccent;
  final bool dynamicColor;

  AppearanceSettings copyWith({
    AppThemeMode? themeMode,
    ColorSpec? colorSpec,
    ColorStyle? colorStyle,
    AccentPreset? accent,
    int? customAccent,
    bool? dynamicColor,
  }) {
    return AppearanceSettings(
      themeMode: themeMode ?? this.themeMode,
      colorSpec: colorSpec ?? this.colorSpec,
      colorStyle: colorStyle ?? this.colorStyle,
      accent: accent ?? this.accent,
      customAccent: customAccent ?? this.customAccent,
      dynamicColor: dynamicColor ?? this.dynamicColor,
    );
  }

  Map<String, dynamic> toJson() => {
        'themeMode': themeMode.wire,
        'colorSpec': colorSpec.wire,
        'colorStyle': colorStyle.wire,
        'accent': accent.wire,
        'customAccent': customAccent,
        'dynamicColor': dynamicColor,
      };

  factory AppearanceSettings.fromJson(Map<String, dynamic> json) {
    return AppearanceSettings(
      themeMode: AppThemeMode.fromWire(_string(json['themeMode'])),
      colorSpec: ColorSpec.fromWire(_string(json['colorSpec'])),
      colorStyle: ColorStyle.fromWire(_string(json['colorStyle'])),
      accent: AccentPreset.fromWire(_string(json['accent'])),
      customAccent: _int(json['customAccent']) ?? 0xFF5E7D17,
      dynamicColor: _bool(json['dynamicColor']) ?? false,
    );
  }
}

class TranslatorSettings {
  const TranslatorSettings({
    this.targetLanguage = 'zh-Hans',
    this.model = defaultTranslatorModel,
    this.customPrompt = '',
    this.useCustomPrompt = false,
    this.explainPrompt = '',
    this.useExplainPrompt = false,
    this.meaningPrompt = '',
    this.useMeaningPrompt = false,
    this.notePrompt = '',
    this.useNotePrompt = false,
    this.grammarPrompt = '',
    this.useGrammarPrompt = false,
  });

  final String targetLanguage;
  final String model;
  final String customPrompt;
  final bool useCustomPrompt;
  final String explainPrompt;
  final bool useExplainPrompt;
  final String meaningPrompt;
  final bool useMeaningPrompt;
  final String notePrompt;
  final bool useNotePrompt;
  final String grammarPrompt;
  final bool useGrammarPrompt;

  TranslatorSettings copyWith({
    String? targetLanguage,
    String? model,
    String? customPrompt,
    bool? useCustomPrompt,
    String? explainPrompt,
    bool? useExplainPrompt,
    String? meaningPrompt,
    bool? useMeaningPrompt,
    String? notePrompt,
    bool? useNotePrompt,
    String? grammarPrompt,
    bool? useGrammarPrompt,
  }) {
    return TranslatorSettings(
      targetLanguage: targetLanguage ?? this.targetLanguage,
      model: model ?? this.model,
      customPrompt: customPrompt ?? this.customPrompt,
      useCustomPrompt: useCustomPrompt ?? this.useCustomPrompt,
      explainPrompt: explainPrompt ?? this.explainPrompt,
      useExplainPrompt: useExplainPrompt ?? this.useExplainPrompt,
      meaningPrompt: meaningPrompt ?? this.meaningPrompt,
      useMeaningPrompt: useMeaningPrompt ?? this.useMeaningPrompt,
      notePrompt: notePrompt ?? this.notePrompt,
      useNotePrompt: useNotePrompt ?? this.useNotePrompt,
      grammarPrompt: grammarPrompt ?? this.grammarPrompt,
      useGrammarPrompt: useGrammarPrompt ?? this.useGrammarPrompt,
    );
  }

  Map<String, dynamic> toJson() => {
        'targetLanguage': targetLanguage,
        'model': model,
        'customPrompt': customPrompt,
        'useCustomPrompt': useCustomPrompt,
        'explainPrompt': explainPrompt,
        'useExplainPrompt': useExplainPrompt,
        'meaningPrompt': meaningPrompt,
        'useMeaningPrompt': useMeaningPrompt,
        'notePrompt': notePrompt,
        'useNotePrompt': useNotePrompt,
        'grammarPrompt': grammarPrompt,
        'useGrammarPrompt': useGrammarPrompt,
      };

  factory TranslatorSettings.fromJson(Map<String, dynamic> json) {
    return TranslatorSettings(
      targetLanguage: _string(json['targetLanguage']) ?? 'zh-Hans',
      model: _string(json['model']) ?? defaultTranslatorModel,
      customPrompt: _string(json['customPrompt']) ?? '',
      useCustomPrompt: _bool(json['useCustomPrompt']) ?? false,
      explainPrompt: _string(json['explainPrompt']) ?? '',
      useExplainPrompt: _bool(json['useExplainPrompt']) ?? false,
      meaningPrompt: _string(json['meaningPrompt']) ?? '',
      useMeaningPrompt: _bool(json['useMeaningPrompt']) ?? false,
      notePrompt: _string(json['notePrompt']) ?? '',
      useNotePrompt: _bool(json['useNotePrompt']) ?? false,
      grammarPrompt: _string(json['grammarPrompt']) ?? '',
      useGrammarPrompt: _bool(json['useGrammarPrompt']) ?? false,
    );
  }
}

class AiSettings {
  const AiSettings({
    this.baseUrl = '',
    this.model = '',
    this.apiKey = '',
    this.systemPrompt = defaultAiPrompt,
    this.explanationMode = ExplanationMode.detailed,
    this.customPrompt = '',
    this.answerMode = AiAnswerMode.api,
    this.explainSource = AiExplainSource.api,
  });

  final String baseUrl;
  final String model;
  final String apiKey;
  final String systemPrompt;
  final ExplanationMode explanationMode;
  final String customPrompt;
  final AiAnswerMode answerMode;
  final AiExplainSource explainSource;

  AiSettings copyWith({
    String? baseUrl,
    String? model,
    String? apiKey,
    String? systemPrompt,
    ExplanationMode? explanationMode,
    String? customPrompt,
    AiAnswerMode? answerMode,
    AiExplainSource? explainSource,
  }) {
    return AiSettings(
      baseUrl: baseUrl ?? this.baseUrl,
      model: model ?? this.model,
      apiKey: apiKey ?? this.apiKey,
      systemPrompt: systemPrompt ?? this.systemPrompt,
      explanationMode: explanationMode ?? this.explanationMode,
      customPrompt: customPrompt ?? this.customPrompt,
      answerMode: answerMode ?? this.answerMode,
      explainSource: explainSource ?? this.explainSource,
    );
  }

  Map<String, dynamic> toJson() => {
        'baseUrl': baseUrl,
        'model': model,
        'apiKey': apiKey,
        'systemPrompt': systemPrompt,
        'explanationMode': explanationMode.wire,
        'customPrompt': customPrompt,
        'answerMode': answerMode.wire,
        'explainSource': explainSource.wire,
      };

  factory AiSettings.fromJson(Map<String, dynamic> json) {
    return AiSettings(
      baseUrl: _string(json['baseUrl']) ?? '',
      model: _string(json['model']) ?? '',
      apiKey: _string(json['apiKey']) ?? '',
      systemPrompt: _string(json['systemPrompt']) ?? defaultAiPrompt,
      explanationMode: ExplanationMode.fromWire(_string(json['explanationMode'])),
      customPrompt: _string(json['customPrompt']) ?? '',
      answerMode: AiAnswerMode.fromWire(_string(json['answerMode'])),
      explainSource: AiExplainSource.fromWire(_string(json['explainSource'])),
    );
  }
}

class SpeechSettings {
  const SpeechSettings({this.voice = ''});
  final String voice;

  SpeechSettings copyWith({String? voice}) => SpeechSettings(voice: voice ?? this.voice);

  Map<String, dynamic> toJson() => {'voice': voice};
  factory SpeechSettings.fromJson(Map<String, dynamic> json) {
    return SpeechSettings(voice: _string(json['voice']) ?? '');
  }
}

class AppSettings {
  const AppSettings({
    this.appearance = const AppearanceSettings(),
    this.features = const <String, bool>{},
    this.translator = const TranslatorSettings(),
    this.ai = const AiSettings(),
    this.speech = const SpeechSettings(),
  });

  final AppearanceSettings appearance;
  final Map<String, bool> features;
  final TranslatorSettings translator;
  final AiSettings ai;
  final SpeechSettings speech;

  bool featureEnabled(FeatureFlag feature) =>
      features[feature.id] ?? feature.defaultEnabled;

  AppSettings copyWith({
    AppearanceSettings? appearance,
    Map<String, bool>? features,
    TranslatorSettings? translator,
    AiSettings? ai,
    SpeechSettings? speech,
  }) {
    return AppSettings(
      appearance: appearance ?? this.appearance,
      features: features ?? this.features,
      translator: translator ?? this.translator,
      ai: ai ?? this.ai,
      speech: speech ?? this.speech,
    );
  }

  AppSettings withFeature(FeatureFlag feature, bool enabled) {
    return copyWith(features: {...features, feature.id: enabled});
  }

  AppSettings withAllFeatureDefaults() {
    final normalized = <String, bool>{};
    for (final entry in FeatureFlag.defaults.entries) {
      normalized[entry.key] = features[entry.key] ?? entry.value;
    }
    return copyWith(features: normalized);
  }

  Map<String, dynamic> toJson() => {
        'appearance': appearance.toJson(),
        'features': features,
        'translator': translator.toJson(),
        'ai': ai.toJson(),
        'speech': speech.toJson(),
      };

  factory AppSettings.fromJson(Map<String, dynamic> json) {
    final rawFeatures = _map(json['features']);
    final features = <String, bool>{};
    if (rawFeatures != null) {
      for (final entry in rawFeatures.entries) {
        if (entry.value is bool) {
          features[entry.key] = entry.value as bool;
        }
      }
    }
    return AppSettings(
      appearance: AppearanceSettings.fromJson(
        _map(json['appearance']) ?? const <String, dynamic>{},
      ),
      features: features,
      translator: TranslatorSettings.fromJson(
        _map(json['translator']) ?? const <String, dynamic>{},
      ),
      ai: AiSettings.fromJson(
        _map(json['ai']) ?? const <String, dynamic>{},
      ),
      speech: SpeechSettings.fromJson(
        _map(json['speech']) ?? const <String, dynamic>{},
      ),
    );
  }
}

/// The app only ships the English subject for now.
String subjectDisplayName(String type) => type == 'english' ? '英语' : type;

class WordEntry {
  const WordEntry({
    required this.word,
    this.position = 0,
    this.phonetic,
    this.meaning,
    this.example,
    this.note,
    this.aiExplanation,
    this.aiDiagram,
    this.meaningWord,
    this.grammarNote,
  });

  final String word;
  final int position;
  final String? phonetic;
  final String? meaning;
  final String? example;
  final String? note;
  final String? aiExplanation;
  final String? aiDiagram;
  final String? meaningWord;
  final String? grammarNote;

  static const _unset = Object();

  WordEntry copyWith({
    String? word,
    int? position,
    Object? phonetic = _unset,
    Object? meaning = _unset,
    Object? example = _unset,
    Object? note = _unset,
    Object? aiExplanation = _unset,
    Object? aiDiagram = _unset,
    Object? meaningWord = _unset,
    Object? grammarNote = _unset,
  }) {
    return WordEntry(
      word: word ?? this.word,
      position: position ?? this.position,
      phonetic: identical(phonetic, _unset) ? this.phonetic : phonetic as String?,
      meaning: identical(meaning, _unset) ? this.meaning : meaning as String?,
      example: identical(example, _unset) ? this.example : example as String?,
      note: identical(note, _unset) ? this.note : note as String?,
      aiExplanation: identical(aiExplanation, _unset)
          ? this.aiExplanation
          : aiExplanation as String?,
      aiDiagram: identical(aiDiagram, _unset) ? this.aiDiagram : aiDiagram as String?,
      meaningWord:
          identical(meaningWord, _unset) ? this.meaningWord : meaningWord as String?,
      grammarNote:
          identical(grammarNote, _unset) ? this.grammarNote : grammarNote as String?,
    );
  }

  factory WordEntry.fromMap(Map<String, Object?> row) {
    return WordEntry(
      word: _asString(row['word']) ?? '',
      position: _asInt(row['position']) ?? 0,
      phonetic: _asString(row['phonetic']),
      meaning: _asString(row['meaning']),
      example: _asString(row['example']),
      note: _asString(row['note']),
      aiExplanation: _asString(row['ai_explanation']),
      aiDiagram: _asString(row['ai_diagram']),
      meaningWord: _asString(row['meaning_word']),
      grammarNote: _asString(row['grammar_note']),
    );
  }
}

class SubjectPack {
  const SubjectPack({
    required this.type,
    required this.name,
    this.description,
    required this.words,
  });

  final String type;
  final String name;
  final String? description;
  final List<WordEntry> words;
}

class Deck {
  const Deck({
    required this.id,
    required this.type,
    required this.fileName,
    required this.name,
    this.description,
    required this.wordCount,
    required this.missingMeanings,
    required this.firstWords,
  });

  final int id;
  final String type;
  final String fileName;
  final String name;
  final String? description;
  final int wordCount;
  final int missingMeanings;
  final List<String> firstWords;

  String get displayName => name.trim().isEmpty ? fileName.replaceAll(RegExp(r'\.json$'), '') : name;
}

class Subject {
  const Subject({required this.type, required this.decks});

  final String type;
  final List<Deck> decks;

  int get wordCount => decks.fold(0, (sum, deck) => sum + deck.wordCount);
  String get displayName => subjectDisplayName(type);
}

class WordWindow {
  const WordWindow({
    required this.startIndex,
    required this.words,
    required this.totalWords,
  });

  final int startIndex;
  final List<WordEntry> words;
  final int totalWords;

  int get endIndex => startIndex + words.length;
}

class RecentWordEntry {
  const RecentWordEntry({
    required this.wordIndex,
    required this.word,
    required this.visitedAt,
  });

  final int wordIndex;
  final String word;
  final int visitedAt;
}

class BookmarkEntry {
  const BookmarkEntry({
    required this.type,
    required this.fileName,
    required this.wordIndex,
    required this.word,
    this.createdAt = 0,
  });

  final String type;
  final String fileName;
  final int wordIndex;
  final String word;
  final int createdAt;
}

class SearchResult {
  const SearchResult({
    required this.position,
    required this.word,
    this.meaningWord,
    this.meaning,
  });

  final int position;
  final String word;
  final String? meaningWord;
  final String? meaning;
}

class DiagramCommand {
  const DiagramCommand(this.type, this.data);
  final String type;
  final Map<String, dynamic> data;

  double? number(String key) {
    final value = data[key];
    if (value is num) return value.toDouble();
    if (value is String) return double.tryParse(value);
    return null;
  }

  bool boolean(String key, {bool fallback = false}) {
    final value = data[key];
    return value is bool ? value : fallback;
  }

  String? string(String key) {
    final value = data[key];
    return value is String ? value : null;
  }
}

class DiagramSpec {
  const DiagramSpec({
    required this.xMin,
    required this.xMax,
    required this.yMin,
    required this.yMax,
    required this.showAxes,
    required this.showGrid,
    required this.commands,
  });

  final double xMin;
  final double xMax;
  final double yMin;
  final double yMax;
  final bool showAxes;
  final bool showGrid;
  final List<DiagramCommand> commands;

  factory DiagramSpec.fromJson(Map<String, dynamic> json) {
    var xMin = _double(json['xMin']) ?? -5;
    var xMax = _double(json['xMax']) ?? 5;
    var yMin = _double(json['yMin']) ?? -5;
    var yMax = _double(json['yMax']) ?? 5;
    if (xMax <= xMin) {
      xMin = -5;
      xMax = 5;
    }
    if (yMax <= yMin) {
      yMin = -5;
      yMax = 5;
    }
    final commands = <DiagramCommand>[];
    final rawCommands = json['commands'];
    if (rawCommands is List) {
      for (final raw in rawCommands) {
        if (raw is! Map) continue;
        final map = Map<String, dynamic>.from(raw);
        final type = map['type'];
        if (type is String && type.trim().isNotEmpty) {
          commands.add(DiagramCommand(type.trim().toLowerCase(), map));
        }
      }
    }
    return DiagramSpec(
      xMin: xMin,
      xMax: xMax,
      yMin: yMin,
      yMax: yMax,
      showAxes: _bool(json['showAxes']) ?? true,
      showGrid: _bool(json['showGrid']) ?? false,
      commands: commands,
    );
  }

  Map<String, dynamic> toJson() => {
        'xMin': xMin,
        'xMax': xMax,
        'yMin': yMin,
        'yMax': yMax,
        'showAxes': showAxes,
        'showGrid': showGrid,
        'commands': [
          for (final command in commands)
            {
              ...Map<String, dynamic>.from(command.data),
              'type': command.type,
            },
        ],
      };

  static DiagramSpec? parse(String? raw) {
    final text = raw?.trim() ?? '';
    if (text.isEmpty) return null;
    try {
      final decoded = jsonDecode(text);
      if (decoded is! Map) return null;
      return DiagramSpec.fromJson(Map<String, dynamic>.from(decoded));
    } catch (_) {
      return null;
    }
  }
}

Map<String, dynamic>? _map(Object? value) {
  if (value is Map) return Map<String, dynamic>.from(value);
  return null;
}

String? _string(Object? value) {
  if (value is String) return value;
  if (value is num || value is bool) return value.toString();
  return null;
}

String? _asString(Object? value) {
  if (value == null) return null;
  final text = value.toString();
  return text.isEmpty ? null : text;
}

int? _int(Object? value) {
  if (value is int) return value;
  if (value is num) return value.toInt();
  if (value is String) return int.tryParse(value);
  return null;
}

int? _asInt(Object? value) => _int(value);

double? _double(Object? value) {
  if (value is num) return value.toDouble();
  if (value is String) return double.tryParse(value);
  return null;
}

bool? _bool(Object? value) {
  if (value is bool) return value;
  if (value is num) return value != 0;
  if (value is String) {
    final normalized = value.toLowerCase();
    if (normalized == 'true') return true;
    if (normalized == 'false') return false;
  }
  return null;
}
