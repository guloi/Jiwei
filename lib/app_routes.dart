class AppRoutes {
  static const subject = '/subject';
  static const deck = '/deck';
  static const word = '/word';
  static const search = '/search';
}

class SubjectRouteArguments {
  const SubjectRouteArguments(this.type);
  final String type;
}

class DeckRouteArguments {
  const DeckRouteArguments(this.type, this.fileName);
  final String type;
  final String fileName;
}

class WordRouteArguments {
  const WordRouteArguments(this.type, this.fileName, this.wordIndex);
  final String type;
  final String fileName;
  final int wordIndex;
}

class SearchRouteArguments {
  const SearchRouteArguments(
    this.type,
    this.fileName, {
    this.bookmarkMode = false,
  });

  final String type;
  final String fileName;
  final bool bookmarkMode;
}
