package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BillStatus
import com.example.model.HouseProfile
import com.example.model.MonthlyBill
import com.example.model.PaymentRecord
import com.example.model.SmsTemplateType
import com.example.model.Tenant
import com.example.ui.theme.EmeraldPaid
import com.example.ui.theme.SoftEmeraldContainer
import com.example.ui.theme.SoftGoldContainer
import com.example.util.DateFormats
import com.example.util.MoneyFormat
import com.example.util.ReceiptPdfHelper
import com.example.util.SmsHelper

@Composable
fun MonthSelectorBar(
    selectedMonth: String,
    onMonthSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { onMonthSelected(DateFormats.shiftYearMonth(selectedMonth, -1)) },
                modifier = Modifier.testTag("prev_month_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "আগের মাস"
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = DateFormats.formatMonthLabel(selectedMonth),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = selectedMonth,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { onMonthSelected(DateFormats.shiftYearMonth(selectedMonth, 1)) },
                modifier = Modifier.testTag("next_month_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "পরের মাস"
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun BillStatusBadge(status: BillStatus) {
    val (bg, fg) = when (status) {
        BillStatus.PAID -> SoftEmeraldContainer to EmeraldPaid
        BillStatus.PARTIAL -> SoftGoldContainer to MaterialTheme.colorScheme.onSecondaryContainer
        BillStatus.DUE -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    StatusPill(text = status.labelBn, containerColor = bg, contentColor = fg)
}

@Composable
fun EmptyLedgerCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_ledger),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .height(140.dp)
                    .fillMaxWidth(0.75f)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ReceiptViewerDialog(
    profile: HouseProfile,
    payment: PaymentRecord,
    onDismiss: () -> Unit,
    onSendSms: (String) -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.ReceiptLong,
                contentDescription = "রসিদ",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = profile.houseName.ifBlank { "Nahid Ar Bari" },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "রসিদ নং: ${payment.receiptNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "মোট গৃহীত টাকা",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = MoneyFormat.taka(payment.amount),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        BillStatusBadge(payment.statusEnum)
                    }
                }
                HorizontalDivider()
                ReceiptRow("ভাড়াটিয়া", "${payment.tenantName} (${payment.unitNumber})")
                ReceiptRow("মাস", DateFormats.formatMonthLabel(payment.billingMonth))
                ReceiptRow("বিভাগ", payment.categoryEnum.labelBn)
                ReceiptRow("মাধ্যম", payment.methodEnum.labelBn)
                ReceiptRow("তারিখ ও সময়", payment.paidDateTime)
                if (payment.transactionId.isNotBlank()) {
                    ReceiptRow("Transaction ID", payment.transactionId)
                }
                if (payment.notes.isNotBlank()) {
                    ReceiptRow("মন্তব্য", payment.notes)
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { ReceiptPdfHelper.openReceiptPdf(context, profile, payment) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { ReceiptPdfHelper.shareReceiptPdf(context, profile, payment) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share", maxLines = 1)
                    }
                }
                if (payment.tenantPhone.isNotBlank()) {
                    Button(
                        onClick = {
                            val msg = SmsHelper.buildPaymentConfirmationSms(profile.houseName, payment)
                            if (SmsHelper.launchSimSmsComposer(context, payment.tenantPhone, msg)) {
                                onSendSms(msg)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("SIM দিয়ে SMS কনফার্মেশন পাঠান")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("বন্ধ করুন")
            }
        }
    )
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsComposeDialog(
    houseName: String,
    tenants: List<Tenant>,
    bills: List<MonthlyBill>,
    selectedMonth: String,
    initialTenant: Tenant? = null,
    initialTemplate: SmsTemplateType = SmsTemplateType.DUE_REMINDER,
    initialMessage: String? = null,
    onDismiss: () -> Unit,
    onSentLogged: (tenantId: String, tenantName: String, phone: String, type: SmsTemplateType, msg: String) -> Unit
) {
    val context = LocalContext.current
    var selectedTenant by remember { mutableStateOf(initialTenant ?: tenants.firstOrNull()) }
    var tenantExpanded by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf(initialTemplate) }
    var message by remember {
        mutableStateOf(
            initialMessage ?: buildTemplateMessage(
                houseName = houseName,
                tenant = selectedTenant,
                type = selectedType,
                bills = bills,
                selectedMonth = selectedMonth
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নিজের SIM দিয়ে SMS পাঠান") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = tenantExpanded,
                    onExpandedChange = { tenantExpanded = !tenantExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedTenant?.let { "${it.unitNumber} - ${it.name} (${it.phone})" } ?: "ভাড়াটিয়া নির্বাচন করুন",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("প্রাপক ভাড়াটিয়া") },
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
                                text = { Text("${t.unitNumber} • ${t.name} (${t.phone})") },
                                onClick = {
                                    selectedTenant = t
                                    tenantExpanded = false
                                    message = buildTemplateMessage(houseName, t, selectedType, bills, selectedMonth)
                                }
                            )
                        }
                    }
                }

                Text("টেমপ্লেট বাছাই করুন:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        SmsTemplateType.DUE_REMINDER,
                        SmsTemplateType.MONTHLY_RENT_REMINDER
                    ).forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                message = buildTemplateMessage(houseName, selectedTenant, type, bills, selectedMonth)
                            },
                            label = { Text(type.labelBn, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        SmsTemplateType.BILL_REMINDER,
                        SmsTemplateType.RENT_CONFIRMATION
                    ).forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                message = buildTemplateMessage(houseName, selectedTenant, type, bills, selectedMonth)
                            },
                            label = { Text(type.labelBn, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("SMS বার্তা") },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val tenant = selectedTenant
                    if (tenant != null && message.isNotBlank()) {
                        if (SmsHelper.launchSimSmsComposer(context, tenant.phone, message)) {
                            onSentLogged(tenant.id, tenant.name, tenant.phone, selectedType, message)
                            onDismiss()
                        }
                    }
                },
                enabled = selectedTenant != null && message.isNotBlank()
            ) {
                Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("SIM SMS খুলুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

private fun buildTemplateMessage(
    houseName: String,
    tenant: Tenant?,
    type: SmsTemplateType,
    bills: List<MonthlyBill>,
    selectedMonth: String
): String {
    if (tenant == null) return ""
    val dueTotal = bills.filter { it.tenantId == tenant.id }.sumOf { it.remainingDue }
    val utilityBill = bills.firstOrNull {
        it.tenantId == tenant.id && it.remainingDue > 0 && it.categoryEnum != com.example.model.BillCategory.RENT
    }
    return when (type) {
        SmsTemplateType.DUE_REMINDER -> SmsHelper.buildDueReminderSms(
            houseName = houseName,
            tenantName = tenant.name,
            unitNumber = tenant.unitNumber,
            totalDue = if (dueTotal > 0) dueTotal else tenant.monthlyRent,
            monthLabel = DateFormats.formatMonthLabel(selectedMonth)
        )
        SmsTemplateType.MONTHLY_RENT_REMINDER -> SmsHelper.buildMonthlyRentReminderSms(
            houseName = houseName,
            tenant = tenant,
            billingMonth = selectedMonth
        )
        SmsTemplateType.BILL_REMINDER -> if (utilityBill != null) {
            SmsHelper.buildUtilityBillReminderSms(houseName, utilityBill)
        } else {
            "[$houseName] প্রিয় ${tenant.name} (ইউনিট ${tenant.unitNumber}), ${DateFormats.formatMonthLabel(selectedMonth)} মাসের পানি/বিদ্যুৎ/গ্যাস বিল পরিশোধ করার অনুরোধ রইল।"
        }
        SmsTemplateType.RENT_CONFIRMATION -> "[$houseName] প্রিয় ${tenant.name} (ইউনিট ${tenant.unitNumber}), ${DateFormats.formatMonthLabel(selectedMonth)} মাসের ভাড়া ও বিল পরিশোধ হয়েছে। ধন্যবাদ।"
        SmsTemplateType.CUSTOM -> "[$houseName] প্রিয় ${tenant.name} (ইউনিট ${tenant.unitNumber}), "
    }
}
