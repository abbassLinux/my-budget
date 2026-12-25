package org.openbudget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.openbudget.BudgetApplication
import org.openbudget.MainActivity
import org.openbudget.R
import org.openbudget.data.BudgetDatabase
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

class BudgetWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = (context.applicationContext as BudgetApplication).database.budgetDao()
                val account = dao.accounts().first().firstOrNull()
                val transactions = dao.transactions().first()
                val today = java.time.LocalDate.now().toString()
                val total = transactions.filter { it.accountId == account?.id &&
                    java.time.Instant.ofEpochMilli(it.occurredAt).atZone(java.time.ZoneId.systemDefault())
                        .toLocalDate().toString() == today && it.kind == "EXPENSE"
                }.sumOf { it.amountMinor }
                val amount = if (account == null) {
                    context.getString(R.string.no_transactions)
                } else {
                    val formatted = NumberFormat.getNumberInstance(Locale.getDefault()).format(
                        BigDecimal.valueOf(total, account.minorUnits)
                    )
                    "$formatted ${account.currencyCode}"
                }
                ids.forEach { id ->
                    val views = RemoteViews(context.packageName, R.layout.widget_budget)
                    views.setTextViewText(R.id.widget_title, context.getString(R.string.today_expenses))
                    views.setTextViewText(R.id.widget_amount, amount)
                    val open = PendingIntent.getActivity(
                        context, id, Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, open)
                    val addExpense = PendingIntent.getActivity(
                        context,
                        id + 100000,
                        Intent(context, MainActivity::class.java).putExtra("open_add_transaction", true),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_add_expense, addExpense)
                    manager.updateAppWidget(id, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
