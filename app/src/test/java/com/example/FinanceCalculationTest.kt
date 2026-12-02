package com.example

import com.example.data.entity.AccountEntity
import com.example.data.entity.BudgetEntity
import com.example.data.entity.CategoryEntity
import com.example.data.entity.TransactionEntity
import com.example.data.repository.FinanceRepository
import com.example.model.AppCurrency
import com.example.model.BudgetStatus
import com.example.model.CurrencyFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class FinanceCalculationTest {

    @Test
    fun testCurrencyConversion() {
        val amountInEur = 100.0
        // 1 EUR = 10.90 MAD
        val inMad = CurrencyFormatter.convert(amountInEur, "EUR", "MAD")
        assertEquals(1090.0, inMad, 0.01)

        // Convert back to EUR
        val backToEur = CurrencyFormatter.convert(inMad, "MAD", "EUR")
        assertEquals(100.0, backToEur, 0.01)
    }

    @Test
    fun testCurrencyFormatting() {
        val formattedMad = CurrencyFormatter.format(1500.0, "MAD")
        assertTrue(formattedMad.contains("1 500,00") && formattedMad.contains("DH"))

        val formattedEur = CurrencyFormatter.format(250.50, "EUR")
        assertTrue(formattedEur.contains("250,50") && formattedEur.contains("€"))
    }

    @Test
    fun testAccountBalancesCalculationWithTransfers() {
        val checking = AccountEntity(id = 1, name = "Compte Courant", type = "CHECKING", initialBalance = 10000.0)
        val cash = AccountEntity(id = 2, name = "Espèces", type = "CASH", initialBalance = 500.0)
        val accounts = listOf(checking, cash)

        val txs = listOf(
            // Income +5000 to Checking
            TransactionEntity(id = 1, type = "INCOME", amount = 5000.0, accountId = 1, description = "Salaire"),
            // Expense -1200 from Checking
            TransactionEntity(id = 2, type = "EXPENSE", amount = 1200.0, accountId = 1, description = "Loyer"),
            // Transfer 1000 from Checking to Cash
            TransactionEntity(id = 3, type = "TRANSFER", amount = 1000.0, accountId = 1, toAccountId = 2, description = "Retrait GAB"),
            // Expense -200 from Cash
            TransactionEntity(id = 4, type = "EXPENSE", amount = 200.0, accountId = 2, description = "Courses")
        )

        // Using Mock/Empty DB repository or calculation logic directly:
        // Solde actuel d'un compte = initialBalance + income + transferIn - expense - transferOut
        var checkingBal = checking.initialBalance
        var cashBal = cash.initialBalance

        txs.forEach { tx ->
            when (tx.type) {
                "INCOME" -> {
                    if (tx.accountId == 1L) checkingBal += tx.amount
                    if (tx.accountId == 2L) cashBal += tx.amount
                }
                "EXPENSE" -> {
                    if (tx.accountId == 1L) checkingBal -= tx.amount
                    if (tx.accountId == 2L) cashBal -= tx.amount
                }
                "TRANSFER" -> {
                    if (tx.accountId == 1L) checkingBal -= tx.amount
                    if (tx.toAccountId == 1L) checkingBal += tx.amount
                    if (tx.accountId == 2L) cashBal -= tx.amount
                    if (tx.toAccountId == 2L) cashBal += tx.amount
                }
            }
        }

        // Checking: 10000 + 5000 - 1200 - 1000 = 12800
        assertEquals(12800.0, checkingBal, 0.001)
        // Cash: 500 + 1000 - 200 = 1300
        assertEquals(1300.0, cashBal, 0.001)
    }

    @Test
    fun testBudgetThresholdAlerts() {
        val budgetLimit = 2000.0

        // Test 70% -> SAFE
        val spent70 = 1400.0
        val pct70 = (spent70 / budgetLimit) * 100
        val status70 = when {
            pct70 >= 100.0 -> BudgetStatus.EXCEEDED
            pct70 >= 90.0 -> BudgetStatus.WARNING_90
            pct70 >= 80.0 -> BudgetStatus.WARNING_80
            else -> BudgetStatus.SAFE
        }
        assertEquals(BudgetStatus.SAFE, status70)

        // Test 85% -> WARNING_80
        val spent85 = 1700.0
        val pct85 = (spent85 / budgetLimit) * 100
        val status85 = when {
            pct85 >= 100.0 -> BudgetStatus.EXCEEDED
            pct85 >= 90.0 -> BudgetStatus.WARNING_90
            pct85 >= 80.0 -> BudgetStatus.WARNING_80
            else -> BudgetStatus.SAFE
        }
        assertEquals(BudgetStatus.WARNING_80, status85)

        // Test 105% -> EXCEEDED
        val spent105 = 2100.0
        val pct105 = (spent105 / budgetLimit) * 100
        val status105 = when {
            pct105 >= 100.0 -> BudgetStatus.EXCEEDED
            pct105 >= 90.0 -> BudgetStatus.WARNING_90
            pct105 >= 80.0 -> BudgetStatus.WARNING_80
            else -> BudgetStatus.SAFE
        }
        assertEquals(BudgetStatus.EXCEEDED, status105)
    }

    @Test
    fun testCategoryBudgetComparisonCalculation() {
        val budgetLimit = 3000.0
        val actualSpending = 2450.0 // 81.6%

        val remaining = budgetLimit - actualSpending
        val consumptionPct = (actualSpending / budgetLimit) * 100.0
        val isOverBudget = actualSpending > budgetLimit
        val status = when {
            consumptionPct >= 100.0 -> BudgetStatus.EXCEEDED
            consumptionPct >= 90.0 -> BudgetStatus.WARNING_90
            consumptionPct >= 80.0 -> BudgetStatus.WARNING_80
            else -> BudgetStatus.SAFE
        }

        assertEquals(550.0, remaining, 0.001)
        assertEquals(81.66, consumptionPct, 0.1)
        assertEquals(false, isOverBudget)
        assertEquals(BudgetStatus.WARNING_80, status)

        // Test over-budget comparison
        val overSpent = 3200.0
        val overRemaining = budgetLimit - overSpent
        val overPct = (overSpent / budgetLimit) * 100.0
        val overStatus = when {
            overPct >= 100.0 -> BudgetStatus.EXCEEDED
            overPct >= 90.0 -> BudgetStatus.WARNING_90
            overPct >= 80.0 -> BudgetStatus.WARNING_80
            else -> BudgetStatus.SAFE
        }
        assertEquals(-200.0, overRemaining, 0.001)
        assertEquals(106.66, overPct, 0.1)
        assertEquals(true, overSpent > budgetLimit)
        assertEquals(BudgetStatus.EXCEEDED, overStatus)
    }

    @Test
    fun testGenerateTransactionsCsvFormatting() {
        val account = AccountEntity(id = 1, name = "Compte Courant", type = "CHECKING", initialBalance = 5000.0)
        val category = CategoryEntity(id = 10, name = "Alimentation", nameAr = "التغذية", type = "EXPENSE", iconName = "shopping_cart", colorHex = "#10B981")
        val tx = TransactionEntity(
            id = 42,
            type = "EXPENSE",
            amount = 150.50,
            currency = "MAD",
            accountId = 1,
            categoryId = 10,
            timestamp = 1700000000000L,
            description = "Courses au supermarché",
            paymentMethod = "CARD",
            merchant = "Marjane",
            notes = "Ticket #1234"
        )

        val csv = FinanceRepository.generateTransactionsCsv(
            transactions = listOf(tx),
            accounts = listOf(account),
            categories = listOf(category)
        )

        assertTrue(csv.startsWith("ID,Date,Type,Compte,Compte_Destination,Categorie,Montant,Devise,Description,Mode_Paiement,Commercant,Notes"))
        assertTrue(csv.contains("42,"))
        assertTrue(csv.contains("\"EXPENSE\""))
        assertTrue(csv.contains("\"Compte Courant\""))
        assertTrue(csv.contains("\"Alimentation\""))
        assertTrue(csv.contains("150.50"))
        assertTrue(csv.contains("\"Courses au supermarché\""))
        assertTrue(csv.contains("\"Marjane\""))
    }

    @Test
    fun testGenerateBudgetsCsvFormatting() {
        val category = CategoryEntity(id = 5, name = "Carburant", nameAr = "الوقود", type = "EXPENSE", iconName = "local_gas_station", colorHex = "#EF4444")
        val budget = BudgetEntity(
            id = 1,
            name = "Budget Carburant",
            categoryId = 5,
            amount = 1200.0,
            currency = "MAD",
            periodType = "MONTHLY",
            month = 11,
            year = 2026,
            rolloverEnabled = true
        )

        // Expense of 600 MAD for that budget
        val tx = TransactionEntity(
            id = 101,
            type = "EXPENSE",
            amount = 600.0,
            currency = "MAD",
            accountId = 1,
            categoryId = 5,
            description = "Plein d'essence",
            timestamp = Calendar.getInstance().apply {
                set(Calendar.MONTH, 10) // 10 is November in 0-indexed Calendar
                set(Calendar.YEAR, 2026)
            }.timeInMillis
        )

        val csv = FinanceRepository.generateBudgetsCsv(
            budgets = listOf(budget),
            categories = listOf(category),
            transactions = listOf(tx),
            targetCurrency = "MAD"
        )

        assertTrue(csv.startsWith("ID,Nom_Budget,Categorie,Montant_Plafond,Devise,Type_Periode,Mois,Annee,Depenses_Reelles,Reste,Pourcentage_Consomme,Statut,Report_Actif"))
        assertTrue(csv.contains("1,\"Budget Carburant\",\"Carburant\",1200.00,\"MAD\",\"MONTHLY\",11,2026,600.00,600.00,50.0%,\"NORMAL\",OUI"))
    }

    @Test
    fun testGenerateUnifiedReportCsvFormatting() {
        val account = AccountEntity(id = 1, name = "Compte Courant", type = "CHECKING", initialBalance = 10000.0)
        val category = CategoryEntity(id = 1, name = "Alimentation", nameAr = "التغذية", type = "EXPENSE", iconName = "shopping_cart", colorHex = "#10B981")
        val budget = BudgetEntity(id = 1, name = "Budget Alimentation", categoryId = 1, amount = 2000.0, currency = "MAD", month = 11, year = 2026)
        val tx = TransactionEntity(id = 1, type = "EXPENSE", amount = 300.0, currency = "MAD", accountId = 1, categoryId = 1, description = "Supermarché")

        val unifiedCsv = FinanceRepository.generateUnifiedReportCsv(
            transactions = listOf(tx),
            budgets = listOf(budget),
            accounts = listOf(account),
            categories = listOf(category),
            targetCurrency = "MAD"
        )

        assertTrue(unifiedCsv.contains("MIZAN FINANCE - RAPPORT FINANCIER COMPLET"))
        assertTrue(unifiedCsv.contains("--- 1. SYNTHESE FINANCIERE GLOBALE ---"))
        assertTrue(unifiedCsv.contains("--- 2. PLAFONDS ET OBJECTIFS BUDGETAIRES ---"))
        assertTrue(unifiedCsv.contains("--- 3. JOURNAL DES OPERATIONS ET TRANSACTIONS ---"))
    }

    @Test
    fun testGlobalCurrencyConversionAcrossTransactions() {
        // Transactions in different currencies:
        // 100 EUR = 1090 MAD
        // 50 USD = 500 MAD
        // 500 MAD = 500 MAD
        // Total in MAD should be 1090 + 500 + 500 = 2090 MAD
        val txEur = TransactionEntity(id = 1, type = "EXPENSE", amount = 100.0, currency = "EUR", accountId = 1, description = "Achat Paris")
        val txUsd = TransactionEntity(id = 2, type = "EXPENSE", amount = 50.0, currency = "USD", accountId = 1, description = "Souscription US")
        val txMad = TransactionEntity(id = 3, type = "EXPENSE", amount = 500.0, currency = "MAD", accountId = 1, description = "Courses Maroc")

        val list = listOf(txEur, txUsd, txMad)

        // Convert all to global MAD
        val totalInMad = list.sumOf { CurrencyFormatter.convert(it.amount, it.currency, "MAD") }
        assertEquals(2090.0, totalInMad, 0.01)

        // Convert all to global EUR (2090 MAD / 10.90 = ~191.74 EUR)
        val totalInEur = list.sumOf { CurrencyFormatter.convert(it.amount, it.currency, "EUR") }
        assertEquals(2090.0 / 10.90, totalInEur, 0.01)

        // Convert all to global USD (2090 MAD / 10.00 = 209.0 USD)
        val totalInUsd = list.sumOf { CurrencyFormatter.convert(it.amount, it.currency, "USD") }
        assertEquals(209.0, totalInUsd, 0.01)
    }

    @Test
    fun testBudgetConversionToGlobalCurrency() {
        // Budget defined in MAD: 1090.0 MAD
        val budgetInMad = BudgetEntity(id = 1, name = "Budget Resto", categoryId = 1, amount = 1090.0, currency = "MAD", month = 11, year = 2026)

        // Spending in EUR: 50.0 EUR (= 545.0 MAD)
        val expenseEur = TransactionEntity(id = 1, type = "EXPENSE", amount = 50.0, currency = "EUR", accountId = 1, categoryId = 1, description = "Resto")

        // In global currency EUR:
        val budgetInEur = CurrencyFormatter.convert(budgetInMad.amount, budgetInMad.currency, "EUR")
        val spentInEur = CurrencyFormatter.convert(expenseEur.amount, expenseEur.currency, "EUR")
        assertEquals(100.0, budgetInEur, 0.01)
        assertEquals(50.0, spentInEur, 0.01)

        val remainingEur = budgetInEur - spentInEur
        assertEquals(50.0, remainingEur, 0.01)
        val pct = (spentInEur / budgetInEur) * 100.0
        assertEquals(50.0, pct, 0.01)
    }

    @Test
    fun testAllSupportedAppCurrencies() {
        assertEquals("MAD", AppCurrency.MAD.code)
        assertEquals("EUR", AppCurrency.EUR.code)
        assertEquals("USD", AppCurrency.USD.code)
        assertEquals("GBP", AppCurrency.GBP.code)

        assertEquals(AppCurrency.MAD, AppCurrency.fromCode("mad"))
        assertEquals(AppCurrency.EUR, AppCurrency.fromCode("EUR"))
        assertEquals(AppCurrency.USD, AppCurrency.fromCode("Usd"))
        assertEquals(AppCurrency.GBP, AppCurrency.fromCode("GBP"))
        // fallback to MAD for unknown code
        assertEquals(AppCurrency.MAD, AppCurrency.fromCode("XYZ"))
    }

    @Test
    fun testTransactionSearchByDescriptionAndCategoryName() {
        val catFood = CategoryEntity(id = 1, name = "Alimentation", nameAr = "التغذية", type = "EXPENSE", iconName = "cart", colorHex = "#10B981")
        val catRent = CategoryEntity(id = 2, name = "Logement & Loyer", nameAr = "السكن", type = "EXPENSE", iconName = "home", colorHex = "#8B5CF6")
        val catTransport = CategoryEntity(id = 3, name = "Transport", nameAr = "المواصلات", type = "EXPENSE", iconName = "car", colorHex = "#3B82F6")

        val catMap = mapOf(1L to catFood, 2L to catRent, 3L to catTransport)

        val tx1 = TransactionEntity(id = 1, type = "EXPENSE", amount = 650.0, accountId = 1, categoryId = 1, description = "Courses Carrefour", merchant = "Carrefour")
        val tx2 = TransactionEntity(id = 2, type = "EXPENSE", amount = 4200.0, accountId = 1, categoryId = 2, description = "Loyer appartement", merchant = "Bailleur")
        val tx3 = TransactionEntity(id = 3, type = "EXPENSE", amount = 150.0, accountId = 1, categoryId = 3, description = "Taxi centre ville", merchant = "Careem")
        val txList = listOf(tx1, tx2, tx3)

        // 1. Search by description "loyer"
        val queryDesc = "loyer"
        val resultsDesc = txList.filter { tx ->
            val cat = catMap[tx.categoryId]
            tx.description.contains(queryDesc, ignoreCase = true) || (cat?.name?.contains(queryDesc, ignoreCase = true) == true)
        }
        assertEquals(1, resultsDesc.size)
        assertEquals(2L, resultsDesc[0].id)

        // 2. Search by category name "Alimentation"
        val queryCat = "Alimentation"
        val resultsCat = txList.filter { tx ->
            val cat = catMap[tx.categoryId]
            tx.description.contains(queryCat, ignoreCase = true) || (cat?.name?.contains(queryCat, ignoreCase = true) == true)
        }
        assertEquals(1, resultsCat.size)
        assertEquals(1L, resultsCat[0].id)

        // 3. Search by Arabic category name "السكن"
        val queryCatAr = "السكن"
        val resultsCatAr = txList.filter { tx ->
            val cat = catMap[tx.categoryId]
            tx.description.contains(queryCatAr, ignoreCase = true) || (cat?.nameAr?.contains(queryCatAr, ignoreCase = true) == true)
        }
        assertEquals(1, resultsCatAr.size)
        assertEquals(2L, resultsCatAr[0].id)
    }

    @Test
    fun testMonthlySpendingCategorizationAndBiggestExpenseIdentification() {
        val catFood = CategoryEntity(id = 1, name = "Alimentation", type = "EXPENSE", iconName = "cart", colorHex = "#10B981")
        val catRent = CategoryEntity(id = 2, name = "Loyer", type = "EXPENSE", iconName = "home", colorHex = "#8B5CF6")
        val catSub = CategoryEntity(id = 3, name = "Abonnements", type = "EXPENSE", iconName = "tv", colorHex = "#6366F1")

        // 3 categories: Food = 1000, Rent = 4000, Subscriptions = 500 => Total = 5500
        val expenses = listOf(
            TransactionEntity(id = 1, type = "EXPENSE", amount = 1000.0, accountId = 1, categoryId = 1, description = "Supermarché"),
            TransactionEntity(id = 2, type = "EXPENSE", amount = 4000.0, accountId = 1, categoryId = 2, description = "Loyer"),
            TransactionEntity(id = 3, type = "EXPENSE", amount = 500.0, accountId = 1, categoryId = 3, description = "Netflix & Fibre")
        )

        val totalSpending = expenses.sumOf { it.amount }
        assertEquals(5500.0, totalSpending, 0.01)

        val grouped = expenses.groupBy { it.categoryId }.map { (catId, txs) ->
            val sum = txs.sumOf { it.amount }
            val pct = (sum / totalSpending) * 100.0
            catId to (sum to pct)
        }.toMap()

        // Rent is the biggest expense (4000 / 5500 = 72.7%)
        val biggestCatId = grouped.maxByOrNull { it.value.first }?.key
        assertEquals(2L, biggestCatId)
        val rentPct = grouped[2L]?.second ?: 0.0
        assertTrue("Rent should be over 70% of total", rentPct > 70.0)
    }

    @Test
    fun testRecurringTransactionIntervals() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 1, 10, 0, 0)
        }
        val startMillis = cal.timeInMillis

        // DAILY: 1 day later
        val nextDaily = Calendar.getInstance().apply {
            timeInMillis = startMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val diffDailyDays = (nextDaily - startMillis) / (24L * 3600 * 1000)
        assertEquals(1L, diffDailyDays)

        // WEEKLY: 7 days later
        val nextWeekly = Calendar.getInstance().apply {
            timeInMillis = startMillis
            add(Calendar.WEEK_OF_YEAR, 1)
        }.timeInMillis
        val diffWeeklyDays = (nextWeekly - startMillis) / (24L * 3600 * 1000)
        assertEquals(7L, diffWeeklyDays)

        // MONTHLY: 1 month later (March 1 -> April 1)
        val nextMonthlyCal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            add(Calendar.MONTH, 1)
        }
        assertEquals(Calendar.APRIL, nextMonthlyCal.get(Calendar.MONTH))
        assertEquals(1, nextMonthlyCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testSavingsGoalCalculations() {
        val targetAmount = 12000.0
        val currentAmount = 4500.0

        val progressFraction = (currentAmount / targetAmount).toFloat().coerceIn(0f, 1f)
        val pct = (progressFraction * 100).toInt()
        val remaining = (targetAmount - currentAmount).coerceAtLeast(0.0)

        assertEquals(0.375f, progressFraction, 0.001f)
        assertEquals(37, pct)
        assertEquals(7500.0, remaining, 0.001)

        // Monthly recommendation: 6 months remaining
        val monthsRemaining = 6.0
        val monthlyTarget = remaining / monthsRemaining
        assertEquals(1250.0, monthlyTarget, 0.001)

        // Completed goal test
        val completedTarget = 5000.0
        val completedCurrent = 5500.0
        val compFraction = (completedCurrent / completedTarget).toFloat().coerceIn(0f, 1f)
        val compPct = (compFraction * 100).toInt()
        val compRemaining = (completedTarget - completedCurrent).coerceAtLeast(0.0)

        assertEquals(1.0f, compFraction, 0.001f)
        assertEquals(100, compPct)
        assertEquals(0.0, compRemaining, 0.001)
    }

    @Test
    fun testCloudBackupSerializationAndIntegrity() {
        val account = AccountEntity(id = 1, name = "Compte Principal", type = "CHECKING", currency = "MAD", initialBalance = 15000.0)
        val category = CategoryEntity(id = 1, name = "Alimentation", nameAr = "التغذية", type = "EXPENSE", iconName = "cart", colorHex = "#10B981")
        val tx = TransactionEntity(id = 10, type = "EXPENSE", amount = 250.0, currency = "MAD", accountId = 1, categoryId = 1, description = "Supermarché")
        val budget = BudgetEntity(id = 5, name = "Budget Nourriture", categoryId = 1, amount = 3000.0, currency = "MAD", month = 11, year = 2026)
        val goal = com.example.data.entity.SavingsGoalEntity(id = 2, name = "Fonds d'urgence", targetAmount = 20000.0, currentAmount = 8000.0, targetDate = 1750000000000L)

        val payload = com.example.data.cloud.CloudBackupPayload(
            version = 1,
            exportedAt = 1700000000000L,
            appCurrency = "MAD",
            accounts = listOf(account),
            categories = listOf(category),
            transactions = listOf(tx),
            budgets = listOf(budget),
            savingsGoals = listOf(goal),
            recurringTransactions = emptyList()
        )

        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val adapter = moshi.adapter(com.example.data.cloud.CloudBackupPayload::class.java)

        val json = adapter.toJson(payload)
        assertTrue(json.contains("\"appCurrency\":\"MAD\""))
        assertTrue(json.contains("\"Compte Principal\""))
        assertTrue(json.contains("\"Supermarché\""))
        assertTrue(json.contains("\"Fonds d'urgence\""))

        val restored = adapter.fromJson(json)
        org.junit.Assert.assertNotNull(restored)
        assertEquals(1, restored?.accounts?.size)
        assertEquals("Compte Principal", restored?.accounts?.first()?.name)
        assertEquals(1, restored?.transactions?.size)
        assertEquals(250.0, restored?.transactions?.first()?.amount ?: 0.0, 0.001)
        assertEquals(1, restored?.savingsGoals?.size)
        assertEquals(8000.0, restored?.savingsGoals?.first()?.currentAmount ?: 0.0, 0.001)
    }
}

