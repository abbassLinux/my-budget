package org.openbudget.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.math.BigDecimal

class FinancialEngineTest {
    @Test
    fun moneyUsesExactMinorUnitsAndNetFlow() {
        val income = Money.fromDecimal(BigDecimal("120.25"), "USD", 2)
        val expense = Money.fromDecimal(BigDecimal("0.10"), "USD", 2)
        assertEquals(12025L, income.minorUnits)
        assertEquals(BigDecimal("120.15"), FinancialEngine.netFlow(
            listOf(TransactionKind.INCOME to income, TransactionKind.EXPENSE to expense), "USD"
        ))
    }

    @Test
    fun conversionsNeverAssumeMissingExchangeRate() {
        assertThrows(IllegalArgumentException::class.java) {
            FinancialEngine.convert(BigDecimal("10"), null)
        }
    }
}
