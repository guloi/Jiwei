import 'dart:convert';

import 'models.dart';

/// JSON encoding for settings imported/exported by the user.
/// Internal persistence lives in SQLite; this format stays compatible with
/// the Android app's setting.json for backups and migrations.
class SettingsCodec {
  static const legacyAiBaseUrl = 'https://api.openai.com/v1';
  static const legacyAiModel = 'gpt-4o-mini';

  static String encode(AppSettings settings) {
    return const JsonEncoder.withIndent('  ').convert(settings.toJson());
  }

  static AppSettings decode(String text) {
    final clean = text.startsWith('\uFEFF') ? text.substring(1) : text;
    dynamic decoded;
    try {
      decoded = jsonDecode(clean);
    } catch (error) {
      throw FormatException('设置文件不是合法 JSON：$error');
    }
    if (decoded is! Map) {
      throw const FormatException('设置文件顶层必须是对象');
    }
    return AppSettings.fromJson(Map<String, dynamic>.from(decoded))
        .withAllFeatureDefaults();
  }

  /// Older versions prefilled OpenAI defaults. Clearing them on load keeps
  /// user-provided endpoints intact while removing obsolete defaults.
  static AppSettings migrateLegacyAiDefaults(AppSettings settings) {
    final ai = settings.ai;
    final migrated = ai.copyWith(
      baseUrl: ai.baseUrl.trim() == legacyAiBaseUrl ? '' : ai.baseUrl,
      model: ai.model.trim() == legacyAiModel ? '' : ai.model,
    );
    return ai.baseUrl == migrated.baseUrl && ai.model == migrated.model
        ? settings
        : settings.copyWith(ai: migrated);
  }
}
