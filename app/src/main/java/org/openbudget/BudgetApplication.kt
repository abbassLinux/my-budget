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

class BudgetApplication : Application() {
    val database: BudgetDatabase by lazy {
        Room.databaseBuilder(this, BudgetDatabase::class.java, "mybudget.db")
            .addMigrations(BudgetDatabase.MIGRATION_1_2, BudgetDatabase.MIGRATION_2_3)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            if (database.budgetDao().accounts().first().isEmpty()) {
                database.budgetDao().addAccount(AccountEntity(name = "Cash", currencyCode = "USD", minorUnits = 2))
            }
        }
    }
}
