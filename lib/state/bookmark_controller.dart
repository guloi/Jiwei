import 'dart:async';

import 'package:flutter/foundation.dart';

import '../data/app_database.dart';
import '../data/models.dart';

class BookmarkController extends ChangeNotifier {
  BookmarkController(this._database);

  final AppDatabase _database;
  List<BookmarkEntry> _bookmarks = [];

  List<BookmarkEntry> get bookmarks => _bookmarks;

  Future<void> load() async {
    _bookmarks = await _database.loadBookmarks();
    notifyListeners();
  }

  bool isBookmarked(String type, String fileName, int wordIndex) {
    return _bookmarks.any(
      (entry) =>
          entry.type == type &&
          entry.fileName == fileName &&
          entry.wordIndex == wordIndex,
    );
  }

  List<BookmarkEntry> forDeck(String type, String fileName) {
    final result = _bookmarks
        .where((entry) => entry.type == type && entry.fileName == fileName)
        .toList();
    result.sort((a, b) => a.wordIndex.compareTo(b.wordIndex));
    return result;
  }

  void toggle(String type, String fileName, int wordIndex, String word) {
    if (isBookmarked(type, fileName, wordIndex)) {
      remove(type, fileName, wordIndex);
      return;
    }
    final entry = BookmarkEntry(
      type: type,
      fileName: fileName,
      wordIndex: wordIndex,
      word: word,
      createdAt: DateTime.now().millisecondsSinceEpoch,
    );
    _bookmarks = [entry, ..._bookmarks];
    notifyListeners();
    unawaited(_save(entry));
  }

  Future<void> _save(BookmarkEntry entry) async {
    try {
      await _database.saveBookmark(entry);
    } catch (_) {
      // The in-memory state remains useful; retry on the next toggle.
    }
  }

  void remove(String type, String fileName, int wordIndex) {
    if (!isBookmarked(type, fileName, wordIndex)) return;
    _bookmarks = _bookmarks
        .where(
          (entry) =>
              !(entry.type == type &&
                  entry.fileName == fileName &&
                  entry.wordIndex == wordIndex),
        )
        .toList();
    notifyListeners();
    unawaited(_delete(type, fileName, wordIndex));
  }

  Future<void> _delete(String type, String fileName, int wordIndex) async {
    try {
      await _database.deleteBookmark(type, fileName, wordIndex);
    } catch (_) {
      // Best effort.
    }
  }

  void onDeckDeleted(String type, String fileName) {
    final before = _bookmarks.length;
    _bookmarks = _bookmarks
        .where(
          (entry) => !(entry.type == type && entry.fileName == fileName),
        )
        .toList();
    if (_bookmarks.length != before) notifyListeners();
  }
}
