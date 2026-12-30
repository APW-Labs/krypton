package org.apwlabs.krypton.access

import java.math.BigDecimal
import java.math.MathContext

object Calculator {
    const val OPERATORS = "+−×÷"

    fun evaluate(expression: String): String = runCatching {
        val numbers = mutableListOf<BigDecimal>()
        val operators = mutableListOf<Char>()
        val current = StringBuilder()

        fun push() {
            numbers.add(BigDecimal(current.toString()))
            current.clear()
        }

        expression.trimEnd { it in OPERATORS || it == '.' }.forEach { ch ->
            if (ch in OPERATORS && current.isNotEmpty() && current.toString() != "-") {
                push()
                operators.add(ch)
            } else if (ch == '%') {
                current.toString().toBigDecimal().movePointLeft(2).let {
                    current.clear()
                    current.append(it.toPlainString())
                }
            } else {
                current.append(if (ch == '−') '-' else ch)
            }
        }
        push()

        var i = 0
        while (i < operators.size) {
            if (operators[i] == '×' || operators[i] == '÷') {
                numbers[i] = if (operators[i] == '×') numbers[i].multiply(numbers[i + 1])
                else numbers[i].divide(numbers[i + 1], MathContext.DECIMAL64)
                numbers.removeAt(i + 1)
                operators.removeAt(i)
            } else i++
        }
        var total = numbers[0]
        operators.forEachIndexed { index, op ->
            total = if (op == '+') total.add(numbers[index + 1]) else total.subtract(numbers[index + 1])
        }
        if (total.signum() == 0) "0"
        else total.round(MathContext.DECIMAL64).stripTrailingZeros().toPlainString().replace('-', '−')
    }.getOrDefault("Error")
}
