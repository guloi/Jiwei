import 'package:flutter/foundation.dart';

import '../data/models.dart';
import '../network/ai_balance_client.dart';

enum AiBalanceStatus { idle, loading, available, unsupported, error }

class AiBalanceController extends ChangeNotifier {
  AiBalanceController(this._client);

  final AiBalanceClient _client;
  AiBalanceStatus _status = AiBalanceStatus.idle;
  String? _display;
  String? _error;

  String? _lastSignature;
  int _lastFetchedAt = 0;
  bool _busy = false;

  AiBalanceStatus get status => _status;
  String? get display => _display;
  String? get error => _error;

  Future<void> refresh(AiSettings settings, {bool force = false}) async {
    final baseUrl = settings.baseUrl.trim();
    final apiKey = settings.apiKey.trim();
    if (baseUrl.isEmpty || apiKey.isEmpty) {
      _status = AiBalanceStatus.idle;
      _display = null;
      _error = null;
      notifyListeners();
      return;
    }
    final signature = '$baseUrl|$apiKey';
    final now = DateTime.now().millisecondsSinceEpoch;
    if (!force &&
        signature == _lastSignature &&
        now - _lastFetchedAt < 60000) {
      return;
    }
    if (_busy) return;
    _busy = true;
    _status = AiBalanceStatus.loading;
    _error = null;
    notifyListeners();
    try {
      final result = await _client.fetch(settings);
      if (result.supported) {
        _status = AiBalanceStatus.available;
        _display = result.display;
      } else {
        _status = AiBalanceStatus.unsupported;
        _display = null;
      }
      _lastSignature = signature;
      _lastFetchedAt = DateTime.now().millisecondsSinceEpoch;
    } catch (error) {
      _status = AiBalanceStatus.error;
      _error = _readable(error);
      _lastFetchedAt = DateTime.now().millisecondsSinceEpoch;
      _lastSignature = signature;
    } finally {
      _busy = false;
      notifyListeners();
    }
  }

  String _readable(Object error) {
    var text = error.toString();
    for (final prefix in ['Exception: ', 'Bad state: ', 'FormatException: ']) {
      if (text.startsWith(prefix)) text = text.substring(prefix.length);
    }
    return text.trim().isEmpty ? '余额查询失败' : text;
  }
}
