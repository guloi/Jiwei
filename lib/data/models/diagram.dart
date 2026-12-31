import 'dart:convert';

import 'json_helpers.dart';

class DiagramCommand {
  const DiagramCommand(this.type, this.data);
  final String type;
  final Map<String, dynamic> data;

  double? number(String key) {
    final value = data[key];
    if (value is num) return value.toDouble();
    if (value is String) return double.tryParse(value);
    return null;
  }

  bool boolean(String key, {bool fallback = false}) {
    final value = data[key];
    return value is bool ? value : fallback;
  }

  String? string(String key) {
    final value = data[key];
    return value is String ? value : null;
  }
}

class DiagramSpec {
  const DiagramSpec({
    required this.xMin,
    required this.xMax,
    required this.yMin,
    required this.yMax,
    required this.showAxes,
    required this.showGrid,
    required this.commands,
  });

  final double xMin;
  final double xMax;
  final double yMin;
  final double yMax;
  final bool showAxes;
  final bool showGrid;
  final List<DiagramCommand> commands;

  factory DiagramSpec.fromJson(Map<String, dynamic> json) {
    var xMin = jsonDouble(json['xMin']) ?? -5;
    var xMax = jsonDouble(json['xMax']) ?? 5;
    var yMin = jsonDouble(json['yMin']) ?? -5;
    var yMax = jsonDouble(json['yMax']) ?? 5;
    if (xMax <= xMin) {
      xMin = -5;
      xMax = 5;
    }
    if (yMax <= yMin) {
      yMin = -5;
      yMax = 5;
    }
    final commands = <DiagramCommand>[];
    final rawCommands = json['commands'];
    if (rawCommands is List) {
      for (final raw in rawCommands) {
        if (raw is! Map) continue;
        final map = Map<String, dynamic>.from(raw);
        final type = map['type'];
        if (type is String && type.trim().isNotEmpty) {
          commands.add(DiagramCommand(type.trim().toLowerCase(), map));
        }
      }
    }
    return DiagramSpec(
      xMin: xMin,
      xMax: xMax,
      yMin: yMin,
      yMax: yMax,
      showAxes: jsonBool(json['showAxes']) ?? true,
      showGrid: jsonBool(json['showGrid']) ?? false,
      commands: commands,
    );
  }

  Map<String, dynamic> toJson() => {
        'xMin': xMin,
        'xMax': xMax,
        'yMin': yMin,
        'yMax': yMax,
        'showAxes': showAxes,
        'showGrid': showGrid,
        'commands': [
          for (final command in commands)
            {
              ...Map<String, dynamic>.from(command.data),
              'type': command.type,
            },
        ],
      };

  static DiagramSpec? parse(String? raw) {
    final text = raw?.trim() ?? '';
    if (text.isEmpty) return null;
    try {
      final decoded = jsonDecode(text);
      if (decoded is! Map) return null;
      return DiagramSpec.fromJson(Map<String, dynamic>.from(decoded));
    } catch (_) {
      return null;
    }
  }
}
