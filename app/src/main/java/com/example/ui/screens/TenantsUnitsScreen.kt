package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.PropertyUnit
import com.example.model.SmsTemplateType
import com.example.model.Tenant
import com.example.model.TenantStatus
import com.example.model.UnitStatus
import com.example.ui.components.BillStatusBadge
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldPaid
import com.example.ui.theme.SoftEmeraldContainer
import com.example.util.DateFormats
import com.example.util.MoneyFormat
import com.example.viewmodel.HouseUiData
import com.example.viewmodel.TenantLedger

@Composable
fun TenantsUnitsScreen(
    data: HouseUiData,
    buildLedger: (Tenant) -> TenantLedger,
    onSaveUnit: (PropertyUnit) -> Unit,
    onDeleteUnit: (String) -> Unit,
    onSaveTenant: (Tenant, String?) -> Unit,
    onMoveOutTenant: (Tenant, String) -> Unit,
    onDeleteTenant: (Tenant) -> Unit,
    onQuickPayTenant: (Tenant) -> Unit,
    onQuickSmsTenant: (Tenant, SmsTemplateType) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Tenants, 1 = Units
    var searchQuery by remember { mutableStateOf("") }
    var editingUnit by remember { mutableStateOf<PropertyUnit?>(null) }
    var showUnitDialog by remember { mutableStateOf(false) }
    var editingTenant by remember { mutableStateOf<Tenant?>(null) }
    var showTenantDialog by remember { mutableStateOf(false) }
    var ledgerTenant by remember { mutableStateOf<Tenant?>(null) }

    val filteredTenants = remember(data.tenants, searchQuery) {
        if (searchQuery.isBlank()) data.tenants
        else data.tenants.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.phone.contains(searchQuery, ignoreCase = true) ||
                it.unitNumber.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredUnits = remember(data.units, searchQuery) {
        if (searchQuery.isBlank()) data.units
        else data.units.filter {
            it.unitNumber.contains(searchQuery, ignoreCase = true) ||
                it.floor.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 0) {
                        editingTenant = null
                        showTenantDialog = true
                    } else {
                        editingUnit = null
                        showUnitDialog = true
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("fab_add_tenant_or_unit")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (selectedTab == 0) "নতুন ভাড়াটিয়া" else "নতুন ইউনিট"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("tab_tenants")
                ) {
                    Text("ভাড়াটিয়া (${data.tenants.size})")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("tab_units")
                ) {
                    Text("ইউনিট (${data.units.size})")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("নাম, মোবাইল বা ইউনিট নম্বর দিয়ে খুঁজুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    if (filteredTenants.isEmpty()) {
                        item {
                            EmptyLedgerCard(
                                title = "কোনো ভাড়াটিয়া যুক্ত নেই",
                                subtitle = if (data.units.isEmpty()) "প্রথমে 'ইউনিট' ট্যাব থেকে একটি ফ্ল্যাট/ইউনিট যোগ করুন, তারপর ভাড়াটিয়া বসান।" else "নতুন ভাড়াটিয়া যোগ করতে + বাটনে ট্যাপ করুন।",
                                actionLabel = if (data.units.isEmpty()) "ইউনিট যোগ করুন" else "ভাড়াটিয়া যোগ করুন",
                                onAction = {
                                    if (data.units.isEmpty()) {
                                        selectedTab = 1
                                        editingUnit = null
                                        showUnitDialog = true
                                    } else {
                                        editingTenant = null
                                        showTenantDialog = true
                                    }
                                }
                            )
                        }
                    } else {
                        items(filteredTenants, key = { it.id }) { tenant ->
                            val ledger = remember(tenant, data.bills, data.payments) { buildLedger(tenant) }
                            TenantCard(
                                tenant = tenant,
                                ledger = ledger,
                                onOpenLedger = { ledgerTenant = tenant },
                                onEdit = {
                                    editingTenant = tenant
                                    showTenantDialog = true
                                },
                                onPay = { onQuickPayTenant(tenant) },
                                onSms = { onQuickSmsTenant(tenant, SmsTemplateType.DUE_REMINDER) }
                            )
                        }
                    }
                } else {
                    if (filteredUnits.isEmpty()) {
                        item {
                            EmptyLedgerCard(
                                title = "কোনো ইউনিট তৈরি করা হয়নি",
                                subtitle = "বাড়ির সব ফ্ল্যাট বা রুম (যেমন: 2A, 2B, 3A) এবং মাসিক ভাড়া ও ডিফল্ট বিল সেট করুন।",
                                actionLabel = "+ নতুন ইউনিট যোগ করুন",
                                onAction = {
                                    editingUnit = null
                                    showUnitDialog = true
                                }
                            )
                        }
                    } else {
                        items(filteredUnits, key = { it.id }) { unit ->
                            UnitCard(
                                unit = unit,
                                tenant = data.tenants.firstOrNull {
                                    it.unitId == unit.id && it.tenantStatusEnum == TenantStatus.ACTIVE
                                },
                                onEdit = {
                                    editingUnit = unit
                                    showUnitDialog = true
                                },
                                onDelete = { onDeleteUnit(unit.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showUnitDialog) {
        UnitFormDialog(
            existing = editingUnit,
            onDismiss = { showUnitDialog = false },
            onSave = { unit ->
                onSaveUnit(unit)
                showUnitDialog = false
            }
        )
    }

    if (showTenantDialog) {
        TenantFormDialog(
            existing = editingTenant,
            units = data.units,
            onDismiss = { showTenantDialog = false },
            onSave = { tenant, oldUnitId ->
                onSaveTenant(tenant, oldUnitId)
                showTenantDialog = false
            }
        )
    }

    ledgerTenant?.let { t ->
        val freshTenant = data.tenants.firstOrNull { it.id == t.id } ?: t
        val ledger = buildLedger(freshTenant)
        TenantLedgerDialog(
            ledger = ledger,
            onDismiss = { ledgerTenant = null },
            onReceivePayment = {
                ledgerTenant = null
                onQuickPayTenant(freshTenant)
            },
            onSendSms = {
                ledgerTenant = null
                onQuickSmsTenant(freshTenant, SmsTemplateType.DUE_REMINDER)
            },
            onMoveOut = {
                onMoveOutTenant(freshTenant, DateFormats.todayIso())
                ledgerTenant = null
            },
            onDelete = {
                onDeleteTenant(freshTenant)
                ledgerTenant = null
            }
        )
    }
}

@Composable
private fun TenantCard(
    tenant: Tenant,
    ledger: TenantLedger,
    onOpenLedger: () -> Unit,
    onEdit: () -> Unit,
    onPay: () -> Unit,
    onSms: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenLedger)
            .testTag("tenant_card_${tenant.unitNumber}")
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
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = tenant.unitNumber,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column {
                        Text(tenant.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${tenant.phone} • প্রবেশ: ${tenant.moveInDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("মাসিক ভাড়া", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyFormat.taka(tenant.monthlyRent), style = MaterialTheme.typography.titleSmall)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Advance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyFormat.taka(tenant.advanceAmount), style = MaterialTheme.typography.titleSmall)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("মোট বকেয়া", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        MoneyFormat.taka(ledger.totalDue),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (ledger.totalDue > 0) MaterialTheme.colorScheme.tertiary else EmeraldPaid
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onOpenLedger, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("সম্পূর্ণ হিসাব", maxLines = 1)
                }
                FilledTonalButton(onClick = onPay, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পেমেন্ট", maxLines = 1)
                }
                IconButton(onClick = onSms) {
                    Icon(Icons.Default.Sms, contentDescription = "SIM SMS", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun UnitCard(
    unit: PropertyUnit,
    tenant: Tenant?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val occupied = unit.unitStatusEnum == UnitStatus.OCCUPIED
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.HomeWork, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("ইউনিট ${unit.unitNumber}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (unit.floor.isNotBlank()) "তলা: ${unit.floor}" else "আবাসিক ইউনিট",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    text = unit.unitStatusEnum.labelBn,
                    containerColor = if (occupied) SoftEmeraldContainer else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (occupied) EmeraldPaid else MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "মাসিক ভাড়া: ${MoneyFormat.taka(unit.monthlyRent)}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (tenant != null) {
                        Text(
                            "ভাড়াটিয়া: ${tenant.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    val defaults = listOfNotNull(
                        unit.defaultWaterBill.takeIf { it > 0 }?.let { "পানি ${MoneyFormat.taka(it)}" },
                        unit.defaultGasBill.takeIf { it > 0 }?.let { "গ্যাস ${MoneyFormat.taka(it)}" },
                        unit.defaultInternetBill.takeIf { it > 0 }?.let { "নেট ${MoneyFormat.taka(it)}" }
                    ).joinToString(" • ")
                    if (defaults.isNotBlank()) {
                        Text(defaults, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun TenantLedgerDialog(
    ledger: TenantLedger,
    onDismiss: () -> Unit,
    onReceivePayment: () -> Unit,
    onSendSms: () -> Unit,
    onMoveOut: () -> Unit,
    onDelete: () -> Unit
) {
    val t = ledger.tenant
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("${t.name} (ইউনিট ${t.unitNumber})")
                Text(
                    "${t.phone} • স্ট্যাটাস: ${t.tenantStatusEnum.labelBn}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("মোট বিল:", style = MaterialTheme.typography.bodySmall)
                            Text(MoneyFormat.taka(ledger.totalBilled), fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("মোট পরিশোধ:", style = MaterialTheme.typography.bodySmall)
                            Text(MoneyFormat.taka(ledger.totalPaid), color = EmeraldPaid, fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("মোট বকেয়া:", style = MaterialTheme.typography.bodySmall)
                            Text(MoneyFormat.taka(ledger.totalDue), color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("অগ্রিম (Advance):", style = MaterialTheme.typography.bodySmall)
                            Text(MoneyFormat.taka(t.advanceAmount), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Text("প্রবেশ: ${t.moveInDate}" + if (t.moveOutDate.isNotBlank()) " • প্রস্থান: ${t.moveOutDate}" else "", style = MaterialTheme.typography.bodySmall)
                if (t.agreementExpiryDate.isNotBlank()) {
                    Text("চুক্তির মেয়াদ শেষ: ${t.agreementExpiryDate}", style = MaterialTheme.typography.bodySmall)
                }
                if (t.nidNumber.isNotBlank()) {
                    Text("NID: ${t.nidNumber}", style = MaterialTheme.typography.bodySmall)
                }

                HorizontalDivider()
                Text("বিলের তালিকা (${ledger.allBills.size})", style = MaterialTheme.typography.titleSmall)
                if (ledger.allBills.isEmpty()) {
                    Text("এখনো কোনো বিল তৈরি হয়নি।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    ledger.allBills.take(8).forEach { bill ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${bill.categoryEnum.labelBn} (${bill.billingMonth})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("বাকি: ${MoneyFormat.taka(bill.remainingDue)}", style = MaterialTheme.typography.labelSmall)
                            }
                            BillStatusBadge(bill.statusEnum)
                        }
                    }
                }

                HorizontalDivider()
                Text("পেমেন্ট ইতিহাস (${ledger.payments.size})", style = MaterialTheme.typography.titleSmall)
                if (ledger.payments.isEmpty()) {
                    Text("কোনো পেমেন্ট রেকর্ড নেই।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    ledger.payments.take(6).forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${p.paidDateTime} • ${p.methodEnum.labelBn}", style = MaterialTheme.typography.bodySmall)
                            Text(MoneyFormat.taka(p.amount), style = MaterialTheme.typography.bodySmall, color = EmeraldPaid, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = onReceivePayment, modifier = Modifier.weight(1f)) {
                        Text("পেমেন্ট নিন")
                    }
                    FilledTonalButton(onClick = onSendSms, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SIM SMS")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (t.tenantStatusEnum == TenantStatus.ACTIVE) {
                        TextButton(onClick = onMoveOut) {
                            Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Move Out")
                        }
                    }
                    TextButton(onClick = onDelete) {
                        Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
        }
    )
}

@Composable
private fun UnitFormDialog(
    existing: PropertyUnit?,
    onDismiss: () -> Unit,
    onSave: (PropertyUnit) -> Unit
) {
    var unitNumber by remember { mutableStateOf(existing?.unitNumber ?: "") }
    var floor by remember { mutableStateOf(existing?.floor ?: "") }
    var rent by remember { mutableStateOf(existing?.monthlyRent?.takeIf { it > 0 }?.let { MoneyFormat.plainNumber(it) } ?: "") }
    var water by remember { mutableStateOf(existing?.defaultWaterBill?.takeIf { it > 0 }?.let { MoneyFormat.plainNumber(it) } ?: "") }
    var gas by remember { mutableStateOf(existing?.defaultGasBill?.takeIf { it > 0 }?.let { MoneyFormat.plainNumber(it) } ?: "") }
    var internet by remember { mutableStateOf(existing?.defaultInternetBill?.takeIf { it > 0 }?.let { MoneyFormat.plainNumber(it) } ?: "") }
    var maint by remember { mutableStateOf(existing?.defaultMaintenanceBill?.takeIf { it > 0 }?.let { MoneyFormat.plainNumber(it) } ?: "") }
    var cleaning by remember { mutableStateOf(existing?.defaultCleaningBill?.takeIf { it > 0 }?.let { MoneyFormat.plainNumber(it) } ?: "") }
    var parking by remember { mutableStateOf(existing?.defaultParkingBill?.takeIf { it > 0 }?.let { MoneyFormat.plainNumber(it) } ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "নতুন ইউনিট যোগ করুন" else "ইউনিট সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = unitNumber,
                    onValueChange = { unitNumber = it },
                    label = { Text("ইউনিট নম্বর (যেমন: 2A)*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = floor,
                    onValueChange = { floor = it },
                    label = { Text("তলা (যেমন: 2nd Floor)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rent,
                    onValueChange = { rent = it },
                    label = { Text("মাসিক ভাড়া (৳)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("ডিফল্ট মাসিক বিল (ঐচ্ছিক)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = water,
                        onValueChange = { water = it },
                        label = { Text("পানি") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = gas,
                        onValueChange = { gas = it },
                        label = { Text("গ্যাস") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = internet,
                        onValueChange = { internet = it },
                        label = { Text("ইন্টারনেট") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maint,
                        onValueChange = { maint = it },
                        label = { Text("মেইনটেন্যান্স") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cleaning,
                        onValueChange = { cleaning = it },
                        label = { Text("ক্লিনিং") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = parking,
                        onValueChange = { parking = it },
                        label = { Text("পার্কিং") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val unit = PropertyUnit(
                        id = existing?.id ?: "",
                        unitNumber = unitNumber.trim(),
                        floor = floor.trim(),
                        monthlyRent = rent.toDoubleOrNull() ?: 0.0,
                        status = existing?.status ?: UnitStatus.VACANT.name,
                        defaultWaterBill = water.toDoubleOrNull() ?: 0.0,
                        defaultGasBill = gas.toDoubleOrNull() ?: 0.0,
                        defaultInternetBill = internet.toDoubleOrNull() ?: 0.0,
                        defaultMaintenanceBill = maint.toDoubleOrNull() ?: 0.0,
                        defaultCleaningBill = cleaning.toDoubleOrNull() ?: 0.0,
                        defaultParkingBill = parking.toDoubleOrNull() ?: 0.0
                    )
                    onSave(unit)
                },
                enabled = unitNumber.isNotBlank() && (rent.toDoubleOrNull() ?: -1.0) >= 0.0
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TenantFormDialog(
    existing: Tenant?,
    units: List<PropertyUnit>,
    onDismiss: () -> Unit,
    onSave: (Tenant, String?) -> Unit
) {
    var selectedUnit by remember {
        mutableStateOf(units.firstOrNull { it.id == existing?.unitId } ?: units.firstOrNull())
    }
    var unitExpanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var rent by remember {
        mutableStateOf(
            existing?.monthlyRent?.let { MoneyFormat.plainNumber(it) }
                ?: selectedUnit?.monthlyRent?.let { MoneyFormat.plainNumber(it) } ?: ""
        )
    }
    var advance by remember { mutableStateOf(existing?.advanceAmount?.let { MoneyFormat.plainNumber(it) } ?: "0") }
    var moveIn by remember { mutableStateOf(existing?.moveInDate?.ifBlank { DateFormats.todayIso() } ?: DateFormats.todayIso()) }
    var moveOut by remember { mutableStateOf(existing?.moveOutDate ?: "") }
    var agreementExpiry by remember { mutableStateOf(existing?.agreementExpiryDate ?: "") }
    var nid by remember { mutableStateOf(existing?.nidNumber ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "নতুন ভাড়াটিয়া যুক্ত করুন" else "ভাড়াটিয়া সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = unitExpanded,
                    onExpandedChange = { unitExpanded = !unitExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedUnit?.let { "${it.unitNumber} (৳${MoneyFormat.plainNumber(it.monthlyRent)})" }
                            ?: "আগে ইউনিট তৈরি করুন",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("ইউনিট নম্বর*") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = unitExpanded,
                        onDismissRequest = { unitExpanded = false }
                    ) {
                        units.forEach { u ->
                            DropdownMenuItem(
                                text = { Text("${u.unitNumber} • ${u.unitStatusEnum.labelBn} (${MoneyFormat.taka(u.monthlyRent)})") },
                                onClick = {
                                    selectedUnit = u
                                    if (rent.isBlank() || existing == null) {
                                        rent = MoneyFormat.plainNumber(u.monthlyRent)
                                    }
                                    unitExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("ভাড়াটিয়ার নাম*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rent,
                        onValueChange = { rent = it },
                        label = { Text("মাসিক ভাড়া (৳)*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = advance,
                        onValueChange = { advance = it },
                        label = { Text("Advance (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = moveIn,
                        onValueChange = { moveIn = it },
                        label = { Text("Move-in (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = moveOut,
                        onValueChange = { moveOut = it },
                        label = { Text("Move-out (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = agreementExpiry,
                    onValueChange = { agreementExpiry = it },
                    label = { Text("চুক্তির মেয়াদ শেষ (YYYY-MM-DD, ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nid,
                    onValueChange = { nid = it },
                    label = { Text("জাতীয় পরিচয়পত্র / NID (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val unit = selectedUnit ?: return@Button
                    val tenant = Tenant(
                        id = existing?.id ?: "",
                        name = name.trim(),
                        phone = phone.trim(),
                        unitId = unit.id,
                        unitNumber = unit.unitNumber,
                        monthlyRent = rent.toDoubleOrNull() ?: unit.monthlyRent,
                        advanceAmount = advance.toDoubleOrNull() ?: 0.0,
                        moveInDate = moveIn.ifBlank { DateFormats.todayIso() },
                        moveOutDate = moveOut.trim(),
                        agreementExpiryDate = agreementExpiry.trim(),
                        nidNumber = nid.trim(),
                        status = if (moveOut.isNotBlank()) TenantStatus.MOVED_OUT.name else TenantStatus.ACTIVE.name
                    )
                    onSave(tenant, existing?.unitId)
                },
                enabled = selectedUnit != null && name.isNotBlank() && phone.isNotBlank()
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
