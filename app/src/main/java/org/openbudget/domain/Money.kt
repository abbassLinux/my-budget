package org.openbudget.domain

import java.math.BigDecimal
import java.math.RoundingMode

data class Money(val minorUnits: Long, val currencyCode: String, val fractionDigits: Int) {
    init {
        require(currencyCode.matches(Regex("[A-Z]{3}"))) { "Currency must be an ISO 4217 code" }
        require(fractionDigits in 0..6)
    }

    fun decimal(): BigDecimal = BigDecimal.valueOf(minorUnits, fractionDigits)

    companion object {
        fun fromDecimal(amount: BigDecimal, currencyCode: String, fractionDigits: Int): Money {
            val scaled = amount.setScale(fractionDigits, RoundingMode.UNNECESSARY)
                .movePointRight(fractionDigits)
                .longValueExact()
            return Money(scaled, currencyCode, fractionDigits)
        }
    }
}

enum class TransactionKind { INCOME, EXPENSE, TRANSFER }

object FinancialEngine {
    fun netFlow(transactions: Iterable<Pair<TransactionKind, Money>>, currency: String): BigDecimal =
        transactions.fold(BigDecimal.ZERO) { total, (kind, money) ->
            require(money.currencyCode == currency) { "Cannot combine currencies without an exchange rate" }
            when (kind) {
                TransactionKind.INCOME -> total + money.decimal()
                TransactionKind.EXPENSE -> total - money.decimal()
                TransactionKind.TRANSFER -> total
            }
        }

    fun convert(amount: BigDecimal, rate: BigDecimal?): BigDecimal {
        requireNotNull(rate) { "Historical exchange rate is unavailable" }
        require(rate.signum() > 0) { "Exchange rate must be positive" }
        return amount.multiply(rate)
    }
}
