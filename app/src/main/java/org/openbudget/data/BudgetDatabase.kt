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

    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC")
    fun transactions(): Flow<List<TransactionEntity>>

    @Insert
    suspend fun addTransaction(transaction: TransactionEntity): Long

    @Insert
    suspend fun addProject(project: ProjectEntity): Long

    @Query("SELECT * FROM projects ORDER BY level, name")
    suspend fun allProjects(): List<ProjectEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkTag(link: TransactionTagCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveExchangeRate(rate: ExchangeRateEntity)

    @Query("SELECT * FROM exchange_rates WHERE fromCurrency = :from AND toCurrency = :to AND effectiveAt <= :at ORDER BY effectiveAt DESC LIMIT 1")
    suspend fun exchangeRateAt(from: String, to: String, at: Long): ExchangeRateEntity?
}

@Database(
    entities = [
        AccountEntity::class, ProjectEntity::class, CategoryEntity::class,
        TransactionEntity::class, TagEntity::class, TransactionTagCrossRef::class,
        ExchangeRateEntity::class
    ],
    version = 2,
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
    }
}
