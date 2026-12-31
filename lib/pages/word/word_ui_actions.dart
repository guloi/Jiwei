part of '../word_page.dart';

mixin _WordUiActions on _WordAiActions {
  void _startDictation() {
    _dictationController.clear();
    setState(() {
      _dictationActive = true;
      _dictationRevealed = false;
      _dictationResult = 0;
    });
  }

  void _checkDictation() {
    final word = _word;
    if (word == null) return;
    final input = _dictationController.text.trim();
    if (input.isEmpty) return;
    setState(() {
      _dictationResult =
          input.toLowerCase() == word.word.trim().toLowerCase() ? 1 : 2;
      _dictationRevealed = true;
    });
  }

  void _revealDictation() {
    setState(() {
      _dictationResult = 0;
      _dictationRevealed = true;
    });
  }

  void _resetDictation() {
    _dictationController.clear();
    setState(() {
      _dictationActive = false;
      _dictationRevealed = false;
      _dictationResult = 0;
    });
  }

  void _retryDictation() {
    _dictationController.clear();
    setState(() {
      _dictationRevealed = false;
      _dictationResult = 0;
    });
  }

  Future<void> _openGrammarSheet() async {
    final word = _word;
    if (word == null) return;
    await showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      backgroundColor: Colors.transparent,
      builder: (context) => GrammarNoteSheet(
        type: widget.type,
        fileName: widget.fileName,
        word: word,
        onSaved: (text) {
          if (!mounted) return;
          setState(() => _word = _word?.copyWith(grammarNote: text));
        },
      ),
    );
    if (!mounted) return;
    await _reloadWord();
  }

  void _openPromptEditor(PromptKind kind) {
    showDialog<void>(
      context: context,
      builder: (_) => TranslatorPromptDialog(kind: kind),
    );
  }

  void _openSearch() {
    Navigator.of(context).pushNamed(
      AppRoutes.search,
      arguments: SearchRouteArguments(widget.type, widget.fileName),
    );
  }

  void _navigateWord(int index) {
    if (index < 0) return;
    Navigator.of(context).pushReplacementNamed(
      AppRoutes.word,
      arguments: WordRouteArguments(widget.type, widget.fileName, index),
    );
  }
}
