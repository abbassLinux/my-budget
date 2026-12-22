package org.openbudget.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Query("SELECT * FROM accounts ORDER BY name")
    fun accounts(): Flow<List<AccountEntity>>

    @Insert
    suspend fun addAccount(account: AccountEntity): Long

    @Query("SELECT * FROM projects ORDER BY level, name")
    fun projects(): Flow<List<ProjectEntity>>

    @Insert
    suspend fun addProject(project: ProjectEntity): Long

    @Query("SELECT * FROM categories ORDER BY kind, name")
    fun categories(): Flow<List<CategoryEntity>>

    @Insert
    suspend fun addCategory(category: CategoryEntity): Long

    @Query("SELECT * FROM tags ORDER BY name")
    fun tags(): Flow<List<TagEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTag(tag: TagEntity): Long

    @Query("SELECT id FROM tags WHERE name = :name LIMIT 1")
    suspend fun tagId(name: String): Long?

    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC")
    fun transactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transaction_tags")
    fun transactionTags(): Flow<List<TransactionTagCrossRef>>

    @Insert
    suspend fun addTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkTag(link: TransactionTagCrossRef)

    @Query("SELECT * FROM exchange_rates ORDER BY effectiveAt DESC")
    suspend fun allExchangeRates(): List<ExchangeRateEntity>

    @Query("SELECT * FROM accounts ORDER BY id")
    suspend fun accountsSnapshot(): List<AccountEntity>

    @Query("SELECT * FROM projects ORDER BY id")
    suspend fun projectsSnapshot(): List<ProjectEntity>

    @Query("SELECT * FROM categories ORDER BY id")
    suspend fun categoriesSnapshot(): List<CategoryEntity>

    @Query("SELECT * FROM tags ORDER BY id")
    suspend fun tagsSnapshot(): List<TagEntity>

    @Query("SELECT * FROM transactions ORDER BY id")
    suspend fun transactionsSnapshot(): List<TransactionEntity>

    @Query("SELECT * FROM transaction_tags ORDER BY transactionId, tagId")
    suspend fun transactionTagsSnapshot(): List<TransactionTagCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveExchangeRate(rate: ExchangeRateEntity)

    @Query("SELECT * FROM exchange_rates WHERE fromCurrency = :from AND toCurrency = :to AND effectiveAt <= :at ORDER BY effectiveAt DESC LIMIT 1")
    suspend fun exchangeRateAt(from: String, to: String, at: Long): ExchangeRateEntity?

    @Query("DELETE FROM transaction_tags")
    suspend fun clearTransactionTags()

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    @Query("DELETE FROM exchange_rates")
    suspend fun clearExchangeRates()

    @Query("DELETE FROM tags")
    suspend fun clearTags()

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    @Query("DELETE FROM projects")
    suspend fun clearProjects()

    @Query("DELETE FROM accounts")
    suspend fun clearAccounts()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(items: List<AccountEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjects(items: List<ProjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTags(items: List<TagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(items: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionTags(items: List<TransactionTagCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExchangeRates(items: List<ExchangeRateEntity>)

    @Transaction
    suspend fun restoreBackup(backup: BackupData) {
        clearTransactionTags()
        clearTransactions()
        clearExchangeRates()
        clearTags()
        clearCategories()
        clearProjects()
        clearAccounts()
        insertAccounts(backup.accounts)
        insertProjects(backup.projects)
        insertCategories(backup.categories)
        insertTags(backup.tags)
        insertTransactions(backup.transactions)
        insertTransactionTags(backup.transactionTags)
        insertExchangeRates(backup.exchangeRates)
    }
    @Transaction
    suspend fun addTransfer(sourceId: Long, destinationId: Long, amountMinor: Long, occurredAt: Long, note: String) {
        require(sourceId != destinationId) { "Transfer accounts must be different" }
        val source = accountsSnapshot().firstOrNull { it.id == sourceId } ?: error("Source account not found")
        val destination = accountsSnapshot().firstOrNull { it.id == destinationId } ?: error("Destination account not found")
        require(source.currencyCode == destination.currencyCode && source.minorUnits == destination.minorUnits) {
            "Cross-currency transfers require an explicit exchange rate"
        }
        val groupNote = note.ifBlank { "Transfer" }
        val transferId = java.util.UUID.randomUUID().toString()
        addTransaction(
            TransactionEntity(
                accountId = sourceId, kind = "EXPENSE", amountMinor = amountMinor,
                occurredAt = occurredAt, note = "$groupNote · transfer out", transferId = transferId
            )
        )
        addTransaction(
            TransactionEntity(
                accountId = destinationId, kind = "INCOME", amountMinor = amountMinor,
                occurredAt = occurredAt, note = "$groupNote · transfer in", transferId = transferId
            )
        )
    }
}

@Database(
    entities = [
        AccountEntity::class, ProjectEntity::class, CategoryEntity::class,
        TransactionEntity::class, TagEntity::class, TransactionTagCrossRef::class,
        ExchangeRateEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class BudgetDatabase : RoomDatabase() {
    abstract fun budgetDao(): BudgetDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN exchangeRateToBase TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN attachmentUri TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN isRecurring INTEGER NOT NULL DEFAULT 0")
            }
            val MIGRATION_2_3: Migration = object : Migration(2, 3) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN transferId TEXT")
                }
            }
        }
    }
}
