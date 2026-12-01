package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.SecuritySettings
import com.example.model.AccountRole
import com.example.model.ExpenseCategory
import com.example.model.HouseProfile
import com.example.model.PropertyExpense
import com.example.model.SmsTemplateType
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.SmsComposeDialog
import com.example.ui.theme.BrassGold
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.EmeraldPaid
import com.example.ui.theme.Terracotta
import com.example.util.DateFormats
import com.example.util.MoneyFormat
import com.example.util.ReceiptPdfHelper
import com.example.viewmodel.HouseUiData

@Composable
fun ReportsSecurityScreen(
    data: HouseUiData,
    securitySettings: SecuritySettings,
    userEmail: String,
    onSelectMonth: (String) -> Unit,
    onAddExpense: (PropertyExpense) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onLogSms: (tenantId: String, tenantName: String, phone: String, type: SmsTemplateType, msg: String) -> Unit,
    onSaveProfile: (HouseProfile) -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onBuildBackupJson: () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Report, 1 = SMS, 2 = Security & Backup
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showSmsDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { json ->
                onRestoreBackupJson(json)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 3),
                modifier = Modifier.testTag("tab_monthly_report")
            ) {
                Text("রিপোর্ট", maxLines = 1)
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 3),
                modifier = Modifier.testTag("tab_sms_system")
            ) {
                Text("SMS", maxLines = 1)
            }
            SegmentedButton(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(2, 3),
                modifier = Modifier.testTag("tab_security_backup")
            ) {
                Text("সিকিউরিটি", maxLines = 1)
            }
        }

        when (selectedTab) {
            0 -> {
                val report = data.monthlyReport
                val monthExpenses = remember(data.expenses, data.selectedMonth) {
                    data.expenses.filter { it.billingMonth == data.selectedMonth }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        MonthSelectorBar(
                            selectedMonth = data.selectedMonth,
                            onMonthSelected = onSelectMonth
                        )
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    "মাসিক আর্থিক সারসংক্ষেপ (${DateFormats.formatMonthLabel(report.billingMonth)})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                MonthlyReportChart(
                                    received = report.totalReceived,
                                    due = report.totalDue,
                                    expense = report.totalExpense,
                                    netIncome = report.netIncome.coerceAtLeast(0.0)
                                )
                                HorizontalDivider()
                                ReportLine("মোট Rent বিল", MoneyFormat.taka(report.totalRentBilled))
                                ReportLine("মোট Water বিল", MoneyFormat.taka(report.totalWaterBilled))
                                ReportLine("মোট Electricity বিল", MoneyFormat.taka(report.totalElectricityBilled))
                                ReportLine("মোট Gas বিল", MoneyFormat.taka(report.totalGasBilled))
                                ReportLine("অন্যান্য বিল (Net/Maint/Park)", MoneyFormat.taka(report.totalOtherBilled))
                                HorizontalDivider()
                                ReportLine("Total Received (আদায়)", MoneyFormat.taka(report.totalReceived), EmeraldPaid)
                                ReportLine("Total Due (বকেয়া)", MoneyFormat.taka(report.totalDue), Terracotta)
                                ReportLine("Total Expense (খরচ)", MoneyFormat.taka(report.totalExpense), BrassGold)
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Net Income (নিট আয়)", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            MoneyFormat.taka(report.netIncome),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("বাড়ির মাসিক খরচ (${monthExpenses.size})", style = MaterialTheme.typography.titleMedium)
                            FilledTonalButton(onClick = { showExpenseDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("খরচ যোগ")
                            }
                        }
                    }

                    if (monthExpenses.isEmpty()) {
                        item {
                            Text(
                                "এই মাসে কোনো রক্ষণাবেক্ষণ বা বাড়ির খরচ যোগ করা হয়নি।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(monthExpenses, key = { it.id }) { exp ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exp.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${exp.categoryEnum.labelBn} • ${exp.expenseDate}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        MoneyFormat.taka(exp.amount),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Terracotta
                                    )
                                    IconButton(onClick = { onDeleteExpense(exp.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("নিজের SIM দিয়ে SMS পাঠান", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "ভাড়া কনফার্মেশন, মাসিক ভাড়া, বকেয়া, পানি ও বিদ্যুৎ বিল রিমাইন্ডার আপনার ফোনের ডিফল্ট SIM SMS অ্যাপে প্রস্তুত করে দেবে।",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = { showSmsDialog = true },
                                    enabled = data.tenants.isNotEmpty(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_sms_composer_button")
                                ) {
                                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("নতুন SMS লিখুন / টেমপ্লেট বাছুন")
                                }
                            }
                        }
                    }

                    item {
                        Text("সাম্প্রতিক SMS লগ (${data.smsLogs.size})", style = MaterialTheme.typography.titleMedium)
                    }

                    if (data.smsLogs.isEmpty()) {
                        item {
                            EmptyLedgerCard(
                                title = "এখনো কোনো SMS পাঠানো হয়নি",
                                subtitle = "ভাড়াটিয়াকে রিমাইন্ডার বা পেমেন্ট কনফার্মেশন SMS পাঠালে এখানে ইতিহাস সংরক্ষিত থাকবে।"
                            )
                        }
                    } else {
                        items(data.smsLogs, key = { it.id }) { log ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${log.tenantName} (${log.phone})", style = MaterialTheme.typography.titleSmall)
                                        Text(log.templateTypeEnum.labelBn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text(log.message, style = MaterialTheme.typography.bodySmall)
                                    Text(log.sentDateTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                SecurityAndAccountSection(
                    profile = data.profile,
                    userEmail = userEmail,
                    securitySettings = securitySettings,
                    onSaveProfile = onSaveProfile,
                    onOpenPinSetup = { showPinDialog = true },
                    onDisablePin = onDisablePin,
                    onSetBiometric = onSetBiometric,
                    onExportBackup = {
                        val json = onBuildBackupJson()
                        ReceiptPdfHelper.shareBackupJsonFile(context, json)
                    },
                    onImportBackup = {
                        restoreLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onSignOut = onSignOut
                )
            }
        }
    }

    if (showExpenseDialog) {
        AddExpenseDialog(
            selectedMonth = data.selectedMonth,
            onDismiss = { showExpenseDialog = false },
            onAdd = { exp ->
                onAddExpense(exp)
                showExpenseDialog = false
            }
        )
    }

    if (showSmsDialog) {
        SmsComposeDialog(
            houseName = data.profile.houseName,
            tenants = data.tenants,
            bills = data.bills,
            selectedMonth = data.selectedMonth,
            onDismiss = { showSmsDialog = false },
            onSentLogged = onLogSms
        )
    }

    if (showPinDialog) {
        SetPinDialog(
            onDismiss = { showPinDialog = false },
            onSavePin = { pin ->
                onSetPin(pin)
                showPinDialog = false
            }
        )
    }
}

@Composable
private fun MonthlyReportChart(
    received: Double,
    due: Double,
    expense: Double,
    netIncome: Double
) {
    val entries = listOf(
        Triple("আদায়", received, EmeraldPaid),
        Triple("বকেয়া", due, Terracotta),
        Triple("খরচ", expense, BrassGold),
        Triple("নিট", netIncome, DeepTeal)
    )
    val maxVal = entries.maxOf { it.second }.coerceAtLeast(1.0)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val barWidth = size.width / (entries.size * 2f)
            val gap = barWidth
            entries.forEachIndexed { idx, (_, value, color) ->
                val ratio = (value / maxVal).toFloat().coerceIn(0f, 1f)
                val barHeight = (size.height - 12f) * ratio
                val left = gap * 0.5f + idx * (barWidth + gap)
                val top = size.height - barHeight
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight.coerceAtLeast(6f)),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            entries.forEach { (label, value, color) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
                    Text(MoneyFormat.taka(value), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ReportLine(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun SecurityAndAccountSection(
    profile: HouseProfile,
    userEmail: String,
    securitySettings: SecuritySettings,
    onSaveProfile: (HouseProfile) -> Unit,
    onOpenPinSetup: () -> Unit,
    onDisablePin: () -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var houseName by remember(profile.houseName) { mutableStateOf(profile.houseName) }
    var ownerName by remember(profile.ownerName) { mutableStateOf(profile.ownerName) }
    var accountRole by remember(profile.accountRole) { mutableStateOf(AccountRole.fromRaw(profile.accountRole)) }
    var managerName by remember(profile.managerName) { mutableStateOf(profile.managerName) }
    var managerPhone by remember(profile.managerPhone) { mutableStateOf(profile.managerPhone) }
    var address by remember(profile.address) { mutableStateOf(profile.address) }
    var electricRate by remember(profile.defaultElectricRate) { mutableStateOf(MoneyFormat.plainNumber(profile.defaultElectricRate)) }

    val biometricSupported = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Owner / Manager অ্যাকাউন্ট", style = MaterialTheme.typography.titleMedium)
                            Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AccountRole.entries.forEachIndexed { idx, role ->
                            SegmentedButton(
                                selected = accountRole == role,
                                onClick = { accountRole = role },
                                shape = SegmentedButtonDefaults.itemShape(idx, AccountRole.entries.size)
                            ) {
                                Text(role.labelBn, maxLines = 1)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = houseName,
                        onValueChange = { houseName = it },
                        label = { Text("বাড়ির নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text("মালিকের নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = managerName,
                            onValueChange = { managerName = it },
                            label = { Text("ম্যানেজারের নাম") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = managerPhone,
                            onValueChange = { managerPhone = it },
                            label = { Text("ম্যানেজার মোবাইল") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("ঠিকানা") },
                            singleLine = true,
                            modifier = Modifier.weight(1.6f)
                        )
                        OutlinedTextField(
                            value = electricRate,
                            onValueChange = { electricRate = it },
                            label = { Text("বিদ্যুৎ/Unit ৳") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            onSaveProfile(
                                profile.copy(
                                    houseName = houseName.trim().ifBlank { "Nahid Ar Bari" },
                                    ownerName = ownerName.trim(),
                                    accountRole = accountRole.name,
                                    managerName = managerName.trim(),
                                    managerPhone = managerPhone.trim(),
                                    address = address.trim(),
                                    defaultElectricRate = electricRate.toDoubleOrNull() ?: 8.5
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("প্রোফাইল সংরক্ষণ করুন")
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("সিকিউরিটি (PIN ও Fingerprint Lock)", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("৪-ডিজিট PIN লক", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (securitySettings.pinEnabled) "চালু আছে" else "বন্ধ আছে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = securitySettings.pinEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) onOpenPinSetup() else onDisablePin()
                            }
                        )
                    }
                    if (securitySettings.pinEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("ফিঙ্গারপ্রিন্ট আনলক", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (biometricSupported) "বায়োমেট্রিক দিয়ে দ্রুত আনলক" else "এই ডিভাইসে বায়োমেট্রিক সেট করা নেই",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = securitySettings.biometricEnabled,
                                enabled = biometricSupported,
                                onCheckedChange = onSetBiometric
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("ব্যাকআপ ও রিস্টোর (Cloud + JSON)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "আপনার সব তথ্য স্বয়ংক্রিয়ভাবে Google ক্লাউডে সিঙ্ক থাকে। চাইলে JSON ফাইল হিসেবেও ব্যাকআপ ও রিস্টোর করতে পারবেন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onExportBackup,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_backup_button")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Backup", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_backup_button")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Restore", maxLines = 1)
                        }
                    }
                    HorizontalDivider()
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(6.dp))
                        Text("লগ আউট করুন (Sign Out)", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExpenseDialog(
    selectedMonth: String,
    onDismiss: () -> Unit,
    onAdd: (PropertyExpense) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.MAINTENANCE) }
    var catExpanded by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(DateFormats.todayIso()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন খরচ যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("খরচের বিবরণ*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = category.labelBn,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("খরচের খাত") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        ExpenseCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.labelBn) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("পরিমাণ (৳)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("তারিখ (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && amt > 0.0) {
                        onAdd(
                            PropertyExpense(
                                title = title.trim(),
                                category = category.name,
                                billingMonth = selectedMonth,
                                amount = amt,
                                expenseDate = date.ifBlank { DateFormats.todayIso() }
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
private fun SetPinDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("৪-ডিজিট PIN সেট করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                    label = { Text("নতুন ৪-ডিজিট পিন") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) confirmPin = it },
                    label = { Text("পিন নিশ্চিত করুন") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSavePin(pin) },
                enabled = pin.length == 4 && pin == confirmPin
            ) {
                Text("পিন চালু করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
