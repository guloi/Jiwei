import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:jiwei/data/app_database.dart';
import 'package:jiwei/data/models.dart';
import 'package:jiwei/data/subject_parser.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';

void main() {
  setUpAll(sqfliteFfiInit);

  late AppDatabase database;

  setUp(() async {
    database = await AppDatabase.openWithFactory(
      factory: databaseFactoryFfi,
      path: inMemoryDatabasePath,
      singleInstance: false,
    );
  });

  tearDown(() async {
    await database.close();
  });

  test('stores a subject, window, updates, progress, and bookmarks in SQLite', () async {
    final pack = SubjectParser.parse(
      jsonEncode({
        'name': '测试词集',
        'description': 'SQLite 测试',
        'words': [
          {'word': 'apple', 'meaning-word': 'n. 苹果'},
          {'word': 'apply'},
        ],
      }),
      'test',
    );

    final deck = await database.importSubject(pack, 'test');
    expect(deck.wordCount, 2);
    expect(deck.missingMeanings, 2);
    expect(deck.fileName, 'test.json');
    expect((await database.loadLibrary()).single.type, 'english');

    final window = await database.windowAt('english', deck.fileName, 0, 80);
    expect(window.words.first.word, 'apple');
    expect(window.words.first.meaningWord, 'n. 苹果');

    final changed = await database.applyMeanings(
      'english',
      deck.fileName,
      {1: 'v. 申请；应用'},
    );
    expect(changed, 1);
    expect(
      (await database.wordAt('english', deck.fileName, 1))?.meaning,
      'v. 申请；应用',
    );
    expect(
      (await database.findDeck('english', deck.fileName))?.missingMeanings,
      1,
    );

    await database.setAiExplanation(
      'english',
      deck.fileName,
      0,
      'AI 解释',
      '{"xMin":-1,"xMax":1,"commands":[]}',
    );
    final explained = await database.wordAt('english', deck.fileName, 0);
    expect(explained?.aiExplanation, 'AI 解释');
    expect(explained?.aiDiagram, contains('xMin'));

    await database.saveProgress('english', deck.fileName, 1);
    await database.saveHistory(
      'english',
      deck.fileName,
      1,
      'apply',
      DateTime.now().millisecondsSinceEpoch,
    );
    expect(
      (await database.loadProgress())['english/${deck.fileName}'],
      1,
    );
    final history = await database.loadHistory();
    expect(history['english/${deck.fileName}']?.first.word, 'apply');

    await database.saveBookmark(
      BookmarkEntry(
        type: 'english',
        fileName: deck.fileName,
        wordIndex: 0,
        word: 'apple',
        createdAt: DateTime.now().millisecondsSinceEpoch,
      ),
    );
    expect(await database.loadBookmarks(), hasLength(1));

    await database.deleteDeck('english', deck.fileName);
    expect(await database.loadLibrary(), isEmpty);
    expect(await database.loadProgress(), isEmpty);
    expect(await database.loadHistory(), isEmpty);
    expect(await database.loadBookmarks(), isEmpty);
  });

  test('deduplicates imported file names with a numeric suffix', () async {
    final pack = SubjectParser.parse('{"words":["apple"]}', 'words');
    final first = await database.importSubject(pack, 'words');
    final second = await database.importSubject(pack, 'words');
    expect(first.fileName, 'words.json');
    expect(second.fileName, 'words-2.json');
  });
}
