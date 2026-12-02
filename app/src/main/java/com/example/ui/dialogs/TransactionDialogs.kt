package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.AccountEntity
import com.example.data.entity.CategoryEntity
import com.example.data.entity.TransactionEntity
import com.example.model.AppCurrency
import com.example.ui.components.CategoryIconHelper
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue

import android.app.DatePickerDialog
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    initialType: String,
    editingTx: TransactionEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    currencyCode: String,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        type: String,
        amount: Double,
        currency: String,
        accountId: Long,
        toAccountId: Long?,
        categoryId: Long?,
        dateMillis: Long,
        description: String,
        paymentMethod: String,
        merchant: String,
        notes: String
    ) -> Unit
) {
    val context = LocalContext.current
    var selectedType by remember { mutableStateOf(editingTx?.type ?: initialType) }
    var amountText by remember { mutableStateOf(editingTx?.amount?.let { if (it > 0) it.toString() else "" } ?: "") }
    var selectedDateMillis by remember {
        mutableLongStateOf(editingTx?.timestamp ?: System.currentTimeMillis())
    }
    var selectedAccountId by remember {
        mutableLongStateOf(editingTx?.accountId ?: accounts.firstOrNull()?.id ?: 1L)
    }
    var selectedToAccountId by remember {
        mutableStateOf(editingTx?.toAccountId ?: accounts.getOrNull(1)?.id)
    }
    var selectedCategoryId by remember {
        mutableStateOf(editingTx?.categoryId ?: categories.firstOrNull { it.type == selectedType }?.id)
    }
    var descriptionText by remember { mutableStateOf(editingTx?.description ?: "") }
    var merchantText by remember { mutableStateOf(editingTx?.merchant ?: "") }
    var notesText by remember { mutableStateOf(editingTx?.notes ?: "") }
    var paymentMethod by remember { mutableStateOf(editingTx?.paymentMethod ?: "CASH") }
    var selectedCurrencyCode by remember { mutableStateOf(editingTx?.currency ?: currencyCode) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(accounts) {
        if (accounts.isNotEmpty() && accounts.none { it.id == selectedAccountId }) {
            selectedAccountId = accounts.first().id
        }
    }

    val relevantCategories = categories.filter { it.type == selectedType }

    // Date Picker Dialog setup
    val cal = remember(selectedDateMillis) {
        Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
    }
    val datePickerDialog = remember(context, selectedDateMillis) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply {
                    timeInMillis = selectedDateMillis
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                selectedDateMillis = newCal.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingTx != null) {
                        if (isArabic) "تعديل العملية" else "Modifier la transaction"
                    } else {
                        if (isArabic) "إضافة عملية جديدة" else "Nouvelle opération"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Fermer")
                }
            }

            // Type Tabs
            TabRow(
                selectedTabIndex = when (selectedType) {
                    "EXPENSE" -> 0
                    "INCOME" -> 1
                    else -> 2
                },
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                Tab(
                    selected = selectedType == "EXPENSE",
                    onClick = {
                        selectedType = "EXPENSE"
                        selectedCategoryId = categories.firstOrNull { it.type == "EXPENSE" }?.id
                    },
                    text = { Text(if (isArabic) "مصروف" else "Dépense", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedType == "INCOME",
                    onClick = {
                        selectedType = "INCOME"
                        selectedCategoryId = categories.firstOrNull { it.type == "INCOME" }?.id
                    },
                    text = { Text(if (isArabic) "دخل" else "Revenu", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedType == "TRANSFER",
                    onClick = {
                        selectedType = "TRANSFER"
                        selectedCategoryId = null
                    },
                    text = { Text(if (isArabic) "تحويل" else "Virement", fontWeight = FontWeight.SemiBold) }
                )
            }

            // 1. Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorMessage = null
                },
                label = { Text(if (isArabic) "المبلغ ($selectedCurrencyCode)" else "Montant ($selectedCurrencyCode)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("amount_input"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                isError = errorMessage != null,
                supportingText = errorMessage?.let { { Text(it, color = MaterialTheme.colorScheme.error) } }
            )

            // Currency Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isArabic) "العملة:" else "Devise :",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppCurrency.entries.forEach { c ->
                    FilterChip(
                        selected = selectedCurrencyCode == c.code,
                        onClick = { selectedCurrencyCode = c.code },
                        label = { Text("${c.code} (${c.symbol})") },
                        modifier = Modifier.testTag("tx_currency_${c.code.lowercase()}")
                    )
                }
            }

            // 2. Description Field
            OutlinedTextField(
                value = descriptionText,
                onValueChange = { descriptionText = it },
                label = { Text(if (isArabic) "الوصف" else "Description") },
                placeholder = { Text(if (isArabic) "مثال: تسوق Marjane، مطعم..." else "Ex: Courses, Restaurant...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("description_input"),
                singleLine = true
            )

            // 3. Interactive Date Picker Field
            val dateDisplayFormat = SimpleDateFormat(
                "EEEE dd MMMM yyyy",
                if (isArabic) Locale("ar") else Locale.FRENCH
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { datePickerDialog.show() }
            ) {
                OutlinedTextField(
                    value = dateDisplayFormat.format(Date(selectedDateMillis)).replaceFirstChar { it.uppercase() },
                    onValueChange = {},
                    readOnly = true,
                    enabled = false, // Prevents keyboard while allowing clicks handled by parent Box
                    label = { Text(if (isArabic) "تاريخ العملية" else "Date de l'opération") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { datePickerDialog.show() }) {
                            Icon(
                                imageVector = Icons.Default.EditCalendar,
                                contentDescription = "Choisir la date",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledLeadingIconColor = MaterialTheme.colorScheme.primary,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_date_input")
                )
            }

            // Category Selection (Expense / Income only)
            if (selectedType != "TRANSFER") {
                Text(
                    text = if (isArabic) "الفئة" else "Catégorie",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(relevantCategories) { cat ->
                        val isSelected = selectedCategoryId == cat.id
                        val catColor = CategoryIconHelper.parseColor(cat.colorHex)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(if (isArabic && cat.nameAr.isNotBlank()) cat.nameAr else cat.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryIconHelper.getIcon(cat.iconName),
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else catColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }
            }

            // Account Selection
            Text(
                text = if (selectedType == "TRANSFER") {
                    if (isArabic) "من حساب" else "Compte source"
                } else {
                    if (isArabic) "الحساب المستخدم" else "Compte"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(accounts) { acc ->
                    FilterChip(
                        selected = selectedAccountId == acc.id,
                        onClick = { selectedAccountId = acc.id },
                        label = { Text(acc.name) }
                    )
                }
            }

            // Destination Account for Transfer
            if (selectedType == "TRANSFER") {
                Text(
                    text = if (isArabic) "إلى حساب" else "Compte destinataire",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(accounts.filter { it.id != selectedAccountId }) { acc ->
                        FilterChip(
                            selected = selectedToAccountId == acc.id,
                            onClick = { selectedToAccountId = acc.id },
                            label = { Text(acc.name) }
                        )
                    }
                }
            }

            // Payment Method
            Text(
                text = if (isArabic) "طريقة الدفع" else "Mode de paiement",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "CASH" to if (isArabic) "نقداً" else "Espèces",
                    "CARD" to if (isArabic) "بطاقة" else "Carte",
                    "TRANSFER" to if (isArabic) "تحويل" else "Virement",
                    "OTHER" to if (isArabic) "أخرى" else "Autre"
                ).forEach { (method, label) ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(label) }
                    )
                }
            }

            // Merchant / Beneficiary
            if (selectedType != "TRANSFER") {
                OutlinedTextField(
                    value = merchantText,
                    onValueChange = { merchantText = it },
                    label = { Text(if (isArabic) "التاجر / المستفيد" else "Commerçant / Bénéficiaire") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            // Notes
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text(if (isArabic) "ملاحظات إضافية" else "Notes") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isArabic) "إلغاء" else "Annuler")
                }

                Button(
                    onClick = {
                        val parsed = amountText.replace(",", ".").toDoubleOrNull()
                        if (parsed == null || parsed <= 0.0) {
                            errorMessage = if (isArabic) "يرجى إدخال مبلغ صحيح أكبر من الصفر" else "Veuillez entrer un montant valide"
                            return@Button
                        }
                        if (selectedType == "TRANSFER" && (selectedToAccountId == null || selectedToAccountId == selectedAccountId)) {
                            errorMessage = if (isArabic) "يرجى اختيار حسابين مختلفين" else "Sélectionnez deux comptes distincts"
                            return@Button
                        }

                        onSave(
                            selectedType,
                            parsed,
                            selectedCurrencyCode,
                            selectedAccountId,
                            if (selectedType == "TRANSFER") selectedToAccountId else null,
                            if (selectedType != "TRANSFER") selectedCategoryId else null,
                            selectedDateMillis,
                            descriptionText.trim(),
                            paymentMethod,
                            merchantText.trim(),
                            notesText.trim()
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_transaction_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when (selectedType) {
                            "INCOME" -> IncomeGreen
                            "TRANSFER" -> TransferBlue
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                ) {
                    Text(if (isArabic) "حفظ" else "Enregistrer")
                }
            }
        }
    }
}

@Composable
fun DeleteConfirmDialog(
    itemTitle: String,
    isArabic: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isArabic) "تأكيد الحذف" else "Confirmation de suppression")
        },
        text = {
            Text(
                if (isArabic) "هل أنت متأكد من رغبتك في حذف « $itemTitle »؟ سيتم إعادة حساب الأرصدة تلقائياً."
                else "Êtes-vous sûr de vouloir supprimer « $itemTitle » ? Les soldes et budgets seront recalculés automatiquement."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(if (isArabic) "حذف" else "Supprimer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Annuler")
            }
        }
    )
}
