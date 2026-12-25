package org.openbudget.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "accounts", indices = [Index("name")])
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val currencyCode: String,
    val minorUnits: Int
)

@Serializable
@Entity(
    tableName = "projects",
    foreignKeys = [ForeignKey(
        entity = ProjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["parentId"],
        onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index("parentId"), Index("name")]
)
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val parentId: Long? = null,
    val level: Int,
    val budgetMinor: Long? = null,
    val currencyCode: String = "USD",
    val color: String = "#6750A4",
    val status: String = "IN_PROGRESS",
    val agreedAmountMinor: Long? = null
)

@Serializable
@Entity(
    tableName = "categories",
    foreignKeys = [ForeignKey(
        entity = CategoryEntity::class,
        parentColumns = ["id"],
        childColumns = ["parentId"],
        onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index("parentId"), Index(value = ["kind", "name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: String,
    val parentId: Long? = null,
    val icon: String = "category",
    val color: String = "#6750A4"
)

@Serializable
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(entity = AccountEntity::class, parentColumns = ["id"], childColumns = ["accountId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("accountId"), Index("projectId"), Index("categoryId"), Index("occurredAt")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val kind: String,
    val amountMinor: Long,
    val occurredAt: Long,
    val note: String = "",
    val projectId: Long? = null,
    val categoryId: Long? = null,
    val exchangeRateToBase: String? = null,
    val attachmentUri: String? = null,
    val isRecurring: Boolean = false,
    val transferId: String? = null
)

@Serializable
@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
data class TagEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Serializable
@Entity(
    tableName = "transaction_tags",
    primaryKeys = ["transactionId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = TransactionEntity::class, parentColumns = ["id"], childColumns = ["transactionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TagEntity::class, parentColumns = ["id"], childColumns = ["tagId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("tagId")]
)
data class TransactionTagCrossRef(val transactionId: Long, val tagId: Long)

@Serializable
@Entity(
    tableName = "exchange_rates",
    primaryKeys = ["fromCurrency", "toCurrency", "effectiveAt"]
)
data class ExchangeRateEntity(
    val fromCurrency: String,
    val toCurrency: String,
    val effectiveAt: Long,
    val rate: String
)

@Serializable
@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("categoryId")]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val yearMonth: String,
    val amountMinor: Long,
    val alertAtPercent: Int = 80
)

@Serializable
@Entity(tableName = "recurring_schedules")
data class RecurringScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val accountId: Long,
    val kind: String,
    val amountMinor: Long,
    val startAt: Long,
    val nextAt: Long,
    val intervalDays: Int,
    val forever: Boolean = false,
    val endAt: Long? = null,
    val categoryId: Long? = null,
    val note: String = ""
)

@Serializable
@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val principalMinor: Long,
    val paidMinor: Long = 0,
    val currencyCode: String,
    val annualRatePercent: Double = 0.0,
    val dueAt: Long? = null,
    val isOwedToMe: Boolean = false,
    val note: String = ""
)

@Serializable
@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetMinor: Long,
    val savedMinor: Long = 0,
    val currencyCode: String,
    val targetAt: Long? = null,
    val note: String = ""
)
