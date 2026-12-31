import 'dart:io';

import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';
import 'package:sqflite/sqflite.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';

import 'models.dart';
import 'subject_parser.dart';

/// All app-owned data lives in a single SQLite database.
/// Import/export JSON is still supported, but it is never the storage backend.
class AppDatabase {
  AppDatabase._(this._db);

  final Database _db;

  static const _schemaVersion = 1;
  static const databaseName = 'jiwei.db';

  static Future<AppDatabase> open() async {
    late final Database database;
    if (Platform.isAndroid || Platform.isIOS) {
      final factory = databaseFactorySqflitePlugin;
      final path = p.join(await factory.getDatabasesPath(), databaseName);
      database = await factory.openDatabase(
        path,
        options: OpenDatabaseOptions(
          version: _schemaVersion,
          onConfigure: _configure,
          onCreate: _createSchema,
        ),
      );
    } else {
      sqfliteFfiInit();
      final directory = await getApplicationSupportDirectory();
      final path = p.join(directory.path, databaseName);
      database = await databaseFactoryFfi.openDatabase(
        path,
        options: OpenDatabaseOptions(
          version: _schemaVersion,
          onConfigure: _configure,
          onCreate: _createSchema,
        ),
      );
    }
    return AppDatabase._(database);
  }

  /// Used by tests (and optionally other entrypoints) to inject a database
  /// factory without depending on platform channels.
  static Future<AppDatabase> openWithFactory({
    required DatabaseFactory factory,
    required String path,
    bool singleInstance = true,
  }) async {
    final database = await factory.openDatabase(
      path,
      options: OpenDatabaseOptions(
        version: _schemaVersion,
        onConfigure: _configure,
        onCreate: _createSchema,
        singleInstance: singleInstance,
      ),
    );
    return AppDatabase._(database);
  }

  static Future<void> _configure(Database db) async {
    await db.execute('PRAGMA foreign_keys = ON');
  }

  static Future<void> _createSchema(Database db, int version) async {
    await db.execute('''
      CREATE TABLE decks (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        type TEXT NOT NULL,
        file_name TEXT NOT NULL,
        name TEXT NOT NULL,
        description TEXT,
        created_at INTEGER NOT NULL,
        updated_at INTEGER NOT NULL,
        UNIQUE(type, file_name)
      )
    ''');
    await db.execute('''
      CREATE TABLE words (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        deck_id INTEGER NOT NULL REFERENCES decks(id) ON DELETE CASCADE,
        position INTEGER NOT NULL,
        word TEXT NOT NULL,
        phonetic TEXT,
        meaning TEXT,
        example TEXT,
        note TEXT,
        ai_explanation TEXT,
        ai_diagram TEXT,
        meaning_word TEXT,
        grammar_note TEXT,
        UNIQUE(deck_id, position)
      )
    ''');
    await db.execute('CREATE INDEX idx_words_word ON words(word)');
    await db.execute('CREATE INDEX idx_words_deck ON words(deck_id, position)');
    await db.execute('''
      CREATE TABLE settings (
        id INTEGER PRIMARY KEY CHECK (id = 1),
        data TEXT NOT NULL
      )
    ''');
    await db.execute('''
      CREATE TABLE progress (
        type TEXT NOT NULL,
        file_name TEXT NOT NULL,
        last_index INTEGER NOT NULL,
        PRIMARY KEY(type, file_name)
      )
    ''');
    await db.execute('''
      CREATE TABLE history (
        type TEXT NOT NULL,
        file_name TEXT NOT NULL,
        word_index INTEGER NOT NULL,
        word TEXT NOT NULL DEFAULT '',
        visited_at INTEGER NOT NULL,
        PRIMARY KEY(type, file_name, word_index)
      )
    ''');
    await db.execute('''
      CREATE TABLE bookmarks (
        type TEXT NOT NULL,
        file_name TEXT NOT NULL,
        word_index INTEGER NOT NULL,
        word TEXT NOT NULL,
        created_at INTEGER NOT NULL,
        PRIMARY KEY(type, file_name, word_index)
      )
    ''');
  }

  Future<void> close() => _db.close();

  // ---------------------------------------------------------------------------
  // Settings
  // ---------------------------------------------------------------------------

  Future<String?> readSettingsJson() async {
    final rows = await _db.query(
      'settings',
      columns: ['data'],
      where: 'id = 1',
      limit: 1,
    );
    if (rows.isEmpty) return null;
    return rows.first['data'] as String?;
  }

  Future<void> writeSettingsJson(String json) async {
    await _db.insert(
      'settings',
      {'id': 1, 'data': json},
      conflictAlgorithm: ConflictAlgorithm.replace,
    );
  }

  // ---------------------------------------------------------------------------
  // Library
  // ---------------------------------------------------------------------------

  Future<List<Subject>> loadLibrary() async {
    final rows = await _db.rawQuery('''
      SELECT d.id, d.type, d.file_name, d.name, d.description,
             COUNT(w.id) AS word_count,
             COALESCE(SUM(CASE WHEN w.meaning IS NULL OR TRIM(w.meaning) = ''
                               THEN 1 ELSE 0 END), 0) AS missing_meanings
      FROM decks d
      LEFT JOIN words w ON w.deck_id = d.id
      WHERE d.type = 'english'
      GROUP BY d.id
      ORDER BY LOWER(d.name), d.file_name
    ''');
    final grouped = <String, List<Deck>>{};
    for (final row in rows) {
      final deck = await _deckFromRow(row);
      grouped.putIfAbsent(deck.type, () => []).add(deck);
    }
    return [
      for (final entry in grouped.entries)
        Subject(type: entry.key, decks: entry.value),
    ];
  }

  Future<Deck?> findDeck(String type, String fileName) async {
    final rows = await _db.rawQuery('''
      SELECT d.id, d.type, d.file_name, d.name, d.description,
             COUNT(w.id) AS word_count,
             COALESCE(SUM(CASE WHEN w.meaning IS NULL OR TRIM(w.meaning) = ''
                               THEN 1 ELSE 0 END), 0) AS missing_meanings
      FROM decks d
      LEFT JOIN words w ON w.deck_id = d.id
      WHERE d.type = ? AND d.file_name = ?
      GROUP BY d.id
      LIMIT 1
    ''', [type, fileName]);
    if (rows.isEmpty) return null;
    return _deckFromRow(rows.first);
  }

  Future<Deck> _deckFromRow(Map<String, Object?> row) async {
    final id = row['id'] as int;
    final firstRows = await _db.query(
      'words',
      columns: ['word'],
      where: 'deck_id = ?',
      whereArgs: [id],
      orderBy: 'position',
      limit: 5,
    );
    return Deck(
      id: id,
      type: row['type'] as String? ?? 'english',
      fileName: row['file_name'] as String? ?? '',
      name: row['name'] as String? ?? '',
      description: row['description'] as String?,
      wordCount: (row['word_count'] as num?)?.toInt() ?? 0,
      missingMeanings: (row['missing_meanings'] as num?)?.toInt() ?? 0,
      firstWords: [
        for (final first in firstRows) first['word'] as String? ?? '',
      ],
    );
  }

  Future<String> uniqueFileName(String type, String baseName) async {
    final rows = await _db.query(
      'decks',
      columns: ['file_name'],
      where: 'type = ?',
      whereArgs: [type],
    );
    final existing = {
      for (final row in rows) (row['file_name'] as String? ?? '').toLowerCase(),
    };
    final base = SubjectParser.sanitizeFileName(baseName);
    var index = 1;
    while (true) {
      final suffix = index == 1 ? '' : '-$index';
      final candidate = '$base$suffix.json';
      if (!existing.contains(candidate.toLowerCase())) return candidate;
      index++;
    }
  }

  Future<Deck> importSubject(SubjectPack pack, String suggestedName) async {
    final type = SubjectParser.normalizeType(pack.type);
    final fileName = await uniqueFileName(type, suggestedName);
    final now = DateTime.now().millisecondsSinceEpoch;
    final id = await _db.transaction((txn) async {
      final deckId = await txn.insert('decks', {
        'type': type,
        'file_name': fileName,
        'name': pack.name.trim().isEmpty ? fileName : pack.name.trim(),
        'description': pack.description,
        'created_at': now,
        'updated_at': now,
      });
      final batch = txn.batch();
      for (var index = 0; index < pack.words.length; index++) {
        final entry = pack.words[index];
        batch.insert('words', {
          'deck_id': deckId,
          'position': index,
          'word': entry.word,
          'phonetic': entry.phonetic,
          'meaning': entry.meaning,
          'example': entry.example,
          'note': entry.note,
          'ai_explanation': entry.aiExplanation,
          'ai_diagram': entry.aiDiagram,
          'meaning_word': entry.meaningWord,
          'grammar_note': entry.grammarNote,
        });
      }
      await batch.commit(noResult: true);
      return deckId;
    });
    final deck = await findDeck(type, fileName);
    if (deck == null || deck.id != id) {
      throw StateError('导入后无法读取词集');
    }
    return deck;
  }

  Future<void> deleteDeck(String type, String fileName) async {
    await _db.transaction((txn) async {
      await txn.delete('progress', where: 'type = ? AND file_name = ?', whereArgs: [type, fileName]);
      await txn.delete('history', where: 'type = ? AND file_name = ?', whereArgs: [type, fileName]);
      await txn.delete('bookmarks', where: 'type = ? AND file_name = ?', whereArgs: [type, fileName]);
      await txn.delete('decks', where: 'type = ? AND file_name = ?', whereArgs: [type, fileName]);
    });
  }

  // ---------------------------------------------------------------------------
  // Words
  // ---------------------------------------------------------------------------

  Future<int> wordCount(String type, String fileName) async {
    final rows = await _db.rawQuery('''
      SELECT COUNT(w.id) AS count
      FROM words w JOIN decks d ON d.id = w.deck_id
      WHERE d.type = ? AND d.file_name = ?
    ''', [type, fileName]);
    return (rows.first['count'] as num?)?.toInt() ?? 0;
  }

  Future<WordWindow> windowAt(
    String type,
    String fileName,
    int start,
    int count,
  ) async {
    final total = await wordCount(type, fileName);
    final safeStart = start < 0 ? 0 : (start > total ? total : start);
    final remaining = total - safeStart;
    final safeCount = count < 0 ? 0 : (count > remaining ? remaining : count);
    if (safeCount <= 0) {
      return WordWindow(startIndex: safeStart, words: const [], totalWords: total);
    }
    final rows = await _db.rawQuery('''
      SELECT w.position, w.word, w.phonetic, w.meaning, w.example, w.note,
             w.ai_explanation, w.ai_diagram, w.meaning_word, w.grammar_note
      FROM words w JOIN decks d ON d.id = w.deck_id
      WHERE d.type = ? AND d.file_name = ?
      ORDER BY w.position
      LIMIT ? OFFSET ?
    ''', [type, fileName, safeCount, safeStart]);
    return WordWindow(
      startIndex: safeStart,
      words: [for (final row in rows) WordEntry.fromMap(row)],
      totalWords: total,
    );
  }

  Future<WordEntry?> wordAt(String type, String fileName, int position) async {
    final rows = await _db.rawQuery('''
      SELECT w.position, w.word, w.phonetic, w.meaning, w.example, w.note,
             w.ai_explanation, w.ai_diagram, w.meaning_word, w.grammar_note
      FROM words w JOIN decks d ON d.id = w.deck_id
      WHERE d.type = ? AND d.file_name = ? AND w.position = ?
      LIMIT 1
    ''', [type, fileName, position]);
    if (rows.isEmpty) return null;
    return WordEntry.fromMap(rows.first);
  }

  Future<List<WordEntry>> missingWords(
    String type,
    String fileName, {
    int? position,
  }) async {
    final args = <Object?>[type, fileName];
    var extra = '';
    if (position != null) {
      extra = ' AND w.position = ?';
      args.add(position);
    }
    final rows = await _db.rawQuery('''
      SELECT w.position, w.word
      FROM words w JOIN decks d ON d.id = w.deck_id
      WHERE d.type = ? AND d.file_name = ?
        AND (w.meaning IS NULL OR TRIM(w.meaning) = '')$extra
      ORDER BY w.position
    ''', args);
    return [
      for (final row in rows)
        WordEntry(
          position: (row['position'] as num?)?.toInt() ?? 0,
          word: row['word'] as String? ?? '',
        ),
    ];
  }

  Future<int> applyMeanings(
    String type,
    String fileName,
    Map<int, String> translations,
  ) async {
    if (translations.isEmpty) return 0;
    return _db.transaction((txn) async {
      final deckRows = await txn.query(
        'decks',
        columns: ['id'],
        where: 'type = ? AND file_name = ?',
        whereArgs: [type, fileName],
        limit: 1,
      );
      if (deckRows.isEmpty) return 0;
      final deckId = deckRows.first['id'] as int;
      final batch = txn.batch();
      translations.forEach((position, value) {
        batch.update(
          'words',
          {'meaning': value.trim()},
          where: "deck_id = ? AND position = ? AND (meaning IS NULL OR TRIM(meaning) = '')",
          whereArgs: [deckId, position],
        );
      });
      final results = await batch.commit();
      return results.whereType<int>().where((count) => count > 0).length;
    });
  }

  Future<bool> updateWordFields(
    String type,
    String fileName,
    int position,
    Map<String, Object?> values,
  ) async {
    if (values.isEmpty) return false;
    final rows = await _db.query(
      'decks',
      columns: ['id'],
      where: 'type = ? AND file_name = ?',
      whereArgs: [type, fileName],
      limit: 1,
    );
    if (rows.isEmpty) return false;
    final deckId = rows.first['id'] as int;
    final changed = await _db.update(
      'words',
      values,
      where: 'deck_id = ? AND position = ?',
      whereArgs: [deckId, position],
    );
    if (changed > 0) {
      await _db.update(
        'decks',
        {'updated_at': DateTime.now().millisecondsSinceEpoch},
        where: 'id = ?',
        whereArgs: [deckId],
      );
    }
    return changed > 0;
  }

  Future<bool> setMeaningWord(
    String type,
    String fileName,
    int position,
    String value,
  ) {
    return updateWordFields(type, fileName, position, {
      'meaning_word': value.trim().isEmpty ? null : value.trim(),
    });
  }

  Future<bool> setMeaning(
    String type,
    String fileName,
    int position,
    String value,
  ) {
    return updateWordFields(type, fileName, position, {
      'meaning': value.trim().isEmpty ? null : value.trim(),
    });
  }

  Future<bool> setNote(
    String type,
    String fileName,
    int position,
    String value,
  ) {
    return updateWordFields(type, fileName, position, {
      'note': value.trim().isEmpty ? null : value.trim(),
    });
  }

  Future<bool> setGrammarNote(
    String type,
    String fileName,
    int position,
    String value,
  ) {
    return updateWordFields(type, fileName, position, {
      'grammar_note': value.trim().isEmpty ? null : value.trim(),
    });
  }

  Future<bool> setAiExplanation(
    String type,
    String fileName,
    int position,
    String text,
    String? diagram,
  ) {
    final trimmedDiagram = diagram?.trim();
    return updateWordFields(type, fileName, position, {
      'ai_explanation': text.trim().isEmpty ? null : text.trim(),
      'ai_diagram': trimmedDiagram == null || trimmedDiagram.isEmpty
          ? null
          : trimmedDiagram,
    });
  }

  Future<List<SearchResult>> searchWords(
    String type,
    String fileName,
    String query, {
    int limit = 200,
  }) async {
    final rows = await _db.rawQuery('''
      SELECT w.position, w.word, w.meaning_word, w.meaning
      FROM words w JOIN decks d ON d.id = w.deck_id
      WHERE d.type = ? AND d.file_name = ?
        AND (w.word LIKE ? ESCAPE '\\' OR COALESCE(w.meaning_word, '') LIKE ? ESCAPE '\\')
      ORDER BY w.position
      LIMIT ?
    ''', [type, fileName, '%$query%', '%$query%', limit]);
    return [
      for (final row in rows)
        SearchResult(
          position: (row['position'] as num?)?.toInt() ?? 0,
          word: row['word'] as String? ?? '',
          meaningWord: row['meaning_word'] as String?,
          meaning: row['meaning'] as String?,
        ),
    ];
  }

  // ---------------------------------------------------------------------------
  // Progress / history
  // ---------------------------------------------------------------------------

  Future<Map<String, int>> loadProgress() async {
    final rows = await _db.query('progress');
    return {
      for (final row in rows)
        '${row['type']}/${row['file_name']}': (row['last_index'] as num?)?.toInt() ?? 0,
    };
  }

  Future<Map<String, List<RecentWordEntry>>> loadHistory() async {
    final rows = await _db.query(
      'history',
      orderBy: 'visited_at DESC',
    );
    final result = <String, List<RecentWordEntry>>{};
    for (final row in rows) {
      final key = '${row['type']}/${row['file_name']}';
      result.putIfAbsent(key, () => []).add(
            RecentWordEntry(
              wordIndex: (row['word_index'] as num?)?.toInt() ?? 0,
              word: row['word'] as String? ?? '',
              visitedAt: (row['visited_at'] as num?)?.toInt() ?? 0,
            ),
          );
    }
    return result;
  }

  Future<void> saveProgress(String type, String fileName, int index) async {
    await _db.insert(
      'progress',
      {'type': type, 'file_name': fileName, 'last_index': index},
      conflictAlgorithm: ConflictAlgorithm.replace,
    );
  }

  Future<void> saveHistory(
    String type,
    String fileName,
    int index,
    String word,
    int visitedAt,
  ) async {
    await _db.transaction((txn) async {
      await txn.insert(
        'history',
        {
          'type': type,
          'file_name': fileName,
          'word_index': index,
          'word': word,
          'visited_at': visitedAt,
        },
        conflictAlgorithm: ConflictAlgorithm.replace,
      );
      await txn.rawDelete('''
        DELETE FROM history
        WHERE type = ? AND file_name = ? AND word_index NOT IN (
          SELECT word_index FROM history
          WHERE type = ? AND file_name = ?
          ORDER BY visited_at DESC
          LIMIT 30
        )
      ''', [type, fileName, type, fileName]);
    });
  }

  Future<void> deleteHistoryEntry(String type, String fileName, int index) async {
    await _db.delete(
      'history',
      where: 'type = ? AND file_name = ? AND word_index = ?',
      whereArgs: [type, fileName, index],
    );
  }

  Future<void> clearHistory(String type, String fileName) async {
    await _db.delete(
      'history',
      where: 'type = ? AND file_name = ?',
      whereArgs: [type, fileName],
    );
  }

  Future<void> clearDeckState(String type, String fileName) async {
    await _db.delete(
      'progress',
      where: 'type = ? AND file_name = ?',
      whereArgs: [type, fileName],
    );
    await _db.delete(
      'history',
      where: 'type = ? AND file_name = ?',
      whereArgs: [type, fileName],
    );
    await _db.delete(
      'bookmarks',
      where: 'type = ? AND file_name = ?',
      whereArgs: [type, fileName],
    );
  }

  // ---------------------------------------------------------------------------
  // Bookmarks
  // ---------------------------------------------------------------------------

  Future<List<BookmarkEntry>> loadBookmarks() async {
    final rows = await _db.query('bookmarks', orderBy: 'created_at DESC');
    return [
      for (final row in rows)
        BookmarkEntry(
          type: row['type'] as String? ?? '',
          fileName: row['file_name'] as String? ?? '',
          wordIndex: (row['word_index'] as num?)?.toInt() ?? 0,
          word: row['word'] as String? ?? '',
          createdAt: (row['created_at'] as num?)?.toInt() ?? 0,
        ),
    ];
  }

  Future<void> saveBookmark(BookmarkEntry entry) async {
    await _db.insert(
      'bookmarks',
      {
        'type': entry.type,
        'file_name': entry.fileName,
        'word_index': entry.wordIndex,
        'word': entry.word,
        'created_at': entry.createdAt,
      },
      conflictAlgorithm: ConflictAlgorithm.replace,
    );
  }

  Future<void> deleteBookmark(String type, String fileName, int index) async {
    await _db.delete(
      'bookmarks',
      where: 'type = ? AND file_name = ? AND word_index = ?',
      whereArgs: [type, fileName, index],
    );
  }

  Future<void> deleteDeckBookmarks(String type, String fileName) async {
    await _db.delete(
      'bookmarks',
      where: 'type = ? AND file_name = ?',
      whereArgs: [type, fileName],
    );
  }
}
