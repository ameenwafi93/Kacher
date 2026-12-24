package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.security.MessageDigest

private const val EXPECTED_GOOGLE_SHA1 = "8E:93:FD:82:57:23:2C:24:14:77:C1:01:5D:18:8C:D8:CF:BE:7F:43"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DEPRECATION")
fun getAppSigningSha1(context: Context): String? = runCatching {
    val pkg = context.packageName
    val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = context.packageManager.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
        val signingInfo = info.signingInfo ?: return null
        if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
    } else {
        context.packageManager.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures
    }
    val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
    val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
    digest.joinToString(":") { "%02X".format(it) }
}.getOrNull()

private fun isCancellationLikelyError(rawMessage: String): Boolean {
    val lower = rawMessage.lowercase()
    return lower.contains("28444") ||
        lower.contains("28436") ||
        lower.contains("developer") ||
        lower.contains("not set up") ||
        lower.contains("disabled") ||
        lower.contains("reauth") ||
        lower.contains("failed") ||
        lower.contains("error") ||
        lower.contains("signature") ||
        lower.contains("sha") ||
        lower.contains("oauth")
}

private fun friendlyGoogleAuthError(e: Exception, appSha1: String?): String {
    val raw = when (e) {
        is GetCredentialException -> "${e.errorMessage ?: e.localizedMessage.orEmpty()}".trim()
        else -> e.localizedMessage.orEmpty().trim()
    }
    val shaMismatch = !appSha1.isNullOrBlank() && !appSha1.equals(EXPECTED_GOOGLE_SHA1, ignoreCase = true)
    return when {
        shaMismatch ->
            "توقيع نسخة APK المثبّتة غير مطابق لإعدادات Google.\nالمتوقع: $EXPECTED_GOOGLE_SHA1\nالحالي: $appSha1"
        e is NoCredentialException ->
            "لم يتم العثور على حساب Google جاهز على هذا الجهاز. تأكد من إضافة حساب Google في إعدادات الهاتف."
        e is FirebaseNetworkException || raw.contains("network", ignoreCase = true) ->
            "تعذّر الاتصال بالإنترنت لإكمال الدخول. تحقق من الشبكة وحاول مجدداً."
        raw.contains("28444") || raw.contains("10:") || raw.contains("DEVELOPER_ERROR", ignoreCase = true) ->
            "خطأ في ربط التطبيق مع Google (SHA-1). ${appSha1?.let { "التوقيع الحالي: $it" }.orEmpty()}"
        raw.contains("12500") || raw.contains("12501") ->
            "تعذّر إكمال الدخول بحساب Google. تأكد من تحديث خدمات Google Play."
        raw.isNotBlank() -> raw
        else -> "فشل تسجيل الدخول عبر Google."
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                withTimeout(20_000L) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
                withContext(Dispatchers.Main) {
                    onAuthSuccess()
                }
            } else {
                withContext(Dispatchers.Main) {
                    onUnauthenticated()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            withContext(Dispatchers.Main) {
                onUnauthenticated()
            }
        }
    }
}

private suspend fun signInWithGoogleCredential(
    activity: Activity,
    credentialManager: CredentialManager,
    request: GetCredentialRequest,
): String? {
    val cred = credentialManager.getCredential(activity, request).credential
    val isGoogleToken = cred is CustomCredential &&
        (cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL || cred.type.contains("GOOGLE_ID_TOKEN"))
    if (!isGoogleToken) {
        return "نوع بيانات الدخول غير مدعوم (${cred.type})."
    }
    val token = GoogleIdTokenCredential.createFrom((cred as CustomCredential).data).idToken
    withTimeout(20_000L) {
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
    }
    return null
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("تعذّر فتح نافذة تسجيل الدخول.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("إعدادات تسجيل الدخول غير مكتملة.")
        return
    }
    val appSha1 = getAppSigningSha1(activity)
    val shaMismatch = !appSha1.isNullOrBlank() && !appSha1.equals(EXPECTED_GOOGLE_SHA1, ignoreCase = true)

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val err = signInWithGoogleCredential(activity, credentialManager, primaryRequest)
            withContext(Dispatchers.Main) {
                if (err == null) onAuthSuccess() else onAuthError(err)
            }
        } catch (e: GetCredentialCancellationException) {
            val raw = (e.errorMessage ?: e.localizedMessage)?.toString().orEmpty().trim()
            Log.w("Auth", "Google Sign-In cancelled/error: raw='$raw' sha1='$appSha1'", e)
            withContext(Dispatchers.Main) {
                when {
                    shaMismatch -> onAuthError(
                        "توقيع نسخة APK المثبّتة غير مطابق لإعدادات Google.\nالمتوقع: $EXPECTED_GOOGLE_SHA1\nالحالي: $appSha1"
                    )
                    isCancellationLikelyError(raw) -> onAuthError(
                        "فشل التحقق من Google: $raw" + (appSha1?.let { "\nSHA-1: $it" }.orEmpty())
                    )
                    else -> onAuthCancelled()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Primary Google Sign-In failed, trying GetGoogleIdOption fallback: ${e.message}", e)
            // Fallback for devices (e.g. some HyperOS/MIUI builds) where GetSignInWithGoogleOption fails
            val fallbackOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(false)
                .build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(fallbackOption)
                .build()
            try {
                val err = signInWithGoogleCredential(activity, credentialManager, fallbackRequest)
                withContext(Dispatchers.Main) {
                    if (err == null) onAuthSuccess() else onAuthError(err)
                }
            } catch (fallbackCancel: GetCredentialCancellationException) {
                val raw = (fallbackCancel.errorMessage ?: fallbackCancel.localizedMessage)?.toString().orEmpty().trim()
                withContext(Dispatchers.Main) {
                    when {
                        shaMismatch || isCancellationLikelyError(raw) ->
                            onAuthError(friendlyGoogleAuthError(fallbackCancel, appSha1))
                        else -> onAuthCancelled()
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (fallbackErr: Exception) {
                Log.e("Auth", "Google Sign-In fallback also failed (sha1=$appSha1)", fallbackErr)
                val msg = friendlyGoogleAuthError(fallbackErr, appSha1)
                withContext(Dispatchers.Main) {
                    onAuthError(msg)
                }
            }
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                withContext(Dispatchers.Main) {
                    onSignOutComplete()
                }
            }
        }
    }
}
