package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.CloudSyncStatus
import com.example.model.AppCurrency
import com.example.ui.theme.ExpenseRed
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CsvExportType {
    TRANSACTIONS,
    BUDGETS,
    FULL_REPORT
}

@Composable
fun ProfileScreen(
    currency: AppCurrency,
    isArabic: Boolean,
    isDarkTheme: Boolean?,
    cloudSyncStatus: CloudSyncStatus = CloudSyncStatus(),
    onCurrencySelected: (AppCurrency) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenCalendar: () -> Unit,
    onResetData: () -> Unit,
    onSignInGoogle: () -> Unit = {},
    onSignOutGoogle: () -> Unit = {},
    onSyncFirebase: () -> Unit = {},
    onRestoreFirebase: () -> Unit = {},
    onBackupToDrive: () -> Unit = {},
    onRestoreFromDrive: () -> Unit = {},
    onExportBackupJson: suspend () -> String = { "" },
    onImportBackupJson: (String) -> Unit = {},
    onExportTransactionsCsv: () -> String = { "" },
    onExportBudgetsCsv: () -> String = { "" },
    onExportFullReportCsv: () -> String = { "" },
    onExportCsv: () -> String = onExportFullReportCsv,
    modifier: Modifier = Modifier
) {
    var showExportDialog by remember { mutableStateOf(false) }
    var selectedExportType by remember { mutableStateOf(CsvExportType.FULL_REPORT) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showFirebaseRestoreDialog by remember { mutableStateOf(false) }
    var showImportJsonDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimalist Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isArabic) "حسابي والإعدادات" else "Profil & Réglages",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (isArabic) "المزامنة السحابية والتفضيلات" else "Sauvegarde cloud et préférences",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Google Account & Cloud Sync Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("google_drive_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (cloudSyncStatus.isSignedIn) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (cloudSyncStatus.isSignedIn) Icons.Default.CloudDone else Icons.Default.CloudSync,
                                    contentDescription = null,
                                    tint = if (cloudSyncStatus.isSignedIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column {
                                if (cloudSyncStatus.isSignedIn && cloudSyncStatus.userProfile != null) {
                                    Text(
                                        text = cloudSyncStatus.userProfile.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = cloudSyncStatus.userProfile.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = if (isArabic) "حساب Google" else "Compte Google",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = if (isArabic) "سجّل الدخول لحفظ واسترجاع بياناتك" else "Synchronisez vos données entre appareils",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (cloudSyncStatus.isSignedIn) {
                            IconButton(
                                onClick = onSignOutGoogle,
                                modifier = Modifier.testTag("btn_google_sign_out")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Logout,
                                    contentDescription = "Déconnexion Google",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    val sdf = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
                    val lastSyncStr = remember(cloudSyncStatus.lastSyncTimestamp) {
                        cloudSyncStatus.lastSyncTimestamp?.let { sdf.format(Date(it)) }
                    }

                    if (cloudSyncStatus.isSignedIn) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (lastSyncStr != null) {
                                        if (isArabic) "آخر مزامنة : $lastSyncStr" else "Dernière synchro : $lastSyncStr"
                                    } else {
                                        if (isArabic) "متصل وجاهز للمزامنة" else "Connecté · Prêt à synchroniser"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (cloudSyncStatus.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    if (!cloudSyncStatus.isSignedIn) {
                        Button(
                            onClick = onSignInGoogle,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_google_sign_in"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(if (isArabic) "تسجيل الدخول عبر Google" else "Se connecter avec Google")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSyncFirebase,
                                enabled = !cloudSyncStatus.isSyncing,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_sync_firebase")
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(if (isArabic) "حفظ سحابي" else "Sync Cloud", fontSize = 13.sp)
                            }

                            OutlinedButton(
                                onClick = { showFirebaseRestoreDialog = true },
                                enabled = !cloudSyncStatus.isSyncing,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_restore_firebase")
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(if (isArabic) "استرجاع" else "Restaurer", fontSize = 13.sp)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onBackupToDrive,
                                enabled = !cloudSyncStatus.isSyncing,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_backup_drive")
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(if (isArabic) "حفظ Drive" else "Drive Save", fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = { showRestoreConfirmDialog = true },
                                enabled = !cloudSyncStatus.isSyncing,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_restore_drive")
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(if (isArabic) "استرجاع Drive" else "Drive Load", fontSize = 12.sp)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    coroutineScope.launch {
                                        val json = onExportBackupJson()
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, json)
                                            putExtra(Intent.EXTRA_SUBJECT, "mizan_finance_backup.json")
                                            type = "application/json"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Transférer la sauvegarde JSON"))
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_share_json_backup")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(if (isArabic) "تصدير JSON" else "Exporter JSON", fontSize = 12.sp)
                            }

                            TextButton(
                                onClick = { showImportJsonDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_import_json_backup")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(if (isArabic) "استيراد JSON" else "Importer JSON", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Management Section
        item {
            Text(
                text = if (isArabic) "الإدارة" else "Gestion",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                val listItemColors = ListItemDefaults.colors(containerColor = Color.Transparent)
                Column {
                    ListItem(
                        colors = listItemColors,
                        headlineContent = { Text(if (isArabic) "الحسابات المالية" else "Mes Comptes", fontWeight = FontWeight.Medium) },
                        supportingContent = { Text(if (isArabic) "بنكي، توفير، نقداً، بطاقات" else "Bancaire, épargne, espèces, cartes") },
                        leadingContent = { Icon(Icons.Default.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        trailingContent = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.clickable(onClick = onOpenAccounts).testTag("open_accounts_item")
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    ListItem(
                        colors = listItemColors,
                        headlineContent = { Text(if (isArabic) "أهداف الادخار" else "Objectifs d'épargne", fontWeight = FontWeight.Medium) },
                        supportingContent = { Text(if (isArabic) "تتبع مشاريع التوفير" else "Planifier vos projets d'épargne") },
                        leadingContent = { Icon(Icons.Default.Savings, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        trailingContent = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.clickable(onClick = onOpenGoals).testTag("open_goals_item")
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    ListItem(
                        colors = listItemColors,
                        headlineContent = { Text(if (isArabic) "العمليات الدورية" else "Opérations récurrentes", fontWeight = FontWeight.Medium) },
                        supportingContent = { Text(if (isArabic) "الرواتب، الإيجار، الاشتراكات" else "Salaires, loyers, abonnements") },
                        leadingContent = { Icon(Icons.Default.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        trailingContent = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.clickable(onClick = onOpenRecurring).testTag("open_recurring_item")
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    ListItem(
                        colors = listItemColors,
                        headlineContent = { Text(if (isArabic) "التقويم المالي" else "Calendrier financier", fontWeight = FontWeight.Medium) },
                        supportingContent = { Text(if (isArabic) "عرض التدفقات حسب اليوم" else "Flux quotidiens du mois") },
                        leadingContent = { Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        trailingContent = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.clickable(onClick = onOpenCalendar).testTag("open_calendar_item")
                    )
                }
            }
        }

        // Preferences Section
        item {
            Text(
                text = if (isArabic) "التفضيلات" else "Préférences",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "العملة الرئيسية" else "Devise principale",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "${currency.code} (${currency.symbol})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppCurrency.entries.forEach { c ->
                            FilterChip(
                                selected = currency == c,
                                onClick = { onCurrencySelected(c) },
                                label = { Text("${c.code} ${c.symbol}") },
                                modifier = Modifier.testTag("currency_chip_${c.code.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(if (isArabic) "اللغة" else "Langue", style = MaterialTheme.typography.bodyLarge)
                        }
                        FilterChip(
                            selected = true,
                            onClick = onToggleLanguage,
                            label = { Text(if (isArabic) "العربية" else "Français") }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                if (isDarkTheme == true) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(if (isArabic) "الوضع الليلي" else "Mode sombre", style = MaterialTheme.typography.bodyLarge)
                        }
                        Switch(
                            checked = isDarkTheme == true,
                            onCheckedChange = { onToggleTheme() }
                        )
                    }
                }
            }
        }

        // Data Section
        item {
            Text(
                text = if (isArabic) "البيانات" else "Données",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                val listItemColors = ListItemDefaults.colors(containerColor = Color.Transparent)
                Column {
                    ListItem(
                        colors = listItemColors,
                        headlineContent = { Text(if (isArabic) "تصدير البيانات (CSV)" else "Exporter en CSV", fontWeight = FontWeight.Medium) },
                        supportingContent = { Text(if (isArabic) "تصدير متوافق مع Excel" else "Format compatible Excel / Tableur") },
                        leadingContent = { Icon(Icons.Default.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier
                            .clickable { showExportDialog = true }
                            .testTag("export_csv_item")
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    ListItem(
                        colors = listItemColors,
                        headlineContent = {
                            Text(
                                if (isArabic) "تنظيف ومسح البيانات" else "Nettoyer et réinitialiser",
                                color = ExpenseRed,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        supportingContent = { Text(if (isArabic) "البدء من جديد ببيانات نظيفة" else "Repartir à zéro avec une base propre") },
                        leadingContent = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = ExpenseRed) },
                        modifier = Modifier
                            .clickable { showResetConfirmDialog = true }
                            .testTag("reset_data_item")
                    )
                }
            }
        }
    }

    // Comprehensive CSV Export Dialog
    if (showExportDialog) {
        val currentCsv = when (selectedExportType) {
            CsvExportType.TRANSACTIONS -> onExportTransactionsCsv().ifBlank { onExportCsv() }
            CsvExportType.BUDGETS -> onExportBudgetsCsv()
            CsvExportType.FULL_REPORT -> onExportFullReportCsv().ifBlank { onExportCsv() }
        }
        val fileName = when (selectedExportType) {
            CsvExportType.TRANSACTIONS -> "mizan_transactions.csv"
            CsvExportType.BUDGETS -> "mizan_budgets.csv"
            CsvExportType.FULL_REPORT -> "mizan_rapport_financier.csv"
        }
        val lineCount = currentCsv.lines().filter { it.isNotBlank() }.size

        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = {
                Text(
                    text = if (isArabic) "تصدير البيانات (CSV)" else "Exporter les données (CSV)",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedExportType == CsvExportType.FULL_REPORT,
                            onClick = { selectedExportType = CsvExportType.FULL_REPORT },
                            label = { Text(if (isArabic) "تقرير" else "Rapport") },
                            modifier = Modifier.testTag("export_chip_full")
                        )
                        FilterChip(
                            selected = selectedExportType == CsvExportType.TRANSACTIONS,
                            onClick = { selectedExportType = CsvExportType.TRANSACTIONS },
                            label = { Text(if (isArabic) "العمليات" else "Opérations") },
                            modifier = Modifier.testTag("export_chip_transactions")
                        )
                        FilterChip(
                            selected = selectedExportType == CsvExportType.BUDGETS,
                            onClick = { selectedExportType = CsvExportType.BUDGETS },
                            label = { Text(if (isArabic) "الميزانيات" else "Budgets") },
                            modifier = Modifier.testTag("export_chip_budgets")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isArabic) "$lineCount سطر" else "$lineCount lignes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(8.dp)
                        ) {
                            Text(
                                text = currentCsv,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(currentCsv))
                                Toast.makeText(
                                    context,
                                    if (isArabic) "تم نسخ بيانات CSV" else "CSV copié dans le presse-papiers !",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_copy_csv")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(if (isArabic) "نسخ" else "Copier", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, currentCsv)
                                    putExtra(Intent.EXTRA_SUBJECT, fileName)
                                    type = "text/csv"
                                }
                                context.startActivity(
                                    Intent.createChooser(
                                        sendIntent,
                                        if (isArabic) "مشاركة ملف CSV" else "Partager le fichier CSV"
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_share_csv")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(if (isArabic) "مشاركة" else "Partager", fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showExportDialog = false },
                    modifier = Modifier.testTag("btn_close_export_dialog")
                ) {
                    Text(if (isArabic) "إغلاق" else "Fermer")
                }
            }
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text(if (isArabic) "تأكيد التنظيف" else "Confirmer le nettoyage") },
            text = {
                Text(
                    if (isArabic) "سيتم حذف جميع العمليات والميزانيات والأهداف الحالية والبدء بحساب رئيسي نظيف."
                    else "Toutes vos opérations, budgets et objectifs actuels seront effacés pour repartir sur une base propre."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetData()
                    }
                ) {
                    Text(if (isArabic) "مسح الكل" else "Réinitialiser", color = ExpenseRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Annuler")
                }
            }
        )
    }

    if (showFirebaseRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showFirebaseRestoreDialog = false },
            title = { Text(if (isArabic) "استرجاع من Firebase" else "Restaurer depuis le Cloud") },
            text = {
                Text(
                    if (isArabic) "سيتم استرجاع ومزامنة بياناتك المحفوظة في Firebase Cloud."
                    else "Vos comptes, opérations, budgets et objectifs sauvegardés dans Firebase seront restaurés."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFirebaseRestoreDialog = false
                        onRestoreFirebase()
                    },
                    modifier = Modifier.testTag("confirm_restore_firebase_btn")
                ) {
                    Text(if (isArabic) "استرجاع" else "Restaurer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFirebaseRestoreDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Annuler")
                }
            }
        )
    }

    if (showRestoreConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            title = { Text(if (isArabic) "استرجاع من Google Drive" else "Restaurer depuis Drive") },
            text = {
                Text(
                    if (isArabic) "سيتم استبدال البيانات المحلية بالنسخة المحفوظة في Google Drive."
                    else "Les données locales seront remplacées par votre sauvegarde Google Drive."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirmDialog = false
                        onRestoreFromDrive()
                    },
                    modifier = Modifier.testTag("confirm_restore_drive_btn")
                ) {
                    Text(if (isArabic) "استرجاع" else "Confirmer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirmDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Annuler")
                }
            }
        )
    }

    if (showImportJsonDialog) {
        AlertDialog(
            onDismissRequest = { showImportJsonDialog = false },
            title = { Text(if (isArabic) "استيراد ملف JSON" else "Importer une sauvegarde JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isArabic) "الصق محتوى النسخة الاحتياطية JSON :"
                        else "Collez le contenu de votre sauvegarde JSON :",
                        style = MaterialTheme.typography.bodySmall
                    )

                    OutlinedTextField(
                        value = importJsonText,
                        onValueChange = { importJsonText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        placeholder = { Text("{\"version\":1, \"accounts\":[...]}") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )

                    OutlinedButton(
                        onClick = {
                            val clipboardText = clipboardManager.getText()?.text ?: ""
                            if (clipboardText.isNotBlank()) {
                                importJsonText = clipboardText
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (isArabic) "لصق من الحافظة" else "Coller depuis le presse-papiers")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (importJsonText.isNotBlank()) {
                            onImportBackupJson(importJsonText)
                            showImportJsonDialog = false
                            importJsonText = ""
                        }
                    },
                    enabled = importJsonText.isNotBlank()
                ) {
                    Text(if (isArabic) "استرجاع" else "Restaurer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportJsonDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Annuler")
                }
            }
        )
    }
}
