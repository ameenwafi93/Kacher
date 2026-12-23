package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyArabicError(error: Throwable): String {
    val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val msg = firestoreError?.message ?: error.message.orEmpty()
    val isSignedIn = try {
        FirebaseAuth.getInstance().currentUser != null
    } catch (_: Exception) {
        false
    }
    return when {
        msg.contains("must be signed in", ignoreCase = true) ->
            "يرجى تسجيل الدخول بحساب Google أولاً."
        firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            if (!isSignedIn) {
                "تعذّر الوصول إلى البيانات. يرجى تسجيل الدخول بحساب Google أولاً."
            } else {
                "رفضت قاعدة البيانات العملية بسبب قيود الصلاحيات. يرجى المحاولة مرة أخرى."
            }
        firestoreError?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
            msg.contains("offline", ignoreCase = true) ->
            "لا يوجد اتصال بالإنترنت حالياً. ستُحفظ التغييرات عند عودة الاتصال."
        msg.contains("Quota exceeded", ignoreCase = true) ->
            "تم الوصول إلى الحد اليومي للبيانات. يُعاد التصفير غداً."
        else -> msg.ifBlank { "حدث خطأ غير متوقع. يرجى المحاولة مرة أخرى." }
    }
}
