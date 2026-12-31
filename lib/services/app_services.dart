import 'package:http/http.dart' as http;

import '../data/app_database.dart';
import '../network/ai_balance_client.dart';
import '../network/ai_client.dart';
import '../network/speech_service.dart';
import '../state/ai_balance_controller.dart';
import '../state/bookmark_controller.dart';
import '../state/library_controller.dart';
import '../state/progress_controller.dart';
import '../state/settings_controller.dart';
import '../network/bilibili_translator.dart';

/// Hand-wired dependency container. It mirrors the original Android app's
/// AppContainer without introducing a DI framework.
class AppServices {
  AppServices._({
    required this.database,
    required this.settings,
    required this.progress,
    required this.bookmarks,
    required this.library,
    required this.aiBalance,
    required this.aiClient,
    required this.speech,
  });

  final AppDatabase database;
  final SettingsController settings;
  final ProgressController progress;
  final BookmarkController bookmarks;
  final LibraryController library;
  final AiBalanceController aiBalance;
  final AiClient aiClient;
  final SpeechService speech;

  static Future<AppServices> create() async {
    final database = await AppDatabase.open();
    final settings = SettingsController(database);
    await settings.load();
    final progress = ProgressController(database);
    await progress.load();
    final bookmarks = BookmarkController(database);
    await bookmarks.load();

    final httpClient = http.Client();
    final translator = BilibiliTranslator(httpClient);
    final library = LibraryController(
      database,
      settings,
      translator,
      httpClient,
    );
    await library.load();
    final aiBalance = AiBalanceController(AiBalanceClient(httpClient));
    final aiClient = AiClient(httpClient);
    final speech = SpeechService();

    return AppServices._(
      database: database,
      settings: settings,
      progress: progress,
      bookmarks: bookmarks,
      library: library,
      aiBalance: aiBalance,
      aiClient: aiClient,
      speech: speech,
    );
  }

  Future<void> deleteDeck(String type, String fileName) async {
    await library.deleteDeck(type, fileName);
    progress.onDeckDeleted(type, fileName);
    bookmarks.onDeckDeleted(type, fileName);
  }

  Future<void> dispose() async {
    await speech.dispose();
    await database.close();
  }
}
