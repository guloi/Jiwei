import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:jiwei/data/models.dart';
import 'package:jiwei/data/settings_codec.dart';

void main() {
  group('SettingsCodec', () {
    test('round-trips settings and fills feature defaults', () {
      const settings = AppSettings(
        appearance: AppearanceSettings(
          themeMode: AppThemeMode.dark,
          colorSpec: ColorSpec.spec2026,
          colorStyle: ColorStyle.mono,
          accent: AccentPreset.custom,
          customAccent: 0xFF123456,
          dynamicColor: true,
        ),
        features: {'auto_translate': false},
        translator: TranslatorSettings(
          targetLanguage: 'ja',
          model: 'Index-Translate-2B',
          customPrompt: '只给词性',
          useCustomPrompt: true,
        ),
        ai: AiSettings(
          baseUrl: 'https://example.com/v1',
          model: 'chat-model',
          apiKey: 'secret',
          explanationMode: ExplanationMode.custom,
          customPrompt: '更短',
          answerMode: AiAnswerMode.client,
          explainSource: AiExplainSource.bilibili,
        ),
        speech: SpeechSettings(voice: 'en-US-JennyNeural'),
      );

      final decoded = SettingsCodec.decode(SettingsCodec.encode(settings));
      expect(decoded.appearance.themeMode, AppThemeMode.dark);
      expect(decoded.appearance.colorSpec, ColorSpec.spec2026);
      expect(decoded.appearance.colorStyle, ColorStyle.mono);
      expect(decoded.appearance.accent, AccentPreset.custom);
      expect(decoded.appearance.customAccent, 0xFF123456);
      expect(decoded.appearance.dynamicColor, true);
      expect(decoded.featureEnabled(FeatureFlag.autoTranslate), false);
      expect(decoded.featureEnabled(FeatureFlag.motion), true);
      expect(decoded.translator.targetLanguage, 'ja');
      expect(decoded.translator.model, 'Index-Translate-2B');
      expect(decoded.translator.useCustomPrompt, true);
      expect(decoded.ai.baseUrl, 'https://example.com/v1');
      expect(decoded.ai.apiKey, 'secret');
      expect(decoded.ai.explanationMode, ExplanationMode.custom);
      expect(decoded.ai.answerMode, AiAnswerMode.client);
      expect(decoded.ai.explainSource, AiExplainSource.bilibili);
      expect(decoded.speech.voice, 'en-US-JennyNeural');
    });

    test('migrates obsolete OpenAI defaults but keeps custom values', () {
      const oldDefaults = AppSettings(
        ai: AiSettings(
          baseUrl: SettingsCodec.legacyAiBaseUrl,
          model: SettingsCodec.legacyAiModel,
        ),
      );
      final migrated = SettingsCodec.migrateLegacyAiDefaults(oldDefaults);
      expect(migrated.ai.baseUrl, '');
      expect(migrated.ai.model, '');

      const custom = AppSettings(
        ai: AiSettings(
          baseUrl: 'https://my-proxy.example/v1',
          model: 'my-model',
        ),
      );
      final kept = SettingsCodec.migrateLegacyAiDefaults(custom);
      expect(kept.ai.baseUrl, 'https://my-proxy.example/v1');
      expect(kept.ai.model, 'my-model');
    });

    test('ignores unknown fields and rejects malformed input', () {
      final decoded = SettingsCodec.decode(
        jsonEncode({
          'unknown': true,
          'appearance': {'themeMode': 'DARK', 'unknown': 1},
          'features': {'auto_translate': false, 'unknown_feature': true},
        }),
      );
      expect(decoded.appearance.themeMode, AppThemeMode.dark);
      expect(decoded.featureEnabled(FeatureFlag.autoTranslate), false);
      expect(decoded.features.containsKey('unknown_feature'), false);

      expect(
        () => SettingsCodec.decode('[]'),
        throwsA(isA<FormatException>()),
      );
      expect(
        () => SettingsCodec.decode('{bad'),
        throwsA(isA<FormatException>()),
      );
    });
  });
}
