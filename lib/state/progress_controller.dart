import 'dart:async';

import 'package:flutter/foundation.dart';

import '../data/app_database.dart';
import '../data/models.dart';

String progressKey(String type, String fileName) => '$type/$fileName';

class ProgressController extends ChangeNotifier {
  ProgressController(this._database);

  final AppDatabase _database;
  Map<String, int> _lastWords = {};
  Map<String, List<RecentWordEntry>> _history = {};

  Map<String, int> get lastWords => _lastWords;
  Map<String, List<RecentWordEntry>> get history => _history;

  Future<void> load() async {
    _lastWords = await _database.loadProgress();
    _history = await _database.loadHistory();
    notifyListeners();
  }

  int? lastWord(String type, String fileName) =>
      _lastWords[progressKey(type, fileName)];

  List<RecentWordEntry> historyFor(String type, String fileName) =>
      _history[progressKey(type, fileName)] ?? const [];

  void record(String type, String fileName, int wordIndex, String word) {
    if (wordIndex < 0) return;
    final key = progressKey(type, fileName);
    var changed = false;
    if (_lastWords[key] != wordIndex) {
      _lastWords = {..._lastWords, key: wordIndex};
      changed = true;
    }
    final previous = _history[key] ?? const <RecentWordEntry>[];
    final now = DateTime.now().millisecondsSinceEpoch;
    final updated = <RecentWordEntry>[
      RecentWordEntry(
        wordIndex: wordIndex,
        word: word.trim(),
        visitedAt: now,
      ),
      ...previous.where((entry) => entry.wordIndex != wordIndex),
    ];
    if (updated.length > 30) {
      updated.removeRange(30, updated.length);
    }
    if (!_sameHistory(previous, updated)) {
      _history = {..._history, key: updated};
      changed = true;
    }
    if (changed) {
      notifyListeners();
      unawaited(_save(key, type, fileName, wordIndex, word, now));
    }
  }

  bool _sameHistory(List<RecentWordEntry> a, List<RecentWordEntry> b) {
    if (a.length != b.length) return false;
    for (var index = 0; index < a.length; index++) {
      if (a[index].wordIndex != b[index].wordIndex ||
          a[index].word != b[index].word ||
          a[index].visitedAt != b[index].visitedAt) {
        return false;
      }
    }
    return true;
  }

  Future<void> _save(
    String key,
    String type,
    String fileName,
    int index,
    String word,
    int visitedAt,
  ) async {
    try {
      await _database.saveProgress(type, fileName, index);
      await _database.saveHistory(type, fileName, index, word.trim(), visitedAt);
    } catch (_) {
      // The next visit writes the latest state again.
    }
  }

  void removeHistoryEntry(String type, String fileName, int wordIndex) {
    final key = progressKey(type, fileName);
    final previous = _history[key] ?? const <RecentWordEntry>[];
    final filtered =
        previous.where((entry) => entry.wordIndex != wordIndex).toList();
    if (filtered.length == previous.length) return;
    if (filtered.isEmpty) {
      _history = {..._history}..remove(key);
    } else {
      _history = {..._history, key: filtered};
    }
    notifyListeners();
    unawaited(_deleteHistory(type, fileName, wordIndex));
  }

  Future<void> _deleteHistory(String type, String fileName, int index) async {
    try {
      await _database.deleteHistoryEntry(type, fileName, index);
    } catch (_) {
      // Best effort; a later load will reconcile.
    }
  }

  void clearHistory(String type, String fileName) {
    final key = progressKey(type, fileName);
    if (!_history.containsKey(key)) return;
    _history = {..._history}..remove(key);
    notifyListeners();
    unawaited(_clearHistory(type, fileName));
  }

  Future<void> _clearHistory(String type, String fileName) async {
    try {
      await _database.clearHistory(type, fileName);
    } catch (_) {
      // Best effort.
    }
  }

  void onDeckDeleted(String type, String fileName) {
    final key = progressKey(type, fileName);
    _lastWords = {..._lastWords}..remove(key);
    _history = {..._history}..remove(key);
    notifyListeners();
  }
}
