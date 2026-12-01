package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AccountRole
import com.example.model.BillCategory
import com.example.model.BillStatus
import com.example.model.ExpenseCategory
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class HouseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী Google দিয়ে সাইন-ইন করা নেই।")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> safeCollectionFlow(
        uid: String,
        collectionName: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val signedUid = requireUserId()
        check(signedUid == uid) { "Signed-in user mismatch" }
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeHouseProfile(uid: String): Flow<HouseProfile?> = flow {
        val signedUid = requireUserId()
        check(signedUid == uid)
        val docRef = userDoc(uid)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            HouseProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeUnits(uid: String): Flow<List<PropertyUnit>> =
        safeCollectionFlow(uid, "units", PropertyUnit::class.java)

    fun observeTenants(uid: String): Flow<List<Tenant>> =
        safeCollectionFlow(uid, "tenants", Tenant::class.java)

    fun observeBills(uid: String): Flow<List<MonthlyBill>> =
        safeCollectionFlow(uid, "bills", MonthlyBill::class.java)

    fun observePayments(uid: String): Flow<List<PaymentRecord>> =
        safeCollectionFlow(uid, "payments", PaymentRecord::class.java)

    fun observeExpenses(uid: String): Flow<List<PropertyExpense>> =
        safeCollectionFlow(uid, "expenses", PropertyExpense::class.java)

    fun observeSmsLogs(uid: String): Flow<List<SmsLog>> =
        safeCollectionFlow(uid, "smsLogs", SmsLog::class.java)

    suspend fun ensureHouseProfile(defaultOwnerName: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val profile = HouseProfile(
                    userId = uid,
                    houseName = "Nahid Ar Bari",
                    ownerName = defaultOwnerName.take(80),
                    accountRole = AccountRole.OWNER.name,
                    defaultElectricRate = 8.5
                )
                ref.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveHouseProfile(profile: HouseProfile): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(profile.toUpdateMap()).await()
            } else {
                ref.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveUnit(unit: PropertyUnit): Result<String> {
        var path = "users/units"
        return try {
            val uid = requireUserId()
            require(unit.unitNumber.isNotBlank()) { "ইউনিট নম্বর দিন" }
            val col = userDoc(uid).collection("units")
            val ref = if (unit.id.isBlank()) col.document() else col.document(unit.id)
            path = ref.path
            if (unit.id.isBlank()) {
                ref.set(unit.toCreateMap()).await()
            } else {
                ref.update(unit.toUpdateMap()).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUnit(unitId: String): Result<Unit> {
        var path = "users/units/$unitId"
        return try {
            val uid = requireUserId()
            require(unitId.isNotBlank())
            val ref = userDoc(uid).collection("units").document(unitId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTenant(tenant: Tenant, previousUnitId: String? = null): Result<String> {
        var path = "users/tenants"
        return try {
            val uid = requireUserId()
            require(tenant.name.isNotBlank()) { "ভাড়াটিয়ার নাম দিন" }
            require(tenant.phone.isNotBlank()) { "মোবাইল নম্বর দিন" }
            require(tenant.unitId.isNotBlank()) { "ইউনিট নির্বাচন করুন" }

            val col = userDoc(uid).collection("tenants")
            val ref = if (tenant.id.isBlank()) col.document() else col.document(tenant.id)
            path = ref.path

            val batch = db.batch()
            if (tenant.id.isBlank()) {
                batch.set(ref, tenant.toCreateMap())
            } else {
                batch.update(ref, tenant.toUpdateMap())
            }

            // Keep unit occupancy in sync
            if (!previousUnitId.isNullOrBlank() && previousUnitId != tenant.unitId) {
                val oldUnitRef = userDoc(uid).collection("units").document(previousUnitId)
                batch.update(
                    oldUnitRef,
                    mapOf(
                        "status" to UnitStatus.VACANT.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val newUnitStatus = if (tenant.tenantStatusEnum == TenantStatus.ACTIVE) {
                UnitStatus.OCCUPIED.name
            } else {
                UnitStatus.VACANT.name
            }
            val unitRef = userDoc(uid).collection("units").document(tenant.unitId)
            batch.update(
                unitRef,
                mapOf(
                    "status" to newUnitStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun moveOutTenant(tenant: Tenant, moveOutDate: String): Result<Unit> {
        var path = "users/tenants/${tenant.id}"
        return try {
            val uid = requireUserId()
            require(tenant.id.isNotBlank())
            val batch = db.batch()
            val tenantRef = userDoc(uid).collection("tenants").document(tenant.id)
            path = tenantRef.path
            batch.update(
                tenantRef,
                mapOf(
                    "status" to TenantStatus.MOVED_OUT.name,
                    "moveOutDate" to moveOutDate.ifBlank { DateFormats.todayIso() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (tenant.unitId.isNotBlank()) {
                val unitRef = userDoc(uid).collection("units").document(tenant.unitId)
                batch.update(
                    unitRef,
                    mapOf(
                        "status" to UnitStatus.VACANT.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTenant(tenant: Tenant): Result<Unit> {
        var path = "users/tenants/${tenant.id}"
        return try {
            val uid = requireUserId()
            require(tenant.id.isNotBlank())
            val batch = db.batch()
            val tenantRef = userDoc(uid).collection("tenants").document(tenant.id)
            path = tenantRef.path
            batch.delete(tenantRef)
            if (tenant.unitId.isNotBlank() && tenant.tenantStatusEnum == TenantStatus.ACTIVE) {
                val unitRef = userDoc(uid).collection("units").document(tenant.unitId)
                batch.update(
                    unitRef,
                    mapOf(
                        "status" to UnitStatus.VACANT.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBill(bill: MonthlyBill): Result<String> {
        var path = "users/bills"
        return try {
            val uid = requireUserId()
            require(bill.tenantId.isNotBlank()) { "ভাড়াটিয়া নির্বাচন করুন" }
            require(bill.billingMonth.length == 7) { "সঠিক মাস দিন (YYYY-MM)" }
            val col = userDoc(uid).collection("bills")
            val ref = if (bill.id.isBlank()) col.document() else col.document(bill.id)
            path = ref.path
            val totalPayable = (bill.amount + bill.previousDue).coerceAtLeast(0.0)
            val computedStatus = when {
                totalPayable > 0.0 && bill.paidAmount >= totalPayable -> BillStatus.PAID.name
                bill.paidAmount > 0.0 -> BillStatus.PARTIAL.name
                else -> BillStatus.DUE.name
            }
            val normalized = bill.copy(status = computedStatus)
            if (bill.id.isBlank()) {
                ref.set(normalized.toCreateMap()).await()
            } else {
                val updateMap = buildMap<String, Any> {
                    put("tenantId", normalized.tenantId)
                    put("tenantName", normalized.tenantName)
                    put("tenantPhone", normalized.tenantPhone)
                    put("unitId", normalized.unitId)
                    put("unitNumber", normalized.unitNumber)
                    put("billingMonth", normalized.billingMonth)
                    put("billCategory", normalized.billCategory)
                    put("amount", normalized.amount.coerceAtLeast(0.0))
                    put("previousDue", normalized.previousDue.coerceAtLeast(0.0))
                    put("paidAmount", normalized.paidAmount.coerceAtLeast(0.0))
                    put("dueDate", normalized.dueDate)
                    put("status", computedStatus)
                    if (normalized.categoryEnum == BillCategory.ELECTRICITY) {
                        put("prevMeterReading", normalized.prevMeterReading.coerceAtLeast(0.0))
                        put("currMeterReading", normalized.currMeterReading.coerceAtLeast(0.0))
                        put("unitRate", normalized.unitRate.coerceAtLeast(0.0))
                    }
                    put("notes", normalized.notes)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(updateMap).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun generateMonthlyBills(
        billingMonth: String,
        units: List<PropertyUnit>,
        tenants: List<Tenant>,
        existingBills: List<MonthlyBill>
    ): Result<Int> {
        var path = "users/bills"
        return try {
            val uid = requireUserId()
            val activeTenants = tenants.filter { it.tenantStatusEnum == TenantStatus.ACTIVE }
            if (activeTenants.isEmpty()) return Result.success(0)

            val prevMonth = DateFormats.shiftYearMonth(billingMonth, -1)
            val dueDate = DateFormats.defaultDueDate(billingMonth)
            val batch = db.batch()
            var createdCount = 0

            activeTenants.forEach { tenant ->
                val unit = units.firstOrNull { it.id == tenant.unitId }
                val candidates = buildList {
                    if (tenant.monthlyRent > 0) add(BillCategory.RENT to tenant.monthlyRent)
                    if (unit != null) {
                        if (unit.defaultWaterBill > 0) add(BillCategory.WATER to unit.defaultWaterBill)
                        if (unit.defaultGasBill > 0) add(BillCategory.GAS to unit.defaultGasBill)
                        if (unit.defaultInternetBill > 0) add(BillCategory.INTERNET to unit.defaultInternetBill)
                        if (unit.defaultMaintenanceBill > 0) add(BillCategory.MAINTENANCE to unit.defaultMaintenanceBill)
                        if (unit.defaultCleaningBill > 0) add(BillCategory.CLEANING to unit.defaultCleaningBill)
                        if (unit.defaultParkingBill > 0) add(BillCategory.PARKING to unit.defaultParkingBill)
                    }
                }
                candidates.forEach { (category, charge) ->
                    val exists = existingBills.any {
                        it.tenantId == tenant.id &&
                            it.billingMonth == billingMonth &&
                            it.categoryEnum == category
                    }
                    if (!exists) {
                        val carriedDue = existingBills
                            .filter {
                                it.tenantId == tenant.id &&
                                    it.billingMonth == prevMonth &&
                                    it.categoryEnum == category
                            }
                            .sumOf { it.remainingDue }

                        val bill = MonthlyBill(
                            tenantId = tenant.id,
                            tenantName = tenant.name,
                            tenantPhone = tenant.phone,
                            unitId = tenant.unitId,
                            unitNumber = tenant.unitNumber,
                            billingMonth = billingMonth,
                            billCategory = category.name,
                            amount = charge,
                            previousDue = carriedDue,
                            paidAmount = 0.0,
                            dueDate = dueDate,
                            status = BillStatus.DUE.name
                        )
                        val ref = userDoc(uid).collection("bills").document()
                        path = ref.path
                        batch.set(ref, bill.toCreateMap())
                        createdCount++
                    }
                }
            }
            if (createdCount > 0) {
                batch.commit().await()
            }
            Result.success(createdCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBill(billId: String): Result<Unit> {
        var path = "users/bills/$billId"
        return try {
            val uid = requireUserId()
            require(billId.isNotBlank())
            val ref = userDoc(uid).collection("bills").document(billId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPayment(
        payment: PaymentRecord,
        linkedBill: MonthlyBill?
    ): Result<PaymentRecord> {
        var path = "users/payments"
        return try {
            val uid = requireUserId()
            require(payment.tenantId.isNotBlank()) { "ভাড়াটিয়া নির্বাচন করুন" }
            require(payment.amount > 0.0) { "টাকার পরিমাণ ০-এর বেশি হতে হবে" }

            val payRef = userDoc(uid).collection("payments").document()
            path = payRef.path
            val batch = db.batch()
            batch.set(payRef, payment.toCreateMap())

            if (linkedBill != null && linkedBill.id.isNotBlank()) {
                val newPaid = (linkedBill.paidAmount + payment.amount).coerceAtLeast(0.0)
                val newStatus = when {
                    newPaid >= linkedBill.totalPayable -> BillStatus.PAID.name
                    newPaid > 0.0 -> BillStatus.PARTIAL.name
                    else -> BillStatus.DUE.name
                }
                val billRef = userDoc(uid).collection("bills").document(linkedBill.id)
                batch.update(
                    billRef,
                    mapOf(
                        "paidAmount" to newPaid,
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(payment.copy(id = payRef.id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePayment(paymentId: String): Result<Unit> {
        var path = "users/payments/$paymentId"
        return try {
            val uid = requireUserId()
            require(paymentId.isNotBlank())
            val ref = userDoc(uid).collection("payments").document(paymentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addExpense(expense: PropertyExpense): Result<String> {
        var path = "users/expenses"
        return try {
            val uid = requireUserId()
            require(expense.title.isNotBlank()) { "খরচের বিবরণ দিন" }
            require(expense.amount > 0.0) { "খরচের পরিমাণ দিন" }
            val ref = userDoc(uid).collection("expenses").document()
            path = ref.path
            ref.set(expense.toCreateMap()).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var path = "users/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            require(expenseId.isNotBlank())
            val ref = userDoc(uid).collection("expenses").document(expenseId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun logSms(smsLog: SmsLog): Result<Unit> {
        var path = "users/smsLogs"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("smsLogs").document()
            path = ref.path
            ref.set(smsLog.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun exportBackupJson(
        profile: HouseProfile?,
        units: List<PropertyUnit>,
        tenants: List<Tenant>,
        bills: List<MonthlyBill>,
        payments: List<PaymentRecord>,
        expenses: List<PropertyExpense>
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", DateFormats.nowReadable())

        if (profile != null) {
            root.put("profile", JSONObject().apply {
                put("houseName", profile.houseName)
                put("ownerName", profile.ownerName)
                put("accountRole", profile.accountRole)
                put("managerName", profile.managerName)
                put("managerPhone", profile.managerPhone)
                put("address", profile.address)
                put("defaultElectricRate", profile.defaultElectricRate)
            })
        }

        root.put("units", JSONArray().apply {
            units.forEach { u ->
                put(JSONObject().apply {
                    put("id", u.id)
                    put("unitNumber", u.unitNumber)
                    put("floor", u.floor)
                    put("monthlyRent", u.monthlyRent)
                    put("status", u.status)
                    put("defaultWaterBill", u.defaultWaterBill)
                    put("defaultGasBill", u.defaultGasBill)
                    put("defaultInternetBill", u.defaultInternetBill)
                    put("defaultMaintenanceBill", u.defaultMaintenanceBill)
                    put("defaultCleaningBill", u.defaultCleaningBill)
                    put("defaultParkingBill", u.defaultParkingBill)
                    put("notes", u.notes)
                })
            }
        })

        root.put("tenants", JSONArray().apply {
            tenants.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("phone", t.phone)
                    put("unitId", t.unitId)
                    put("unitNumber", t.unitNumber)
                    put("monthlyRent", t.monthlyRent)
                    put("advanceAmount", t.advanceAmount)
                    put("moveInDate", t.moveInDate)
                    put("moveOutDate", t.moveOutDate)
                    put("agreementExpiryDate", t.agreementExpiryDate)
                    put("nidNumber", t.nidNumber)
                    put("status", t.status)
                    put("notes", t.notes)
                })
            }
        })

        root.put("bills", JSONArray().apply {
            bills.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("tenantId", b.tenantId)
                    put("tenantName", b.tenantName)
                    put("tenantPhone", b.tenantPhone)
                    put("unitId", b.unitId)
                    put("unitNumber", b.unitNumber)
                    put("billingMonth", b.billingMonth)
                    put("billCategory", b.billCategory)
                    put("amount", b.amount)
                    put("previousDue", b.previousDue)
                    put("paidAmount", b.paidAmount)
                    put("dueDate", b.dueDate)
                    put("status", b.status)
                    put("prevMeterReading", b.prevMeterReading)
                    put("currMeterReading", b.currMeterReading)
                    put("unitRate", b.unitRate)
                    put("notes", b.notes)
                })
            }
        })

        root.put("payments", JSONArray().apply {
            payments.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("receiptNumber", p.receiptNumber)
                    put("tenantId", p.tenantId)
                    put("tenantName", p.tenantName)
                    put("tenantPhone", p.tenantPhone)
                    put("unitId", p.unitId)
                    put("unitNumber", p.unitNumber)
                    put("billId", p.billId)
                    put("billingMonth", p.billingMonth)
                    put("category", p.category)
                    put("paymentMethod", p.paymentMethod)
                    put("amount", p.amount)
                    put("paymentStatus", p.paymentStatus)
                    put("transactionId", p.transactionId)
                    put("paidDateTime", p.paidDateTime)
                    put("notes", p.notes)
                })
            }
        })

        root.put("expenses", JSONArray().apply {
            expenses.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("category", e.category)
                    put("billingMonth", e.billingMonth)
                    put("amount", e.amount)
                    put("expenseDate", e.expenseDate)
                    put("notes", e.notes)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun restoreBackupJson(jsonString: String): Result<Int> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val root = JSONObject(jsonString)
            var restoredCount = 0

            val writes = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

            root.optJSONObject("profile")?.let { p ->
                val profile = HouseProfile(
                    userId = uid,
                    houseName = p.optString("houseName", "Nahid Ar Bari"),
                    ownerName = p.optString("ownerName", ""),
                    accountRole = AccountRole.fromRaw(p.optString("accountRole", "OWNER")).name,
                    managerName = p.optString("managerName", ""),
                    managerPhone = p.optString("managerPhone", ""),
                    address = p.optString("address", ""),
                    defaultElectricRate = p.optDouble("defaultElectricRate", 8.5)
                )
                val existingProfile = userDoc(uid).get().await()
                if (existingProfile.exists()) {
                    userDoc(uid).update(profile.toUpdateMap()).await()
                } else {
                    userDoc(uid).set(profile.toCreateMap(uid)).await()
                }
                restoredCount++
            }

            fun safeDocId(raw: String): String =
                raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(120)
                    .ifBlank { db.collection("tmp").document().id }

            root.optJSONArray("units")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val docId = safeDocId(o.optString("id"))
                    val unit = PropertyUnit(
                        unitNumber = o.optString("unitNumber"),
                        floor = o.optString("floor"),
                        monthlyRent = o.optDouble("monthlyRent", 0.0),
                        status = UnitStatus.fromRaw(o.optString("status")).name,
                        defaultWaterBill = o.optDouble("defaultWaterBill", 0.0),
                        defaultGasBill = o.optDouble("defaultGasBill", 0.0),
                        defaultInternetBill = o.optDouble("defaultInternetBill", 0.0),
                        defaultMaintenanceBill = o.optDouble("defaultMaintenanceBill", 0.0),
                        defaultCleaningBill = o.optDouble("defaultCleaningBill", 0.0),
                        defaultParkingBill = o.optDouble("defaultParkingBill", 0.0),
                        notes = o.optString("notes")
                    )
                    if (unit.unitNumber.isNotBlank()) {
                        writes.add(userDoc(uid).collection("units").document(docId) to unit.toCreateMap())
                    }
                }
            }

            root.optJSONArray("tenants")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val docId = safeDocId(o.optString("id"))
                    val tenant = Tenant(
                        name = o.optString("name"),
                        phone = o.optString("phone"),
                        unitId = safeDocId(o.optString("unitId")),
                        unitNumber = o.optString("unitNumber"),
                        monthlyRent = o.optDouble("monthlyRent", 0.0),
                        advanceAmount = o.optDouble("advanceAmount", 0.0),
                        moveInDate = o.optString("moveInDate", DateFormats.todayIso()),
                        moveOutDate = o.optString("moveOutDate"),
                        agreementExpiryDate = o.optString("agreementExpiryDate"),
                        nidNumber = o.optString("nidNumber"),
                        status = TenantStatus.fromRaw(o.optString("status")).name,
                        notes = o.optString("notes")
                    )
                    if (tenant.name.isNotBlank() && tenant.phone.isNotBlank()) {
                        writes.add(userDoc(uid).collection("tenants").document(docId) to tenant.toCreateMap())
                    }
                }
            }

            root.optJSONArray("bills")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val docId = safeDocId(o.optString("id"))
                    val bill = MonthlyBill(
                        tenantId = safeDocId(o.optString("tenantId")),
                        tenantName = o.optString("tenantName"),
                        tenantPhone = o.optString("tenantPhone"),
                        unitId = safeDocId(o.optString("unitId")),
                        unitNumber = o.optString("unitNumber"),
                        billingMonth = o.optString("billingMonth", DateFormats.currentYearMonth()),
                        billCategory = BillCategory.fromRaw(o.optString("billCategory")).name,
                        amount = o.optDouble("amount", 0.0),
                        previousDue = o.optDouble("previousDue", 0.0),
                        paidAmount = o.optDouble("paidAmount", 0.0),
                        dueDate = o.optString("dueDate", DateFormats.todayIso()),
                        status = BillStatus.fromRaw(o.optString("status")).name,
                        prevMeterReading = o.optDouble("prevMeterReading", 0.0),
                        currMeterReading = o.optDouble("currMeterReading", 0.0),
                        unitRate = o.optDouble("unitRate", 0.0),
                        notes = o.optString("notes")
                    )
                    if (bill.tenantName.isNotBlank()) {
                        writes.add(userDoc(uid).collection("bills").document(docId) to bill.toCreateMap())
                    }
                }
            }

            root.optJSONArray("payments")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val docId = safeDocId(o.optString("id"))
                    val pay = PaymentRecord(
                        receiptNumber = o.optString("receiptNumber", "NAB-RESTORE-${i + 1}"),
                        tenantId = safeDocId(o.optString("tenantId")),
                        tenantName = o.optString("tenantName"),
                        tenantPhone = o.optString("tenantPhone"),
                        unitId = safeDocId(o.optString("unitId")),
                        unitNumber = o.optString("unitNumber"),
                        billId = o.optString("billId"),
                        billingMonth = o.optString("billingMonth", DateFormats.currentYearMonth()),
                        category = PaymentCategory.fromRaw(o.optString("category")).name,
                        paymentMethod = PaymentMethod.fromRaw(o.optString("paymentMethod")).name,
                        amount = o.optDouble("amount", 1.0).coerceAtLeast(1.0),
                        paymentStatus = BillStatus.fromRaw(o.optString("paymentStatus")).name,
                        transactionId = o.optString("transactionId"),
                        paidDateTime = o.optString("paidDateTime", DateFormats.nowReadable()),
                        notes = o.optString("notes")
                    )
                    if (pay.tenantName.isNotBlank()) {
                        writes.add(userDoc(uid).collection("payments").document(docId) to pay.toCreateMap())
                    }
                }
            }

            root.optJSONArray("expenses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val docId = safeDocId(o.optString("id"))
                    val exp = PropertyExpense(
                        title = o.optString("title"),
                        category = ExpenseCategory.fromRaw(o.optString("category")).name,
                        billingMonth = o.optString("billingMonth", DateFormats.currentYearMonth()),
                        amount = o.optDouble("amount", 1.0).coerceAtLeast(1.0),
                        expenseDate = o.optString("expenseDate", DateFormats.todayIso()),
                        notes = o.optString("notes")
                    )
                    if (exp.title.isNotBlank()) {
                        writes.add(userDoc(uid).collection("expenses").document(docId) to exp.toCreateMap())
                    }
                }
            }

            writes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, map) ->
                    path = ref.path
                    batch.set(ref, map)
                    restoredCount++
                }
                batch.commit().await()
            }
            Result.success(restoredCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
