package com.example.data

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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

sealed class RedeemResult {
    data class Success(val plan: LicensePlan, val expiresAtMillis: Long) : RedeemResult()
    data class Error(val message: String) : RedeemResult()
}

class LicensingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in.")

    private fun configDoc() = db.collection("app_config").document("licensing")
    private fun licenseDoc(uid: String) = db.collection("licenses").document(uid)
    private fun codeDoc(codeHash: String) = db.collection("activation_codes").document(codeHash)

    fun observeConfig(): Flow<LicensingConfig> = flow {
        requireUserId()
        configDoc()
            .snapshots()
            .map { snap ->
                snap.toObject(LicensingConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: LicensingConfig()
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(LicensingConfig())
            }
            .collect { emit(it) }
    }

    fun observeMyLicense(expectedUid: String): Flow<ShopLicense?> = flow {
        val uid = requireUserId()
        check(uid == expectedUid)
        licenseDoc(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(ShopLicense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(null)
            }
            .collect { emit(it) }
    }

    suspend fun ensureLicenseRegistered(
        email: String,
        shopName: String,
        ownerName: String = "",
        phone: String = "",
        deviceId: String,
    ) {
        try {
            val uid = requireUserId()
            val ref = licenseDoc(uid)
            val snap = ref.get().await()
            val safeEmail = email.trim().take(160)
            val safeShop = shopName.trim().take(100)
            val safeOwner = ownerName.trim().take(100)
            val safePhone = phone.trim().take(30)
            val safeDevice = deviceId.trim().take(40)
            if (!snap.exists()) {
                val trialExp = System.currentTimeMillis() + LicensingConstants.TRIAL_MS
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "email" to safeEmail,
                        "shopName" to safeShop,
                        "ownerName" to safeOwner,
                        "phone" to safePhone,
                        "deviceId" to safeDevice,
                        "status" to "trial",
                        "plan" to "trial",
                        "expiresAtMillis" to trialExp,
                        "redeemedCodeHash" to "",
                        "note" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                val curEmail = snap.getString("email").orEmpty()
                val curShop = snap.getString("shopName").orEmpty()
                val curOwner = snap.getString("ownerName").orEmpty()
                val curPhone = snap.getString("phone").orEmpty()
                val curDevice = snap.getString("deviceId").orEmpty()
                val curStatus = snap.getString("status").orEmpty()
                val curExp = (snap.get("expiresAtMillis") as? Number)?.toLong() ?: 0L
                val curCode = snap.getString("redeemedCodeHash").orEmpty()
                val nextEmail = safeEmail.ifBlank { curEmail }
                val nextShop = safeShop.ifBlank { curShop }
                val nextOwner = safeOwner.ifBlank { curOwner }
                val nextPhone = safePhone.ifBlank { curPhone }
                if (curStatus == "pending" && curExp == 0L && curCode.isBlank()) {
                    val trialExp = System.currentTimeMillis() + LicensingConstants.TRIAL_MS
                    ref.update(
                        mapOf(
                            "email" to nextEmail,
                            "shopName" to nextShop,
                            "ownerName" to nextOwner,
                            "phone" to nextPhone,
                            "deviceId" to safeDevice,
                            "status" to "trial",
                            "plan" to "trial",
                            "expiresAtMillis" to trialExp,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                } else if (curEmail != nextEmail ||
                    curDevice != safeDevice ||
                    curShop != nextShop ||
                    curOwner != nextOwner ||
                    curPhone != nextPhone
                ) {
                    ref.update(
                        mapOf(
                            "email" to nextEmail,
                            "shopName" to nextShop,
                            "ownerName" to nextOwner,
                            "phone" to nextPhone,
                            "deviceId" to safeDevice,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "licenses/self")
        }
    }

    /**
     * Tries to redeem a single-use / device-bound code from Firestore first.
     * Returns null if no cloud code doc exists with that hash (so caller can check master code).
     */
    suspend fun tryRedeemCloudCode(
        plainCode: String,
        email: String,
        shopName: String,
        ownerName: String = "",
        phone: String = "",
        deviceId: String,
    ): RedeemResult? {
        val normalized = plainCode.trim().uppercase()
        if (normalized.isEmpty()) return RedeemResult.Error("يرجى إدخال كود التفعيل")
        return try {
            val uid = requireUserId()
            val codeHash = LicensingConstants.sha256Hex(normalized)
            val cRef = codeDoc(codeHash)
            val cSnap = cRef.get().await()
            if (!cSnap.exists()) {
                return null
            }
            val used = cSnap.getBoolean("used") ?: false
            if (used) return RedeemResult.Error("تم استخدام هذا الكود مسبقاً")

            val targetDevice = cSnap.getString("targetDeviceId").orEmpty().trim()
            if (targetDevice.isNotEmpty() && !targetDevice.equals(deviceId.trim(), ignoreCase = true)) {
                return RedeemResult.Error("هذا الكود مخصص لجهاز آخر ($targetDevice)")
            }

            val codeLabel = cSnap.getString("label").orEmpty()
            val plan = LicensePlan.fromId(cSnap.getString("plan"))
            val durationDays = (cSnap.get("durationDays") as? Number)?.toLong()?.coerceIn(0L, 36500L)
                ?: plan.days.toLong()
            if (codeLabel.startsWith(LicensingConstants.RESET_CODE_LABEL_PREFIX) ||
                (durationDays == 0L && plan == LicensePlan.MONTHLY)
            ) {
                return RedeemResult.Error("هذا الكود مخصص لاستبدال الرقم السري للتصفير فقط")
            }

            val lRef = licenseDoc(uid)
            val lSnap = lRef.get().await()
            if (lSnap.exists() && lSnap.getString("status") == "suspended") {
                return RedeemResult.Error("هذا الحساب موقوف من الإدارة. تواصل عبر واتساب.")
            }

            val now = System.currentTimeMillis()
            val existingStatus = if (lSnap.exists()) lSnap.getString("status").orEmpty() else ""
            val existingExp = if (lSnap.exists()) {
                (lSnap.get("expiresAtMillis") as? Number)?.toLong() ?: 0L
            } else 0L
            val newExp = if (plan == LicensePlan.LIFETIME) {
                0L
            } else {
                val base = if (existingStatus != "trial" && existingExp > now) existingExp else now
                base + durationDays * LicensingConstants.DAY_MS
            }

            val batch = db.batch()
            batch.update(
                cRef,
                mapOf(
                    "used" to true,
                    "usedByUid" to uid,
                    "usedByDevice" to deviceId.trim().take(40),
                    "usedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (lSnap.exists()) {
                val curEmail = lSnap.getString("email").orEmpty()
                val curShop = lSnap.getString("shopName").orEmpty()
                val curOwner = lSnap.getString("ownerName").orEmpty()
                val curPhone = lSnap.getString("phone").orEmpty()
                batch.update(
                    lRef,
                    mapOf(
                        "email" to email.trim().take(160).ifBlank { curEmail },
                        "shopName" to shopName.trim().take(100).ifBlank { curShop },
                        "ownerName" to ownerName.trim().take(100).ifBlank { curOwner },
                        "phone" to phone.trim().take(30).ifBlank { curPhone },
                        "deviceId" to deviceId.trim().take(40),
                        "status" to "active",
                        "plan" to plan.id,
                        "expiresAtMillis" to newExp,
                        "redeemedCodeHash" to codeHash,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                batch.set(
                    lRef,
                    mapOf(
                        "userId" to uid,
                        "email" to email.trim().take(160),
                        "shopName" to shopName.trim().take(100),
                        "ownerName" to ownerName.trim().take(100),
                        "phone" to phone.trim().take(30),
                        "deviceId" to deviceId.trim().take(40),
                        "status" to "active",
                        "plan" to plan.id,
                        "expiresAtMillis" to newExp,
                        "redeemedCodeHash" to codeHash,
                        "note" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            RedeemResult.Success(plan, newExp)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "activation_codes/redeem")
            RedeemResult.Error("تعذّر التحقق من الكود: ${friendlyArabicError(e)}")
        }
    }

    suspend fun tryRedeemResetPinCode(
        plainCode: String,
        deviceId: String,
    ): Result<Unit> {
        val normalized = plainCode.trim().uppercase()
        if (normalized.length < 4) {
            return Result.failure(IllegalArgumentException("يرجى إدخال كود الإدارة الصحيح"))
        }
        return try {
            val uid = requireUserId()
            val codeHash = LicensingConstants.sha256Hex(normalized)
            val cRef = codeDoc(codeHash)
            val cSnap = cRef.get().await()
            if (!cSnap.exists()) {
                return Result.failure(IllegalArgumentException("كود الإدارة غير صحيح"))
            }
            val used = cSnap.getBoolean("used") ?: false
            if (used) {
                return Result.failure(IllegalStateException("تم استخدام هذا الكود مسبقاً"))
            }
            val targetDevice = cSnap.getString("targetDeviceId").orEmpty().trim()
            if (targetDevice.isNotEmpty() && !targetDevice.equals(deviceId.trim(), ignoreCase = true)) {
                return Result.failure(IllegalStateException("هذا الكود مخصص لجهاز آخر ($targetDevice)"))
            }
            val codeLabel = cSnap.getString("label").orEmpty()
            val durationDays = (cSnap.get("durationDays") as? Number)?.toLong() ?: -1L
            val planId = cSnap.getString("plan").orEmpty()
            val isResetCode = codeLabel.startsWith(LicensingConstants.RESET_CODE_LABEL_PREFIX) ||
                (durationDays == 0L && planId == LicensePlan.MONTHLY.id)
            if (!isResetCode) {
                return Result.failure(IllegalArgumentException("هذا الكود لتفعيل الاشتراك وليس لاستبدال الرقم السري"))
            }
            cRef.update(
                mapOf(
                    "used" to true,
                    "usedByUid" to uid,
                    "usedByDevice" to deviceId.trim().take(40),
                    "usedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "activation_codes/redeem_reset")
            Result.failure(IllegalStateException(friendlyArabicError(e)))
        }
    }

    // ---------- Admin Operations ----------
    fun observeAllLicenses(): Flow<List<ShopLicense>> = flow {
        requireUserId()
        db.collection("licenses")
            .snapshots()
            .map { snap ->
                snap.toObjects(ShopLicense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }
            .collect { emit(it) }
    }

    fun observeAllCodes(): Flow<List<ActivationCodeRecord>> = flow {
        requireUserId()
        db.collection("activation_codes")
            .snapshots()
            .map { snap ->
                snap.toObjects(ActivationCodeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun saveConfig(
        mode: String,
        defaultPlan: LicensePlan,
        whatsappNumber: String,
        masterCodeHash: String,
    ): Result<Unit> = try {
        requireUserId()
        configDoc().set(
            mapOf(
                "mode" to if (mode == "disabled") "disabled" else "required",
                "defaultPlan" to defaultPlan.id,
                "whatsappNumber" to whatsappNumber.trim().take(25),
                "masterCodeHash" to masterCodeHash.trim(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_config/licensing")
        Result.failure(e)
    }

    suspend fun adminSetLicenseStatus(
        license: ShopLicense,
        status: String,
        plan: LicensePlan,
        extendFromCurrent: Boolean = true,
        note: String = license.note,
    ): Result<Unit> = try {
        requireUserId()
        val now = System.currentTimeMillis()
        val newExp = when {
            status != "active" -> license.expiresAtMillis
            plan == LicensePlan.LIFETIME -> 0L
            else -> {
                val base = if (extendFromCurrent && license.expiresAtMillis > now) license.expiresAtMillis else now
                base + plan.days * LicensingConstants.DAY_MS
            }
        }
        licenseDoc(license.userId.ifBlank { license.id }).update(
            mapOf(
                "status" to status,
                "plan" to plan.id,
                "expiresAtMillis" to newExp,
                "note" to note.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "licenses/${license.id}")
        Result.failure(e)
    }

    suspend fun adminDeleteLicense(userId: String): Result<Unit> = try {
        requireUserId()
        licenseDoc(userId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "licenses/$userId")
        Result.failure(e)
    }

    suspend fun adminCreateCode(
        plainCode: String,
        label: String,
        plan: LicensePlan,
        targetDeviceId: String,
    ): Result<String> = try {
        requireUserId()
        val normalized = plainCode.trim().uppercase()
        require(normalized.length >= 4) { "الكود يجب أن لا يقل عن 4 أحرف" }
        val hash = LicensingConstants.sha256Hex(normalized)
        codeDoc(hash).set(
            mapOf(
                "label" to label.trim().take(80),
                "plan" to plan.id,
                "durationDays" to plan.days.toLong(),
                "targetDeviceId" to targetDeviceId.trim().uppercase().take(40),
                "used" to false,
                "usedByUid" to "",
                "usedByDevice" to "",
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(normalized)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "activation_codes")
        Result.failure(e)
    }

    suspend fun adminCreateResetPinCode(
        plainCode: String,
        label: String,
        targetDeviceId: String,
    ): Result<String> = try {
        requireUserId()
        val normalized = plainCode.trim().uppercase()
        require(normalized.length >= 4) { "الكود يجب أن لا يقل عن 4 أحرف" }
        val cleanLabel = label.trim()
        val fullLabel = if (cleanLabel.isBlank()) {
            LicensingConstants.RESET_CODE_LABEL_PREFIX
        } else {
            "${LicensingConstants.RESET_CODE_LABEL_PREFIX} $cleanLabel".take(80)
        }
        val hash = LicensingConstants.sha256Hex(normalized)
        codeDoc(hash).set(
            mapOf(
                "label" to fullLabel,
                "plan" to LicensePlan.MONTHLY.id,
                "durationDays" to 0L,
                "targetDeviceId" to targetDeviceId.trim().uppercase().take(40),
                "used" to false,
                "usedByUid" to "",
                "usedByDevice" to "",
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(normalized)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "activation_codes/reset_pin")
        Result.failure(e)
    }

    suspend fun adminDeleteCode(codeHash: String): Result<Unit> = try {
        requireUserId()
        codeDoc(codeHash).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "activation_codes/$codeHash")
        Result.failure(e)
    }
}
