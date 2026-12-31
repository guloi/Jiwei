part of '../word_page.dart';

mixin _WordState on State<WordPage> {
  final TextEditingController _dictationController = TextEditingController();
  late final AppServices _services;

  bool _loading = true;
  WordEntry? _word;
  String? _error;
  bool _meaningWordLoading = false;
  String? _meaningWordStreaming;
  bool _translating = false;
  bool _translatingMeaning = false;
  String? _meaningTranslation;
  bool _meaningGenerating = false;
  String? _meaningStreaming;
  bool _noteGenerating = false;
  String? _noteStreaming;
  bool _explaining = false;
  String? _explanationStreaming;
  bool _dictationActive = false;
  bool _dictationRevealed = false;
  int _dictationResult = 0;
  String? _lastBalanceSignature;
}
