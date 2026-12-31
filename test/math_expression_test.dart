import 'dart:math' as math;

import 'package:flutter_test/flutter_test.dart';
import 'package:jiwei/math/math_expression.dart';

void main() {
  group('MathExpression', () {
    test('evaluates powers and implicit multiplication', () {
      expect(MathExpression.parse('x^2').evaluate(3), 9);
      expect(MathExpression.parse('2x').evaluate(4), 8);
      expect(MathExpression.parse('2sin(x)').evaluate(math.pi / 2), 2);
    });

    test('evaluates functions and constants', () {
      expect(
        MathExpression.parse('sin(pi/2)').evaluate(0),
        closeTo(1, 1e-9),
      );
      expect(MathExpression.parse('sqrt(16)').evaluate(0), 4);
      expect(MathExpression.parse('log10(100)').evaluate(0), closeTo(2, 1e-9));
      expect(MathExpression.parse('abs(-3)').evaluate(0), 3);
      expect(MathExpression.parse('round(1.6)').evaluate(0), 2);
    });

    test('reports malformed input', () {
      expect(
        () => MathExpression.parse('1+'),
        throwsA(isA<FormatException>()),
      );
      expect(
        () => MathExpression.parse('unknown(2)'),
        throwsA(isA<FormatException>()),
      );
      expect(
        () => MathExpression.parse(r'x $ 2'),
        throwsA(isA<FormatException>()),
      );
    });
  });
}
