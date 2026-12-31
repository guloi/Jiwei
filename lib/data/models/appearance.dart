import 'json_helpers.dart';

enum AppThemeMode {
  system('SYSTEM', '系统'),
  light('LIGHT', '浅色'),
  dark('DARK', '深色');

  const AppThemeMode(this.wire, this.label);
  final String wire;
  final String label;

  static AppThemeMode fromWire(String? value) {
    final normalized = value?.trim().toUpperCase();
    return AppThemeMode.values.firstWhere(
      (item) => item.wire == normalized,
      orElse: () => AppThemeMode.system,
    );
  }
}

enum ColorSpec {
  spec2021('SPEC_2021', 'SPEC 2021', 0.42, 0.78, 0.90, 0.30),
  spec2025('SPEC_2025', 'SPEC 2025', 0.46, 0.80, 0.92, 0.34),
  spec2026('SPEC_2026', 'SPEC 2026', 0.50, 0.82, 0.95, 0.38);

  const ColorSpec(
    this.wire,
    this.label,
    this.lightPrimary,
    this.darkPrimary,
    this.lightContainer,
    this.darkContainer,
  );

  final String wire;
  final String label;
  final double lightPrimary;
  final double darkPrimary;
  final double lightContainer;
  final double darkContainer;

  static ColorSpec fromWire(String? value) {
    final normalized = value?.trim().toUpperCase();
    return ColorSpec.values.firstWhere(
      (item) => item.wire == normalized,
      orElse: () => ColorSpec.spec2025,
    );
  }
}

enum ColorStyle {
  tonal('TONAL', '柔和', 0, 60, 0.85),
  vibrant('VIBRANT', '鲜明', 15, 75, 1.10),
  expressive('EXPRESSIVE', '表达', 45, -45, 1.15),
  fidelity('FIDELITY', '忠实', 0, 0, 1.00),
  mono('MONO', '单色', 0, 0, 0.18);

  const ColorStyle(
    this.wire,
    this.label,
    this.secondaryHue,
    this.tertiaryHue,
    this.satScale,
  );

  final String wire;
  final String label;
  final double secondaryHue;
  final double tertiaryHue;
  final double satScale;

  static ColorStyle fromWire(String? value) {
    final normalized = value?.trim().toUpperCase();
    return ColorStyle.values.firstWhere(
      (item) => item.wire == normalized,
      orElse: () => ColorStyle.expressive,
    );
  }
}

enum AccentPreset {
  lime('LIME', '青柠', 0xFF5E7D17),
  ocean('OCEAN', '海盐', 0xFF2F6F9F),
  sakura('SAKURA', '樱粉', 0xFFB05A7A),
  amber('AMBER', '琥珀', 0xFFA66A1E),
  forest('FOREST', '苔绿', 0xFF3F6B4A),
  graphite('GRAPHITE', '石墨', 0xFF6E7278),
  custom('CUSTOM', '自定义', 0xFF5E7D17);

  const AccentPreset(this.wire, this.label, this.seed);
  final String wire;
  final String label;
  final int seed;

  static AccentPreset fromWire(String? value) {
    final normalized = value?.trim().toUpperCase();
    return AccentPreset.values.firstWhere(
      (item) => item.wire == normalized,
      orElse: () => AccentPreset.lime,
    );
  }
}

class AppearanceSettings {
  const AppearanceSettings({
    this.themeMode = AppThemeMode.system,
    this.colorSpec = ColorSpec.spec2025,
    this.colorStyle = ColorStyle.expressive,
    this.accent = AccentPreset.lime,
    this.customAccent = 0xFF5E7D17,
    this.dynamicColor = false,
  });

  final AppThemeMode themeMode;
  final ColorSpec colorSpec;
  final ColorStyle colorStyle;
  final AccentPreset accent;
  final int customAccent;
  final bool dynamicColor;

  AppearanceSettings copyWith({
    AppThemeMode? themeMode,
    ColorSpec? colorSpec,
    ColorStyle? colorStyle,
    AccentPreset? accent,
    int? customAccent,
    bool? dynamicColor,
  }) {
    return AppearanceSettings(
      themeMode: themeMode ?? this.themeMode,
      colorSpec: colorSpec ?? this.colorSpec,
      colorStyle: colorStyle ?? this.colorStyle,
      accent: accent ?? this.accent,
      customAccent: customAccent ?? this.customAccent,
      dynamicColor: dynamicColor ?? this.dynamicColor,
    );
  }

  Map<String, dynamic> toJson() => {
        'themeMode': themeMode.wire,
        'colorSpec': colorSpec.wire,
        'colorStyle': colorStyle.wire,
        'accent': accent.wire,
        'customAccent': customAccent,
        'dynamicColor': dynamicColor,
      };

  factory AppearanceSettings.fromJson(Map<String, dynamic> json) {
    return AppearanceSettings(
      themeMode: AppThemeMode.fromWire(jsonString(json['themeMode'])),
      colorSpec: ColorSpec.fromWire(jsonString(json['colorSpec'])),
      colorStyle: ColorStyle.fromWire(jsonString(json['colorStyle'])),
      accent: AccentPreset.fromWire(jsonString(json['accent'])),
      customAccent: jsonInt(json['customAccent']) ?? 0xFF5E7D17,
      dynamicColor: jsonBool(json['dynamicColor']) ?? false,
    );
  }
}
