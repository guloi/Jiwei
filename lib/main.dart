import 'package:material_ui/material_ui.dart';

import 'app.dart';
import 'data/models.dart';
import 'services/app_services.dart';
import 'ui/theme.dart';
import 'util/errors.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const BootApp());
}

class BootApp extends StatefulWidget {
  const BootApp({super.key});

  @override
  State<BootApp> createState() => _BootAppState();
}

class _BootAppState extends State<BootApp> {
  late Future<AppServices> _future;

  @override
  void initState() {
    super.initState();
    _future = AppServices.create();
  }

  void _retry() {
    setState(() {
      _future = AppServices.create();
    });
  }

  @override
  Widget build(BuildContext context) {
    return FutureBuilder<AppServices>(
      future: _future,
      builder: (context, snapshot) {
        if (snapshot.connectionState != ConnectionState.done) {
          return const _BootSplash();
        }
        if (snapshot.hasError) {
          return _BootError(error: snapshot.error, onRetry: _retry);
        }
        return JiweiApp(services: snapshot.requireData);
      },
    );
  }
}

class _BootSplash extends StatelessWidget {
  const _BootSplash();

  @override
  Widget build(BuildContext context) {
    final theme = buildJiweiTheme(
      appearance: const AppearanceSettings(),
      brightness:
          WidgetsBinding.instance.platformDispatcher.platformBrightness,
      motion: true,
    );
    return MaterialApp(
      debugShowCheckedModeBanner: false,
      theme: theme,
      home: const _SplashBody(),
    );
  }
}

class _SplashBody extends StatelessWidget {
  const _SplashBody();

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Scaffold(
      body: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            ClipRRect(
              borderRadius: BorderRadius.circular(30),
              child: Image.asset(
                'assets/jiwei_icon.png',
                width: 88,
                height: 88,
                fit: BoxFit.cover,
              ),
            ),
            const SizedBox(height: 26),
            Text(
              'Jiwei',
              style: Theme.of(context).textTheme.displaySmall?.copyWith(
                    fontWeight: FontWeight.w800,
                  ),
            ),
            const SizedBox(height: 6),
            Text(
              '积微成著',
              style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                    color: scheme.onSurfaceVariant,
                    letterSpacing: 4,
                  ),
            ),
            const SizedBox(height: 34),
            const SizedBox(
              width: 28,
              height: 28,
              child: CircularProgressIndicator(strokeWidth: 2.5),
            ),
          ],
        ),
      ),
    );
  }
}

class _BootError extends StatelessWidget {
  const _BootError({required this.error, required this.onRetry});

  final Object? error;
  final VoidCallback onRetry;

  @override
  Widget build(BuildContext context) {
    final theme = buildJiweiTheme(
      appearance: const AppearanceSettings(),
      brightness:
          WidgetsBinding.instance.platformDispatcher.platformBrightness,
      motion: true,
    );
    return MaterialApp(
      debugShowCheckedModeBanner: false,
      theme: theme,
      home: Builder(
        builder: (context) {
          final scheme = Theme.of(context).colorScheme;
          return Scaffold(
            body: Center(
              child: Padding(
                padding: const EdgeInsets.all(32),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Icon(Icons.error_outline_rounded, size: 52,
                        color: scheme.error),
                    const SizedBox(height: 18),
                    Text(
                      '无法打开本地数据库',
                      style: Theme.of(context).textTheme.headlineSmall,
                    ),
                    const SizedBox(height: 8),
                    Text(
                      error == null ? '未知错误' : readableMessage(error!),
                      textAlign: TextAlign.center,
                      style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                            color: scheme.onSurfaceVariant,
                          ),
                    ),
                    const SizedBox(height: 24),
                    FilledButton.tonal(
                      onPressed: onRetry,
                      child: const Text('重试'),
                    ),
                  ],
                ),
              ),
            ),
          );
        },
      ),
    );
  }
}
