package com.example.auth

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.provider.Settings
import androidx.core.content.ContextCompat

data class DeviceAuthCapabilities(
    val hasBiometric: Boolean,
    val hasDeviceCredential: Boolean,
    val statusLabel: String,
    val buttonLabel: String,
) {
    val canAuthenticate: Boolean
        get() = hasBiometric || hasDeviceCredential

    companion object {
        val Default = DeviceAuthCapabilities(
            hasBiometric = false,
            hasDeviceCredential = false,
            statusLabel = "جاري فحص البصمة وقفل الشاشة...",
            buttonLabel = "الدخول بالبصمة أو الرمز / النمط",
        )
    }
}

@Suppress("DEPRECATION")
private fun isKeyguardLockedSecure(km: KeyguardManager?): Boolean {
    if (km == null) return false
    return runCatching { km.isDeviceSecure || km.isKeyguardSecure }.getOrDefault(false)
}

@Suppress("DEPRECATION")
fun getDeviceAuthCapabilities(context: Context): DeviceAuthCapabilities {
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    var hasDeviceCredential = isKeyguardLockedSecure(km)

    val hasBiometric = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val biometricManager = context.getSystemService(BiometricManager::class.java)
        val canWeak = runCatching {
            biometricManager?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
        val canStrong = runCatching {
            biometricManager?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
        val canCred = runCatching {
            biometricManager?.canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL) ==
                BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
        if (canCred) {
            hasDeviceCredential = true
        }
        canWeak || canStrong
    } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
        val biometricManager = context.getSystemService(BiometricManager::class.java)
        runCatching {
            biometricManager?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
    } else {
        false
    }

    val statusLabel = when {
        hasBiometric && hasDeviceCredential -> "البصمة والرمز أو النمط المسجّلة جاهزة"
        hasBiometric -> "البصمة المسجّلة على الجوال جاهزة"
        hasDeviceCredential -> "رمز أو نمط قفل الجوال المسجّل جاهز"
        else -> "لم يتم تسجيل بصمة أو قفل شاشة في إعدادات الجوال"
    }

    val buttonLabel = when {
        hasBiometric && hasDeviceCredential -> "الدخول بالبصمة أو الرمز / النمط"
        hasBiometric -> "الدخول بالبصمة المسجّلة"
        hasDeviceCredential -> "الدخول برمز أو نمط الجوال"
        else -> "الدخول بالبصمة أو الرمز / النمط"
    }

    return DeviceAuthCapabilities(
        hasBiometric = hasBiometric,
        hasDeviceCredential = hasDeviceCredential,
        statusLabel = statusLabel,
        buttonLabel = buttonLabel,
    )
}

fun openDeviceSecuritySettings(context: Context) {
    val candidates = listOf(
        Intent(Settings.ACTION_SECURITY_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
    )
    for (intent in candidates) {
        val launched = runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) return
    }
}

fun isDeviceCredentialAvailable(context: Context): Boolean {
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
    return isKeyguardLockedSecure(km)
}

@Suppress("DEPRECATION")
fun createDeviceCredentialIntent(
    context: Context,
    title: String,
    subtitle: String,
): Intent? {
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return null
    if (!isKeyguardLockedSecure(km)) return null
    return runCatching { km.createConfirmDeviceCredentialIntent(title, subtitle) }.getOrNull()
}

/**
 * Authenticates the user using Android's native BiometricPrompt (fingerprint / face unlock)
 * or device credential (PIN / pattern / password).
 * Works directly with ComponentActivity on API 24–37+ with no extra dependencies.
 */
@Suppress("DEPRECATION")
fun authenticateWithBiometricOrDeviceLock(
    activity: Activity,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onCancel: () -> Unit,
    onError: (String) -> Unit,
    onFallbackDeviceCredential: () -> Unit,
) {
    val caps = getDeviceAuthCapabilities(activity)
    val isDeviceSecure = caps.hasDeviceCredential

    if (!caps.canAuthenticate) {
        onError("لم يتم تفعيل البصمة أو رمز/نمط قفل الشاشة على هذا الجهاز.")
        return
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val authenticators = when {
            caps.hasBiometric && caps.hasDeviceCredential ->
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            caps.hasDeviceCredential ->
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            else ->
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        }

        try {
            val builder = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(authenticators)

            val executor = ContextCompat.getMainExecutor(activity)
            if (!caps.hasDeviceCredential) {
                builder.setNegativeButton("إلغاء", executor) { _, _ -> onCancel() }
            }

            val prompt = builder.build()
            prompt.authenticate(
                CancellationSignal(),
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        when (errorCode) {
                            BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED,
                            BiometricPrompt.BIOMETRIC_ERROR_CANCELED -> onCancel()
                            BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS,
                            BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT,
                            BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                                if (isDeviceSecure) {
                                    onFallbackDeviceCredential()
                                } else {
                                    onError("البصمة غير متوفرة حالياً على هذا الجوال.")
                                }
                            }
                            else -> onError(
                                errString?.toString()?.takeIf { it.isNotBlank() }
                                    ?: "تعذّر التحقق بالبصمة أو رمز الجوال."
                            )
                        }
                    }

                    override fun onAuthenticationFailed() {
                        // System prompt remains visible and lets the user retry.
                    }
                },
            )
        } catch (_: Exception) {
            if (isDeviceSecure) {
                onFallbackDeviceCredential()
            } else {
                onError("تعذّر فتح نافذة البصمة أو رمز الجوال.")
            }
        }
        return
    }

    if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
        if (!isDeviceSecure) {
            onError("لم يتم تفعيل البصمة أو رمز قفل الشاشة على هذا الجوال.")
            return
        }
        try {
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setDeviceCredentialAllowed(true)
                .build()

            val executor = ContextCompat.getMainExecutor(activity)
            prompt.authenticate(
                CancellationSignal(),
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        when (errorCode) {
                            BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED,
                            BiometricPrompt.BIOMETRIC_ERROR_CANCELED -> onCancel()
                            else -> onFallbackDeviceCredential()
                        }
                    }
                },
            )
        } catch (_: Exception) {
            onFallbackDeviceCredential()
        }
        return
    }

    // API 24–28 fallback: native KeyguardManager device credential confirmation
    if (isDeviceSecure) {
        onFallbackDeviceCredential()
    } else {
        onError("لم يتم تفعيل رمز قفل الشاشة على هذا الجوال.")
    }
}
