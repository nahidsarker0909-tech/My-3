package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthHelper
import com.example.auth.AuthScreen
import com.example.data.HouseRepository
import com.example.data.SecurityPreferences
import com.example.model.SmsTemplateType
import com.example.model.Tenant
import com.example.ui.components.SmsComposeDialog
import com.example.ui.screens.BillFilterTab
import com.example.ui.screens.BillsRemindersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.PaymentPrefill
import com.example.ui.screens.PaymentsReceiptsScreen
import com.example.ui.screens.ReportsSecurityScreen
import com.example.ui.screens.TenantsUnitsScreen
import com.example.ui.theme.NahidArBariTheme
import com.example.viewmodel.HouseUiData
import com.example.viewmodel.HouseViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NahidArBariTheme {
                AppContent()
            }
        }
    }
}

private enum class AppTab(
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("হোম", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    TENANTS("ভাড়াটিয়া", Icons.Filled.Groups, Icons.Outlined.Groups),
    BILLS("বিল", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    PAYMENTS("পেমেন্ট", Icons.Filled.Payments, Icons.Outlined.Payments),
    REPORTS("রিপোর্ট", Icons.Filled.Assessment, Icons.Outlined.Assessment)
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "",
                userEmail = user.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val securityPrefs = remember(context) { SecurityPreferences(context.applicationContext) }

    val viewModel: HouseViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as Application
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                HouseViewModel(
                    repository = HouseRepository(db),
                    securityPrefs = SecurityPreferences(app),
                    currentUserId = currentUserId,
                    currentUserDisplayName = userDisplayName
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val securitySettings by viewModel.securitySettings.collectAsStateWithLifecycle()
    var unlocked by rememberSaveable(currentUserId) { mutableStateOf(false) }

    // Gate behind PIN / Biometric lock if enabled
    if (securitySettings.pinEnabled && !unlocked) {
        val houseTitle = (uiState as? UiState.Success)?.data?.profile?.houseName ?: "Nahid Ar Bari"
        LockScreen(
            houseName = houseTitle,
            biometricEnabled = securitySettings.biometricEnabled,
            onVerifyPin = { input -> securityPrefs.verifyPin(input, securitySettings.pinHash) },
            onUnlocked = { unlocked = true }
        )
        return
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    var billInitialTab by remember { mutableStateOf(BillFilterTab.ALL) }
    var paymentPrefill by remember { mutableStateOf<PaymentPrefill?>(null) }
    var smsTargetTenant by remember { mutableStateOf<Pair<Tenant, SmsTemplateType>?>(null) }

    if (currentTab != AppTab.DASHBOARD) {
        BackHandler { currentTab = AppTab.DASHBOARD }
    }

    val reminderCount = (uiState as? UiState.Success)?.data?.reminders?.size ?: 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab == AppTab.BILLS && reminderCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$reminderCount") } }) {
                                            Icon(iconVector, contentDescription = tab.labelBn)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = tab.labelBn)
                                    }
                                },
                                label = { Text(tab.labelBn, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        Spacer(Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab == AppTab.BILLS && reminderCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$reminderCount") } }) {
                                            Icon(iconVector, contentDescription = tab.labelBn)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = tab.labelBn)
                                    }
                                },
                                label = { Text(tab.labelBn) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) {
                        when (val state = uiState) {
                            UiState.Loading -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator()
                                    Spacer(Modifier.height(12.dp))
                                    Text("বাড়ির হিসাব লোড হচ্ছে...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            is UiState.Error -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyLarge,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Button(onClick = {
                                        AuthHelper.signOut(credentialManager, scope)
                                    }) {
                                        Text("পুনরায় সাইন-ইন করুন")
                                    }
                                }
                            }
                            is UiState.Success -> {
                                val data: HouseUiData = state.data
                                when (currentTab) {
                                    AppTab.DASHBOARD -> DashboardScreen(
                                        data = data,
                                        onSelectMonth = viewModel::setSelectedMonth,
                                        onGenerateMonthlyBills = { viewModel.generateMonthlyBills(data) },
                                        onOpenReceivePayment = {
                                            paymentPrefill = PaymentPrefill()
                                            currentTab = AppTab.PAYMENTS
                                        },
                                        onOpenTenantsUnits = { currentTab = AppTab.TENANTS },
                                        onOpenBills = {
                                            billInitialTab = BillFilterTab.ALL
                                            currentTab = AppTab.BILLS
                                        },
                                        onOpenReminders = {
                                            billInitialTab = BillFilterTab.REMINDERS
                                            currentTab = AppTab.BILLS
                                        },
                                        onOpenReports = { currentTab = AppTab.REPORTS }
                                    )
                                    AppTab.TENANTS -> TenantsUnitsScreen(
                                        data = data,
                                        buildLedger = { t -> viewModel.buildTenantLedger(t, data) },
                                        onSaveUnit = viewModel::saveUnit,
                                        onDeleteUnit = viewModel::deleteUnit,
                                        onSaveTenant = viewModel::saveTenant,
                                        onMoveOutTenant = viewModel::moveOutTenant,
                                        onDeleteTenant = viewModel::deleteTenant,
                                        onQuickPayTenant = { tenant ->
                                            paymentPrefill = PaymentPrefill(tenant = tenant)
                                            currentTab = AppTab.PAYMENTS
                                        },
                                        onQuickSmsTenant = { tenant, type ->
                                            smsTargetTenant = tenant to type
                                        }
                                    )
                                    AppTab.BILLS -> BillsRemindersScreen(
                                        data = data,
                                        initialTab = billInitialTab,
                                        onSelectMonth = viewModel::setSelectedMonth,
                                        onSaveBill = viewModel::saveBill,
                                        onDeleteBill = viewModel::deleteBill,
                                        onGenerateMonthlyBills = { viewModel.generateMonthlyBills(data) },
                                        onPayBill = { bill ->
                                            paymentPrefill = PaymentPrefill(bill = bill)
                                            currentTab = AppTab.PAYMENTS
                                        },
                                        onLogSms = viewModel::logSms
                                    )
                                    AppTab.PAYMENTS -> PaymentsReceiptsScreen(
                                        data = data,
                                        prefill = paymentPrefill,
                                        onClearPrefill = { paymentPrefill = null },
                                        onSelectMonth = viewModel::setSelectedMonth,
                                        onRecordPayment = { tenant, month, cat, method, amt, trxId, notes, bill, onCreated ->
                                            viewModel.recordPayment(
                                                tenant = tenant,
                                                billingMonth = month,
                                                category = cat,
                                                method = method,
                                                amount = amt,
                                                transactionId = trxId,
                                                notes = notes,
                                                linkedBill = bill,
                                                existingPaymentCount = data.payments.size,
                                                onReceiptCreated = onCreated
                                            )
                                        },
                                        onDeletePayment = viewModel::deletePayment,
                                        onLogSms = viewModel::logSms
                                    )
                                    AppTab.REPORTS -> ReportsSecurityScreen(
                                        data = data,
                                        securitySettings = securitySettings,
                                        userEmail = userEmail,
                                        onSelectMonth = viewModel::setSelectedMonth,
                                        onAddExpense = viewModel::addExpense,
                                        onDeleteExpense = viewModel::deleteExpense,
                                        onLogSms = viewModel::logSms,
                                        onSaveProfile = viewModel::saveProfile,
                                        onSetPin = viewModel::setPin,
                                        onDisablePin = viewModel::disablePin,
                                        onSetBiometric = viewModel::setBiometricEnabled,
                                        onBuildBackupJson = { viewModel.buildBackupJson(data) },
                                        onRestoreBackupJson = viewModel::restoreFromBackupJson,
                                        onSignOut = {
                                            unlocked = false
                                            AuthHelper.signOut(credentialManager, scope)
                                        }
                                    )
                                }

                                smsTargetTenant?.let { (tenant, type) ->
                                    SmsComposeDialog(
                                        houseName = data.profile.houseName,
                                        tenants = data.tenants,
                                        bills = data.bills,
                                        selectedMonth = data.selectedMonth,
                                        initialTenant = tenant,
                                        initialTemplate = type,
                                        onDismiss = { smsTargetTenant = null },
                                        onSentLogged = viewModel::logSms
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
