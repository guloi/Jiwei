import 'appearance.dart';
import 'defaults.dart';
import 'feature_flags.dart';
import 'json_helpers.dart';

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
      targetLanguage: jsonString(json['targetLanguage']) ?? 'zh-Hans',
      model: jsonString(json['model']) ?? defaultTranslatorModel,
      customPrompt: jsonString(json['customPrompt']) ?? '',
      useCustomPrompt: jsonBool(json['useCustomPrompt']) ?? false,
      explainPrompt: jsonString(json['explainPrompt']) ?? '',
      useExplainPrompt: jsonBool(json['useExplainPrompt']) ?? false,
      meaningPrompt: jsonString(json['meaningPrompt']) ?? '',
      useMeaningPrompt: jsonBool(json['useMeaningPrompt']) ?? false,
      notePrompt: jsonString(json['notePrompt']) ?? '',
      useNotePrompt: jsonBool(json['useNotePrompt']) ?? false,
      grammarPrompt: jsonString(json['grammarPrompt']) ?? '',
      useGrammarPrompt: jsonBool(json['useGrammarPrompt']) ?? false,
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
      baseUrl: jsonString(json['baseUrl']) ?? '',
      model: jsonString(json['model']) ?? '',
      apiKey: jsonString(json['apiKey']) ?? '',
      systemPrompt: jsonString(json['systemPrompt']) ?? defaultAiPrompt,
      explanationMode: ExplanationMode.fromWire(jsonString(json['explanationMode'])),
      customPrompt: jsonString(json['customPrompt']) ?? '',
      answerMode: AiAnswerMode.fromWire(jsonString(json['answerMode'])),
      explainSource: AiExplainSource.fromWire(jsonString(json['explainSource'])),
    );
  }
}

class SpeechSettings {
  const SpeechSettings({this.voice = ''});
  final String voice;

  SpeechSettings copyWith({String? voice}) => SpeechSettings(voice: voice ?? this.voice);

  Map<String, dynamic> toJson() => {'voice': voice};
  factory SpeechSettings.fromJson(Map<String, dynamic> json) {
    return SpeechSettings(voice: jsonString(json['voice']) ?? '');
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
    final rawFeatures = jsonObject(json['features']);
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
        jsonObject(json['appearance']) ?? const <String, dynamic>{},
      ),
      features: features,
      translator: TranslatorSettings.fromJson(
        jsonObject(json['translator']) ?? const <String, dynamic>{},
      ),
      ai: AiSettings.fromJson(
        jsonObject(json['ai']) ?? const <String, dynamic>{},
      ),
      speech: SpeechSettings.fromJson(
        jsonObject(json['speech']) ?? const <String, dynamic>{},
      ),
    );
  }
}
