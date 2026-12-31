part of '../app_database.dart';

extension AppDatabaseProgress on AppDatabase {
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
}
