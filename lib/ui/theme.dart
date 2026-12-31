import 'package:material_ui/material_ui.dart';

import '../data/models.dart';

const _fontFallback = <String>[
  'Noto Sans CJK SC',
  'Noto Sans SC',
  'Source Han Sans SC',
  'Microsoft YaHei',
  'PingFang SC',
];

Color _hsl(
  Color seed,
  double lightness, {
  double hueShift = 0,
  double saturationScale = 1,
}) {
  final hsl = HSLColor.fromColor(seed);
  final hue = (hsl.hue + hueShift) % 360;
  final saturation =
      (hsl.saturation * saturationScale).clamp(0.05, 1.0).toDouble();
  final light = lightness.clamp(0.03, 0.98).toDouble();
  return HSLColor.fromAHSL(1, hue, saturation, light).toColor();
}

Color _onColor(Color background) {
  return background.computeLuminance() > 0.5
      ? const Color(0xFF1B1B1F)
      : Colors.white;
}

/// Material 3 scheme seeded by the user's accent. [ColorSpec] shifts the
/// tonal range, while [ColorStyle] controls hue offsets and saturation.
ColorScheme seededScheme({
  required Color seed,
  required ColorStyle style,
  required ColorSpec spec,
  required bool dark,
}) {
  final sat = style.satScale;
  final secondarySat = 0.65 * sat;
  final primary = _hsl(
    seed,
    dark ? spec.darkPrimary : spec.lightPrimary,
    saturationScale: sat,
  );
  final primaryContainer = _hsl(
    seed,
    dark ? spec.darkContainer : spec.lightContainer,
    saturationScale: sat,
  );
  final secondary = _hsl(
    seed,
    dark ? 0.74 : 0.40,
    hueShift: style.secondaryHue,
    saturationScale: secondarySat,
  );
  final secondaryContainer = _hsl(
    seed,
    dark ? spec.darkContainer : spec.lightContainer,
    hueShift: style.secondaryHue,
    saturationScale: secondarySat,
  );
  final tertiary = _hsl(
    seed,
    dark ? 0.76 : 0.36,
    hueShift: style.tertiaryHue,
    saturationScale: sat,
  );
  final tertiaryContainer = _hsl(
    seed,
    dark ? spec.darkContainer : spec.lightContainer,
    hueShift: style.tertiaryHue,
    saturationScale: sat,
  );
  final base = ColorScheme.fromSeed(
    seedColor: seed,
    brightness: dark ? Brightness.dark : Brightness.light,
  );
  if (dark) {
    return base.copyWith(
      primary: primary,
      onPrimary: _onColor(primary),
      primaryContainer: primaryContainer,
      onPrimaryContainer: _onColor(primaryContainer),
      inversePrimary: _hsl(seed, 0.40, saturationScale: sat),
      secondary: secondary,
      onSecondary: _onColor(secondary),
      secondaryContainer: secondaryContainer,
      onSecondaryContainer: _onColor(secondaryContainer),
      tertiary: tertiary,
      onTertiary: _onColor(tertiary),
      tertiaryContainer: tertiaryContainer,
      onTertiaryContainer: _onColor(tertiaryContainer),
      surface: _hsl(seed, 0.07, saturationScale: 0.16),
      onSurface: _hsl(seed, 0.92, saturationScale: 0.15),
      surfaceVariant: _hsl(seed, 0.16, saturationScale: 0.25),
      onSurfaceVariant: _hsl(seed, 0.78, saturationScale: 0.30),
      outline: _hsl(seed, 0.55, saturationScale: 0.30),
      outlineVariant: _hsl(seed, 0.30, saturationScale: 0.30),
      surfaceBright: _hsl(seed, 0.20, saturationScale: 0.22),
      surfaceDim: _hsl(seed, 0.04, saturationScale: 0.15),
      surfaceContainerLowest: _hsl(seed, 0.04, saturationScale: 0.15),
      surfaceContainerLow: _hsl(seed, 0.08, saturationScale: 0.17),
      surfaceContainer: _hsl(seed, 0.12, saturationScale: 0.19),
      surfaceContainerHigh: _hsl(seed, 0.16, saturationScale: 0.21),
      surfaceContainerHighest: _hsl(seed, 0.20, saturationScale: 0.23),
      inverseSurface: _hsl(seed, 0.92, saturationScale: 0.15),
      onInverseSurface: _hsl(seed, 0.12, saturationScale: 0.25),
      scrim: Colors.black,
    );
  }
  return base.copyWith(
    primary: primary,
    onPrimary: _onColor(primary),
    primaryContainer: primaryContainer,
    onPrimaryContainer: _onColor(primaryContainer),
    inversePrimary: _hsl(seed, 0.80, saturationScale: sat),
    secondary: secondary,
    onSecondary: _onColor(secondary),
    secondaryContainer: secondaryContainer,
    onSecondaryContainer: _onColor(secondaryContainer),
    tertiary: tertiary,
    onTertiary: _onColor(tertiary),
    tertiaryContainer: tertiaryContainer,
    onTertiaryContainer: _onColor(tertiaryContainer),
    surface: _hsl(seed, 0.985, saturationScale: 0.16),
    onSurface: _hsl(seed, 0.12, saturationScale: 0.35),
    surfaceVariant: _hsl(seed, 0.93, saturationScale: 0.25),
    onSurfaceVariant: _hsl(seed, 0.35, saturationScale: 0.30),
    outline: _hsl(seed, 0.55, saturationScale: 0.25),
    outlineVariant: _hsl(seed, 0.80, saturationScale: 0.25),
    surfaceBright: _hsl(seed, 0.99, saturationScale: 0.12),
    surfaceDim: _hsl(seed, 0.86, saturationScale: 0.20),
    surfaceContainerLowest: _hsl(seed, 0.99, saturationScale: 0.10),
    surfaceContainerLow: _hsl(seed, 0.97, saturationScale: 0.14),
    surfaceContainer: _hsl(seed, 0.95, saturationScale: 0.18),
    surfaceContainerHigh: _hsl(seed, 0.93, saturationScale: 0.22),
    surfaceContainerHighest: _hsl(seed, 0.91, saturationScale: 0.25),
    inverseSurface: _hsl(seed, 0.18, saturationScale: 0.20),
    onInverseSurface: _hsl(seed, 0.95, saturationScale: 0.15),
    scrim: Colors.black,
  );
}

Color seedColorFor(AppearanceSettings appearance) {
  return Color(
    appearance.accent == AccentPreset.custom
        ? appearance.customAccent
        : appearance.accent.seed,
  );
}

ThemeData buildJiweiTheme({
  required AppearanceSettings appearance,
  required Brightness brightness,
  required bool motion,
  ColorScheme? dynamicScheme,
}) {
  final dark = brightness == Brightness.dark;
  final scheme = dynamicScheme ??
      seededScheme(
        seed: seedColorFor(appearance),
        style: appearance.colorStyle,
        spec: appearance.colorSpec,
        dark: dark,
      );

  final base = ThemeData(
    colorScheme: scheme,
    brightness: brightness,
    useMaterial3: true,
    fontFamilyFallback: _fontFallback,
    scaffoldBackgroundColor: scheme.surface,
    visualDensity: VisualDensity.standard,
    splashFactory: InkSparkle.splashFactory,
  );

  final textTheme = base.textTheme.copyWith(
    displayLarge: base.textTheme.displayLarge?.copyWith(
      fontWeight: FontWeight.w800,
      letterSpacing: -1.5,
    ),
    displayMedium: base.textTheme.displayMedium?.copyWith(
      fontWeight: FontWeight.w800,
      letterSpacing: -1.0,
    ),
    displaySmall: base.textTheme.displaySmall?.copyWith(
      fontWeight: FontWeight.w700,
      letterSpacing: -0.6,
    ),
    headlineLarge: base.textTheme.headlineLarge?.copyWith(
      fontWeight: FontWeight.w800,
      letterSpacing: -0.5,
    ),
    headlineMedium: base.textTheme.headlineMedium?.copyWith(
      fontWeight: FontWeight.w700,
      letterSpacing: -0.3,
    ),
    headlineSmall: base.textTheme.headlineSmall?.copyWith(
      fontWeight: FontWeight.w700,
    ),
    titleLarge: base.textTheme.titleLarge?.copyWith(
      fontWeight: FontWeight.w700,
    ),
    titleMedium: base.textTheme.titleMedium?.copyWith(
      fontWeight: FontWeight.w600,
    ),
    titleSmall: base.textTheme.titleSmall?.copyWith(
      fontWeight: FontWeight.w600,
    ),
    bodyLarge: base.textTheme.bodyLarge?.copyWith(height: 1.55),
    bodyMedium: base.textTheme.bodyMedium?.copyWith(height: 1.5),
  );

  final roundedShape = RoundedRectangleBorder(
    borderRadius: BorderRadius.circular(22),
  );
  final pageTransitions = PageTransitionsTheme(
    builders: {
      TargetPlatform.android:
          motion ? const FadeForwardsPageTransitionsBuilder() : const _NoPageTransitionsBuilder(),
      TargetPlatform.windows:
          motion ? const FadeForwardsPageTransitionsBuilder() : const _NoPageTransitionsBuilder(),
      TargetPlatform.linux:
          motion ? const FadeForwardsPageTransitionsBuilder() : const _NoPageTransitionsBuilder(),
    },
  );

  return base.copyWith(
    textTheme: textTheme,
    pageTransitionsTheme: pageTransitions,
    appBarTheme: AppBarThemeData(
      backgroundColor: scheme.surface,
      foregroundColor: scheme.onSurface,
      elevation: 0,
      scrolledUnderElevation: 0,
      centerTitle: false,
      surfaceTintColor: Colors.transparent,
      titleTextStyle: textTheme.titleLarge?.copyWith(color: scheme.onSurface),
    ),
    cardTheme: CardThemeData(
      color: scheme.surfaceContainerLow,
      elevation: 0,
      margin: EdgeInsets.zero,
      clipBehavior: Clip.antiAlias,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(28)),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        shape: roundedShape,
        padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 15),
        textStyle: textTheme.labelLarge,
      ),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: OutlinedButton.styleFrom(
        shape: roundedShape,
        padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 14),
        textStyle: textTheme.labelLarge,
        side: BorderSide(color: scheme.outlineVariant),
      ),
    ),
    textButtonTheme: TextButtonThemeData(
      style: TextButton.styleFrom(
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
        textStyle: textTheme.labelLarge,
      ),
    ),
    iconButtonTheme: IconButtonThemeData(
      style: IconButton.styleFrom(
        foregroundColor: scheme.onSurfaceVariant,
      ),
    ),
    inputDecorationTheme: const InputDecorationThemeData(
      border: OutlineInputBorder(
        borderRadius: BorderRadius.all(Radius.circular(18)),
      ),
      filled: true,
    ),
    snackBarTheme: SnackBarThemeData(
      behavior: SnackBarBehavior.floating,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
    ),
    dividerTheme: DividerThemeData(
      color: scheme.outlineVariant.withValues(alpha: 0.55),
      thickness: 1,
      space: 1,
    ),
    dialogTheme: DialogThemeData(
      backgroundColor: scheme.surfaceContainerHigh,
      surfaceTintColor: Colors.transparent,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(30)),
    ),
  );
}

class _NoPageTransitionsBuilder extends PageTransitionsBuilder {
  const _NoPageTransitionsBuilder();

  @override
  Widget buildTransitions<T>(
    PageRoute<T> route,
    BuildContext context,
    Animation<double> animation,
    Animation<double> secondaryAnimation,
    Widget child,
  ) {
    return child;
  }
}
