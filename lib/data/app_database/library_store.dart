part of '../app_database.dart';

extension AppDatabaseLibrary on AppDatabase {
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
}
