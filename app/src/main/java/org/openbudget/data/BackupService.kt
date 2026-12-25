package org.openbudget.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.openbudget.domain.ProjectTree

@Serializable
data class BackupData(
    val formatVersion: Int = 2,
    val accounts: List<AccountEntity>,
    val projects: List<ProjectEntity>,
    val categories: List<CategoryEntity>,
    val tags: List<TagEntity>,
    val transactions: List<TransactionEntity>,
    val transactionTags: List<TransactionTagCrossRef>,
    val exchangeRates: List<ExchangeRateEntity>,
    val budgets: List<BudgetEntity> = emptyList(),
    val recurringSchedules: List<RecurringScheduleEntity> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList()
)

data class ImportPreview(val backup: BackupData, val duplicateTransactionCount: Int)

object BackupService {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = false }

    fun exportJson(data: BackupData): String = json.encodeToString(data)

    fun previewJson(text: String, existing: List<TransactionEntity>): ImportPreview {
        val backup = json.decodeFromString<BackupData>(text)
        require(backup.formatVersion in 1..2) { "Unsupported backup format: ${backup.formatVersion}" }
        ProjectTree.validateTree(backup.projects)
        val known = existing.mapTo(mutableSetOf()) { it.importKey() }
        val duplicates = backup.transactions.count { tx ->
            !known.add(tx.importKey())
        }
        return ImportPreview(backup, duplicates)
    }

    fun exportCsv(transactions: List<TransactionEntity>): String = buildString {
        appendLine("id,account_id,kind,amount_minor,occurred_at,note,project_id,category_id,exchange_rate_to_base,attachment_uri,is_recurring,transfer_id")
        transactions.forEach { tx ->
            appendLine(
                listOf(
                    tx.id.toString(), tx.accountId.toString(), tx.kind, tx.amountMinor.toString(),
                    tx.occurredAt.toString(), tx.note, tx.projectId?.toString().orEmpty(),
                    tx.categoryId?.toString().orEmpty(), tx.exchangeRateToBase.orEmpty(),
                    tx.attachmentUri.orEmpty(), tx.isRecurring.toString(), tx.transferId.orEmpty()
                ).joinToString(",") { csvCell(it) }
            )
        }
    }

    fun parseCsv(text: String): List<TransactionEntity> {
        val rows = parseCsvRows(text)
        require(rows.isNotEmpty()) { "CSV is empty" }
        val expected = listOf(
            "id", "account_id", "kind", "amount_minor", "occurred_at", "note",
            "project_id", "category_id", "exchange_rate_to_base", "attachment_uri", "is_recurring", "transfer_id"
        )
        require(rows.first() == expected) { "CSV header does not match the supported format" }
        return rows.drop(1).mapIndexed { index, row ->
            require(row.size == expected.size) { "Invalid field count on CSV row ${index + 2}" }
            TransactionEntity(
                id = row[0].toLong(),
                accountId = row[1].toLong(),
                kind = row[2].also { require(it in setOf("INCOME", "EXPENSE", "TRANSFER")) },
                amountMinor = row[3].toLong().also { require(it >= 0) },
                occurredAt = row[4].toLong(),
                note = row[5],
                projectId = row[6].toNullableLong(),
                categoryId = row[7].toNullableLong(),
                exchangeRateToBase = row[8].ifBlank { null },
                attachmentUri = row[9].ifBlank { null },
                isRecurring = row[10].toBooleanStrict(),
                transferId = row[11].ifBlank { null }
            )
        }
    }

    private fun csvCell(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${value.replace("\"", "\"\"")}\""
        } else value

    private fun String.toNullableLong(): Long? = ifBlank { null }?.toLong()

    private fun TransactionEntity.importKey(): String =
        listOf(accountId, occurredAt, amountMinor, kind, note).joinToString("|")

    private fun parseCsvRows(text: String): List<List<String>> {
        val result = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val char = text[i]
            when {
                char == '"' && quoted && text.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> { row += cell.toString(); cell.clear() }
                (char == '\n' || char == '\r') && !quoted -> {
                    if (char == '\r' && text.getOrNull(i + 1) == '\n') i++
                    row += cell.toString()
                    if (row.any(String::isNotEmpty)) result += row
                    row = mutableListOf()
                    cell.clear()
                }
                else -> cell.append(char)
            }
            i++
        }
        require(!quoted) { "CSV contains an unterminated quoted field" }
        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row += cell.toString()
            result += row
        }
        return result
    }
}
