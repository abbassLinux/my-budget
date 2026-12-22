package org.openbudget.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupServiceTest {
    @Test
    fun jsonRoundTripAndDuplicatePreview() {
        val tx = TransactionEntity(
            id = 4, accountId = 2, kind = "EXPENSE", amountMinor = 1234,
            occurredAt = 99, note = "coffee, team"
        )
        val backup = BackupData(
            accounts = listOf(AccountEntity(2, "Cash", "USD", 2)),
            projects = emptyList(),
            categories = emptyList(),
            tags = listOf(TagEntity(3, "work")),
            transactions = listOf(tx),
            transactionTags = listOf(TransactionTagCrossRef(4, 3)),
            exchangeRates = emptyList()
        )
        val imported = BackupService.previewJson(BackupService.exportJson(backup), listOf(tx))
        assertEquals("coffee, team", imported.backup.transactions.single().note)
        assertEquals(1, imported.duplicateTransactionCount)
    }

    @Test
    fun csvRoundTripEscapesCommasAndNewlines() {
        val tx = TransactionEntity(
            id = 1, accountId = 2, kind = "INCOME", amountMinor = 590,
            occurredAt = 20, note = "paid, then\nconfirmed", transferId = "transfer-123"
        )
        assertEquals(tx, BackupService.parseCsv(BackupService.exportCsv(listOf(tx))).single())
    }
}
