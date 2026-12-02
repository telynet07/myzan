package com.example.data.repository

import com.example.data.db.MizanDatabase
import com.example.data.entity.AccountEntity
import com.example.data.entity.BudgetEntity
import com.example.data.entity.CategoryEntity
import com.example.data.entity.RecurringTransactionEntity
import com.example.data.entity.SavingsGoalEntity
import com.example.data.entity.TransactionEntity
import com.example.model.AccountWithBalance
import com.example.model.BudgetProgress
import com.example.model.BudgetStatus
import com.example.model.CategoryBudgetComparison
import com.example.model.CategorySpending
import com.example.model.CurrencyFormatter
import com.example.model.FinancialSummary
import com.example.model.InsightType
import com.example.model.SmartInsight
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.util.Calendar

class FinanceRepository(private val database: MizanDatabase) {
    private val accountDao = database.accountDao()
    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val budgetDao = database.budgetDao()
    private val savingsGoalDao = database.savingsGoalDao()
    private val recurringDao = database.recurringTransactionDao()

    val accounts: Flow<List<AccountEntity>> = accountDao.getAllAccounts()
    val categories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()
    val transactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactions()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.getAllBudgets()
    val savingsGoals: Flow<List<SavingsGoalEntity>> = savingsGoalDao.getAllGoals()
    val recurringTransactions: Flow<List<RecurringTransactionEntity>> = recurringDao.getAllRecurring()

    // --- Accounts & Balances Calculation ---
    fun calculateAccountBalances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): List<AccountWithBalance> {
        return accounts.map { account ->
            var balance = account.initialBalance
            var income = 0.0
            var expense = 0.0
            var transferIn = 0.0
            var transferOut = 0.0

            transactions.forEach { tx ->
                when (tx.type) {
                    "INCOME" -> {
                        if (tx.accountId == account.id) {
                            income += tx.amount
                            balance += tx.amount
                        }
                    }
                    "EXPENSE" -> {
                        if (tx.accountId == account.id) {
                            expense += tx.amount
                            balance -= tx.amount
                        }
                    }
                    "TRANSFER" -> {
                        if (tx.accountId == account.id) {
                            transferOut += tx.amount
                            balance -= tx.amount
                        }
                        if (tx.toAccountId == account.id) {
                            transferIn += tx.amount
                            balance += tx.amount
                        }
                    }
                }
            }

            AccountWithBalance(
                account = account,
                currentBalance = balance,
                incomeTotal = income,
                expenseTotal = expense,
                transferInTotal = transferIn,
                transferOutTotal = transferOut
            )
        }
    }

    // --- Financial Summary Calculation ---
    fun calculateSummary(
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        accounts: List<AccountEntity>,
        month: Int,
        year: Int,
        targetCurrency: String
    ): FinancialSummary {
        val balances = calculateAccountBalances(accounts, transactions)
        val totalBalanceInTarget = balances.sumOf { acc ->
            CurrencyFormatter.convert(acc.currentBalance, acc.account.currency, targetCurrency)
        }

        val monthTxs = transactions.filter { tx ->
            val cal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            (cal.get(Calendar.MONTH) + 1) == month && cal.get(Calendar.YEAR) == year
        }

        var incomeMonth = 0.0
        var expenseMonth = 0.0

        monthTxs.forEach { tx ->
            val convertedAmount = CurrencyFormatter.convert(tx.amount, tx.currency, targetCurrency)
            when (tx.type) {
                "INCOME" -> incomeMonth += convertedAmount
                "EXPENSE" -> expenseMonth += convertedAmount
            }
        }

        val netSavings = incomeMonth - expenseMonth

        val monthBudgets = budgets.filter { it.month == month && it.year == year }
        val totalBudget = monthBudgets.sumOf {
            CurrencyFormatter.convert(it.amount, it.currency, targetCurrency)
        }
        val remainingBudget = if (totalBudget > 0) (totalBudget - expenseMonth).coerceAtLeast(0.0) else 0.0
        val budgetPct = if (totalBudget > 0) ((expenseMonth / totalBudget) * 100).coerceAtLeast(0.0) else 0.0

        return FinancialSummary(
            totalBalance = totalBalanceInTarget,
            totalIncomeMonth = incomeMonth,
            totalExpenseMonth = expenseMonth,
            netSavingsMonth = netSavings,
            remainingBudget = remainingBudget,
            budgetPercentage = budgetPct
        )
    }

    // --- Category Breakdown Calculation ---
    fun calculateCategorySpending(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        month: Int,
        year: Int,
        targetCurrency: String
    ): List<CategorySpending> {
        val categoryMap = categories.associateBy { it.id }
        val monthExpenses = transactions.filter { tx ->
            val cal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            tx.type == "EXPENSE" &&
                    (cal.get(Calendar.MONTH) + 1) == month &&
                    cal.get(Calendar.YEAR) == year
        }

        val totalExpense = monthExpenses.sumOf {
            CurrencyFormatter.convert(it.amount, it.currency, targetCurrency)
        }

        val grouped = monthExpenses.groupBy { it.categoryId }

        return grouped.mapNotNull { (catId, txs) ->
            val cat = catId?.let { categoryMap[it] } ?: CategoryEntity(
                id = -1,
                name = "Autres",
                nameAr = "أخرى",
                type = "EXPENSE",
                iconName = "category",
                colorHex = "#64748B"
            )
            val spent = txs.sumOf { CurrencyFormatter.convert(it.amount, it.currency, targetCurrency) }
            val pct = if (totalExpense > 0) (spent / totalExpense) * 100.0 else 0.0
            CategorySpending(
                category = cat,
                amount = spent,
                percentage = pct,
                count = txs.size
            )
        }.sortedByDescending { it.amount }
    }

    // --- Budget Progress Calculation ---
    fun calculateBudgetProgress(
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        month: Int,
        year: Int,
        targetCurrency: String
    ): List<BudgetProgress> {
        val categoryMap = categories.associateBy { it.id }
        val monthExpenses = transactions.filter { tx ->
            val cal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            tx.type == "EXPENSE" &&
                    (cal.get(Calendar.MONTH) + 1) == month &&
                    cal.get(Calendar.YEAR) == year
        }

        return budgets.filter { it.month == month && it.year == year }.map { budget ->
            val cat = budget.categoryId?.let { categoryMap[it] }
            val relevantExpenses = if (budget.categoryId == null) {
                monthExpenses
            } else {
                monthExpenses.filter { it.categoryId == budget.categoryId }
            }

            val spent = relevantExpenses.sumOf {
                CurrencyFormatter.convert(it.amount, it.currency, targetCurrency)
            }
            val budgetAmount = CurrencyFormatter.convert(budget.amount, budget.currency, targetCurrency)
            val remaining = budgetAmount - spent
            val pct = if (budgetAmount > 0) (spent / budgetAmount) * 100.0 else 0.0

            val status = when {
                pct >= 100.0 -> BudgetStatus.EXCEEDED
                pct >= 90.0 -> BudgetStatus.WARNING_90
                pct >= 80.0 -> BudgetStatus.WARNING_80
                else -> BudgetStatus.SAFE
            }

            BudgetProgress(
                budget = budget,
                category = cat,
                spentAmount = spent,
                remainingAmount = remaining,
                percentage = pct,
                status = status,
                convertedBudgetAmount = budgetAmount
            )
        }
    }

    /**
     * Defines or updates a monthly budget limit for a category in Room database.
     * If a budget for this category and month/year already exists, it is updated.
     * Otherwise, a new record is created.
     */
    suspend fun defineCategoryBudget(
        categoryId: Long?,
        name: String,
        amount: Double,
        month: Int,
        year: Int,
        currency: String = "MAD",
        periodType: String = "MONTHLY",
        rolloverEnabled: Boolean = false
    ): Long {
        val existing = budgetDao.findBudgetForCategory(categoryId, month, year)
        return if (existing != null) {
            val updated = existing.copy(
                name = name,
                amount = amount,
                currency = currency,
                periodType = periodType,
                rolloverEnabled = rolloverEnabled
            )
            budgetDao.updateBudget(updated)
            existing.id
        } else {
            val newBudget = BudgetEntity(
                name = name,
                categoryId = categoryId,
                amount = amount,
                currency = currency,
                periodType = periodType,
                month = month,
                year = year,
                rolloverEnabled = rolloverEnabled
            )
            budgetDao.insertBudget(newBudget)
        }
    }

    /**
     * Compares defined monthly budgets per category against actual spending from Room database.
     * Returns a reactive Flow of comparison records containing limits, actual spending,
     * remaining balance, consumption percentage, and alert status.
     */
    fun compareBudgetsAgainstActualSpending(
        month: Int,
        year: Int,
        targetCurrency: String = "MAD"
    ): Flow<List<CategoryBudgetComparison>> {
        return combine(
            budgetDao.getBudgetsForMonth(month, year),
            transactionDao.getAllTransactions(),
            categoryDao.getAllCategories()
        ) { budgets, transactions, categories ->
            val categoryMap = categories.associateBy { it.id }

            val monthExpenses = transactions.filter { tx ->
                val cal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                tx.type == "EXPENSE" &&
                        (cal.get(Calendar.MONTH) + 1) == month &&
                        cal.get(Calendar.YEAR) == year
            }

            budgets.map { budget ->
                val cat = budget.categoryId?.let { categoryMap[it] }
                val catName = cat?.name ?: budget.name
                val catNameAr = cat?.nameAr ?: budget.name

                val relevantExpenses = if (budget.categoryId == null) {
                    monthExpenses
                } else {
                    monthExpenses.filter { it.categoryId == budget.categoryId }
                }

                val actualSpent = relevantExpenses.sumOf {
                    CurrencyFormatter.convert(it.amount, it.currency, targetCurrency)
                }
                val limit = CurrencyFormatter.convert(budget.amount, budget.currency, targetCurrency)
                val remaining = limit - actualSpent
                val consumptionPct = if (limit > 0) (actualSpent / limit) * 100.0 else 0.0

                val status = when {
                    consumptionPct >= 100.0 -> BudgetStatus.EXCEEDED
                    consumptionPct >= 90.0 -> BudgetStatus.WARNING_90
                    consumptionPct >= 80.0 -> BudgetStatus.WARNING_80
                    else -> BudgetStatus.SAFE
                }

                CategoryBudgetComparison(
                    categoryId = budget.categoryId,
                    categoryName = catName,
                    categoryNameAr = catNameAr,
                    budgetId = budget.id,
                    budgetLimit = limit,
                    actualSpending = actualSpent,
                    remainingAmount = remaining,
                    consumptionPercentage = consumptionPct,
                    isOverBudget = actualSpent > limit,
                    status = status,
                    currency = targetCurrency
                )
            }
        }
    }

    // --- Smart Financial Insights ---
    fun generateInsights(
        currentMonthTxs: List<TransactionEntity>,
        previousMonthTxs: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        categories: List<CategoryEntity>,
        currency: String
    ): List<SmartInsight> {
        val insights = mutableListOf<SmartInsight>()
        val categoryMap = categories.associateBy { it.id }

        val curExpenses = currentMonthTxs.filter { it.type == "EXPENSE" }
        val prevExpenses = previousMonthTxs.filter { it.type == "EXPENSE" }

        val curTotal = curExpenses.sumOf { CurrencyFormatter.convert(it.amount, it.currency, currency) }
        val prevTotal = prevExpenses.sumOf { CurrencyFormatter.convert(it.amount, it.currency, currency) }

        // 1. Overall monthly comparison
        if (prevTotal > 0 && curTotal > 0) {
            val diff = curTotal - prevTotal
            val pctChange = ((diff / prevTotal) * 100).toInt()
            if (pctChange > 10) {
                insights.add(
                    SmartInsight(
                        id = "spend_increase",
                        titleFr = "Hausse des dépenses",
                        titleAr = "ارتفاع المصاريف",
                        messageFr = "Vos dépenses globales ont augmenté de $pctChange% par rapport au mois dernier.",
                        messageAr = "زادت مصاريفك الإجمالية بنسبة $pctChange% مقارنة بالشهر السابق.",
                        type = InsightType.WARNING,
                        metric = "+$pctChange%"
                    )
                )
            } else if (pctChange < -10) {
                insights.add(
                    SmartInsight(
                        id = "spend_decrease",
                        titleFr = "Économies réalisées",
                        titleAr = "توفير مالي محقق",
                        messageFr = "Bravo ! Vous avez dépensé ${-pctChange}% de moins que le mois précédent.",
                        messageAr = "أحسنت! لقد أنفقت ${-pctChange}% أقل من الشهر السابق.",
                        type = InsightType.SUCCESS,
                        metric = "$pctChange%"
                    )
                )
            }
        }

        // 2. Top spending category
        val curGrouped = curExpenses.groupBy { it.categoryId }
        val topCategory = curGrouped.maxByOrNull { entry ->
            entry.value.sumOf { CurrencyFormatter.convert(it.amount, it.currency, currency) }
        }
        if (topCategory != null && curTotal > 0) {
            val cat = topCategory.key?.let { categoryMap[it] }
            val catTotal = topCategory.value.sumOf { CurrencyFormatter.convert(it.amount, it.currency, currency) }
            val catPct = ((catTotal / curTotal) * 100).toInt()
            val catNameFr = cat?.name ?: "Autres"
            val catNameAr = cat?.nameAr ?: "أخرى"
            insights.add(
                SmartInsight(
                    id = "top_category",
                    titleFr = "Poste de dépense principal",
                    titleAr = "أكبر بند للمصاريف",
                    messageFr = "Votre catégorie la plus coûteuse est « $catNameFr » ($catPct% du total).",
                    messageAr = "الفئة الأكثر إنفاقاً هي « $catNameAr » ($catPct% من المجموع).",
                    type = InsightType.INFO,
                    metric = "$catPct%"
                )
            )
        }

        // 3. Budget alerts (> 80% or Exceeded)
        budgets.forEach { b ->
            val cat = b.categoryId?.let { categoryMap[it] }
            val relevant = if (b.categoryId == null) curExpenses else curExpenses.filter { it.categoryId == b.categoryId }
            val spent = relevant.sumOf { CurrencyFormatter.convert(it.amount, it.currency, currency) }
            val limit = CurrencyFormatter.convert(b.amount, b.currency, currency)
            if (limit > 0) {
                val pct = (spent / limit) * 100
                val bName = cat?.name ?: b.name
                val bNameAr = cat?.nameAr ?: b.name
                if (pct >= 100) {
                    insights.add(
                        SmartInsight(
                            id = "budget_exceeded_${b.id}",
                            titleFr = "Budget Dépassé : $bName",
                            titleAr = "تجاوز الميزانية : $bNameAr",
                            messageFr = "Le budget a atteint ${pct.toInt()}% du plafond alloué (${CurrencyFormatter.format(spent, currency)} / ${CurrencyFormatter.format(limit, currency)}).",
                            messageAr = "وصلت الميزانية إلى ${pct.toInt()}% من السقف المحدد.",
                            type = InsightType.ALERT,
                            metric = "${pct.toInt()}%"
                        )
                    )
                } else if (pct >= 80) {
                    insights.add(
                        SmartInsight(
                            id = "budget_warn_${b.id}",
                            titleFr = "Alerte Budget : $bName",
                            titleAr = "تنبيه الميزانية : $bNameAr",
                            messageFr = "Vous avez consommé ${pct.toInt()}% du budget de cette catégorie.",
                            messageAr = "لقد استهلكت ${pct.toInt()}% من ميزانية هذه الفئة.",
                            type = InsightType.WARNING,
                            metric = "${pct.toInt()}%"
                        )
                    )
                }
            }
        }

        return insights
    }

    // --- Safety Checks & Foreign Key Guarantee ---
    suspend fun hasData(): Boolean = accountDao.getAccountCount() > 0

    suspend fun ensureValidAccountId(requestedAccountId: Long): Long {
        if (requestedAccountId > 0) {
            val existing = accountDao.getAccountById(requestedAccountId)
            if (existing != null) return requestedAccountId
        }
        val firstAccount = accountDao.getAccountList().firstOrNull()
        if (firstAccount != null) return firstAccount.id

        // Create a fallback default account so foreign key constraint is NEVER violated
        val defaultAccount = AccountEntity(
            name = "Compte Courant",
            type = "CHECKING",
            currency = "MAD",
            initialBalance = 0.0,
            colorHex = "#2563EB"
        )
        return accountDao.insertAccount(defaultAccount)
    }

    // --- CRUD Operations ---
    suspend fun insertTransaction(tx: TransactionEntity): Long {
        val validAccId = ensureValidAccountId(tx.accountId)
        val validToAccId = tx.toAccountId?.let { ensureValidAccountId(it) }
        val safeTx = tx.copy(accountId = validAccId, toAccountId = validToAccId)
        return transactionDao.insertTransaction(safeTx)
    }

    suspend fun insertTransactions(txs: List<TransactionEntity>) {
        if (txs.isEmpty()) return
        val safeList = txs.map { tx ->
            val validAccId = ensureValidAccountId(tx.accountId)
            val validToAccId = tx.toAccountId?.let { ensureValidAccountId(it) }
            tx.copy(accountId = validAccId, toAccountId = validToAccId)
        }
        transactionDao.insertTransactions(safeList)
    }

    suspend fun updateTransaction(tx: TransactionEntity) {
        val validAccId = ensureValidAccountId(tx.accountId)
        val validToAccId = tx.toAccountId?.let { ensureValidAccountId(it) }
        transactionDao.updateTransaction(tx.copy(accountId = validAccId, toAccountId = validToAccId))
    }

    suspend fun deleteTransaction(tx: TransactionEntity) = transactionDao.deleteTransaction(tx)
    suspend fun deleteTransactionById(id: Long) = transactionDao.deleteById(id)

    suspend fun insertAccount(account: AccountEntity): Long = accountDao.insertAccount(account)
    suspend fun updateAccount(account: AccountEntity) = accountDao.updateAccount(account)
    suspend fun deleteAccount(account: AccountEntity) = accountDao.deleteAccount(account)

    suspend fun insertCategory(category: CategoryEntity): Long = categoryDao.insertCategory(category)
    suspend fun updateCategory(category: CategoryEntity) = categoryDao.updateCategory(category)
    suspend fun deleteCategory(category: CategoryEntity) = categoryDao.deleteCategory(category)

    suspend fun insertBudget(budget: BudgetEntity): Long = budgetDao.insertBudget(budget)
    suspend fun updateBudget(budget: BudgetEntity) = budgetDao.updateBudget(budget)
    suspend fun deleteBudget(budget: BudgetEntity) = budgetDao.deleteBudget(budget)

    suspend fun insertSavingsGoal(goal: SavingsGoalEntity): Long = savingsGoalDao.insertGoal(goal)
    suspend fun updateSavingsGoal(goal: SavingsGoalEntity) = savingsGoalDao.updateGoal(goal)
    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity) = savingsGoalDao.deleteGoal(goal)

    suspend fun contributeToSavingsGoal(goal: SavingsGoalEntity, amount: Double) {
        val updated = goal.copy(currentAmount = (goal.currentAmount + amount).coerceAtLeast(0.0))
        savingsGoalDao.updateGoal(updated)
    }

    suspend fun insertRecurring(recurring: RecurringTransactionEntity): Long = recurringDao.insertRecurring(recurring)
    suspend fun updateRecurring(recurring: RecurringTransactionEntity) = recurringDao.updateRecurring(recurring)
    suspend fun deleteRecurring(recurring: RecurringTransactionEntity) = recurringDao.deleteRecurring(recurring)
    suspend fun deleteRecurringById(id: Long) = recurringDao.deleteById(id)
    suspend fun toggleRecurringActive(id: Long, isActive: Boolean) = recurringDao.updateActiveStatus(id, isActive)

    /**
     * Calculates the subsequent occurrence timestamp based on interval frequency.
     */
    fun calculateNextOccurrence(fromMillis: Long, frequency: String): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = fromMillis }
        when (frequency.uppercase()) {
            "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, 1)
            "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            "MONTHLY" -> cal.add(Calendar.MONTH, 1)
            "QUARTERLY" -> cal.add(Calendar.MONTH, 3)
            "YEARLY" -> cal.add(Calendar.YEAR, 1)
            else -> cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    /**
     * Checks all active recurring transactions and generates corresponding Transaction records
     * for any whose nextOccurrence is <= now, then advances their schedule.
     */
    suspend fun processDueRecurringTransactions(now: Long = System.currentTimeMillis()): List<TransactionEntity> {
        val activeRecurring = recurringDao.getActiveRecurring()
        val generatedTransactions = mutableListOf<TransactionEntity>()

        activeRecurring.forEach { recurring ->
            if (recurring.nextOccurrence <= now) {
                var currentOccurrence = recurring.nextOccurrence
                var safetyCount = 0

                // Generate transactions for past due occurrences (capped at 12 to prevent infinite loop on ancient dates)
                while (currentOccurrence <= now && safetyCount < 12) {
                    val tx = TransactionEntity(
                        type = recurring.type,
                        amount = recurring.amount,
                        currency = recurring.currency,
                        accountId = recurring.accountId,
                        categoryId = recurring.categoryId,
                        timestamp = currentOccurrence,
                        description = "[Récurrent] ${recurring.title}",
                        paymentMethod = if (recurring.type == "INCOME") "TRANSFER" else "CARD",
                        merchant = recurring.title,
                        notes = if (recurring.notes.isNotBlank()) recurring.notes else "Exécution automatique (${recurring.frequency})"
                    )
                    val id = insertTransaction(tx)
                    generatedTransactions.add(tx.copy(id = id))

                    currentOccurrence = calculateNextOccurrence(currentOccurrence, recurring.frequency)
                    safetyCount++
                }

                recurringDao.updateRecurring(
                    recurring.copy(
                        nextOccurrence = currentOccurrence,
                        lastExecuted = now
                    )
                )
            }
        }

        return generatedTransactions
    }

    suspend fun executeRecurringTransaction(recurring: RecurringTransactionEntity) {
        val now = System.currentTimeMillis()
        val tx = TransactionEntity(
            type = recurring.type,
            amount = recurring.amount,
            currency = recurring.currency,
            accountId = recurring.accountId,
            categoryId = recurring.categoryId,
            timestamp = now,
            description = "[Récurrent] ${recurring.title}",
            paymentMethod = if (recurring.type == "INCOME") "TRANSFER" else "CARD",
            merchant = recurring.title,
            notes = if (recurring.notes.isNotBlank()) recurring.notes else "Exécution manuelle (${recurring.frequency})"
        )
        insertTransaction(tx)

        // Advance next occurrence based on frequency
        val nextDate = calculateNextOccurrence(recurring.nextOccurrence, recurring.frequency)
        recurringDao.updateRecurring(
            recurring.copy(
                nextOccurrence = nextDate,
                lastExecuted = now
            )
        )
    }

    // --- CSV Export Generation ---
    fun generateTransactionsCsv(
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>
    ): String = Companion.generateTransactionsCsv(transactions, accounts, categories)

    fun generateCsvExport(
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>
    ): String = Companion.generateTransactionsCsv(transactions, accounts, categories)

    fun generateBudgetsCsv(
        budgets: List<BudgetEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity> = emptyList(),
        targetCurrency: String = "MAD"
    ): String = Companion.generateBudgetsCsv(budgets, categories, transactions, targetCurrency)

    fun generateUnifiedReportCsv(
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        targetCurrency: String = "MAD"
    ): String = Companion.generateUnifiedReportCsv(transactions, budgets, accounts, categories, targetCurrency)

    companion object {
        fun escapeCsv(value: String): String {
            return "\"${value.replace("\"", "\"\"")}\""
        }

        /**
         * Generates a standard CSV representation of all transactions.
         */
        fun generateTransactionsCsv(
            transactions: List<TransactionEntity>,
            accounts: List<AccountEntity>,
            categories: List<CategoryEntity>
        ): String {
            val accountMap = accounts.associateBy { it.id }
            val categoryMap = categories.associateBy { it.id }

            val sb = StringBuilder()
            sb.append("ID,Date,Type,Compte,Compte_Destination,Categorie,Montant,Devise,Description,Mode_Paiement,Commercant,Notes\n")

            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)

            transactions.forEach { tx ->
                val dateStr = sdf.format(java.util.Date(tx.timestamp))
                val accName = accountMap[tx.accountId]?.name ?: "Inconnu"
                val toAccName = tx.toAccountId?.let { accountMap[it]?.name } ?: ""
                val catName = tx.categoryId?.let { categoryMap[it]?.name } ?: ""

                sb.append("${tx.id},")
                sb.append("${escapeCsv(dateStr)},")
                sb.append("${escapeCsv(tx.type)},")
                sb.append("${escapeCsv(accName)},")
                sb.append("${escapeCsv(toAccName)},")
                sb.append("${escapeCsv(catName)},")
                sb.append(String.format(java.util.Locale.US, "%.2f", tx.amount)).append(",")
                sb.append("${escapeCsv(tx.currency)},")
                sb.append("${escapeCsv(tx.description)},")
                sb.append("${escapeCsv(tx.paymentMethod)},")
                sb.append("${escapeCsv(tx.merchant)},")
                sb.append("${escapeCsv(tx.notes)}\n")
            }

            return sb.toString()
        }

        /**
         * Generates a CSV representation of defined budgets with limits and actual spending comparisons.
         */
        fun generateBudgetsCsv(
            budgets: List<BudgetEntity>,
            categories: List<CategoryEntity>,
            transactions: List<TransactionEntity> = emptyList(),
            targetCurrency: String = "MAD"
        ): String {
            val categoryMap = categories.associateBy { it.id }
            val sb = StringBuilder()
            sb.append("ID,Nom_Budget,Categorie,Montant_Plafond,Devise,Type_Periode,Mois,Annee,Depenses_Reelles,Reste,Pourcentage_Consomme,Statut,Report_Actif\n")

            budgets.forEach { budget ->
                val cat = budget.categoryId?.let { categoryMap[it] }
                val catName = cat?.name ?: "Toutes catégories"

                // Compute actual expenses for this budget's specific month/year if transactions provided
                val monthExpenses = transactions.filter { tx ->
                    val cal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                    tx.type == "EXPENSE" &&
                            (cal.get(Calendar.MONTH) + 1) == budget.month &&
                            cal.get(Calendar.YEAR) == budget.year &&
                            (budget.categoryId == null || tx.categoryId == budget.categoryId)
                }
                val actualSpent = monthExpenses.sumOf {
                    CurrencyFormatter.convert(it.amount, it.currency, budget.currency)
                }
                val remaining = budget.amount - actualSpent
                val consumptionPct = if (budget.amount > 0) (actualSpent / budget.amount) * 100.0 else 0.0
                val status = when {
                    consumptionPct >= 100.0 -> "DEPASSE"
                    consumptionPct >= 90.0 -> "ALERTE_90%"
                    consumptionPct >= 80.0 -> "ALERTE_80%"
                    else -> "NORMAL"
                }

                sb.append("${budget.id},")
                sb.append("${escapeCsv(budget.name)},")
                sb.append("${escapeCsv(catName)},")
                sb.append(String.format(java.util.Locale.US, "%.2f", budget.amount)).append(",")
                sb.append("${escapeCsv(budget.currency)},")
                sb.append("${escapeCsv(budget.periodType)},")
                sb.append("${budget.month},")
                sb.append("${budget.year},")
                sb.append(String.format(java.util.Locale.US, "%.2f", actualSpent)).append(",")
                sb.append(String.format(java.util.Locale.US, "%.2f", remaining)).append(",")
                sb.append(String.format(java.util.Locale.US, "%.1f%%", consumptionPct)).append(",")
                sb.append("${escapeCsv(status)},")
                sb.append("${if (budget.rolloverEnabled) "OUI" else "NON"}\n")
            }

            return sb.toString()
        }

        /**
         * Generates a complete unified CSV financial report containing:
         * 1. Overview and summary metrics
         * 2. Budgets and spending limits
         * 3. Complete transaction log
         */
        fun generateUnifiedReportCsv(
            transactions: List<TransactionEntity>,
            budgets: List<BudgetEntity>,
            accounts: List<AccountEntity>,
            categories: List<CategoryEntity>,
            targetCurrency: String = "MAD"
        ): String {
            val cal = Calendar.getInstance()
            val curMonth = cal.get(Calendar.MONTH) + 1
            val curYear = cal.get(Calendar.YEAR)
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)

            var incomeMonth = 0.0
            var expenseMonth = 0.0
            transactions.filter { tx ->
                val c = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                (c.get(Calendar.MONTH) + 1) == curMonth && c.get(Calendar.YEAR) == curYear
            }.forEach { tx ->
                val amt = CurrencyFormatter.convert(tx.amount, tx.currency, targetCurrency)
                when (tx.type) {
                    "INCOME" -> incomeMonth += amt
                    "EXPENSE" -> expenseMonth += amt
                }
            }
            val netSavings = incomeMonth - expenseMonth

            val monthBudgets = budgets.filter { it.month == curMonth && it.year == curYear }
            val totalBudget = monthBudgets.sumOf { CurrencyFormatter.convert(it.amount, it.currency, targetCurrency) }

            val sb = StringBuilder()
            sb.append("# ====================================================================\n")
            sb.append("# MIZAN FINANCE - RAPPORT FINANCIER COMPLET\n")
            sb.append("# Date d'exportation: ${sdf.format(java.util.Date())}\n")
            sb.append("# Devise de référence: $targetCurrency\n")
            sb.append("# ====================================================================\n\n")

            // 1. Summary Section
            sb.append("# --- 1. SYNTHESE FINANCIERE GLOBALE ---\n")
            sb.append("Revenus_Mois,Depenses_Mois,Epargne_Nette,Budget_Plafond_Total,Taux_Epargne\n")
            val savingsRate = if (incomeMonth > 0) ((netSavings / incomeMonth) * 100).coerceAtLeast(0.0) else 0.0
            sb.append(String.format(java.util.Locale.US, "%.2f", incomeMonth)).append(",")
            sb.append(String.format(java.util.Locale.US, "%.2f", expenseMonth)).append(",")
            sb.append(String.format(java.util.Locale.US, "%.2f", netSavings)).append(",")
            sb.append(String.format(java.util.Locale.US, "%.2f", totalBudget)).append(",")
            sb.append(String.format(java.util.Locale.US, "%.1f%%", savingsRate)).append("\n\n")

            // 2. Budgets Section
            sb.append("# --- 2. PLAFONDS ET OBJECTIFS BUDGETAIRES ---\n")
            sb.append(generateBudgetsCsv(budgets, categories, transactions, targetCurrency))
            sb.append("\n")

            // 3. Transactions Section
            sb.append("# --- 3. JOURNAL DES OPERATIONS ET TRANSACTIONS ---\n")
            sb.append(generateTransactionsCsv(transactions, accounts, categories))

            return sb.toString()
        }
    }



    // --- Default Categories & Clean Starter Setup ---
    private fun buildDefaultCategories(): List<CategoryEntity> = listOf(
        CategoryEntity(1, "Alimentation", "التغذية", "EXPENSE", "shopping_cart", "#10B981", true),
        CategoryEntity(2, "Restaurant & Café", "مطاعم ومقاهي", "EXPENSE", "restaurant", "#F59E0B", true),
        CategoryEntity(3, "Transport & Taxi", "المواصلات", "EXPENSE", "directions_car", "#3B82F6", true),
        CategoryEntity(4, "Carburant", "الوقود", "EXPENSE", "local_gas_station", "#EF4444", true),
        CategoryEntity(5, "Logement & Loyer", "السكن والإيجار", "EXPENSE", "home", "#8B5CF6", true),
        CategoryEntity(6, "Factures (Eau/Élec)", "فواتير الماء والكهرباء", "EXPENSE", "bolt", "#EC4899", true),
        CategoryEntity(7, "Internet & Mobile", "الإنترنت والهاتف", "EXPENSE", "wifi", "#06B6D4", true),
        CategoryEntity(8, "Santé & Pharmacie", "الصحة والصيدلية", "EXPENSE", "local_pharmacy", "#14B8A6", true),
        CategoryEntity(9, "Loisirs & Sorties", "الترفيه والأنشطة", "EXPENSE", "sports_esports", "#84CC16", true),
        CategoryEntity(10, "Shopping & Vêtements", "التسوق والملابس", "EXPENSE", "checkroom", "#F97316", true),
        CategoryEntity(11, "Abonnements", "الاشتراكات", "EXPENSE", "subscriptions", "#6366F1", true),
        CategoryEntity(12, "Salaire Mensuel", "الراتب الشهري", "INCOME", "payments", "#16A34A", true),
        CategoryEntity(13, "Freelance & Projets", "العمل الحر", "INCOME", "laptop_mac", "#0D9488", true),
        CategoryEntity(14, "Commerce & Ventes", "التجارة والمبيعات", "INCOME", "storefront", "#D97706", true),
        CategoryEntity(15, "Investissements", "الاستثمارات", "INCOME", "trending_up", "#059669", true)
    )

    suspend fun ensureDefaultCategories() {
        val existingCats = categoryDao.getAllCategories().first()
        if (existingCats.isEmpty()) {
            categoryDao.insertCategories(buildDefaultCategories())
        }
    }

    suspend fun ensureCleanStarterData() {
        ensureDefaultCategories()
        if (accountDao.getAccountCount() == 0) {
            accountDao.insertAccount(
                AccountEntity(
                    id = 1,
                    name = "Compte Principal",
                    type = "CHECKING",
                    currency = "MAD",
                    initialBalance = 0.0,
                    colorHex = "#2563EB"
                )
            )
        }
    }

    suspend fun resetAllData() {
        transactionDao.deleteAll()
        budgetDao.deleteAll()
        savingsGoalDao.deleteAll()
        recurringDao.deleteAll()
        categoryDao.deleteAll()
        accountDao.deleteAll()
    }

    suspend fun resetToCleanSlate() {
        resetAllData()
        ensureCleanStarterData()
    }

    suspend fun cleanLegacyDemoData() {
        val demoTxDescriptions = setOf(
            "Salaire du mois",
            "Loyer appartement",
            "Courses Marjane",
            "Plein Carburant Total",
            "Dîner Restaurant La Grillade",
            "Facture Lydec Eau & Électricité",
            "Abonnement Fibre IAM",
            "Épargne mensuelle vers compte épargne",
            "Mission Freelance UI/UX",
            "Médicaments & Vitamines",
            "Cinéma Megarama & Popcorn",
            "Retrait GAB pour dépenses courantes"
        )
        val existingTxs = transactionDao.getAllTransactions().first()
        existingTxs.filter { it.description in demoTxDescriptions }
            .forEach { transactionDao.deleteTransaction(it) }

        val demoBudgets = mapOf(
            "Budget Global Mensuel" to 14000.0,
            "Alimentation" to 2800.0,
            "Restaurant & Café" to 800.0,
            "Transport & Carburant" to 1200.0,
            "Loisirs & Sorties" to 600.0
        )
        val existingBudgets = budgetDao.getAllBudgets().first()
        existingBudgets.filter { demoBudgets[it.name] == it.amount }
            .forEach { budgetDao.deleteBudget(it) }

        val demoGoals = mapOf(
            "Fonds d'urgence (6 mois)" to 50000.0,
            "Voyage en Famille" to 18000.0,
            "Nouveau MacBook Pro" to 22000.0
        )
        val existingGoals = savingsGoalDao.getAllGoals().first()
        existingGoals.filter { demoGoals[it.name] == it.targetAmount }
            .forEach { savingsGoalDao.deleteGoal(it) }

        val demoRecurringTitles = mapOf(
            "Salaire Mensuel" to 16500.0,
            "Loyer Appartement" to 4200.0,
            "Abonnement Fibre Optique Maroc Telecom" to 349.0,
            "Abonnements Netflix & Spotify" to 160.0,
            "Courses & Provisions Hebdomadaires" to 650.0,
            "Abonnement Salle de Sport CityClub" to 250.0,
            "Café & Petit-déjeuner Quotidien" to 25.0
        )
        val existingRecurring = recurringDao.getAllRecurring().first()
        existingRecurring.filter { demoRecurringTitles[it.title] == it.amount }
            .forEach { recurringDao.deleteRecurring(it) }

        val remainingTxs = transactionDao.getAllTransactions().first()
        val referencedAccIds = buildSet {
            remainingTxs.forEach {
                add(it.accountId)
                it.toAccountId?.let { toId -> add(toId) }
            }
        }
        val demoAccounts = mapOf(
            "Compte Courant Attijariwafa" to 15000.0,
            "Portefeuille Espèces" to 1200.0,
            "Compte Épargne Sécurisé" to 45000.0,
            "Carte Visa Gold" to 0.0
        )
        val existingAccounts = accountDao.getAccountList()
        existingAccounts
            .filter { demoAccounts[it.name] == it.initialBalance && it.id !in referencedAccIds }
            .forEach { accountDao.deleteAccount(it) }

        ensureCleanStarterData()
    }

    suspend fun seedDemoData(forceReset: Boolean = false) {
        if (!forceReset && hasData()) {
            return // Guard: Never overwrite or wipe existing user data!
        }
        if (forceReset) {
            resetAllData()
        }

        // 1. Accounts
        val accChecking = AccountEntity(
            id = 1,
            name = "Compte Courant Attijariwafa",
            type = "CHECKING",
            currency = "MAD",
            initialBalance = 15000.0,
            colorHex = "#0D5C3A"
        )
        val accCash = AccountEntity(
            id = 2,
            name = "Portefeuille Espèces",
            type = "CASH",
            currency = "MAD",
            initialBalance = 1200.0,
            colorHex = "#16A34A"
        )
        val accSavings = AccountEntity(
            id = 3,
            name = "Compte Épargne Sécurisé",
            type = "SAVINGS",
            currency = "MAD",
            initialBalance = 45000.0,
            colorHex = "#2563EB"
        )
        val accCard = AccountEntity(
            id = 4,
            name = "Carte Visa Gold",
            type = "CARD",
            currency = "MAD",
            initialBalance = 0.0,
            colorHex = "#D4A017"
        )
        accountDao.insertAccounts(listOf(accChecking, accCash, accSavings, accCard))

        // 2. Categories
        val defaultCats = listOf(
            CategoryEntity(1, "Alimentation", "التغذية", "EXPENSE", "shopping_cart", "#10B981", true),
            CategoryEntity(2, "Restaurant & Café", "مطاعم ومقاهي", "EXPENSE", "restaurant", "#F59E0B", true),
            CategoryEntity(3, "Transport & Taxi", "المواصلات", "EXPENSE", "directions_car", "#3B82F6", true),
            CategoryEntity(4, "Carburant", "الوقود", "EXPENSE", "local_gas_station", "#EF4444", true),
            CategoryEntity(5, "Logement & Loyer", "السكن والإيجار", "EXPENSE", "home", "#8B5CF6", true),
            CategoryEntity(6, "Factures (Eau/Élec)", "فواتير الماء والكهرباء", "EXPENSE", "bolt", "#EC4899", true),
            CategoryEntity(7, "Internet & Mobile", "الإنترنت والهاتف", "EXPENSE", "wifi", "#06B6D4", true),
            CategoryEntity(8, "Santé & Pharmacie", "الصحة والصيدلية", "EXPENSE", "local_pharmacy", "#14B8A6", true),
            CategoryEntity(9, "Loisirs & Sorties", "الترفيه والأنشطة", "EXPENSE", "sports_esports", "#84CC16", true),
            CategoryEntity(10, "Shopping & Vêtements", "التسوق والملابس", "EXPENSE", "checkroom", "#F97316", true),
            CategoryEntity(11, "Abonnements", "الاشتراكات", "EXPENSE", "subscriptions", "#6366F1", true),
            CategoryEntity(12, "Salaire Mensuel", "الراتب الشهري", "INCOME", "payments", "#16A34A", true),
            CategoryEntity(13, "Freelance & Projets", "العمل الحر", "INCOME", "laptop_mac", "#0D9488", true),
            CategoryEntity(14, "Commerce & Ventes", "التجارة والمبيعات", "INCOME", "storefront", "#D97706", true),
            CategoryEntity(15, "Investissements", "الاستثمارات", "INCOME", "trending_up", "#059669", true)
        )
        categoryDao.insertCategories(defaultCats)

        val cal = Calendar.getInstance()
        val currentMonth = cal.get(Calendar.MONTH) + 1
        val currentYear = cal.get(Calendar.YEAR)

        // 3. Budgets for current month
        val demoBudgets = listOf(
            BudgetEntity(1, "Budget Global Mensuel", null, 14000.0, "MAD", "MONTHLY", currentMonth, currentYear),
            BudgetEntity(2, "Alimentation", 1, 2800.0, "MAD", "MONTHLY", currentMonth, currentYear),
            BudgetEntity(3, "Restaurant & Café", 2, 800.0, "MAD", "MONTHLY", currentMonth, currentYear),
            BudgetEntity(4, "Transport & Carburant", 4, 1200.0, "MAD", "MONTHLY", currentMonth, currentYear),
            BudgetEntity(5, "Loisirs & Sorties", 9, 600.0, "MAD", "MONTHLY", currentMonth, currentYear)
        )
        budgetDao.insertBudgets(demoBudgets)

        // 4. Savings Goals
        val demoGoals = listOf(
            SavingsGoalEntity(
                id = 1,
                name = "Fonds d'urgence (6 mois)",
                targetAmount = 50000.0,
                currentAmount = 35000.0,
                targetDate = System.currentTimeMillis() + (120L * 24 * 3600 * 1000),
                currency = "MAD",
                associatedAccountId = 3,
                notes = "Sécurité financière en cas d'imprévu"
            ),
            SavingsGoalEntity(
                id = 2,
                name = "Voyage en Famille",
                targetAmount = 18000.0,
                currentAmount = 12500.0,
                targetDate = System.currentTimeMillis() + (75L * 24 * 3600 * 1000),
                currency = "MAD",
                associatedAccountId = 3,
                notes = "Vacances d'été"
            ),
            SavingsGoalEntity(
                id = 3,
                name = "Nouveau MacBook Pro",
                targetAmount = 22000.0,
                currentAmount = 8000.0,
                targetDate = System.currentTimeMillis() + (150L * 24 * 3600 * 1000),
                currency = "MAD",
                associatedAccountId = 1,
                notes = "Outil de travail et projets freelance"
            )
        )
        savingsGoalDao.insertGoals(demoGoals)

        // 5. Recurring Transactions (Fixed expenses, subscriptions, regular income)
        val demoRecurring = listOf(
            RecurringTransactionEntity(
                id = 1,
                title = "Salaire Mensuel",
                type = "INCOME",
                amount = 16500.0,
                currency = "MAD",
                accountId = 1,
                categoryId = 12,
                frequency = "MONTHLY",
                nextOccurrence = System.currentTimeMillis() + (20L * 24 * 3600 * 1000),
                isActive = true,
                notes = "Virement automatique fin de mois"
            ),
            RecurringTransactionEntity(
                id = 2,
                title = "Loyer Appartement",
                type = "EXPENSE",
                amount = 4200.0,
                currency = "MAD",
                accountId = 1,
                categoryId = 5,
                frequency = "MONTHLY",
                nextOccurrence = System.currentTimeMillis() + (3L * 24 * 3600 * 1000),
                isActive = true,
                notes = "Prélèvement loyer le 1er du mois"
            ),
            RecurringTransactionEntity(
                id = 3,
                title = "Abonnement Fibre Optique Maroc Telecom",
                type = "EXPENSE",
                amount = 349.0,
                currency = "MAD",
                accountId = 1,
                categoryId = 7,
                frequency = "MONTHLY",
                nextOccurrence = System.currentTimeMillis() + (8L * 24 * 3600 * 1000),
                isActive = true,
                notes = "Fibre 100 Mbps avec TV"
            ),
            RecurringTransactionEntity(
                id = 4,
                title = "Abonnements Netflix & Spotify",
                type = "EXPENSE",
                amount = 160.0,
                currency = "MAD",
                accountId = 4,
                categoryId = 11,
                frequency = "MONTHLY",
                nextOccurrence = System.currentTimeMillis() + (12L * 24 * 3600 * 1000),
                isActive = true,
                notes = "Formule famille partagée"
            ),
            RecurringTransactionEntity(
                id = 5,
                title = "Courses & Provisions Hebdomadaires",
                type = "EXPENSE",
                amount = 650.0,
                currency = "MAD",
                accountId = 4,
                categoryId = 1,
                frequency = "WEEKLY",
                nextOccurrence = System.currentTimeMillis() + (4L * 24 * 3600 * 1000),
                isActive = true,
                notes = "Marché et supermarché chaque week-end"
            ),
            RecurringTransactionEntity(
                id = 6,
                title = "Abonnement Salle de Sport CityClub",
                type = "EXPENSE",
                amount = 250.0,
                currency = "MAD",
                accountId = 1,
                categoryId = 9,
                frequency = "MONTHLY",
                nextOccurrence = System.currentTimeMillis() + (15L * 24 * 3600 * 1000),
                isActive = true,
                notes = "Accès musculation et piscine"
            ),
            RecurringTransactionEntity(
                id = 7,
                title = "Café & Petit-déjeuner Quotidien",
                type = "EXPENSE",
                amount = 25.0,
                currency = "MAD",
                accountId = 2,
                categoryId = 2,
                frequency = "DAILY",
                nextOccurrence = System.currentTimeMillis() + (1L * 24 * 3600 * 1000),
                isActive = false,
                notes = "Budget quotidien jours ouvrés"
            )
        )
        recurringDao.insertAll(demoRecurring)

        // 6. Realistic Transactions (spread over current month and last month)
        val now = System.currentTimeMillis()
        val dayMillis = 24L * 3600 * 1000

        val demoTransactions = listOf(
            // Current month transactions
            TransactionEntity(
                id = 1,
                type = "INCOME",
                amount = 16500.0,
                currency = "MAD",
                accountId = 1,
                categoryId = 12,
                timestamp = now - (1L * dayMillis),
                description = "Salaire du mois",
                paymentMethod = "TRANSFER",
                merchant = "Entreprise Tech",
                notes = "Virement bancaire direct"
            ),
            TransactionEntity(
                id = 2,
                type = "EXPENSE",
                amount = 4200.0,
                currency = "MAD",
                accountId = 1,
                categoryId = 5,
                timestamp = now - (2L * dayMillis),
                description = "Loyer appartement",
                paymentMethod = "TRANSFER",
                merchant = "Propriétaire",
                notes = "Quittance reçue"
            ),
            TransactionEntity(
                id = 3,
                type = "EXPENSE",
                amount = 680.0,
                currency = "MAD",
                accountId = 4,
                categoryId = 1,
                timestamp = now - (1L * dayMillis),
                description = "Courses Marjane",
                paymentMethod = "CARD",
                merchant = "Marjane Market",
                notes = "Provisions hebdomadaires"
            ),
            TransactionEntity(
                id = 4,
                type = "EXPENSE",
                amount = 380.0,
                currency = "MAD",
                accountId = 2,
                categoryId = 4,
                timestamp = now - (3L * dayMillis),
                description = "Plein Carburant Total",
                paymentMethod = "CASH",
                merchant = "Station TotalEnergies",
                notes = "Sans plomb"
            ),
            TransactionEntity(
                id = 5,
                type = "EXPENSE",
                amount = 145.0,
                currency = "MAD",
                accountId = 2,
                categoryId = 2,
                timestamp = now - (2L * dayMillis),
                description = "Dîner Restaurant La Grillade",
                paymentMethod = "CASH",
                merchant = "La Grillade",
                notes = "Avec collègues"
            ),
            TransactionEntity(
                id = 6,
                type = "EXPENSE",
                amount = 450.0,
                currency = "MAD",
                accountId = 1,
                categoryId = 6,
                timestamp = now - (4L * dayMillis),
                description = "Facture Lydec Eau & Électricité",
                paymentMethod = "CARD",
                merchant = "Lydec",
                notes = "Règlement en ligne"
            ),
            TransactionEntity(
                id = 7,
                type = "EXPENSE",
                amount = 349.0,
                currency = "MAD",
                accountId = 1,
                categoryId = 7,
                timestamp = now - (5L * dayMillis),
                description = "Abonnement Fibre IAM",
                paymentMethod = "CARD",
                merchant = "Maroc Telecom",
                notes = "Fibre 100 Mbps"
            ),
            TransactionEntity(
                id = 8,
                type = "TRANSFER",
                amount = 3000.0,
                currency = "MAD",
                accountId = 1,
                toAccountId = 3,
                categoryId = null,
                timestamp = now - (6L * dayMillis),
                description = "Épargne mensuelle vers compte épargne",
                paymentMethod = "TRANSFER",
                notes = "Alimentation du fonds d'urgence"
            ),
            TransactionEntity(
                id = 9,
                type = "INCOME",
                amount = 3500.0,
                currency = "MAD",
                accountId = 1,
                categoryId = 13,
                timestamp = now - (7L * dayMillis),
                description = "Mission Freelance UI/UX",
                paymentMethod = "TRANSFER",
                merchant = "Client Startup",
                notes = "Refonte maquette application"
            ),
            TransactionEntity(
                id = 10,
                type = "EXPENSE",
                amount = 260.0,
                currency = "MAD",
                accountId = 2,
                categoryId = 8,
                timestamp = now - (8L * dayMillis),
                description = "Médicaments & Vitamines",
                paymentMethod = "CASH",
                merchant = "Pharmacie Centrale",
                notes = "Ordonnance médicale"
            ),
            TransactionEntity(
                id = 11,
                type = "EXPENSE",
                amount = 180.0,
                currency = "MAD",
                accountId = 2,
                categoryId = 9,
                timestamp = now - (9L * dayMillis),
                description = "Cinéma Megarama & Popcorn",
                paymentMethod = "CASH",
                merchant = "Megarama",
                notes = "Sortie week-end"
            ),
            TransactionEntity(
                id = 12,
                type = "TRANSFER",
                amount = 1000.0,
                currency = "MAD",
                accountId = 1,
                toAccountId = 2,
                categoryId = null,
                timestamp = now - (10L * dayMillis),
                description = "Retrait GAB pour dépenses courantes",
                paymentMethod = "CASH",
                notes = "Retrait espèces"
            )
        )
        insertTransactions(demoTransactions)
    }

    // --- Full Database Snapshot Export & Restore for Cloud Backup & Sync ---
    suspend fun createFullBackupPayload(currencyCode: String): com.example.data.cloud.CloudBackupPayload {
        val accs = accountDao.getAllAccounts().first()
        val cats = categoryDao.getAllCategories().first()
        val txs = transactionDao.getAllTransactions().first()
        val bdgs = budgetDao.getAllBudgets().first()
        val goals = savingsGoalDao.getAllGoals().first()
        val recs = recurringDao.getAllRecurring().first()

        return com.example.data.cloud.CloudBackupPayload(
            version = 1,
            exportedAt = System.currentTimeMillis(),
            appCurrency = currencyCode,
            accounts = accs,
            categories = cats,
            transactions = txs,
            budgets = bdgs,
            savingsGoals = goals,
            recurringTransactions = recs
        )
    }

    suspend fun restoreFullBackupPayload(payload: com.example.data.cloud.CloudBackupPayload) {
        // Clear existing tables
        transactionDao.deleteAll()
        budgetDao.deleteAll()
        savingsGoalDao.deleteAll()
        recurringDao.deleteAll()
        categoryDao.deleteAll()
        accountDao.deleteAll()

        // Restore accounts
        if (payload.accounts.isNotEmpty()) {
            accountDao.insertAccounts(payload.accounts)
        }

        // Restore categories
        if (payload.categories.isNotEmpty()) {
            categoryDao.insertCategories(payload.categories)
        }

        // Restore transactions
        if (payload.transactions.isNotEmpty()) {
            transactionDao.insertTransactions(payload.transactions)
        }

        // Restore budgets
        if (payload.budgets.isNotEmpty()) {
            budgetDao.insertBudgets(payload.budgets)
        }

        // Restore savings goals
        if (payload.savingsGoals.isNotEmpty()) {
            savingsGoalDao.insertGoals(payload.savingsGoals)
        }

        // Restore recurring transactions
        if (payload.recurringTransactions.isNotEmpty()) {
            recurringDao.insertAll(payload.recurringTransactions)
        }
    }
}

