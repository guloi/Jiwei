package com.kus.jiwei.math

/**
 * 轻量数学表达式解析器，只用于函数图像采样，不执行任何外部代码。
 * 支持 x、pi、e，+ - * / ^，括号，以及常用一元数学函数。
 */
class MathExpression private constructor(
    private val root: ExprNode,
) {
    fun evaluate(x: Double): Double = root.eval(x)

    companion object {
        fun parse(source: String): MathExpression {
            val parser = Parser(Lexer(source).tokenize())
            val root = parser.parse()
            return MathExpression(root)
        }
    }
}

private sealed interface ExprNode {
    fun eval(x: Double): Double
}

private class NumberNode(private val value: Double) : ExprNode {
    override fun eval(x: Double): Double = value
}

private object VariableNode : ExprNode {
    override fun eval(x: Double): Double = x
}

private class UnaryNode(
    private val symbol: Char,
    private val child: ExprNode,
) : ExprNode {
    override fun eval(x: Double): Double = when (symbol) {
        '-' -> -child.eval(x)
        else -> child.eval(x)
    }
}

private class BinaryNode(
    private val symbol: Char,
    private val left: ExprNode,
    private val right: ExprNode,
) : ExprNode {
    override fun eval(x: Double): Double {
        val a = left.eval(x)
        val b = right.eval(x)
        return when (symbol) {
            '+' -> a + b
            '-' -> a - b
            '*' -> a * b
            '/' -> a / b
            '^' -> Math.pow(a, b)
            else -> Double.NaN
        }
    }
}

private class FunctionNode(
    private val function: (Double) -> Double,
    private val argument: ExprNode,
) : ExprNode {
    override fun eval(x: Double): Double = function(argument.eval(x))
}

private sealed interface Token {
    data class Number(val value: Double) : Token
    data class Identifier(val name: String) : Token
    data class Operator(val symbol: Char) : Token
    data object LeftParen : Token
    data object RightParen : Token
    data object Comma : Token
}

private class Lexer(private val source: String) {
    fun tokenize(): List<Token> {
        val tokens = mutableListOf<Token>()
        var index = 0
        while (index < source.length) {
            val char = source[index]
            when {
                char.isWhitespace() -> index++
                char.isDigit() || char == '.' -> {
                    val start = index
                    while (index < source.length &&
                        (source[index].isDigit() || source[index] == '.')
                    ) {
                        index++
                    }
                    if (index < source.length && (source[index] == 'e' || source[index] == 'E')) {
                        val exponentStart = index
                        index++
                        if (index < source.length && (source[index] == '+' || source[index] == '-')) {
                            index++
                        }
                        val digitsStart = index
                        while (index < source.length && source[index].isDigit()) index++
                        if (index == digitsStart) index = exponentStart
                    }
                    val seconds = source.substring(start, index)
                    val value = seconds.toDoubleOrNull()
                        ?: throw IllegalArgumentException("无法解析数字：$seconds")
                    tokens += Token.Number(value)
                }

                char.isLetter() || char == '_' -> {
                    val start = index
                    while (index < source.length &&
                        (source[index].isLetterOrDigit() || source[index] == '_')
                    ) {
                        index++
                    }
                    tokens += Token.Identifier(source.substring(start, index).lowercase())
                }

                char in "+-*/^" -> {
                    tokens += Token.Operator(char)
                    index++
                }

                char == '(' -> {
                    tokens += Token.LeftParen
                    index++
                }

                char == ')' -> {
                    tokens += Token.RightParen
                    index++
                }

                char == ',' -> {
                    tokens += Token.Comma
                    index++
                }

                else -> throw IllegalArgumentException("表达式里有不支持的字符：$char")
            }
        }
        return tokens
    }
}

private class Parser(private val tokens: List<Token>) {
    private var index = 0

    fun parse(): ExprNode {
        val expression = parseExpression()
        if (index != tokens.size) {
            throw IllegalArgumentException("表达式末尾有多余内容")
        }
        return expression
    }

    private fun parseExpression(): ExprNode {
        var left = parseTerm()
        while (true) {
            val token = peek()
            if (token is Token.Operator && (token.symbol == '+' || token.symbol == '-')) {
                next()
                left = BinaryNode(token.symbol, left, parseTerm())
            } else {
                return left
            }
        }
    }

    private fun parseTerm(): ExprNode {
        var left = parseUnary()
        while (true) {
            val token = peek() ?: return left
            if (token is Token.Operator && (token.symbol == '*' || token.symbol == '/')) {
                next()
                left = BinaryNode(token.symbol, left, parseUnary())
            } else if (startsFactor(token)) {
                // 2x、2sin(x)、x(y+1) 这类隐式乘法也接受。
                left = BinaryNode('*', left, parseUnary())
            } else {
                return left
            }
        }
    }

    private fun parseUnary(): ExprNode {
        val token = peek()
        if (token is Token.Operator && (token.symbol == '+' || token.symbol == '-')) {
            next()
            return UnaryNode(token.symbol, parseUnary())
        }
        return parsePower()
    }

    private fun parsePower(): ExprNode {
        var base = parsePrimary()
        val token = peek()
        if (token is Token.Operator && token.symbol == '^') {
            next()
            base = BinaryNode('^', base, parseUnary())
        }
        return base
    }

    private fun parsePrimary(): ExprNode {
        val token = next() ?: throw IllegalArgumentException("表达式不完整")
        return when (token) {
            is Token.Number -> NumberNode(token.value)
            is Token.LeftParen -> {
                val content = parseExpression()
                val closing = next()
                if (closing != Token.RightParen) {
                    throw IllegalArgumentException("缺少右括号")
                }
                content
            }

            is Token.Identifier -> parseIdentifier(token.name)
            else -> throw IllegalArgumentException("这里应该是一个数字、变量或括号")
        }
    }

    private fun parseIdentifier(name: String): ExprNode {
        when (name) {
            "x" -> return VariableNode
            "pi" -> return NumberNode(Math.PI)
            "tau" -> return NumberNode(Math.PI * 2)
            "e" -> return NumberNode(Math.E)
        }
        val function = functionByName(name)
            ?: throw IllegalArgumentException("不认识的函数或变量：$name")
        val opening = next()
        if (opening != Token.LeftParen) {
            throw IllegalArgumentException("函数 $name 后面需要括号")
        }
        val argument = parseExpression()
        val closing = next()
        if (closing != Token.RightParen) {
            throw IllegalArgumentException("函数 $name 缺少右括号")
        }
        return FunctionNode(function, argument)
    }

    private fun functionByName(name: String): ((Double) -> Double)? = when (name) {
        "sin" -> { value -> Math.sin(value) }
        "cos" -> { value -> Math.cos(value) }
        "tan" -> { value -> Math.tan(value) }
        "asin" -> { value -> Math.asin(value) }
        "acos" -> { value -> Math.acos(value) }
        "atan" -> { value -> Math.atan(value) }
        "sinh" -> { value -> Math.sinh(value) }
        "cosh" -> { value -> Math.cosh(value) }
        "tanh" -> { value -> Math.tanh(value) }
        "sqrt" -> { value -> Math.sqrt(value) }
        "abs" -> { value -> Math.abs(value) }
        "exp" -> { value -> Math.exp(value) }
        "ln" -> { value -> Math.log(value) }
        "log" -> { value -> Math.log10(value) }
        "log10" -> { value -> Math.log10(value) }
        "log2" -> { value -> Math.log(value) / Math.log(2.0) }
        "floor" -> { value -> Math.floor(value) }
        "ceil" -> { value -> Math.ceil(value) }
        "round" -> { value -> Math.round(value).toDouble() }
        "sign" -> { value -> Math.signum(value) }
        else -> null
    }

    private fun startsFactor(token: Token): Boolean = when (token) {
        is Token.Number, is Token.Identifier, Token.LeftParen -> true
        else -> false
    }

    private fun peek(): Token? = tokens.getOrNull(index)

    private fun next(): Token? = tokens.getOrNull(index)?.also { index++ }
}
