package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.MizanDatabase
import com.example.data.entity.AccountEntity
import com.example.data.entity.BudgetEntity
import com.example.data.entity.CategoryEntity
import com.example.data.entity.RecurringTransactionEntity
import com.example.data.entity.SavingsGoalEntity
import com.example.data.entity.TransactionEntity
import com.example.data.repository.FinanceRepository
import com.example.model.AccountWithBalance
import com.example.model.AppCurrency
import com.example.model.BudgetProgress
import com.example.model.CategorySpending
import com.example.model.FinancialSummary
import com.example.model.PeriodFilter
import com.example.model.SmartInsight
import com.example.model.TransactionFilterType
import com.example.model.TransactionWithDetails
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class NavTab {
    DASHBOARD,
    TRANSACTIONS,
    BUDGETS,
    STATISTICS,
    PROFILE
}

enum class SubScreen {
    NONE,
    ACCOUNTS_MANAGER,
    SAVINGS_GOALS,
    RECURRING_MANAGER,
    CALENDAR_VIEW,
    SUPABASE_SCHEMA_VIEW
}

class FinanceViewModel(application: Application) : AndroidViewModel(application) {
    private val db = MizanDatabase.getDatabase(application)
    val repository = FinanceRepository(db)
    private val prefs = application.getSharedPreferences("mizan_finance_prefs", android.content.Context.MODE_PRIVATE)

    // Current navigation tab
    private val _currentTab = MutableStateFlow(NavTab.DASHBOARD)
    val currentTab: StateFlow<NavTab> = _currentTab.asStateFlow()

    private val _currentSubScreen = MutableStateFlow(SubScreen.NONE)
    val currentSubScreen: StateFlow<SubScreen> = _currentSubScreen.asStateFlow()

    // Currency & Language & Theme
    private val _selectedCurrency = MutableStateFlow(
        AppCurrency.fromCode(prefs.getString("selected_currency", AppCurrency.MAD.code) ?: AppCurrency.MAD.code)
    )
    val selectedCurrency: StateFlow<AppCurrency> = _selectedCurrency.asStateFlow()

    private val _isArabic = MutableStateFlow(
        prefs.getBoolean("is_arabic", false)
    )
    val isArabic: StateFlow<Boolean> = _isArabic.asStateFlow()

    private val _isDarkTheme = MutableStateFlow<Boolean?>(
        if (prefs.contains("is_dark_theme")) prefs.getBoolean("is_dark_theme", false) else null
    )
    val isDarkTheme: StateFlow<Boolean?> = _isDarkTheme.asStateFlow()

    private val _isBalanceVisible = MutableStateFlow(
        prefs.getBoolean("is_balance_visible", true)
    )
    val isBalanceVisible: StateFlow<Boolean> = _isBalanceVisible.asStateFlow()

    // Filters for Transactions & Stats
    private val _periodFilter = MutableStateFlow(PeriodFilter.THIS_MONTH)
    val periodFilter: StateFlow<PeriodFilter> = _periodFilter.asStateFlow()

    private val _typeFilter = MutableStateFlow(TransactionFilterType.ALL)
    val typeFilter: StateFlow<TransactionFilterType> = _typeFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterCategoryId = MutableStateFlow<Long?>(null)
    val filterCategoryId: StateFlow<Long?> = _filterCategoryId.asStateFlow()

    private val _filterAccountId = MutableStateFlow<Long?>(null)
    val filterAccountId: StateFlow<Long?> = _filterAccountId.asStateFlow()

    // Dialog & Action States
    private val _showAddEditTxDialog = MutableStateFlow(false)
    val showAddEditTxDialog: StateFlow<Boolean> = _showAddEditTxDialog.asStateFlow()

    private val _editingTransaction = MutableStateFlow<TransactionEntity?>(null)
    val editingTransaction: StateFlow<TransactionEntity?> = _editingTransaction.asStateFlow()

    private val _txInitialType = MutableStateFlow("EXPENSE")
    val txInitialType: StateFlow<String> = _txInitialType.asStateFlow()

    private val _showDeleteTxConfirm = MutableStateFlow<TransactionEntity?>(null)
    val showDeleteTxConfirm: StateFlow<TransactionEntity?> = _showDeleteTxConfirm.asStateFlow()

    private val _showAddAccountDialog = MutableStateFlow(false)
    val showAddAccountDialog: StateFlow<Boolean> = _showAddAccountDialog.asStateFlow()

    private val _showAddBudgetDialog = MutableStateFlow(false)
    val showAddBudgetDialog: StateFlow<Boolean> = _showAddBudgetDialog.asStateFlow()

    private val _showAddGoalDialog = MutableStateFlow(false)
    val showAddGoalDialog: StateFlow<Boolean> = _showAddGoalDialog.asStateFlow()

    private val _contributingGoal = MutableStateFlow<SavingsGoalEntity?>(null)
    val contributingGoal: StateFlow<SavingsGoalEntity?> = _contributingGoal.asStateFlow()

    private val _showAddRecurringDialog = MutableStateFlow(false)
    val showAddRecurringDialog: StateFlow<Boolean> = _showAddRecurringDialog.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Google Account, Firebase Firestore & Cloud Sync State
    val driveBackupManager = com.example.data.cloud.GoogleDriveBackupManager(application)
    val firestoreSyncManager = com.example.data.firebase.FirestoreSyncManager(application)
    val googleAuthManager = com.example.data.auth.GoogleAuthManager(application)

    private val _cloudSyncStatus = MutableStateFlow(
        com.example.data.cloud.CloudSyncStatus(
            isSignedIn = prefs.getBoolean("google_signed_in", false),
            userProfile = if (prefs.getBoolean("google_signed_in", false)) {
                com.example.data.cloud.GoogleUserProfile(
                    id = prefs.getString("google_user_id", "") ?: "",
                    displayName = prefs.getString("google_display_name", "Utilisateur Mizan") ?: "Utilisateur Mizan",
                    email = prefs.getString("google_user_email", "telynet07@gmail.com") ?: "telynet07@gmail.com",
                    photoUrl = prefs.getString("google_photo_url", null)
                )
            } else null,
            lastSyncTimestamp = if (prefs.contains("last_sync_timestamp")) prefs.getLong("last_sync_timestamp", 0L) else null
        )
    )
    val cloudSyncStatus: StateFlow<com.example.data.cloud.CloudSyncStatus> = _cloudSyncStatus.asStateFlow()

    // Repository Flows
    val accounts: StateFlow<List<AccountEntity>> = repository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repository.budgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = repository.savingsGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurringTransactions: StateFlow<List<RecurringTransactionEntity>> = repository.recurringTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Derived States
    val accountsWithBalance: StateFlow<List<AccountWithBalance>> = combine(
        accounts,
        transactions
    ) { accList, txList ->
        repository.calculateAccountBalances(accList, txList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val financialSummary: StateFlow<FinancialSummary> = combine(
        transactions,
        budgets,
        accounts,
        selectedCurrency
    ) { txs, bgts, accs, curr ->
        val cal = Calendar.getInstance()
        val curMonth = cal.get(Calendar.MONTH) + 1
        val curYear = cal.get(Calendar.YEAR)
        repository.calculateSummary(txs, bgts, accs, curMonth, curYear, curr.code)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        FinancialSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
    )

    val budgetProgressList: StateFlow<List<BudgetProgress>> = combine(
        budgets,
        transactions,
        categories,
        selectedCurrency
    ) { bgts, txs, cats, curr ->
        val cal = Calendar.getInstance()
        val curMonth = cal.get(Calendar.MONTH) + 1
        val curYear = cal.get(Calendar.YEAR)
        repository.calculateBudgetProgress(bgts, txs, cats, curMonth, curYear, curr.code)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categorySpendings: StateFlow<List<CategorySpending>> = combine(
        transactions,
        categories,
        selectedCurrency
    ) { txs, cats, curr ->
        val cal = Calendar.getInstance()
        val curMonth = cal.get(Calendar.MONTH) + 1
        val curYear = cal.get(Calendar.YEAR)
        repository.calculateCategorySpending(txs, cats, curMonth, curYear, curr.code)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smartInsights: StateFlow<List<SmartInsight>> = combine(
        transactions,
        budgets,
        categories,
        selectedCurrency
    ) { txs, bgts, cats, curr ->
        val cal = Calendar.getInstance()
        val curMonth = cal.get(Calendar.MONTH) + 1
        val curYear = cal.get(Calendar.YEAR)

        val curMonthTxs = txs.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
            (c.get(Calendar.MONTH) + 1) == curMonth && c.get(Calendar.YEAR) == curYear
        }
        val prevMonth = if (curMonth == 1) 12 else curMonth - 1
        val prevYear = if (curMonth == 1) curYear - 1 else curYear
        val prevMonthTxs = txs.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
            (c.get(Calendar.MONTH) + 1) == prevMonth && c.get(Calendar.YEAR) == prevYear
        }

        repository.generateInsights(curMonthTxs, prevMonthTxs, bgts, cats, curr.code)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private data class TxFilterState(
        val period: PeriodFilter,
        val type: TransactionFilterType,
        val query: String,
        val categoryId: Long?,
        val accountId: Long?
    )

    private val filterState: kotlinx.coroutines.flow.Flow<TxFilterState> = combine(
        periodFilter,
        typeFilter,
        searchQuery,
        filterCategoryId,
        filterAccountId
    ) { p, t, q, cat, acc ->
        TxFilterState(p, t, q, cat, acc)
    }

    // Filtered Transactions
    val filteredTransactions: StateFlow<List<TransactionWithDetails>> = combine(
        transactions,
        accounts,
        categories,
        filterState
    ) { txList, accList, catList, filter ->
        val accMap = accList.associateBy { it.id }
        val catMap = catList.associateBy { it.id }

        val calNow = Calendar.getInstance()
        val curDay = calNow.get(Calendar.DAY_OF_YEAR)
        val curWeek = calNow.get(Calendar.WEEK_OF_YEAR)
        val curMonth = calNow.get(Calendar.MONTH)
        val curYear = calNow.get(Calendar.YEAR)

        txList.filter { tx ->
            // Period filter
            val txCal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            val inPeriod = when (filter.period) {
                PeriodFilter.ALL -> true
                PeriodFilter.TODAY -> txCal.get(Calendar.DAY_OF_YEAR) == curDay && txCal.get(Calendar.YEAR) == curYear
                PeriodFilter.THIS_WEEK -> txCal.get(Calendar.WEEK_OF_YEAR) == curWeek && txCal.get(Calendar.YEAR) == curYear
                PeriodFilter.THIS_MONTH -> txCal.get(Calendar.MONTH) == curMonth && txCal.get(Calendar.YEAR) == curYear
                PeriodFilter.LAST_MONTH -> {
                    val prevM = if (curMonth == 0) 11 else curMonth - 1
                    val prevY = if (curMonth == 0) curYear - 1 else curYear
                    txCal.get(Calendar.MONTH) == prevM && txCal.get(Calendar.YEAR) == prevY
                }
                PeriodFilter.THIS_YEAR -> txCal.get(Calendar.YEAR) == curYear
            }

            // Type filter
            val inType = when (filter.type) {
                TransactionFilterType.ALL -> true
                TransactionFilterType.EXPENSE -> tx.type == "EXPENSE"
                TransactionFilterType.INCOME -> tx.type == "INCOME"
                TransactionFilterType.TRANSFER -> tx.type == "TRANSFER"
            }

            // Category filter
            val inCategory = filter.categoryId == null || tx.categoryId == filter.categoryId

            // Account filter
            val inAccount = filter.accountId == null || tx.accountId == filter.accountId || tx.toAccountId == filter.accountId

            // Search query: filter by description, merchant, notes, and category name
            val q = filter.query.trim()
            val category = catMap[tx.categoryId]
            val account = accMap[tx.accountId]
            val matchesQuery = q.isBlank() ||
                    tx.description.contains(q, ignoreCase = true) ||
                    tx.merchant.contains(q, ignoreCase = true) ||
                    tx.notes.contains(q, ignoreCase = true) ||
                    (category?.name?.contains(q, ignoreCase = true) == true) ||
                    (category?.nameAr?.contains(q, ignoreCase = true) == true) ||
                    (account?.name?.contains(q, ignoreCase = true) == true)

            inPeriod && inType && inCategory && inAccount && matchesQuery
        }.map { tx ->
            TransactionWithDetails(
                transaction = tx,
                account = accMap[tx.accountId],
                toAccount = tx.toAccountId?.let { accMap[it] },
                category = tx.categoryId?.let { catMap[it] }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Attempt silent auto-sign in if previously logged in
        googleAuthManager.attemptAutoSignIn(
            scope = viewModelScope,
            onSuccess = { firebaseUser ->
                val profile = com.example.data.cloud.GoogleUserProfile(
                    id = firebaseUser.uid,
                    displayName = firebaseUser.displayName ?: "Utilisateur Google",
                    email = firebaseUser.email ?: "telynet07@gmail.com",
                    photoUrl = firebaseUser.photoUrl?.toString()
                )
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isSignedIn = true,
                    userProfile = profile,
                    statusMessage = "Connecté : ${profile.displayName}"
                )
            }
        )

        // Clean legacy demo data once on upgrade, and ensure clean starter account & categories exist
        viewModelScope.launch {
            val demoCleaned = prefs.getBoolean("demo_data_cleaned_v1", false)
            if (!demoCleaned) {
                repository.cleanLegacyDemoData()
                prefs.edit().putBoolean("demo_data_cleaned_v1", true).apply()
            } else {
                repository.ensureCleanStarterData()
            }
            try {
                // Automatically process any due recurring payments
                val generated = repository.processDueRecurringTransactions()
                if (generated.isNotEmpty()) {
                    showSnackbar(
                        if (_isArabic.value)
                            "تم تسجيل ${generated.size} عملية دورية مستحقة تلقائياً"
                        else
                            "${generated.size} opération(s) récurrente(s) appliquée(s) automatiquement"
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("FinanceViewModel", "Safe check for recurring transactions", e)
            }
        }
    }

    // Navigation setters
    fun setTab(tab: NavTab) {
        _currentTab.value = tab
        _currentSubScreen.value = SubScreen.NONE
    }

    fun openSubScreen(screen: SubScreen) {
        _currentSubScreen.value = screen
    }

    fun closeSubScreen() {
        _currentSubScreen.value = SubScreen.NONE
    }

    // Preferences setters
    fun setCurrency(currency: AppCurrency) {
        _selectedCurrency.value = currency
        prefs.edit().putString("selected_currency", currency.code).apply()
        showSnackbar(
            if (_isArabic.value)
                "تم تحديد العملة الرئيسية: ${currency.label}"
            else
                "Devise principale définie : ${currency.label}"
        )
    }

    fun toggleLanguage() {
        val next = !_isArabic.value
        _isArabic.value = next
        prefs.edit().putBoolean("is_arabic", next).apply()
    }

    fun toggleTheme() {
        val next = when (_isDarkTheme.value) {
            true -> false
            false -> null
            null -> true
        }
        _isDarkTheme.value = next
        val editor = prefs.edit()
        if (next == null) {
            editor.remove("is_dark_theme")
        } else {
            editor.putBoolean("is_dark_theme", next)
        }
        editor.apply()
    }

    fun toggleBalanceVisibility() {
        val next = !_isBalanceVisible.value
        _isBalanceVisible.value = next
        prefs.edit().putBoolean("is_balance_visible", next).apply()
    }

    fun setPeriodFilter(filter: PeriodFilter) {
        _periodFilter.value = filter
    }

    fun setTypeFilter(filter: TransactionFilterType) {
        _typeFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterCategoryId(catId: Long?) {
        _filterCategoryId.value = catId
    }

    fun setFilterAccountId(accId: Long?) {
        _filterAccountId.value = accId
    }

    // Dialog handlers
    fun openAddTransaction(initialType: String = "EXPENSE") {
        _editingTransaction.value = null
        _txInitialType.value = initialType
        _showAddEditTxDialog.value = true
    }

    fun openEditTransaction(tx: TransactionEntity) {
        _editingTransaction.value = tx
        _txInitialType.value = tx.type
        _showAddEditTxDialog.value = true
    }

    fun duplicateTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            val copy = tx.copy(
                id = 0,
                timestamp = System.currentTimeMillis(),
                description = "${tx.description} (Copie)"
            )
            repository.insertTransaction(copy)
            triggerBackgroundCloudSync()
            showSnackbar(if (_isArabic.value) "تم نسخ العملية بنجاح" else "Transaction dupliquée")
        }
    }

    fun closeAddEditDialog() {
        _showAddEditTxDialog.value = false
        _editingTransaction.value = null
    }

    fun confirmDeleteTx(tx: TransactionEntity) {
        _showDeleteTxConfirm.value = tx
    }

    fun cancelDeleteTx() {
        _showDeleteTxConfirm.value = null
    }

    fun executeDeleteTx() {
        val tx = _showDeleteTxConfirm.value ?: return
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            triggerBackgroundCloudSync()
            _showDeleteTxConfirm.value = null
            showSnackbar(if (_isArabic.value) "تم حذف العملية بنجاح" else "Opération supprimée")
        }
    }

    fun saveTransaction(
        type: String,
        amount: Double,
        currency: String,
        accountId: Long,
        toAccountId: Long?,
        categoryId: Long?,
        dateMillis: Long,
        description: String,
        paymentMethod: String,
        merchant: String,
        notes: String
    ) {
        viewModelScope.launch {
            val existing = _editingTransaction.value
            if (existing != null) {
                val updated = existing.copy(
                    type = type,
                    amount = amount,
                    currency = currency,
                    accountId = accountId,
                    toAccountId = toAccountId,
                    categoryId = categoryId,
                    timestamp = dateMillis,
                    description = description,
                    paymentMethod = paymentMethod,
                    merchant = merchant,
                    notes = notes
                )
                repository.updateTransaction(updated)
                triggerBackgroundCloudSync()
                showSnackbar(if (_isArabic.value) "تم تعديل العملية بنجاح" else "Transaction mise à jour")
            } else {
                val newTx = TransactionEntity(
                    type = type,
                    amount = amount,
                    currency = currency,
                    accountId = accountId,
                    toAccountId = toAccountId,
                    categoryId = categoryId,
                    timestamp = dateMillis,
                    description = description,
                    paymentMethod = paymentMethod,
                    merchant = merchant,
                    notes = notes
                )
                repository.insertTransaction(newTx)
                triggerBackgroundCloudSync()
                showSnackbar(if (_isArabic.value) "تمت إضافة العملية بنجاح" else "Nouvelle opération enregistrée")
            }
            closeAddEditDialog()
        }
    }

    // Account handlers
    fun openAddAccountDialog() {
        _showAddAccountDialog.value = true
    }

    fun closeAddAccountDialog() {
        _showAddAccountDialog.value = false
    }

    fun saveAccount(name: String, type: String, initialBalance: Double, currency: String, colorHex: String) {
        viewModelScope.launch {
            val acc = AccountEntity(
                name = name,
                type = type,
                initialBalance = initialBalance,
                currency = currency,
                colorHex = colorHex
            )
            repository.insertAccount(acc)
            triggerBackgroundCloudSync()
            closeAddAccountDialog()
            showSnackbar(if (_isArabic.value) "تم إنشاء الحساب بنجاح" else "Compte créé avec succès")
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.deleteAccount(account)
            triggerBackgroundCloudSync()
            showSnackbar(if (_isArabic.value) "تم حذف الحساب" else "Compte supprimé")
        }
    }

    // Budget handlers
    fun openAddBudgetDialog() {
        _showAddBudgetDialog.value = true
    }

    fun closeAddBudgetDialog() {
        _showAddBudgetDialog.value = false
    }

    fun saveBudget(name: String, categoryId: Long?, amount: Double, currency: String) {
        viewModelScope.launch {
            val cal = Calendar.getInstance()
            repository.defineCategoryBudget(
                categoryId = categoryId,
                name = name,
                amount = amount,
                month = cal.get(Calendar.MONTH) + 1,
                year = cal.get(Calendar.YEAR),
                currency = currency
            )
            triggerBackgroundCloudSync()
            closeAddBudgetDialog()
            showSnackbar(if (_isArabic.value) "تم حفظ وتحديث الميزانية بنجاح" else "Budget enregistré avec succès")
        }
    }

    fun getBudgetComparison(month: Int, year: Int) =
        repository.compareBudgetsAgainstActualSpending(month, year, _selectedCurrency.value.code)

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
            triggerBackgroundCloudSync()
            showSnackbar(if (_isArabic.value) "تم حذف الميزانية" else "Budget supprimé")
        }
    }

    // Goals handlers
    fun openAddGoalDialog() {
        _showAddGoalDialog.value = true
    }

    fun closeAddGoalDialog() {
        _showAddGoalDialog.value = false
    }

    fun saveGoal(name: String, targetAmount: Double, initialAmount: Double, targetDate: Long, currency: String, notes: String) {
        viewModelScope.launch {
            val goal = SavingsGoalEntity(
                name = name,
                targetAmount = targetAmount,
                currentAmount = initialAmount,
                targetDate = targetDate,
                currency = currency,
                notes = notes
            )
            repository.insertSavingsGoal(goal)
            triggerBackgroundCloudSync()
            closeAddGoalDialog()
            showSnackbar(if (_isArabic.value) "تم إنشاء هدف الادخار" else "Objectif d'épargne créé")
        }
    }

    fun openContributeGoal(goal: SavingsGoalEntity) {
        _contributingGoal.value = goal
    }

    fun closeContributeGoal() {
        _contributingGoal.value = null
    }

    fun contributeGoal(amount: Double) {
        val goal = _contributingGoal.value ?: return
        viewModelScope.launch {
            repository.contributeToSavingsGoal(goal, amount)
            triggerBackgroundCloudSync()
            closeContributeGoal()
            showSnackbar(if (_isArabic.value) "تمت إضافة المساهمة" else "Contribution ajoutée avec succès")
        }
    }

    fun deleteGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goal)
            triggerBackgroundCloudSync()
            showSnackbar(if (_isArabic.value) "تم حذف الهدف" else "Objectif supprimé")
        }
    }

    // Recurring handlers
    fun openAddRecurringDialog() {
        _showAddRecurringDialog.value = true
    }

    fun closeAddRecurringDialog() {
        _showAddRecurringDialog.value = false
    }

    fun saveRecurring(
        title: String,
        type: String,
        amount: Double,
        currency: String,
        accountId: Long,
        categoryId: Long?,
        frequency: String,
        startDate: Long = System.currentTimeMillis(),
        notes: String = ""
    ) {
        viewModelScope.launch {
            val rec = RecurringTransactionEntity(
                title = title,
                type = type,
                amount = amount,
                currency = currency,
                accountId = accountId,
                categoryId = categoryId,
                frequency = frequency,
                nextOccurrence = startDate,
                isActive = true,
                notes = notes
            )
            repository.insertRecurring(rec)
            triggerBackgroundCloudSync()
            closeAddRecurringDialog()
            showSnackbar(if (_isArabic.value) "تم حفظ العملية الدورية" else "Opération récurrente configurée avec succès")
        }
    }

    fun toggleRecurringActive(rec: RecurringTransactionEntity) {
        viewModelScope.launch {
            val nextState = !rec.isActive
            repository.updateRecurring(rec.copy(isActive = nextState))
            triggerBackgroundCloudSync()
            showSnackbar(
                if (nextState) {
                    if (_isArabic.value) "تم تفعيل العملية الدورية" else "Opération récurrente activée"
                } else {
                    if (_isArabic.value) "تم إيقاف العملية الدورية مؤقتاً" else "Opération récurrente suspendue"
                }
            )
        }
    }

    fun executeRecurringNow(rec: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.executeRecurringTransaction(rec)
            triggerBackgroundCloudSync()
            showSnackbar(if (_isArabic.value) "تم تنفيذ العملية الدورية وتسجيلها في الحساب" else "Opération récurrente exécutée avec succès")
        }
    }

    fun deleteRecurring(rec: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.deleteRecurring(rec)
            triggerBackgroundCloudSync()
            showSnackbar(if (_isArabic.value) "تم حذف العملية الدورية" else "Opération récurrente supprimée")
        }
    }

    fun checkAndProcessDueRecurring() {
        viewModelScope.launch {
            val generated = repository.processDueRecurringTransactions()
            if (generated.isNotEmpty()) {
                showSnackbar(
                    if (_isArabic.value)
                        "تم تسجيل ${generated.size} عملية دورية مستحقة"
                    else
                        "${generated.size} opération(s) récurrente(s) enregistrée(s)"
                )
            } else {
                showSnackbar(
                    if (_isArabic.value)
                        "لا توجد عمليات دورية متأخرة مستحقة الآن"
                    else
                        "Toutes les récurrences sont à jour"
                )
            }
        }
    }

    // Demo Data & Export
    fun loadDemoData() {
        viewModelScope.launch {
            repository.seedDemoData(forceReset = true)
            showSnackbar(if (_isArabic.value) "تم تحميل البيانات التجريبية بنجاح" else "Données de démonstration chargées !")
        }
    }

    fun resetData() {
        viewModelScope.launch {
            repository.resetToCleanSlate()
            triggerBackgroundCloudSync()
            showSnackbar(if (_isArabic.value) "تم تنظيف ومسح جميع البيانات" else "Données nettoyées et réinitialisées")
        }
    }

    fun getTransactionsCsv(): String {
        return repository.generateTransactionsCsv(transactions.value, accounts.value, categories.value)
    }

    fun getBudgetsCsv(): String {
        return repository.generateBudgetsCsv(
            budgets = budgets.value,
            categories = categories.value,
            transactions = transactions.value,
            targetCurrency = _selectedCurrency.value.code
        )
    }

    fun getFullReportCsv(): String {
        return repository.generateUnifiedReportCsv(
            transactions = transactions.value,
            budgets = budgets.value,
            accounts = accounts.value,
            categories = categories.value,
            targetCurrency = _selectedCurrency.value.code
        )
    }

    fun getCsvExportData(): String {
        return getFullReportCsv()
    }

    fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    // --- Google Account, Firebase Firestore & Cloud Sync Actions ---
    fun signInWithGoogle(activity: android.app.Activity) {
        _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
            isSyncing = true,
            statusMessage = "Connexion Google en cours..."
        )
        googleAuthManager.signInWithGoogle(
            activity = activity,
            scope = viewModelScope,
            onSuccess = { firebaseUser ->
                val profile = com.example.data.cloud.GoogleUserProfile(
                    id = firebaseUser.uid,
                    displayName = firebaseUser.displayName ?: "Utilisateur Google",
                    email = firebaseUser.email ?: "telynet07@gmail.com",
                    photoUrl = firebaseUser.photoUrl?.toString()
                )
                signInWithGoogleAccount(profile)
                // Immediately sync with Firebase Firestore
                syncWithFirebaseNow()
            },
            onError = { errorMsg ->
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isSyncing = false,
                    statusMessage = "Erreur : $errorMsg",
                    isSuccess = false
                )
                showSnackbar("Erreur connexion : $errorMsg")
            },
            onCancelled = {
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isSyncing = false,
                    statusMessage = "Connexion annulée"
                )
            }
        )
    }

    fun signInWithGoogleAccount(profile: com.example.data.cloud.GoogleUserProfile) {
        prefs.edit()
            .putBoolean("google_signed_in", true)
            .putString("google_user_id", profile.id)
            .putString("google_display_name", profile.displayName)
            .putString("google_user_email", profile.email)
            .putString("google_photo_url", profile.photoUrl)
            .apply()

        _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
            isSignedIn = true,
            userProfile = profile,
            statusMessage = "Connecté : ${profile.displayName}"
        )
        showSnackbar("✓ Connecté avec le compte Google (${profile.email})")

        // Auto-sync with both Firebase and Drive
        syncWithFirebaseNow()
        backupToDriveNow()
    }

    fun signOutGoogleAccount() {
        googleAuthManager.signOut(viewModelScope) {
            prefs.edit()
                .putBoolean("google_signed_in", false)
                .remove("google_user_id")
                .remove("google_display_name")
                .remove("google_user_email")
                .remove("google_photo_url")
                .apply()

            _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                isSignedIn = false,
                userProfile = null,
                statusMessage = "Compte déconnecté"
            )
            showSnackbar("Compte Google déconnecté")
        }
    }

    fun syncWithFirebaseNow() {
        viewModelScope.launch {
            _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                isSyncing = true,
                statusMessage = "Synchronisation Firebase Firestore..."
            )
            val result = firestoreSyncManager.syncLocalToCloud(
                accounts = accounts.value,
                categories = categories.value,
                transactions = transactions.value,
                budgets = budgets.value,
                savingsGoals = savingsGoals.value,
                recurring = recurringTransactions.value
            )
            result.onSuccess { count ->
                val now = System.currentTimeMillis()
                prefs.edit().putLong("last_sync_timestamp", now).apply()
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isSyncing = false,
                    lastSyncTimestamp = now,
                    statusMessage = "✓ $count éléments sauvegardés sur Firebase Cloud",
                    isSuccess = true
                )
                showSnackbar("✓ $count éléments synchronisés dans Firebase Firestore !")
            }.onFailure { err ->
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isSyncing = false,
                    statusMessage = "Erreur Firebase : ${err.localizedMessage}",
                    isSuccess = false
                )
                showSnackbar("Erreur synchro Firebase : ${err.localizedMessage}")
            }
        }
    }

    fun restoreFromFirebaseNow() {
        viewModelScope.launch {
            _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                isSyncing = true,
                statusMessage = "Récupération depuis Firebase Cloud..."
            )
            val result = firestoreSyncManager.restoreFromCloud(repository)
            result.onSuccess { count ->
                val now = System.currentTimeMillis()
                prefs.edit().putLong("last_sync_timestamp", now).apply()
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isSyncing = false,
                    lastSyncTimestamp = now,
                    statusMessage = "✓ $count éléments récupérés depuis Firebase",
                    isSuccess = true
                )
                showSnackbar("✓ Données récupérées depuis Firebase ($count éléments) !")
            }.onFailure { err ->
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isSyncing = false,
                    statusMessage = "Erreur restauration Firebase : ${err.localizedMessage}",
                    isSuccess = false
                )
                showSnackbar("Échec restauration Firebase : ${err.localizedMessage}")
            }
        }
    }

    fun triggerBackgroundCloudSync() {
        viewModelScope.launch {
            try {
                if (firestoreSyncManager.isUserSignedIn) {
                    firestoreSyncManager.syncLocalToCloud(
                        accounts = accounts.value,
                        categories = categories.value,
                        transactions = transactions.value,
                        budgets = budgets.value,
                        savingsGoals = savingsGoals.value,
                        recurring = recurringTransactions.value
                    )
                }
            } catch (e: Exception) {
                // Background sync error ignored
            }
        }
    }

    fun backupToDriveNow() {
        viewModelScope.launch {
            _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                isSyncing = true,
                statusMessage = "Sauvegarde en cours vers Google Drive..."
            )
            try {
                val payload = repository.createFullBackupPayload(_selectedCurrency.value.code)
                val token = _cloudSyncStatus.value.userProfile?.idToken
                val result = driveBackupManager.uploadToDrive(payload, token)

                val now = System.currentTimeMillis()
                prefs.edit().putLong("last_sync_timestamp", now).apply()

                result.onSuccess { msg ->
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isSyncing = false,
                        lastSyncTimestamp = now,
                        statusMessage = msg,
                        isSuccess = true
                    )
                    showSnackbar("✓ Données sauvegardées sur Google Drive !")
                }.onFailure { err ->
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isSyncing = false,
                        statusMessage = "Échec : ${err.localizedMessage}",
                        isSuccess = false
                    )
                    showSnackbar("Erreur sauvegarde : ${err.localizedMessage}")
                }
            } catch (e: Exception) {
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isSyncing = false,
                    statusMessage = "Erreur : ${e.localizedMessage}",
                    isSuccess = false
                )
                showSnackbar("Erreur : ${e.localizedMessage}")
            }
        }
    }

    fun restoreFromDriveNow() {
        viewModelScope.launch {
            _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                isSyncing = true,
                statusMessage = "Récupération des données depuis Google Drive..."
            )
            try {
                val token = _cloudSyncStatus.value.userProfile?.idToken
                val result = driveBackupManager.downloadFromDrive(token)

                result.onSuccess { payload ->
                    repository.restoreFullBackupPayload(payload)
                    if (payload.appCurrency.isNotBlank()) {
                        setCurrency(AppCurrency.fromCode(payload.appCurrency))
                    }
                    val now = System.currentTimeMillis()
                    prefs.edit().putLong("last_sync_timestamp", now).apply()

                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isSyncing = false,
                        lastSyncTimestamp = now,
                        statusMessage = "Restauration terminée (${payload.transactions.size} transactions récupérées)",
                        isSuccess = true
                    )
                    showSnackbar("✓ Données récupérées et restaurées avec succès !")
                }.onFailure { err ->
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isSyncing = false,
                        statusMessage = "Erreur restauration : ${err.localizedMessage}",
                        isSuccess = false
                    )
                    showSnackbar("Échec restauration : ${err.localizedMessage}")
                }
            } catch (e: Exception) {
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isSyncing = false,
                    statusMessage = "Erreur : ${e.localizedMessage}",
                    isSuccess = false
                )
                showSnackbar("Erreur : ${e.localizedMessage}")
            }
        }
    }

    suspend fun getBackupJsonString(): String {
        val payload = repository.createFullBackupPayload(_selectedCurrency.value.code)
        driveBackupManager.saveLocalBackup(payload)
        return driveBackupManager.serializePayload(payload)
    }

    fun restoreFromJsonString(json: String) {
        viewModelScope.launch {
            try {
                val payload = driveBackupManager.deserializePayload(json)
                if (payload != null) {
                    repository.restoreFullBackupPayload(payload)
                    driveBackupManager.saveLocalBackup(payload)
                    if (payload.appCurrency.isNotBlank()) {
                        setCurrency(AppCurrency.fromCode(payload.appCurrency))
                    }
                    val now = System.currentTimeMillis()
                    prefs.edit().putLong("last_sync_timestamp", now).apply()
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        lastSyncTimestamp = now,
                        statusMessage = "Restauration manuelle terminée (${payload.transactions.size} transactions)",
                        isSuccess = true
                    )
                    showSnackbar("✓ ${payload.transactions.size} transactions et ${payload.accounts.size} comptes restaurés !")
                } else {
                    showSnackbar("Format de sauvegarde JSON invalide")
                }
            } catch (e: Exception) {
                showSnackbar("Erreur restauration : ${e.localizedMessage}")
            }
        }
    }
}
