/// The app only ships the English subject for now.
String subjectDisplayName(String type) => type == 'english' ? '英语' : type;

class WordEntry {
  const WordEntry({
    required this.word,
    this.position = 0,
    this.phonetic,
    this.meaning,
    this.example,
    this.note,
    this.aiExplanation,
    this.aiDiagram,
    this.meaningWord,
    this.grammarNote,
  });

  final String word;
  final int position;
  final String? phonetic;
  final String? meaning;
  final String? example;
  final String? note;
  final String? aiExplanation;
  final String? aiDiagram;
  final String? meaningWord;
  final String? grammarNote;

  static const _unset = Object();

  WordEntry copyWith({
    String? word,
    int? position,
    Object? phonetic = _unset,
    Object? meaning = _unset,
    Object? example = _unset,
    Object? note = _unset,
    Object? aiExplanation = _unset,
    Object? aiDiagram = _unset,
    Object? meaningWord = _unset,
    Object? grammarNote = _unset,
  }) {
    return WordEntry(
      word: word ?? this.word,
      position: position ?? this.position,
      phonetic: identical(phonetic, _unset) ? this.phonetic : phonetic as String?,
      meaning: identical(meaning, _unset) ? this.meaning : meaning as String?,
      example: identical(example, _unset) ? this.example : example as String?,
      note: identical(note, _unset) ? this.note : note as String?,
      aiExplanation: identical(aiExplanation, _unset)
          ? this.aiExplanation
          : aiExplanation as String?,
      aiDiagram: identical(aiDiagram, _unset) ? this.aiDiagram : aiDiagram as String?,
      meaningWord:
          identical(meaningWord, _unset) ? this.meaningWord : meaningWord as String?,
      grammarNote:
          identical(grammarNote, _unset) ? this.grammarNote : grammarNote as String?,
    );
  }

  factory WordEntry.fromMap(Map<String, Object?> row) {
    return WordEntry(
      word: _asString(row['word']) ?? '',
      position: _asInt(row['position']) ?? 0,
      phonetic: _asString(row['phonetic']),
      meaning: _asString(row['meaning']),
      example: _asString(row['example']),
      note: _asString(row['note']),
      aiExplanation: _asString(row['ai_explanation']),
      aiDiagram: _asString(row['ai_diagram']),
      meaningWord: _asString(row['meaning_word']),
      grammarNote: _asString(row['grammar_note']),
    );
  }
}

class SubjectPack {
  const SubjectPack({
    required this.type,
    required this.name,
    this.description,
    required this.words,
  });

  final String type;
  final String name;
  final String? description;
  final List<WordEntry> words;
}

class Deck {
  const Deck({
    required this.id,
    required this.type,
    required this.fileName,
    required this.name,
    this.description,
    required this.wordCount,
    required this.missingMeanings,
    required this.firstWords,
  });

  final int id;
  final String type;
  final String fileName;
  final String name;
  final String? description;
  final int wordCount;
  final int missingMeanings;
  final List<String> firstWords;

  String get displayName => name.trim().isEmpty ? fileName.replaceAll(RegExp(r'\.json$'), '') : name;
}

class Subject {
  const Subject({required this.type, required this.decks});

  final String type;
  final List<Deck> decks;

  int get wordCount => decks.fold(0, (sum, deck) => sum + deck.wordCount);
  String get displayName => subjectDisplayName(type);
}

class WordWindow {
  const WordWindow({
    required this.startIndex,
    required this.words,
    required this.totalWords,
  });

  final int startIndex;
  final List<WordEntry> words;
  final int totalWords;

  int get endIndex => startIndex + words.length;
}

class RecentWordEntry {
  const RecentWordEntry({
    required this.wordIndex,
    required this.word,
    required this.visitedAt,
  });

  final int wordIndex;
  final String word;
  final int visitedAt;
}

class BookmarkEntry {
  const BookmarkEntry({
    required this.type,
    required this.fileName,
    required this.wordIndex,
    required this.word,
    this.createdAt = 0,
  });

  final String type;
  final String fileName;
  final int wordIndex;
  final String word;
  final int createdAt;
}

class SearchResult {
  const SearchResult({
    required this.position,
    required this.word,
    this.meaningWord,
    this.meaning,
  });

  final int position;
  final String word;
  final String? meaningWord;
  final String? meaning;
}

String? _asString(Object? value) {
  if (value == null) return null;
  final text = value.toString();
  return text.isEmpty ? null : text;
}

int? _asInt(Object? value) => _asIntImpl(value);

int? _asIntImpl(Object? value) {
  if (value is int) return value;
  if (value is num) return value.toInt();
  if (value is String) return int.tryParse(value);
  return null;
}
