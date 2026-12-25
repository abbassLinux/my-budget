package org.openbudget.ui

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.openbudget.R
import org.openbudget.data.AccountEntity
import org.openbudget.data.BackupData
import org.openbudget.data.BackupService
import org.openbudget.data.BudgetDao
import org.openbudget.data.CategoryEntity
import org.openbudget.data.ImportPreview
import org.openbudget.data.ProjectEntity
import org.openbudget.data.TagEntity
import org.openbudget.data.TransactionEntity
import org.openbudget.data.TransactionTagCrossRef
import org.openbudget.data.BudgetEntity
import org.openbudget.data.RecurringScheduleEntity
import org.openbudget.data.DebtEntity
import org.openbudget.data.SavingsGoalEntity
import org.openbudget.domain.Money
import org.openbudget.domain.ProjectTree
import org.openbudget.domain.Reminder
import org.openbudget.domain.SearchRecord
import org.openbudget.domain.SearchScope
import org.openbudget.domain.TagMatch
import org.openbudget.domain.TransactionFilter
import org.openbudget.domain.TransactionKind
import org.openbudget.domain.TransactionSearch
import org.openbudget.domain.TransactionTags
import org.openbudget.domain.CurrencyService
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

private enum class Page(val label: Int) {
    HOME(R.string.dashboard), ACTIVITY(R.string.transactions), PROJECTS(R.string.projects),
    ACCOUNTS(R.string.accounts), INSIGHTS(R.string.analytics), SETTINGS(R.string.settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetApp(
    dao: BudgetDao,
    contentResolver: ContentResolver,
    initialAddTransaction: Boolean = false
) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("preferences", android.content.Context.MODE_PRIVATE) }
    val themeMode = remember { preferences.getString("theme_mode", "system") }
    val isDark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    val scheme = if (android.os.Build.VERSION.SDK_INT >= 31) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else MaterialTheme.colorScheme
    val accounts by dao.accounts().collectAsState(initial = emptyList())
    val transactions by dao.transactions().collectAsState(initial = emptyList())
    val projects by dao.projects().collectAsState(initial = emptyList())
    val categories by dao.categories().collectAsState(initial = emptyList())
    val tags by dao.tags().collectAsState(initial = emptyList())
    val tagLinks by dao.transactionTags().collectAsState(initial = emptyList())
    val budgets by dao.budgets().collectAsState(initial = emptyList())
    val recurringSchedules by dao.recurringSchedules().collectAsState(initial = emptyList())
    val debts by dao.debts().collectAsState(initial = emptyList())
    val savingsGoals by dao.savingsGoals().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var page by remember { mutableStateOf(Page.HOME) }
    var addTransaction by remember { mutableStateOf(initialAddTransaction) }
    var addAccount by remember { mutableStateOf(false) }
    var addProject by remember { mutableStateOf(false) }
    var addCategory by remember { mutableStateOf(false) }
    var addBudget by remember { mutableStateOf(false) }
    var addRecurring by remember { mutableStateOf(false) }
    var addDebt by remember { mutableStateOf(false) }
    var addGoal by remember { mutableStateOf(false) }
    var showInterestCalculator by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    var selectedProjectIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var minAmount by remember { mutableStateOf("") }
    var maxAmount by remember { mutableStateOf("") }
    var attachmentFilter by remember { mutableStateOf<Boolean?>(null) }
    var searchScope by remember { mutableStateOf(SearchScope.ALL) }
    var kindFilter by remember { mutableStateOf<TransactionKind?>(null) }
    var thisMonthOnly by remember { mutableStateOf(true) }
    var includeProjectChildren by remember { mutableStateOf(false) }
    var tagFilter by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var matchAllTags by remember { mutableStateOf(false) }
    var recurringOnly by remember { mutableStateOf(false) }
    var backupPreview by remember { mutableStateOf<ImportPreview?>(null) }
    var csvPreview by remember { mutableStateOf<List<TransactionEntity>?>(null) }
    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val projectMap = remember(projects) { projects.associateBy { it.id } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val tagMap = remember(tags) { tags.associateBy { it.id } }
    val linksByTransaction = remember(tagLinks) { tagLinks.groupBy { it.transactionId } }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to read selected backup")
                BackupService.previewJson(json, transactions)
            }.onSuccess {
                backupPreview = it
            }.onFailure {
                scope.launch { snackbar.showSnackbar("Import failed: ${it.message ?: "invalid backup"}") }
            }
        }
    }
    val csvImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val csv = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to read selected CSV")
                val parsed = BackupService.parseCsv(csv)
                require(parsed.all { row -> accounts.any { it.id == row.accountId } }) {
                    "CSV account IDs must match accounts already on this device. Use JSON for a complete restore."
                }
                parsed
            }.onSuccess { csvPreview = it }
                .onFailure { scope.launch { snackbar.showSnackbar("CSV import failed: ${it.message}") } }
            }
    }
    val jsonExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) exportJson(uri, contentResolver, dao, scope, snackbar)
    }
    val csvExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(BackupService.exportCsv(dao.transactionsSnapshot()))
                } ?: error("Unable to create export file")
            }.onSuccess { snackbar.showSnackbar("CSV export saved") }
                .onFailure { snackbar.showSnackbar("Export failed: ${it.message}") }
        }
    }

    val records = remember(transactions, accounts, projects, categories, tags, tagLinks) {
        transactions.map { tx ->
            val account = accountMap[tx.accountId]
            val project = projectMap[tx.projectId]
            val category = categoryMap[tx.categoryId]
            val txTagIds = linksByTransaction[tx.id].orEmpty().map { it.tagId }.toSet()
            SearchRecord(
                id = tx.id,
                amount = BigDecimal.valueOf(tx.amountMinor, account?.minorUnits ?: 2),
                kind = if (tx.transferId != null) TransactionKind.TRANSFER
                else runCatching { TransactionKind.valueOf(tx.kind) }.getOrDefault(TransactionKind.EXPENSE),
                occurredAt = tx.occurredAt,
                note = tx.note,
                projectId = tx.projectId,
                categoryId = tx.categoryId,
                accountId = tx.accountId,
                tagIds = txTagIds,
                projectName = project?.name.orEmpty(),
                categoryName = category?.name.orEmpty(),
                accountName = account?.name.orEmpty(),
                tagNames = txTagIds.mapNotNull { tagMap[it]?.name }.toSet(),
                hasAttachment = tx.attachmentUri != null,
                recurring = tx.isRecurring
            )
        }
    }
    val monthStart = remember {
        java.time.LocalDate.now().withDayOfMonth(1).atStartOfDay(java.time.ZoneId.systemDefault())
            .toInstant().toEpochMilli()
    }
    val monthEnd = remember {
        java.time.LocalDate.now().plusMonths(1).withDayOfMonth(1).atStartOfDay(java.time.ZoneId.systemDefault())
            .toInstant().toEpochMilli() - 1
    }
    val minParsed = minAmount.toBigDecimalOrNull()
    val maxParsed = maxAmount.toBigDecimalOrNull()
    val amountFilterError = when {
        minAmount.isNotBlank() && minParsed == null -> stringResource(R.string.invalid_minimum)
        maxAmount.isNotBlank() && maxParsed == null -> stringResource(R.string.invalid_maximum)
        minParsed != null && maxParsed != null && minParsed > maxParsed -> stringResource(R.string.invalid_amount_range)
        else -> null
    }
    val filteredIds = remember(
        records, query, searchScope, kindFilter, thisMonthOnly, selectedAccountId,
        selectedProjectIds, includeProjectChildren, projects, tagFilter, matchAllTags, recurringOnly,
        minAmount, maxAmount, attachmentFilter
    ) {
        if (amountFilterError != null) emptySet() else TransactionSearch.filter(
            records,
            TransactionFilter(
                query = query,
                scope = searchScope,
                from = if (thisMonthOnly) monthStart else null,
                through = if (thisMonthOnly) monthEnd else null,
                kinds = kindFilter?.let(::setOf).orEmpty(),
                accountIds = selectedAccountId?.let(::setOf).orEmpty(),
                projectIds = selectedProjectIds,
                includeProjectDescendants = includeProjectChildren,
                projects = projects,
                tagIds = tagFilter,
                tagMatch = if (matchAllTags) TagMatch.ALL else TagMatch.ANY,
                minAmount = minParsed,
                maxAmount = maxParsed,
                attachment = attachmentFilter,
                recurring = if (recurringOnly) true else null
            )
        ).map { it.id }.toSet()
    }
    val visibleTransactions = remember(transactions, filteredIds) {
        transactions.filter { it.id in filteredIds }
    }

    MaterialTheme(colorScheme = scheme) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(stringResource(page.label), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        }
                    },
                    actions = {
                        IconButton(onClick = { page = Page.SETTINGS }) {
                            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    Page.entries.filterNot { it == Page.SETTINGS }.forEach { destination ->
                        val icon = when (destination) {
                            Page.HOME -> Icons.Filled.Home
                            Page.ACTIVITY -> Icons.Filled.ReceiptLong
                            Page.PROJECTS -> Icons.Filled.FolderOpen
                            Page.ACCOUNTS -> Icons.Filled.AccountBalanceWallet
                            Page.INSIGHTS -> Icons.Filled.Analytics
                            Page.SETTINGS -> Icons.Filled.Settings
                        }
                        NavigationBarItem(
                            selected = page == destination,
                            onClick = { page = destination },
                            icon = { Icon(icon, contentDescription = stringResource(destination.label)) },
                            label = { Text(stringResource(destination.label)) }
                        )
                    }
                }
            },
            floatingActionButton = {
                if (page == Page.HOME || page == Page.ACTIVITY) {
                    FloatingActionButton(onClick = { addTransaction = true }) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_transaction))
                    }
                }
            }
        ) { padding ->
            when (page) {
                Page.HOME -> HomePage(
                    Modifier.padding(padding), transactions, accounts, selectedAccount, projects,
                    categories, tags, linksByTransaction, onAccount = { selectedAccountId = it },
                    onAdd = { addTransaction = true },
                    onSeeActivity = { page = Page.ACTIVITY },
                    projectMap = projectMap, categoryMap = categoryMap
                )
                Page.ACTIVITY -> ActivityPage(
                    modifier = Modifier.padding(padding),
                    transactions = visibleTransactions,
                    accounts = accounts,
                    projects = projects,
                    categories = categories,
                    tags = tags,
                    query = query,
                    onQuery = { query = it },
                    searchScope = searchScope,
                    onScope = { searchScope = it },
                    kindFilter = kindFilter,
                    onKind = { kindFilter = it },
                    thisMonthOnly = thisMonthOnly,
                    onMonth = { thisMonthOnly = it },
                    includeProjectChildren = includeProjectChildren,
                    onIncludeChildren = { includeProjectChildren = it },
                    tagFilter = tagFilter,
                    onTagFilter = { tagFilter = it },
                    matchAllTags = matchAllTags,
                    onMatchAll = { matchAllTags = it },
                    recurringOnly = recurringOnly,
                    onRecurring = { recurringOnly = it },
                    selectedAccountId = selectedAccountId,
                    onAccount = { selectedAccountId = it },
                    onExport = { csvExporter.launch("my-budget-transactions.csv") },
                    selectedProjectIds = selectedProjectIds,
                    onProjects = { selectedProjectIds = it },
                    minAmount = minAmount,
                    onMinAmount = { minAmount = it },
                    maxAmount = maxAmount,
                    onMaxAmount = { maxAmount = it },
                    attachmentFilter = attachmentFilter,
                    onAttachment = { attachmentFilter = it },
                    amountFilterError = amountFilterError,
                    linksByTransaction = linksByTransaction,
                    projectMap = projectMap,
                    categoryMap = categoryMap,
                    tagMap = tagMap
                )
                Page.PROJECTS -> ProjectsPage(
                    Modifier.padding(padding), projects, transactions, accounts, projectMap,
                    onAdd = { addProject = true }
                )
                Page.ACCOUNTS -> AccountsPage(
                    Modifier.padding(padding), accounts, transactions, categories, onAddAccount = { addAccount = true },
                    onAddCategory = { addCategory = true }
                )
                Page.INSIGHTS -> InsightsPage(
                    Modifier.padding(padding), transactions, accounts, selectedAccount, projects,
                    categories, tags, linksByTransaction, projectMap, categoryMap,
                    onAccount = { selectedAccountId = it }
                )
                Page.SETTINGS -> SettingsPage(
                    Modifier.padding(padding),
                    onExportJson = { jsonExporter.launch("my-budget-backup.json") },
                    onExportCsv = { csvExporter.launch("my-budget-transactions.csv") },
                    onImport = { importPicker.launch(arrayOf("application/json", "text/*")) },
                    onImportCsv = { csvImportPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*")) },
                    transactionCount = transactions.size,
                    accountCount = accounts.size,
                    onAddBudget = { addBudget = true },
                    onAddRecurring = { addRecurring = true },
                    onAddDebt = { addDebt = true },
                    onAddGoal = { addGoal = true },
                    onOpenCalculator = { showInterestCalculator = true },
                    onRefreshRates = { baseCurrency ->
                        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                val unique = accounts.map { it.currencyCode }.distinct()
                                unique.forEach { from ->
                                    val rate = CurrencyService.fetchRate(from, baseCurrency)
                                    if (rate != null) {
                                        dao.saveExchangeRate(
                                            org.openbudget.data.ExchangeRateEntity(
                                                fromCurrency = from,
                                                toCurrency = baseCurrency,
                                                effectiveAt = System.currentTimeMillis(),
                                                rate = rate.toPlainString()
                                            )
                                        )
                                    }
                                }
                            }.onSuccess { snackbar.showSnackbar("Exchange rates updated") }
                                .onFailure { snackbar.showSnackbar("Could not update rates: ${it.message}") }
                        }
                    }
                )
            }
        }
    }

    if (addTransaction) {
        TransactionDialog(
            accounts = accounts,
            projects = projects,
            categories = categories,
            tags = tags,
            onDismiss = { addTransaction = false },
            onSave = { kind, accountId, destinationId, amount, occurredAt, note, projectId, categoryId, tagNames, recurring ->
                scope.launch {
                    runCatching {
                        val account = accountMap[accountId] ?: error("Choose an account")
                        val money = Money.fromDecimal(BigDecimal(amount), account.currencyCode, account.minorUnits)
                        if (kind == TransactionKind.TRANSFER) {
                            val destination = accountMap[destinationId] ?: error("Choose a destination")
                            if (account.currencyCode == destination.currencyCode &&
                                account.minorUnits == destination.minorUnits
                            ) {
                                dao.addTransfer(accountId, destinationId, money.minorUnits, occurredAt, note.trim())
                            } else {
                                val rateEntity = dao.exchangeRateAt(account.currencyCode, destination.currencyCode, occurredAt)
                                require(rateEntity != null) {
                                    "Update exchange rates before a cross-currency transfer"
                                }
                                val converted = money.decimal()
                                    .multiply(BigDecimal(rateEntity.rate))
                                    .setScale(destination.minorUnits, java.math.RoundingMode.HALF_UP)
                                    .movePointRight(destination.minorUnits)
                                    .longValueExact()
                                dao.addCrossCurrencyTransfer(
                                    accountId,
                                    destinationId,
                                    money.minorUnits,
                                    converted,
                                    occurredAt,
                                    note.trim()
                                )
                            }
                        } else {
                            val id = dao.addTransaction(
                                TransactionEntity(
                                    accountId = accountId, kind = kind.name, amountMinor = money.minorUnits,
                                    occurredAt = occurredAt, note = note.trim(),
                                    projectId = projectId, categoryId = categoryId, isRecurring = recurring
                                )
                            )
                            TransactionTags.parse(tagNames, note)
                                .forEach { name ->
                                    dao.addTag(TagEntity(name = name))
                                    dao.tagId(name)?.let { dao.linkTag(TransactionTagCrossRef(id, it)) }
                                }
                        }
                    }.onSuccess { addTransaction = false }
                        .onFailure { snackbar.showSnackbar("Could not save: ${it.message}") }
                }
            }
        )
    }
    if (addAccount) {
        AccountDialog(
            onDismiss = { addAccount = false },
            onSave = { name, currency, digits ->
                scope.launch {
                    runCatching {
                        require(currency.matches(Regex("[A-Z]{3}"))) { "Use a 3-letter currency code" }
                        require(digits in 0..6) { "Decimal places must be between 0 and 6" }
                        dao.addAccount(AccountEntity(name = name.trim(), currencyCode = currency, minorUnits = digits))
                    }.onSuccess { addAccount = false }
                        .onFailure { snackbar.showSnackbar("Could not save account: ${it.message}") }
                }
            }
        )
    }
    if (addProject) {
        ProjectDialog(
            projects = projects,
            onDismiss = { addProject = false },
            onSave = { name, parentId, budgetMinor, currencyCode, color, status, agreedMinor ->
                scope.launch {
                    runCatching {
                        ProjectTree.validateNew(name, parentId, projects)
                        val level = projects.firstOrNull { it.id == parentId }?.level?.plus(1) ?: 1
                        dao.addProject(
                            ProjectEntity(
                                name = name.trim(),
                                parentId = parentId,
                                level = level,
                                budgetMinor = budgetMinor,
                                currencyCode = currencyCode,
                                color = color,
                                status = status,
                                agreedAmountMinor = agreedMinor
                            )
                        )
                    }.onSuccess { addProject = false }
                        .onFailure { snackbar.showSnackbar("Could not save project: ${it.message}") }
                }
            }
        )
    }
    if (addCategory) {
        CategoryDialog(
            categories = categories,
            onDismiss = { addCategory = false },
            onSave = { name, kind, parentId, icon, color ->
                scope.launch {
                    runCatching {
                        dao.addCategory(
                            CategoryEntity(
                                name = name.trim(),
                                kind = kind,
                                parentId = parentId,
                                icon = icon,
                                color = color
                            )
                        )
                    }
                        .onSuccess { addCategory = false }
                        .onFailure { snackbar.showSnackbar("Could not save category: ${it.message}") }
                }
            }
        )
    }
    if (addBudget) {
        BudgetDialog(
            categories = categories,
            onDismiss = { addBudget = false },
            onSave = { categoryId, yearMonth, amountMinor, alertPercent ->
                scope.launch {
                    dao.addBudget(
                        BudgetEntity(
                            categoryId = categoryId,
                            yearMonth = yearMonth,
                            amountMinor = amountMinor,
                            alertAtPercent = alertPercent
                        )
                    )
                    addBudget = false
                }
            }
        )
    }
    if (addRecurring) {
        RecurringDialog(
            accounts = accounts,
            categories = categories,
            onDismiss = { addRecurring = false },
            onSave = { name, accountId, kind, amountMinor, intervalDays, forever, endAt, categoryId, note ->
                scope.launch {
                    val now = System.currentTimeMillis()
                    dao.addRecurringSchedule(
                        RecurringScheduleEntity(
                            name = name,
                            accountId = accountId,
                            kind = kind,
                            amountMinor = amountMinor,
                            startAt = now,
                            nextAt = now,
                            intervalDays = intervalDays,
                            forever = forever,
                            endAt = endAt,
                            categoryId = categoryId,
                            note = note
                        )
                    )
                    addRecurring = false
                }
            }
        )
    }
    if (addDebt) {
        DebtDialog(
            onDismiss = { addDebt = false },
            onSave = { name, principalMinor, paidMinor, currency, rate, owedToMe, note ->
                scope.launch {
                    dao.addDebt(
                        DebtEntity(
                            name = name,
                            principalMinor = principalMinor,
                            paidMinor = paidMinor,
                            currencyCode = currency,
                            annualRatePercent = rate,
                            isOwedToMe = owedToMe,
                            note = note
                        )
                    )
                    addDebt = false
                }
            }
        )
    }
    if (addGoal) {
        SavingsGoalDialog(
            onDismiss = { addGoal = false },
            onSave = { name, targetMinor, savedMinor, currency, note ->
                scope.launch {
                    dao.addSavingsGoal(
                        SavingsGoalEntity(
                            name = name,
                            targetMinor = targetMinor,
                            savedMinor = savedMinor,
                            currencyCode = currency,
                            note = note
                        )
                    )
                    addGoal = false
                }
            }
        )
    }
    if (showInterestCalculator) {
        InterestCalculatorDialog(onDismiss = { showInterestCalculator = false })
    }
    backupPreview?.let { preview ->
        val backup = preview.backup
        AlertDialog(
            onDismissRequest = { backupPreview = null },
            title = { Text(stringResource(R.string.restore_backup)) },
            text = {
                Text(
                    stringResource(
                        R.string.restore_preview_message,
                        backup.accounts.size,
                        backup.projects.size,
                        backup.transactions.size,
                        backup.tags.size,
                        preview.duplicateTransactionCount
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { dao.restoreBackup(backup) }
                            .onSuccess { snackbar.showSnackbar("Backup restored"); backupPreview = null }
                            .onFailure { snackbar.showSnackbar("Restore failed: ${it.message}") }
                    }
                }) { Text(stringResource(R.string.restore_backup)) }
            },
            dismissButton = { TextButton(onClick = { backupPreview = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
    csvPreview?.let { rows ->
        val seenKeys = transactions.mapTo(mutableSetOf()) { it.importKey() }
        val importRows = rows.filter { seenKeys.add(it.importKey()) }
        val duplicateCount = rows.size - importRows.size
        val transferIdsWithDuplicates = rows.filter { it.transferId != null && it !in importRows }
            .mapNotNull { it.transferId }.toSet()
        val consistentRows = importRows.filterNot {
            it.transferId != null && it.transferId in transferIdsWithDuplicates
        }
        AlertDialog(
            onDismissRequest = { csvPreview = null },
            title = { Text(stringResource(R.string.import_csv)) },
            text = { Text(stringResource(R.string.csv_import_summary, rows.size, duplicateCount)) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching {
                            dao.insertTransactions(consistentRows.map { it.copy(id = 0) })
                        }.onSuccess {
                            snackbar.showSnackbar("CSV import complete")
                            csvPreview = null
                        }.onFailure { snackbar.showSnackbar("CSV import failed: ${it.message}") }
                    }
                }) { Text(stringResource(R.string.import_csv)) }
            },
            dismissButton = { TextButton(onClick = { csvPreview = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun HomePage(
    modifier: Modifier,
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>,
    selectedAccount: AccountEntity?,
    projects: List<ProjectEntity>,
    categories: List<CategoryEntity>,
    tags: List<TagEntity>,
    links: Map<Long, List<TransactionTagCrossRef>>,
    onAccount: (Long?) -> Unit,
    onAdd: () -> Unit,
    onSeeActivity: () -> Unit,
    projectMap: Map<Long, ProjectEntity>,
    categoryMap: Map<Long, CategoryEntity>
) {
    val currentMonth = java.time.LocalDate.now().withDayOfMonth(1)
    val monthTx = transactions.filter { tx ->
        java.time.Instant.ofEpochMilli(tx.occurredAt).atZone(java.time.ZoneId.systemDefault())
            .toLocalDate().let { it.year == currentMonth.year && it.month == currentMonth.month }
    }
    val forAccount = monthTx.filter { selectedAccount == null || it.accountId == selectedAccount.id }
    val income = forAccount.filter { it.kind == "INCOME" && it.transferId == null }.sumOf { it.amountMinor }
    val expense = forAccount.filter { it.kind == "EXPENSE" && it.transferId == null }.sumOf { it.amountMinor }
    val balance = transactions.filter { selectedAccount == null || it.accountId == selectedAccount.id }.sumOf {
        when (it.kind) { "INCOME" -> it.amountMinor; "EXPENSE" -> -it.amountMinor; else -> 0L }
    }
    val incomeAmount = BigDecimal.valueOf(income, selectedAccount?.minorUnits ?: 2)
    val expenseAmount = BigDecimal.valueOf(expense, selectedAccount?.minorUnits ?: 2)
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        item {
            BalanceCard(
                selectedAccount = selectedAccount,
                accounts = accounts,
                balance = BigDecimal.valueOf(balance, selectedAccount?.minorUnits ?: 2),
                onAccount = onAccount
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    Modifier.weight(1f), stringResource(R.string.income), formatAmount(incomeAmount, selectedAccount),
                    MaterialTheme.colorScheme.tertiary, Icons.Filled.ArrowDownward
                )
                MetricCard(
                    Modifier.weight(1f), stringResource(R.string.expense), formatAmount(expenseAmount, selectedAccount),
                    MaterialTheme.colorScheme.error, Icons.Filled.ArrowUpward
                )
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(stringResource(R.string.cash_flow), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.last_seven_days), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    WeeklyBars(transactions.filter { it.accountId == selectedAccount?.id }, selectedAccount)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.recent_activity), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onSeeActivity) { Text(stringResource(R.string.see_all)) }
            }
        }
        val recent = transactions.take(5)
        if (recent.isEmpty()) {
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.ReceiptLong, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                        Text(stringResource(R.string.no_transactions), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.start_tracking), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FilledTonalButton(onClick = onAdd) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.add_transaction)) }
                    }
                }
            }
        }
        items(recent, key = { "recent-${it.id}" }) { transaction ->
            TransactionCard(transaction, accounts.firstOrNull { it.id == transaction.accountId }, projectMap, categoryMap, tags, links)
        }
        item {
            Text(
                "${projects.size} ${stringResource(R.string.projects).lowercase()}  ·  " +
                    "${categories.size} ${stringResource(R.string.categories).lowercase()}  ·  " +
                    "${tags.size} ${stringResource(R.string.tags).lowercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun BalanceCard(
    selectedAccount: AccountEntity?,
    accounts: List<AccountEntity>,
    balance: BigDecimal,
    onAccount: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ElevatedCard(
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.total_balance), style = MaterialTheme.typography.titleMedium)
                Box {
                    AssistChip(onClick = { expanded = true }, label = { Text(selectedAccount?.name ?: stringResource(R.string.all_accounts)) })
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.all_accounts)) },
                            onClick = { onAccount(null); expanded = false }
                        )
                        accounts.forEach { account ->
                            DropdownMenuItem(
                                text = { Text("${account.name} · ${account.currencyCode}") },
                                onClick = { onAccount(account.id); expanded = false }
                            )
                        }
                    }
                }
            }
            Text(
                formatAmount(balance, selectedAccount),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = if (balance.signum() < 0) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                stringResource(R.string.this_month),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .72f)
            )
        }
    }
}

@Composable
private fun MetricCard(modifier: Modifier, title: String, amount: String, color: androidx.compose.ui.graphics.Color, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun WeeklyBars(transactions: List<TransactionEntity>, account: AccountEntity?) {
    val bars = (6 downTo 0).map { daysAgo ->
        val day = java.time.LocalDate.now().minusDays(daysAgo.toLong())
        val amount = transactions.filter { tx ->
            java.time.Instant.ofEpochMilli(tx.occurredAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == day
        }.sumOf { tx ->         if (tx.kind == "EXPENSE" && tx.transferId == null) tx.amountMinor else 0L }
        day.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.getDefault()) to amount.toFloat()
    }
    val max = bars.maxOfOrNull { it.second }?.coerceAtLeast(1f) ?: 1f
    val selectedColor = MaterialTheme.colorScheme.primary
    val restColor = MaterialTheme.colorScheme.secondaryContainer
    Row(Modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        bars.forEach { (label, amount) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Canvas(Modifier.width(26.dp).height(72.dp)) {
                    val barHeight = (size.height * (amount / max)).coerceAtLeast(5.dp.toPx())
                    drawRoundRect(
                        color = if (label == bars.last().first) selectedColor else restColor,
                        topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - barHeight),
                        size = androidx.compose.ui.geometry.Size(size.width, barHeight),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx())
                    )
                }
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ActivityPage(
    modifier: Modifier,
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>,
    projects: List<ProjectEntity>,
    categories: List<CategoryEntity>,
    tags: List<TagEntity>,
    query: String,
    onQuery: (String) -> Unit,
    searchScope: SearchScope,
    onScope: (SearchScope) -> Unit,
    kindFilter: TransactionKind?,
    onKind: (TransactionKind?) -> Unit,
    thisMonthOnly: Boolean,
    onMonth: (Boolean) -> Unit,
    includeProjectChildren: Boolean,
    onIncludeChildren: (Boolean) -> Unit,
    tagFilter: Set<Long>,
    onTagFilter: (Set<Long>) -> Unit,
    matchAllTags: Boolean,
    onMatchAll: (Boolean) -> Unit,
    recurringOnly: Boolean,
    onRecurring: (Boolean) -> Unit,
    selectedAccountId: Long?,
    onAccount: (Long?) -> Unit,
    onExport: () -> Unit,
    selectedProjectIds: Set<Long>,
    onProjects: (Set<Long>) -> Unit,
    minAmount: String,
    onMinAmount: (String) -> Unit,
    maxAmount: String,
    onMaxAmount: (String) -> Unit,
    attachmentFilter: Boolean?,
    onAttachment: (Boolean?) -> Unit,
    amountFilterError: String?,
    linksByTransaction: Map<Long, List<TransactionTagCrossRef>>,
    projectMap: Map<Long, ProjectEntity>,
    categoryMap: Map<Long, CategoryEntity>,
    tagMap: Map<Long, TagEntity>
) {
    var scopeExpanded by remember { mutableStateOf(false) }
    var accountExpanded by remember { mutableStateOf(false) }
    var showMoreFilters by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            label = { Text(stringResource(R.string.search)) },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.ReceiptLong, null) }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            Box {
                AssistChip(onClick = { scopeExpanded = true }, label = { Text(scopeLabel(searchScope)) })
                DropdownMenu(expanded = scopeExpanded, onDismissRequest = { scopeExpanded = false }) {
                    SearchScope.entries.forEach { scope ->
                        DropdownMenuItem(text = { Text(scopeLabel(scope)) }, onClick = { onScope(scope); scopeExpanded = false })
                    }
                }
            }
            Box {
                AssistChip(onClick = { accountExpanded = true }, label = { Text(accounts.firstOrNull { it.id == selectedAccountId }?.name ?: stringResource(R.string.all_accounts)) })
                DropdownMenu(expanded = accountExpanded, onDismissRequest = { accountExpanded = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.all_accounts)) }, onClick = { onAccount(null); accountExpanded = false })
                    accounts.forEach { account ->
                        DropdownMenuItem(text = { Text(account.name) }, onClick = { onAccount(account.id); accountExpanded = false })
                    }
                }
            }
            AssistChip(onClick = { onMonth(!thisMonthOnly) }, label = { Text(if (thisMonthOnly) stringResource(R.string.this_month) else stringResource(R.string.all_time)) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterPill(stringResource(R.string.all), kindFilter == null) { onKind(null) }
            FilterPill(stringResource(R.string.income), kindFilter == TransactionKind.INCOME) { onKind(TransactionKind.INCOME) }
            FilterPill(stringResource(R.string.expense), kindFilter == TransactionKind.EXPENSE) { onKind(TransactionKind.EXPENSE) }
            FilterPill(stringResource(R.string.transfer), kindFilter == TransactionKind.TRANSFER) { onKind(TransactionKind.TRANSFER) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { showMoreFilters = true }) { Text(stringResource(R.string.filters)) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${transactions.size} ${stringResource(R.string.transactions).lowercase()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onExport) { Text(stringResource(R.string.export_csv)) }
        }
        if (amountFilterError != null) {
            Text(amountFilterError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        if (transactions.isEmpty()) {
            EmptyState(Modifier.weight(1f), stringResource(R.string.no_transactions), stringResource(R.string.adjust_filters))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(transactions, key = { "tx-${it.id}" }) { tx ->
                    TransactionCard(
                        tx, accounts.firstOrNull { it.id == tx.accountId }, projectMap, categoryMap, tags,
                        linksByTransaction, modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        if (showMoreFilters) {
            AlertDialog(
                onDismissRequest = { showMoreFilters = false },
                title = { Text(stringResource(R.string.filters)) },
                text = {
                    Column(
                        Modifier.fillMaxWidth().height(360.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(stringResource(R.string.tags), style = MaterialTheme.typography.titleSmall)
                        tags.forEach { tag ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = tag.id in tagFilter, onCheckedChange = {
                                    onTagFilter(if (it) tagFilter + tag.id else tagFilter - tag.id)
                                })
                                Text(tag.name)
                            }
                        }
                        Text(stringResource(R.string.projects), style = MaterialTheme.typography.titleSmall)
                        projects.forEach { project ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = project.id in selectedProjectIds, onCheckedChange = {
                                    onProjects(if (it) selectedProjectIds + project.id else selectedProjectIds - project.id)
                                })
                                Text("${"  ".repeat(project.level - 1)}${project.name}")
                            }
                        }
                        OutlinedTextField(
                            minAmount, onMinAmount, label = { Text(stringResource(R.string.minimum_amount)) },
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            maxAmount, onMaxAmount, label = { Text(stringResource(R.string.maximum_amount)) },
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(matchAllTags, onCheckedChange = onMatchAll)
                            Text(stringResource(R.string.match_all_tags))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(includeProjectChildren, onCheckedChange = onIncludeChildren)
                            Text(stringResource(R.string.include_project_children))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(recurringOnly, onCheckedChange = onRecurring)
                            Text(stringResource(R.string.recurring_only))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(attachmentFilter == true, onCheckedChange = {
                                onAttachment(if (it) true else if (attachmentFilter == true) false else null)
                            })
                            Text(stringResource(R.string.has_attachments))
                        }
                        Text(stringResource(R.string.categories_count, categories.size), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.projects_count, projects.size), style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = { TextButton(onClick = { showMoreFilters = false }) { Text(stringResource(R.string.done)) } },
                dismissButton = { TextButton(onClick = {
                    onTagFilter(emptySet()); onMatchAll(false); onIncludeChildren(false); onRecurring(false)
                    onProjects(emptySet()); onMinAmount(""); onMaxAmount(""); onAttachment(null)
                }) { Text(stringResource(R.string.clear)) } }
            )
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) FilledTonalButton(onClick = onClick, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
    } else OutlinedButton(onClick = onClick, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ProjectsPage(
    modifier: Modifier,
    projects: List<ProjectEntity>,
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>,
    projectMap: Map<Long, ProjectEntity>,
    onAdd: () -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.your_projects), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.project_levels), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(onClick = onAdd) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.add)) }
            }
        }
        if (projects.isEmpty()) {
            item { EmptyState(Modifier.fillMaxWidth().height(280.dp), stringResource(R.string.no_projects), stringResource(R.string.create_project_hint)) }
        }
        items(projects.filter { it.level == 1 }, key = { "project-${it.id}" }) { root ->
            val descendants = ProjectTree.descendants(root.id, projects)
            val projectTransactions = transactions.filter { it.projectId in descendants }
            val signed = projectTransactions.sumOf {
                when (it.kind) { "INCOME" -> it.amountMinor; "EXPENSE" -> -it.amountMinor; else -> 0L }
            }
            val currency = projectTransactions.firstOrNull()?.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(42.dp)) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.FolderOpen, null, tint = MaterialTheme.colorScheme.primary) }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(root.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${projectTransactions.size} ${stringResource(R.string.transactions).lowercase()}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(formatAmount(BigDecimal.valueOf(signed, currency?.minorUnits ?: 2), currency), fontWeight = FontWeight.SemiBold)
                    }
                    val children = projects.filter { it.parentId == root.id }
                    children.forEach { child ->
                        ProjectTreeRow(child, 1, projects, transactions, accounts)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectTreeRow(
    project: ProjectEntity,
    indent: Int,
    projects: List<ProjectEntity>,
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>
) {
    val directChildren = projects.filter { it.parentId == project.id }
    val totalIds = ProjectTree.descendants(project.id, projects)
    val tx = transactions.filter { it.projectId in totalIds }
    val amount = tx.sumOf { if (it.kind == "INCOME") it.amountMinor else if (it.kind == "EXPENSE") -it.amountMinor else 0L }
    val account = tx.firstOrNull()?.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
    val connectorColor = MaterialTheme.colorScheme.outlineVariant
    Row(
        Modifier.fillMaxWidth().padding(start = (indent * 18).dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(18.dp).height(26.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawLine(connectorColor, start = androidx.compose.ui.geometry.Offset(size.width / 2, 0f), end = androidx.compose.ui.geometry.Offset(size.width / 2, size.height), strokeWidth = 1.dp.toPx())
            }
        }
        Column(Modifier.weight(1f)) {
            Text(project.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text("${tx.size} ${stringResource(R.string.transactions).lowercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(formatAmount(BigDecimal.valueOf(amount, account?.minorUnits ?: 2), account), style = MaterialTheme.typography.labelLarge)
    }
    directChildren.forEach { ProjectTreeRow(it, indent + 1, projects, transactions, accounts) }
}

@Composable
private fun AccountsPage(
    modifier: Modifier,
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    onAddAccount: () -> Unit,
    onAddCategory: () -> Unit
) {
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Spacer(Modifier.height(4.dp)) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.accounts), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.local_accounts), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(onClick = onAddAccount) { Icon(Icons.Filled.Add, null); Text(stringResource(R.string.add)) }
            }
        }
        items(accounts, key = { "account-${it.id}" }) { account ->
            val total = transactions.filter { it.accountId == account.id }.sumOf {
                when (it.kind) { "INCOME" -> it.amountMinor; "EXPENSE" -> -it.amountMinor; else -> 0L }
            }
            ElevatedCard {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(46.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.AccountBalanceWallet, null, tint = MaterialTheme.colorScheme.secondary) }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(account.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(account.currencyCode, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(formatAmount(BigDecimal.valueOf(total, account.minorUnits), account), fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.categories), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.categories_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(onClick = onAddCategory) { Icon(Icons.Filled.Add, null); Text(stringResource(R.string.add)) }
            }
        }
        items(categories, key = { "category-${it.id}" }) { category ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${if (category.parentId != null) "  - " else ""}${category.name}", fontWeight = FontWeight.Medium)
                    Text(category.kind.lowercase().replaceFirstChar(Char::uppercase), color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun InsightsPage(
    modifier: Modifier,
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>,
    account: AccountEntity?,
    projects: List<ProjectEntity>,
    categories: List<CategoryEntity>,
    tags: List<TagEntity>,
    links: Map<Long, List<TransactionTagCrossRef>>,
    projectMap: Map<Long, ProjectEntity>,
    categoryMap: Map<Long, CategoryEntity>,
    onAccount: (Long?) -> Unit
) {
    val scoped = if (account == null) transactions else transactions.filter { it.accountId == account.id }
    val income = scoped.filter { it.kind == "INCOME" && it.transferId == null }.sumOf { it.amountMinor }
    val expense = scoped.filter { it.kind == "EXPENSE" && it.transferId == null }.sumOf { it.amountMinor }
    val uncategorized = stringResource(R.string.uncategorized)
    val catTotals = scoped.filter { it.kind == "EXPENSE" }.groupBy { it.categoryId }
        .map { (id, items) -> (categoryMap[id]?.name ?: uncategorized) to items.sumOf { it.amountMinor } }
        .sortedByDescending { it.second }
    val projectTotals = projects.filter { it.level == 1 }.map { project ->
        val ids = ProjectTree.descendants(project.id, projects)
        val total = scoped.filter { it.projectId in ids }.sumOf {
            when {
                it.transferId != null -> 0L
                it.kind == "INCOME" -> it.amountMinor
                it.kind == "EXPENSE" -> -it.amountMinor
                else -> 0L
            }
        }
        project.name to total
    }.sortedByDescending { it.second }
    val tagTotals = tags.map { tag ->
        tag.name to scoped.filter { tx -> links[tx.id].orEmpty().any { it.tagId == tag.id } }
            .sumOf { if (it.kind == "EXPENSE") it.amountMinor else 0L }
    }.filter { it.second > 0 }.sortedByDescending { it.second }.take(8)
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Spacer(Modifier.height(4.dp)) }
        item {
            Column {
                Text(stringResource(R.string.insights_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.insights_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            var accountExpanded by remember { mutableStateOf(false) }
            Box {
                AssistChip(
                    onClick = { accountExpanded = true },
                    label = { Text(account?.name ?: stringResource(R.string.all_accounts)) }
                )
                DropdownMenu(expanded = accountExpanded, onDismissRequest = { accountExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.all_accounts)) },
                        onClick = { onAccount(null); accountExpanded = false }
                    )
                    accounts.forEach { item ->
                        DropdownMenuItem(
                            text = { Text("${item.name} · ${item.currencyCode}") },
                            onClick = { onAccount(item.id); accountExpanded = false }
                        )
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(Modifier.weight(1f), stringResource(R.string.income), formatAmount(BigDecimal.valueOf(income, account?.minorUnits ?: 2), account), MaterialTheme.colorScheme.tertiary, Icons.Filled.ArrowDownward)
                MetricCard(Modifier.weight(1f), stringResource(R.string.expense), formatAmount(BigDecimal.valueOf(expense, account?.minorUnits ?: 2), account), MaterialTheme.colorScheme.error, Icons.Filled.ArrowUpward)
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.monthly_comparison), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    MonthlyBars(transactions, account)
                }
            }
        }
        item { Text(stringResource(R.string.spending_categories), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
        if (catTotals.isEmpty()) item { Text(stringResource(R.string.no_insights), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(catTotals.take(8), key = { "category-total-${it.first}" }) { (name, amount) ->
            BreakdownRow(name, amount, expense, account, MaterialTheme.colorScheme.primary)
        }
        item { Text(stringResource(R.string.project_performance), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
        items(projectTotals.take(8), key = { "project-total-${it.first}" }) { (name, amount) ->
            BreakdownRow(name, amount, projectTotals.maxOfOrNull { it.second } ?: 0L, account, MaterialTheme.colorScheme.tertiary)
        }
        if (tagTotals.isNotEmpty()) item { Text(stringResource(R.string.tag_breakdown), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
        items(tagTotals, key = { "tag-total-${it.first}" }) { (name, amount) ->
            BreakdownRow("#$name", amount, tagTotals.maxOfOrNull { it.second } ?: 0L, account, MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun MonthlyBars(transactions: List<TransactionEntity>, account: AccountEntity?) {
    val months = (5 downTo 0).map { delta ->
        val month = java.time.YearMonth.now().minusMonths(delta.toLong())
        val monthTx = transactions.filter {
            java.time.Instant.ofEpochMilli(it.occurredAt).atZone(java.time.ZoneId.systemDefault())
                .toLocalDate().let { date -> date.year == month.year && date.month == month.month } &&
                (account == null || it.accountId == account.id)
        }
        month.month.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault()) to
            (monthTx.filter { it.kind == "INCOME" }.sumOf { it.amountMinor }.toFloat() to
                monthTx.filter { it.kind == "EXPENSE" }.sumOf { it.amountMinor }.toFloat())
    }
    val max = months.maxOfOrNull { maxOf(it.second.first, it.second.second) }?.coerceAtLeast(1f) ?: 1f
    Row(Modifier.fillMaxWidth().height(160.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        months.forEach { (label, pair) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.height(120.dp)) {
                    ComparisonBar(pair.first / max, MaterialTheme.colorScheme.tertiary)
                    ComparisonBar(pair.second / max, MaterialTheme.colorScheme.error)
                }
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        LegendDot(stringResource(R.string.income), MaterialTheme.colorScheme.tertiary)
        LegendDot(stringResource(R.string.expense), MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun ComparisonBar(fraction: Float, color: androidx.compose.ui.graphics.Color) {
    Canvas(Modifier.width(14.dp).height(112.dp)) {
        val barHeight = (size.height * fraction).coerceAtLeast(4.dp.toPx())
        drawRoundRect(color, topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - barHeight), size = androidx.compose.ui.geometry.Size(size.width, barHeight), cornerRadius = androidx.compose.ui.geometry.CornerRadius(7.dp.toPx()))
    }
}

@Composable
private fun LegendDot(text: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    amount: Long,
    maxAmount: Long,
    account: AccountEntity?,
    color: androidx.compose.ui.graphics.Color
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(formatAmount(BigDecimal.valueOf(amount, account?.minorUnits ?: 2), account), style = MaterialTheme.typography.labelLarge)
        }
        Canvas(Modifier.fillMaxWidth().height(8.dp)) {
            drawRoundRect(
                trackColor,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
            )
            val fraction = if (maxAmount == 0L) 0f else (amount.toFloat() / maxAmount).coerceIn(0f, 1f)
            drawRoundRect(color, size = androidx.compose.ui.geometry.Size(size.width * fraction, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()))
        }
    }
}

@Composable
private fun TransactionCard(
    transaction: TransactionEntity,
    account: AccountEntity?,
    projects: Map<Long, ProjectEntity>,
    categories: Map<Long, CategoryEntity>,
    tags: List<TagEntity>,
    links: Map<Long, List<TransactionTagCrossRef>>,
    modifier: Modifier = Modifier
) {
    val isIncome = transaction.kind == "INCOME"
    val isTransfer = transaction.transferId != null
    val accent = if (isIncome) MaterialTheme.colorScheme.tertiary else if (isTransfer) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
    val fallbackNote = when (transaction.kind) {
        "INCOME" -> stringResource(R.string.income)
        "TRANSFER" -> stringResource(R.string.transfer)
        else -> stringResource(R.string.expense)
    }
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = accent.copy(alpha = .12f), modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (isTransfer) Icons.Filled.SwapHoriz else if (isIncome) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    transaction.note.ifBlank { fallbackNote },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                val metadata = listOfNotNull(
                    account?.name,
                    transaction.projectId?.let { projects[it]?.name },
                    transaction.categoryId?.let { categories[it]?.name }
                ).joinToString(" · ")
                Text(
                    if (metadata.isBlank()) DateFormat(transaction.occurredAt) else "$metadata  ·  ${DateFormat(transaction.occurredAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                val txTags = links[transaction.id].orEmpty().mapNotNull { link -> tags.firstOrNull { it.id == link.tagId }?.name }
                if (txTags.isNotEmpty()) Text(txTags.joinToString("  ") { "#$it" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "${if (isIncome) "+" else "−"}${formatAmount(BigDecimal.valueOf(transaction.amountMinor, account?.minorUnits ?: 2), account)}",
                color = accent,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun TransactionDialog(
    accounts: List<AccountEntity>,
    projects: List<ProjectEntity>,
    categories: List<CategoryEntity>,
    tags: List<TagEntity>,
    onDismiss: () -> Unit,
    onSave: (TransactionKind, Long, Long, String, Long, String, Long?, Long?, String, Boolean) -> Unit
) {
    var kind by remember { mutableStateOf(TransactionKind.EXPENSE) }
    var amount by remember { mutableStateOf("") }
    var occurredAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var note by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var destinationId by remember { mutableStateOf(accounts.firstOrNull { it.id != accountId }?.id) }
    var projectId by remember { mutableStateOf<Long?>(null) }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var tagNames by remember { mutableStateOf("") }
    var recurring by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    val account = accounts.firstOrNull { it.id == accountId }
    val exactAmount = amount.toBigDecimalOrNull()?.let { value ->
        runCatching { Money.fromDecimal(value, account?.currencyCode ?: "USD", account?.minorUnits ?: 2) }.getOrNull()
    }
    val amountFocusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        amountFocusRequester.requestFocus()
        keyboard?.show()
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().imePadding()) {
                TopAppBar(
                    title = { Text(stringResource(R.string.add_transaction), fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cancel))
                        }
                    }
                )
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        amount,
                        { amount = it },
                        modifier = Modifier.fillMaxWidth().focusRequester(amountFocusRequester),
                        label = { Text("${stringResource(R.string.amount)} (${account?.currencyCode.orEmpty()})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KindButton(stringResource(R.string.expense), kind == TransactionKind.EXPENSE) { kind = TransactionKind.EXPENSE }
                        KindButton(stringResource(R.string.income), kind == TransactionKind.INCOME) { kind = TransactionKind.INCOME }
                        KindButton(stringResource(R.string.transfer), kind == TransactionKind.TRANSFER) { kind = TransactionKind.TRANSFER }
                    }
                    SelectionField(
                        label = stringResource(R.string.account),
                        selected = accounts.firstOrNull { it.id == accountId }?.let { "${it.name} · ${it.currencyCode}" } ?: stringResource(R.string.choose_account),
                        options = accounts.map { it.id to "${it.name} · ${it.currencyCode}" },
                        onSelect = { accountId = it; if (destinationId == it) destinationId = accounts.firstOrNull { a -> a.id != it }?.id }
                    )
                    if (kind == TransactionKind.TRANSFER) {
                        SelectionField(
                            stringResource(R.string.destination_account),
                            accounts.firstOrNull { it.id == destinationId }?.name ?: stringResource(R.string.choose_account),
                            accounts.filter { it.id != accountId }.map { it.id to "${it.name} · ${it.currencyCode}" },
                            { destinationId = it }
                        )
                    }
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${stringResource(R.string.transaction_date)}: ${DateFormat(occurredAt)}")
                    }
                    OutlinedTextField(
                        note,
                        { note = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.note)) },
                        singleLine = true
                    )
                    SelectionField(
                        stringResource(R.string.project),
                        projects.firstOrNull { it.id == projectId }?.name ?: stringResource(R.string.no_project),
                        listOf(0L to stringResource(R.string.no_project)) + projects.map { it.id to "${"  ".repeat(it.level - 1)}${it.name}" },
                        { projectId = it.takeIf { id -> id != 0L } }
                    )
                    SelectionField(
                        stringResource(R.string.category),
                        categories.firstOrNull { it.id == categoryId }?.name ?: stringResource(R.string.no_category),
                        listOf(0L to stringResource(R.string.no_category)) + categories.filter { it.kind == kind.name }.map { it.id to it.name },
                        { categoryId = it.takeIf { id -> id != 0L } }
                    )
                    OutlinedTextField(
                        tagNames,
                        { tagNames = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.tags_comma_separated)) },
                        supportingText = {
                            Text(if (tags.isEmpty()) stringResource(R.string.tags_create_hint) else tags.take(5).joinToString(", ") { it.name })
                        }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(recurring, { recurring = it })
                        Text(stringResource(R.string.recurring))
                    }
                }
                Button(
                    enabled = account != null && exactAmount != null && exactAmount.minorUnits > 0 &&
                        (kind != TransactionKind.TRANSFER || destinationId != null),
                    onClick = {
                        onSave(kind, accountId!!, destinationId ?: 0L, amount, occurredAt, note, projectId, categoryId, tagNames, recurring)
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)
                ) { Text(stringResource(R.string.save)) }
            }
        }
    }
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofInstant(
                java.time.Instant.ofEpochMilli(occurredAt),
                ZoneOffset.UTC
            ).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { selected ->
                        occurredAt = LocalDate.ofInstant(java.time.Instant.ofEpochMilli(selected), ZoneOffset.UTC)
                            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun KindButton(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) FilledTonalButton(onClick = onClick, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp)) { Text(label) }
    else OutlinedButton(onClick = onClick, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp)) { Text(label) }
}

@Composable
private fun SelectionField(label: String, selected: String, options: List<Pair<Long, String>>, onSelect: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(selected, fontWeight = FontWeight.Medium)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { onSelect(id); expanded = false })
            }
        }
    }
}

@Composable
private fun AccountDialog(onDismiss: () -> Unit, onSave: (String, String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("USD") }
    var decimals by remember { mutableStateOf("2") }
    val currencies = listOf("USD","EUR","GBP","SAR","AED","TND","DZD","MAD","KWD","JPY","INR","CAD","AUD","CNY")
    var currencyExpanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_account)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.account_name)) }, singleLine = true)
                Box {
                    OutlinedButton(onClick = { currencyExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.currency))
                            Text(code, fontWeight = FontWeight.Medium)
                        }
                    }
                    DropdownMenu(expanded = currencyExpanded, onDismissRequest = { currencyExpanded = false }) {
                        currencies.forEach { currency ->
                            DropdownMenuItem(
                                text = { Text(currency) },
                                onClick = { code = currency; currencyExpanded = false }
                            )
                        }
                    }
                }
                OutlinedTextField(decimals, { decimals = it }, label = { Text(stringResource(R.string.decimal_places)) }, singleLine = true)
            }
        },
        confirmButton = { TextButton(enabled = name.isNotBlank() && decimals.toIntOrNull() != null, onClick = { onSave(name, code, decimals.toInt()) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun ProjectDialog(
    projects: List<ProjectEntity>,
    onDismiss: () -> Unit,
    onSave: (String, Long?, Long?, String, String, String, Long?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var parentId by remember { mutableStateOf<Long?>(null) }
    var budget by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("USD") }
    var color by remember { mutableStateOf("#6750A4") }
    var status by remember { mutableStateOf("IN_PROGRESS") }
    var agreed by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_project)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.project_name)) }, singleLine = true)
                SelectionField(
                    stringResource(R.string.parent_project),
                    projects.firstOrNull { it.id == parentId }?.name ?: stringResource(R.string.top_level),
                    listOf(0L to stringResource(R.string.top_level)) + projects.filter { it.level < 3 }.map { it.id to "${"  ".repeat(it.level - 1)}${it.name}" },
                    { parentId = it.takeIf { id -> id != 0L } }
                )
                OutlinedTextField(budget, { budget = it }, label = { Text(stringResource(R.string.project_budget)) }, singleLine = true)
                OutlinedTextField(currency, { currency = it.uppercase() }, label = { Text(stringResource(R.string.currency_code)) }, singleLine = true)
                OutlinedTextField(agreed, { agreed = it }, label = { Text(stringResource(R.string.agreed_amount)) }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("#6750A4","#386A20","#B3261E","#00639B").forEach { item ->
                        Surface(
                            Modifier.size(32.dp).clip(CircleShape).clickable { color = item },
                            color = androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(item)),
                            shape = CircleShape
                        ) {}
                    }
                }
                Text("${stringResource(R.string.project_status)}: $status", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val budgetMinor = runCatching {
                        budget.takeIf(String::isNotBlank)?.toBigDecimal()?.movePointRight(2)?.longValueExact()
                    }.getOrNull()
                    val agreedMinor = runCatching {
                        agreed.takeIf(String::isNotBlank)?.toBigDecimal()?.movePointRight(2)?.longValueExact()
                    }.getOrNull()
                    onSave(name, parentId, budgetMinor, currency, color, status, agreedMinor)
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun CategoryDialog(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, Long?, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("EXPENSE") }
    var parentId by remember { mutableStateOf<Long?>(null) }
    var color by remember { mutableStateOf("#6750A4") }
    var icon by remember { mutableStateOf("category") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_category)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.category_name)) }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KindButton(stringResource(R.string.expense), kind == "EXPENSE") { kind = "EXPENSE"; parentId = null }
                    KindButton(stringResource(R.string.income), kind == "INCOME") { kind = "INCOME"; parentId = null }
                    KindButton(stringResource(R.string.transfer), kind == "TRANSFER") { kind = "TRANSFER"; parentId = null }
                }
                SelectionField(
                    stringResource(R.string.parent_category),
                    categories.firstOrNull { it.id == parentId }?.name ?: stringResource(R.string.top_level),
                    listOf(0L to stringResource(R.string.top_level)) +
                        categories.filter { it.kind == kind && it.parentId == null }.map { it.id to it.name },
                    { parentId = it.takeIf { id -> id != 0L } }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("category","restaurant","car","home","shopping","health").forEach { item ->
                        FilterPill(item, icon == item) { icon = item }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("#6750A4","#386A20","#B3261E","#00639B").forEach { item ->
                        Surface(
                            Modifier.size(32.dp).clip(CircleShape).clickable { color = item },
                            color = androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(item)),
                            shape = CircleShape
                        ) {}
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(name, kind, parentId, icon, color) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun BudgetDialog(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (Long, String, Long, Int) -> Unit
) {
    var categoryId by remember { mutableStateOf(categories.firstOrNull()?.id) }
    var yearMonth by remember {
        mutableStateOf(java.time.YearMonth.now().toString())
    }
    var amount by remember { mutableStateOf("") }
    var alertPercent by remember { mutableStateOf("80") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.monthly_budgets)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectionField(
                    stringResource(R.string.category),
                    categories.firstOrNull { it.id == categoryId }?.name ?: stringResource(R.string.choose_category),
                    categories.map { it.id to it.name },
                    { categoryId = it }
                )
                OutlinedTextField(yearMonth, { yearMonth = it }, label = { Text("YYYY-MM") }, singleLine = true)
                OutlinedTextField(amount, { amount = it }, label = { Text(stringResource(R.string.amount)) }, singleLine = true)
                OutlinedTextField(alertPercent, { alertPercent = it }, label = { Text(stringResource(R.string.alert_percent)) }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                enabled = categoryId != null && yearMonth.matches(Regex("\\d{4}-\\d{2}")) &&
                    amount.toBigDecimalOrNull() != null,
                onClick = {
                    val minor = runCatching {
                        amount.toBigDecimal().movePointRight(2).longValueExact()
                    }.getOrNull()
                    if (minor != null) {
                        onSave(categoryId!!, yearMonth, minor, alertPercent.toIntOrNull()?.coerceIn(1, 100) ?: 80)
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun RecurringDialog(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (String, Long, String, Long, Int, Boolean, Long?, Long?, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var kind by remember { mutableStateOf("EXPENSE") }
    var amount by remember { mutableStateOf("") }
    var interval by remember { mutableStateOf("30") }
    var forever by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.recurring_items)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.name)) }, singleLine = true)
                SelectionField(
                    stringResource(R.string.account),
                    accounts.firstOrNull { it.id == accountId }?.name ?: stringResource(R.string.choose_account),
                    accounts.map { it.id to it.name },
                    { accountId = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KindButton(stringResource(R.string.expense), kind == "EXPENSE") { kind = "EXPENSE" }
                    KindButton(stringResource(R.string.income), kind == "INCOME") { kind = "INCOME" }
                }
                OutlinedTextField(amount, { amount = it }, label = { Text(stringResource(R.string.amount)) }, singleLine = true)
                OutlinedTextField(interval, { interval = it }, label = { Text(stringResource(R.string.repeat_every_days)) }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(forever, { forever = it })
                    Text(stringResource(R.string.repeat_forever))
                }
                OutlinedTextField(note, { note = it }, label = { Text(stringResource(R.string.note)) }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && accountId != null &&
                    amount.toBigDecimalOrNull() != null && interval.toIntOrNull() != null,
                onClick = {
                    val minor = runCatching { amount.toBigDecimal().movePointRight(
                        accounts.firstOrNull { it.id == accountId }?.minorUnits ?: 2
                    ).longValueExact() }.getOrNull()
                    if (minor != null) onSave(
                        name,
                        accountId!!,
                        kind,
                        minor,
                        interval.toInt(),
                        forever,
                        null,
                        categoryId,
                        note
                    )
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun DebtDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long, Long, String, Double, Boolean, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var principal by remember { mutableStateOf("") }
    var paid by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("USD") }
    var rate by remember { mutableStateOf("0") }
    var owedToMe by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.debt_tracker)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.name)) }, singleLine = true)
                OutlinedTextField(principal, { principal = it }, label = { Text(stringResource(R.string.principal_amount)) }, singleLine = true)
                OutlinedTextField(paid, { paid = it }, label = { Text(stringResource(R.string.paid_amount)) }, singleLine = true)
                OutlinedTextField(currency, { currency = it.uppercase() }, label = { Text(stringResource(R.string.currency_code)) }, singleLine = true)
                OutlinedTextField(rate, { rate = it }, label = { Text(stringResource(R.string.annual_interest_percent)) }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(owedToMe, { owedToMe = it })
                    Text(stringResource(R.string.owed_to_me))
                }
                OutlinedTextField(note, { note = it }, label = { Text(stringResource(R.string.note)) }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && principal.toBigDecimalOrNull() != null,
                onClick = {
                    val principalMinor = runCatching { principal.toBigDecimal().movePointRight(2).longValueExact() }.getOrNull()
                    val paidMinor = runCatching { paid.toBigDecimalOrNull()?.movePointRight(2)?.longValueExact() ?: 0L }.getOrElse { 0L }
                    if (principalMinor != null) onSave(name, principalMinor, paidMinor, currency, rate.toDoubleOrNull() ?: 0.0, owedToMe, note)
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun SavingsGoalDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long, Long, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("USD") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.savings_goals)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.name)) }, singleLine = true)
                OutlinedTextField(target, { target = it }, label = { Text(stringResource(R.string.target_amount)) }, singleLine = true)
                OutlinedTextField(saved, { saved = it }, label = { Text(stringResource(R.string.saved_amount)) }, singleLine = true)
                OutlinedTextField(currency, { currency = it.uppercase() }, label = { Text(stringResource(R.string.currency_code)) }, singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text(stringResource(R.string.note)) }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && target.toBigDecimalOrNull() != null,
                onClick = {
                    val targetMinor = runCatching { target.toBigDecimal().movePointRight(2).longValueExact() }.getOrNull()
                    val savedMinor = runCatching { saved.toBigDecimalOrNull()?.movePointRight(2)?.longValueExact() ?: 0L }.getOrElse { 0L }
                    if (targetMinor != null) onSave(name, targetMinor, savedMinor, currency, note)
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun InterestCalculatorDialog(onDismiss: () -> Unit) {
    var principal by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var months by remember { mutableStateOf("") }
    val principalValue = principal.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val rateValue = rate.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val monthValue = months.toIntOrNull() ?: 0
    val result = principalValue.multiply(BigDecimal.ONE.add(rateValue.divide(BigDecimal("100")).multiply(BigDecimal(monthValue).divide(BigDecimal("12")))))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.interest_calculator)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(principal, { principal = it }, label = { Text(stringResource(R.string.principal_amount)) }, singleLine = true)
                OutlinedTextField(rate, { rate = it }, label = { Text(stringResource(R.string.annual_interest_percent)) }, singleLine = true)
                OutlinedTextField(months, { months = it }, label = { Text(stringResource(R.string.months)) }, singleLine = true)
                Text("${stringResource(R.string.total)}: ${result.setScale(2, java.math.RoundingMode.HALF_UP)}")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } }
    )
}

@Composable
private fun EmptyState(modifier: Modifier, title: String, subtitle: String) {
    Column(
        modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(58.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.ReceiptLong, null, tint = MaterialTheme.colorScheme.primary) }
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsPage(
    modifier: Modifier,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImport: () -> Unit,
    onImportCsv: () -> Unit,
    transactionCount: Int,
    accountCount: Int,
    onRefreshRates: (String) -> Unit,
    onAddBudget: () -> Unit,
    onAddRecurring: () -> Unit,
    onAddDebt: () -> Unit,
    onAddGoal: () -> Unit,
    onOpenCalculator: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("preferences", android.content.Context.MODE_PRIVATE) }
    var reminderEnabled by remember { mutableStateOf(preferences.getBoolean("daily_reminder", false)) }
    var needsPermission by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf(preferences.getString("language", "system").orEmpty()) }
    var themeMode by remember { mutableStateOf(preferences.getString("theme_mode", "system").orEmpty()) }
    var baseCurrency by remember { mutableStateOf(preferences.getString("base_currency", "USD").orEmpty()) }
    var monthStart by remember { mutableStateOf(preferences.getInt("month_start", 1)) }
    var reminderHour by remember { mutableStateOf(preferences.getInt("reminder_hour", 20)) }
    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            reminderEnabled = true
            needsPermission = false
            preferences.edit().putBoolean("daily_reminder", true).apply()
            Reminder.scheduleDaily(context, enabled = true, hour = preferences.getInt("reminder_hour", 20))
        } else {
            reminderEnabled = false
            needsPermission = true
        }
    }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.private_by_design), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.private_by_design_body), color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(
                    stringResource(R.string.local_data_summary, accountCount, transactionCount),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        Text(stringResource(R.string.general), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                SettingsChoiceRow(
                    title = stringResource(R.string.language),
                    value = when (language) { "ar" -> "العربية"; "en" -> "English"; else -> stringResource(R.string.system_default) },
                    options = listOf("system" to stringResource(R.string.system_default), "en" to "English", "ar" to "العربية"),
                    onSelect = {
                        language = it
                        preferences.edit().putString("language", it).apply()
                        if (it == "system") {
                            val locale = context.resources.configuration.locales[0]
                            Locale.setDefault(locale)
                        } else {
                            Locale.setDefault(Locale(it))
                        }
                        (context as? android.app.Activity)?.recreate()
                    }
                )
                SettingsChoiceRow(
                    title = stringResource(R.string.appearance),
                    value = when (themeMode) { "light" -> stringResource(R.string.theme_light); "dark" -> stringResource(R.string.theme_dark); else -> stringResource(R.string.system_default) },
                    options = listOf("system" to stringResource(R.string.system_default), "light" to stringResource(R.string.theme_light), "dark" to stringResource(R.string.theme_dark)),
                    onSelect = { themeMode = it; preferences.edit().putString("theme_mode", it).apply() }
                )
                SettingsChoiceRow(
                    title = stringResource(R.string.base_currency),
                    value = baseCurrency,
                    options = listOf("USD","EUR","GBP","SAR","AED","TND","DZD","MAD","KWD","JPY","INR","CAD","AUD","CNY").map { it to it },
                    onSelect = { baseCurrency = it; preferences.edit().putString("base_currency", it).apply() }
                )
                SettingsChoiceRow(
                    title = stringResource(R.string.month_start),
                    value = monthStart.toString(),
                    options = (1..28).map { it.toString() to it.toString() },
                    onSelect = { monthStart = it.toInt(); preferences.edit().putInt("month_start", monthStart).apply() }
                )
                SettingsChoiceRow(
                    title = stringResource(R.string.reminder_time),
                    value = "%02d:00".format(reminderHour),
                    options = (0..23).map { it.toString() to "%02d:00".format(it) },
                    onSelect = {
                        reminderHour = it.toInt()
                        preferences.edit().putInt("reminder_hour", reminderHour).apply()
                        if (reminderEnabled) Reminder.scheduleDaily(context, enabled = true, hour = reminderHour)
                    }
                )
                TextButton(
                    onClick = { onRefreshRates(baseCurrency) },
                    modifier = Modifier.align(Alignment.End)
                ) { Text(stringResource(R.string.update_exchange_rates)) }
            }
        }
        Text(stringResource(R.string.planning), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                SettingsActionRow(stringResource(R.string.monthly_budgets), Icons.Filled.AccountBalanceWallet, onAddBudget)
                SettingsActionRow(stringResource(R.string.recurring_items), Icons.Filled.SwapHoriz, onAddRecurring)
                SettingsActionRow(stringResource(R.string.debt_tracker), Icons.Filled.ArrowUpward, onAddDebt)
                SettingsActionRow(stringResource(R.string.savings_goals), Icons.Filled.ArrowDownward, onAddGoal)
                SettingsActionRow(stringResource(R.string.interest_calculator), Icons.Filled.Analytics, onOpenCalculator)
            }
        }
        Text(stringResource(R.string.backup_restore), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.backup_description), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onExportJson, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.export_full_json)) }
                OutlinedButton(onClick = onExportCsv, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.export_csv)) }
                OutlinedButton(onClick = onImportCsv, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.import_csv)) }
                OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.import_json)) }
                Text(stringResource(R.string.restore_warning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.daily_reminder), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.daily_reminder_description), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            reminderEnabled = false
                            needsPermission = false
                            preferences.edit().putBoolean("daily_reminder", false).apply()
                            Reminder.scheduleDaily(context, enabled = false)
                        } else if (android.os.Build.VERSION.SDK_INT >= 33 &&
                            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionRequest.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            reminderEnabled = true
                            preferences.edit().putBoolean("daily_reminder", true).apply()
                            Reminder.scheduleDaily(context, enabled = true, hour = reminderHour)
                        }
                    }
                )
            }
        }
        if (needsPermission) Text(stringResource(R.string.notification_permission_needed), color = MaterialTheme.colorScheme.error)
        Text(stringResource(R.string.open_source), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.open_source_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsChoiceRow(
    title: String,
    value: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clickable { expanded = true }.padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(value, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (key, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = { onSelect(key); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun scopeLabel(scope: SearchScope): String = when (scope) {
    SearchScope.ALL -> stringResource(R.string.scope_all)
    SearchScope.NOTES -> stringResource(R.string.scope_notes)
    SearchScope.PROJECTS -> stringResource(R.string.scope_projects)
    SearchScope.CATEGORIES -> stringResource(R.string.scope_categories)
    SearchScope.TAGS -> stringResource(R.string.scope_tags)
    SearchScope.ACCOUNTS -> stringResource(R.string.scope_accounts)
}

private fun formatAmount(amount: BigDecimal, account: AccountEntity?): String {
    val formatter = NumberFormat.getNumberInstance(Locale.getDefault())
    formatter.minimumFractionDigits = account?.minorUnits ?: 2
    formatter.maximumFractionDigits = account?.minorUnits ?: 2
    return "${formatter.format(amount)} ${account?.currencyCode.orEmpty()}".trim()
}

private fun DateFormat(timestamp: Long): String =
    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))

private fun TransactionEntity.importKey() =
    listOf(accountId, occurredAt, amountMinor, kind, note).joinToString("|")

private fun exportJson(
    uri: Uri,
    contentResolver: ContentResolver,
    dao: BudgetDao,
    scope: kotlinx.coroutines.CoroutineScope,
    snackbar: SnackbarHostState
) {
    scope.launch {
        runCatching {
            val backup = BackupData(
                accounts = dao.accountsSnapshot(),
                projects = dao.projectsSnapshot(),
                categories = dao.categoriesSnapshot(),
                tags = dao.tagsSnapshot(),
                transactions = dao.transactionsSnapshot(),
                transactionTags = dao.transactionTagsSnapshot(),
                exchangeRates = dao.allExchangeRates(),
                budgets = dao.budgetsSnapshot(),
                recurringSchedules = dao.recurringSchedulesSnapshot(),
                debts = dao.debtsSnapshot(),
                savingsGoals = dao.savingsGoalsSnapshot()
            )
            val content = BackupService.exportJson(backup)
            contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
                ?: error("Unable to create backup file")
        }.onSuccess { snackbar.showSnackbar("Full JSON backup saved") }
            .onFailure { snackbar.showSnackbar("Backup failed: ${it.message}") }
    }
}
