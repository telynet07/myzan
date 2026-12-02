package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.AccountEntity
import com.example.data.entity.CategoryEntity
import com.example.data.entity.RecurringTransactionEntity
import com.example.data.entity.SavingsGoalEntity
import com.example.data.entity.TransactionEntity
import com.example.model.AccountWithBalance
import com.example.model.AppCurrency
import com.example.model.CurrencyFormatter
import com.example.model.TransactionWithDetails
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.AccentGold
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsManagerScreen(
    accountsWithBalance: List<AccountWithBalance>,
    currency: AppCurrency,
    isArabic: Boolean,
    onBack: () -> Unit,
    onAddAccount: () -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isArabic) "إدارة الحسابات المالية" else "Gestion des Comptes") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddAccount,
                modifier = Modifier.testTag("add_account_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Ajouter un compte")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(accountsWithBalance) { item ->
                val acc = item.account
                val color = CategoryIconHelper.parseColor(acc.colorHex)
                val icon = when (acc.type) {
                    "CASH" -> Icons.Default.Wallet
                    "SAVINGS" -> Icons.Default.Savings
                    "CARD" -> Icons.Default.CreditCard
                    else -> Icons.Default.AccountBalance
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(color.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(imageVector = icon, contentDescription = null, tint = color)
                                }
                                Column {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Type : ${acc.type} • Devise : ${acc.currency}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            IconButton(onClick = { onDeleteAccount(acc) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (isArabic) "الرصيد الأولي" else "Solde initial",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = CurrencyFormatter.format(acc.initialBalance, acc.currency),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (isArabic) "الرصيد الفعلي الحالي" else "Solde Actuel Calculé",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = CurrencyFormatter.format(item.currentBalance, acc.currency),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (item.currentBalance >= 0) IncomeGreen else ExpenseRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalsScreen(
    goals: List<SavingsGoalEntity>,
    currency: AppCurrency,
    isArabic: Boolean,
    onBack: () -> Unit,
    onAddGoal: () -> Unit,
    onContribute: (SavingsGoalEntity) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") } // "ALL", "ACTIVE", "COMPLETED"

    val totalSavedConverted = goals.sumOf {
        CurrencyFormatter.convert(it.currentAmount, it.currency, currency.code)
    }
    val totalTargetConverted = goals.sumOf {
        CurrencyFormatter.convert(it.targetAmount, it.currency, currency.code)
    }
    val overallProgressFraction = if (totalTargetConverted > 0) {
        (totalSavedConverted / totalTargetConverted).toFloat().coerceIn(0f, 1f)
    } else 0f
    val overallPct = (overallProgressFraction * 100).toInt()

    val completedCount = goals.count { it.currentAmount >= it.targetAmount }
    val activeCount = goals.size - completedCount

    val filteredGoals = when (selectedFilter) {
        "ACTIVE" -> goals.filter { it.currentAmount < it.targetAmount }
        "COMPLETED" -> goals.filter { it.currentAmount >= it.targetAmount }
        else -> goals
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isArabic) "أهداف الادخار المالي" else "Objectifs d'Épargne") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddGoal,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_goal_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nouvel objectif")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("savings_goals_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Summary Header Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_overview_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(AccentGold.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Savings,
                                        contentDescription = null,
                                        tint = AccentGold,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isArabic) "إجمالي المدخرات المحققة" else "Total Épargné Global",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = CurrencyFormatter.format(totalSavedConverted, currency.code),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // Percentage Pill
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (overallPct >= 100) IncomeGreen.copy(alpha = 0.15f) else AccentGold.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "$overallPct%",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (overallPct >= 100) IncomeGreen else AccentGold
                                )
                            }
                        }

                        // Progress Bar with Milestone Markers
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                LinearProgressIndicator(
                                    progress = { overallProgressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = if (overallPct >= 100) IncomeGreen else AccentGold,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isArabic) "الهدف الكلي: ${CurrencyFormatter.format(totalTargetConverted, currency.code)}"
                                    else "Cible totale : ${CurrencyFormatter.format(totalTargetConverted, currency.code)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isArabic) "$activeCount قيد التنفيذ • $completedCount مكتمل"
                                    else "$activeCount en cours • $completedCount atteint(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Filter Chips
            if (goals.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedFilter == "ALL",
                            onClick = { selectedFilter = "ALL" },
                            label = {
                                Text(if (isArabic) "الكل (${goals.size})" else "Tous (${goals.size})")
                            },
                            modifier = Modifier.testTag("filter_goal_all")
                        )
                        FilterChip(
                            selected = selectedFilter == "ACTIVE",
                            onClick = { selectedFilter = "ACTIVE" },
                            label = {
                                Text(if (isArabic) "قيد التنفيذ ($activeCount)" else "En cours ($activeCount)")
                            },
                            modifier = Modifier.testTag("filter_goal_active")
                        )
                        FilterChip(
                            selected = selectedFilter == "COMPLETED",
                            onClick = { selectedFilter = "COMPLETED" },
                            label = {
                                Text(if (isArabic) "مكتملة 🎉 ($completedCount)" else "Atteints 🎉 ($completedCount)")
                            },
                            modifier = Modifier.testTag("filter_goal_completed")
                        )
                    }
                }
            }

            // Goals List
            if (filteredGoals.isEmpty()) {
                item {
                    EmptyStateView(
                        message = if (goals.isEmpty()) {
                            if (isArabic) "لم تقم بتحديد أهداف ادخار بعد.\nانقر على زر + للبدء في خطة ادخار جديدة !"
                            else "Aucun objectif d'épargne défini.\nAppuyez sur le bouton + pour créer votre premier projet !"
                        } else {
                            if (isArabic) "لا توجد أهداف مطابقة لهذا التصفية"
                            else "Aucun objectif dans cette catégorie"
                        },
                        icon = {
                            Icon(
                                Icons.Default.TrackChanges,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = AccentGold
                            )
                        }
                    )
                }
            } else {
                items(filteredGoals) { goal ->
                    val progressFraction = (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
                    val pct = (progressFraction * 100).toInt()
                    val remaining = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0.0)
                    val isCompleted = goal.currentAmount >= goal.targetAmount

                    // Target date & months calculation
                    val now = System.currentTimeMillis()
                    val diffDays = ((goal.targetDate - now) / (24L * 3600 * 1000)).coerceAtLeast(0)
                    val monthsRemaining = (diffDays / 30.0).coerceAtLeast(1.0)
                    val monthlyTarget = remaining / monthsRemaining

                    // Contextual Icon selection based on goal name
                    val goalIcon = remember(goal.name) {
                        val lower = goal.name.lowercase()
                        when {
                            lower.contains("urgence") || lower.contains("طوارئ") || lower.contains("fonds") -> Icons.Default.Security
                            lower.contains("vacance") || lower.contains("voyage") || lower.contains("سفر") || lower.contains("عطلة") -> Icons.Default.Flight
                            lower.contains("tech") || lower.contains("ordinateur") || lower.contains("laptop") || lower.contains("pc") || lower.contains("phone") || lower.contains("حاسوب") -> Icons.Default.Laptop
                            lower.contains("voiture") || lower.contains("auto") || lower.contains("moto") || lower.contains("سيارة") -> Icons.Default.DirectionsCar
                            lower.contains("maison") || lower.contains("immo") || lower.contains("logement") || lower.contains("منزل") || lower.contains("شقة") -> Icons.Default.Home
                            else -> Icons.Default.TrackChanges
                        }
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("goal_item_${goal.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCompleted) {
                                IncomeGreen.copy(alpha = 0.05f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Top Row: Goal icon + Name + Percent + Delete
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isCompleted) IncomeGreen.copy(alpha = 0.15f)
                                                else MaterialTheme.colorScheme.primaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = goalIcon,
                                            contentDescription = null,
                                            tint = if (isCompleted) IncomeGreen else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = goal.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        if (goal.notes.isNotBlank()) {
                                            Text(
                                                text = goal.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isCompleted) IncomeGreen.copy(alpha = 0.15f) else AccentGold.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "$pct%",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isCompleted) IncomeGreen else AccentGold
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteGoal(goal) },
                                        modifier = Modifier.testTag("delete_goal_${goal.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Supprimer l'objectif",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            // Visual Progress Bar with Progress Track
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    LinearProgressIndicator(
                                        progress = { progressFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp)),
                                        color = if (isCompleted) IncomeGreen else AccentGold,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }

                                // Milestone Ticks Row (25%, 50%, 75%, 100%)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    listOf(25, 50, 75, 100).forEach { tick ->
                                        Text(
                                            text = "$tick%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (pct >= tick) {
                                                if (isCompleted) IncomeGreen else AccentGold
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            },
                                            fontWeight = if (pct >= tick) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }

                            // Amounts details: Saved vs Target vs Remaining
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = if (isArabic) "تم توفيره" else "Épargné",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = CurrencyFormatter.format(goal.currentAmount, goal.currency),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isCompleted) IncomeGreen else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (isArabic) "المتبقي" else "Reste à épargner",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = CurrencyFormatter.format(remaining, goal.currency),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isCompleted) IncomeGreen else ExpenseRed.copy(alpha = 0.8f)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isArabic) "الهدف" else "Objectif Cible",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = CurrencyFormatter.format(goal.targetAmount, goal.currency),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }

                            // Recommendation or Success Banner
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCompleted) {
                                    IncomeGreen.copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isCompleted) {
                                        Text(
                                            text = if (isArabic) "🎉 مبروك ! لقد حققت هدفك المالي بنجاح تام."
                                            else "🎉 Félicitations ! Vous avez atteint cet objectif d'épargne avec succès.",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = IncomeGreen
                                        )
                                    } else {
                                        val dateStr = remember(goal.targetDate) {
                                            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(goal.targetDate))
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = if (isArabic) "💡 للوصول للهدف قبل $dateStr : ادخر ${CurrencyFormatter.format(monthlyTarget, goal.currency)}/شهر"
                                                else "💡 Pour réussir avant le $dateStr : épargnez environ ${CurrencyFormatter.format(monthlyTarget, goal.currency)}/mois",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = if (isArabic) "المتبقي: $diffDays يوماً" else "Échéance : dans $diffDays jours",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Action Button: Add deposit or withdraw
                            Button(
                                onClick = { onContribute(goal) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("contribute_goal_${goal.id}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCompleted) IncomeGreen else MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    Icons.Default.Savings,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isArabic) "إيداع أو سحب مساهمة (+ / -)" else "Enregistrer une contribution (+ / -)"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringManagerScreen(
    recurringList: List<RecurringTransactionEntity>,
    accounts: List<AccountEntity> = emptyList(),
    categories: List<CategoryEntity> = emptyList(),
    currency: AppCurrency,
    isArabic: Boolean,
    onBack: () -> Unit,
    onAddRecurring: () -> Unit,
    onToggleActive: (RecurringTransactionEntity) -> Unit,
    onExecuteNow: (RecurringTransactionEntity) -> Unit,
    onCheckDue: () -> Unit = {},
    onDelete: (RecurringTransactionEntity) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, EXPENSE, INCOME, ACTIVE

    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val filteredList = remember(recurringList, selectedFilter) {
        when (selectedFilter) {
            "EXPENSE" -> recurringList.filter { it.type == "EXPENSE" }
            "INCOME" -> recurringList.filter { it.type == "INCOME" }
            "ACTIVE" -> recurringList.filter { it.isActive }
            else -> recurringList
        }
    }

    // Monthly commitments calculation (convert each frequency to monthly equivalent)
    val monthlyFixedExpenses = remember(recurringList, currency) {
        recurringList.filter { it.isActive && it.type == "EXPENSE" }.sumOf { rec ->
            val converted = CurrencyFormatter.convert(rec.amount, rec.currency, currency.code)
            when (rec.frequency.uppercase()) {
                "DAILY" -> converted * 30.0
                "WEEKLY" -> converted * 4.33
                "MONTHLY" -> converted
                "QUARTERLY" -> converted / 3.0
                "YEARLY" -> converted / 12.0
                else -> converted
            }
        }
    }

    val activeCount = recurringList.count { it.isActive }
    val nextUpcoming = recurringList.filter { it.isActive }.minByOrNull { it.nextOccurrence }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isArabic) "العمليات الدورية والاشتراكات" else "Transactions Récurrentes") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onCheckDue,
                        modifier = Modifier.testTag("check_due_recurring_btn")
                    ) {
                        Icon(
                            Icons.Default.Sync,
                            contentDescription = if (isArabic) "مزامنة الاستحقاقات" else "Vérifier les échéances"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddRecurring,
                modifier = Modifier.testTag("add_recurring_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nouvelle récurrence")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("recurring_manager_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Monthly Fixed Commitments Summary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "تقدير المصاريف الثابتة شهرياً" else "Charges fixes estimées / mois",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Repeat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "$activeCount / ${recurringList.size} ${if (isArabic) "نشطة" else "actives"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Text(
                            text = CurrencyFormatter.format(monthlyFixedExpenses, currency.code),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        // Next Upcoming Banner
                        if (nextUpcoming != null) {
                            val now = System.currentTimeMillis()
                            val diffDays = ((nextUpcoming.nextOccurrence - now) / (24L * 3600 * 1000)).toInt()
                            val relativeText = when {
                                nextUpcoming.nextOccurrence <= now -> if (isArabic) "مستحق الآن / متأخر" else "Échéance atteinte !"
                                diffDays == 0 -> if (isArabic) "اليوم" else "Aujourd'hui"
                                diffDays == 1 -> if (isArabic) "غداً" else "Demain"
                                else -> if (isArabic) "خلال $diffDays أيام" else "Dans $diffDays jours"
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "القادم: ${nextUpcoming.title}" else "Prochaine : ${nextUpcoming.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = relativeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (nextUpcoming.nextOccurrence <= now) ExpenseRed else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Filter Chips Row
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val filters = listOf(
                        "ALL" to if (isArabic) "الكل (${recurringList.size})" else "Toutes (${recurringList.size})",
                        "EXPENSE" to if (isArabic) "نفقات ثابتة" else "Dépenses fixes",
                        "INCOME" to if (isArabic) "مداخيل دورية" else "Revenus réguliers",
                        "ACTIVE" to if (isArabic) "النشطة فقط" else "Actives uniquement"
                    )
                    items(filters) { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Items List or Empty State
            if (filteredList.isEmpty()) {
                item {
                    EmptyStateView(
                        title = if (isArabic) "لا توجد عمليات دورية" else "Aucune opération récurrente",
                        subtitle = if (isArabic)
                            "أضف إيجار السكن، اشتراكات الإنترنت، أو الراتب الشهري لتسجيلها ومتابعتها تلقائياً."
                        else
                            "Ajoutez votre loyer, vos abonnements streaming ou vos charges fixes pour les automatiser facilement.",
                        actionLabel = if (isArabic) "إضافة عملية دورية" else "Ajouter une récurrence",
                        onAction = onAddRecurring
                    )
                }
            } else {
                items(filteredList) { item ->
                    val now = System.currentTimeMillis()
                    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.FRENCH)
                    val nextDateStr = sdf.format(Date(item.nextOccurrence))
                    val diffDays = ((item.nextOccurrence - now) / (24L * 3600 * 1000)).toInt()

                    val category = categoryMap[item.categoryId]
                    val account = accountMap[item.accountId]

                    val (freqLabel, freqColor) = when (item.frequency.uppercase()) {
                        "DAILY" -> (if (isArabic) "يومي" else "Quotidien") to Color(0xFFF59E0B)
                        "WEEKLY" -> (if (isArabic) "أسبوعي" else "Hebdomadaire") to TransferBlue
                        "YEARLY" -> (if (isArabic) "سنوي" else "Annuel") to Color(0xFF0D9488)
                        else -> (if (isArabic) "شهري" else "Mensuel") to Color(0xFF8B5CF6)
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recurring_item_${item.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Row 1: Category Icon + Title + Switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val catColor = category?.colorHex?.let { CategoryIconHelper.parseColor(it) } ?: MaterialTheme.colorScheme.primary
                                    val catIcon = category?.iconName?.let { CategoryIconHelper.getIcon(it) } ?: Icons.Default.Repeat

                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(catColor.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = catIcon,
                                            contentDescription = null,
                                            tint = catColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Frequency Badge
                                            Text(
                                                text = freqLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = freqColor
                                            )
                                            if (account != null) {
                                                Text(
                                                    text = "• ${account.name}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                Switch(
                                    checked = item.isActive,
                                    onCheckedChange = { onToggleActive(item) },
                                    modifier = Modifier.testTag("recurring_switch_${item.id}")
                                )
                            }

                            // Notes if present
                            if (item.notes.isNotBlank()) {
                                Text(
                                    text = item.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )

                            // Row 2: Amount & Next Occurrence & Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${if (item.type == "INCOME") "+ " else "- "}${CurrencyFormatter.format(item.amount, item.currency)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (item.type == "INCOME") IncomeGreen else ExpenseRed
                                    )

                                    // Next due status badge
                                    val statusText = when {
                                        !item.isActive -> if (isArabic) "⏸️ متوقفة مؤقتاً" else "⏸️ En pause"
                                        item.nextOccurrence <= now -> if (isArabic) "⚠️ مستحقة الآن" else "⚠️ Échéance dépassée"
                                        diffDays == 0 -> if (isArabic) "⏰ اليوم" else "⏰ Aujourd'hui"
                                        diffDays == 1 -> if (isArabic) "📅 غداً" else "📅 Demain"
                                        else -> if (isArabic) "📅 $nextDateStr ($diffDays ي)" else "📅 $nextDateStr (dans ${diffDays}j)"
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            !item.isActive -> MaterialTheme.colorScheme.onSurfaceVariant
                                            item.nextOccurrence <= now -> ExpenseRed
                                            diffDays <= 2 -> AccentGold
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = if (item.nextOccurrence <= now) FontWeight.Bold else FontWeight.Normal
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onExecuteNow(item) },
                                        modifier = Modifier.testTag("execute_recurring_now_${item.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isArabic) "تنفيذ" else "Exécuter")
                                    }
                                    IconButton(
                                        onClick = { onDelete(item) },
                                        modifier = Modifier.testTag("delete_recurring_${item.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Supprimer",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialCalendarScreen(
    transactions: List<TransactionWithDetails>,
    currency: AppCurrency,
    isArabic: Boolean,
    onBack: () -> Unit
) {
    val cal = Calendar.getInstance()
    var selectedDay by remember { mutableIntStateOf(cal.get(Calendar.DAY_OF_MONTH)) }

    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val curMonth = cal.get(Calendar.MONTH)
    val curYear = cal.get(Calendar.YEAR)

    // Map day to transactions
    val dayMap = transactions.filter {
        val c = Calendar.getInstance().apply { timeInMillis = it.transaction.timestamp }
        c.get(Calendar.MONTH) == curMonth && c.get(Calendar.YEAR) == curYear
    }.groupBy {
        val c = Calendar.getInstance().apply { timeInMillis = it.transaction.timestamp }
        c.get(Calendar.DAY_OF_MONTH)
    }

    val selectedDayTxs = dayMap[selectedDay] ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isArabic) "التقويم المالي" else "Calendrier Financier") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val monthFormat = SimpleDateFormat("MMMM yyyy", if (isArabic) Locale("ar") else Locale.FRENCH)
            Text(
                text = monthFormat.format(cal.time).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

            // Calendar Day Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items((1..daysInMonth).toList()) { day ->
                    val isSelected = selectedDay == day
                    val txs = dayMap[day] ?: emptyList()
                    val hasIncome = txs.any { it.transaction.type == "INCOME" }
                    val hasExpense = txs.any { it.transaction.type == "EXPENSE" }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            )
                            .clickable { selectedDay = day },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "$day",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            // Indicator dots
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (hasIncome) {
                                    Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(IncomeGreen))
                                }
                                if (hasExpense) {
                                    Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(ExpenseRed))
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Selected Day transactions
            Text(
                text = if (isArabic) "عمليات يوم $selectedDay" else "Opérations du jour $selectedDay",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            if (selectedDayTxs.isEmpty()) {
                EmptyStateView(
                    message = if (isArabic) "لا توجد عمليات مسجلة في هذا اليوم" else "Aucune opération enregistrée pour ce jour"
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(selectedDayTxs) { txDetails ->
                        TransactionRowItem(
                            txDetails = txDetails,
                            currencyCode = currency.code,
                            isArabic = isArabic,
                            onClick = {}
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupabaseSchemaViewerScreen(
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Architecture & Schéma PostgreSQL") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Modèle Supabase / PostgreSQL & RLS",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "L'application Mizan Finance utilise une architecture offline-first avec base Room locale et schéma PostgreSQL normalisé avec sécurité Row Level Security (RLS) prête pour la synchronisation.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = """
-- Schema Mizan Finance Supabase PostgreSQL
CREATE TABLE profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id),
    full_name TEXT,
    email TEXT,
    default_currency TEXT DEFAULT 'MAD',
    language TEXT DEFAULT 'fr',
    theme TEXT DEFAULT 'system',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE accounts (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID REFERENCES auth.users(id),
    name TEXT NOT NULL,
    account_type TEXT NOT NULL,
    currency TEXT DEFAULT 'MAD',
    initial_balance DECIMAL(15,2) DEFAULT 0.00,
    is_archived BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE transactions (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID REFERENCES auth.users(id),
    account_id BIGINT REFERENCES accounts(id) ON DELETE CASCADE,
    to_account_id BIGINT REFERENCES accounts(id) ON DELETE SET NULL,
    category_id BIGINT REFERENCES categories(id) ON DELETE SET NULL,
    transaction_type TEXT NOT NULL, -- EXPENSE, INCOME, TRANSFER
    amount DECIMAL(15,2) NOT NULL,
    currency TEXT DEFAULT 'MAD',
    timestamp TIMESTAMPTZ NOT NULL,
    description TEXT,
    payment_method TEXT DEFAULT 'CASH',
    merchant TEXT,
    notes TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- RLS Policies
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE transactions ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can only access own transactions" 
ON transactions FOR ALL 
USING (auth.uid() = user_id);
                            """.trimIndent(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }
            }
        }
    }
}
