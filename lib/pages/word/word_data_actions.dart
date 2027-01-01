part of '../word_page.dart';

mixin _WordDataActions on _WordState {
  Future<void> _loadWord({bool initial = false}) async {
    if (initial && !_loading && mounted) {
      setState(() => _loading = true);
    }
    try {
      final word = await context.read<LibraryController>().wordAt(
            widget.type,
            widget.fileName,
            widget.wordIndex,
          );
      if (!mounted) return;
      setState(() {
        _word = word;
        _loading = false;
        if (word == null) _error = '找不到这个词条';
      });
      if (word != null) {
        context.read<ProgressController>().record(
              widget.type,
              widget.fileName,
              widget.wordIndex,
              word.word,
            );
        if (initial) _maybeAutoTranslateMeaningWord(word);
      }
    } catch (error) {
      if (!mounted) return;
      setState(() {
        _loading = false;
        _error = readableMessage(error);
      });
    }
  }

  Future<void> _reloadWord() async {
    try {
      final word = await context.read<LibraryController>().wordAt(
            widget.type,
            widget.fileName,
            widget.wordIndex,
          );
      if (!mounted) return;
      setState(() => _word = word);
    } catch (error) {
      if (mounted) setState(() => _error = readableMessage(error));
    }
  }

  void _maybeAutoTranslateMeaningWord(WordEntry word) {
    final settings = context.read<SettingsController>().settings;
    if (!settings.featureEnabled(FeatureFlag.autoTranslate)) return;
    if (word.meaningWord?.trim().isNotEmpty ?? false) return;
    _translateMeaningWord(auto: true);
  }

  Future<void> _translateMeaningWord({bool auto = false}) async {
    final word = _word;
    if (word == null || _meaningWordLoading) return;
    final library = context.read<LibraryController>();
    setState(() {
      _meaningWordLoading = true;
      _meaningWordStreaming = '';
      _error = null;
    });
    final buffer = StringBuffer();
    try {
      final result = await library.translateWordMeaning(
        word.word,
        onDelta: (delta) {
          buffer.write(delta);
          if (!mounted || _word?.word != word.word) return;
          setState(() => _meaningWordStreaming = buffer.toString());
        },
      );
      if (!mounted) return;
      final value = result.trim();
      if (value.isNotEmpty) {
        await library.setMeaningWord(
          widget.type,
          widget.fileName,
          widget.wordIndex,
          value,
        );
        if (!mounted || _word?.word != word.word) return;
        setState(() {
          _word = _word?.copyWith(meaningWord: value);
          _meaningWordStreaming = null;
        });
      } else if (mounted) {
        setState(() => _meaningWordStreaming = null);
      }
    } catch (error) {
      if (mounted) {
        setState(() {
          _error =
              '${auto ? '自动翻译单词释义失败' : '重新翻译单词释义失败'}：${readableMessage(error)}';
          _meaningWordStreaming = null;
        });
      }
    } finally {
      if (mounted) {
        setState(() {
          _meaningWordLoading = false;
          _meaningWordStreaming = null;
        });
      }
    }
  }

  Future<void> _translateMissing() async {
    if (_translating) return;
    final library = context.read<LibraryController>();
    setState(() {
      _translating = true;
      _error = null;
    });
    try {
      await library.translateMissing(
        widget.type,
        widget.fileName,
        position: widget.wordIndex,
      );
      if (!mounted) return;
      await _reloadWord();
    } catch (error) {
      if (mounted) setState(() => _error = readableMessage(error));
    } finally {
      if (mounted) setState(() => _translating = false);
    }
  }

  Future<void> _translateMeaning() async {
    final word = _word;
    if (word == null || _translatingMeaning) return;
    final meaning = word.meaning?.trim() ?? '';
    if (meaning.isEmpty) {
      setState(() => _error = '这个单词还没有可翻译的英文释义');
      return;
    }
    final library = context.read<LibraryController>();
    setState(() {
      _translatingMeaning = true;
      _error = null;
    });
    try {
      final translated = await library.translateText(meaning);
      if (!mounted) return;
      setState(() {
        _meaningTranslation =
            translated.trim().isEmpty ? null : translated.trim();
      });
    } catch (error) {
      if (mounted) {
        setState(() => _error = '释义翻译失败：${readableMessage(error)}');
      }
    } finally {
      if (mounted) setState(() => _translatingMeaning = false);
    }
  }

  Future<void> _generateMeaning() async {
    final word = _word;
    if (word == null || _meaningGenerating) return;
    final library = context.read<LibraryController>();
    final settings = context.read<SettingsController>().settings;
    setState(() {
      _meaningGenerating = true;
      _meaningStreaming = '';
      _error = null;
    });
    final buffer = StringBuffer();
    try {
      final text = await library.translator.generateMeaning(
        word.word,
        word.meaning,
        settings.translator,
        onDelta: (delta) {
          buffer.write(delta);
          if (!mounted || _word?.word != word.word) return;
          setState(() => _meaningStreaming = buffer.toString());
        },
      );
      if (!mounted) return;
      final saved = await library.setMeaning(
        widget.type,
        widget.fileName,
        widget.wordIndex,
        text,
      );
      if (!mounted) return;
      if (saved) {
        setState(() {
          _word = _word?.copyWith(meaning: text);
          _meaningStreaming = null;
          _meaningTranslation = null;
        });
      } else {
        setState(() => _error = '释义写入失败');
      }
    } catch (error) {
      if (mounted) {
        setState(() {
          _meaningStreaming = null;
          _error = '生成释义失败：${readableMessage(error)}';
        });
      }
    } finally {
      if (mounted) {
        setState(() {
          _meaningGenerating = false;
          _meaningStreaming = null;
        });
      }
    }
  }

  Future<void> _generateNote() async {
    final word = _word;
    if (word == null || _noteGenerating) return;
    final library = context.read<LibraryController>();
    final settings = context.read<SettingsController>().settings;
    setState(() {
      _noteGenerating = true;
      _noteStreaming = '';
      _error = null;
    });
    final buffer = StringBuffer();
    try {
      final text = await library.translator.generateNote(
        word.word,
        word.meaning,
        settings.translator,
        onDelta: (delta) {
          buffer.write(delta);
          if (!mounted || _word?.word != word.word) return;
          setState(() => _noteStreaming = buffer.toString());
        },
      );
      if (!mounted) return;
      final saved = await library.setNote(
        widget.type,
        widget.fileName,
        widget.wordIndex,
        text,
      );
      if (!mounted) return;
      if (saved) {
        setState(() {
          _word = _word?.copyWith(note: text);
          _noteStreaming = null;
        });
      } else {
        setState(() => _error = '笔记写入失败');
      }
    } catch (error) {
      if (mounted) {
        setState(() {
          _noteStreaming = null;
          _error = '生成笔记失败：${readableMessage(error)}';
        });
      }
    } finally {
      if (mounted) {
        setState(() {
          _noteGenerating = false;
          _noteStreaming = null;
        });
      }
    }
  }

  Future<void> _speak() async {
    final word = _word;
    if (word == null) return;
    final services = context.read<AppServices>();
    final settings = context.read<SettingsController>().settings;
    try {
      await services.speech.speak(word.word, settings.speech.voice);
    } catch (error) {
      if (mounted) setState(() => _error = readableMessage(error));
    }
  }

  void _toggleBookmark() {
    final word = _word;
    if (word == null) return;
    context.read<BookmarkController>().toggle(
          widget.type,
          widget.fileName,
          widget.wordIndex,
          word.word,
        );
  }
}
