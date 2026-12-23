package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

data class CloudSyncStatus(
    val hasPendingWrites: Boolean = false,
    val isFromCache: Boolean = false,
)

class DaftarRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeCollection(
        uid: String,
        subcollection: String,
    ): Flow<List<T>> {
        val path = "users/$uid/$subcollection"
        return userDoc(uid).collection(subcollection)
            .snapshots()
            .map { snap -> snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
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
    }

    fun observeLedger(expectedUid: String): Flow<DaftarLedger> = flow {
        val uid = requireUserId()
        check(uid == expectedUid) { "Session changed; refusing cross-user read." }

        val settingsFlow = observeCollection<ShopSettings>(uid, "settings")
            .map { it.firstOrNull { s -> s.id == "shop" } ?: it.firstOrNull() ?: ShopSettings(userId = uid) }
        val accountsFlow = userDoc(uid).collection("accounts")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(Account::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(isDefault = doc.getBoolean("isDefault") == true)
                }.sortedWith(
                    compareBy<Account>(
                        { defaultAccountSortRank(it.id, it.name) },
                        { it.createdAt?.toDate()?.time ?: 0L },
                    ),
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val ex = firestoreError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, "users/$uid/accounts")
                }
                throw error
            }
        val productsFlow = observeCollection<Product>(uid, "products")
            .map { list -> list.sortedBy { it.name } }
        val customersFlow = observeCollection<Customer>(uid, "customers")
            .map { list -> list.sortedBy { it.name } }
        val suppliersFlow = observeCollection<Supplier>(uid, "suppliers")
            .map { list -> list.sortedBy { it.name } }
        val invoicesFlow = observeCollection<Invoice>(uid, "invoices")
            .map { list -> list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } }
        val purchasesFlow = observeCollection<Purchase>(uid, "purchases")
            .map { list -> list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } }
        val vouchersFlow = observeCollection<Voucher>(uid, "vouchers")
            .map { list -> list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } }
        val heldFlow = observeCollection<HeldCart>(uid, "held_carts")
            .map { list -> list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } }

        val firstGroup = combine(settingsFlow, accountsFlow, productsFlow, customersFlow, suppliersFlow) { s, a, p, c, sup ->
            DaftarLedger(settings = s, accounts = a, products = p, customers = c, suppliers = sup)
        }
        val secondGroup = combine(invoicesFlow, purchasesFlow, vouchersFlow, heldFlow) { inv, pur, vou, held ->
            arrayOf<Any>(inv, pur, vou, held)
        }

        @Suppress("UNCHECKED_CAST")
        val combined = combine(firstGroup, secondGroup) { base, tail ->
            base.copy(
                invoices = tail[0] as List<Invoice>,
                purchases = tail[1] as List<Purchase>,
                vouchers = tail[2] as List<Voucher>,
                heldCarts = tail[3] as List<HeldCart>,
            )
        }
        emitAll(combined)
    }

    fun observeAuditLog(expectedUid: String): Flow<List<AuditLogEntry>> = flow {
        val uid = requireUserId()
        check(uid == expectedUid) { "Session changed; refusing cross-user read." }
        observeCollection<AuditLogEntry>(uid, "audit_log")
            .map { list -> list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } }
            .collect { emit(it) }
    }

    fun observeCloudSyncStatus(expectedUid: String): Flow<CloudSyncStatus> = flow {
        val uid = requireUserId()
        check(uid == expectedUid) { "Session changed; refusing cross-user read." }
        userDoc(uid).collection("settings")
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap ->
                CloudSyncStatus(
                    hasPendingWrites = snap.metadata.hasPendingWrites(),
                    isFromCache = snap.metadata.isFromCache,
                )
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(CloudSyncStatus(hasPendingWrites = false, isFromCache = true))
            }
            .collect { emit(it) }
    }

    private fun appendAuditEntry(
        batch: com.google.firebase.firestore.WriteBatch,
        uid: String,
        action: String,
        entityType: String,
        entityId: String,
        entityNumber: String,
        partyName: String,
        amount: Double,
        paid: Double,
        summary: String,
        details: String,
    ) {
        val ref = userDoc(uid).collection("audit_log").document()
        batch.set(
            ref,
            mapOf(
                "userId" to uid,
                "action" to action,
                "entityType" to entityType,
                "entityId" to entityId.take(128),
                "entityNumber" to entityNumber.take(30),
                "partyName" to partyName.trim().take(100),
                "amount" to round2(amount.coerceAtLeast(0.0)),
                "paid" to round2(paid.coerceAtLeast(0.0)),
                "summary" to summary.trim().take(300).ifBlank { "حركة مالية" },
                "details" to details.trim().take(4000),
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        )
    }

    private fun formatLinesSummary(lines: List<LineItem>, currency: String): String = buildString {
        if (lines.isNotEmpty()) {
            appendLine("الأصناف:")
            lines.forEach { li ->
                val lineTotal = round2(li.qty * li.price)
                appendLine("• ${li.name} — ${fmtQty(li.qty)} ${li.unit} × ${fmtMoney(li.price)} = ${fmtMoney(lineTotal)} $currency")
            }
        }
    }.trim()

    private fun formatPaymentsSummary(payments: List<PaymentSplit>, currency: String): String {
        if (payments.isEmpty()) return "الدفع: آجل (غير مدفوع)"
        return "المدفوعات: " + payments.joinToString(" ، ") { p ->
            "${p.accountName.ifBlank { p.accountId }}: ${fmtMoney(p.amount)} $currency"
        }
    }

    private fun voucherKindLabel(kind: String): String = when (kind) {
        "receipt" -> "سند قبض"
        "payment" -> "سند صرف"
        "expense" -> "مصروف"
        "transfer" -> "تحويل بين حسابات"
        else -> "سند مالي"
    }

    private suspend fun <T> runWrite(
        op: OperationType,
        path: String,
        block: suspend (String) -> T,
    ): Result<T> = try {
        val uid = requireUserId()
        Result.success(block(uid))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    private data class DefaultAccountSpec(
        val id: String,
        val name: String,
        val type: String,
        val aliases: List<String>,
    )

    private val defaultAccounts = listOf(
        DefaultAccountSpec("a_jawwalpay", "جوال بي", "wallet", listOf("جوال", "jawwal")),
        DefaultAccountSpec("a_palpay", "بالي بي", "wallet", listOf("بالي بي", "بال بي", "palpay", "محفظتي")),
        DefaultAccountSpec("a_bop", "بنك فلسطين", "bank", listOf("بنك فلسطين", "فلسطين", "bop", "palestine")),
        DefaultAccountSpec("a_cash", "نقدي", "cash", listOf("نقد", "cash", "الصندوق الرئيسي", "صندوق")),
    )

    private fun defaultAccountSortRank(id: String, name: String): Int {
        val lowId = id.lowercase(Locale.US)
        val lowName = name.trim().lowercase(Locale.US)
        return when {
            lowId == "a_jawwalpay" -> 0
            lowId == "a_palpay" -> 1
            lowId == "a_bop" -> 2
            lowId == "a_cash" -> 3
            lowId == "a_jawwalpay_2" -> 4
            lowId == "a_palpay_2" -> 5
            lowId == "a_bop_2" -> 6
            lowId == "a_cash_2" -> 7
            lowName.contains("جوال") || lowName.contains("jawwal") -> 0
            lowName.contains("بالي بي") || lowName.contains("بال بي") || lowName.contains("palpay") || lowName.contains("محفظتي") -> 1
            lowName.contains("بنك فلسطين") || lowName.contains("فلسطين") || lowName.contains("bop") || lowName.contains("palestine") -> 2
            lowName == "نقدي" || lowName.contains("نقد") || lowName.contains("cash") || lowName.contains("صندوق") -> 3
            else -> 8
        }
    }

    suspend fun ensureInitialSetup(
        defaultShopName: String = "محلي",
        defaultOwnerName: String = "",
        defaultPhone: String = "",
        defaultEmail: String = "",
    ): Result<Unit> =
        runWrite(OperationType.WRITE, "users/bootstrap") { uid ->
            val settingsRef = userDoc(uid).collection("settings").document("shop")
            val settingsSnap = settingsRef.get().await()
            val accountsSnap = userDoc(uid).collection("accounts").get().await()
            val existingIds = accountsSnap.documents.map { it.id }.toSet()
            val existingNames = accountsSnap.documents.mapNotNull { it.getString("name")?.trim()?.lowercase(Locale.US) }
            val batch = db.batch()
            var needsCommit = false
            val cleanShop = defaultShopName.trim().take(80)
            val cleanOwner = defaultOwnerName.trim().take(80)
            val cleanPhone = defaultPhone.trim().take(30)
            val cleanEmail = defaultEmail.trim().take(160)
            if (!settingsSnap.exists()) {
                batch.set(
                    settingsRef,
                    mapOf(
                        "userId" to uid,
                        "shopName" to cleanShop.ifBlank { "محلي" },
                        "ownerName" to cleanOwner,
                        "phone" to cleanPhone,
                        "email" to cleanEmail,
                        "currency" to "₪",
                        "countryCode" to "972",
                        "allowNegativeStock" to true,
                        "seededDemo" to false,
                        "nextSaleNo" to 1L,
                        "nextReturnNo" to 1L,
                        "nextPurchaseNo" to 1L,
                        "nextVoucherNo" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                needsCommit = true
            } else {
                val updates = mutableMapOf<String, Any>()
                val curShop = settingsSnap.getString("shopName").orEmpty().trim()
                val curOwner = settingsSnap.getString("ownerName").orEmpty().trim()
                val curPhone = settingsSnap.getString("phone").orEmpty().trim()
                val curEmail = settingsSnap.getString("email").orEmpty().trim()
                if (cleanShop.isNotBlank() && cleanShop != "محلي" && (curShop.isBlank() || curShop == "محلي")) {
                    updates["shopName"] = cleanShop
                }
                if (cleanOwner.isNotBlank() && curOwner.isBlank()) {
                    updates["ownerName"] = cleanOwner
                }
                if (cleanPhone.isNotBlank() && curPhone.isBlank()) {
                    updates["phone"] = cleanPhone
                }
                if (cleanEmail.isNotBlank() && curEmail.isBlank()) {
                    updates["email"] = cleanEmail
                }
                if (updates.isNotEmpty()) {
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    batch.update(settingsRef, updates)
                    needsCommit = true
                }
            }
            val cashDoc = accountsSnap.documents.firstOrNull { it.id == "a_cash" }
            if (cashDoc != null && cashDoc.getString("name")?.trim() == "الصندوق الرئيسي") {
                batch.update(
                    cashDoc.reference,
                    mapOf(
                        "name" to "نقدي",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                needsCommit = true
            }
            val palpayDoc = accountsSnap.documents.firstOrNull { it.id == "a_palpay" }
            if (palpayDoc != null && palpayDoc.getString("name")?.trim() == "بال بي") {
                batch.update(
                    palpayDoc.reference,
                    mapOf(
                        "name" to "بالي بي",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                needsCommit = true
            }
            val hasAnyDefault = accountsSnap.documents.any { it.getBoolean("isDefault") == true }
            if (!hasAnyDefault) {
                val jawwalDoc = accountsSnap.documents.firstOrNull { it.id == "a_jawwalpay" }
                if (jawwalDoc != null) {
                    batch.update(
                        jawwalDoc.reference,
                        mapOf(
                            "isDefault" to true,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    needsCommit = true
                }
            }
            for ((idx, spec) in defaultAccounts.withIndex()) {
                val existsById = spec.id in existingIds
                val existsByAlias = existingNames.any { n -> spec.aliases.any { a -> n.contains(a) } }
                if (!existsById && !existsByAlias) {
                    batch.set(
                        userDoc(uid).collection("accounts").document(spec.id),
                        mapOf(
                            "userId" to uid,
                            "name" to spec.name,
                            "type" to spec.type,
                            "openingBalance" to 0.0,
                            "isDefault" to (spec.id == "a_jawwalpay"),
                            "checkoutEnabled" to false,
                            "note" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    needsCommit = true
                }
            }
            if (needsCommit) batch.commit().await()
        }

    suspend fun saveRegistrationProfile(
        shopName: String,
        ownerName: String,
        phone: String,
        email: String,
    ): Result<Unit> = runWrite(OperationType.UPDATE, "settings/shop") { uid ->
        val ref = userDoc(uid).collection("settings").document("shop")
        val snap = ref.get().await()
        val cleanShop = shopName.trim().take(80).ifBlank { "محلي" }
        val cleanOwner = ownerName.trim().take(80)
        val cleanPhone = phone.trim().take(30)
        val cleanEmail = email.trim().take(160)
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "shopName" to cleanShop,
                    "ownerName" to cleanOwner,
                    "phone" to cleanPhone,
                    "email" to cleanEmail,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "shopName" to cleanShop,
                    "ownerName" to cleanOwner,
                    "phone" to cleanPhone,
                    "email" to cleanEmail,
                    "currency" to "₪",
                    "countryCode" to "972",
                    "allowNegativeStock" to true,
                    "seededDemo" to false,
                    "nextSaleNo" to 1L,
                    "nextReturnNo" to 1L,
                    "nextPurchaseNo" to 1L,
                    "nextVoucherNo" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
    }

    suspend fun updateSettings(
        shopName: String,
        ownerName: String,
        phone: String,
        email: String,
        currency: String,
        countryCode: String,
        allowNegativeStock: Boolean,
    ): Result<Unit> = runWrite(OperationType.UPDATE, "settings/shop") { uid ->
        val ref = userDoc(uid).collection("settings").document("shop")
        ref.update(
            mapOf(
                "shopName" to shopName.trim().take(80).ifBlank { "محلي" },
                "ownerName" to ownerName.trim().take(80),
                "phone" to phone.trim().take(30),
                "email" to email.trim().take(160),
                "currency" to currency.trim().take(10).ifBlank { "₪" },
                "countryCode" to countryCode.filter { it.isDigit() }.take(8),
                "allowNegativeStock" to allowNegativeStock,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    suspend fun updateOwnerPassword(
        enabled: Boolean,
        passwordHash: String,
    ): Result<Unit> = runWrite(OperationType.UPDATE, "settings/shop") { uid ->
        val ref = userDoc(uid).collection("settings").document("shop")
        ref.update(
            mapOf(
                "ownerPasswordEnabled" to enabled,
                "ownerPasswordHash" to passwordHash.take(64),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    // ---------- Accounts ----------
    suspend fun saveAccount(
        id: String?,
        name: String,
        type: String,
        openingBalance: Double,
        isDefault: Boolean,
        note: String,
    ): Result<Unit> = runWrite(OperationType.UPDATE, "accounts") { uid ->
        require(!id.isNullOrBlank()) { "الحساب غير موجود" }
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "أدخل اسم الحساب" }
        val cleanType = if (type in listOf("cash", "bank", "wallet")) type else "cash"
        val batch = db.batch()
        val baseRef = userDoc(uid).collection("accounts")
        if (isDefault) {
            val allAccs = baseRef.get().await()
            for (doc in allAccs.documents) {
                if (doc.id != id && doc.getBoolean("isDefault") == true) {
                    batch.update(doc.reference, mapOf("isDefault" to false, "updatedAt" to FieldValue.serverTimestamp()))
                }
            }
        }
        batch.update(
            baseRef.document(id),
            mapOf(
                "name" to cleanName,
                "type" to cleanType,
                "openingBalance" to round2(openingBalance),
                "isDefault" to isDefault,
                "note" to note.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.commit().await()
    }

    suspend fun setDefaultAccount(accountId: String): Result<Unit> = runWrite(OperationType.UPDATE, "accounts") { uid ->
        val batch = db.batch()
        val baseRef = userDoc(uid).collection("accounts")
        val allAccs = baseRef.get().await()
        require(allAccs.documents.any { it.id == accountId }) { "الحساب غير موجود" }
        var hasWrites = false
        for (doc in allAccs.documents) {
            val shouldBeDefault = (doc.id == accountId)
            val isCurrentlyDefault = doc.getBoolean("isDefault")
            if (shouldBeDefault && isCurrentlyDefault != true) {
                batch.update(doc.reference, mapOf("isDefault" to true, "updatedAt" to FieldValue.serverTimestamp()))
                hasWrites = true
            } else if (!shouldBeDefault && isCurrentlyDefault == true) {
                batch.update(doc.reference, mapOf("isDefault" to false, "updatedAt" to FieldValue.serverTimestamp()))
                hasWrites = true
            }
        }
        if (hasWrites) batch.commit().await()
    }

    suspend fun setExtraAccountEnabled(
        accountId: String,
        defaultName: String,
        type: String,
        enabled: Boolean,
    ): Result<Unit> = runWrite(OperationType.UPDATE, "accounts/$accountId") { uid ->
        val baseRef = userDoc(uid).collection("accounts")
        val ref = baseRef.document(accountId)
        val snap = ref.get().await()
        if (snap.exists()) {
            val batch = db.batch()
            val wasDefault = snap.getBoolean("isDefault") == true
            val updateMap = mutableMapOf<String, Any>(
                "checkoutEnabled" to enabled,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!enabled && wasDefault) {
                updateMap["isDefault"] = false
                batch.update(
                    baseRef.document("a_jawwalpay"),
                    mapOf("isDefault" to true, "updatedAt" to FieldValue.serverTimestamp()),
                )
            }
            batch.update(ref, updateMap)
            batch.commit().await()
        } else if (enabled) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to defaultName.trim().take(80),
                    "type" to if (type in listOf("cash", "bank", "wallet")) type else "cash",
                    "openingBalance" to 0.0,
                    "isDefault" to false,
                    "checkoutEnabled" to true,
                    "note" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
    }

    suspend fun deleteAccount(id: String): Result<Unit> =
        Result.failure(IllegalArgumentException("لا يمكن حذف الحسابات الأساسية الأربعة"))

    // ---------- Products ----------
    suspend fun saveProduct(
        id: String?,
        name: String,
        category: String,
        barcode: String,
        unit: String,
        price: Double,
        cost: Double,
        stock: Double,
        lowStockAlert: Double,
        colorIndex: Long,
        hasBigUnit: Boolean,
        bigUnitName: String,
        bigUnitFactor: Double,
        bigUnitPrice: Double,
    ): Result<Unit> = runWrite(if (id.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, "products") { uid ->
        val cleanName = name.trim().take(120)
        require(cleanName.isNotEmpty()) { "أدخل اسم الصنف" }
        val cleanUnit = unit.trim().take(30).ifBlank { "حبة" }
        val cleanBigFactor = if (hasBigUnit) bigUnitFactor.coerceAtLeast(1.0) else 1.0
        val cleanBigName = if (hasBigUnit) bigUnitName.trim().take(30) else ""
        val cleanBigPrice = if (hasBigUnit) round2(bigUnitPrice.coerceAtLeast(0.0)) else 0.0
        val col = userDoc(uid).collection("products")
        val fields = mutableMapOf<String, Any>(
            "name" to cleanName,
            "category" to category.trim().take(60),
            "barcode" to barcode.trim().take(60),
            "unit" to cleanUnit,
            "price" to round2(price.coerceAtLeast(0.0)),
            "cost" to round2(cost.coerceAtLeast(0.0)),
            "stock" to round3(stock),
            "lowStockAlert" to round3(lowStockAlert.coerceAtLeast(0.0)),
            "colorIndex" to (colorIndex.coerceIn(0L, 7L)),
            "hasBigUnit" to (hasBigUnit && cleanBigName.isNotEmpty()),
            "bigUnitName" to cleanBigName,
            "bigUnitFactor" to cleanBigFactor,
            "bigUnitPrice" to cleanBigPrice,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (id.isNullOrBlank()) {
            fields["userId"] = uid
            fields["createdAt"] = FieldValue.serverTimestamp()
            col.document().set(fields).await()
        } else {
            col.document(id).update(fields).await()
        }
    }

    suspend fun adjustProductStock(productId: String, newStock: Double): Result<Unit> =
        runWrite(OperationType.UPDATE, "products/$productId") { uid ->
            userDoc(uid).collection("products").document(productId)
                .update(mapOf("stock" to round3(newStock), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }

    suspend fun deleteProduct(id: String): Result<Unit> =
        runWrite(OperationType.DELETE, "products/$id") { uid ->
            userDoc(uid).collection("products").document(id).delete().await()
        }

    // ---------- Customers & Suppliers ----------
    suspend fun saveCustomer(id: String?, name: String, phone: String, notes: String, openingBalance: Double): Result<String> =
        saveParty("customers", id, name, phone, notes, openingBalance)

    suspend fun saveSupplier(id: String?, name: String, phone: String, notes: String, openingBalance: Double): Result<String> =
        saveParty("suppliers", id, name, phone, notes, openingBalance)

    private suspend fun saveParty(
        collection: String,
        id: String?,
        name: String,
        phone: String,
        notes: String,
        openingBalance: Double,
    ): Result<String> = runWrite(if (id.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, collection) { uid ->
        val cleanName = name.trim().take(100)
        require(cleanName.isNotEmpty()) { "أدخل الاسم" }
        val col = userDoc(uid).collection(collection)
        if (id.isNullOrBlank()) {
            val docRef = col.document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "phone" to phone.trim().take(30),
                    "notes" to notes.trim().take(300),
                    "openingBalance" to round2(openingBalance),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            docRef.id
        } else {
            col.document(id).update(
                mapOf(
                    "name" to cleanName,
                    "phone" to phone.trim().take(30),
                    "notes" to notes.trim().take(300),
                    "openingBalance" to round2(openingBalance),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            id
        }
    }

    suspend fun deleteCustomer(ledger: DaftarLedger, customer: Customer): Result<Unit> =
        runWrite(OperationType.DELETE, "customers/${customer.id}") { uid ->
            val balance = AccountingEngine.customerBalance(ledger, customer.id)
            val cur = ledger.settings.currency
            require(kotlin.math.abs(balance) <= 0.01) {
                if (balance > 0.01) {
                    "لا يمكن حذف العميل «${customer.name}» لأن في حسابه رصيداً مستحقاً بقيمة ${fmtMoney(balance)} $cur. صفِّ الحساب أولاً."
                } else {
                    "لا يمكن حذف العميل «${customer.name}» لأن في حسابه نقوداً (رصيد دائن) بقيمة ${fmtMoney(-balance)} $cur. صفِّ الحساب أولاً."
                }
            }
            val batch = db.batch()
            val detailsText = buildString {
                appendLine("عملية حذف عميل — نسخة محفوظة غير قابلة للحذف")
                appendLine("الاسم: ${customer.name}")
                if (customer.phone.isNotBlank()) appendLine("الهاتف: ${customer.phone}")
                if (customer.notes.isNotBlank()) appendLine("ملاحظات: ${customer.notes}")
                appendLine("الرصيد الافتتاحي: ${fmtMoney(customer.openingBalance)} $cur")
                appendLine("الرصيد عند الحذف: ${fmtMoney(balance)} $cur")
            }.trim()

            appendAuditEntry(
                batch = batch,
                uid = uid,
                action = "delete",
                entityType = "customer",
                entityId = customer.id,
                entityNumber = "",
                partyName = customer.name,
                amount = 0.0,
                paid = 0.0,
                summary = "حذف عميل — ${customer.name}",
                details = detailsText,
            )
            batch.delete(userDoc(uid).collection("customers").document(customer.id))
            batch.commit().await()
        }

    suspend fun deleteSupplier(id: String): Result<Unit> =
        runWrite(OperationType.DELETE, "suppliers/$id") { uid ->
            userDoc(uid).collection("suppliers").document(id).delete().await()
        }

    // ---------- Sales & Returns ----------
    suspend fun createInvoice(
        ledger: DaftarLedger,
        kind: String, // "sale" or "return"
        customerId: String,
        customerName: String,
        lines: List<LineItem>,
        discount: Double,
        payments: List<PaymentSplit>,
        notes: String,
        originalInvoiceId: String = "",
    ): Result<Invoice> = runWrite(OperationType.CREATE, "invoices") { uid ->
        require(lines.isNotEmpty()) { "السلة فارغة" }
        val isReturn = kind == "return"
        val subtotal = round2(lines.sumOf { it.qty * it.price })
        val cleanDiscount = round2(discount.coerceIn(0.0, subtotal))
        val total = round2((subtotal - cleanDiscount).coerceAtLeast(0.0))
        val cleanPayments = payments.filter { it.amount > 0.004 }
        val paid = round2(cleanPayments.sumOf { it.amount }.coerceAtMost(total))
        val costSum = lines.sumOf { it.qty * it.cost }
        val profit = round2(total - costSum)

        val seq = if (isReturn) ledger.settings.nextReturnNo else ledger.settings.nextSaleNo
        val prefix = if (isReturn) "R" else "S"
        val invNo = String.format(Locale.US, "%s-%04d", prefix, seq)

        val invRef = userDoc(uid).collection("invoices").document()
        val settingsRef = userDoc(uid).collection("settings").document("shop")
        val batch = db.batch()

        batch.set(
            invRef,
            mapOf(
                "userId" to uid,
                "number" to invNo,
                "kind" to (if (isReturn) "return" else "sale"),
                "customerId" to customerId.take(128),
                "customerName" to customerName.trim().take(100).ifBlank { "تحويل بنكي" },
                "items" to lines.take(100).map { it.toMap() },
                "subtotal" to subtotal,
                "discount" to cleanDiscount,
                "total" to total,
                "paid" to paid,
                "payments" to cleanPayments.take(10).map { it.toMap() },
                "profit" to profit,
                "notes" to notes.trim().take(300),
                "originalInvoiceId" to originalInvoiceId.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )

        // Update stock for each linked product
        val stockDeltas = mutableMapOf<String, Double>()
        for (line in lines) {
            if (line.productId.isNotBlank()) {
                val baseDelta = line.qty * line.factor * (if (isReturn) 1.0 else -1.0)
                stockDeltas[line.productId] = (stockDeltas[line.productId] ?: 0.0) + baseDelta
            }
        }
        for ((pid, delta) in stockDeltas) {
            val product = ledger.products.firstOrNull { it.id == pid } ?: continue
            val newStock = round3(product.stock + delta)
            batch.update(
                userDoc(uid).collection("products").document(pid),
                mapOf("stock" to newStock, "updatedAt" to FieldValue.serverTimestamp()),
            )
        }

        val counterField = if (isReturn) "nextReturnNo" else "nextSaleNo"
        batch.update(
            settingsRef,
            mapOf(counterField to (seq + 1L), "updatedAt" to FieldValue.serverTimestamp()),
        )

        val safeCustomer = customerName.trim().ifBlank { "تحويل بنكي" }
        val curr = ledger.settings.currency
        val detailsText = buildString {
            appendLine("النوع: ${if (isReturn) "مرتجع مبيعات" else "فاتورة مبيعات"}")
            appendLine("الرقم: $invNo")
            appendLine("العميل: $safeCustomer")
            appendLine(formatLinesSummary(lines, curr))
            appendLine("المجموع الفرعي: ${fmtMoney(subtotal)} $curr | الخصم: ${fmtMoney(cleanDiscount)} $curr")
            appendLine("الإجمالي: ${fmtMoney(total)} $curr | المدفوع: ${fmtMoney(paid)} $curr | المتبقي: ${fmtMoney((total - paid).coerceAtLeast(0.0))} $curr")
            appendLine(formatPaymentsSummary(cleanPayments, curr))
            if (notes.isNotBlank()) appendLine("ملاحظات: ${notes.trim()}")
        }.trim()

        appendAuditEntry(
            batch = batch,
            uid = uid,
            action = "create",
            entityType = if (isReturn) "return" else "sale",
            entityId = invRef.id,
            entityNumber = invNo,
            partyName = safeCustomer,
            amount = total,
            paid = paid,
            summary = if (isReturn) "تسجيل مرتجع $invNo — $safeCustomer" else "تسجيل بيع $invNo — $safeCustomer",
            details = detailsText,
        )

        batch.commit().await()

        Invoice(
            id = invRef.id,
            userId = uid,
            number = invNo,
            kind = if (isReturn) "return" else "sale",
            customerId = customerId,
            customerName = safeCustomer,
            items = lines.map { it.toMap() },
            subtotal = subtotal,
            discount = cleanDiscount,
            total = total,
            paid = paid,
            payments = cleanPayments.map { it.toMap() },
            profit = profit,
            notes = notes,
            originalInvoiceId = originalInvoiceId,
        )
    }

    suspend fun deleteInvoice(ledger: DaftarLedger, invoice: Invoice): Result<Unit> {
        val hasReturn = ledger.invoices.any { it.kind == "return" && it.originalInvoiceId == invoice.id }
        if (hasReturn) {
            return Result.failure(IllegalStateException("لا يمكن حذف فاتورة تم إجراء مرتجع لها"))
        }
        return runWrite(OperationType.DELETE, "invoices/${invoice.id}") { uid ->
            val batch = db.batch()
            val isReturn = invoice.kind == "return"
            val lines = invoice.parsedItems()
            val stockDeltas = mutableMapOf<String, Double>()
            for (line in lines) {
                if (line.productId.isNotBlank()) {
                    // Reverse the stock effect
                    val delta = line.qty * line.factor * (if (isReturn) -1.0 else 1.0)
                    stockDeltas[line.productId] = (stockDeltas[line.productId] ?: 0.0) + delta
                }
            }
            for ((pid, delta) in stockDeltas) {
                val product = ledger.products.firstOrNull { it.id == pid } ?: continue
                batch.update(
                    userDoc(uid).collection("products").document(pid),
                    mapOf("stock" to round3(product.stock + delta), "updatedAt" to FieldValue.serverTimestamp()),
                )
            }
            val curr = ledger.settings.currency
            val detailsText = buildString {
                appendLine("عملية حذف — نسخة محفوظة غير قابلة للحذف")
                appendLine("النوع: ${if (isReturn) "مرتجع مبيعات" else "فاتورة مبيعات"}")
                appendLine("الرقم: ${invoice.number}")
                appendLine("العميل: ${invoice.customerName}")
                appendLine(formatLinesSummary(lines, curr))
                appendLine("المجموع الفرعي: ${fmtMoney(invoice.subtotal)} $curr | الخصم: ${fmtMoney(invoice.discount)} $curr")
                appendLine("الإجمالي: ${fmtMoney(invoice.total)} $curr | المدفوع: ${fmtMoney(invoice.paid)} $curr")
                appendLine(formatPaymentsSummary(invoice.parsedPayments(), curr))
                if (invoice.notes.isNotBlank()) appendLine("ملاحظات: ${invoice.notes}")
            }.trim()

            appendAuditEntry(
                batch = batch,
                uid = uid,
                action = "delete",
                entityType = if (isReturn) "return" else "sale",
                entityId = invoice.id,
                entityNumber = invoice.number,
                partyName = invoice.customerName,
                amount = invoice.total,
                paid = invoice.paid,
                summary = if (isReturn) "حذف مرتجع ${invoice.number} — ${invoice.customerName}" else "حذف فاتورة ${invoice.number} — ${invoice.customerName}",
                details = detailsText,
            )

            batch.delete(userDoc(uid).collection("invoices").document(invoice.id))
            batch.commit().await()
        }
    }

    // ---------- Purchases ----------
    suspend fun createPurchase(
        ledger: DaftarLedger,
        supplierId: String,
        supplierName: String,
        lines: List<LineItem>,
        payments: List<PaymentSplit>,
        notes: String,
    ): Result<Unit> = runWrite(OperationType.CREATE, "purchases") { uid ->
        require(lines.isNotEmpty()) { "أضف صنفاً واحداً على الأقل" }
        val total = round2(lines.sumOf { it.qty * it.price })
        val cleanPayments = payments.filter { it.amount > 0.004 }
        val paid = round2(cleanPayments.sumOf { it.amount }.coerceAtMost(total))
        val seq = ledger.settings.nextPurchaseNo
        val number = String.format(Locale.US, "P-%04d", seq)

        val purRef = userDoc(uid).collection("purchases").document()
        val batch = db.batch()
        batch.set(
            purRef,
            mapOf(
                "userId" to uid,
                "number" to number,
                "supplierId" to supplierId.take(128),
                "supplierName" to supplierName.trim().take(100),
                "items" to lines.take(100).map { it.toMap() },
                "total" to total,
                "paid" to paid,
                "payments" to cleanPayments.take(10).map { it.toMap() },
                "notes" to notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )

        val stockDeltas = mutableMapOf<String, Pair<Double, Double>>() // deltaBaseQty to unitCost
        for (line in lines) {
            if (line.productId.isNotBlank()) {
                val baseQty = line.qty * line.factor
                val unitCost = if (line.factor > 0) line.price / line.factor else line.price
                val prev = stockDeltas[line.productId]
                stockDeltas[line.productId] = ((prev?.first ?: 0.0) + baseQty) to unitCost
            }
        }
        for ((pid, info) in stockDeltas) {
            val product = ledger.products.firstOrNull { it.id == pid } ?: continue
            batch.update(
                userDoc(uid).collection("products").document(pid),
                mapOf(
                    "stock" to round3(product.stock + info.first),
                    "cost" to round2(info.second.coerceAtLeast(0.0)),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }
        batch.update(
            userDoc(uid).collection("settings").document("shop"),
            mapOf("nextPurchaseNo" to (seq + 1L), "updatedAt" to FieldValue.serverTimestamp()),
        )

        val curr = ledger.settings.currency
        val safeSupplier = supplierName.trim().ifBlank { "مورد عام" }
        val detailsText = buildString {
            appendLine("النوع: فاتورة مشتريات")
            appendLine("الرقم: $number")
            appendLine("المورد: $safeSupplier")
            appendLine(formatLinesSummary(lines, curr))
            appendLine("الإجمالي: ${fmtMoney(total)} $curr | المدفوع: ${fmtMoney(paid)} $curr")
            appendLine(formatPaymentsSummary(cleanPayments, curr))
            if (notes.isNotBlank()) appendLine("ملاحظات: ${notes.trim()}")
        }.trim()

        appendAuditEntry(
            batch = batch,
            uid = uid,
            action = "create",
            entityType = "purchase",
            entityId = purRef.id,
            entityNumber = number,
            partyName = safeSupplier,
            amount = total,
            paid = paid,
            summary = "تسجيل شراء $number — $safeSupplier",
            details = detailsText,
        )

        batch.commit().await()
    }

    suspend fun deletePurchase(ledger: DaftarLedger, purchase: Purchase): Result<Unit> =
        runWrite(OperationType.DELETE, "purchases/${purchase.id}") { uid ->
            val batch = db.batch()
            val lines = purchase.parsedItems()
            for (line in lines) {
                if (line.productId.isNotBlank()) {
                    val product = ledger.products.firstOrNull { it.id == line.productId } ?: continue
                    val newStock = round3(product.stock - line.qty * line.factor)
                    batch.update(
                        userDoc(uid).collection("products").document(line.productId),
                        mapOf("stock" to newStock, "updatedAt" to FieldValue.serverTimestamp()),
                    )
                }
            }
            val curr = ledger.settings.currency
            val safeSupplier = purchase.supplierName.ifBlank { "مورد عام" }
            val detailsText = buildString {
                appendLine("عملية حذف — نسخة محفوظة غير قابلة للحذف")
                appendLine("النوع: فاتورة مشتريات")
                appendLine("الرقم: ${purchase.number}")
                appendLine("المورد: $safeSupplier")
                appendLine(formatLinesSummary(lines, curr))
                appendLine("الإجمالي: ${fmtMoney(purchase.total)} $curr | المدفوع: ${fmtMoney(purchase.paid)} $curr")
                appendLine(formatPaymentsSummary(purchase.parsedPayments(), curr))
                if (purchase.notes.isNotBlank()) appendLine("ملاحظات: ${purchase.notes}")
            }.trim()

            appendAuditEntry(
                batch = batch,
                uid = uid,
                action = "delete",
                entityType = "purchase",
                entityId = purchase.id,
                entityNumber = purchase.number,
                partyName = safeSupplier,
                amount = purchase.total,
                paid = purchase.paid,
                summary = "حذف مشتريات ${purchase.number} — $safeSupplier",
                details = detailsText,
            )

            batch.delete(userDoc(uid).collection("purchases").document(purchase.id))
            batch.commit().await()
        }

    // ---------- Vouchers ----------
    suspend fun createVoucher(
        ledger: DaftarLedger,
        kind: String, // receipt | payment | expense | transfer
        partyType: String,
        partyId: String,
        partyName: String,
        accountId: String,
        toAccountId: String,
        category: String,
        amount: Double,
        notes: String,
    ): Result<Unit> = runWrite(OperationType.CREATE, "vouchers") { uid ->
        require(amount > 0.0) { "أدخل مبلغاً أكبر من صفر" }
        require(accountId.isNotBlank()) { "اختر الحساب" }
        if (kind == "transfer") {
            require(toAccountId.isNotBlank() && toAccountId != accountId) { "اختر حساباً مختلفاً للتحويل إليه" }
        }
        val seq = ledger.settings.nextVoucherNo
        val number = String.format(Locale.US, "V-%04d", seq)
        val ref = userDoc(uid).collection("vouchers").document()
        val batch = db.batch()
        batch.set(
            ref,
            mapOf(
                "userId" to uid,
                "number" to number,
                "kind" to kind,
                "partyType" to partyType,
                "partyId" to partyId.take(128),
                "partyName" to partyName.trim().take(100),
                "accountId" to accountId.take(128),
                "toAccountId" to toAccountId.take(128),
                "category" to category.trim().take(60),
                "amount" to round2(amount),
                "notes" to notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.update(
            userDoc(uid).collection("settings").document("shop"),
            mapOf("nextVoucherNo" to (seq + 1L), "updatedAt" to FieldValue.serverTimestamp()),
        )

        val curr = ledger.settings.currency
        val accName = ledger.accounts.firstOrNull { it.id == accountId }?.name ?: accountId
        val toAccName = if (toAccountId.isNotBlank()) {
            ledger.accounts.firstOrNull { it.id == toAccountId }?.name ?: toAccountId
        } else ""
        val label = voucherKindLabel(kind)
        val safeParty = partyName.trim().ifBlank { category.trim() }
        val detailsText = buildString {
            appendLine("النوع: $label")
            appendLine("الرقم: $number")
            if (safeParty.isNotBlank()) appendLine("الجهة/البند: $safeParty")
            appendLine("الحساب: $accName" + if (toAccName.isNotBlank()) " ← $toAccName" else "")
            appendLine("المبلغ: ${fmtMoney(amount)} $curr")
            if (category.isNotBlank()) appendLine("التصنيف: ${category.trim()}")
            if (notes.isNotBlank()) appendLine("ملاحظات: ${notes.trim()}")
        }.trim()

        val validType = if (kind in listOf("receipt", "payment", "expense", "transfer")) kind else "payment"
        appendAuditEntry(
            batch = batch,
            uid = uid,
            action = "create",
            entityType = validType,
            entityId = ref.id,
            entityNumber = number,
            partyName = safeParty,
            amount = amount,
            paid = amount,
            summary = "تسجيل $label $number" + if (safeParty.isNotBlank()) " — $safeParty" else "",
            details = detailsText,
        )

        batch.commit().await()
    }

    suspend fun deleteVoucher(ledger: DaftarLedger, voucher: Voucher): Result<Unit> =
        runWrite(OperationType.DELETE, "vouchers/${voucher.id}") { uid ->
            val batch = db.batch()
            val curr = ledger.settings.currency
            val accName = ledger.accounts.firstOrNull { it.id == voucher.accountId }?.name ?: voucher.accountId
            val toAccName = if (voucher.toAccountId.isNotBlank()) {
                ledger.accounts.firstOrNull { it.id == voucher.toAccountId }?.name ?: voucher.toAccountId
            } else ""
            val label = voucherKindLabel(voucher.kind)
            val safeParty = voucher.partyName.ifBlank { voucher.category }
            val detailsText = buildString {
                appendLine("عملية حذف — نسخة محفوظة غير قابلة للحذف")
                appendLine("النوع: $label")
                appendLine("الرقم: ${voucher.number}")
                if (safeParty.isNotBlank()) appendLine("الجهة/البند: $safeParty")
                appendLine("الحساب: $accName" + if (toAccName.isNotBlank()) " ← $toAccName" else "")
                appendLine("المبلغ: ${fmtMoney(voucher.amount)} $curr")
                if (voucher.category.isNotBlank()) appendLine("التصنيف: ${voucher.category}")
                if (voucher.notes.isNotBlank()) appendLine("ملاحظات: ${voucher.notes}")
            }.trim()

            val validType = if (voucher.kind in listOf("receipt", "payment", "expense", "transfer")) voucher.kind else "payment"
            appendAuditEntry(
                batch = batch,
                uid = uid,
                action = "delete",
                entityType = validType,
                entityId = voucher.id,
                entityNumber = voucher.number,
                partyName = safeParty,
                amount = voucher.amount,
                paid = voucher.amount,
                summary = "حذف $label ${voucher.number}" + if (safeParty.isNotBlank()) " — $safeParty" else "",
                details = detailsText,
            )

            batch.delete(userDoc(uid).collection("vouchers").document(voucher.id))
            batch.commit().await()
        }

    // ---------- Held Carts ----------
    suspend fun holdCart(
        label: String,
        customerId: String,
        customerName: String,
        discount: Double,
        lines: List<LineItem>,
    ): Result<Unit> = runWrite(OperationType.CREATE, "held_carts") { uid ->
        require(lines.isNotEmpty()) { "السلة فارغة" }
        userDoc(uid).collection("held_carts").document().set(
            mapOf(
                "userId" to uid,
                "label" to label.trim().take(80).ifBlank { "فاتورة معلّقة" },
                "customerId" to customerId.take(128),
                "customerName" to customerName.trim().take(100).ifBlank { "تحويل بنكي" },
                "discount" to round2(discount.coerceAtLeast(0.0)),
                "items" to lines.take(100).map { it.toMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    suspend fun deleteHeldCart(id: String): Result<Unit> =
        runWrite(OperationType.DELETE, "held_carts/$id") { uid ->
            userDoc(uid).collection("held_carts").document(id).delete().await()
        }

    suspend fun clearAllUserData(): Result<Unit> =
        runWrite(OperationType.DELETE, "users/reset") { uid ->
            val base = userDoc(uid)
            // Note: audit_log is strictly excluded and NEVER deleted.
            val dataCols = listOf("products", "customers", "suppliers", "invoices", "purchases", "vouchers", "held_carts")
            val counts = mutableMapOf<String, Int>()
            val docsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()

            for (c in dataCols) {
                val snap = base.collection(c).get().await()
                counts[c] = snap.size()
                snap.documents.forEach { docsToDelete.add(it.reference) }
            }

            val defaultIds = defaultAccounts.map { it.id }.toSet()
            val accountsSnap = base.collection("accounts").get().await()
            val existingAccountIds = accountsSnap.documents.map { it.id }.toSet()
            counts["accounts"] = accountsSnap.size()
            accountsSnap.documents
                .filterNot { it.id in defaultIds }
                .forEach { docsToDelete.add(it.reference) }

            val settingsRef = base.collection("settings").document("shop")
            val settingsSnap = settingsRef.get().await()

            // Delete records in safe chunks (Firestore WriteBatch limit is 500 operations)
            for (chunk in docsToDelete.chunked(400)) {
                val deleteBatch = db.batch()
                chunk.forEach { deleteBatch.delete(it) }
                deleteBatch.commit().await()
            }

            val finalizeBatch = db.batch()
            appendAuditEntry(
                batch = finalizeBatch,
                uid = uid,
                action = "delete",
                entityType = "reset",
                entityId = "reset",
                entityNumber = "RESET",
                partyName = "",
                amount = 0.0,
                paid = 0.0,
                summary = "تصفير بيانات المتجر (بقي سجل الحركات محفوظاً بالكامل)",
                details = buildString {
                    appendLine("تم تصفير الجداول التالية بينما ظل سجل الحركات محفوظاً وغير قابل للحذف:")
                    appendLine("• الفواتير المحذوفة: ${counts["invoices"] ?: 0}")
                    appendLine("• المشتريات المحذوفة: ${counts["purchases"] ?: 0}")
                    appendLine("• السندات المحذوفة: ${counts["vouchers"] ?: 0}")
                    appendLine("• الأصناف المحذوفة: ${counts["products"] ?: 0}")
                    appendLine("• العملاء المحذوفون: ${counts["customers"] ?: 0}")
                    appendLine("• الموردون المحذوفون: ${counts["suppliers"] ?: 0}")
                }.trim(),
            )
            // Update existing default accounts in place so immutable createdAt is preserved
            // (deleting and re-setting the same doc in one batch fails Firestore update rules).
            for (spec in defaultAccounts) {
                val accRef = base.collection("accounts").document(spec.id)
                if (spec.id in existingAccountIds) {
                    finalizeBatch.update(
                        accRef,
                        mapOf(
                            "name" to spec.name,
                            "type" to spec.type,
                            "openingBalance" to 0.0,
                            "isDefault" to (spec.id == "a_jawwalpay"),
                            "checkoutEnabled" to false,
                            "note" to "",
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    finalizeBatch.set(
                        accRef,
                        mapOf(
                            "userId" to uid,
                            "name" to spec.name,
                            "type" to spec.type,
                            "openingBalance" to 0.0,
                            "isDefault" to (spec.id == "a_jawwalpay"),
                            "checkoutEnabled" to false,
                            "note" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }
            if (settingsSnap.exists()) {
                finalizeBatch.update(
                    settingsRef,
                    mapOf(
                        "seededDemo" to false,
                        "nextSaleNo" to 1L,
                        "nextReturnNo" to 1L,
                        "nextPurchaseNo" to 1L,
                        "nextVoucherNo" to 1L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                finalizeBatch.set(
                    settingsRef,
                    mapOf(
                        "userId" to uid,
                        "shopName" to "محلي",
                        "phone" to "",
                        "currency" to "₪",
                        "countryCode" to "972",
                        "allowNegativeStock" to true,
                        "seededDemo" to false,
                        "nextSaleNo" to 1L,
                        "nextReturnNo" to 1L,
                        "nextPurchaseNo" to 1L,
                        "nextVoucherNo" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            finalizeBatch.commit().await()
        }
}
