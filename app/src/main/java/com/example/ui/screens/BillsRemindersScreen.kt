package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.BillCategory
import com.example.model.BillStatus
import com.example.model.MonthlyBill
import com.example.model.SmsTemplateType
import com.example.model.Tenant
import com.example.model.TenantStatus
import com.example.ui.components.BillStatusBadge
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldPaid
import com.example.util.DateFormats
import com.example.util.MoneyFormat
import com.example.util.SmsHelper
import com.example.viewmodel.HouseUiData
import com.example.viewmodel.ReminderItem
import com.example.viewmodel.ReminderKind

enum class BillFilterTab(val labelBn: String) {
    ALL("সব বিল"),
    WATER("পানি (Water)"),
    ELECTRICITY("বিদ্যুৎ (Electric)"),
    GAS_OTHER("গ্যাস ও অন্যান্য"),
    REMINDERS("রিমাইন্ডার ও বকেয়া")
}

@Composable
fun BillsRemindersScreen(
    data: HouseUiData,
    initialTab: BillFilterTab = BillFilterTab.ALL,
    onSelectMonth: (String) -> Unit,
    onSaveBill: (MonthlyBill) -> Unit,
    onDeleteBill: (String) -> Unit,
    onGenerateMonthlyBills: () -> Unit,
    onPayBill: (MonthlyBill) -> Unit,
    onLogSms: (tenantId: String, tenantName: String, phone: String, type: SmsTemplateType, msg: String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var editingBill by remember { mutableStateOf<MonthlyBill?>(null) }
    var showBillDialog by remember { mutableStateOf(false) }

    val monthBills = remember(data.bills, data.selectedMonth, selectedTab) {
        data.bills.filter { bill ->
            bill.billingMonth == data.selectedMonth && when (selectedTab) {
                BillFilterTab.ALL -> true
                BillFilterTab.WATER -> bill.categoryEnum == BillCategory.WATER
                BillFilterTab.ELECTRICITY -> bill.categoryEnum == BillCategory.ELECTRICITY
                BillFilterTab.GAS_OTHER -> bill.categoryEnum in setOf(
                    BillCategory.GAS,
                    BillCategory.INTERNET,
                    BillCategory.MAINTENANCE,
                    BillCategory.CLEANING,
                    BillCategory.PARKING,
                    BillCategory.OTHER
                )
                BillFilterTab.REMINDERS -> false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (selectedTab != BillFilterTab.REMINDERS && data.tenants.isNotEmpty()) {
                FloatingActionButton(
                    onClick = {
                        editingBill = null
                        showBillDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("fab_add_bill")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "নতুন বিল")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MonthSelectorBar(
                selectedMonth = data.selectedMonth,
                onMonthSelected = onSelectMonth
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BillFilterTab.entries) { tab ->
                    val badgeCount = if (tab == BillFilterTab.REMINDERS && data.reminders.isNotEmpty()) {
                        " (${data.reminders.size})"
                    } else ""
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text("${tab.labelBn}$badgeCount") },
                        modifier = Modifier.testTag("bill_tab_${tab.name.lowercase()}")
                    )
                }
            }

            if (selectedTab != BillFilterTab.REMINDERS) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val totalBill = monthBills.sumOf { it.totalPayable }
                    val totalDue = monthBills.sumOf { it.remainingDue }
                    Text(
                        text = "মোট: ${MoneyFormat.taka(totalBill)} • বকেয়া: ${MoneyFormat.taka(totalDue)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FilledTonalButton(onClick = onGenerateMonthlyBills) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("অটো বিল")
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == BillFilterTab.REMINDERS) {
                    if (data.reminders.isEmpty()) {
                        item {
                            EmptyLedgerCard(
                                title = "কোনো বকেয়া বা চুক্তির রিমাইন্ডার নেই",
                                subtitle = "সব ভাড়াটিয়ার বিল পরিশোধিত এবং চুক্তির মেয়াদ স্বাভাবিক রয়েছে।"
                            )
                        }
                    } else {
                        items(data.reminders, key = { it.id }) { item ->
                            ReminderCard(
                                item = item,
                                onSendSms = {
                                    val msg = when {
                                        item.bill != null && item.bill.categoryEnum != BillCategory.RENT ->
                                            SmsHelper.buildUtilityBillReminderSms(data.profile.houseName, item.bill)
                                        item.bill != null ->
                                            SmsHelper.buildDueReminderSms(
                                                data.profile.houseName,
                                                item.tenantName,
                                                item.unitNumber,
                                                item.dueAmount,
                                                DateFormats.formatMonthLabel(item.bill.billingMonth)
                                            )
                                        else ->
                                            "[${data.profile.houseName}] প্রিয় ${item.tenantName} (ইউনিট ${item.unitNumber}), আপনার বাসা ভাড়ার চুক্তির মেয়াদ নবায়ন সংক্রান্ত যোগাযোগ করার অনুরোধ রইল।"
                                    }
                                    if (SmsHelper.launchSimSmsComposer(context, item.phone, msg)) {
                                        val smsType = when (item.kind) {
                                            ReminderKind.RENT_DUE -> SmsTemplateType.DUE_REMINDER
                                            ReminderKind.BILL_DUE -> SmsTemplateType.BILL_REMINDER
                                            ReminderKind.AGREEMENT_EXPIRY -> SmsTemplateType.CUSTOM
                                        }
                                        onLogSms(
                                            item.bill?.tenantId ?: item.tenant?.id ?: "",
                                            item.tenantName,
                                            item.phone,
                                            smsType,
                                            msg
                                        )
                                    }
                                },
                                onPayNow = item.bill?.let { b -> { onPayBill(b) } }
                            )
                        }
                    }
                } else {
                    if (monthBills.isEmpty()) {
                        item {
                            EmptyLedgerCard(
                                title = "এই মাসে কোনো ${selectedTab.labelBn} নেই",
                                subtitle = if (data.tenants.isEmpty()) "আগে ভাড়াটিয়া যুক্ত করুন।" else "+ বাটন দিয়ে বিল যোগ করুন বা 'অটো বিল' চাপুন।",
                                actionLabel = if (data.tenants.isNotEmpty()) "+ বিল যোগ করুন" else null,
                                onAction = if (data.tenants.isNotEmpty()) {
                                    {
                                        editingBill = null
                                        showBillDialog = true
                                    }
                                } else null
                            )
                        }
                    } else {
                        items(monthBills, key = { it.id }) { bill ->
                            BillCard(
                                bill = bill,
                                onEdit = {
                                    editingBill = bill
                                    showBillDialog = true
                                },
                                onPay = { onPayBill(bill) },
                                onSms = {
                                    val msg = SmsHelper.buildUtilityBillReminderSms(data.profile.houseName, bill)
                                    if (SmsHelper.launchSimSmsComposer(context, bill.tenantPhone, msg)) {
                                        onLogSms(bill.tenantId, bill.tenantName, bill.tenantPhone, SmsTemplateType.BILL_REMINDER, msg)
                                    }
                                },
                                onDelete = { onDeleteBill(bill.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBillDialog) {
        val defaultCat = when (selectedTab) {
            BillFilterTab.WATER -> BillCategory.WATER
            BillFilterTab.ELECTRICITY -> BillCategory.ELECTRICITY
            BillFilterTab.GAS_OTHER -> BillCategory.GAS
            else -> BillCategory.RENT
        }
        BillFormDialog(
            existing = editingBill,
            defaultCategory = defaultCat,
            defaultElectricRate = data.profile.defaultElectricRate,
            selectedMonth = data.selectedMonth,
            tenants = data.tenants.filter { it.tenantStatusEnum == TenantStatus.ACTIVE }.ifEmpty { data.tenants },
            allBills = data.bills,
            onDismiss = { showBillDialog = false },
            onSave = { bill ->
                onSaveBill(bill)
                showBillDialog = false
            }
        )
    }
}

@Composable
private fun BillCard(
    bill: MonthlyBill,
    onEdit: () -> Unit,
    onPay: () -> Unit,
    onSms: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${bill.unitNumber} • ${bill.tenantName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "${bill.categoryEnum.labelBn} • শেষ তারিখ: ${bill.dueDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BillStatusBadge(bill.statusEnum)
            }

            if (bill.categoryEnum == BillCategory.ELECTRICITY && bill.currMeterReading > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                "মিটার: ${MoneyFormat.plainNumber(bill.prevMeterReading)} → ${MoneyFormat.plainNumber(bill.currMeterReading)}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(
                            "${MoneyFormat.plainNumber(bill.consumedUnits)} Unit @ ৳${MoneyFormat.plainNumber(bill.unitRate)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("বিল", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyFormat.taka(bill.amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Column {
                    Text("পূর্বের বকেয়া", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyFormat.taka(bill.previousDue), style = MaterialTheme.typography.bodyMedium)
                }
                Column {
                    Text("জমা", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyFormat.taka(bill.paidAmount), style = MaterialTheme.typography.bodyMedium, color = EmeraldPaid)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("বাকি", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        MoneyFormat.taka(bill.remainingDue),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (bill.remainingDue > 0) MaterialTheme.colorScheme.tertiary else EmeraldPaid
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (bill.remainingDue > 0) {
                    Button(onClick = onPay, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("জমা নিন")
                    }
                }
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Text("এডিট")
                }
                if (bill.tenantPhone.isNotBlank() && bill.remainingDue > 0) {
                    IconButton(onClick = onSms) {
                        Icon(Icons.Default.Sms, contentDescription = "SMS রিমাইন্ডার", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun ReminderCard(
    item: ReminderItem,
    onSendSms: () -> Unit,
    onPayNow: (() -> Unit)?
) {
    val urgencyText = when {
        item.urgencyDays == null -> ""
        item.urgencyDays < 0 -> "${-item.urgencyDays} দিন ওভারডিউ"
        item.urgencyDays == 0 -> "আজই শেষ দিন"
        else -> "${item.urgencyDays} দিন বাকি"
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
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
                StatusPill(
                    text = item.kind.labelBn,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
                if (urgencyText.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Text(urgencyText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Text(item.title, style = MaterialTheme.typography.titleMedium)
            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (item.dueAmount > 0) {
                Text(
                    "বকেয়া: ${MoneyFormat.taka(item.dueAmount)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.phone.isNotBlank()) {
                    FilledTonalButton(onClick = onSendSms, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SIM SMS পাঠান")
                    }
                }
                if (onPayNow != null) {
                    Button(onClick = onPayNow, modifier = Modifier.weight(1f)) {
                        Text("পেমেন্ট নিন")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BillFormDialog(
    existing: MonthlyBill?,
    defaultCategory: BillCategory,
    defaultElectricRate: Double,
    selectedMonth: String,
    tenants: List<Tenant>,
    allBills: List<MonthlyBill>,
    onDismiss: () -> Unit,
    onSave: (MonthlyBill) -> Unit
) {
    var selectedTenant by remember {
        mutableStateOf(tenants.firstOrNull { it.id == existing?.tenantId } ?: tenants.firstOrNull())
    }
    var tenantExpanded by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf(existing?.categoryEnum ?: defaultCategory) }
    var catExpanded by remember { mutableStateOf(false) }
    var prevReading by remember { mutableStateOf(existing?.prevMeterReading?.takeIf { it > 0 }?.let { MoneyFormat.plainNumber(it) } ?: "0") }
    var currReading by remember { mutableStateOf(existing?.currMeterReading?.takeIf { it > 0 }?.let { MoneyFormat.plainNumber(it) } ?: "") }
    var rate by remember { mutableStateOf(existing?.unitRate?.takeIf { it > 0 }?.let { MoneyFormat.plainNumber(it) } ?: MoneyFormat.plainNumber(defaultElectricRate)) }
    var amount by remember { mutableStateOf(existing?.amount?.takeIf { it > 0 }?.let { MoneyFormat.plainNumber(it) } ?: "") }
    var prevDue by remember { mutableStateOf(existing?.previousDue?.let { MoneyFormat.plainNumber(it) } ?: "0") }
    var paidAmount by remember { mutableStateOf(existing?.paidAmount?.let { MoneyFormat.plainNumber(it) } ?: "0") }
    var dueDate by remember { mutableStateOf(existing?.dueDate ?: DateFormats.defaultDueDate(selectedMonth)) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    fun recomputePreviousDue(t: Tenant?, cat: BillCategory) {
        if (existing != null || t == null) return
        val prevMonth = DateFormats.shiftYearMonth(selectedMonth, -1)
        val carried = allBills
            .filter { it.tenantId == t.id && it.billingMonth == prevMonth && it.categoryEnum == cat }
            .sumOf { it.remainingDue }
        prevDue = MoneyFormat.plainNumber(carried)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "নতুন বিল তৈরি করুন" else "বিল সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = tenantExpanded,
                    onExpandedChange = { tenantExpanded = !tenantExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedTenant?.let { "${it.unitNumber} - ${it.name}" } ?: "ভাড়াটিয়া নির্বাচন",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("ভাড়াটিয়া") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tenantExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = tenantExpanded,
                        onDismissRequest = { tenantExpanded = false }
                    ) {
                        tenants.forEach { t ->
                            DropdownMenuItem(
                                text = { Text("${t.unitNumber} • ${t.name}") },
                                onClick = {
                                    selectedTenant = t
                                    tenantExpanded = false
                                    recomputePreviousDue(t, category)
                                    if (category == BillCategory.RENT && amount.isBlank()) {
                                        amount = MoneyFormat.plainNumber(t.monthlyRent)
                                    }
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = category.labelBn,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("বিলের ধরন") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        BillCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.labelBn) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                    recomputePreviousDue(selectedTenant, cat)
                                }
                            )
                        }
                    }
                }

                if (category == BillCategory.ELECTRICITY) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = prevReading,
                            onValueChange = {
                                prevReading = it
                                val p = it.toDoubleOrNull() ?: 0.0
                                val c = currReading.toDoubleOrNull() ?: 0.0
                                val r = rate.toDoubleOrNull() ?: 0.0
                                if (c >= p && r > 0) amount = MoneyFormat.plainNumber((c - p) * r)
                            },
                            label = { Text("পূর্বের মিটার") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = currReading,
                            onValueChange = {
                                currReading = it
                                val p = prevReading.toDoubleOrNull() ?: 0.0
                                val c = it.toDoubleOrNull() ?: 0.0
                                val r = rate.toDoubleOrNull() ?: 0.0
                                if (c >= p && r > 0) amount = MoneyFormat.plainNumber((c - p) * r)
                            },
                            label = { Text("বর্তমান মিটার") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = rate,
                        onValueChange = {
                            rate = it
                            val p = prevReading.toDoubleOrNull() ?: 0.0
                            val c = currReading.toDoubleOrNull() ?: 0.0
                            val r = it.toDoubleOrNull() ?: 0.0
                            if (c >= p && r > 0) amount = MoneyFormat.plainNumber((c - p) * r)
                        },
                        label = { Text("প্রতি ইউনিট রেট (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("চলতি বিল (৳)*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = prevDue,
                        onValueChange = { prevDue = it },
                        label = { Text("পূর্বের বকেয়া (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = paidAmount,
                        onValueChange = { paidAmount = it },
                        label = { Text("পরিশোধিত (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("শেষ তারিখ") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("মন্তব্য (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val t = selectedTenant ?: return@Button
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val pDue = prevDue.toDoubleOrNull() ?: 0.0
                    val paid = paidAmount.toDoubleOrNull() ?: 0.0
                    val bill = MonthlyBill(
                        id = existing?.id ?: "",
                        tenantId = t.id,
                        tenantName = t.name,
                        tenantPhone = t.phone,
                        unitId = t.unitId,
                        unitNumber = t.unitNumber,
                        billingMonth = existing?.billingMonth ?: selectedMonth,
                        billCategory = category.name,
                        amount = amt,
                        previousDue = pDue,
                        paidAmount = paid,
                        dueDate = dueDate.ifBlank { DateFormats.defaultDueDate(selectedMonth) },
                        status = BillStatus.DUE.name,
                        prevMeterReading = prevReading.toDoubleOrNull() ?: 0.0,
                        currMeterReading = currReading.toDoubleOrNull() ?: 0.0,
                        unitRate = rate.toDoubleOrNull() ?: 0.0,
                        notes = notes.trim()
                    )
                    onSave(bill)
                },
                enabled = selectedTenant != null && (amount.toDoubleOrNull() ?: -1.0) >= 0.0
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
