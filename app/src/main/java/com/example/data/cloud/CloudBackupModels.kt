package com.example.data.cloud

import com.example.data.entity.AccountEntity
import com.example.data.entity.BudgetEntity
import com.example.data.entity.CategoryEntity
import com.example.data.entity.RecurringTransactionEntity
import com.example.data.entity.SavingsGoalEntity
import com.example.data.entity.TransactionEntity
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CloudBackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val appCurrency: String = "MAD",
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val recurringTransactions: List<RecurringTransactionEntity> = emptyList()
)

data class GoogleUserProfile(
    val id: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val idToken: String? = null
)

data class CloudSyncStatus(
    val isSignedIn: Boolean = false,
    val userProfile: GoogleUserProfile? = null,
    val isSyncing: Boolean = false,
    val lastSyncTimestamp: Long? = null,
    val statusMessage: String? = null,
    val isSuccess: Boolean? = null
)
