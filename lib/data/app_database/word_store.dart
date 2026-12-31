part of '../app_database.dart';

extension AppDatabaseWords on AppDatabase {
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
}
