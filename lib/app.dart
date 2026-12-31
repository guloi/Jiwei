import 'package:dynamic_color/dynamic_color.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import 'app_routes.dart';
import 'data/models.dart';
import 'pages/deck_page.dart';
import 'pages/search_page.dart';
import 'pages/shell.dart';
import 'pages/subject_page.dart';
import 'pages/word_page.dart';
import 'services/app_services.dart';
import 'state/ai_balance_controller.dart';
import 'state/bookmark_controller.dart';
import 'state/library_controller.dart';
import 'state/progress_controller.dart';
import 'state/settings_controller.dart';
import 'ui/theme.dart';

class JiweiApp extends StatelessWidget {
  const JiweiApp({super.key, required this.services});

  final AppServices services;

  @override
  Widget build(BuildContext context) {
    return MultiProvider(
      providers: [
        Provider<AppServices>.value(value: services),
        ChangeNotifierProvider<SettingsController>.value(
          value: services.settings,
        ),
        ChangeNotifierProvider<LibraryController>.value(
          value: services.library,
        ),
        ChangeNotifierProvider<ProgressController>.value(
          value: services.progress,
        ),
        ChangeNotifierProvider<BookmarkController>.value(
          value: services.bookmarks,
        ),
        ChangeNotifierProvider<AiBalanceController>.value(
          value: services.aiBalance,
        ),
      ],
      child: const _JiweiMaterialApp(),
    );
  }
}

class _JiweiMaterialApp extends StatelessWidget {
  const _JiweiMaterialApp();

  @override
  Widget build(BuildContext context) {
    final settings = context.watch<SettingsController>().settings;
    final appearance = settings.appearance;
    final motion = settings.featureEnabled(FeatureFlag.motion);
    return DynamicColorBuilder(
      builder: (lightDynamic, darkDynamic) {
        final lightTheme = buildJiweiTheme(
          appearance: appearance,
          brightness: Brightness.light,
          motion: motion,
          dynamicScheme:
              appearance.dynamicColor ? lightDynamic : null,
        );
        final darkTheme = buildJiweiTheme(
          appearance: appearance,
          brightness: Brightness.dark,
          motion: motion,
          dynamicScheme: appearance.dynamicColor ? darkDynamic : null,
        );
        return MaterialApp(
          debugShowCheckedModeBanner: false,
          title: 'Jiwei 积微',
          theme: lightTheme,
          darkTheme: darkTheme,
          themeMode: switch (appearance.themeMode) {
            AppThemeMode.system => ThemeMode.system,
            AppThemeMode.light => ThemeMode.light,
            AppThemeMode.dark => ThemeMode.dark,
          },
          locale: const Locale('zh', 'CN'),
          supportedLocales: const [Locale('zh', 'CN'), Locale('en', 'US')],
          localizationsDelegates: GlobalMaterialLocalizations.delegates,
          home: const AppShell(),
          onGenerateRoute: _generateRoute,
        );
      },
    );
  }

  Route<dynamic>? _generateRoute(RouteSettings routeSettings) {
    switch (routeSettings.name) {
      case AppRoutes.subject:
        final args = routeSettings.arguments;
        if (args is! SubjectRouteArguments) return null;
        return MaterialPageRoute<void>(
          settings: routeSettings,
          builder: (_) => SubjectPage(type: args.type),
        );
      case AppRoutes.deck:
        final args = routeSettings.arguments;
        if (args is! DeckRouteArguments) return null;
        return MaterialPageRoute<void>(
          settings: routeSettings,
          builder: (_) => DeckPage(type: args.type, fileName: args.fileName),
        );
      case AppRoutes.word:
        final args = routeSettings.arguments;
        if (args is! WordRouteArguments) return null;
        return MaterialPageRoute<void>(
          settings: routeSettings,
          builder: (_) => WordPage(
            type: args.type,
            fileName: args.fileName,
            wordIndex: args.wordIndex,
          ),
        );
      case AppRoutes.search:
        final args = routeSettings.arguments;
        if (args is! SearchRouteArguments) return null;
        return MaterialPageRoute<void>(
          settings: routeSettings,
          builder: (_) => SearchPage(
            type: args.type,
            fileName: args.fileName,
            initialBookmarkMode: args.bookmarkMode,
          ),
        );
      default:
        return null;
    }
  }
}
