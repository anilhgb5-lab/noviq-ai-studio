package com.noviq.life.core.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {
    private val engine = CalculatorEngine()

    @Test fun respectsOperatorPrecedence() {
        assertEquals(14.0, engine.calculate("2 + 3 * 4").getOrThrow(), 0.000001)
    }

    @Test fun supportsParenthesesAndUnaryMinus() {
        assertEquals(-20.0, engine.calculate("-(2 + 3) * 4").getOrThrow(), 0.000001)
    }

    @Test fun rejectsDivisionByZero() {
        assertTrue(engine.calculate("5 / 0").isFailure)
    }

    @Test fun rejectsTrailingGarbage() {
        assertTrue(engine.calculate("2 + 3 xyz").isFailure)
    }
}
