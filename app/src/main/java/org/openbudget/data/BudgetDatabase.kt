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

    @androidx.room.Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @androidx.room.Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @androidx.room.Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("UPDATE transactions SET categoryId = :targetId WHERE categoryId = :sourceId")
    suspend fun moveTransactionsCategory(sourceId: Long, targetId: Long?)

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

    @Query("SELECT * FROM budgets ORDER BY yearMonth DESC")
    fun budgets(): Flow<List<BudgetEntity>>

    @Insert
    suspend fun addBudget(budget: BudgetEntity): Long

    @Query("DELETE FROM budgets")
    suspend fun clearBudgets()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgets(items: List<BudgetEntity>)

    @Query("SELECT * FROM budgets")
    suspend fun budgetsSnapshot(): List<BudgetEntity>

    @Query("SELECT * FROM recurring_schedules ORDER BY nextAt")
    fun recurringSchedules(): Flow<List<RecurringScheduleEntity>>

    @Insert
    suspend fun addRecurringSchedule(schedule: RecurringScheduleEntity): Long

    @androidx.room.Update
    suspend fun updateRecurringSchedule(schedule: RecurringScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringSchedules(items: List<RecurringScheduleEntity>)

    @Query("DELETE FROM recurring_schedules")
    suspend fun clearRecurringSchedules()

    @Query("SELECT * FROM recurring_schedules")
    suspend fun recurringSchedulesSnapshot(): List<RecurringScheduleEntity>

    @Query("SELECT * FROM debts ORDER BY dueAt")
    fun debts(): Flow<List<DebtEntity>>

    @Insert
    suspend fun addDebt(debt: DebtEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebts(items: List<DebtEntity>)

    @Query("DELETE FROM debts")
    suspend fun clearDebts()

    @Query("SELECT * FROM debts")
    suspend fun debtsSnapshot(): List<DebtEntity>

    @Query("SELECT * FROM savings_goals ORDER BY targetAt")
    fun savingsGoals(): Flow<List<SavingsGoalEntity>>

    @Insert
    suspend fun addSavingsGoal(goal: SavingsGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsGoals(items: List<SavingsGoalEntity>)

    @Query("DELETE FROM savings_goals")
    suspend fun clearSavingsGoals()

    @Query("SELECT * FROM savings_goals")
    suspend fun savingsGoalsSnapshot(): List<SavingsGoalEntity>

    @Transaction
    suspend fun restoreBackup(backup: BackupData) {
        clearTransactionTags()
        clearTransactions()
        clearExchangeRates()
        clearBudgets()
        clearRecurringSchedules()
        clearDebts()
        clearSavingsGoals()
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
        insertBudgets(backup.budgets)
        insertRecurringSchedules(backup.recurringSchedules)
        insertDebts(backup.debts)
        insertSavingsGoals(backup.savingsGoals)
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

    @Transaction
    suspend fun addCrossCurrencyTransfer(
        sourceId: Long,
        destinationId: Long,
        sourceAmountMinor: Long,
        destinationAmountMinor: Long,
        occurredAt: Long,
        note: String
    ) {
        require(sourceId != destinationId) { "Transfer accounts must be different" }
        val transferId = java.util.UUID.randomUUID().toString()
        val groupNote = note.ifBlank { "Transfer" }
        addTransaction(
            TransactionEntity(
                accountId = sourceId, kind = "EXPENSE", amountMinor = sourceAmountMinor,
                occurredAt = occurredAt, note = "$groupNote · transfer out", transferId = transferId
            )
        )
        addTransaction(
            TransactionEntity(
                accountId = destinationId, kind = "INCOME", amountMinor = destinationAmountMinor,
                occurredAt = occurredAt, note = "$groupNote · transfer in", transferId = transferId
            )
        )
    }
}

@Database(
    entities = [
        AccountEntity::class, ProjectEntity::class, CategoryEntity::class,
        TransactionEntity::class, TagEntity::class, TransactionTagCrossRef::class,
        ExchangeRateEntity::class, BudgetEntity::class, RecurringScheduleEntity::class,
        DebtEntity::class, SavingsGoalEntity::class
    ],
    version = 4,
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
        }
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN transferId TEXT")
            }
        }
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN budgetMinor INTEGER")
                db.execSQL("ALTER TABLE projects ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'USD'")
                db.execSQL("ALTER TABLE projects ADD COLUMN color TEXT NOT NULL DEFAULT '#6750A4'")
                db.execSQL("ALTER TABLE projects ADD COLUMN status TEXT NOT NULL DEFAULT 'IN_PROGRESS'")
                db.execSQL("ALTER TABLE projects ADD COLUMN agreedAmountMinor INTEGER")
                db.execSQL("ALTER TABLE categories ADD COLUMN icon TEXT NOT NULL DEFAULT 'category'")
                db.execSQL("ALTER TABLE categories ADD COLUMN color TEXT NOT NULL DEFAULT '#6750A4'")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `budgets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `yearMonth` TEXT NOT NULL,
                        `amountMinor` INTEGER NOT NULL,
                        `alertAtPercent` INTEGER NOT NULL DEFAULT 80,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_budgets_categoryId` ON `budgets` (`categoryId`)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `recurring_schedules` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `kind` TEXT NOT NULL,
                        `amountMinor` INTEGER NOT NULL,
                        `startAt` INTEGER NOT NULL,
                        `nextAt` INTEGER NOT NULL,
                        `intervalDays` INTEGER NOT NULL,
                        `forever` INTEGER NOT NULL,
                        `endAt` INTEGER,
                        `categoryId` INTEGER,
                        `note` TEXT NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `debts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `principalMinor` INTEGER NOT NULL,
                        `paidMinor` INTEGER NOT NULL,
                        `currencyCode` TEXT NOT NULL,
                        `annualRatePercent` REAL NOT NULL,
                        `dueAt` INTEGER,
                        `isOwedToMe` INTEGER NOT NULL,
                        `note` TEXT NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `savings_goals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `targetMinor` INTEGER NOT NULL,
                        `savedMinor` INTEGER NOT NULL,
                        `currencyCode` TEXT NOT NULL,
                        `targetAt` INTEGER,
                        `note` TEXT NOT NULL
                    )
                """.trimIndent())
            }
        }
    }
}
