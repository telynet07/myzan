package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.data.entity.AccountEntity
import com.example.data.entity.CategoryEntity
import com.example.data.entity.SavingsGoalEntity
import com.example.model.AppCurrency
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AddAccountDialog(
    isArabic: Boolean,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, initialBalance: Double, currency: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var initialBalanceText by remember { mutableStateOf("0.0") }
    var selectedType by remember { mutableStateOf("CHECKING") }
    var error by remember { mutableStateOf<String?>(null) }

    val accountTypes = listOf(
        "CHECKING" to if (isArabic) "حساب جاري" else "Compte Courant",
        "CASH" to if (isArabic) "نقداً" else "Espèces",
        "SAVINGS" to if (isArabic) "حساب توفير" else "Épargne",
        "BANK" to if (isArabic) "حساب بنكي" else "Banque",
        "CARD" to if (isArabic) "بطاقة بنكية" else "Carte",
        "EWALLET" to if (isArabic) "محفظة إلكترونية" else "Portefeuille"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "إضافة حساب مالي" else "Nouveau compte") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(if (isArabic) "اسم الحساب" else "Nom du compte") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(if (isArabic) "نوع الحساب" else "Type de compte", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(accountTypes) { (type, label) ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = initialBalanceText,
                    onValueChange = { initialBalanceText = it; error = null },
                    label = { Text(if (isArabic) "الرصيد الافتتاحي ($currencyCode)" else "Solde initial ($currencyCode)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank()) {
                    error = if (isArabic) "يرجى تحديد اسم الحساب" else "Le nom est obligatoire"
                    return@Button
                }
                val bal = initialBalanceText.replace(",", ".").toDoubleOrNull() ?: 0.0
                val colorHex = when (selectedType) {
                    "CHECKING" -> "#0D5C3A"
                    "SAVINGS" -> "#2563EB"
                    "CASH" -> "#16A34A"
                    "CARD" -> "#D4A017"
                    else -> "#8B5CF6"
                }
                onSave(name.trim(), selectedType, bal, currencyCode, colorHex)
            }) {
                Text(if (isArabic) "حفظ" else "Créer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Annuler")
            }
        }
    )
}

@Composable
fun AddBudgetDialog(
    categories: List<CategoryEntity>,
    isArabic: Boolean,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (name: String, categoryId: Long?, amount: Double, currency: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedCurrencyCode by remember { mutableStateOf(currencyCode) }
    var isGlobal by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val expenseCategories = categories.filter { it.type == "EXPENSE" }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "إنشاء ميزانية جديدة" else "Nouveau Budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(if (isArabic) "اسم الميزانية" else "Nom du budget") },
                    placeholder = { Text("Ex: Alimentation, Plafond Mensuel") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isGlobal,
                        onClick = { isGlobal = false },
                        label = { Text(if (isArabic) "حسب الفئة" else "Par Catégorie") }
                    )
                    FilterChip(
                        selected = isGlobal,
                        onClick = {
                            isGlobal = true
                            selectedCategoryId = null
                        },
                        label = { Text(if (isArabic) "ميزانية شاملة" else "Budget Global") }
                    )
                }

                if (!isGlobal) {
                    Text(if (isArabic) "الفئة المستهدفة" else "Catégorie ciblée", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(expenseCategories) { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = {
                                    selectedCategoryId = cat.id
                                    if (name.isBlank()) name = cat.name
                                },
                                label = { Text(if (isArabic && cat.nameAr.isNotBlank()) cat.nameAr else cat.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text(if (isArabic) "سقف المصاريف ($selectedCurrencyCode)" else "Plafond du budget ($selectedCurrencyCode)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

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
                            modifier = Modifier.testTag("budget_currency_${c.code.lowercase()}")
                        )
                    }
                }

                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.replace(",", ".").toDoubleOrNull()
                if (amt == null || amt <= 0.0) {
                    error = if (isArabic) "يرجى إدخال سقف صالح" else "Montant invalide"
                    return@Button
                }
                val finalName = if (name.isBlank()) {
                    if (isGlobal) "Budget Global" else "Budget"
                } else name.trim()

                onSave(finalName, if (isGlobal) null else selectedCategoryId, amt, selectedCurrencyCode)
            }) {
                Text(if (isArabic) "حفظ" else "Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Annuler")
            }
        }
    )
}

@Composable
fun AddSavingsGoalDialog(
    isArabic: Boolean,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (name: String, targetAmount: Double, initialAmount: Double, targetDate: Long, currency: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var targetAmountText by remember { mutableStateOf("") }
    var initialAmountText by remember { mutableStateOf("0.0") }
    var selectedCurrencyCode by remember { mutableStateOf(currencyCode) }
    var selectedDurationMonths by remember { mutableIntStateOf(6) } // 3, 6, 12, 24
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val presets = listOf(
        Triple(if (isArabic) "صندوق الطوارئ (6 أشهر)" else "Fonds d'urgence", "35000", if (isArabic) "تأمين 6 أشهر من المصاريف" else "Sécurité financière en cas d'imprévu"),
        Triple(if (isArabic) "عطلة وسفر العائلة" else "Vacances & Voyage", "15000", if (isArabic) "تذكرة طيران وفندق" else "Voyage d'été et détente"),
        Triple(if (isArabic) "شراء حاسوب / هاتف" else "Achat High-Tech", "12000", if (isArabic) "حاسوب محمول للعمل" else "Nouvel ordinateur ou smartphone"),
        Triple(if (isArabic) "شراء سيارة" else "Apport Voiture", "40000", if (isArabic) "دفعة أولى للسيارة" else "Financement premier apport véhicule"),
        Triple(if (isArabic) "دفعة شراء شقة" else "Apport Immobilier", "100000", if (isArabic) "مشروع السكن المستقبلي" else "Apport initial pour acquisition logement")
    )

    val durationOptions = listOf(
        3 to if (isArabic) "3 أشهر" else "3 mois",
        6 to if (isArabic) "6 أشهر" else "6 mois",
        12 to if (isArabic) "سنة واحدة" else "1 an",
        24 to if (isArabic) "سنتين" else "2 ans"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "تحديد هدف ادخار جديد 🎯" else "Nouvel Objectif d'Épargne 🎯",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Templates / Presets
                Text(
                    text = if (isArabic) "💡 قوالب أهداف شائعة:" else "💡 Suggestions d'objectifs :",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { (presetName, presetAmt, presetNote) ->
                        FilterChip(
                            selected = name == presetName,
                            onClick = {
                                name = presetName
                                if (targetAmountText.isBlank() || targetAmountText == "0") {
                                    targetAmountText = presetAmt
                                }
                                if (notes.isBlank()) {
                                    notes = presetNote
                                }
                            },
                            label = { Text(presetName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(if (isArabic) "اسم الهدف المالي *" else "Nom de l'objectif financier *") },
                    placeholder = { Text("Ex: Fonds d'urgence, Voyage au Japon, MacBook") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_goal_name_input")
                )

                OutlinedTextField(
                    value = targetAmountText,
                    onValueChange = { targetAmountText = it; error = null },
                    label = { Text(if (isArabic) "المبلغ المستهدف ($selectedCurrencyCode) *" else "Montant cible ($selectedCurrencyCode) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_goal_target_amount_input")
                )

                OutlinedTextField(
                    value = initialAmountText,
                    onValueChange = { initialAmountText = it },
                    label = { Text(if (isArabic) "المبلغ المتوفر حالياً" else "Montant déjà épargné") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                // Currency selector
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
                            label = { Text("${c.code} (${c.symbol})") }
                        )
                    }
                }

                // Target Duration Presets
                Text(
                    text = if (isArabic) "المدة المستهدفة لتحقيق الهدف:" else "Délai souhaité pour atteindre l'objectif :",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(durationOptions) { (months, label) ->
                        FilterChip(
                            selected = selectedDurationMonths == months,
                            onClick = { selectedDurationMonths = months },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isArabic) "ملاحظات وتفاصيل المشروع" else "Notes / Projet personnel") },
                    placeholder = { Text("Ex: Compte dédié chez Attijariwafa, projet d'été...") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetAmt = targetAmountText.replace(",", ".").toDoubleOrNull()
                    if (name.isBlank() || targetAmt == null || targetAmt <= 0) {
                        error = if (isArabic) "يرجى إدخال اسم ومبلغ هدف صالحين" else "Veuillez renseigner un nom et un montant cible valides"
                        return@Button
                    }
                    val curAmt = initialAmountText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val cal = Calendar.getInstance().apply {
                        add(Calendar.MONTH, selectedDurationMonths)
                    }
                    val targetDate = cal.timeInMillis

                    onSave(name.trim(), targetAmt, curAmt, targetDate, selectedCurrencyCode, notes.trim())
                },
                modifier = Modifier.testTag("submit_savings_goal_button")
            ) {
                Text(if (isArabic) "إنشاء الهدف 🎯" else "Créer l'objectif 🎯")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Annuler")
            }
        }
    )
}

@Composable
fun ContributeGoalDialog(
    goal: SavingsGoalEntity,
    isArabic: Boolean,
    currencyCode: String,
    onDismiss: () -> Unit,
    onContribute: (amount: Double) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var isWithdrawal by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val quickAmounts = listOf(100.0, 500.0, 1000.0, 2500.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "مساهمة في: ${goal.name}" else "Mettre à jour : ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isWithdrawal,
                        onClick = { isWithdrawal = false },
                        label = { Text(if (isArabic) "➕ إيداع مدخرات" else "➕ Verser une épargne") }
                    )
                    FilterChip(
                        selected = isWithdrawal,
                        onClick = { isWithdrawal = true },
                        label = { Text(if (isArabic) "➖ سحب أموال" else "➖ Retirer des fonds") }
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text(if (isArabic) "المبلغ (${goal.currency})" else "Montant (${goal.currency})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contribute_amount_input")
                )

                // Quick amount chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickAmounts) { amt ->
                        FilterChip(
                            selected = false,
                            onClick = { amountText = amt.toInt().toString() },
                            label = { Text("+${amt.toInt()}") }
                        )
                    }
                }

                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.replace(",", ".").toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        error = if (isArabic) "يرجى إدخال مبلغ صحيح" else "Montant invalide"
                        return@Button
                    }
                    onContribute(if (isWithdrawal) -amt else amt)
                },
                modifier = Modifier.testTag("submit_contribution_button")
            ) {
                Text(if (isArabic) "تأكيد" else "Valider")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Annuler")
            }
        }
    )
}

@Composable
fun AddRecurringDialog(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    isArabic: Boolean,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        type: String,
        amount: Double,
        currency: String,
        accountId: Long,
        categoryId: Long?,
        frequency: String,
        startDate: Long,
        notes: String
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("EXPENSE") }
    var amountText by remember { mutableStateOf("") }
    var selectedCurrencyCode by remember { mutableStateOf(currencyCode) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 1L) }
    var selectedCategoryId by remember { mutableStateOf(categories.firstOrNull { it.type == type }?.id) }
    var frequency by remember { mutableStateOf("MONTHLY") }
    var selectedStartDateOption by remember { mutableStateOf("TODAY") } // TODAY, TOMORROW, IN_7_DAYS, FIRST_NEXT_MONTH
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val frequencies = listOf(
        "DAILY" to if (isArabic) "يومي" else "Quotidien",
        "WEEKLY" to if (isArabic) "أسبوعي" else "Hebdomadaire",
        "MONTHLY" to if (isArabic) "شهري" else "Mensuel",
        "YEARLY" to if (isArabic) "سنوي" else "Annuel"
    )

    val presets = listOf(
        Triple(if (isArabic) "إيجار السكن" else "Loyer Appartement", "EXPENSE", "MONTHLY"),
        Triple(if (isArabic) "اشتراك نيتفليكس" else "Netflix & Streaming", "EXPENSE", "MONTHLY"),
        Triple(if (isArabic) "إنترنت وألياف بصرية" else "Fibre Optique / Internet", "EXPENSE", "MONTHLY"),
        Triple(if (isArabic) "فاتورة الماء والكهرباء" else "Facture Eau & Électricité", "EXPENSE", "MONTHLY"),
        Triple(if (isArabic) "نادي رياضي" else "Salle de Sport / Fitness", "EXPENSE", "MONTHLY"),
        Triple(if (isArabic) "مشتريات أسبوعية" else "Courses Hebdomadaires", "EXPENSE", "WEEKLY"),
        Triple(if (isArabic) "راتب شهري" else "Salaire Mensuel", "INCOME", "MONTHLY")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "عملية دورية جديدة (اشتراك / نفقة ثابتة)" else "Nouvelle Récurrence (Abonnement / Charge fixe)",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Quick Presets
                Text(
                    text = if (isArabic) "💡 قوالب سريعة شائعة:" else "💡 Suggestions rapides :",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { (presetTitle, presetType, presetFreq) ->
                        FilterChip(
                            selected = title == presetTitle,
                            onClick = {
                                title = presetTitle
                                type = presetType
                                frequency = presetFreq
                                selectedCategoryId = categories.firstOrNull { it.type == presetType }?.id
                            },
                            label = { Text(presetTitle) }
                        )
                    }
                }

                // Type: Expense / Income
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == "EXPENSE",
                        onClick = {
                            type = "EXPENSE"
                            selectedCategoryId = categories.firstOrNull { it.type == "EXPENSE" }?.id
                        },
                        label = { Text(if (isArabic) "دفع دوري / نفقة ثابتة" else "Charge fixe (Dépense)") }
                    )
                    FilterChip(
                        selected = type == "INCOME",
                        onClick = {
                            type = "INCOME"
                            selectedCategoryId = categories.firstOrNull { it.type == "INCOME" }?.id
                        },
                        label = { Text(if (isArabic) "دخل دوري / راتب" else "Revenu régulier") }
                    )
                }

                // Title Input
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text(if (isArabic) "عنوان العملية *" else "Titre de l'opération *") },
                    placeholder = { Text("Ex: Loyer, Netflix, Salaire") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurring_title_input")
                )

                // Amount Input
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text(if (isArabic) "المبلغ الدوار ($selectedCurrencyCode) *" else "Montant récurrent ($selectedCurrencyCode) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurring_amount_input")
                )

                // Currency selector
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
                            modifier = Modifier.testTag("recurring_currency_${c.code.lowercase()}")
                        )
                    }
                }

                // Frequency / Interval Selector
                Text(
                    text = if (isArabic) "التكرار / الفترة الزمنية *" else "Périodicité / Intervalle *",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(frequencies) { (freq, label) ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(label) },
                            modifier = Modifier.testTag("recurring_freq_${freq.lowercase()}")
                        )
                    }
                }

                // Start Date / Next occurrence presets
                Text(
                    text = if (isArabic) "تاريخ أول استحقاق:" else "Première échéance :",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val dateOptions = listOf(
                        "TODAY" to if (isArabic) "اليوم" else "Aujourd'hui",
                        "TOMORROW" to if (isArabic) "غداً" else "Demain",
                        "IN_7_DAYS" to if (isArabic) "بعد 7 أيام" else "Dans 7 jours",
                        "FIRST_NEXT_MONTH" to if (isArabic) "1 من الشهر القادم" else "1er du mois prochain"
                    )
                    items(dateOptions) { (key, label) ->
                        FilterChip(
                            selected = selectedStartDateOption == key,
                            onClick = { selectedStartDateOption = key },
                            label = { Text(label) }
                        )
                    }
                }

                // Account Selection
                if (accounts.isNotEmpty()) {
                    Text(
                        text = if (isArabic) "الحساب المالي المرتبط:" else "Compte associé :",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(accounts) { acc ->
                            FilterChip(
                                selected = selectedAccountId == acc.id,
                                onClick = { selectedAccountId = acc.id },
                                label = { Text(acc.name) }
                            )
                        }
                    }
                }

                // Category Selection
                val relevantCategories = categories.filter { it.type == type }
                if (relevantCategories.isNotEmpty()) {
                    Text(
                        text = if (isArabic) "التصنيف / الفئة:" else "Catégorie :",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(relevantCategories) { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(if (isArabic && cat.nameAr.isNotBlank()) cat.nameAr else cat.name) }
                            )
                        }
                    }
                }

                // Notes input
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isArabic) "ملاحظات (اختياري)" else "Notes / Détails (optionnel)") },
                    placeholder = { Text("Ex: Numéro de contrat, prélèvement bancaire...") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (error != null) {
                    Text(
                        text = error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.replace(",", ".").toDoubleOrNull()
                    if (title.isBlank() || amt == null || amt <= 0.0) {
                        error = if (isArabic) "يرجى إدخال عنوان ومبلغ صالحين" else "Veuillez renseigner un titre et un montant valides"
                        return@Button
                    }

                    // Compute start date timestamp
                    val cal = Calendar.getInstance()
                    when (selectedStartDateOption) {
                        "TODAY" -> {} // now
                        "TOMORROW" -> cal.add(Calendar.DAY_OF_YEAR, 1)
                        "IN_7_DAYS" -> cal.add(Calendar.DAY_OF_YEAR, 7)
                        "FIRST_NEXT_MONTH" -> {
                            cal.add(Calendar.MONTH, 1)
                            cal.set(Calendar.DAY_OF_MONTH, 1)
                        }
                    }
                    val startDateMillis = cal.timeInMillis

                    onSave(
                        title.trim(),
                        type,
                        amt,
                        selectedCurrencyCode,
                        selectedAccountId,
                        selectedCategoryId,
                        frequency,
                        startDateMillis,
                        notes.trim()
                    )
                },
                modifier = Modifier.testTag("submit_recurring_button")
            ) {
                Text(if (isArabic) "حفظ وتفعيل" else "Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Annuler")
            }
        }
    )
}

