import 'dart:convert';
import 'dart:typed_data';

import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;

import '../data/app_database.dart';
import '../data/models.dart';
import '../data/subject_parser.dart';
import '../network/bilibili_translator.dart';
import 'settings_controller.dart';

class LibraryController extends ChangeNotifier {
  LibraryController(
    this._database,
    this._settings,
    this._translator,
    this._client,
  );

  final AppDatabase _database;
  final SettingsController _settings;
  final BilibiliTranslator _translator;
  final http.Client _client;

  List<Subject>? _subjects;
  bool _loading = true;

  List<Subject>? get subjects => _subjects;
  bool get loading => _loading;
  BilibiliTranslator get translator => _translator;

  Future<void> load() async {
    try {
      _subjects = await _database.loadLibrary();
    } catch (_) {
      _subjects = const [];
    }
    _loading = false;
    notifyListeners();
  }

  Future<void> refresh() async {
    _subjects = await _database.loadLibrary();
    _loading = false;
    notifyListeners();
  }

  Deck? findDeck(String type, String fileName) {
    final library = _subjects;
    if (library == null) return null;
    for (final subject in library) {
      if (subject.type != type) continue;
      for (final deck in subject.decks) {
        if (deck.fileName == fileName) return deck;
      }
    }
    return null;
  }

  Future<WordWindow> windowAt(
    String type,
    String fileName, {
    int start = 0,
    int count = 80,
  }) {
    return _database.windowAt(type, fileName, start, count);
  }

  Future<WordEntry?> wordAt(String type, String fileName, int position) {
    return _database.wordAt(type, fileName, position);
  }

  Future<List<SearchResult>> searchWords(
    String type,
    String fileName,
    String query,
  ) {
    return _database.searchWords(type, fileName, query);
  }

  Future<int> wordCount(String type, String fileName) {
    return _database.wordCount(type, fileName);
  }

  Future<Deck> importText(String text, String suggestedName) async {
    final baseName = SubjectParser.sanitizeFileName(suggestedName);
    final pack = SubjectParser.parse(text, baseName);
    final deck = await _database.importSubject(pack, baseName);
    await refresh();
    return deck;
  }

  Future<Deck> importUrl(String rawUrl) async {
    final trimmed = rawUrl.trim();
    final uri = Uri.tryParse(trimmed);
    if (uri == null || (uri.scheme != 'http' && uri.scheme != 'https')) {
      throw const FormatException('只支持 http/https 链接');
    }
    final text = await _downloadText(uri);
    var suggestedName = 'words';
    if (uri.pathSegments.isNotEmpty) {
      final last = uri.pathSegments.last;
      if (last.trim().isNotEmpty) suggestedName = last;
    }
    return importText(text, suggestedName);
  }

  Future<String> _downloadText(Uri uri) async {
    final response = await _client.get(
      uri,
      headers: const {
        'User-Agent': 'Jiwei',
        'Accept': 'application/json, text/plain, */*',
      },
    ).timeout(const Duration(seconds: 45));
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw Exception('下载失败（HTTP ${response.statusCode}）');
    }
    final Uint8List bytes = response.bodyBytes;
    if (bytes.length > 20 * 1024 * 1024) {
      throw Exception('文件太大，超过 20MB 限制');
    }
    var text = utf8.decode(bytes);
    if (text.startsWith('\uFEFF')) text = text.substring(1);
    return text;
  }

  Future<void> deleteDeck(String type, String fileName) async {
    await _database.deleteDeck(type, fileName);
    await refresh();
  }

  Future<int> translateMissing(
    String type,
    String fileName, {
    int? position,
  }) async {
    final targets = await _database.missingWords(
      type,
      fileName,
      position: position,
    );
    if (targets.isEmpty) return 0;
    final translations = await _translator.translate(
      [for (final target in targets) target.word],
      _settings.settings.translator,
    );
    final byPosition = <int, String>{};
    for (final target in targets) {
      final translated = translations[target.word];
      if (translated != null && translated.trim().isNotEmpty) {
        byPosition[target.position] = translated.trim();
      }
    }
    if (byPosition.isEmpty) return 0;
    final changed = await _database.applyMeanings(type, fileName, byPosition);
    if (changed > 0) await refresh();
    return changed;
  }

  Future<String> translateText(String text) {
    return _translator.translateText(text, _settings.settings.translator);
  }

  Future<String> translateWordMeaning(
    String word, {
    void Function(String delta)? onDelta,
  }) {
    return _translator.translateWordMeaning(
      word,
      _settings.settings.translator,
      onDelta: onDelta,
    );
  }

  Future<bool> setMeaningWord(
    String type,
    String fileName,
    int position,
    String value,
  ) {
    return _database.setMeaningWord(type, fileName, position, value);
  }

  Future<bool> setMeaning(
    String type,
    String fileName,
    int position,
    String value,
  ) async {
    final changed = await _database.setMeaning(type, fileName, position, value);
    if (changed) await refresh();
    return changed;
  }

  Future<bool> setNote(
    String type,
    String fileName,
    int position,
    String value,
  ) {
    return _database.setNote(type, fileName, position, value);
  }

  Future<bool> setGrammarNote(
    String type,
    String fileName,
    int position,
    String value,
  ) {
    return _database.setGrammarNote(type, fileName, position, value);
  }

  Future<bool> setAiExplanation(
    String type,
    String fileName,
    int position,
    String text,
    String? diagram,
  ) {
    return _database.setAiExplanation(type, fileName, position, text, diagram);
  }
}
