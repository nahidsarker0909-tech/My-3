package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.model.MonthlyBill
import com.example.model.PaymentCategory
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.SmsTemplateType
import com.example.model.Tenant
import com.example.model.TenantStatus
import com.example.ui.components.BillStatusBadge
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.ReceiptViewerDialog
import com.example.ui.theme.EmeraldPaid
import com.example.util.DateFormats
import com.example.util.MoneyFormat
import com.example.util.ReceiptPdfHelper
import com.example.viewmodel.HouseUiData

data class PaymentPrefill(
    val tenant: Tenant? = null,
    val bill: MonthlyBill? = null
)

@Composable
fun PaymentsReceiptsScreen(
    data: HouseUiData,
    prefill: PaymentPrefill?,
    onClearPrefill: () -> Unit,
    onSelectMonth: (String) -> Unit,
    onRecordPayment: (
        tenant: Tenant,
        billingMonth: String,
        category: PaymentCategory,
        method: PaymentMethod,
        amount: Double,
        transactionId: String,
        notes: String,
        linkedBill: MonthlyBill?,
        onReceiptCreated: (PaymentRecord) -> Unit
    ) -> Unit,
    onDeletePayment: (String) -> Unit,
    onLogSms: (tenantId: String, tenantName: String, phone: String, type: SmsTemplateType, msg: String) -> Unit
) {
    val context = LocalContext.current
    var showReceiveDialog by remember { mutableStateOf(false) }
    var dialogPrefill by remember { mutableStateOf<PaymentPrefill?>(null) }
    var selectedMethodFilter by remember { mutableStateOf<PaymentMethod?>(null) }
    var filterAllMonths by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeReceipt by remember { mutableStateOf<PaymentRecord?>(null) }

    LaunchedEffect(prefill) {
        if (prefill != null) {
            dialogPrefill = prefill
            showReceiveDialog = true
            onClearPrefill()
        }
    }

    val visiblePayments = remember(data.payments, data.selectedMonth, selectedMethodFilter, filterAllMonths, searchQuery) {
        data.payments.filter { p ->
            val matchesMonth = filterAllMonths || p.billingMonth == data.selectedMonth
            val matchesMethod = selectedMethodFilter == null || p.methodEnum == selectedMethodFilter
            val matchesSearch = searchQuery.isBlank() ||
                p.tenantName.contains(searchQuery, ignoreCase = true) ||
                p.unitNumber.contains(searchQuery, ignoreCase = true) ||
                p.receiptNumber.contains(searchQuery, ignoreCase = true) ||
                p.transactionId.contains(searchQuery, ignoreCase = true)
            matchesMonth && matchesMethod && matchesSearch
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (data.tenants.isNotEmpty()) {
                FloatingActionButton(
                    onClick = {
                        dialogPrefill = null
                        showReceiveDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("fab_receive_payment")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "পেমেন্ট গ্রহণ")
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

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("রসিদ নং, ভাড়াটিয়া বা TrxID খুঁজুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = !filterAllMonths,
                        onClick = { filterAllMonths = false },
                        label = { Text("এই মাস") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterAllMonths,
                        onClick = { filterAllMonths = true },
                        label = { Text("সব মাস") }
                    )
                }
                items(PaymentMethod.entries) { method ->
                    FilterChip(
                        selected = selectedMethodFilter == method,
                        onClick = {
                            selectedMethodFilter = if (selectedMethodFilter == method) null else method
                        },
                        label = { Text(method.labelBn) }
                    )
                }
            }

            val totalShown = visiblePayments.sumOf { it.amount }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("মোট পেমেন্ট (${visiblePayments.size} টি)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        MoneyFormat.taka(totalShown),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (visiblePayments.isEmpty()) {
                    item {
                        EmptyLedgerCard(
                            title = "কোনো পেমেন্ট রেকর্ড পাওয়া যায়নি",
                            subtitle = if (data.tenants.isEmpty()) "প্রথমে ভাড়াটিয়া যুক্ত করুন, তারপর Rent/Bill পেমেন্ট গ্রহণ করুন।" else "নতুন পেমেন্ট গ্রহণ করতে + বাটনে ট্যাপ করুন।",
                            actionLabel = if (data.tenants.isNotEmpty()) "+ পেমেন্ট গ্রহণ করুন" else null,
                            onAction = if (data.tenants.isNotEmpty()) {
                                {
                                    dialogPrefill = null
                                    showReceiveDialog = true
                                }
                            } else null
                        )
                    }
                } else {
                    items(visiblePayments, key = { it.id }) { payment ->
                        PaymentHistoryCard(
                            payment = payment,
                            onViewReceipt = { activeReceipt = payment },
                            onPdf = { ReceiptPdfHelper.openReceiptPdf(context, data.profile, payment) },
                            onDelete = { onDeletePayment(payment.id) }
                        )
                    }
                }
            }
        }
    }

    if (showReceiveDialog) {
        ReceivePaymentDialog(
            tenants = data.tenants.filter { it.tenantStatusEnum == TenantStatus.ACTIVE }.ifEmpty { data.tenants },
            bills = data.bills,
            selectedMonth = data.selectedMonth,
            prefill = dialogPrefill,
            onDismiss = { showReceiveDialog = false },
            onSubmit = { tenant, month, category, method, amount, trxId, notes, bill ->
                showReceiveDialog = false
                onRecordPayment(
                    tenant,
                    month,
                    category,
                    method,
                    amount,
                    trxId,
                    notes,
                    bill
                ) { createdReceipt ->
                    activeReceipt = createdReceipt
                }
            }
        )
    }

    activeReceipt?.let { receipt ->
        ReceiptViewerDialog(
            profile = data.profile,
            payment = receipt,
            onDismiss = { activeReceipt = null },
            onSendSms = { msg ->
                onLogSms(
                    receipt.tenantId,
                    receipt.tenantName,
                    receipt.tenantPhone,
                    SmsTemplateType.RENT_CONFIRMATION,
                    msg
                )
            }
        )
    }
}

@Composable
private fun PaymentHistoryCard(
    payment: PaymentRecord,
    onViewReceipt: () -> Unit,
    onPdf: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onViewReceipt)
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
                        "${payment.unitNumber} • ${payment.tenantName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "রসিদ: ${payment.receiptNumber} • ${payment.paidDateTime}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    MoneyFormat.taka(payment.amount),
                    style = MaterialTheme.typography.titleLarge,
                    color = EmeraldPaid,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${payment.categoryEnum.labelBn} • ${payment.methodEnum.labelBn}" +
                        if (payment.transactionId.isNotBlank()) " • ${payment.transactionId}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                BillStatusBadge(payment.statusEnum)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "মাস: ${DateFormats.formatMonthLabel(payment.billingMonth)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onViewReceipt) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = "রসিদ দেখুন", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onPdf) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF রসিদ", tint = MaterialTheme.colorScheme.secondary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceivePaymentDialog(
    tenants: List<Tenant>,
    bills: List<MonthlyBill>,
    selectedMonth: String,
    prefill: PaymentPrefill?,
    onDismiss: () -> Unit,
    onSubmit: (
        tenant: Tenant,
        billingMonth: String,
        category: PaymentCategory,
        method: PaymentMethod,
        amount: Double,
        trxId: String,
        notes: String,
        linkedBill: MonthlyBill?
    ) -> Unit
) {
    var selectedTenant by remember {
        mutableStateOf(
            prefill?.tenant
                ?: prefill?.bill?.let { b -> tenants.firstOrNull { it.id == b.tenantId } }
                ?: tenants.firstOrNull()
        )
    }
    var tenantExpanded by remember { mutableStateOf(false) }

    val openBillsForTenant = remember(selectedTenant, bills) {
        bills.filter { it.tenantId == selectedTenant?.id && it.remainingDue > 0.0 }
    }
    var linkedBill by remember {
        mutableStateOf(prefill?.bill ?: openBillsForTenant.firstOrNull())
    }
    var billExpanded by remember { mutableStateOf(false) }

    var category by remember {
        mutableStateOf(
            prefill?.bill?.let { PaymentCategory.fromBillCategory(it.categoryEnum) }
                ?: PaymentCategory.RENT
        )
    }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var billingMonth by remember { mutableStateOf(prefill?.bill?.billingMonth ?: selectedMonth) }
    var amount by remember {
        mutableStateOf(
            prefill?.bill?.remainingDue?.let { MoneyFormat.plainNumber(it) }
                ?: selectedTenant?.monthlyRent?.let { MoneyFormat.plainNumber(it) }
                ?: ""
        )
    }
    var trxId by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("পেমেন্ট গ্রহণ করুন") },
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
                                    val firstDue = bills.firstOrNull { it.tenantId == t.id && it.remainingDue > 0 }
                                    linkedBill = firstDue
                                    if (firstDue != null) {
                                        category = PaymentCategory.fromBillCategory(firstDue.categoryEnum)
                                        billingMonth = firstDue.billingMonth
                                        amount = MoneyFormat.plainNumber(firstDue.remainingDue)
                                    } else {
                                        amount = MoneyFormat.plainNumber(t.monthlyRent)
                                    }
                                }
                            )
                        }
                    }
                }

                if (openBillsForTenant.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = billExpanded,
                        onExpandedChange = { billExpanded = !billExpanded }
                    ) {
                        OutlinedTextField(
                            value = linkedBill?.let { "${it.categoryEnum.labelBn} (${it.billingMonth}) - বাকি ${MoneyFormat.taka(it.remainingDue)}" }
                                ?: "সরাসরি / সাধারণ পেমেন্ট",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("বকেয়া বিলের সাথে যুক্ত করুন") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = billExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = billExpanded,
                            onDismissRequest = { billExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("সরাসরি / সাধারণ পেমেন্ট") },
                                onClick = {
                                    linkedBill = null
                                    billExpanded = false
                                }
                            )
                            openBillsForTenant.forEach { b ->
                                DropdownMenuItem(
                                    text = { Text("${b.categoryEnum.labelBn} (${b.billingMonth}) • ${MoneyFormat.taka(b.remainingDue)}") },
                                    onClick = {
                                        linkedBill = b
                                        category = PaymentCategory.fromBillCategory(b.categoryEnum)
                                        billingMonth = b.billingMonth
                                        amount = MoneyFormat.plainNumber(b.remainingDue)
                                        billExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Text("বিভাগ", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelBn) }
                        )
                    }
                }

                Text("পেমেন্ট মাধ্যম", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentMethod.entries) { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.labelBn) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("টাকার পরিমাণ (৳)*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = billingMonth,
                        onValueChange = { billingMonth = it },
                        label = { Text("মাস (YYYY-MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (method != PaymentMethod.CASH) {
                    OutlinedTextField(
                        value = trxId,
                        onValueChange = { trxId = it },
                        label = { Text("Transaction ID (${method.name})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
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
                    if (amt > 0.0) {
                        onSubmit(t, billingMonth, category, method, amt, trxId, notes, linkedBill)
                    }
                },
                enabled = selectedTenant != null && (amount.toDoubleOrNull() ?: 0.0) > 0.0 && billingMonth.length == 7
            ) {
                Text("পেমেন্ট ও রসিদ তৈরি")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
