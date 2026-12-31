import 'dart:math' as math;

/// A tiny expression parser used only for sampling function diagrams.
/// It never evaluates external code.
class MathExpression {
  MathExpression._(this._root);

  final _ExprNode _root;

  double evaluate(double x) => _root.eval(x);

  static MathExpression parse(String source) {
    final parser = _Parser(_Lexer(source).tokenize());
    return MathExpression._(parser.parse());
  }
}

abstract class _ExprNode {
  double eval(double x);
}

class _NumberNode extends _ExprNode {
  _NumberNode(this.value);
  final double value;

  @override
  double eval(double x) => value;
}

class _VariableNode extends _ExprNode {
  @override
  double eval(double x) => x;
}

class _UnaryNode extends _ExprNode {
  _UnaryNode(this.symbol, this.child);
  final String symbol;
  final _ExprNode child;

  @override
  double eval(double x) {
    final value = child.eval(x);
    return symbol == '-' ? -value : value;
  }
}

class _BinaryNode extends _ExprNode {
  _BinaryNode(this.symbol, this.left, this.right);
  final String symbol;
  final _ExprNode left;
  final _ExprNode right;

  @override
  double eval(double x) {
    final a = left.eval(x);
    final b = right.eval(x);
    return switch (symbol) {
      '+' => a + b,
      '-' => a - b,
      '*' => a * b,
      '/' => a / b,
      '^' => math.pow(a, b).toDouble(),
      _ => double.nan,
    };
  }
}

class _FunctionNode extends _ExprNode {
  _FunctionNode(this.function, this.argument);
  final double Function(double) function;
  final _ExprNode argument;

  @override
  double eval(double x) => function(argument.eval(x));
}

sealed class _Token {
  const _Token();
}

class _NumberToken extends _Token {
  const _NumberToken(this.value);
  final double value;
}

class _IdentifierToken extends _Token {
  const _IdentifierToken(this.name);
  final String name;
}

class _OperatorToken extends _Token {
  const _OperatorToken(this.symbol);
  final String symbol;
}

class _LeftParenToken extends _Token {
  const _LeftParenToken();
}

class _RightParenToken extends _Token {
  const _RightParenToken();
}

class _CommaToken extends _Token {
  const _CommaToken();
}

class _Lexer {
  _Lexer(this.source);
  final String source;

  List<_Token> tokenize() {
    final tokens = <_Token>[];
    var index = 0;
    while (index < source.length) {
      final char = source[index];
      if (_isWhitespace(char)) {
        index++;
        continue;
      }
      if (_isDigit(char) || char == '.') {
        final start = index;
        while (index < source.length &&
            (_isDigit(source[index]) || source[index] == '.')) {
          index++;
        }
        if (index < source.length &&
            (source[index] == 'e' || source[index] == 'E')) {
          final exponentStart = index;
          index++;
          if (index < source.length &&
              (source[index] == '+' || source[index] == '-')) {
            index++;
          }
          final digitsStart = index;
          while (index < source.length && _isDigit(source[index])) {
            index++;
          }
          if (index == digitsStart) index = exponentStart;
        }
        final text = source.substring(start, index);
        final value = double.tryParse(text);
        if (value == null) {
          throw FormatException('无法解析数字：$text');
        }
        tokens.add(_NumberToken(value));
        continue;
      }
      if (_isLetter(char) || char == '_') {
        final start = index;
        while (index < source.length &&
            (_isLetter(source[index]) ||
                _isDigit(source[index]) ||
                source[index] == '_')) {
          index++;
        }
        tokens.add(
          _IdentifierToken(source.substring(start, index).toLowerCase()),
        );
        continue;
      }
      if ('+-*/^'.contains(char)) {
        tokens.add(_OperatorToken(char));
        index++;
        continue;
      }
      if (char == '(') {
        tokens.add(const _LeftParenToken());
        index++;
        continue;
      }
      if (char == ')') {
        tokens.add(const _RightParenToken());
        index++;
        continue;
      }
      if (char == ',') {
        tokens.add(const _CommaToken());
        index++;
        continue;
      }
      throw FormatException('表达式里有不支持的字符：$char');
    }
    return tokens;
  }

  static bool _isDigit(String char) {
    final code = char.codeUnitAt(0);
    return code >= 48 && code <= 57;
  }

  static bool _isLetter(String char) {
    final code = char.codeUnitAt(0);
    return (code >= 65 && code <= 90) ||
        (code >= 97 && code <= 122) ||
        code > 127;
  }

  static bool _isWhitespace(String char) =>
      char == ' ' || char == '\n' || char == '\r' || char == '\t';
}

class _Parser {
  _Parser(this.tokens);
  final List<_Token> tokens;
  var _index = 0;

  _ExprNode parse() {
    final expression = _parseExpression();
    if (_index != tokens.length) {
      throw const FormatException('表达式末尾有多余内容');
    }
    return expression;
  }

  _ExprNode _parseExpression() {
    var left = _parseTerm();
    while (true) {
      final token = _peek();
      if (token is _OperatorToken &&
          (token.symbol == '+' || token.symbol == '-')) {
        _next();
        left = _BinaryNode(token.symbol, left, _parseTerm());
      } else {
        return left;
      }
    }
  }

  _ExprNode _parseTerm() {
    var left = _parseUnary();
    while (true) {
      final token = _peek();
      if (token == null) return left;
      if (token is _OperatorToken &&
          (token.symbol == '*' || token.symbol == '/')) {
        _next();
        left = _BinaryNode(token.symbol, left, _parseUnary());
      } else if (_startsFactor(token)) {
        // Accepted for expressions such as 2x, 2sin(x) and x(y + 1).
        left = _BinaryNode('*', left, _parseUnary());
      } else {
        return left;
      }
    }
  }

  _ExprNode _parseUnary() {
    final token = _peek();
    if (token is _OperatorToken &&
        (token.symbol == '+' || token.symbol == '-')) {
      _next();
      return _UnaryNode(token.symbol, _parseUnary());
    }
    return _parsePower();
  }

  _ExprNode _parsePower() {
    var base = _parsePrimary();
    final token = _peek();
    if (token is _OperatorToken && token.symbol == '^') {
      _next();
      base = _BinaryNode('^', base, _parseUnary());
    }
    return base;
  }

  _ExprNode _parsePrimary() {
    final token = _next();
    if (token == null) throw const FormatException('表达式不完整');
    if (token is _NumberToken) return _NumberNode(token.value);
    if (token is _LeftParenToken) {
      final content = _parseExpression();
      if (_next() is! _RightParenToken) {
        throw const FormatException('缺少右括号');
      }
      return content;
    }
    if (token is _IdentifierToken) return _parseIdentifier(token.name);
    throw const FormatException('这里应该是一个数字、变量或括号');
  }

  _ExprNode _parseIdentifier(String name) {
    switch (name) {
      case 'x':
        return _VariableNode();
      case 'pi':
        return _NumberNode(math.pi);
      case 'tau':
        return _NumberNode(math.pi * 2);
      case 'e':
        return _NumberNode(math.e);
    }
    final function = _functionByName(name);
    if (function == null) {
      throw FormatException('不认识的函数或变量：$name');
    }
    if (_next() is! _LeftParenToken) {
      throw FormatException('函数 $name 后面需要括号');
    }
    final argument = _parseExpression();
    if (_next() is! _RightParenToken) {
      throw FormatException('函数 $name 缺少右括号');
    }
    return _FunctionNode(function, argument);
  }

  double Function(double)? _functionByName(String name) {
    return switch (name) {
      'sin' => math.sin,
      'cos' => math.cos,
      'tan' => math.tan,
      'asin' => math.asin,
      'acos' => math.acos,
      'atan' => math.atan,
      'sinh' => (value) {
          final positive = math.exp(value);
          final negative = math.exp(-value);
          return (positive - negative) / 2;
        },
      'cosh' => (value) {
          final positive = math.exp(value);
          final negative = math.exp(-value);
          return (positive + negative) / 2;
        },
      'tanh' => (value) {
          final positive = math.exp(2 * value);
          return (positive - 1) / (positive + 1);
        },
      'sqrt' => math.sqrt,
      'abs' => (value) => value.abs(),
      'exp' => math.exp,
      'ln' => math.log,
      'log' => (value) => math.log(value) / math.ln10,
      'log10' => (value) => math.log(value) / math.ln10,
      'log2' => (value) => math.log(value) / math.ln2,
      'floor' => (value) => value.floorToDouble(),
      'ceil' => (value) => value.ceilToDouble(),
      'round' => (value) => value.roundToDouble(),
      'sign' => (value) => value.sign,
      _ => null,
    };
  }

  bool _startsFactor(_Token token) {
    return token is _NumberToken ||
        token is _IdentifierToken ||
        token is _LeftParenToken;
  }

  _Token? _peek() => _index < tokens.length ? tokens[_index] : null;

  _Token? _next() {
    if (_index >= tokens.length) return null;
    return tokens[_index++];
  }
}
