package app.glassline.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MathEvaluatorTest {

    @Test
    fun evaluatesBasicAndPrecedenceExpressions() {
        assertEquals("14", MathEvaluator.evaluateFormatted("2 + 3 * 4"))
        assertEquals("20", MathEvaluator.evaluateFormatted("(2 + 3) * 4"))
        assertEquals("256", MathEvaluator.evaluateFormatted("2^2^3"))
        assertEquals("5", MathEvaluator.evaluateFormatted("sqrt(25)"))
        assertEquals("-7", MathEvaluator.evaluateFormatted("-3 + -4"))
    }

    @Test
    fun ignoresPlainNumbersWithoutOperators() {
        assertNull(MathEvaluator.evaluateFormatted("42"))
        assertNull(MathEvaluator.evaluateFormatted("hello"))
    }

    @Test
    fun rejectsDivisionByZero() {
        assertNull(MathEvaluator.evaluateFormatted("10 / 0"))
    }
}
