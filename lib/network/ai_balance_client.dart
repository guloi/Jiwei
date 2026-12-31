import 'dart:convert';

import 'package:http/http.dart' as http;

import '../data/models.dart';

class AiBalanceFetch {
  const AiBalanceFetch.available(this.display) : supported = true;
  const AiBalanceFetch.unsupported()
      : supported = false,
        display = null;

  final bool supported;
  final String? display;
}

/// Recognises DeepSeek and OpenRouter balance endpoints. Other compatible
/// providers have no common balance API, so they are reported as unsupported.
class AiBalanceClient {
  AiBalanceClient(this._client);
  final http.Client _client;

  Future<AiBalanceFetch> fetch(AiSettings settings) async {
    final key = settings.apiKey.trim();
    if (key.isEmpty) throw Exception('还没有填写 AI API Key');
    final base = Uri.tryParse(settings.baseUrl.trim());
    if (base == null || base.host.isEmpty) {
      return const AiBalanceFetch.unsupported();
    }
    final host = base.host.toLowerCase();
    if (host == 'deepseek.com' || host.endsWith('.deepseek.com')) {
      return _fetchDeepSeek(base, key);
    }
    if (host == 'openrouter.ai' || host.endsWith('.openrouter.ai')) {
      return _fetchOpenRouter(base, key);
    }
    return const AiBalanceFetch.unsupported();
  }

  Future<AiBalanceFetch> _fetchDeepSeek(Uri base, String key) async {
    final uri = Uri(
      scheme: base.scheme,
      host: base.host,
      port: base.hasPort ? base.port : null,
      path: '/user/balance',
    );
    final response = await _client
        .get(uri, headers: {
          'Authorization': 'Bearer $key',
          'Accept': 'application/json',
        })
        .timeout(const Duration(seconds: 30));
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw Exception(_message('DeepSeek', response.statusCode, response.body));
    }
    try {
      final root = jsonDecode(response.body);
      final infos = root['balance_infos'];
      if (infos is! List || infos.isEmpty) {
        throw Exception('DeepSeek 没有返回余额信息');
      }
      final info = infos.first;
      final amount = info['total_balance'];
      if (amount == null) throw Exception('DeepSeek 没有返回余额数值');
      final currency = info['currency'] as String? ?? '';
      return AiBalanceFetch.available(_formatCurrency(amount.toString(), currency));
    } on Exception {
      rethrow;
    } catch (_) {
      throw Exception('DeepSeek 余额数据格式无法识别');
    }
  }

  Future<AiBalanceFetch> _fetchOpenRouter(Uri base, String key) async {
    final uri = Uri(
      scheme: base.scheme,
      host: base.host,
      port: base.hasPort ? base.port : null,
      path: '/api/v1/credits',
    );
    final response = await _client
        .get(uri, headers: {
          'Authorization': 'Bearer $key',
          'Accept': 'application/json',
        })
        .timeout(const Duration(seconds: 30));
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw Exception(_message('OpenRouter', response.statusCode, response.body));
    }
    try {
      final root = jsonDecode(response.body);
      final data = root['data'];
      if (data is! Map) throw Exception('OpenRouter 没有返回余额信息');
      final total = (data['total_credits'] as num?)?.toDouble();
      if (total == null) throw Exception('OpenRouter 没有返回总额度');
      final used = (data['total_usage'] as num?)?.toDouble() ?? 0;
      return AiBalanceFetch.available('\$${(total - used).toStringAsFixed(2)}');
    } on Exception {
      rethrow;
    } catch (_) {
      throw Exception('OpenRouter 余额数据格式无法识别');
    }
  }

  String _formatCurrency(String rawAmount, String currency) {
    final value = rawAmount.trim();
    final symbol = switch (currency.toUpperCase()) {
      'CNY' || 'RMB' => '¥',
      'USD' => '\$',
      'EUR' => '€',
      'JPY' => '¥',
      _ => currency.trim().isEmpty ? '' : '${currency.trim()} ',
    };
    return '$symbol$value';
  }

  String _message(String provider, int code, String body) {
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
        return '$provider 余额查询失败（HTTP $code）：$message';
      }
    } catch (_) {
      // Ignore malformed response bodies.
    }
    return '$provider 余额查询失败（HTTP $code）';
  }
}
