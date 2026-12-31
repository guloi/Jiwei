import 'dart:convert';

import 'package:http/http.dart' as http;

import '../data/models.dart';
import 'ai_prompts.dart';

class AiExplanationResult {
  const AiExplanationResult({required this.text, this.diagram});
  final String text;
  final DiagramSpec? diagram;
}

/// OpenAI-compatible /chat/completions client.
class AiClient {
  AiClient(this._client);

  final http.Client _client;
  static final _diagramBlock = RegExp(
    r'```jiwei-diagram[ \t]*\r?\n([\s\S]*?)```',
    caseSensitive: false,
  );

  Future<AiExplanationResult> explain(
    String word,
    String? meaning,
    AiSettings settings,
  ) async {
    final apiKey = settings.apiKey.trim();
    if (apiKey.isEmpty) {
      throw Exception('还没有填写 AI API Key，请到设置里填写');
    }
    final base = settings.baseUrl.trim().replaceAll(RegExp(r'/+$'), '');
    if (base.isEmpty) throw Exception('AI Base URL 不能为空');
    if (!base.startsWith('https://') && !base.startsWith('http://')) {
      throw Exception('AI Base URL 需以 https:// 或 http:// 开头');
    }
    final endpoint = base.toLowerCase().endsWith('/chat/completions')
        ? base
        : '$base/chat/completions';
    final model = settings.model.trim();
    if (model.isEmpty) throw Exception('AI 模型不能为空');

    final payload = jsonEncode({
      'model': model,
      'stream': false,
      'messages': [
        {'role': 'system', 'content': AiPrompts.systemPrompt(settings)},
        {'role': 'user', 'content': AiPrompts.userPrompt(word, meaning)},
      ],
    });
    final response = await _client
        .post(
          Uri.parse(endpoint),
          headers: {
            'Authorization': 'Bearer $apiKey',
            'Content-Type': 'application/json; charset=utf-8',
            'Accept': 'application/json',
          },
          body: payload,
        )
        .timeout(const Duration(seconds: 90));
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw Exception(_httpErrorMessage(response.statusCode, response.body));
    }
    final content = _contentOf(response.body);
    if (content == null || content.trim().isEmpty) {
      throw Exception('AI 返回了空内容，请检查模型和 Base URL');
    }
    return _parseExplanation(content);
  }

  String? _contentOf(String body) {
    try {
      final decoded = jsonDecode(body);
      final choices = decoded['choices'];
      if (choices is List && choices.isNotEmpty) {
        final message = choices.first['message'];
        if (message is Map) return message['content'] as String?;
      }
    } catch (_) {
      return null;
    }
    return null;
  }

  AiExplanationResult _parseExplanation(String content) {
    final match = _diagramBlock.firstMatch(content);
    DiagramSpec? diagram;
    if (match != null) {
      final raw = match.group(1)?.trim() ?? '';
      try {
        final decoded = jsonDecode(raw);
        if (decoded is Map) {
          diagram = DiagramSpec.fromJson(Map<String, dynamic>.from(decoded));
        }
      } catch (_) {
        diagram = null;
      }
    }
    final text = content.replaceAll(_diagramBlock, '').trim();
    return AiExplanationResult(text: text, diagram: diagram);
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
        return 'AI 请求失败（HTTP $code）：$message';
      }
    } catch (_) {
      // Fall through to the generic message.
    }
    return 'AI 请求失败（HTTP $code）';
  }
}
