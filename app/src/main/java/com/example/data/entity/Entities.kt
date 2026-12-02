package com.example.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: String, // CASH, BANK, CHECKING, SAVINGS, CARD, EWALLET, CUSTOM
    val currency: String = "MAD",
    val initialBalance: Double = 0.0,
    val colorHex: String = "#0D5C3A",
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val nameAr: String = "",
    val type: String, // EXPENSE, INCOME
    val iconName: String,
    val colorHex: String,
    val isDefault: Boolean = false
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("accountId"),
        Index("categoryId"),
        Index("timestamp")
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String, // EXPENSE, INCOME, TRANSFER
    val amount: Double,
    val currency: String = "MAD",
    val accountId: Long,
    val toAccountId: Long? = null, // for TRANSFER
    val categoryId: Long? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val description: String,
    val paymentMethod: String = "CASH", // CASH, CARD, TRANSFER, OTHER
    val merchant: String = "",
    val notes: String = "",
    val tags: String = "",
    val transferGroupId: String? = null
)

@Entity(
    tableName = "budgets",
    indices = [
        Index("categoryId"),
        Index(value = ["month", "year"])
    ]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val categoryId: Long? = null, // null means global budget
    val amount: Double,
    val currency: String = "MAD",
    val periodType: String = "MONTHLY", // MONTHLY, WEEKLY
    val month: Int, // 1-12
    val year: Int,
    val rolloverEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val targetDate: Long,
    val currency: String = "MAD",
    val associatedAccountId: Long? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recurring_transactions")
data class RecurringTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val type: String, // EXPENSE, INCOME
    val amount: Double,
    val currency: String = "MAD",
    val accountId: Long,
    val categoryId: Long? = null,
    val frequency: String = "MONTHLY", // DAILY, WEEKLY, MONTHLY, QUARTERLY, YEARLY
    val nextOccurrence: Long,
    val isActive: Boolean = true,
    val notes: String = "",
    val lastExecuted: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

