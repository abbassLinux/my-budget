package org.openbudget

import android.app.Application
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.openbudget.data.AccountEntity
import org.openbudget.data.BudgetDatabase
import java.util.concurrent.TimeUnit

class BudgetApplication : Application() {
    val database: BudgetDatabase by lazy {
        Room.databaseBuilder(this, BudgetDatabase::class.java, "mybudget.db")
            .addMigrations(BudgetDatabase.MIGRATION_1_2, BudgetDatabase.MIGRATION_2_3)
            .addMigrations(BudgetDatabase.MIGRATION_3_4)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            if (database.budgetDao().accounts().first().isEmpty()) {
                database.budgetDao().addAccount(AccountEntity(name = "Cash", currencyCode = "USD", minorUnits = 2))
            }
            val dao = database.budgetDao()
            val now = System.currentTimeMillis()
            dao.recurringSchedulesSnapshot().filter { it.nextAt <= now && (it.forever || it.endAt == null || it.nextAt <= it.endAt!!) }
                .forEach { schedule ->
                    dao.addTransaction(
                        org.openbudget.data.TransactionEntity(
                            accountId = schedule.accountId,
                            kind = schedule.kind,
                            amountMinor = schedule.amountMinor,
                            occurredAt = now,
                            note = schedule.note.ifBlank { schedule.name },
                            categoryId = schedule.categoryId,
                            isRecurring = true
                        )
                    )
                    var next = schedule.nextAt + TimeUnit.DAYS.toMillis(schedule.intervalDays.toLong())
                    while (next <= now) next += TimeUnit.DAYS.toMillis(schedule.intervalDays.toLong())
                    if (!schedule.forever && schedule.endAt != null && next > schedule.endAt!!) {
                        dao.updateRecurringSchedule(schedule.copy(nextAt = Long.MAX_VALUE, forever = false))
                    } else {
                        dao.updateRecurringSchedule(schedule.copy(nextAt = next))
                    }
                }
        }
    }
}
