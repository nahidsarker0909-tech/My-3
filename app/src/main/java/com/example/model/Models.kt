package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccountRole(val labelBn: String) {
    OWNER("মালিক (Owner)"),
    MANAGER("ম্যানেজার (Manager)");

    companion object {
        fun fromRaw(raw: String?): AccountRole =
            entries.firstOrNull { it.name == raw } ?: OWNER
    }
}

enum class UnitStatus(val labelBn: String) {
    OCCUPIED("ভাড়া দেওয়া"),
    VACANT("খালি");

    companion object {
        fun fromRaw(raw: String?): UnitStatus =
            entries.firstOrNull { it.name == raw } ?: VACANT
    }
}

enum class TenantStatus(val labelBn: String) {
    ACTIVE("বর্তমান"),
    MOVED_OUT("ছেড়ে গেছে");

    companion object {
        fun fromRaw(raw: String?): TenantStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class BillCategory(val labelBn: String) {
    RENT("বাড়ি ভাড়া"),
    WATER("পানি বিল"),
    ELECTRICITY("বিদ্যুৎ বিল"),
    GAS("গ্যাস বিল"),
    INTERNET("ইন্টারনেট"),
    MAINTENANCE("মেইনটেন্যান্স"),
    CLEANING("ক্লিনিং"),
    PARKING("পার্কিং"),
    OTHER("অন্যান্য বিল");

    companion object {
        fun fromRaw(raw: String?): BillCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class BillStatus(val labelBn: String) {
    DUE("বকেয়া (Due)"),
    PARTIAL("আংশিক (Partial)"),
    PAID("পরিশোধিত (Paid)");

    companion object {
        fun fromRaw(raw: String?): BillStatus =
            entries.firstOrNull { it.name == raw } ?: DUE
    }
}

enum class PaymentCategory(val labelBn: String) {
    RENT("ভাড়া"),
    WATER("পানি"),
    ELECTRICITY("বিদ্যুৎ"),
    GAS("গ্যাস"),
    OTHER("অন্যান্য");

    companion object {
        fun fromRaw(raw: String?): PaymentCategory =
            entries.firstOrNull { it.name == raw } ?: RENT

        fun fromBillCategory(billCategory: BillCategory): PaymentCategory =
            when (billCategory) {
                BillCategory.RENT -> RENT
                BillCategory.WATER -> WATER
                BillCategory.ELECTRICITY -> ELECTRICITY
                BillCategory.GAS -> GAS
                else -> OTHER
            }
    }
}

enum class PaymentMethod(val labelBn: String) {
    CASH("নগদ (Cash)"),
    BANK("ব্যাংক (Bank)"),
    BKASH("বিকাশ (bKash)"),
    NAGAD("নগদ (Nagad)");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class ExpenseCategory(val labelBn: String) {
    MAINTENANCE("মেরামত ও মেইনটেন্যান্স"),
    UTILITY("কমন ইউটিলিটি"),
    CLEANING("পরিচ্ছন্নতা"),
    TAX("পৌরকর / ট্যাক্স"),
    OTHER("অন্যান্য খরচ");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class SmsTemplateType(val labelBn: String) {
    RENT_CONFIRMATION("পেমেন্ট কনফার্মেশন"),
    DUE_REMINDER("বকেয়া রিমাইন্ডার"),
    MONTHLY_RENT_REMINDER("মাসিক ভাড়ার রিমাইন্ডার"),
    BILL_REMINDER("পানি/বিদ্যুৎ বিল রিমাইন্ডার"),
    CUSTOM("কাস্টম SMS");

    companion object {
        fun fromRaw(raw: String?): SmsTemplateType =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

@Keep
@IgnoreExtraProperties
data class HouseProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val houseName: String = "Nahid Ar Bari",
    val ownerName: String = "",
    val accountRole: String = AccountRole.OWNER.name,
    val managerName: String = "",
    val managerPhone: String = "",
    val address: String = "",
    val defaultElectricRate: Double = 8.5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("houseName", houseName.ifBlank { "Nahid Ar Bari" }.take(80))
        put("accountRole", AccountRole.fromRaw(accountRole).name)
        put("defaultElectricRate", defaultElectricRate.coerceAtLeast(0.0))
        if (ownerName.isNotBlank()) put("ownerName", ownerName.take(80))
        if (managerName.isNotBlank()) put("managerName", managerName.take(80))
        if (managerPhone.isNotBlank()) put("managerPhone", managerPhone.take(30))
        if (address.isNotBlank()) put("address", address.take(200))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("houseName", houseName.ifBlank { "Nahid Ar Bari" }.take(80))
        put("accountRole", AccountRole.fromRaw(accountRole).name)
        put("defaultElectricRate", defaultElectricRate.coerceAtLeast(0.0))
        put("ownerName", ownerName.take(80))
        put("managerName", managerName.take(80))
        put("managerPhone", managerPhone.take(30))
        put("address", address.take(200))
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class PropertyUnit(
    @DocumentId val id: String = "",
    val unitNumber: String = "",
    val floor: String = "",
    val monthlyRent: Double = 0.0,
    val status: String = UnitStatus.VACANT.name,
    val defaultWaterBill: Double = 0.0,
    val defaultGasBill: Double = 0.0,
    val defaultInternetBill: Double = 0.0,
    val defaultMaintenanceBill: Double = 0.0,
    val defaultCleaningBill: Double = 0.0,
    val defaultParkingBill: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val unitStatusEnum: UnitStatus get() = UnitStatus.fromRaw(status)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("unitNumber", unitNumber.trim().take(30))
        if (floor.isNotBlank()) put("floor", floor.trim().take(30))
        put("monthlyRent", monthlyRent.coerceAtLeast(0.0))
        put("status", UnitStatus.fromRaw(status).name)
        put("defaultWaterBill", defaultWaterBill.coerceAtLeast(0.0))
        put("defaultGasBill", defaultGasBill.coerceAtLeast(0.0))
        put("defaultInternetBill", defaultInternetBill.coerceAtLeast(0.0))
        put("defaultMaintenanceBill", defaultMaintenanceBill.coerceAtLeast(0.0))
        put("defaultCleaningBill", defaultCleaningBill.coerceAtLeast(0.0))
        put("defaultParkingBill", defaultParkingBill.coerceAtLeast(0.0))
        if (notes.isNotBlank()) put("notes", notes.trim().take(300))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("unitNumber", unitNumber.trim().take(30))
        put("floor", floor.trim().take(30))
        put("monthlyRent", monthlyRent.coerceAtLeast(0.0))
        put("status", UnitStatus.fromRaw(status).name)
        put("defaultWaterBill", defaultWaterBill.coerceAtLeast(0.0))
        put("defaultGasBill", defaultGasBill.coerceAtLeast(0.0))
        put("defaultInternetBill", defaultInternetBill.coerceAtLeast(0.0))
        put("defaultMaintenanceBill", defaultMaintenanceBill.coerceAtLeast(0.0))
        put("defaultCleaningBill", defaultCleaningBill.coerceAtLeast(0.0))
        put("defaultParkingBill", defaultParkingBill.coerceAtLeast(0.0))
        put("notes", notes.trim().take(300))
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Tenant(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val unitId: String = "",
    val unitNumber: String = "",
    val monthlyRent: Double = 0.0,
    val advanceAmount: Double = 0.0,
    val moveInDate: String = "",
    val moveOutDate: String = "",
    val agreementExpiryDate: String = "",
    val nidNumber: String = "",
    val status: String = TenantStatus.ACTIVE.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tenantStatusEnum: TenantStatus get() = TenantStatus.fromRaw(status)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("name", name.trim().take(80))
        put("phone", phone.trim().take(25))
        put("unitId", unitId.trim().take(128))
        put("unitNumber", unitNumber.trim().take(30))
        put("monthlyRent", monthlyRent.coerceAtLeast(0.0))
        put("advanceAmount", advanceAmount.coerceAtLeast(0.0))
        put("moveInDate", moveInDate.trim().take(20))
        if (moveOutDate.isNotBlank()) put("moveOutDate", moveOutDate.trim().take(20))
        if (agreementExpiryDate.isNotBlank()) put("agreementExpiryDate", agreementExpiryDate.trim().take(20))
        if (nidNumber.isNotBlank()) put("nidNumber", nidNumber.trim().take(40))
        put("status", TenantStatus.fromRaw(status).name)
        if (notes.isNotBlank()) put("notes", notes.trim().take(300))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("name", name.trim().take(80))
        put("phone", phone.trim().take(25))
        put("unitId", unitId.trim().take(128))
        put("unitNumber", unitNumber.trim().take(30))
        put("monthlyRent", monthlyRent.coerceAtLeast(0.0))
        put("advanceAmount", advanceAmount.coerceAtLeast(0.0))
        put("moveInDate", moveInDate.trim().take(20))
        put("moveOutDate", moveOutDate.trim().take(20))
        put("agreementExpiryDate", agreementExpiryDate.trim().take(20))
        put("nidNumber", nidNumber.trim().take(40))
        put("status", TenantStatus.fromRaw(status).name)
        put("notes", notes.trim().take(300))
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class MonthlyBill(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val tenantPhone: String = "",
    val unitId: String = "",
    val unitNumber: String = "",
    val billingMonth: String = "",
    val billCategory: String = BillCategory.RENT.name,
    val amount: Double = 0.0,
    val previousDue: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueDate: String = "",
    val status: String = BillStatus.DUE.name,
    val prevMeterReading: Double = 0.0,
    val currMeterReading: Double = 0.0,
    val unitRate: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: BillCategory get() = BillCategory.fromRaw(billCategory)
    val statusEnum: BillStatus get() = BillStatus.fromRaw(status)
    val totalPayable: Double get() = (amount + previousDue).coerceAtLeast(0.0)
    val remainingDue: Double get() = (totalPayable - paidAmount).coerceAtLeast(0.0)
    val consumedUnits: Double get() = (currMeterReading - prevMeterReading).coerceAtLeast(0.0)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("tenantId", tenantId.trim().take(128))
        put("tenantName", tenantName.trim().take(80))
        if (tenantPhone.isNotBlank()) put("tenantPhone", tenantPhone.trim().take(25))
        put("unitId", unitId.trim().take(128))
        put("unitNumber", unitNumber.trim().take(30))
        put("billingMonth", billingMonth.trim().take(7))
        put("billCategory", BillCategory.fromRaw(billCategory).name)
        put("amount", amount.coerceAtLeast(0.0))
        put("previousDue", previousDue.coerceAtLeast(0.0))
        put("paidAmount", paidAmount.coerceAtLeast(0.0))
        put("dueDate", dueDate.trim().take(20))
        put("status", BillStatus.fromRaw(status).name)
        if (categoryEnum == BillCategory.ELECTRICITY) {
            put("prevMeterReading", prevMeterReading.coerceAtLeast(0.0))
            put("currMeterReading", currMeterReading.coerceAtLeast(0.0))
            put("unitRate", unitRate.coerceAtLeast(0.0))
        }
        if (notes.isNotBlank()) put("notes", notes.trim().take(300))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val receiptNumber: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val tenantPhone: String = "",
    val unitId: String = "",
    val unitNumber: String = "",
    val billId: String = "",
    val billingMonth: String = "",
    val category: String = PaymentCategory.RENT.name,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val amount: Double = 0.0,
    val paymentStatus: String = BillStatus.PAID.name,
    val transactionId: String = "",
    val paidDateTime: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: PaymentCategory get() = PaymentCategory.fromRaw(category)
    val methodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val statusEnum: BillStatus get() = BillStatus.fromRaw(paymentStatus)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("receiptNumber", receiptNumber.trim().take(40))
        put("tenantId", tenantId.trim().take(128))
        put("tenantName", tenantName.trim().take(80))
        if (tenantPhone.isNotBlank()) put("tenantPhone", tenantPhone.trim().take(25))
        put("unitId", unitId.trim().take(128))
        put("unitNumber", unitNumber.trim().take(30))
        if (billId.isNotBlank()) put("billId", billId.trim().take(128))
        put("billingMonth", billingMonth.trim().take(7))
        put("category", PaymentCategory.fromRaw(category).name)
        put("paymentMethod", PaymentMethod.fromRaw(paymentMethod).name)
        put("amount", amount.coerceAtLeast(1.0))
        put("paymentStatus", BillStatus.fromRaw(paymentStatus).name)
        if (transactionId.isNotBlank()) put("transactionId", transactionId.trim().take(80))
        put("paidDateTime", paidDateTime.trim().take(30))
        if (notes.isNotBlank()) put("notes", notes.trim().take(300))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class PropertyExpense(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.MAINTENANCE.name,
    val billingMonth: String = "",
    val amount: Double = 0.0,
    val expenseDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ExpenseCategory get() = ExpenseCategory.fromRaw(category)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("title", title.trim().take(80))
        put("category", ExpenseCategory.fromRaw(category).name)
        put("billingMonth", billingMonth.trim().take(7))
        put("amount", amount.coerceAtLeast(1.0))
        put("expenseDate", expenseDate.trim().take(20))
        if (notes.isNotBlank()) put("notes", notes.trim().take(300))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class SmsLog(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val phone: String = "",
    val smsType: String = SmsTemplateType.CUSTOM.name,
    val message: String = "",
    val sentDateTime: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val templateTypeEnum: SmsTemplateType get() = SmsTemplateType.fromRaw(smsType)

    fun toCreateMap(): Map<String, Any> = buildMap {
        if (tenantId.isNotBlank()) put("tenantId", tenantId.trim().take(128))
        put("tenantName", tenantName.trim().take(80))
        put("phone", phone.trim().take(25))
        put("smsType", SmsTemplateType.fromRaw(smsType).name)
        put("message", message.trim().take(500))
        put("sentDateTime", sentDateTime.trim().take(30))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}
