package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.entity.AccountEntity
import com.example.data.entity.BudgetEntity
import com.example.data.entity.CategoryEntity
import com.example.data.entity.RecurringTransactionEntity
import com.example.data.entity.SavingsGoalEntity
import com.example.data.entity.TransactionEntity
import com.example.data.repository.FinanceRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class FirestoreSyncManager(private val context: Context) {
    private val TAG = "FirestoreSyncManager"

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    private val auth by lazy { Firebase.auth }

    val currentUserId: String?
        get() = auth.currentUser?.uid

    val isUserSignedIn: Boolean
        get() = auth.currentUser != null

    val userEmail: String?
        get() = auth.currentUser?.email

    val userDisplayName: String?
        get() = auth.currentUser?.displayName

    /**
     * Push all local Room entities to Cloud Firestore with exact field preservation.
     */
    suspend fun syncLocalToCloud(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        recurring: List<RecurringTransactionEntity>
    ): Result<Int> = withContext(Dispatchers.IO) {
        val uid = currentUserId ?: return@withContext Result.failure(
            IllegalStateException("Veuillez vous connecter avec votre compte Google pour synchroniser avec Firebase.")
        )

        try {
            var syncedCount = 0
            val userDoc = db.collection("users").document(uid)

            // Update user metadata
            userDoc.set(
                mapOf(
                    "userId" to uid,
                    "email" to (auth.currentUser?.email ?: ""),
                    "displayName" to (auth.currentUser?.displayName ?: ""),
                    "lastSyncTimestamp" to FieldValue.serverTimestamp()
                )
            ).await()

            // 1. Sync Accounts
            for (acc in accounts) {
                val accRef = userDoc.collection("accounts").document(acc.id.toString())
                val payload = mapOf(
                    "userId" to uid,
                    "name" to acc.name,
                    "type" to acc.type,
                    "currency" to acc.currency,
                    "balance" to acc.initialBalance,
                    "initialBalance" to acc.initialBalance,
                    "colorHex" to acc.colorHex,
                    "isArchived" to acc.isArchived,
                    "createdAtMillis" to acc.createdAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                accRef.set(payload).await()
                syncedCount++
            }

            // 2. Sync Categories
            for (cat in categories) {
                val catRef = userDoc.collection("categories").document(cat.id.toString())
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cat.name,
                    "nameAr" to cat.nameAr,
                    "type" to cat.type,
                    "iconName" to cat.iconName,
                    "colorHex" to cat.colorHex,
                    "isDefault" to cat.isDefault,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                catRef.set(payload).await()
                syncedCount++
            }

            // 3. Sync Transactions
            for (tx in transactions) {
                val txRef = userDoc.collection("transactions").document(tx.id.toString())
                val payload = mapOf(
                    "userId" to uid,
                    "type" to tx.type,
                    "amount" to tx.amount,
                    "currency" to tx.currency,
                    "accountId" to tx.accountId.toString(),
                    "toAccountId" to (tx.toAccountId?.toString() ?: ""),
                    "categoryId" to (tx.categoryId?.toString() ?: ""),
                    "timestamp" to tx.timestamp,
                    "description" to tx.description,
                    "paymentMethod" to tx.paymentMethod,
                    "merchant" to tx.merchant,
                    "notes" to tx.notes,
                    "tags" to tx.tags,
                    "transferGroupId" to (tx.transferGroupId ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                txRef.set(payload).await()
                syncedCount++
            }

            // 4. Sync Budgets
            for (b in budgets) {
                val bRef = userDoc.collection("budgets").document(b.id.toString())
                val payload = mapOf(
                    "userId" to uid,
                    "name" to b.name,
                    "categoryId" to (b.categoryId?.toString() ?: ""),
                    "amount" to b.amount,
                    "currency" to b.currency,
                    "periodType" to b.periodType,
                    "month" to b.month,
                    "year" to b.year,
                    "rolloverEnabled" to b.rolloverEnabled,
                    "createdAtMillis" to b.createdAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                bRef.set(payload).await()
                syncedCount++
            }

            // 5. Sync Savings Goals
            for (g in savingsGoals) {
                val gRef = userDoc.collection("savingsGoals").document(g.id.toString())
                val payload = mapOf(
                    "userId" to uid,
                    "name" to g.name,
                    "targetAmount" to g.targetAmount,
                    "currentAmount" to g.currentAmount,
                    "targetDate" to g.targetDate,
                    "currency" to g.currency,
                    "associatedAccountId" to (g.associatedAccountId?.toString() ?: ""),
                    "notes" to g.notes,
                    "createdAtMillis" to g.createdAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                gRef.set(payload).await()
                syncedCount++
            }

            // 6. Sync Recurring
            for (r in recurring) {
                val rRef = userDoc.collection("recurringTransactions").document(r.id.toString())
                val payload = mapOf(
                    "userId" to uid,
                    "title" to r.title,
                    "type" to r.type,
                    "amount" to r.amount,
                    "currency" to r.currency,
                    "accountId" to r.accountId.toString(),
                    "categoryId" to (r.categoryId?.toString() ?: ""),
                    "frequency" to r.frequency,
                    "nextOccurrence" to r.nextOccurrence,
                    "isActive" to r.isActive,
                    "notes" to r.notes,
                    "lastExecuted" to (r.lastExecuted ?: 0L),
                    "createdAtMillis" to r.createdAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                rRef.set(payload).await()
                syncedCount++
            }

            Log.d(TAG, "Successfully synced $syncedCount entities to Firebase Firestore")
            Result.success(syncedCount)
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing to Firebase Firestore", e)
            Result.failure(e)
        }
    }

    /**
     * Fetch all entities from Cloud Firestore and merge into local Room DB.
     */
    suspend fun restoreFromCloud(repository: FinanceRepository): Result<Int> = withContext(Dispatchers.IO) {
        val uid = currentUserId ?: return@withContext Result.failure(
            IllegalStateException("Veuillez vous connecter avec votre compte Google pour récupérer les données.")
        )

        try {
            val userDoc = db.collection("users").document(uid)
            var restoredCount = 0

            // 1. Fetch Accounts
            val accountsSnap = userDoc.collection("accounts").get().await()
            for ((idx, doc) in accountsSnap.documents.withIndex()) {
                val data = doc.data ?: continue
                val id = doc.id.toLongOrNull() ?: (idx + 1).toLong()
                val name = data["name"] as? String ?: "Compte"
                val type = data["type"] as? String ?: "CHECKING"
                val balance = (data["balance"] as? Number)?.toDouble()
                    ?: (data["initialBalance"] as? Number)?.toDouble() ?: 0.0
                val currency = data["currency"] as? String ?: "MAD"
                val colorHex = data["colorHex"] as? String ?: "#2563EB"
                val isArchived = data["isArchived"] as? Boolean ?: false
                val createdAt = (data["createdAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()

                repository.insertAccount(
                    AccountEntity(
                        id = id,
                        name = name,
                        type = type,
                        currency = currency,
                        initialBalance = balance,
                        colorHex = colorHex,
                        isArchived = isArchived,
                        createdAt = createdAt
                    )
                )
                restoredCount++
            }

            // 2. Fetch Categories
            val categoriesSnap = userDoc.collection("categories").get().await()
            for ((idx, doc) in categoriesSnap.documents.withIndex()) {
                val data = doc.data ?: continue
                val id = doc.id.toLongOrNull() ?: (idx + 1).toLong()
                val name = data["name"] as? String ?: "Catégorie"
                val nameAr = data["nameAr"] as? String ?: ""
                val type = data["type"] as? String ?: "EXPENSE"
                val iconName = data["iconName"] as? String ?: "category"
                val colorHex = data["colorHex"] as? String ?: "#2563EB"
                val isDefault = data["isDefault"] as? Boolean ?: false

                repository.insertCategory(
                    CategoryEntity(
                        id = id,
                        name = name,
                        nameAr = nameAr,
                        type = type,
                        iconName = iconName,
                        colorHex = colorHex,
                        isDefault = isDefault
                    )
                )
                restoredCount++
            }

            // 3. Fetch Transactions
            val txSnap = userDoc.collection("transactions").get().await()
            for ((idx, doc) in txSnap.documents.withIndex()) {
                val data = doc.data ?: continue
                val id = doc.id.toLongOrNull() ?: (idx + 1).toLong()
                val type = data["type"] as? String ?: "EXPENSE"
                val amount = (data["amount"] as? Number)?.toDouble() ?: 0.0
                val currency = data["currency"] as? String ?: "MAD"
                val accountId = (data["accountId"] as? String)?.toLongOrNull()
                    ?: (data["accountId"] as? Number)?.toLong() ?: 1L
                val toAccountId = (data["toAccountId"] as? String)?.toLongOrNull()
                    ?: (data["toAccountId"] as? Number)?.toLong()
                val categoryId = (data["categoryId"] as? String)?.toLongOrNull()
                    ?: (data["categoryId"] as? Number)?.toLong()
                val timestamp = (data["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis()
                val description = data["description"] as? String ?: "Opération"
                val paymentMethod = data["paymentMethod"] as? String ?: "CASH"
                val merchant = data["merchant"] as? String ?: ""
                val notes = data["notes"] as? String ?: ""
                val tags = data["tags"] as? String ?: ""

                repository.insertTransaction(
                    TransactionEntity(
                        id = id,
                        type = type,
                        amount = amount,
                        currency = currency,
                        accountId = accountId,
                        toAccountId = toAccountId,
                        categoryId = categoryId,
                        timestamp = timestamp,
                        description = description,
                        paymentMethod = paymentMethod,
                        merchant = merchant,
                        notes = notes,
                        tags = tags
                    )
                )
                restoredCount++
            }

            // 4. Fetch Budgets
            val budgetSnap = userDoc.collection("budgets").get().await()
            for ((idx, doc) in budgetSnap.documents.withIndex()) {
                val data = doc.data ?: continue
                val id = doc.id.toLongOrNull() ?: (idx + 1).toLong()
                val name = data["name"] as? String ?: "Budget"
                val categoryId = (data["categoryId"] as? String)?.toLongOrNull()
                    ?: (data["categoryId"] as? Number)?.toLong()
                val amount = (data["amount"] as? Number)?.toDouble() ?: 0.0
                val currency = data["currency"] as? String ?: "MAD"
                val periodType = data["periodType"] as? String ?: "MONTHLY"
                val month = (data["month"] as? Number)?.toInt() ?: 1
                val year = (data["year"] as? Number)?.toInt() ?: 2026
                val rolloverEnabled = data["rolloverEnabled"] as? Boolean ?: false
                val createdAt = (data["createdAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()

                repository.insertBudget(
                    BudgetEntity(
                        id = id,
                        name = name,
                        categoryId = categoryId,
                        amount = amount,
                        currency = currency,
                        periodType = periodType,
                        month = month,
                        year = year,
                        rolloverEnabled = rolloverEnabled,
                        createdAt = createdAt
                    )
                )
                restoredCount++
            }

            // 5. Fetch Savings Goals
            val goalSnap = userDoc.collection("savingsGoals").get().await()
            for ((idx, doc) in goalSnap.documents.withIndex()) {
                val data = doc.data ?: continue
                val id = doc.id.toLongOrNull() ?: (idx + 1).toLong()
                val name = data["name"] as? String ?: "Objectif"
                val targetAmount = (data["targetAmount"] as? Number)?.toDouble() ?: 0.0
                val currentAmount = (data["currentAmount"] as? Number)?.toDouble() ?: 0.0
                val targetDate = (data["targetDate"] as? Number)?.toLong() ?: System.currentTimeMillis()
                val currency = data["currency"] as? String ?: "MAD"
                val associatedAccountId = (data["associatedAccountId"] as? String)?.toLongOrNull()
                    ?: (data["associatedAccountId"] as? Number)?.toLong()
                val notes = data["notes"] as? String ?: ""
                val createdAt = (data["createdAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()

                repository.insertSavingsGoal(
                    SavingsGoalEntity(
                        id = id,
                        name = name,
                        targetAmount = targetAmount,
                        currentAmount = currentAmount,
                        targetDate = targetDate,
                        currency = currency,
                        associatedAccountId = associatedAccountId,
                        notes = notes,
                        createdAt = createdAt
                    )
                )
                restoredCount++
            }

            // 6. Fetch Recurring Transactions
            val recSnap = userDoc.collection("recurringTransactions").get().await()
            for ((idx, doc) in recSnap.documents.withIndex()) {
                val data = doc.data ?: continue
                val id = doc.id.toLongOrNull() ?: (idx + 1).toLong()
                val title = data["title"] as? String ?: "Récurrent"
                val type = data["type"] as? String ?: "EXPENSE"
                val amount = (data["amount"] as? Number)?.toDouble() ?: 0.0
                val currency = data["currency"] as? String ?: "MAD"
                val accountId = (data["accountId"] as? String)?.toLongOrNull()
                    ?: (data["accountId"] as? Number)?.toLong() ?: 1L
                val categoryId = (data["categoryId"] as? String)?.toLongOrNull()
                    ?: (data["categoryId"] as? Number)?.toLong()
                val frequency = data["frequency"] as? String ?: "MONTHLY"
                val nextOccurrence = (data["nextOccurrence"] as? Number)?.toLong() ?: System.currentTimeMillis()
                val isActive = data["isActive"] as? Boolean ?: true
                val notes = data["notes"] as? String ?: ""
                val lastExecuted = (data["lastExecuted"] as? Number)?.toLong()
                val createdAt = (data["createdAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()

                repository.insertRecurring(
                    RecurringTransactionEntity(
                        id = id,
                        title = title,
                        type = type,
                        amount = amount,
                        currency = currency,
                        accountId = accountId,
                        categoryId = categoryId,
                        frequency = frequency,
                        nextOccurrence = nextOccurrence,
                        isActive = isActive,
                        notes = notes,
                        lastExecuted = lastExecuted,
                        createdAt = createdAt
                    )
                )
                restoredCount++
            }

            Log.d(TAG, "Successfully restored $restoredCount entities from Firestore")
            Result.success(restoredCount)
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring from Firebase Firestore", e)
            Result.failure(e)
        }
    }
}
