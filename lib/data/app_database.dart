import 'dart:io';

import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';
import 'package:sqflite/sqflite.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';

import 'models.dart';
import 'subject_parser.dart';

part 'app_database/settings_store.dart';
part 'app_database/library_store.dart';
part 'app_database/word_store.dart';
part 'app_database/progress_store.dart';
part 'app_database/bookmark_store.dart';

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
}
