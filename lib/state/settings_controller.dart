import 'dart:async';

import 'package:flutter/foundation.dart';

import '../data/app_database.dart';
import '../data/models.dart';
import '../data/settings_codec.dart';

class SettingsController extends ChangeNotifier {
  SettingsController(this._database);

  final AppDatabase _database;

  AppSettings _settings = const AppSettings().withAllFeatureDefaults();
  bool _loaded = false;

  AppSettings get settings => _settings;
  bool get loaded => _loaded;

  Future<void> load() async {
    AppSettings parsed = const AppSettings();
    try {
      final raw = await _database.readSettingsJson();
      if (raw != null && raw.trim().isNotEmpty) {
        parsed = SettingsCodec.decode(raw);
      }
    } catch (_) {
      parsed = const AppSettings();
    }
    _settings = SettingsCodec.migrateLegacyAiDefaults(parsed)
        .withAllFeatureDefaults();
    _loaded = true;
    notifyListeners();
    // Always write the normalised settings once, so first launch and legacy
    // migrations leave a complete row in SQLite.
    await _persist();
  }

  void update(AppSettings Function(AppSettings current) transform) {
    _settings = transform(_settings).withAllFeatureDefaults();
    notifyListeners();
    unawaited(_persist());
  }

  Future<void> importText(String text) async {
    final parsed = SettingsCodec.decode(text)
        .withAllFeatureDefaults();
    _settings = SettingsCodec.migrateLegacyAiDefaults(parsed);
    await _persist();
    notifyListeners();
  }

  String exportText() => SettingsCodec.encode(_settings);

  Future<void> _persist() async {
    try {
      await _database.writeSettingsJson(SettingsCodec.encode(_settings));
    } catch (_) {
      // Persistence is retried whenever the next settings change arrives.
    }
  }
}
