package com.example.model

import com.example.data.entity.AccountEntity
import com.example.data.entity.BudgetEntity
import com.example.data.entity.CategoryEntity
import com.example.data.entity.TransactionEntity
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class AppCurrency(val code: String, val symbol: String, val label: String, val rateToMad: Double) {
    MAD("MAD", "DH", "Dirham marocain (DH)", 1.0),
    EUR("EUR", "€", "Euro (€)", 10.90),
    USD("USD", "$", "Dollar américain ($)", 10.00),
    GBP("GBP", "£", "Livre sterling (£)", 13.00);

    companion object {
        fun fromCode(code: String): AppCurrency {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MAD
        }
    }
}

enum class PeriodFilter(val labelFr: String, val labelAr: String) {
    TODAY("Aujourd'hui", "اليوم"),
    THIS_WEEK("Cette semaine", "هذا الأسبوع"),
    THIS_MONTH("Ce mois", "هذا الشهر"),
    LAST_MONTH("Mois précédent", "الشهر السابق"),
    THIS_YEAR("Cette année", "هذه السنة"),
    ALL("Tout", "الكل")
}

enum class TransactionFilterType(val labelFr: String, val labelAr: String) {
    ALL("Toutes", "الكل"),
    EXPENSE("Dépenses", "مصاريف"),
    INCOME("Revenus", "مداخيل"),
    TRANSFER("Virements", "تحويلات")
}

data class AccountWithBalance(
    val account: AccountEntity,
    val currentBalance: Double,
    val incomeTotal: Double = 0.0,
    val expenseTotal: Double = 0.0,
    val transferInTotal: Double = 0.0,
    val transferOutTotal: Double = 0.0
)

data class TransactionWithDetails(
    val transaction: TransactionEntity,
    val account: AccountEntity?,
    val toAccount: AccountEntity? = null,
    val category: CategoryEntity? = null
)

enum class BudgetStatus {
    SAFE,       // < 80%
    WARNING_80, // 80% - 89%
    WARNING_90, // 90% - 99%
    EXCEEDED    // >= 100%
}

data class CategoryBudgetComparison(
    val categoryId: Long?,
    val categoryName: String,
    val categoryNameAr: String,
    val budgetId: Long,
    val budgetLimit: Double,
    val actualSpending: Double,
    val remainingAmount: Double,
    val consumptionPercentage: Double,
    val isOverBudget: Boolean,
    val status: BudgetStatus,
    val currency: String
)

data class BudgetProgress(
    val budget: BudgetEntity,
    val category: CategoryEntity?,
    val spentAmount: Double,
    val remainingAmount: Double,
    val percentage: Double,
    val status: BudgetStatus,
    val convertedBudgetAmount: Double = 0.0
)

data class CategorySpending(
    val category: CategoryEntity,
    val amount: Double,
    val percentage: Double,
    val count: Int
)

data class FinancialSummary(
    val totalBalance: Double,
    val totalIncomeMonth: Double,
    val totalExpenseMonth: Double,
    val netSavingsMonth: Double,
    val remainingBudget: Double,
    val budgetPercentage: Double
)

data class SmartInsight(
    val id: String,
    val titleFr: String,
    val titleAr: String,
    val messageFr: String,
    val messageAr: String,
    val type: InsightType, // SUCCESS, WARNING, INFO
    val metric: String = ""
)

enum class InsightType {
    SUCCESS,
    WARNING,
    ALERT,
    INFO
}

object CurrencyFormatter {
    fun format(amount: Double, currencyCode: String = "MAD"): String {
        val currency = AppCurrency.fromCode(currencyCode)
        val symbols = DecimalFormatSymbols(Locale.FRENCH).apply {
            groupingSeparator = ' '
            decimalSeparator = ','
        }
        val df = DecimalFormat("#,##0.00", symbols)
        val formatted = df.format(amount)
        return when (currency) {
            AppCurrency.MAD -> "$formatted DH"
            AppCurrency.EUR -> "$formatted €"
            AppCurrency.USD -> "$ $formatted"
            AppCurrency.GBP -> "£ $formatted"
        }
    }

    fun convert(amount: Double, fromCode: String, toCode: String): Double {
        if (fromCode == toCode) return amount
        val from = AppCurrency.fromCode(fromCode)
        val to = AppCurrency.fromCode(toCode)
        // Convert from -> MAD -> to
        val inMad = amount * from.rateToMad
        return inMad / to.rateToMad
    }
}
