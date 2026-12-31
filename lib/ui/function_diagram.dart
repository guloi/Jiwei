import 'dart:math' as math;

import 'package:material_ui/material_ui.dart';

import '../data/models.dart';
import '../math/math_expression.dart';

class FunctionDiagram extends StatelessWidget {
  const FunctionDiagram({super.key, required this.spec});

  final DiagramSpec spec;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Container(
      height: 300,
      width: double.infinity,
      decoration: BoxDecoration(
        color: scheme.surfaceContainerLowest,
        borderRadius: BorderRadius.circular(22),
        border: Border.all(
          color: scheme.outlineVariant.withValues(alpha: 0.45),
        ),
      ),
      clipBehavior: Clip.antiAlias,
      child: RepaintBoundary(
        child: CustomPaint(
          painter: _DiagramPainter(
            spec: spec,
            functionColor: scheme.primary,
            lineColor: scheme.onSurface,
            axisColor: scheme.outline,
            gridColor: scheme.outlineVariant.withValues(alpha: 0.42),
            textColor: scheme.onSurface,
          ),
        ),
      ),
    );
  }
}

class _DiagramPainter extends CustomPainter {
  _DiagramPainter({
    required this.spec,
    required this.functionColor,
    required this.lineColor,
    required this.axisColor,
    required this.gridColor,
    required this.textColor,
  });

  final DiagramSpec spec;
  final Color functionColor;
  final Color lineColor;
  final Color axisColor;
  final Color gridColor;
  final Color textColor;

  double _mapX(double x, double left, double right) {
    return left + ((x - spec.xMin) / (spec.xMax - spec.xMin)) * (right - left);
  }

  double _mapY(double y, double top, double bottom) {
    return bottom - ((y - spec.yMin) / (spec.yMax - spec.yMin)) * (bottom - top);
  }

  @override
  void paint(Canvas canvas, Size size) {
    const padding = 20.0;
    final left = padding;
    final top = padding;
    final right = size.width - padding;
    final bottom = size.height - padding;
    if (right <= left || bottom <= top) return;

    if (spec.showGrid) {
      final xStep = _niceStep(spec.xMax - spec.xMin);
      var x = (spec.xMin / xStep).ceil() * xStep;
      while (x <= spec.xMax + 1e-9) {
        final dx = _mapX(x, left, right);
        canvas.drawLine(
          Offset(dx, top),
          Offset(dx, bottom),
          Paint()
            ..color = gridColor
            ..strokeWidth = 1,
        );
        x += xStep;
      }
      final yStep = _niceStep(spec.yMax - spec.yMin);
      var y = (spec.yMin / yStep).ceil() * yStep;
      while (y <= spec.yMax + 1e-9) {
        final dy = _mapY(y, top, bottom);
        canvas.drawLine(
          Offset(left, dy),
          Offset(right, dy),
          Paint()
            ..color = gridColor
            ..strokeWidth = 1,
        );
        y += yStep;
      }
    }

    if (spec.showAxes) {
      final xAxisY = _mapY(0.clamp(spec.yMin, spec.yMax).toDouble(), top, bottom);
      final yAxisX = _mapX(0.clamp(spec.xMin, spec.xMax).toDouble(), left, right);
      final axisPaint = Paint()
        ..color = axisColor
        ..strokeWidth = 1.4
        ..strokeCap = StrokeCap.round;
      canvas.drawLine(Offset(left, xAxisY), Offset(right, xAxisY), axisPaint);
      canvas.drawLine(Offset(yAxisX, bottom), Offset(yAxisX, top), axisPaint);
      _arrowHead(canvas, Offset(right, xAxisY), 0, axisColor, 1.4, 9);
      _arrowHead(canvas, Offset(yAxisX, top), -math.pi / 2, axisColor, 1.4, 9);
    }

    canvas.save();
    canvas.clipRect(Rect.fromLTRB(left, top, right, bottom));
    for (final command in spec.commands) {
      switch (command.type) {
        case 'function':
          _drawFunction(canvas, command, left, top, right, bottom);
          break;
        case 'line':
          _drawLine(canvas, command, left, top, right, bottom);
          break;
        case 'arrow':
          _drawArrow(canvas, command, left, top, right, bottom);
          break;
        case 'circle':
          _drawCircle(canvas, command, left, top, right, bottom);
          break;
        case 'rect':
          _drawRect(canvas, command, left, top, right, bottom);
          break;
        case 'polygon':
          _drawPolygon(canvas, command, left, top, right, bottom);
          break;
        case 'point':
          _drawPoint(canvas, command, left, top, right, bottom);
          break;
        default:
          break;
      }
    }
    canvas.restore();

    if (spec.showAxes) {
      final xAxisY = _mapY(0.clamp(spec.yMin, spec.yMax).toDouble(), top, bottom);
      final yAxisX = _mapX(0.clamp(spec.xMin, spec.xMax).toDouble(), left, right);
      _text(canvas, 'x', Offset(right - 4, xAxisY - 18), axisColor, 12,
          TextAlign.left);
      _text(canvas, 'y', Offset(yAxisX + 6, top - 2), axisColor, 12,
          TextAlign.left);
    }

    for (final command in spec.commands) {
      if (command.type != 'text') continue;
      final text = command.string('text') ?? '';
      if (text.trim().isEmpty) continue;
      final x = command.number('x');
      final y = command.number('y');
      if (x == null || y == null) continue;
      final align = command.string('align') ?? 'center';
      final textAlign = switch (align) {
        'left' => TextAlign.left,
        'right' => TextAlign.right,
        _ => TextAlign.center,
      };
      final size = (command.number('size') ?? 14).clamp(8, 48).toDouble();
      _text(
        canvas,
        text,
        Offset(_mapX(x, left, right), _mapY(y, top, bottom)),
        _parseColor(command.string('color'), textColor),
        size,
        textAlign,
      );
    }
  }

  void _drawFunction(
    Canvas canvas,
    DiagramCommand command,
    double left,
    double top,
    double right,
    double bottom,
  ) {
    final expressionText = command.string('expr') ?? '';
    if (expressionText.trim().isEmpty) return;
    late final MathExpression expression;
    try {
      expression = MathExpression.parse(expressionText);
    } catch (_) {
      return;
    }
    var from = command.number('xMin') ?? spec.xMin;
    var to = command.number('xMax') ?? spec.xMax;
    if (!(to > from)) {
      from = spec.xMin;
      to = spec.xMax;
    }
    const samples = 360;
    final path = Path();
    var started = false;
    final yMargin = (spec.yMax - spec.yMin) * 4;
    for (var index = 0; index < samples; index++) {
      final x = from + (to - from) * index / (samples - 1);
      final y = expression.evaluate(x);
      if (!x.isFinite ||
          !y.isFinite ||
          y < spec.yMin - yMargin ||
          y > spec.yMax + yMargin) {
        started = false;
        continue;
      }
      final px = _mapX(x, left, right);
      final py = _mapY(y, top, bottom);
      if (!px.isFinite || !py.isFinite) {
        started = false;
        continue;
      }
      if (started) {
        path.lineTo(px, py);
      } else {
        path.moveTo(px, py);
        started = true;
      }
    }
    canvas.drawPath(
      path,
      Paint()
        ..color = _parseColor(command.string('color'), functionColor)
        ..strokeWidth = _strokeWidth(command.number('strokeWidth'))
        ..style = PaintingStyle.stroke
        ..strokeCap = StrokeCap.round
        ..strokeJoin = StrokeJoin.round,
    );
  }

  void _drawLine(
    Canvas canvas,
    DiagramCommand command,
    double left,
    double top,
    double right,
    double bottom,
  ) {
    final x1 = command.number('x1');
    final y1 = command.number('y1');
    final x2 = command.number('x2');
    final y2 = command.number('y2');
    if (x1 == null || y1 == null || x2 == null || y2 == null) return;
    canvas.drawLine(
      Offset(_mapX(x1, left, right), _mapY(y1, top, bottom)),
      Offset(_mapX(x2, left, right), _mapY(y2, top, bottom)),
      Paint()
        ..color = _parseColor(command.string('color'), lineColor)
        ..strokeWidth = _strokeWidth(command.number('strokeWidth'))
        ..strokeCap = StrokeCap.round,
    );
  }

  void _drawArrow(
    Canvas canvas,
    DiagramCommand command,
    double left,
    double top,
    double right,
    double bottom,
  ) {
    final x1 = command.number('x1');
    final y1 = command.number('y1');
    final x2 = command.number('x2');
    final y2 = command.number('y2');
    if (x1 == null || y1 == null || x2 == null || y2 == null) return;
    final start = Offset(_mapX(x1, left, right), _mapY(y1, top, bottom));
    final end = Offset(_mapX(x2, left, right), _mapY(y2, top, bottom));
    final color = _parseColor(command.string('color'), lineColor);
    final width = _strokeWidth(command.number('strokeWidth'));
    canvas.drawLine(
      start,
      end,
      Paint()
        ..color = color
        ..strokeWidth = width
        ..strokeCap = StrokeCap.round,
    );
    final angle = math.atan2(end.dy - start.dy, end.dx - start.dx);
    _arrowHead(canvas, end, angle, color, width, math.max(9, width * 3.5));
  }

  void _drawCircle(
    Canvas canvas,
    DiagramCommand command,
    double left,
    double top,
    double right,
    double bottom,
  ) {
    final cx = command.number('cx');
    final cy = command.number('cy');
    final r = command.number('r');
    if (cx == null || cy == null || r == null) return;
    final center = Offset(_mapX(cx, left, right), _mapY(cy, top, bottom));
    final radiusX = (_mapX(cx + r, left, right) - center.dx).abs();
    final radiusY = (_mapY(cy + r, top, bottom) - center.dy).abs();
    final paint = Paint()
      ..color = _parseColor(command.string('color'), functionColor)
      ..strokeWidth = _strokeWidth(command.number('strokeWidth'));
    if (command.boolean('fill')) {
      paint.style = PaintingStyle.fill;
    } else {
      paint.style = PaintingStyle.stroke;
    }
    canvas.drawOval(
      Rect.fromCenter(
        center: center,
        width: radiusX * 2,
        height: radiusY * 2,
      ),
      paint,
    );
  }

  void _drawRect(
    Canvas canvas,
    DiagramCommand command,
    double left,
    double top,
    double right,
    double bottom,
  ) {
    final x = command.number('x');
    final y = command.number('y');
    final width = command.number('width');
    final height = command.number('height');
    if (x == null || y == null || width == null || height == null) return;
    final x1 = _mapX(x, left, right);
    final x2 = _mapX(x + width, left, right);
    final y1 = _mapY(y, top, bottom);
    final y2 = _mapY(y + height, top, bottom);
    final paint = Paint()
      ..color = _parseColor(command.string('color'), lineColor)
      ..strokeWidth = _strokeWidth(command.number('strokeWidth'));
    if (command.boolean('fill')) {
      paint.style = PaintingStyle.fill;
    } else {
      paint.style = PaintingStyle.stroke;
    }
    canvas.drawRect(
      Rect.fromLTRB(
        math.min(x1, x2),
        math.min(y1, y2),
        math.max(x1, x2),
        math.max(y1, y2),
      ),
      paint,
    );
  }

  void _drawPolygon(
    Canvas canvas,
    DiagramCommand command,
    double left,
    double top,
    double right,
    double bottom,
  ) {
    final rawPoints = command.data['points'];
    if (rawPoints is! List) return;
    final points = <Offset>[];
    for (final raw in rawPoints) {
      if (raw is! Map) continue;
      final x = raw['x'];
      final y = raw['y'];
      if (x is! num || y is! num) continue;
      points.add(
        Offset(
          _mapX(x.toDouble(), left, right),
          _mapY(y.toDouble(), top, bottom),
        ),
      );
    }
    if (points.length < 2) return;
    final path = Path()..moveTo(points.first.dx, points.first.dy);
    for (var index = 1; index < points.length; index++) {
      path.lineTo(points[index].dx, points[index].dy);
    }
    if (command.boolean('closed', fallback: true)) path.close();
    final paint = Paint()
      ..color = _parseColor(command.string('color'), lineColor)
      ..strokeWidth = _strokeWidth(command.number('strokeWidth'))
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round;
    if (command.boolean('fill')) {
      paint.style = PaintingStyle.fill;
    } else {
      paint.style = PaintingStyle.stroke;
    }
    canvas.drawPath(path, paint);
  }

  void _drawPoint(
    Canvas canvas,
    DiagramCommand command,
    double left,
    double top,
    double right,
    double bottom,
  ) {
    final x = command.number('x');
    final y = command.number('y');
    if (x == null || y == null) return;
    final radius = (command.number('r') ?? 4).clamp(1, 16).toDouble();
    canvas.drawCircle(
      Offset(_mapX(x, left, right), _mapY(y, top, bottom)),
      radius,
      Paint()..color = _parseColor(command.string('color'), functionColor),
    );
  }

  void _arrowHead(
    Canvas canvas,
    Offset end,
    double angle,
    Color color,
    double strokeWidth,
    double headLength,
  ) {
    const spread = 0.45;
    final first = Offset(
      end.dx - math.cos(angle - spread) * headLength,
      end.dy - math.sin(angle - spread) * headLength,
    );
    final second = Offset(
      end.dx - math.cos(angle + spread) * headLength,
      end.dy - math.sin(angle + spread) * headLength,
    );
    final paint = Paint()
      ..color = color
      ..strokeWidth = strokeWidth
      ..strokeCap = StrokeCap.round;
    canvas.drawLine(end, first, paint);
    canvas.drawLine(end, second, paint);
  }

  void _text(
    Canvas canvas,
    String text,
    Offset point,
    Color color,
    double fontSize,
    TextAlign align,
  ) {
    final painter = TextPainter(
      text: TextSpan(
        text: text,
        style: TextStyle(color: color, fontSize: fontSize),
      ),
      textDirection: TextDirection.ltr,
    )..layout();
    var dx = point.dx;
    if (align == TextAlign.center) dx -= painter.width / 2;
    if (align == TextAlign.right) dx -= painter.width;
    painter.paint(canvas, Offset(dx, point.dy - painter.height / 2));
  }

  double _niceStep(double range) {
    final raw = math.max(range / 8, 1e-9);
    final exponent = (math.log(raw) / math.ln10).floor();
    final scale = math.pow(10, exponent).toDouble();
    final fraction = raw / scale;
    final double nice;
    if (fraction <= 1) {
      nice = 1;
    } else if (fraction <= 2) {
      nice = 2;
    } else if (fraction <= 5) {
      nice = 5;
    } else {
      nice = 10;
    }
    return nice * scale;
  }

  double _strokeWidth(double? value) {
    return (value ?? 2).clamp(0.5, 12).toDouble();
  }

  Color _parseColor(String? value, Color fallback) {
    var text = value?.trim() ?? '';
    if (text.startsWith('#')) text = text.substring(1);
    if (text.length == 3) {
      text = text.split('').map((char) => '$char$char').join();
    }
    if (text.length == 6) text = 'FF$text';
    if (text.length != 8) return fallback;
    final parsed = int.tryParse(text, radix: 16);
    return parsed == null ? fallback : Color(parsed);
  }

  @override
  bool shouldRepaint(covariant _DiagramPainter oldDelegate) {
    return oldDelegate.spec != spec ||
        oldDelegate.functionColor != functionColor ||
        oldDelegate.lineColor != lineColor ||
        oldDelegate.axisColor != axisColor ||
        oldDelegate.gridColor != gridColor ||
        oldDelegate.textColor != textColor;
  }
}
