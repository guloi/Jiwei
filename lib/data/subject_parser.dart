import 'dart:convert';

import 'models.dart';

/// Parses the public subject JSON format and normalises it into [SubjectPack].
class SubjectParser {
  static final RegExp _invalidChars = RegExp(r'[^\p{L}\p{N}._-]+', unicode: true);

  static SubjectPack parse(String text, String fallbackName) {
    dynamic decoded;
    try {
      decoded = jsonDecode(_stripBom(text));
    } catch (error) {
      throw FormatException('JSON 解析失败：$error');
    }
    if (decoded is! Map) {
      throw const FormatException('JSON 顶层必须是对象');
    }
    final root = Map<String, dynamic>.from(decoded);
    final type = normalizeType(_string(root['type']) ?? 'english');
    if (type != 'english') {
      throw const FormatException('目前只支持英语科目（type=english）');
    }
    final name = (_string(root['name']) ?? fallbackName).trim();
    final description = _string(root['description'])?.trim();

    final parsedWords = <WordEntry>[];
    final rawWords = root['words'];
    if (rawWords is List) {
      for (final element in rawWords) {
        final entry = _parseEntry(element);
        if (entry != null) parsedWords.add(entry);
      }
    } else if (root.containsKey('word')) {
      final entry = _parseEntry(root);
      if (entry != null) parsedWords.add(entry);
    } else {
      throw const FormatException('缺少 words 或 word 字段');
    }

    if (parsedWords.isEmpty) {
      throw const FormatException('没有任何有效的 word 条目');
    }
    return SubjectPack(
      type: type,
      name: name.isEmpty ? fallbackName : name,
      description: description == null || description.isEmpty ? null : description,
      words: parsedWords,
    );
  }

  static String encode(SubjectPack pack) {
    return const JsonEncoder.withIndent('  ').convert({
      'type': pack.type,
      'name': pack.name,
      'description': pack.description,
      'words': [
        for (final word in pack.words)
          {
            'word': word.word,
            if (word.phonetic != null) 'phonetic': word.phonetic,
            if (word.meaning != null) 'meaning': word.meaning,
            if (word.example != null) 'example': word.example,
            if (word.note != null) 'note': word.note,
            if (word.aiExplanation != null) 'aiExplanation': word.aiExplanation,
            if (word.aiDiagram != null) 'aiDiagram': word.aiDiagram,
            if (word.meaningWord != null) 'meaning-word': word.meaningWord,
            if (word.grammarNote != null) 'grammarNote': word.grammarNote,
          },
      ],
    });
  }

  static int countMissingMeanings(List<WordEntry> words) {
    return words.where((entry) => _isBlank(entry.meaning)).length;
  }

  static String normalizeType(String raw) {
    var normalized = raw.trim().toLowerCase().replaceAll(_invalidChars, '-');
    normalized = normalized.replaceAll(RegExp(r'^[-._]+|[-._]+$'), '');
    return normalized.isEmpty ? 'subject' : normalized;
  }

  static String sanitizeFileName(String raw) {
    var withoutSuffix = raw.trim();
    withoutSuffix = withoutSuffix.replaceFirst(
      RegExp(r'\.json$', caseSensitive: false),
      '',
    );
    final normalized = withoutSuffix.replaceAll(_invalidChars, '-');
    final trimmed = normalized.replaceAll(RegExp(r'^[-._]+|[-._]+$'), '');
    return trimmed.isEmpty ? 'words' : trimmed;
  }

  static WordEntry? _parseEntry(dynamic raw) {
    if (raw is String) {
      final word = raw.trim();
      return word.isEmpty ? null : WordEntry(word: word);
    }
    if (raw is! Map) return null;
    final obj = Map<String, dynamic>.from(raw);
    final word = _string(obj['word'])?.trim();
    if (word == null || word.isEmpty) return null;

    return WordEntry(
      word: word,
      phonetic:
          _string(obj['phonetic'])?.trim() ?? _string(obj['pronunciation'])?.trim(),
      meaning: _string(obj['meaning'])?.trim() ??
          _string(obj['translation'])?.trim() ??
          _string(obj['definition'])?.trim(),
      example: _string(obj['example'])?.trim() ?? _string(obj['sentence'])?.trim(),
      note: _string(obj['note'])?.trim() ?? _string(obj['remark'])?.trim(),
      aiExplanation: _string(obj['aiExplanation'])?.trim() ??
          _string(obj['explanation'])?.trim(),
      aiDiagram: _stringOrJson(obj['aiDiagram']) ?? _stringOrJson(obj['diagram']),
      meaningWord: _string(obj['meaning-word'])?.trim() ??
          _string(obj['meaningWord'])?.trim(),
      grammarNote: _string(obj['grammarNote'])?.trim() ??
          _string(obj['grammar-note'])?.trim() ??
          _string(obj['grammar'])?.trim(),
    );
  }

  static String? _stringOrJson(Object? value) {
    if (value == null) return null;
    if (value is String) {
      final trimmed = value.trim();
      return trimmed.isEmpty ? null : trimmed;
    }
    if (value is Map || value is List) {
      return jsonEncode(value);
    }
    return null;
  }

  static String? _string(Object? value) {
    return value is String ? value : null;
  }

  static bool _isBlank(String? value) => value == null || value.trim().isEmpty;

  static String _stripBom(String text) =>
      text.startsWith('\uFEFF') ? text.substring(1) : text;
}
