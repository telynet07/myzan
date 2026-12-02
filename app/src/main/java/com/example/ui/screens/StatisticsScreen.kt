package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppCurrency
import com.example.model.CategorySpending
import com.example.model.CurrencyFormatter
import com.example.model.FinancialSummary
import com.example.model.PeriodFilter
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.DonutChart
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonthlyComparisonBarChart
import com.example.ui.components.PieChart
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen

@Composable
fun StatisticsScreen(
    summary: FinancialSummary,
    spendings: List<CategorySpending>,
    currency: AppCurrency,
    selectedPeriod: PeriodFilter,
    isArabic: Boolean,
    onPeriodSelected: (PeriodFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalExpense = spendings.sumOf { it.amount }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("statistics_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isArabic) "الإحصائيات" else "Statistiques",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (isArabic) "تحليل التدفقات والمصاريف" else "Analyse de vos flux financiers",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PeriodFilter.entries) { p ->
                    FilterChip(
                        selected = selectedPeriod == p,
                        onClick = { onPeriodSelected(p) },
                        label = { Text(if (isArabic) p.labelAr else p.labelFr) }
                    )
                }
            }
        }

        // Net Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isArabic) "الصافي المالي" else "Solde Net de la période",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${if (summary.netSavingsMonth >= 0) "+" else ""}${CurrencyFormatter.format(summary.netSavingsMonth, currency.code)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (summary.netSavingsMonth >= 0) IncomeGreen else ExpenseRed
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isArabic) "معدل الصرف اليومي" else "Moyenne / jour",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val dailyAvg = totalExpense / 30.0
                        Text(
                            text = CurrencyFormatter.format(dailyAvg, currency.code),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Comparison bar chart
        item {
            MonthlyComparisonBarChart(
                income = summary.totalIncomeMonth,
                expense = summary.totalExpenseMonth,
                currencyCode = currency.code
            )
        }

        // Monthly Spending Summary & Chart Card
        item {
            var chartType by remember { mutableStateOf("DONUT") }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("monthly_spending_summary_view"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isArabic) "توزيع مصاريف الشهر" else "Répartition des dépenses",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (isArabic) "حسب الفئات الأكثر إنفاقاً" else "Par catégories principales",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (spendings.isEmpty() || totalExpense <= 0) {
                        EmptyStateView(
                            title = if (isArabic) "لا توجد مصاريف مسجلة" else "Aucune dépense enregistrée",
                            subtitle = if (isArabic) "أضف مصاريفك لعرض الرسوم البيانية هنا." else "Ajoutez des dépenses pour visualiser leur répartition."
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            FilterChip(
                                selected = chartType == "DONUT",
                                onClick = { chartType = "DONUT" },
                                label = { Text(if (isArabic) "حلقي" else "Anneau") },
                                modifier = Modifier.testTag("stats_toggle_donut")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            FilterChip(
                                selected = chartType == "PIE",
                                onClick = { chartType = "PIE" },
                                label = { Text(if (isArabic) "دائري" else "Secteurs") },
                                modifier = Modifier.testTag("stats_toggle_pie")
                            )
                        }

                        if (chartType == "PIE") {
                            PieChart(
                                spendings = spendings,
                                totalAmount = totalExpense,
                                currencyCode = currency.code
                            )
                        } else {
                            DonutChart(
                                spendings = spendings,
                                totalAmount = totalExpense,
                                currencyCode = currency.code,
                                centerLabel = if (isArabic) "إجمالي المصاريف" else "Total"
                            )
                        }
                    }
                }
            }
        }

        if (spendings.isNotEmpty()) {
            item {
                Text(
                    text = if (isArabic) "تفاصيل الفئات" else "Détail par catégorie",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            itemsIndexed(spendings) { index, item ->
                val catColor = CategoryIconHelper.parseColor(item.category.colorHex)
                val icon = CategoryIconHelper.getIcon(item.category.iconName)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_spending_item_${item.category.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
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
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(catColor.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = catColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "${index + 1}. ${if (isArabic && item.category.nameAr.isNotBlank()) item.category.nameAr else item.category.name}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = if (isArabic) "${item.count} عمليات" else "${item.count} opération(s)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.format(item.amount, currency.code),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ExpenseRed
                                )
                                Text(
                                    text = "${item.percentage.toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val frac = (item.percentage / 100.0).toFloat().coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = catColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }
    }
}
