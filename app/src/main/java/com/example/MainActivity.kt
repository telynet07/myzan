package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.dialogs.AddAccountDialog
import com.example.ui.dialogs.AddBudgetDialog
import com.example.ui.dialogs.AddEditTransactionSheet
import com.example.ui.dialogs.AddRecurringDialog
import com.example.ui.dialogs.AddSavingsGoalDialog
import com.example.ui.dialogs.ContributeGoalDialog
import com.example.ui.dialogs.DeleteConfirmDialog
import com.example.ui.screens.AccountsManagerScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinancialCalendarScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RecurringManagerScreen
import com.example.ui.screens.SavingsGoalsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.SupabaseSchemaViewerScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.FinanceViewModel
import com.example.ui.viewmodel.NavTab
import com.example.ui.viewmodel.SubScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: FinanceViewModel = viewModel()
            val isDarkThemePref by viewModel.isDarkTheme.collectAsStateWithLifecycle()
            val effectiveDarkTheme = isDarkThemePref ?: isSystemInDarkTheme()

            MyApplicationTheme(darkTheme = effectiveDarkTheme) {
                MizanFinanceApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MizanFinanceApp(viewModel: FinanceViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as? android.app.Activity
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val currentSubScreen by viewModel.currentSubScreen.collectAsStateWithLifecycle()
    val isArabic by viewModel.isArabic.collectAsStateWithLifecycle()
    val currency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val isBalanceVisible by viewModel.isBalanceVisible.collectAsStateWithLifecycle()
    val isDarkThemePref by viewModel.isDarkTheme.collectAsStateWithLifecycle()

    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val filteredTransactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val financialSummary by viewModel.financialSummary.collectAsStateWithLifecycle()
    val accountsWithBalance by viewModel.accountsWithBalance.collectAsStateWithLifecycle()
    val budgetProgressList by viewModel.budgetProgressList.collectAsStateWithLifecycle()
    val categorySpendings by viewModel.categorySpendings.collectAsStateWithLifecycle()
    val smartInsights by viewModel.smartInsights.collectAsStateWithLifecycle()
    val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val recurringTxs by viewModel.recurringTransactions.collectAsStateWithLifecycle()

    val periodFilter by viewModel.periodFilter.collectAsStateWithLifecycle()
    val typeFilter by viewModel.typeFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    // Dialog state collectors
    val showAddEditTx by viewModel.showAddEditTxDialog.collectAsStateWithLifecycle()
    val editingTx by viewModel.editingTransaction.collectAsStateWithLifecycle()
    val txInitialType by viewModel.txInitialType.collectAsStateWithLifecycle()
    val showDeleteTxConfirm by viewModel.showDeleteTxConfirm.collectAsStateWithLifecycle()
    val showAddAccount by viewModel.showAddAccountDialog.collectAsStateWithLifecycle()
    val showAddBudget by viewModel.showAddBudgetDialog.collectAsStateWithLifecycle()
    val showAddGoal by viewModel.showAddGoalDialog.collectAsStateWithLifecycle()
    val contributingGoal by viewModel.contributingGoal.collectAsStateWithLifecycle()
    val showAddRecurring by viewModel.showAddRecurringDialog.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    // RTL provider for Arabic language
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        // Back handler when sub-screen is active
        BackHandler(enabled = currentSubScreen != SubScreen.NONE) {
            viewModel.closeSubScreen()
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (currentSubScreen == SubScreen.NONE) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .testTag("main_navigation_bar")
                        ) {
                            val navItemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            NavigationBarItem(
                                selected = currentTab == NavTab.DASHBOARD,
                                onClick = { viewModel.setTab(NavTab.DASHBOARD) },
                                colors = navItemColors,
                                icon = {
                                    Icon(
                                        if (currentTab == NavTab.DASHBOARD) Icons.Default.Home else Icons.Outlined.Home,
                                        contentDescription = "Accueil",
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(if (isArabic) "الرئيسية" else "Accueil", fontWeight = if (currentTab == NavTab.DASHBOARD) FontWeight.SemiBold else FontWeight.Normal) },
                                modifier = Modifier.testTag("nav_tab_dashboard")
                            )
                            NavigationBarItem(
                                selected = currentTab == NavTab.TRANSACTIONS,
                                onClick = { viewModel.setTab(NavTab.TRANSACTIONS) },
                                colors = navItemColors,
                                icon = {
                                    Icon(
                                        if (currentTab == NavTab.TRANSACTIONS) Icons.Default.ReceiptLong else Icons.Outlined.ReceiptLong,
                                        contentDescription = "Transactions",
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(if (isArabic) "العمليات" else "Opérations", fontWeight = if (currentTab == NavTab.TRANSACTIONS) FontWeight.SemiBold else FontWeight.Normal) },
                                modifier = Modifier.testTag("nav_tab_transactions")
                            )
                            NavigationBarItem(
                                selected = currentTab == NavTab.BUDGETS,
                                onClick = { viewModel.setTab(NavTab.BUDGETS) },
                                colors = navItemColors,
                                icon = {
                                    Icon(
                                        if (currentTab == NavTab.BUDGETS) Icons.Default.PieChart else Icons.Outlined.PieChart,
                                        contentDescription = "Budgets",
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(if (isArabic) "الميزانيات" else "Budgets", fontWeight = if (currentTab == NavTab.BUDGETS) FontWeight.SemiBold else FontWeight.Normal) },
                                modifier = Modifier.testTag("nav_tab_budgets")
                            )
                            NavigationBarItem(
                                selected = currentTab == NavTab.STATISTICS,
                                onClick = { viewModel.setTab(NavTab.STATISTICS) },
                                colors = navItemColors,
                                icon = {
                                    Icon(
                                        if (currentTab == NavTab.STATISTICS) Icons.Default.BarChart else Icons.Outlined.BarChart,
                                        contentDescription = "Statistiques",
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(if (isArabic) "الإحصائيات" else "Stats", fontWeight = if (currentTab == NavTab.STATISTICS) FontWeight.SemiBold else FontWeight.Normal) },
                                modifier = Modifier.testTag("nav_tab_statistics")
                            )
                            NavigationBarItem(
                                selected = currentTab == NavTab.PROFILE,
                                onClick = { viewModel.setTab(NavTab.PROFILE) },
                                colors = navItemColors,
                                icon = {
                                    Icon(
                                        if (currentTab == NavTab.PROFILE) Icons.Default.Person else Icons.Outlined.Person,
                                        contentDescription = "Profil",
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(if (isArabic) "حسابي" else "Profil", fontWeight = if (currentTab == NavTab.PROFILE) FontWeight.SemiBold else FontWeight.Normal) },
                                modifier = Modifier.testTag("nav_tab_profile")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentSubScreen == SubScreen.NONE && (currentTab == NavTab.DASHBOARD || currentTab == NavTab.TRANSACTIONS || currentTab == NavTab.STATISTICS)) {
                    FloatingActionButton(
                        onClick = { viewModel.openAddTransaction("EXPENSE") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(16.dp),
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                        modifier = Modifier.testTag("main_add_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = if (isArabic) "إضافة عملية جديدة" else "Ajouter une opération",
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Sub-screens router
                when (currentSubScreen) {
                    SubScreen.ACCOUNTS_MANAGER -> {
                        AccountsManagerScreen(
                            accountsWithBalance = accountsWithBalance,
                            currency = currency,
                            isArabic = isArabic,
                            onBack = { viewModel.closeSubScreen() },
                            onAddAccount = { viewModel.openAddAccountDialog() },
                            onDeleteAccount = { viewModel.deleteAccount(it) }
                        )
                    }
                    SubScreen.SAVINGS_GOALS -> {
                        SavingsGoalsScreen(
                            goals = savingsGoals,
                            currency = currency,
                            isArabic = isArabic,
                            onBack = { viewModel.closeSubScreen() },
                            onAddGoal = { viewModel.openAddGoalDialog() },
                            onContribute = { viewModel.openContributeGoal(it) },
                            onDeleteGoal = { viewModel.deleteGoal(it) }
                        )
                    }
                    SubScreen.RECURRING_MANAGER -> {
                        RecurringManagerScreen(
                            recurringList = recurringTxs,
                            accounts = accounts,
                            categories = categories,
                            currency = currency,
                            isArabic = isArabic,
                            onBack = { viewModel.closeSubScreen() },
                            onAddRecurring = { viewModel.openAddRecurringDialog() },
                            onToggleActive = { viewModel.toggleRecurringActive(it) },
                            onExecuteNow = { viewModel.executeRecurringNow(it) },
                            onCheckDue = { viewModel.checkAndProcessDueRecurring() },
                            onDelete = { viewModel.deleteRecurring(it) }
                        )
                    }
                    SubScreen.CALENDAR_VIEW -> {
                        FinancialCalendarScreen(
                            transactions = filteredTransactions,
                            currency = currency,
                            isArabic = isArabic,
                            onBack = { viewModel.closeSubScreen() }
                        )
                    }
                    SubScreen.SUPABASE_SCHEMA_VIEW -> {
                        SupabaseSchemaViewerScreen(
                            onBack = { viewModel.closeSubScreen() }
                        )
                    }
                    SubScreen.NONE -> {
                        // Primary Tabs router
                        when (currentTab) {
                            NavTab.DASHBOARD -> {
                                DashboardScreen(
                                    summary = financialSummary,
                                    spendings = categorySpendings,
                                    currency = currency,
                                    isBalanceVisible = isBalanceVisible,
                                    isArabic = isArabic,
                                    recentTransactions = filteredTransactions,
                                    insights = smartInsights,
                                    savingsGoals = savingsGoals,
                                    onToggleBalanceVisibility = { viewModel.toggleBalanceVisibility() },
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onSelectCurrency = { viewModel.setCurrency(it) },
                                    onQuickAddExpense = { viewModel.openAddTransaction("EXPENSE") },
                                    onQuickAddIncome = { viewModel.openAddTransaction("INCOME") },
                                    onQuickAddTransfer = { viewModel.openAddTransaction("TRANSFER") },
                                    onNavigateTransactions = { viewModel.setTab(NavTab.TRANSACTIONS) },
                                    onNavigateBudgets = { viewModel.setTab(NavTab.BUDGETS) },
                                    onNavigateStats = { viewModel.setTab(NavTab.STATISTICS) },
                                    onNavigateGoals = { viewModel.openSubScreen(SubScreen.SAVINGS_GOALS) },
                                    onTransactionClick = { viewModel.openEditTransaction(it.transaction) }
                                )
                            }
                            NavTab.TRANSACTIONS -> {
                                TransactionsScreen(
                                    transactions = filteredTransactions,
                                    currency = currency,
                                    selectedPeriod = periodFilter,
                                    selectedType = typeFilter,
                                    searchQuery = searchQuery,
                                    isArabic = isArabic,
                                    onPeriodSelected = { viewModel.setPeriodFilter(it) },
                                    onTypeSelected = { viewModel.setTypeFilter(it) },
                                    onSearchChanged = { viewModel.setSearchQuery(it) },
                                    onEditTransaction = { viewModel.openEditTransaction(it) },
                                    onDuplicateTransaction = { viewModel.duplicateTransaction(it) },
                                    onDeleteTransaction = { viewModel.confirmDeleteTx(it) },
                                    onOpenRecurring = { viewModel.openSubScreen(SubScreen.RECURRING_MANAGER) }
                                )
                            }
                            NavTab.BUDGETS -> {
                                BudgetsScreen(
                                    budgets = budgetProgressList,
                                    currency = currency,
                                    isArabic = isArabic,
                                    onAddBudget = { viewModel.openAddBudgetDialog() },
                                    onDeleteBudget = { viewModel.deleteBudget(it) }
                                )
                            }
                            NavTab.STATISTICS -> {
                                StatisticsScreen(
                                    summary = financialSummary,
                                    spendings = categorySpendings,
                                    currency = currency,
                                    selectedPeriod = periodFilter,
                                    isArabic = isArabic,
                                    onPeriodSelected = { viewModel.setPeriodFilter(it) }
                                )
                            }
                            NavTab.PROFILE -> {
                                ProfileScreen(
                                    currency = currency,
                                    isArabic = isArabic,
                                    isDarkTheme = isDarkThemePref,
                                    cloudSyncStatus = cloudSyncStatus,
                                    onCurrencySelected = { viewModel.setCurrency(it) },
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onToggleTheme = { viewModel.toggleTheme() },
                                    onOpenAccounts = { viewModel.openSubScreen(SubScreen.ACCOUNTS_MANAGER) },
                                    onOpenGoals = { viewModel.openSubScreen(SubScreen.SAVINGS_GOALS) },
                                    onOpenRecurring = { viewModel.openSubScreen(SubScreen.RECURRING_MANAGER) },
                                    onOpenCalendar = { viewModel.openSubScreen(SubScreen.CALENDAR_VIEW) },
                                    onResetData = { viewModel.resetData() },
                                    onSignInGoogle = { activity?.let { viewModel.signInWithGoogle(it) } },
                                    onSignOutGoogle = { viewModel.signOutGoogleAccount() },
                                    onSyncFirebase = { viewModel.syncWithFirebaseNow() },
                                    onRestoreFirebase = { viewModel.restoreFromFirebaseNow() },
                                    onBackupToDrive = { viewModel.backupToDriveNow() },
                                    onRestoreFromDrive = { viewModel.restoreFromDriveNow() },
                                    onExportBackupJson = { viewModel.getBackupJsonString() },
                                    onImportBackupJson = { viewModel.restoreFromJsonString(it) },
                                    onExportTransactionsCsv = { viewModel.getTransactionsCsv() },
                                    onExportBudgetsCsv = { viewModel.getBudgetsCsv() },
                                    onExportFullReportCsv = { viewModel.getFullReportCsv() },
                                    onExportCsv = { viewModel.getCsvExportData() }
                                )
                            }

                        }
                    }
                }
            }
        }

        // Add/Edit Transaction Sheet Dialog
        if (showAddEditTx) {
            AddEditTransactionSheet(
                initialType = txInitialType,
                editingTx = editingTx,
                accounts = accounts,
                categories = categories,
                currencyCode = currency.code,
                isArabic = isArabic,
                onDismiss = { viewModel.closeAddEditDialog() },
                onSave = { type, amount, curr, accId, toAccId, catId, date, desc, method, merch, notes ->
                    viewModel.saveTransaction(type, amount, curr, accId, toAccId, catId, date, desc, method, merch, notes)
                }
            )
        }

        // Delete confirmation dialog
        showDeleteTxConfirm?.let { tx ->
            DeleteConfirmDialog(
                itemTitle = tx.description.ifBlank { "Transaction #${tx.id}" },
                isArabic = isArabic,
                onConfirm = { viewModel.executeDeleteTx() },
                onDismiss = { viewModel.cancelDeleteTx() }
            )
        }

        // Add Account Dialog
        if (showAddAccount) {
            AddAccountDialog(
                isArabic = isArabic,
                currencyCode = currency.code,
                onDismiss = { viewModel.closeAddAccountDialog() },
                onSave = { name, type, bal, curr, col ->
                    viewModel.saveAccount(name, type, bal, curr, col)
                }
            )
        }

        // Add Budget Dialog
        if (showAddBudget) {
            AddBudgetDialog(
                categories = categories,
                isArabic = isArabic,
                currencyCode = currency.code,
                onDismiss = { viewModel.closeAddBudgetDialog() },
                onSave = { name, catId, amt, curr ->
                    viewModel.saveBudget(name, catId, amt, curr)
                }
            )
        }

        // Add Savings Goal Dialog
        if (showAddGoal) {
            AddSavingsGoalDialog(
                isArabic = isArabic,
                currencyCode = currency.code,
                onDismiss = { viewModel.closeAddGoalDialog() },
                onSave = { name, targetAmt, initAmt, targetDate, curr, notes ->
                    viewModel.saveGoal(name, targetAmt, initAmt, targetDate, curr, notes)
                }
            )
        }

        // Contribute to Goal Dialog
        contributingGoal?.let { goal ->
            ContributeGoalDialog(
                goal = goal,
                isArabic = isArabic,
                currencyCode = currency.code,
                onDismiss = { viewModel.closeContributeGoal() },
                onContribute = { amount ->
                    viewModel.contributeGoal(amount)
                }
            )
        }

        // Add Recurring Dialog
        if (showAddRecurring) {
            AddRecurringDialog(
                accounts = accounts,
                categories = categories,
                isArabic = isArabic,
                currencyCode = currency.code,
                onDismiss = { viewModel.closeAddRecurringDialog() },
                onSave = { title, type, amt, curr, accId, catId, freq, startDate, notes ->
                    viewModel.saveRecurring(title, type, amt, curr, accId, catId, freq, startDate, notes)
                }
            )
        }
    }
}
