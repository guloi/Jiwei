part of '../app_database.dart';

extension AppDatabaseSettings on AppDatabase {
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
}
