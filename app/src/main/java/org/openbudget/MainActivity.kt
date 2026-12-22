package org.openbudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.openbudget.data.AccountEntity
import org.openbudget.data.TransactionEntity
import org.openbudget.domain.FinancialEngine
import org.openbudget.domain.Money
import org.openbudget.domain.TransactionKind
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = (application as BudgetApplication).database.budgetDao()
        setContent { BudgetApp(dao) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetApp(dao: org.openbudget.data.BudgetDao) {
    val accounts by dao.accounts().collectAsState(initial = emptyList())
    val transactions by dao.transactions().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val account = accounts.firstOrNull()
    val visible = remember(transactions, query) {
        transactions.filter { query.isBlank() || it.note.contains(query, ignoreCase = true) }
    }
    val net = remember(transactions, account) {
        val selected = account ?: return@remember BigDecimal.ZERO
        val items = transactions.filter { it.accountId == selected.id }.mapNotNull { tx ->
            val kind = runCatching { TransactionKind.valueOf(tx.kind) }.getOrNull() ?: return@mapNotNull null
            kind to Money(tx.amountMinor, selected.currencyCode, selected.minorUnits)
        }
        runCatching { FinancialEngine.netFlow(items, selected.currencyCode) }.getOrDefault(BigDecimal.ZERO)
    }

    MaterialTheme {
        Scaffold(
            topBar = { TopAppBar(title = { Text(stringResource(R.string.dashboard)) }) },
            floatingActionButton = {
                FloatingActionButton(onClick = { showAdd = true }) {
                    androidx.compose.material3.Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_transaction))
                }
            }
        ) { inset ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(inset).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ElevatedCard(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.dashboard), style = MaterialTheme.typography.titleMedium)
                            Text(formatAmount(net, account), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text(account?.let { "${it.name} · ${it.currencyCode}" } ?: stringResource(R.string.currency))
                            FlowBar(transactions, account)
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.search)) },
                        singleLine = true
                    )
                }
                item { Text(stringResource(R.string.transactions), style = MaterialTheme.typography.titleLarge) }
                if (visible.isEmpty()) {
                    item { Text(stringResource(R.string.no_transactions), modifier = Modifier.padding(vertical = 24.dp)) }
                }
                items(visible, key = { it.id }) { tx ->
                    TransactionRow(tx, accounts.firstOrNull { it.id == tx.accountId })
                }
            }
        }
    }

    if (showAdd) {
        AddTransactionDialog(
            account = account,
            onDismiss = { showAdd = false },
            onSave = { kind, amount, note ->
                val current = account ?: AccountEntity(name = "Cash", currencyCode = "USD", minorUnits = 2)
                scope.launch {
                    val accountId = if (accounts.isEmpty()) dao.addAccount(current) else current.id
                    val minor = BigDecimal(amount).movePointRight(current.minorUnits).longValueExact()
                    dao.addTransaction(
                        TransactionEntity(
                            accountId = accountId,
                            kind = kind.name,
                            amountMinor = minor,
                            occurredAt = System.currentTimeMillis(),
                            note = note.trim()
                        )
                    )
                    showAdd = false
                }
            }
        )
    }
}

@Composable
private fun FlowBar(transactions: List<TransactionEntity>, account: AccountEntity?) {
    val selected = account ?: return
    val income = transactions.filter { it.accountId == selected.id && it.kind == "INCOME" }
        .sumOf { it.amountMinor }.toFloat()
    val expense = transactions.filter { it.accountId == selected.id && it.kind == "EXPENSE" }
        .sumOf { it.amountMinor }.toFloat()
    val incomeColor = MaterialTheme.colorScheme.tertiary
    val expenseColor = MaterialTheme.colorScheme.error
    Canvas(Modifier.fillMaxWidth().padding(top = 8.dp).padding(vertical = 4.dp)) {
        val total = (income + expense).coerceAtLeast(1f)
        val width = size.width
        drawLine(incomeColor, start = androidx.compose.ui.geometry.Offset(0f, size.height / 2), end = androidx.compose.ui.geometry.Offset(width * income / total, size.height / 2), strokeWidth = 12.dp.toPx(), cap = StrokeCap.Round)
        drawLine(expenseColor, start = androidx.compose.ui.geometry.Offset(width * income / total, size.height / 2), end = androidx.compose.ui.geometry.Offset(width, size.height / 2), strokeWidth = 12.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun TransactionRow(transaction: TransactionEntity, account: AccountEntity?) {
    val isIncome = transaction.kind == "INCOME"
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(transaction.note.ifBlank {
                    if (isIncome) stringResource(R.string.income) else stringResource(R.string.expense)
                }, fontWeight = FontWeight.Medium)
                Text(Date(transaction.occurredAt).toString(), style = MaterialTheme.typography.bodySmall)
            }
            Text(
                "${if (isIncome) "+" else "−"}${formatAmount(BigDecimal.valueOf(transaction.amountMinor, account?.minorUnits ?: 2), account)}",
                color = if (isIncome) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun AddTransactionDialog(
    account: AccountEntity?,
    onDismiss: () -> Unit,
    onSave: (TransactionKind, String, String) -> Unit
) {
    var kind by remember { mutableStateOf(TransactionKind.EXPENSE) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val canSave = amount.toBigDecimalOrNull()?.let { value ->
        value.signum() > 0 && account != null &&
            runCatching { value.setScale(account.minorUnits, RoundingMode.UNNECESSARY).movePointRight(account.minorUnits).longValueExact() }
                .isSuccess
    } == true
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_transaction)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { kind = TransactionKind.EXPENSE }) { Text(stringResource(R.string.expense)) }
                    OutlinedButton(onClick = { kind = TransactionKind.INCOME }) { Text(stringResource(R.string.income)) }
                }
                OutlinedTextField(
                    amount,
                    { amount = it },
                    label = { Text("${stringResource(R.string.amount)} (${account?.currencyCode ?: ""})") },
                    singleLine = true
                )
                OutlinedTextField(note, { note = it }, label = { Text(stringResource(R.string.note)) }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(enabled = canSave, onClick = { onSave(kind, amount, note) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

private fun formatAmount(amount: BigDecimal, account: AccountEntity?): String {
    val formatter = NumberFormat.getNumberInstance(Locale.getDefault())
    formatter.minimumFractionDigits = account?.minorUnits ?: 2
    formatter.maximumFractionDigits = account?.minorUnits ?: 2
    return "${formatter.format(amount)} ${account?.currencyCode.orEmpty()}".trim()
}
