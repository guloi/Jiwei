import 'dart:async';
import 'dart:io';

import 'package:audioplayers/audioplayers.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter_edge_tts/flutter_edge_tts.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

import '../data/models.dart';

/// Edge TTS synthesis plus local playback. Works on Android, Windows and Linux.
class SpeechService {
  SpeechService();

  final AudioPlayer _player = AudioPlayer();
  final ValueNotifier<bool> playing = ValueNotifier(false);

  Completer<void>? _completion;
  StreamSubscription<void>? _completionSubscription;

  Future<void> speak(String text, String voice) async {
    if (playing.value) return;
    final content = text.trim();
    if (content.isEmpty) {
      throw Exception('没有可朗读的内容');
    }
    playing.value = true;
    FlutterEdgeTts? tts;
    try {
      final selectedVoice =
          voice.trim().isEmpty ? defaultSpeechVoice : voice.trim();
      tts = FlutterEdgeTts(
        voice: selectedVoice,
        outputFormat: EdgeTtsOutputFormat.audio24Khz96KbitrateMonoMp3,
      );
      final result = await tts.synthesize(content);
      final bytes = result.audioBytes;
      if (bytes.isEmpty) {
        throw Exception('未收到有效音频，请检查朗读文本或音色名称');
      }
      await _playBytes(bytes);
    } catch (error) {
      throw Exception(_readableMessage(error));
    } finally {
      await tts?.close();
      playing.value = false;
    }
  }

  Future<void> _playBytes(Uint8List bytes) async {
    final directory = await getTemporaryDirectory();
    final file = File(
      p.join(
        directory.path,
        'jiwei-tts-${DateTime.now().microsecondsSinceEpoch}.mp3',
      ),
    );
    await file.writeAsBytes(bytes, flush: true);
    try {
      await _player.stop();
      _completion = Completer<void>();
      await _completionSubscription?.cancel();
      _completionSubscription = _player.onPlayerComplete.listen((_) {
        _finishPlayback();
      });
      await _player.play(DeviceFileSource(file.path, mimeType: 'audio/mpeg'));
      await _completion!.future;
    } finally {
      await _completionSubscription?.cancel();
      _completionSubscription = null;
      _completion = null;
      try {
        if (await file.exists()) await file.delete();
      } catch (_) {
        // Cache cleanup is best-effort.
      }
    }
  }

  void _finishPlayback() {
    final completion = _completion;
    if (completion != null && !completion.isCompleted) {
      completion.complete();
    }
  }

  Future<void> stop() async {
    try {
      await _player.stop();
    } finally {
      _finishPlayback();
      playing.value = false;
    }
  }

  Future<void> dispose() async {
    _finishPlayback();
    await _completionSubscription?.cancel();
    _completionSubscription = null;
    await _player.dispose();
    playing.dispose();
  }

  String _readableMessage(Object error) {
    var text = error.toString().trim();
    for (final prefix in ['Exception: ', 'Bad state: ', 'FormatException: ']) {
      if (text.startsWith(prefix)) {
        text = text.substring(prefix.length);
      }
    }
    if (text.isEmpty) return '语音合成失败，请稍后重试';
    final lower = text.toLowerCase();
    if (lower.contains('socket') ||
        lower.contains('websocket') ||
        lower.contains('connection')) {
      return '网络连接失败，无法合成语音，请检查网络后重试';
    }
    if (lower.contains('403') || lower.contains('unauthorized')) {
      return '语音服务鉴权失败，请稍后重试';
    }
    return '语音合成失败：$text';
  }
}