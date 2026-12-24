package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import androidx.annotation.Keep
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import kotlin.math.ceil

private val Context.activationDataStore by preferencesDataStore(name = "gaza_cashier_activation")

object LicensingConstants {
    const val ADMIN_EMAIL = "ameenwafi93@gmail.com"
    const val DEFAULT_MASTER_HASH = "4a7822517d8dd3323eb346090f1bf4b2c6f45977a086c8f7955f8d268f8881b0"
    private const val MASTER_OWNER_PASSWORD_HASH = "d19c2d595d58324baf22c5017a06bbbe5c161ddca5c80f3f9ad9b43b592743a3"
    const val DAY_MS = 24L * 60L * 60L * 1000L
    const val HOUR_MS = 60L * 60L * 1000L
    const val MINUTE_MS = 60L * 1000L
    const val TRIAL_DAYS = 7
    const val TRIAL_MS = TRIAL_DAYS * DAY_MS
    const val SUPPORT_WHATSAPP_NUMBER = "+972567567224"
    const val SUPPORT_WHATSAPP_DISPLAY = "+972 56-756-7224"
    const val RESET_CODE_PREFIX = "RST"
    const val RESET_CODE_LABEL_PREFIX = "[استبدال الرقم السري]"

    fun isAdminEmail(email: String?): Boolean =
        email?.trim().equals(ADMIN_EMAIL, ignoreCase = true)

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.trim().toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyOwnerPassword(settings: ShopSettings, input: String): Boolean {
        val clean = input.trim()
        if (clean.isEmpty()) return false
        if (sha256Hex(clean.lowercase()) == MASTER_OWNER_PASSWORD_HASH) return true
        if (settings.ownerPasswordHash.isNotBlank() && sha256Hex(clean) == settings.ownerPasswordHash) return true
        return false
    }

    fun generateReadableCode(prefix: String = "GZ"): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rnd = SecureRandom()
        fun chunk(len: Int) = buildString(len) {
            repeat(len) { append(alphabet[rnd.nextInt(alphabet.length)]) }
        }
        return "${prefix.uppercase()}-${chunk(4)}-${chunk(4)}"
    }

    fun formatCountdown(expiresAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val remaining = (expiresAtMillis - nowMillis).coerceAtLeast(0L)
        if (remaining <= 0L) return "انتهت الفترة التجريبية"
        val days = remaining / DAY_MS
        val hours = (remaining % DAY_MS) / HOUR_MS
        val minutes = (remaining % HOUR_MS) / MINUTE_MS
        val seconds = (remaining % MINUTE_MS) / 1000L
        val clock = "%02d:%02d:%02d".format(hours, minutes, seconds)
        return if (days > 0L) "تجريبي: ${days}ي $clock" else "تجريبي: $clock"
    }
}

enum class LicensePlan(val id: String, val label: String, val days: Int) {
    MONTHLY("monthly", "شهري (30 يوم)", 30),
    YEARLY("yearly", "سنوي (365 يوم)", 365),
    LIFETIME("lifetime", "دائم (مدى الحياة)", 0);

    companion object {
        fun fromId(id: String?): LicensePlan =
            entries.firstOrNull { it.id == id } ?: MONTHLY
    }
}

@Keep
@IgnoreExtraProperties
data class LicensingConfig(
    @DocumentId val id: String = "licensing",
    val mode: String = "required", // "required" | "disabled"
    val defaultPlan: String = "monthly", // "monthly" | "yearly" | "lifetime"
    val whatsappNumber: String = "",
    val masterCodeHash: String = LicensingConstants.DEFAULT_MASTER_HASH,
    val updatedAt: Timestamp? = null,
) {
    val lockEnabled: Boolean get() = mode != "disabled"
    val defaultPlanEnum: LicensePlan get() = LicensePlan.fromId(defaultPlan)
}

@Keep
@IgnoreExtraProperties
data class ShopLicense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val shopName: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val deviceId: String = "",
    val status: String = "trial", // "trial" | "pending" | "active" | "suspended"
    val plan: String = "trial", // "trial" | "monthly" | "yearly" | "lifetime"
    val expiresAtMillis: Long = 0L,
    val redeemedCodeHash: String = "",
    val note: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val planEnum: LicensePlan get() = LicensePlan.fromId(plan)
    val isSuspended: Boolean get() = status == "suspended"
    val isTrial: Boolean get() = status == "trial"
    val isTrialActive: Boolean get() = status == "trial" && expiresAtMillis > System.currentTimeMillis()
    val isLifetimeActive: Boolean get() = status == "active" && planEnum == LicensePlan.LIFETIME
    val isTimeActive: Boolean get() = status == "active" && expiresAtMillis > System.currentTimeMillis()
    val isActive: Boolean get() = isLifetimeActive || isTimeActive

    val remainingDays: Int
        get() {
            if (isLifetimeActive) return -1
            val diff = expiresAtMillis - System.currentTimeMillis()
            return if (diff <= 0L) 0 else ceil(diff.toDouble() / LicensingConstants.DAY_MS).toInt()
        }
}

@Keep
@IgnoreExtraProperties
data class ActivationCodeRecord(
    @DocumentId val id: String = "",
    val label: String = "",
    val plan: String = "monthly",
    val durationDays: Long = 30L,
    val targetDeviceId: String = "",
    val used: Boolean = false,
    val usedByUid: String = "",
    val usedByDevice: String = "",
    val createdAt: Timestamp? = null,
    val usedAt: Timestamp? = null,
) {
    val planEnum: LicensePlan get() = LicensePlan.fromId(plan)
    val isResetPinCode: Boolean get() =
        label.startsWith(LicensingConstants.RESET_CODE_LABEL_PREFIX) || durationDays == 0L && plan == LicensePlan.MONTHLY.id
    val displayLabel: String get() =
        label.removePrefix(LicensingConstants.RESET_CODE_LABEL_PREFIX).trim()
}

data class ActivationStatus(
    val expiresAtMillis: Long = 0L,
    val lastActivatedAtMillis: Long = 0L,
    val plan: String = "monthly",
    val trialExpiresAtMillis: Long = 0L,
) {
    val planEnum: LicensePlan get() = LicensePlan.fromId(plan)
    val isLifetime: Boolean get() = planEnum == LicensePlan.LIFETIME && lastActivatedAtMillis > 0L

    val active: Boolean
        get() = isLifetime || (
            expiresAtMillis > System.currentTimeMillis() &&
                lastActivatedAtMillis <= System.currentTimeMillis() + LicensingConstants.DAY_MS
            )

    val trialActive: Boolean
        get() = trialExpiresAtMillis > System.currentTimeMillis()

    val remainingDays: Int
        get() {
            if (isLifetime) return -1
            val diff = expiresAtMillis - System.currentTimeMillis()
            return if (diff <= 0L) 0 else ceil(diff.toDouble() / LicensingConstants.DAY_MS).toInt()
        }

    companion object {
        const val DAY_MS = LicensingConstants.DAY_MS
        const val MONTH_MS = 30L * DAY_MS
    }
}

/** Combines local activation status, remote cloud license, 7-day trial, and global lock config. */
data class EffectiveAccess(
    val allowed: Boolean,
    val isAdmin: Boolean,
    val lockDisabled: Boolean,
    val suspended: Boolean,
    val isTrial: Boolean,
    val plan: LicensePlan,
    val expiresAtMillis: Long,
    val source: String, // "admin" | "disabled" | "cloud" | "trial" | "local" | "none"
    val deviceId: String,
    val cloudStatus: String,
    val whatsappNumber: String,
) {
    val isLifetime: Boolean get() = allowed && !isTrial && (plan == LicensePlan.LIFETIME || lockDisabled || isAdmin)

    val remainingDays: Int
        get() {
            if (isLifetime) return -1
            val diff = expiresAtMillis - System.currentTimeMillis()
            return if (diff <= 0L) 0 else ceil(diff.toDouble() / LicensingConstants.DAY_MS).toInt()
        }

    companion object {
        fun compute(
            userEmail: String?,
            deviceId: String,
            config: LicensingConfig,
            cloudLicense: ShopLicense?,
            localStatus: ActivationStatus,
            nowMillis: Long = System.currentTimeMillis(),
        ): EffectiveAccess {
            if (LicensingConstants.isAdminEmail(userEmail)) {
                return EffectiveAccess(
                    allowed = true,
                    isAdmin = true,
                    lockDisabled = !config.lockEnabled,
                    suspended = false,
                    isTrial = false,
                    plan = LicensePlan.LIFETIME,
                    expiresAtMillis = 0L,
                    source = "admin",
                    deviceId = deviceId,
                    cloudStatus = "active",
                    whatsappNumber = config.whatsappNumber,
                )
            }
            if (!config.lockEnabled) {
                return EffectiveAccess(
                    allowed = true,
                    isAdmin = false,
                    lockDisabled = true,
                    suspended = false,
                    isTrial = false,
                    plan = LicensePlan.LIFETIME,
                    expiresAtMillis = 0L,
                    source = "disabled",
                    deviceId = deviceId,
                    cloudStatus = cloudLicense?.status ?: "active",
                    whatsappNumber = config.whatsappNumber,
                )
            }
            if (cloudLicense?.isSuspended == true) {
                return EffectiveAccess(
                    allowed = false,
                    isAdmin = false,
                    lockDisabled = false,
                    suspended = true,
                    isTrial = false,
                    plan = cloudLicense.planEnum,
                    expiresAtMillis = cloudLicense.expiresAtMillis,
                    source = "cloud",
                    deviceId = deviceId,
                    cloudStatus = "suspended",
                    whatsappNumber = config.whatsappNumber,
                )
            }
            if (cloudLicense != null && (cloudLicense.isLifetimeActive || (cloudLicense.status == "active" && cloudLicense.expiresAtMillis > nowMillis))) {
                return EffectiveAccess(
                    allowed = true,
                    isAdmin = false,
                    lockDisabled = false,
                    suspended = false,
                    isTrial = false,
                    plan = cloudLicense.planEnum,
                    expiresAtMillis = cloudLicense.expiresAtMillis,
                    source = "cloud",
                    deviceId = deviceId,
                    cloudStatus = "active",
                    whatsappNumber = config.whatsappNumber,
                )
            }
            if (localStatus.active) {
                return EffectiveAccess(
                    allowed = true,
                    isAdmin = false,
                    lockDisabled = false,
                    suspended = false,
                    isTrial = false,
                    plan = localStatus.planEnum,
                    expiresAtMillis = localStatus.expiresAtMillis,
                    source = "local",
                    deviceId = deviceId,
                    cloudStatus = cloudLicense?.status ?: "local",
                    whatsappNumber = config.whatsappNumber,
                )
            }
            if (cloudLicense != null && cloudLicense.status == "trial") {
                val activeTrial = cloudLicense.expiresAtMillis > nowMillis
                return EffectiveAccess(
                    allowed = activeTrial,
                    isAdmin = false,
                    lockDisabled = false,
                    suspended = false,
                    isTrial = activeTrial,
                    plan = config.defaultPlanEnum,
                    expiresAtMillis = cloudLicense.expiresAtMillis,
                    source = if (activeTrial) "trial" else "none",
                    deviceId = deviceId,
                    cloudStatus = "trial",
                    whatsappNumber = config.whatsappNumber,
                )
            }
            if (cloudLicense == null && localStatus.trialExpiresAtMillis > nowMillis) {
                return EffectiveAccess(
                    allowed = true,
                    isAdmin = false,
                    lockDisabled = false,
                    suspended = false,
                    isTrial = true,
                    plan = config.defaultPlanEnum,
                    expiresAtMillis = localStatus.trialExpiresAtMillis,
                    source = "trial",
                    deviceId = deviceId,
                    cloudStatus = "trial",
                    whatsappNumber = config.whatsappNumber,
                )
            }
            return EffectiveAccess(
                allowed = false,
                isAdmin = false,
                lockDisabled = false,
                suspended = false,
                isTrial = false,
                plan = cloudLicense?.planEnum ?: config.defaultPlanEnum,
                expiresAtMillis = maxOf(cloudLicense?.expiresAtMillis ?: 0L, localStatus.expiresAtMillis, localStatus.trialExpiresAtMillis),
                source = "none",
                deviceId = deviceId,
                cloudStatus = cloudLicense?.status ?: "pending",
                whatsappNumber = config.whatsappNumber,
            )
        }
    }
}

data class ResetPinState(
    val pinHash: String = "",
) {
    val hasPin: Boolean get() = pinHash.length == 64
}

data class PendingRegistration(
    val shopName: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val email: String = "",
    val passwordHash: String = "",
) {
    val isComplete: Boolean
        get() = shopName.isNotBlank() && ownerName.isNotBlank() && phone.isNotBlank() && email.isNotBlank()
}

data class SavedAccountCredential(
    val uid: String,
    val username: String,
    val passwordHash: String,
    val shopName: String = "",
    val phone: String = "",
    val email: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

class ActivationPreferences(private val context: Context) {
    private val expiresKey = longPreferencesKey("activation_expires_at")
    private val activatedAtKey = longPreferencesKey("activation_started_at")
    private val planKey = stringPreferencesKey("activation_plan")
    private val trialExpiresAtKey = longPreferencesKey("trial_expires_at")
    private val fallbackDeviceIdKey = stringPreferencesKey("device_fallback_id")
    private val resetPinHashKey = stringPreferencesKey("reset_pin_hash")
    private val pendingShopNameKey = stringPreferencesKey("pending_reg_shop_name")
    private val pendingOwnerNameKey = stringPreferencesKey("pending_reg_owner_name")
    private val pendingPhoneKey = stringPreferencesKey("pending_reg_phone")
    private val pendingEmailKey = stringPreferencesKey("pending_reg_email")
    private val pendingPasswordHashKey = stringPreferencesKey("pending_reg_password_hash")
    private val completedRegUidsKey = stringPreferencesKey("completed_reg_uids")
    private val savedAccountsJsonKey = stringPreferencesKey("saved_account_credentials_json")
    private val sessionUnlockedKey = booleanPreferencesKey("app_session_unlocked")
    private val biometricLoginEnabledKey = booleanPreferencesKey("biometric_login_enabled")

    val appSessionUnlocked: Flow<Boolean> = context.activationDataStore.data.map { prefs ->
        prefs[sessionUnlockedKey] ?: true
    }

    suspend fun isAppSessionUnlocked(): Boolean =
        context.activationDataStore.data.first()[sessionUnlockedKey] ?: true

    suspend fun setAppSessionUnlocked(unlocked: Boolean) {
        context.activationDataStore.edit { prefs ->
            prefs[sessionUnlockedKey] = unlocked
        }
    }

    val biometricLoginEnabled: Flow<Boolean> = context.activationDataStore.data.map { prefs ->
        prefs[biometricLoginEnabledKey] ?: false
    }

    suspend fun isBiometricLoginEnabled(): Boolean =
        context.activationDataStore.data.first()[biometricLoginEnabledKey] ?: false

    suspend fun setBiometricLoginEnabled(enabled: Boolean) {
        context.activationDataStore.edit { prefs ->
            prefs[biometricLoginEnabledKey] = enabled
        }
    }

    val savedAccounts: Flow<List<SavedAccountCredential>> = context.activationDataStore.data.map { prefs ->
        parseSavedAccounts(prefs[savedAccountsJsonKey].orEmpty())
    }

    suspend fun saveAccountCredential(
        uid: String,
        username: String,
        passwordHash: String,
        shopName: String = "",
        phone: String = "",
        email: String = "",
    ) {
        val cleanUid = uid.trim()
        val cleanUser = username.trim()
        if (cleanUid.isEmpty() || cleanUser.isEmpty()) return
        context.activationDataStore.edit { prefs ->
            val list = parseSavedAccounts(prefs[savedAccountsJsonKey].orEmpty()).toMutableList()
            val existing = list.firstOrNull { it.uid == cleanUid }
            val resolvedHash = passwordHash.ifBlank { existing?.passwordHash.orEmpty() }
            list.removeAll { it.uid == cleanUid }
            list.add(
                0,
                SavedAccountCredential(
                    uid = cleanUid,
                    username = cleanUser,
                    passwordHash = resolvedHash,
                    shopName = shopName.trim().ifBlank { existing?.shopName.orEmpty() },
                    phone = phone.trim().ifBlank { existing?.phone.orEmpty() },
                    email = email.trim().ifBlank { existing?.email.orEmpty() },
                    updatedAtMillis = System.currentTimeMillis(),
                ),
            )
            prefs[savedAccountsJsonKey] = serializeSavedAccounts(list)
        }
    }

    suspend fun verifyLocalAccountCredential(usernameInput: String, passwordInput: String): SavedAccountCredential? {
        val cleanUser = usernameInput.trim()
        val cleanPass = passwordInput.trim()
        if (cleanUser.isEmpty() || cleanPass.isEmpty()) return null
        val inputHash = LicensingConstants.sha256Hex(cleanPass)
        val accounts = savedAccounts.first()
        return accounts.firstOrNull { acc ->
            (acc.username.equals(cleanUser, ignoreCase = true) ||
                (acc.email.isNotBlank() && acc.email.equals(cleanUser, ignoreCase = true))) &&
                acc.passwordHash == inputHash
        }
    }

    suspend fun getSavedAccountByUid(uid: String): SavedAccountCredential? {
        val clean = uid.trim()
        if (clean.isEmpty()) return null
        return savedAccounts.first().firstOrNull { it.uid == clean }
    }

    val status: Flow<ActivationStatus> = context.activationDataStore.data.map { prefs ->
        ActivationStatus(
            expiresAtMillis = prefs[expiresKey] ?: 0L,
            lastActivatedAtMillis = prefs[activatedAtKey] ?: 0L,
            plan = prefs[planKey] ?: LicensePlan.MONTHLY.id,
            trialExpiresAtMillis = prefs[trialExpiresAtKey] ?: 0L,
        )
    }

    val resetPinState: Flow<ResetPinState> = context.activationDataStore.data.map { prefs ->
        ResetPinState(
            pinHash = prefs[resetPinHashKey].orEmpty(),
        )
    }

    suspend fun saveResetPin(pin: String) {
        val cleanPin = pin.trim()
        require(cleanPin.length in 4..6 && cleanPin.all { it.isDigit() }) {
            "الرقم السري يجب أن يتكون من 4 إلى 6 أرقام"
        }
        context.activationDataStore.edit { prefs ->
            prefs[resetPinHashKey] = LicensingConstants.sha256Hex(cleanPin)
        }
    }

    suspend fun verifyResetPin(input: String): Boolean {
        val clean = input.trim()
        if (clean.isEmpty()) return false
        val prefs = context.activationDataStore.data.first()
        val storedHash = prefs[resetPinHashKey].orEmpty()
        if (storedHash.length != 64) return false
        return LicensingConstants.sha256Hex(clean) == storedHash
    }

    suspend fun savePendingRegistration(
        shopName: String,
        ownerName: String,
        phone: String,
        email: String,
        passwordHash: String = "",
    ) {
        context.activationDataStore.edit { prefs ->
            prefs[pendingShopNameKey] = shopName.trim().take(80)
            prefs[pendingOwnerNameKey] = ownerName.trim().take(80)
            prefs[pendingPhoneKey] = phone.trim().take(30)
            prefs[pendingEmailKey] = email.trim().take(160)
            if (passwordHash.isNotBlank()) {
                prefs[pendingPasswordHashKey] = passwordHash
            } else {
                prefs.remove(pendingPasswordHashKey)
            }
        }
    }

    suspend fun getPendingRegistration(): PendingRegistration? {
        val prefs = context.activationDataStore.data.first()
        val reg = PendingRegistration(
            shopName = prefs[pendingShopNameKey].orEmpty(),
            ownerName = prefs[pendingOwnerNameKey].orEmpty(),
            phone = prefs[pendingPhoneKey].orEmpty(),
            email = prefs[pendingEmailKey].orEmpty(),
            passwordHash = prefs[pendingPasswordHashKey].orEmpty(),
        )
        return reg.takeIf { it.isComplete }
    }

    suspend fun clearPendingRegistration() {
        context.activationDataStore.edit { prefs ->
            prefs.remove(pendingShopNameKey)
            prefs.remove(pendingOwnerNameKey)
            prefs.remove(pendingPhoneKey)
            prefs.remove(pendingEmailKey)
            prefs.remove(pendingPasswordHashKey)
        }
    }

    suspend fun isRegistrationCompleted(uid: String): Boolean {
        val clean = uid.trim()
        if (clean.isEmpty()) return false
        val prefs = context.activationDataStore.data.first()
        return prefs[completedRegUidsKey].orEmpty()
            .split(',')
            .any { it == clean }
    }

    suspend fun markRegistrationCompleted(uid: String) {
        val clean = uid.trim()
        if (clean.isEmpty()) return
        context.activationDataStore.edit { prefs ->
            val current = prefs[completedRegUidsKey].orEmpty()
                .split(',')
                .filter { it.isNotBlank() }
                .toMutableSet()
            current.add(clean)
            prefs[completedRegUidsKey] = current.joinToString(",")
        }
    }

    private fun parseSavedAccounts(raw: String): List<SavedAccountCredential> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val uid = obj.optString("uid").trim()
                    val username = obj.optString("username").trim()
                    val hash = obj.optString("passwordHash").trim()
                    if (uid.isNotEmpty() && username.isNotEmpty() && hash.length == 64) {
                        add(
                            SavedAccountCredential(
                                uid = uid,
                                username = username,
                                passwordHash = hash,
                                shopName = obj.optString("shopName").trim(),
                                phone = obj.optString("phone").trim(),
                                email = obj.optString("email").trim(),
                                updatedAtMillis = obj.optLong("updatedAtMillis", 0L),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeSavedAccounts(list: List<SavedAccountCredential>): String {
        val arr = JSONArray()
        list.take(12).forEach { acc ->
            arr.put(
                JSONObject().apply {
                    put("uid", acc.uid)
                    put("username", acc.username)
                    put("passwordHash", acc.passwordHash)
                    put("shopName", acc.shopName)
                    put("phone", acc.phone)
                    put("email", acc.email)
                    put("updatedAtMillis", acc.updatedAtMillis)
                },
            )
        }
        return arr.toString()
    }

    suspend fun ensureLocalTrialStarted(): Long {
        val prefs = context.activationDataStore.data.first()
        val existing = prefs[trialExpiresAtKey] ?: 0L
        if (existing > 0L) return existing
        val created = System.currentTimeMillis() + LicensingConstants.TRIAL_MS
        context.activationDataStore.edit { it[trialExpiresAtKey] = created }
        return created
    }

    @SuppressLint("HardwareIds")
    suspend fun getOrCreateDeviceId(): String {
        val rawAndroidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().trim()
        val seed = if (rawAndroidId.isNotBlank() && rawAndroidId != "9774d56d682e549c") {
            "gaza_cashier:$rawAndroidId"
        } else {
            val prefs = context.activationDataStore.data.first()
            val saved = prefs[fallbackDeviceIdKey]
            if (!saved.isNullOrBlank()) {
                "gaza_cashier:$saved"
            } else {
                val created = UUID.randomUUID().toString()
                context.activationDataStore.edit { it[fallbackDeviceIdKey] = created }
                "gaza_cashier:$created"
            }
        }
        val hex = LicensingConstants.sha256Hex(seed).uppercase().take(8)
        return "GZ-${hex.substring(0, 4)}-${hex.substring(4, 8)}"
    }

    fun verifyCodeAgainstHash(input: String, expectedHash: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || expectedHash.length != 64) return false
        return LicensingConstants.sha256Hex(trimmed) == expectedHash
    }

    suspend fun activateWithPlan(plan: LicensePlan, explicitExpiryMillis: Long? = null) {
        val now = System.currentTimeMillis()
        context.activationDataStore.edit { prefs ->
            prefs[activatedAtKey] = now
            prefs[planKey] = plan.id
            if (plan == LicensePlan.LIFETIME) {
                prefs[expiresKey] = 0L
            } else if (explicitExpiryMillis != null && explicitExpiryMillis > now) {
                prefs[expiresKey] = explicitExpiryMillis
            } else {
                val currentExp = prefs[expiresKey] ?: 0L
                val base = if (currentExp > now) currentExp else now
                prefs[expiresKey] = base + plan.days * LicensingConstants.DAY_MS
            }
        }
    }

    suspend fun clearLocalActivation() {
        context.activationDataStore.edit { prefs ->
            prefs[expiresKey] = 0L
            prefs[activatedAtKey] = 0L
            prefs[planKey] = LicensePlan.MONTHLY.id
        }
    }

    suspend fun activateWithCode(
        input: String,
        expectedHash: String = LicensingConstants.DEFAULT_MASTER_HASH,
        plan: LicensePlan = LicensePlan.MONTHLY,
    ): Boolean {
        if (!verifyCodeAgainstHash(input, expectedHash)) return false
        activateWithPlan(plan)
        return true
    }
}
