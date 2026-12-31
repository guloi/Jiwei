part of '../app_database.dart';

extension AppDatabaseBookmarks on AppDatabase {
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
