part of '../word_page.dart';

mixin _WordAiActions on _WordDataActions {
  Future<void> _explain() async {
    if (_explaining) return;
    final word = _word;
    if (word == null) {
      setState(() => _error = '找不到这个词条');
      return;
    }
    final settings = context.read<SettingsController>().settings;
    if (!settings.featureEnabled(FeatureFlag.aiExplain)) {
      setState(() => _error = 'AI 解释已在设置中关闭');
      return;
    }
    if (settings.ai.explainSource == AiExplainSource.bilibili) {
      await _explainWithBilibili(word, settings);
    } else if (settings.ai.answerMode == AiAnswerMode.client) {
      setState(() => _error = '当前是 DeepSeek 客户端模式，请复制提示词后到客户端提问');
    } else {
      await _explainWithApi(word, settings);
    }
  }

  Future<void> _explainWithApi(
    WordEntry word,
    AppSettings settings,
  ) async {
    final services = context.read<AppServices>();
    setState(() {
      _explaining = true;
      _error = null;
    });
    try {
      final result = await services.aiClient.explain(
        word.word,
        word.meaning,
        settings.ai,
      );
      if (!mounted) return;
      final diagram = result.diagram == null
          ? null
          : jsonEncode(result.diagram!.toJson());
      final saved = await services.library.setAiExplanation(
        widget.type,
        widget.fileName,
        widget.wordIndex,
        result.text,
        diagram,
      );
      if (!mounted) return;
      if (!saved) {
        setState(() => _error = 'AI 解释写入失败');
      } else {
        await _reloadWord();
      }
    } catch (error) {
      if (mounted) setState(() => _error = readableMessage(error));
    } finally {
      if (mounted) setState(() => _explaining = false);
    }
  }

  Future<void> _explainWithBilibili(
    WordEntry word,
    AppSettings settings,
  ) async {
    final library = context.read<LibraryController>();
    setState(() {
      _explaining = true;
      _explanationStreaming = '';
      _error = null;
    });
    final buffer = StringBuffer();
    try {
      final text = await library.translator.explainWord(
        word.word,
        word.meaning,
        word.note,
        settings.translator,
        onDelta: (delta) {
          buffer.write(delta);
          if (!mounted || _word?.word != word.word) return;
          setState(() => _explanationStreaming = buffer.toString());
        },
      );
      if (!mounted) return;
      final saved = await library.setAiExplanation(
        widget.type,
        widget.fileName,
        widget.wordIndex,
        text,
        null,
      );
      if (!mounted) return;
      setState(() => _explanationStreaming = null);
      if (!saved) {
        setState(() => _error = 'AI 解释写入失败');
      } else {
        await _reloadWord();
      }
    } catch (error) {
      if (mounted) {
        setState(() {
          _explanationStreaming = null;
          _error = readableMessage(error);
        });
      }
    } finally {
      if (mounted) {
        setState(() {
          _explaining = false;
          _explanationStreaming = null;
        });
      }
    }
  }

  Future<void> _openDeepSeek() async {
    final word = _word;
    if (word == null) return;
    final settings = context.read<SettingsController>().settings;
    try {
      final prompt = AiPrompts.deepSeekText(
        settings.ai,
        word.word,
        word.meaning,
      );
      await Clipboard.setData(ClipboardData(text: prompt));
      if (!mounted) return;
      var launched = false;
      try {
        launched = await launchUrl(
          Uri.parse('dpsk://chat/new'),
          mode: LaunchMode.externalApplication,
        );
      } catch (_) {
        launched = false;
      }
      if (!launched) {
        try {
          launched = await launchUrl(
            Uri.parse('https://chat.deepseek.com/'),
            mode: LaunchMode.externalApplication,
          );
        } catch (_) {
          launched = false;
        }
      }
      if (!mounted) return;
      ScaffoldMessenger.of(context)
        ..hideCurrentSnackBar()
        ..showSnackBar(
          SnackBar(
            content: Text(
              launched ? '提示词已复制，已打开 DeepSeek' : '提示词已复制，请手动打开 DeepSeek',
            ),
          ),
        );
    } catch (error) {
      if (mounted) setState(() => _error = readableMessage(error));
    }
  }
}
