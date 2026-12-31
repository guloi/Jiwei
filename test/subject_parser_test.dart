import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:jiwei/data/subject_parser.dart';

void main() {
  group('SubjectParser', () {
    test('parses strings, objects and compatibility aliases', () {
      final text = jsonEncode({
        'name': '测试词集',
        'description': '一份测试数据',
        'words': [
          'apple',
          {
            'word': 'apply',
            'pronunciation': '/əˈplaɪ/',
            'translation': '申请；应用',
            'sentence': 'Apply for the job.',
            'remark': 'apply for',
            'explanation': '已经生成的解释',
            'diagram': {
              'xMin': -1,
              'xMax': 1,
              'commands': [],
            },
            'meaningWord': 'v. 申请；应用',
            'grammar': 'verb',
          },
          {'word': ''},
        ],
      });
      final pack = SubjectParser.parse(text, 'fallback');

      expect(pack.type, 'english');
      expect(pack.name, '测试词集');
      expect(pack.description, '一份测试数据');
      expect(pack.words, hasLength(2));
      expect(pack.words.first.word, 'apple');
      final apply = pack.words[1];
      expect(apply.phonetic, '/əˈplaɪ/');
      expect(apply.meaning, '申请；应用');
      expect(apply.example, 'Apply for the job.');
      expect(apply.note, 'apply for');
      expect(apply.aiExplanation, '已经生成的解释');
      expect(apply.aiDiagram, contains('"xMin"'));
      expect(apply.meaningWord, 'v. 申请；应用');
      expect(apply.grammarNote, 'verb');
    });

    test('supports a single top-level word and falls back to the file name', () {
      final pack = SubjectParser.parse('{"word":"apple"}', '我的词');
      expect(pack.name, '我的词');
      expect(pack.words.single.word, 'apple');
    });

    test('rejects unsupported subjects and empty word lists', () {
      expect(
        () => SubjectParser.parse('{"type":"math","word":"x"}', 'x'),
        throwsFormatException,
      );
      expect(
        () => SubjectParser.parse('{"words":[]}', 'empty'),
        throwsFormatException,
      );
      expect(
        () => SubjectParser.parse('{"name":"empty"}', 'empty'),
        throwsFormatException,
      );
      expect(
        () => SubjectParser.parse('[]', 'x'),
        throwsFormatException,
      );
    });

    test('normalises types and file names', () {
      expect(SubjectParser.normalizeType(' English '), 'english');
      expect(SubjectParser.normalizeType('  my subject!! '), 'my-subject');
      expect(SubjectParser.sanitizeFileName(' My Words!.JSON '), 'My-Words');
      expect(SubjectParser.sanitizeFileName(''), 'words');
    });
  });
}
