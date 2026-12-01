package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HouseRepository
import com.example.data.SecurityPreferences
import com.example.data.SecuritySettings
import com.example.model.BillCategory
import com.example.model.BillStatus
import com.example.model.HouseProfile
import com.example.model.MonthlyBill
import com.example.model.PaymentCategory
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.PropertyExpense
import com.example.model.PropertyUnit
import com.example.model.SmsLog
import com.example.model.SmsTemplateType
import com.example.model.Tenant
import com.example.model.TenantStatus
import com.example.model.UnitStatus
import com.example.util.DateFormats
import com.example.util.MoneyFormat
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ReminderKind(val labelBn: String) {
    RENT_DUE("ভাড়া বকেয়া"),
    BILL_DUE("বিল বকেয়া"),
    AGREEMENT_EXPIRY("চুক্তির মেয়াদ")
}

data class ReminderItem(
    val id: String,
    val kind: ReminderKind,
    val title: String,
    val subtitle: String,
    val phone: String,
    val tenantName: String,
    val unitNumber: String,
    val dueAmount: Double,
    val urgencyDays: Int?,
    val bill: MonthlyBill? = null,
    val tenant: Tenant? = null
)

data class TenantLedger(
    val tenant: Tenant,
    val totalBilled: Double,
    val totalPaid: Double,
    val totalDue: Double,
    val openBills: List<MonthlyBill>,
    val allBills: List<MonthlyBill>,
    val payments: List<PaymentRecord>
)

data class DashboardSummary(
    val totalUnits: Int = 0,
    val occupiedUnits: Int = 0,
    val vacantUnits: Int = 0,
    val expectedMonthlyRent: Double = 0.0,
    val receivedThisMonth: Double = 0.0,
    val totalDueAll: Double = 0.0,
    val waterBillThisMonth: Double = 0.0,
    val electricityBillThisMonth: Double = 0.0,
    val gasAndOtherThisMonth: Double = 0.0,
    val reminderCount: Int = 0
)

data class MonthlyReportSummary(
    val billingMonth: String = DateFormats.currentYearMonth(),
    val totalRentBilled: Double = 0.0,
    val totalWaterBilled: Double = 0.0,
    val totalElectricityBilled: Double = 0.0,
    val totalGasBilled: Double = 0.0,
    val totalOtherBilled: Double = 0.0,
    val totalReceived: Double = 0.0,
    val totalDue: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netIncome: Double = 0.0
)

data class HouseUiData(
    val profile: HouseProfile = HouseProfile(),
    val units: List<PropertyUnit> = emptyList(),
    val tenants: List<Tenant> = emptyList(),
    val bills: List<MonthlyBill> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val expenses: List<PropertyExpense> = emptyList(),
    val smsLogs: List<SmsLog> = emptyList(),
    val selectedMonth: String = DateFormats.currentYearMonth(),
    val dashboard: DashboardSummary = DashboardSummary(),
    val monthlyReport: MonthlyReportSummary = MonthlyReportSummary(),
    val reminders: List<ReminderItem> = emptyList()
)

class HouseViewModel(
    private val repository: HouseRepository,
    private val securityPrefs: SecurityPreferences,
    private val currentUserId: String,
    private val currentUserDisplayName: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val securitySettings: StateFlow<SecuritySettings> = securityPrefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SecuritySettings())

    init {
        viewModelScope.launch {
            repository.ensureHouseProfile(currentUserDisplayName)
        }
    }

    private fun <T> Flow<T>.toSafeFlow(label: String): Flow<Result<T>> =
        map<T, Result<T>> { Result.success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(Result.failure(rootError))
            }

    private val coreStreamsFlow = combine(
        repository.observeHouseProfile(currentUserId).toSafeFlow("profile"),
        repository.observeUnits(currentUserId).toSafeFlow("units"),
        repository.observeTenants(currentUserId).toSafeFlow("tenants"),
        repository.observeBills(currentUserId).toSafeFlow("bills")
    ) { profRes, unitsRes, tenantsRes, billsRes ->
        Quad(profRes, unitsRes, tenantsRes, billsRes)
    }

    private val secondaryStreamsFlow = combine(
        repository.observePayments(currentUserId).toSafeFlow("payments"),
        repository.observeExpenses(currentUserId).toSafeFlow("expenses"),
        repository.observeSmsLogs(currentUserId).toSafeFlow("smsLogs"),
        securityPrefs.settingsFlow
    ) { payRes, expRes, smsRes, settings ->
        Quad(payRes, expRes, smsRes, settings)
    }

    val uiState: StateFlow<UiState<HouseUiData>> = combine(
        coreStreamsFlow,
        secondaryStreamsFlow
    ) { core, sec ->
        val firstFailure = listOf(
            core.first,
            core.second,
            core.third,
            core.fourth,
            sec.first,
            sec.second,
            sec.third
        ).firstOrNull { it.isFailure }?.exceptionOrNull()

        if (firstFailure != null) {
            UiState.Error(firstFailure.localizedMessage ?: "ডেটা লোড করতে সমস্যা হয়েছে")
        } else {
            val profile = core.first.getOrNull() ?: HouseProfile(
                userId = currentUserId,
                houseName = "Nahid Ar Bari",
                ownerName = currentUserDisplayName
            )
            val units = (core.second.getOrNull() ?: emptyList()).sortedBy { it.unitNumber }
            val tenants = (core.third.getOrNull() ?: emptyList()).sortedBy { it.unitNumber }
            val bills = (core.fourth.getOrNull() ?: emptyList())
                .sortedByDescending { it.billingMonth }
            val payments = (sec.first.getOrNull() ?: emptyList())
                .sortedByDescending { it.paidDateTime }
            val expenses = (sec.second.getOrNull() ?: emptyList())
                .sortedByDescending { it.expenseDate }
            val smsLogs = (sec.third.getOrNull() ?: emptyList())
                .sortedByDescending { it.sentDateTime }
            val month = sec.fourth.selectedMonth

            val dashboard = computeDashboard(units, tenants, bills, payments, month)
            val report = computeMonthlyReport(bills, payments, expenses, month)
            val reminders = computeReminders(tenants, bills)

            UiState.Success(
                HouseUiData(
                    profile = profile,
                    units = units,
                    tenants = tenants,
                    bills = bills,
                    payments = payments,
                    expenses = expenses,
                    smsLogs = smsLogs,
                    selectedMonth = month,
                    dashboard = dashboard,
                    monthlyReport = report,
                    reminders = reminders.copySizeAware(dashboard)
                )
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    private fun List<ReminderItem>.copySizeAware(ignored: DashboardSummary): List<ReminderItem> = this

    private fun computeDashboard(
        units: List<PropertyUnit>,
        tenants: List<Tenant>,
        bills: List<MonthlyBill>,
        payments: List<PaymentRecord>,
        selectedMonth: String
    ): DashboardSummary {
        val totalUnits = units.size
        val occupiedUnits = units.count { it.unitStatusEnum == UnitStatus.OCCUPIED }
        val vacantUnits = (totalUnits - occupiedUnits).coerceAtLeast(0)
        val activeTenants = tenants.filter { it.tenantStatusEnum == TenantStatus.ACTIVE }
        val expectedRent = if (activeTenants.isNotEmpty()) {
            activeTenants.sumOf { it.monthlyRent }
        } else {
            units.filter { it.unitStatusEnum == UnitStatus.OCCUPIED }.sumOf { it.monthlyRent }
        }
        val monthPayments = payments.filter { it.billingMonth == selectedMonth }
        val received = monthPayments.sumOf { it.amount }
        val totalDueAll = bills.sumOf { it.remainingDue }

        val monthBills = bills.filter { it.billingMonth == selectedMonth }
        val water = monthBills.filter { it.categoryEnum == BillCategory.WATER }.sumOf { it.amount }
        val electric = monthBills.filter { it.categoryEnum == BillCategory.ELECTRICITY }.sumOf { it.amount }
        val gasOther = monthBills.filter {
            it.categoryEnum != BillCategory.RENT &&
                it.categoryEnum != BillCategory.WATER &&
                it.categoryEnum != BillCategory.ELECTRICITY
        }.sumOf { it.amount }

        val remindersCount = computeReminders(tenants, bills).size

        return DashboardSummary(
            totalUnits = totalUnits,
            occupiedUnits = occupiedUnits,
            vacantUnits = vacantUnits,
            expectedMonthlyRent = expectedRent,
            receivedThisMonth = received,
            totalDueAll = totalDueAll,
            waterBillThisMonth = water,
            electricityBillThisMonth = electric,
            gasAndOtherThisMonth = gasOther,
            reminderCount = remindersCount
        )
    }

    private fun computeMonthlyReport(
        bills: List<MonthlyBill>,
        payments: List<PaymentRecord>,
        expenses: List<PropertyExpense>,
        selectedMonth: String
    ): MonthlyReportSummary {
        val monthBills = bills.filter { it.billingMonth == selectedMonth }
        val monthPayments = payments.filter { it.billingMonth == selectedMonth }
        val monthExpenses = expenses.filter { it.billingMonth == selectedMonth }

        val rent = monthBills.filter { it.categoryEnum == BillCategory.RENT }.sumOf { it.amount }
        val water = monthBills.filter { it.categoryEnum == BillCategory.WATER }.sumOf { it.amount }
        val electric = monthBills.filter { it.categoryEnum == BillCategory.ELECTRICITY }.sumOf { it.amount }
        val gas = monthBills.filter { it.categoryEnum == BillCategory.GAS }.sumOf { it.amount }
        val other = monthBills.filter {
            it.categoryEnum in setOf(
                BillCategory.INTERNET,
                BillCategory.MAINTENANCE,
                BillCategory.CLEANING,
                BillCategory.PARKING,
                BillCategory.OTHER
            )
        }.sumOf { it.amount }

        val received = monthPayments.sumOf { it.amount }
        val due = monthBills.sumOf { it.remainingDue }
        val expense = monthExpenses.sumOf { it.amount }

        return MonthlyReportSummary(
            billingMonth = selectedMonth,
            totalRentBilled = rent,
            totalWaterBilled = water,
            totalElectricityBilled = electric,
            totalGasBilled = gas,
            totalOtherBilled = other,
            totalReceived = received,
            totalDue = due,
            totalExpense = expense,
            netIncome = received - expense
        )
    }

    private fun computeReminders(
        tenants: List<Tenant>,
        bills: List<MonthlyBill>
    ): List<ReminderItem> {
        val items = mutableListOf<ReminderItem>()
        bills.filter { it.remainingDue > 0.0 }.forEach { bill ->
            val kind = if (bill.categoryEnum == BillCategory.RENT) ReminderKind.RENT_DUE else ReminderKind.BILL_DUE
            val days = DateFormats.daysUntil(bill.dueDate)
            items.add(
                ReminderItem(
                    id = "bill_${bill.id}",
                    kind = kind,
                    title = "${bill.unitNumber} • ${bill.tenantName}",
                    subtitle = "${bill.categoryEnum.labelBn} (${DateFormats.formatMonthLabel(bill.billingMonth)}) • শেষ তারিখ: ${bill.dueDate}",
                    phone = bill.tenantPhone,
                    tenantName = bill.tenantName,
                    unitNumber = bill.unitNumber,
                    dueAmount = bill.remainingDue,
                    urgencyDays = days,
                    bill = bill
                )
            )
        }
        tenants.filter {
            it.tenantStatusEnum == TenantStatus.ACTIVE && it.agreementExpiryDate.isNotBlank()
        }.forEach { tenant ->
            val days = DateFormats.daysUntil(tenant.agreementExpiryDate)
            if (days != null && days <= 45) {
                items.add(
                    ReminderItem(
                        id = "agr_${tenant.id}",
                        kind = ReminderKind.AGREEMENT_EXPIRY,
                        title = "${tenant.unitNumber} • ${tenant.name}",
                        subtitle = if (days < 0) {
                            "চুক্তির মেয়াদ ${-days} দিন আগে শেষ হয়েছে (${tenant.agreementExpiryDate})"
                        } else {
                            "চুক্তির মেয়াদ শেষ হতে $days দিন বাকি (${tenant.agreementExpiryDate})"
                        },
                        phone = tenant.phone,
                        tenantName = tenant.name,
                        unitNumber = tenant.unitNumber,
                        dueAmount = 0.0,
                        urgencyDays = days,
                        tenant = tenant
                    )
                )
            }
        }
        return items.sortedBy { it.urgencyDays ?: 999 }
    }

    fun buildTenantLedger(tenant: Tenant, data: HouseUiData): TenantLedger {
        val tBills = data.bills.filter { it.tenantId == tenant.id }
        val tPayments = data.payments.filter { it.tenantId == tenant.id }
        val openBills = tBills.filter { it.remainingDue > 0.0 }
        val totalBilled = tBills.sumOf { it.totalPayable }
        val totalPaid = tPayments.sumOf { it.amount }
        val totalDue = tBills.sumOf { it.remainingDue }
        return TenantLedger(
            tenant = tenant,
            totalBilled = totalBilled,
            totalPaid = totalPaid,
            totalDue = totalDue,
            openBills = openBills,
            allBills = tBills,
            payments = tPayments
        )
    }

    fun setSelectedMonth(month: String) {
        viewModelScope.launch { securityPrefs.setSelectedMonth(month) }
    }

    fun saveProfile(profile: HouseProfile) {
        viewModelScope.launch {
            val res = repository.saveHouseProfile(profile)
            _events.tryEmit(
                if (res.isSuccess) "বাড়ির তথ্য সংরক্ষণ হয়েছে"
                else res.exceptionOrNull()?.localizedMessage ?: "সংরক্ষণ করা যায়নি"
            )
        }
    }

    fun saveUnit(unit: PropertyUnit) {
        viewModelScope.launch {
            val res = repository.saveUnit(unit)
            _events.tryEmit(
                if (res.isSuccess) "ইউনিট ${unit.unitNumber} সংরক্ষণ হয়েছে"
                else res.exceptionOrNull()?.localizedMessage ?: "ইউনিট সংরক্ষণ করা যায়নি"
            )
        }
    }

    fun deleteUnit(unitId: String) {
        viewModelScope.launch {
            val res = repository.deleteUnit(unitId)
            _events.tryEmit(if (res.isSuccess) "ইউনিট মুছে ফেলা হয়েছে" else "ইউনিট মোছা যায়নি")
        }
    }

    fun saveTenant(tenant: Tenant, previousUnitId: String? = null) {
        viewModelScope.launch {
            val res = repository.saveTenant(tenant, previousUnitId)
            _events.tryEmit(
                if (res.isSuccess) "${tenant.name} এর তথ্য সংরক্ষণ হয়েছে"
                else res.exceptionOrNull()?.localizedMessage ?: "ভাড়াটিয়া সংরক্ষণ করা যায়নি"
            )
        }
    }

    fun moveOutTenant(tenant: Tenant, moveOutDate: String) {
        viewModelScope.launch {
            val res = repository.moveOutTenant(tenant, moveOutDate)
            _events.tryEmit(if (res.isSuccess) "ভাড়াটিয়া Move-Out আপডেট হয়েছে" else "আপডেট ব্যর্থ হয়েছে")
        }
    }

    fun deleteTenant(tenant: Tenant) {
        viewModelScope.launch {
            val res = repository.deleteTenant(tenant)
            _events.tryEmit(if (res.isSuccess) "ভাড়াটিয়া মুছে ফেলা হয়েছে" else "মোছা যায়নি")
        }
    }

    fun saveBill(bill: MonthlyBill) {
        viewModelScope.launch {
            val res = repository.saveBill(bill)
            _events.tryEmit(
                if (res.isSuccess) "${bill.categoryEnum.labelBn} সংরক্ষণ হয়েছে"
                else res.exceptionOrNull()?.localizedMessage ?: "বিল সংরক্ষণ করা যায়নি"
            )
        }
    }

    fun generateMonthlyBills(data: HouseUiData) {
        viewModelScope.launch {
            val res = repository.generateMonthlyBills(
                billingMonth = data.selectedMonth,
                units = data.units,
                tenants = data.tenants,
                existingBills = data.bills
            )
            res.onSuccess { count ->
                _events.tryEmit(
                    if (count > 0) "${DateFormats.formatMonthLabel(data.selectedMonth)} এর $count টি বিল তৈরি হয়েছে"
                    else "এই মাসের সব নিয়মিত বিল আগেই তৈরি করা আছে"
                )
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "বিল তৈরি করা যায়নি")
            }
        }
    }

    fun deleteBill(billId: String) {
        viewModelScope.launch {
            val res = repository.deleteBill(billId)
            _events.tryEmit(if (res.isSuccess) "বিল মুছে ফেলা হয়েছে" else "বিল মোছা যায়নি")
        }
    }

    fun recordPayment(
        tenant: Tenant,
        billingMonth: String,
        category: PaymentCategory,
        method: PaymentMethod,
        amount: Double,
        transactionId: String,
        notes: String,
        linkedBill: MonthlyBill?,
        existingPaymentCount: Int,
        onReceiptCreated: (PaymentRecord) -> Unit
    ) {
        viewModelScope.launch {
            val receiptNum = "NAB-${billingMonth.replace("-", "")}-${(existingPaymentCount + 1).toString().padStart(3, '0')}"
            val status = when {
                linkedBill != null && amount >= linkedBill.remainingDue -> BillStatus.PAID
                linkedBill != null && amount < linkedBill.remainingDue -> BillStatus.PARTIAL
                else -> BillStatus.PAID
            }
            val payment = PaymentRecord(
                receiptNumber = receiptNum,
                tenantId = tenant.id,
                tenantName = tenant.name,
                tenantPhone = tenant.phone,
                unitId = tenant.unitId,
                unitNumber = tenant.unitNumber,
                billId = linkedBill?.id ?: "",
                billingMonth = billingMonth,
                category = category.name,
                paymentMethod = method.name,
                amount = amount,
                paymentStatus = status.name,
                transactionId = transactionId.trim(),
                paidDateTime = DateFormats.nowReadable(),
                notes = notes.trim()
            )
            val res = repository.recordPayment(payment, linkedBill)
            res.onSuccess { created ->
                _events.tryEmit("পেমেন্ট ${MoneyFormat.taka(amount)} গ্রহণ হয়েছে • রসিদ $receiptNum")
                onReceiptCreated(created)
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "পেমেন্ট সংরক্ষণ ব্যর্থ হয়েছে")
            }
        }
    }

    fun deletePayment(paymentId: String) {
        viewModelScope.launch {
            val res = repository.deletePayment(paymentId)
            _events.tryEmit(if (res.isSuccess) "পেমেন্ট রেকর্ড মুছে ফেলা হয়েছে" else "মোছা যায়নি")
        }
    }

    fun addExpense(expense: PropertyExpense) {
        viewModelScope.launch {
            val res = repository.addExpense(expense)
            _events.tryEmit(
                if (res.isSuccess) "খরচ সংরক্ষণ হয়েছে"
                else res.exceptionOrNull()?.localizedMessage ?: "খরচ সংরক্ষণ ব্যর্থ হয়েছে"
            )
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            val res = repository.deleteExpense(expenseId)
            _events.tryEmit(if (res.isSuccess) "খরচ মুছে ফেলা হয়েছে" else "মোছা যায়নি")
        }
    }

    fun logSms(
        tenantId: String,
        tenantName: String,
        phone: String,
        type: SmsTemplateType,
        message: String
    ) {
        viewModelScope.launch {
            repository.logSms(
                SmsLog(
                    tenantId = tenantId,
                    tenantName = tenantName,
                    phone = phone,
                    smsType = type.name,
                    message = message,
                    sentDateTime = DateFormats.nowReadable()
                )
            )
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            securityPrefs.setPin(pin)
            _events.tryEmit("৪-ডিজিটের পিন লক চালু হয়েছে")
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            securityPrefs.disablePin()
            _events.tryEmit("অ্যাপ পিন লক বন্ধ করা হয়েছে")
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            securityPrefs.setBiometricEnabled(enabled)
            _events.tryEmit(if (enabled) "ফিঙ্গারপ্রিন্ট লক চালু হয়েছে" else "ফিঙ্গারপ্রিন্ট লক বন্ধ হয়েছে")
        }
    }

    fun buildBackupJson(data: HouseUiData): String =
        repository.exportBackupJson(
            profile = data.profile,
            units = data.units,
            tenants = data.tenants,
            bills = data.bills,
            payments = data.payments,
            expenses = data.expenses
        )

    fun restoreFromBackupJson(jsonString: String) {
        viewModelScope.launch {
            val res = repository.restoreBackupJson(jsonString)
            res.onSuccess { count ->
                _events.tryEmit("ব্যাকআপ থেকে $count টি তথ্য রিস্টোর হয়েছে")
            }.onFailure {
                _events.tryEmit("ব্যাকআপ ফাইল রিস্টোর করা যায়নি: ${it.localizedMessage}")
            }
        }
    }

    private companion object {
        const val TAG = "HouseViewModel"
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
