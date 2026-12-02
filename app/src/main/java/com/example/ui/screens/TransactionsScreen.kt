package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.entity.TransactionEntity
import com.example.model.AppCurrency
import com.example.model.CurrencyFormatter
import com.example.model.PeriodFilter
import com.example.model.TransactionFilterType
import com.example.model.TransactionWithDetails
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    transactions: List<TransactionWithDetails>,
    currency: AppCurrency,
    selectedPeriod: PeriodFilter,
    selectedType: TransactionFilterType,
    searchQuery: String,
    isArabic: Boolean,
    onPeriodSelected: (PeriodFilter) -> Unit,
    onTypeSelected: (TransactionFilterType) -> Unit,
    onSearchChanged: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDuplicateTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onOpenRecurring: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTxForDetails by remember { mutableStateOf<TransactionWithDetails?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("transactions_screen")
    ) {
        // Minimalist Header + Search & Filters
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isArabic) "العمليات" else "Transactions",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChanged,
                placeholder = {
                    Text(
                        if (isArabic)
                            "بحث بالوصف أو الفئة..."
                        else
                            "Rechercher une opération ou catégorie..."
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Rechercher",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChanged("") },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = "Effacer la recherche")
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_search_bar"),
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            if (searchQuery.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic)
                                "نتائج « $searchQuery » (${transactions.size})"
                            else
                                "${transactions.size} résultat(s) pour « $searchQuery »",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = { onSearchChanged("") },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Text(if (isArabic) "مسح" else "Effacer", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(PeriodFilter.entries) { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { onPeriodSelected(period) },
                        label = { Text(if (isArabic) period.labelAr else period.labelFr) },
                        modifier = Modifier.testTag("period_chip_${period.name.lowercase()}")
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(TransactionFilterType.entries) { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { onTypeSelected(type) },
                        label = { Text(if (isArabic) type.labelAr else type.labelFr) },
                        modifier = Modifier.testTag("type_chip_${type.name.lowercase()}")
                    )
                }

                item {
                    FilterChip(
                        selected = false,
                        onClick = onOpenRecurring,
                        leadingIcon = {
                            Icon(
                                Icons.Default.Repeat,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        label = { Text(if (isArabic) "الدورية" else "Récurrentes") },
                        modifier = Modifier.testTag("open_recurring_from_transactions")
                    )
                }
            }
        }

        // Clean Net Summary Bar
        val totalNet = transactions.sumOf { details ->
            val tx = details.transaction
            val conv = CurrencyFormatter.convert(tx.amount, tx.currency, currency.code)
            when (tx.type) {
                "INCOME" -> conv
                "EXPENSE" -> -conv
                else -> 0.0
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "${transactions.size} عملية" else "${transactions.size} opération(s)",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${if (totalNet >= 0) "+" else ""}${CurrencyFormatter.format(totalNet, currency.code)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (totalNet >= 0) IncomeGreen else ExpenseRed
                )
            }
        }

        if (transactions.isEmpty()) {
            if (searchQuery.isNotBlank()) {
                EmptyStateView(
                    title = if (isArabic) "لا توجد نتائج مطابقة" else "Aucun résultat trouvé",
                    subtitle = if (isArabic)
                        "لم نجد أي عملية تحتوي على « $searchQuery »."
                    else
                        "Aucune opération ne correspond à « $searchQuery ».",
                    actionLabel = if (isArabic) "إلغاء البحث" else "Effacer la recherche",
                    onAction = { onSearchChanged("") },
                    modifier = Modifier.testTag("search_empty_state")
                )
            } else {
                EmptyStateView(
                    title = if (isArabic) "لا توجد عمليات" else "Aucune opération",
                    subtitle = if (isArabic) "ستظهر هنا عمليات الدخل والمصروف الخاصة بك." else "Vos dépenses et revenus pour cette période apparaîtront ici."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(transactions, key = { it.transaction.id }) { txDetails ->
                    TransactionRowItem(
                        txDetails = txDetails,
                        currencyCode = currency.code,
                        isArabic = isArabic,
                        onClick = { selectedTxForDetails = txDetails }
                    )
                }
            }
        }
    }

    selectedTxForDetails?.let { details ->
        val tx = details.transaction
        ModalBottomSheet(
            onDismissRequest = { selectedTxForDetails = null },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (isArabic) "تفاصيل العملية" else "Détails de l'opération",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (isArabic) "النوع" else "Type", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = when (tx.type) {
                                    "INCOME" -> if (isArabic) "دخل (+)" else "Revenu (+)"
                                    "EXPENSE" -> if (isArabic) "مصروف (-)" else "Dépense (-)"
                                    else -> if (isArabic) "تحويل (⇆)" else "Virement (⇆)"
                                },
                                fontWeight = FontWeight.Bold,
                                color = when (tx.type) {
                                    "INCOME" -> IncomeGreen
                                    "EXPENSE" -> ExpenseRed
                                    else -> TransferBlue
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (isArabic) "المبلغ" else "Montant", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val conv = CurrencyFormatter.convert(tx.amount, tx.currency, currency.code)
                            val displayAmount = if (tx.currency.equals(currency.code, ignoreCase = true)) {
                                CurrencyFormatter.format(tx.amount, currency.code)
                            } else {
                                "${CurrencyFormatter.format(conv, currency.code)} (${CurrencyFormatter.format(tx.amount, tx.currency)})"
                            }
                            Text(displayAmount, fontWeight = FontWeight.Bold)
                        }

                        if (details.category != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isArabic) "الفئة" else "Catégorie", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(if (isArabic && details.category.nameAr.isNotBlank()) details.category.nameAr else details.category.name)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (isArabic) "الحساب" else "Compte", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(details.account?.name ?: "—")
                        }

                        if (tx.toAccountId != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isArabic) "إلى الحساب" else "Vers le compte", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(details.toAccount?.name ?: "—")
                            }
                        }

                        if (tx.merchant.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isArabic) "التاجر" else "Commerçant", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(tx.merchant)
                            }
                        }

                        if (tx.description.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isArabic) "الوصف" else "Description", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(tx.description)
                            }
                        }

                        if (tx.notes.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isArabic) "ملاحظات" else "Notes", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(tx.notes)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ListItem(
                        headlineContent = { Text(if (isArabic) "تعديل" else "Modifier") },
                        leadingContent = { Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                selectedTxForDetails = null
                                onEditTransaction(tx)
                            }
                    )
                    ListItem(
                        headlineContent = { Text(if (isArabic) "نسخ" else "Dupliquer") },
                        leadingContent = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = TransferBlue) },
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                selectedTxForDetails = null
                                onDuplicateTransaction(tx)
                            }
                    )
                    ListItem(
                        headlineContent = { Text(if (isArabic) "حذف" else "Supprimer", color = ExpenseRed) },
                        leadingContent = { Icon(Icons.Default.Delete, contentDescription = null, tint = ExpenseRed) },
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                selectedTxForDetails = null
                                onDeleteTransaction(tx)
                            }
                    )
                }
            }
        }
    }
}
