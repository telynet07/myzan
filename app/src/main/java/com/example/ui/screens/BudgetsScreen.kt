package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.entity.BudgetEntity
import com.example.model.AppCurrency
import com.example.model.BudgetProgress
import com.example.model.BudgetStatus
import com.example.model.CurrencyFormatter
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningOrange

@Composable
fun BudgetsScreen(
    budgets: List<BudgetProgress>,
    currency: AppCurrency,
    isArabic: Boolean,
    onAddBudget: () -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddBudget,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("add_budget_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nouveau Budget")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("budgets_screen"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isArabic) "الميزانيات" else "Budgets",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isArabic) "سقوف الإنفاق الشهري" else "Plafonds mensuels par catégorie",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (budgets.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        EmptyStateView(
                            title = if (isArabic) "لا توجد ميزانيات محددة" else "Aucun budget défini",
                            subtitle = if (isArabic) "أنشئ ميزانية لمتابعة سقوف الإنفاق الشهري." else "Créez un budget pour maîtriser vos limites de dépenses.",
                            actionLabel = if (isArabic) "إنشاء ميزانية" else "Créer un budget",
                            onAction = onAddBudget,
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PieChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(26.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        )
                    }
                }
            } else {
                items(budgets, key = { it.budget.id }) { bp ->
                    val statusColor = when (bp.status) {
                        BudgetStatus.SAFE -> IncomeGreen
                        BudgetStatus.WARNING_80 -> Color(0xFFEAB308)
                        BudgetStatus.WARNING_90 -> WarningOrange
                        BudgetStatus.EXCEEDED -> ExpenseRed
                    }

                    val cat = bp.category
                    val icon = CategoryIconHelper.getIcon(cat?.iconName)
                    val iconColor = CategoryIconHelper.parseColor(cat?.colorHex)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_card_${bp.budget.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(iconColor.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = iconColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = if (isArabic && cat?.nameAr?.isNotBlank() == true) cat.nameAr else bp.budget.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = if (bp.status == BudgetStatus.EXCEEDED) {
                                                if (isArabic) "تم تجاوز السقف" else "Plafond dépassé"
                                            } else {
                                                if (isArabic) "متبقي : ${CurrencyFormatter.format(bp.remainingAmount, currency.code)}"
                                                else "Reste : ${CurrencyFormatter.format(bp.remainingAmount, currency.code)}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = statusColor,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${bp.percentage.toInt()}%",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = statusColor
                                    )
                                    IconButton(onClick = { onDeleteBudget(bp.budget) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Supprimer",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            val progressFraction = (bp.percentage / 100.0).toFloat().coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = statusColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isArabic) "المستهلك : ${CurrencyFormatter.format(bp.spentAmount, currency.code)}"
                                    else "Dépensé : ${CurrencyFormatter.format(bp.spentAmount, currency.code)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val targetBudgetAmount = if (bp.convertedBudgetAmount > 0) bp.convertedBudgetAmount else CurrencyFormatter.convert(bp.budget.amount, bp.budget.currency, currency.code)
                                val targetBudgetFormatted = CurrencyFormatter.format(targetBudgetAmount, currency.code)
                                val displayTarget = if (bp.budget.currency.equals(currency.code, ignoreCase = true)) {
                                    targetBudgetFormatted
                                } else {
                                    "$targetBudgetFormatted (${CurrencyFormatter.format(bp.budget.amount, bp.budget.currency)})"
                                }
                                Text(
                                    text = if (isArabic) "السقف : $displayTarget"
                                    else "Plafond : $displayTarget",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
