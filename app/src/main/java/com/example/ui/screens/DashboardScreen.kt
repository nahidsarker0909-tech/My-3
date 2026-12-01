package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddHome
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccountRole
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.theme.EmeraldPaid
import com.example.util.DateFormats
import com.example.util.MoneyFormat
import com.example.viewmodel.HouseUiData

@Composable
fun DashboardScreen(
    data: HouseUiData,
    onSelectMonth: (String) -> Unit,
    onGenerateMonthlyBills: () -> Unit,
    onOpenReceivePayment: () -> Unit,
    onOpenTenantsUnits: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenReports: () -> Unit
) {
    val dash = data.dashboard
    val roleLabel = AccountRole.fromRaw(data.profile.accountRole).labelBn

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            // Hero Property Header Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_property),
                    contentDescription = "Property Hero",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = roleLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (dash.reminderCount > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenReminders)
                                    .testTag("dashboard_reminder_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.NotificationsActive,
                                        contentDescription = "রিমাইন্ডার",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${dash.reminderCount} রিমাইন্ডার",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }

                    Column {
                        Text(
                            text = data.profile.houseName.ifBlank { "Nahid Ar Bari" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = data.profile.address.ifBlank { "মাসিক ভাড়া ও বিল ড্যাশবোর্ড" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        item {
            MonthSelectorBar(
                selectedMonth = data.selectedMonth,
                onMonthSelected = onSelectMonth
            )
        }

        // Collection Progress Overview
        item {
            val targetTotal = (dash.receivedThisMonth + dash.totalDueAll).coerceAtLeast(1.0)
            val progress = (dash.receivedThisMonth / targetTotal).toFloat().coerceIn(0f, 1f)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${DateFormats.formatMonthLabel(data.selectedMonth)} আদায় ও বকেয়া",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${(progress * 100).toInt()}% আদায়",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPaid
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = EmeraldPaid,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Received টাকা", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                MoneyFormat.taka(dash.receivedThisMonth),
                                style = MaterialTheme.typography.titleLarge,
                                color = EmeraldPaid
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("মোট Due", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                MoneyFormat.taka(dash.totalDueAll),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }

        // 2x2 Core Property Metrics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardMetricCard(
                        icon = Icons.Default.HomeWork,
                        label = "মোট ইউনিট",
                        value = "${dash.totalUnits} টি",
                        subValue = "ভাড়া ${dash.occupiedUnits} • খালি ${dash.vacantUnits}",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onOpenTenantsUnits,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        icon = Icons.Default.AccountBalanceWallet,
                        label = "মোট মাসিক ভাড়া",
                        value = MoneyFormat.taka(dash.expectedMonthlyRent),
                        subValue = "সক্রিয় ভাড়াটিয়া",
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenTenantsUnits,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardMetricCard(
                        icon = Icons.Default.WaterDrop,
                        label = "Water Bill",
                        value = MoneyFormat.taka(dash.waterBillThisMonth),
                        subValue = DateFormats.formatMonthLabel(data.selectedMonth),
                        tint = Color(0xFF0284C7),
                        onClick = onOpenBills,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        icon = Icons.Default.Bolt,
                        label = "Electricity Bill",
                        value = MoneyFormat.taka(dash.electricityBillThisMonth),
                        subValue = "মিটার রিডিং বিল",
                        tint = Color(0xFFD97706),
                        onClick = onOpenBills,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardMetricCard(
                        icon = Icons.Default.LocalFireDepartment,
                        label = "Gas ও অন্যান্য বিল",
                        value = MoneyFormat.taka(dash.gasAndOtherThisMonth),
                        subValue = "গ্যাস, নেট, সার্ভিস",
                        tint = MaterialTheme.colorScheme.tertiary,
                        onClick = onOpenBills,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        icon = Icons.Default.WarningAmber,
                        label = "মোট বকেয়া (Due)",
                        value = MoneyFormat.taka(dash.totalDueAll),
                        subValue = "${dash.reminderCount} টি রিমাইন্ডার",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onOpenReminders,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "দ্রুত কাজ (Quick Actions)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenReceivePayment,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_receive_payment")
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("পেমেন্ট নিন")
                        }
                        FilledTonalButton(
                            onClick = onGenerateMonthlyBills,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_generate_bills")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("মাসিক বিল")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenTenantsUnits,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AddHome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ইউনিট/ভাড়াটিয়া")
                        }
                        FilledTonalButton(
                            onClick = onOpenReports,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("রিপোর্ট দেখুন")
                        }
                    }
                }
            }
        }

        if (data.units.isEmpty() && data.tenants.isEmpty()) {
            item {
                EmptyLedgerCard(
                    title = "আপনার বাড়ির ইউনিট ও ভাড়াটিয়া যোগ করে শুরু করুন",
                    subtitle = "প্রথমে ফ্ল্যাট/ইউনিট যোগ করুন, এরপর ভাড়াটিয়া যুক্ত করলে এক ক্লিকেই প্রতি মাসের ভাড়া ও বিল তৈরি হবে।",
                    actionLabel = "প্রথম ইউনিট যোগ করুন",
                    onAction = onOpenTenantsUnits
                )
            }
        }
    }
}

@Composable
private fun DashboardMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    subValue: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = tint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
