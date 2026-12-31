import 'dart:convert';

import 'package:http/http.dart' as http;

import '../data/models.dart';

/// Bilibili Index-Translate, used as a free translation / explanation backend.
class BilibiliTranslator {
  BilibiliTranslator(this._client);

  final http.Client _client;

  static const apiUrl = 'https://index-translate.bilibili.com/v1/chat/completions';
  static const chunkSize = 10;

  static const availableModels = <({String id, String label})>[
    (id: 'Index-Translate-35B-A3B', label: '35B（旗舰）'),
    (id: 'Index-Translate-9B', label: '9B（均衡）'),
    (id: 'Index-Translate-2B', label: '2B（轻量）'),
  ];

  Future<Map<String, String>> translate(
    List<String> words,
    TranslatorSettings settings,
  ) async {
    final uniqueWords = words
        .map((word) => word.trim())
        .where((word) => word.isNotEmpty)
        .toSet()
        .toList();
    if (uniqueWords.isEmpty) return const {};
    final target = _targetLanguageName(settings.targetLanguage);
    final output = <String, String>{};

    for (var start = 0; start < uniqueWords.length; start += chunkSize) {
      final end = (start + chunkSize) > uniqueWords.length
          ? uniqueWords.length
          : start + chunkSize;
      final chunk = uniqueWords.sublist(start, end);
      final sourceJson = jsonEncode({
        for (var index = 0; index < chunk.length; index++) '$index': chunk[index],
      });
      final prompt = _buildBatchPrompt(sourceJson, target);
      final content = await _complete(
        prompt: prompt,
        maxTokens: 1024,
        model: _model(settings),
        temperature: 0.1,
        frequencyPenalty: 0.2,
        presencePenalty: 0.1,
      );
      final batch = _parseBatch(content, chunk.length);
      batch.forEach((index, translation) {
        if (index >= 0 && index < chunk.length) {
          output[chunk[index]] = translation;
        }
      });
      for (final word in chunk) {
        if (output.containsKey(word)) continue;
        try {
          final translated = await _complete(
            prompt: _buildSinglePrompt(word, target),
            maxTokens: 512,
            model: _model(settings),
            temperature: 0.1,
            frequencyPenalty: 0.2,
            presencePenalty: 0.1,
          );
          final value = translated.trim();
          if (value.isNotEmpty) output[word] = value;
        } catch (_) {
          // A single failed word should not discard successful translations.
        }
      }
    }
    if (output.isEmpty) {
      throw Exception('B 站翻译没有返回结果');
    }
    return output;
  }

  Future<String> translateText(String text, TranslatorSettings settings) async {
    final content = text.trim();
    if (content.isEmpty) throw Exception('没有可翻译的内容');
    final target = _targetLanguageName(settings.targetLanguage);
    final result = await _complete(
      prompt: _buildSinglePrompt(content, target),
      maxTokens: 512,
      model: _model(settings),
      temperature: 0.1,
      frequencyPenalty: 0.2,
      presencePenalty: 0.1,
    );
    return result.trim();
  }

  Future<String> translateWordMeaning(
    String word,
    TranslatorSettings settings, {
    void Function(String delta)? onDelta,
  }) async {
    final content = word.trim();
    if (content.isEmpty) throw Exception('没有可翻译的单词');
    final target = _targetLanguageName(settings.targetLanguage);
    final safeWord = content.replaceAll('\\', '\\\\').replaceAll('"', '\\"');
    final custom = settings.customPrompt.trim();
    final useCustom = settings.useCustomPrompt && custom.isNotEmpty;

    final prompt = useCustom
        ? _customWordPrompt(safeWord, target, custom)
        : _defaultWordPrompt(safeWord, target);
    final raw = await _completeStream(
      prompt: prompt,
      maxTokens: useCustom ? 512 : 96,
      model: _model(settings),
      temperature: 0.25,
      frequencyPenalty: 0.45,
      presencePenalty: 0.3,
      stop: useCustom ? null : const ['\n'],
      maxChars: useCustom ? null : 56,
      onDelta: onDelta,
    );
    return useCustom ? raw.trim() : sanitizeMeaningWord(raw);
  }

  String _defaultWordPrompt(String safeWord, String target) {
    return '''
请为英语单词 "$safeWord" 生成极简词典释义（$target）。
要求：
1. 只输出一行，格式如：v. 跑；运行；管理 或 n. 跑步；奔跑
2. 只保留最常用的 1~2 个词性，每个词性最多 2 个义项，整条不超过 25 个汉字
3. 不要输出生僻义项，不要枚举“（价格）…”这类特定语境用法
4. 不要解释、不要例句、不要 Markdown、不要结尾标点''';
  }

  String _customWordPrompt(String safeWord, String target, String custom) {
    return '''
请处理英语单词 "$safeWord"（目标语言：$target）。

【用户自定义要求（最高优先级，必须严格遵守）】
$custom

【补充说明】
- 如果用户要求与“词典式短释义”冲突，以用户要求为准
- 只输出结果本身，不要解释你如何理解要求
- 不要输出 Markdown 代码块或额外说明''';
  }

  Future<String> generateMeaning(
    String word,
    String? existingMeaning,
    TranslatorSettings settings, {
    void Function(String delta)? onDelta,
  }) async {
    final safeWord = word.trim();
    if (safeWord.isEmpty) throw Exception('找不到单词');
    final target = _targetLanguageName(settings.targetLanguage);
    final custom = settings.meaningPrompt.trim();
    final useCustom = settings.useMeaningPrompt && custom.isNotEmpty;
    final buffer = StringBuffer('请为英语单词 "$safeWord" 生成释义（$target）。\n');
    if (existingMeaning != null && existingMeaning.trim().isNotEmpty) {
      buffer.write('已有释义供参考：$existingMeaning\n');
    }
    if (useCustom) {
      buffer.write(
        '\n【用户自定义要求（最高优先级，必须严格遵守）】\n'
        '$custom\n\n'
        '【补充说明】\n'
        '- 只输出释义文本，不要解释你如何理解要求\n'
        '- 不要输出 Markdown 代码块或额外说明\n'
        '- 如果与默认格式冲突，以用户要求为准',
      );
    } else {
      buffer.write(
        '要求：\n'
        '- 简洁明了，突出核心意思\n'
        '- 可包含词性和简短说明，控制在 60 字以内\n'
        '- 只输出释义文本，不要 Markdown、不要代码块、不要额外说明',
      );
    }
    final text = await _completeStream(
      prompt: buffer.toString(),
      maxTokens: useCustom ? 512 : 256,
      model: _model(settings),
      temperature: 0.3,
      frequencyPenalty: 0.3,
      presencePenalty: 0.2,
      onDelta: onDelta,
    );
    return text.trim();
  }

  Future<String> generateNote(
    String word,
    String? meaning,
    TranslatorSettings settings, {
    void Function(String delta)? onDelta,
  }) async {
    final safeWord = word.trim();
    if (safeWord.isEmpty) throw Exception('找不到单词');
    final target = _targetLanguageName(settings.targetLanguage);
    final custom = settings.notePrompt.trim();
    final useCustom = settings.useNotePrompt && custom.isNotEmpty;
    final buffer = StringBuffer('请为英语单词 "$safeWord" 生成学习笔记（$target）。\n');
    if (meaning != null && meaning.trim().isNotEmpty) {
      buffer.write('词义参考：$meaning\n');
    }
    if (useCustom) {
      buffer.write(
        '\n【用户自定义要求（最高优先级，必须严格遵守）】\n'
        '$custom\n\n'
        '【补充说明】\n'
        '- 只输出笔记文本，不要解释你如何理解要求\n'
        '- 不要输出 Markdown 代码块或额外说明\n'
        '- 如果与默认格式冲突，以用户要求为准',
      );
    } else {
      buffer.write(
        '要求：\n'
        '- 包含常见搭配、易混词辨析、记忆技巧等对学习有帮助的内容\n'
        '- 简洁实用，控制在 100 字以内\n'
        '- 只输出笔记文本，不要 Markdown、不要代码块、不要额外说明',
      );
    }
    final text = await _completeStream(
      prompt: buffer.toString(),
      maxTokens: useCustom ? 512 : 384,
      model: _model(settings),
      temperature: 0.4,
      frequencyPenalty: 0.3,
      presencePenalty: 0.2,
      onDelta: onDelta,
    );
    return text.trim();
  }

  Future<String> generateGrammarNote(
    String word,
    String? meaning,
    String? note,
    TranslatorSettings settings, {
    void Function(String delta)? onDelta,
  }) async {
    final safeWord = word.trim();
    if (safeWord.isEmpty) throw Exception('找不到单词');
    final target = _targetLanguageName(settings.targetLanguage);
    final custom = settings.grammarPrompt.trim();
    final useCustom = settings.useGrammarPrompt && custom.isNotEmpty;
    final buffer = StringBuffer('请为英语单词 "$safeWord" 生成语法笔记（$target）。\n');
    if (meaning != null && meaning.trim().isNotEmpty) {
      buffer.write('词义参考：$meaning\n');
    }
    if (note != null && note.trim().isNotEmpty) {
      buffer.write('已有学习笔记：$note\n');
    }
    if (useCustom) {
      buffer.write(
        '\n【用户自定义要求（最高优先级，必须严格遵守）】\n'
        '$custom\n\n'
        '【补充说明】\n'
        '- 可以使用简洁的 Markdown（标题、列表、加粗、表格、代码块等）提升可读性\n'
        '- 只输出语法笔记正文，不要解释你如何理解要求\n'
        '- 如果与默认格式冲突，以用户要求为准',
      );
    } else {
      buffer.write(
        '要求：\n'
        '- 说明词性、常见句法功能（如作主语/宾语/定语等）\n'
        '- 列出常见固定搭配、句型、时态或语态用法\n'
        '- 指出常见易错点或与近义词的用法区别\n'
        '- 简洁实用，控制在 200 字以内；使用清晰的 Markdown 排版（小标题、列表、加粗、行内代码等）\n'
        '- 只输出语法笔记正文，不要输出 JSON 或 HTML，不要额外说明',
      );
    }
    final text = await _completeStream(
      prompt: buffer.toString(),
      maxTokens: useCustom ? 1536 : 768,
      model: _model(settings),
      temperature: 0.35,
      frequencyPenalty: 0.3,
      presencePenalty: 0.2,
      onDelta: onDelta,
    );
    return text.trim();
  }

  Future<String> explainWord(
    String word,
    String? meaning,
    String? note,
    TranslatorSettings settings, {
    void Function(String delta)? onDelta,
  }) async {
    final safeWord = word.trim();
    if (safeWord.isEmpty) throw Exception('找不到单词');
    final target = _targetLanguageName(settings.targetLanguage);
    final custom = settings.explainPrompt.trim();
    final useCustom = settings.useExplainPrompt && custom.isNotEmpty;
    final buffer = StringBuffer('请解释英语单词 "$safeWord"。');
    if (meaning != null && meaning.trim().isNotEmpty) {
      buffer.write('\n英文释义：$meaning');
    }
    if (note != null && note.trim().isNotEmpty) {
      buffer.write('\n已有笔记：$note');
    }
    buffer.write(
      '\n\n请用$target给出解释。\n'
      '要求：\n'
      '- 解释核心含义、常见用法和记忆技巧\n'
      '- 可以提到词根词缀、近义词辨析、常见搭配\n'
      '- 篇幅适中，重点突出，适合学习记忆\n'
      '- 使用清晰的 Markdown 排版（标题、列表、加粗、行内代码等），直接输出正文\n'
      '- 不要输出 JSON 或 HTML',
    );
    if (useCustom) {
      buffer.write('\n【用户自定义要求（最高优先级，必须严格遵守）】\n$custom');
    }
    final text = await _completeStream(
      prompt: buffer.toString(),
      maxTokens: 1280,
      model: _model(settings),
      temperature: 0.35,
      frequencyPenalty: 0.3,
      presencePenalty: 0.2,
      onDelta: onDelta,
    );
    return text.trim();
  }

  Future<String> _complete({
    required String prompt,
    required int maxTokens,
    required String model,
    required double temperature,
    required double frequencyPenalty,
    required double presencePenalty,
  }) async {
    final payload = _buildPayload(
      prompt: prompt,
      maxTokens: maxTokens,
      model: model,
      temperature: temperature,
      frequencyPenalty: frequencyPenalty,
      presencePenalty: presencePenalty,
      stream: false,
    );
    final response = await _client
        .post(
          Uri.parse(apiUrl),
          headers: _headers(stream: false),
          body: payload,
        )
        .timeout(const Duration(seconds: 90));
    final body = utf8.decode(response.bodyBytes);
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw Exception(_httpErrorMessage(response.statusCode, body));
    }
    try {
      final decoded = jsonDecode(body);
      final choices = decoded['choices'];
      if (choices is List && choices.isNotEmpty) {
        final message = choices.first['message'];
        if (message is Map) {
          final content = message['content'] as String?;
          if (content != null && content.trim().isNotEmpty) {
            return _stripThinking(content);
          }
        }
      }
    } catch (_) {
      // Fall through to the user-facing error.
    }
    throw Exception('B 站翻译返回了空内容');
  }

  Future<String> _completeStream({
    required String prompt,
    required int maxTokens,
    required String model,
    required double temperature,
    required double frequencyPenalty,
    required double presencePenalty,
    List<String>? stop,
    int? maxChars,
    void Function(String delta)? onDelta,
  }) async {
    final payload = _buildPayload(
      prompt: prompt,
      maxTokens: maxTokens,
      model: model,
      temperature: temperature,
      frequencyPenalty: frequencyPenalty,
      presencePenalty: presencePenalty,
      stream: true,
      stop: stop,
    );
    final request = http.Request('POST', Uri.parse(apiUrl));
    request.headers.addAll(_headers(stream: true));
    request.body = payload;
    final response = await _client.send(request).timeout(const Duration(seconds: 90));
    if (response.statusCode < 200 || response.statusCode >= 300) {
      final body = await response.stream.bytesToString();
      throw Exception(_httpErrorMessage(response.statusCode, body));
    }
    final result = StringBuffer();
    await for (final line in response.stream
        .transform(utf8.decoder)
        .transform(const LineSplitter())) {
      final trimmed = line.trim();
      if (!trimmed.startsWith('data:')) continue;
      final data = trimmed.substring(5).trim();
      if (data.isEmpty) continue;
      if (data == '[DONE]') break;
      final delta = _extractDelta(data);
      if (delta == null || delta.isEmpty) continue;
      result.write(delta);
      final current = result.toString();
      if (maxChars != null &&
          (current.length >= maxChars || _hasObviousLoop(current))) {
        break;
      }
      onDelta?.call(delta);
    }
    final text = result.toString().trim();
    if (text.isEmpty) throw Exception('B 站翻译返回了空内容');
    return text;
  }

  String _buildPayload({
    required String prompt,
    required int maxTokens,
    required String model,
    required double temperature,
    required double frequencyPenalty,
    required double presencePenalty,
    required bool stream,
    List<String>? stop,
  }) {
    return jsonEncode({
      'model': model,
      'messages': [
        {'role': 'user', 'content': prompt},
      ],
      'temperature': temperature,
      'frequency_penalty': frequencyPenalty,
      'presence_penalty': presencePenalty,
      'max_tokens': maxTokens,
      'stream': stream,
      if (stop != null && stop.isNotEmpty) 'stop': stop,
      'chat_template_kwargs': {'enable_thinking': false},
    });
  }

  Map<String, String> _headers({required bool stream}) => {
        'Content-Type': 'application/json; charset=utf-8',
        'Accept': stream ? 'text/event-stream' : 'application/json',
        'User-Agent': 'Jiwei-Flutter/1.0',
      };

  String? _extractDelta(String payload) {
    try {
      final decoded = jsonDecode(payload);
      final choices = decoded['choices'];
      if (choices is List && choices.isNotEmpty) {
        final delta = choices.first['delta'];
        if (delta is Map) return delta['content'] as String?;
      }
    } catch (_) {
      return null;
    }
    return null;
  }

  String _buildBatchPrompt(String sourceJson, String target) {
    return '''
请将以下英语词条翻译成$target，并且严格遵循所有约束要求。

【源文】
$sourceJson

【约束要求】
1. 【硬性要求】严格保留合法 JSON 语法格式，仅翻译 JSON 的 value 文本
2. 【注意】只输出 JSON，不要输出任何解释或 Markdown 代码块

请以相同的 JSON 格式输出翻译结果，key 保持不变，value 为对应译文。只输出 JSON，不要有任何额外说明。''';
  }

  String _buildSinglePrompt(String word, String target) {
    return '请将以下英语文本翻译成$target，直接输出翻译结果，不要进行任何解释。\n\n$word';
  }

  Map<int, String> _parseBatch(String content, int expectedCount) {
    var candidate = content.trim();
    final fenced = RegExp(r'```(?:json)?\s*([\s\S]*?)```', caseSensitive: false)
        .firstMatch(candidate);
    if (fenced != null) {
      candidate = fenced.group(1)?.trim() ?? candidate;
    } else {
      final start = candidate.indexOf('{');
      final end = candidate.lastIndexOf('}');
      if (start >= 0 && end > start) {
        candidate = candidate.substring(start, end + 1);
      }
    }
    try {
      final decoded = jsonDecode(candidate);
      if (decoded is! Map) return {};
      final result = <int, String>{};
      for (var index = 0; index < expectedCount; index++) {
        final value = decoded['$index'];
        if (value is String && value.trim().isNotEmpty) {
          result[index] = value.trim();
        }
      }
      return result;
    } catch (_) {
      return {};
    }
  }

  String _stripThinking(String content) {
    var text = content;
    final close = text.lastIndexOf('</think>');
    if (close >= 0) text = text.substring(close + 8);
    if (text.startsWith('<think>')) text = text.substring(7);
    return text.trim();
  }

  String _model(TranslatorSettings settings) {
    final model = settings.model.trim();
    return model.isEmpty ? defaultTranslatorModel : model;
  }

  String _targetLanguageName(String raw) {
    final code = raw.trim().toLowerCase().replaceAll('_', '-');
    const names = <String, String>{
      '': '简体中文',
      'zh': '简体中文',
      'zh-hans': '简体中文',
      'zh-cn': '简体中文',
      'zh-sg': '简体中文',
      'zh-hans-cn': '简体中文',
      'zh-hant': '繁体中文',
      'zh-tw': '繁体中文',
      'zh-hk': '繁体中文',
      'zh-hant-tw': '繁体中文',
      'en': '英语',
      'en-us': '英语',
      'en-gb': '英语',
      'ja': '日语',
      'ja-jp': '日语',
      'ko': '韩语',
      'ko-kr': '韩语',
      'fr': '法语',
      'de': '德语',
      'es': '西班牙语',
      'ru': '俄语',
      'pt': '葡萄牙语',
      'it': '意大利语',
      'ar': '阿拉伯语',
      'th': '泰语',
      'vi': '越南语',
      'id': '印尼语',
      'ms': '马来语',
      'hi': '印地语',
      'tr': '土耳其语',
      'nl': '荷兰语',
      'pl': '波兰语',
      'uk': '乌克兰语',
      'fa': '波斯语',
      'he': '希伯来语',
    };
    return names[code] ?? (raw.trim().isEmpty ? '简体中文' : raw.trim());
  }

  String _httpErrorMessage(int code, String body) {
    try {
      final decoded = jsonDecode(body);
      final error = decoded['error'];
      String? message;
      if (error is String) {
        message = error;
      } else if (error is Map) {
        message = error['message'] as String?;
      }
      if (message != null && message.trim().isNotEmpty) {
        return 'B 站翻译请求失败（HTTP $code）：$message';
      }
    } catch (_) {
      // Use the generic message below.
    }
    return 'B 站翻译请求失败（HTTP $code）';
  }

  static String sanitizeMeaningWord(String raw, {int maxChars = 48}) {
    var text = raw.trim().replaceAll(RegExp(r'\s*\n+\s*'), ' ').trim();
    if (text.isEmpty) return '';

    final bracketPrefix = RegExp(r'（[^）]{1,6}）|\([^)]{1,6}\)');
    final prefixes = bracketPrefix.allMatches(text).toList();
    if (prefixes.length >= 3) {
      text = text.substring(0, prefixes[1].start).trimRight();
      text = _trimTrailing(text);
    }

    final loopIndex = _findRepetitionIndex(text);
    if (loopIndex >= 0) {
      text = _trimTrailing(text.substring(0, loopIndex));
    }

    var parts = text
        .split('；')
        .expand((item) => item.split(';'))
        .map((item) => item.trim())
        .where((item) => item.isNotEmpty)
        .take(5)
        .toList();
    var joined = parts.join('；');

    if (joined.length > maxChars) {
      joined = joined.substring(0, maxChars);
      final lastSeparator = _lastSeparator(joined);
      if (lastSeparator > 6) joined = joined.substring(0, lastSeparator);
      joined = _trimTrailing(joined);
    }

    final openFull = '（'.allMatches(joined).length;
    final closeFull = '）'.allMatches(joined).length;
    if (openFull > closeFull) {
      final index = joined.lastIndexOf('（');
      if (index > 0) joined = _trimTrailing(joined.substring(0, index));
    }
    final openHalf = '('.allMatches(joined).length;
    final closeHalf = ')'.allMatches(joined).length;
    if (openHalf > closeHalf) {
      final index = joined.lastIndexOf('(');
      if (index > 0) joined = _trimTrailing(joined.substring(0, index));
    }
    return joined.trim();
  }

  static String _trimTrailing(String text) {
    var result = text.trimRight();
    while (result.isNotEmpty) {
      final last = result.substring(result.length - 1);
      if (last == '；' || last == ';' || last == '，' || last.trim().isEmpty) {
        result = result.substring(0, result.length - 1);
      } else {
        break;
      }
    }
    return result;
  }

  static int _lastSeparator(String text) {
    final full = text.lastIndexOf('；');
    final half = text.lastIndexOf(';');
    return full > half ? full : half;
  }

  static bool _hasObviousLoop(String text) {
    if (_findRepetitionIndex(text) >= 0) return true;
    final bracketPrefix = RegExp(r'（[^）]{1,6}）|\([^)]{1,6}\)');
    return bracketPrefix.allMatches(text).length >= 3;
  }

  static int _findRepetitionIndex(String text) {
    final length = text.length;
    final maxLength = (length ~/ 3) > 12 ? 12 : (length ~/ 3);
    if (maxLength < 2) return -1;
    for (var segmentLength = 2;
        segmentLength <= maxLength;
        segmentLength++) {
      var index = 0;
      while (index + segmentLength * 3 <= length) {
        final segment = text.substring(index, index + segmentLength);
        if (segment.trim().isNotEmpty &&
            text.startsWith(segment, index + segmentLength) &&
            text.startsWith(segment, index + segmentLength * 2)) {
          return index;
        }
        index++;
      }
    }
    return -1;
  }
}
