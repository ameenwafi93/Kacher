package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EffectiveAccess
import com.example.data.LicensingConstants
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.copyPlainText
import com.example.ui.theme.DaftarThemeTokens
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ActivationScreen(
    access: EffectiveAccess,
    userEmail: String?,
    onActivateCode: suspend (String) -> String?, // returns null on success, or Arabic error message
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = DaftarThemeTokens.colors
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var userWhatsApp by remember { mutableStateOf("") }
    var showCode by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    val expiredBefore = access.expiresAtMillis > 0L
    val expiredDateText = remember(access.expiresAtMillis) {
        if (access.expiresAtMillis > 0L) {
            SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(Date(access.expiresAtMillis))
        } else ""
    }

    val submit: () -> Unit = {
        if (code.isBlank()) {
            errorMsg = "يرجى إدخال كود التفعيل"
        } else {
            submitting = true
            errorMsg = null
            infoMsg = null
            scope.launch {
                val err = onActivateCode(code)
                submitting = false
                if (err != null) {
                    errorMsg = err
                }
            }
        }
    }

    val requestText = buildString {
        appendLine("السلام عليكم، أرغب في تفعيل تطبيق كاشير غزة برو.")
        appendLine("رقم الجهاز: ${access.deviceId}")
        val cleanWa = userWhatsApp.trim()
        if (cleanWa.isNotBlank()) {
            appendLine("رقم الواتساب: $cleanWa")
        }
    }.trim()
    val targetSupportWhatsApp = access.whatsappNumber.ifBlank { LicensingConstants.SUPPORT_WHATSAPP_NUMBER }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (access.suspended) tokens.bad else MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.LockClock,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "كاشير غزة برو",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                StatusPill(
                    text = when {
                        access.suspended -> "الحساب موقوف من الإدارة"
                        access.cloudStatus == "trial" && !access.allowed -> "انتهت الفترة التجريبية (7 أيام)"
                        expiredBefore -> "منتهي الصلاحية ($expiredDateText)"
                        else -> "بانتظار التفعيل"
                    },
                    tone = when {
                        access.suspended || access.cloudStatus == "trial" || expiredBefore -> PillTone.BAD
                        else -> PillTone.WARN
                    },
                )
            }

            // Device ID card with copy & WhatsApp activation request
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, tokens.line),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Smartphone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "رقم الجهاز الخاص بك",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surface2,
                        border = BorderStroke(1.dp, tokens.line),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = access.deviceId.ifBlank { "—" },
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(
                                onClick = {
                                    copyPlainText(context, "device_id", access.deviceId)
                                    infoMsg = "تم نسخ رقم الجهاز"
                                },
                                modifier = Modifier.testTag("copy_device_id_button"),
                            ) {
                                Icon(
                                    Icons.Outlined.ContentCopy,
                                    contentDescription = "نسخ رقم الجهاز",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = userWhatsApp,
                        onValueChange = { userWhatsApp = it },
                        label = { Text("رقم الواتساب الخاص بك (للتواصل)") },
                        placeholder = { Text("+972 5X XXX XXXX") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done,
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activation_whatsapp_input"),
                    )

                    Button(
                        onClick = { openWhatsAppActivationRequest(context, targetSupportWhatsApp, requestText) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("whatsapp_request_activation_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1F8F51),
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("طلب التفعيل عبر واتساب", fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "أرسل رقم الجهاز عبر واتساب — وبمجرد تفعيل حسابك من الإدارة سيُفتح التطبيق تلقائياً.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Code entry card (works with single-use/device-bound cloud codes & master code)
            if (!access.suspended) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, tokens.line),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "لديك كود تفعيل؟",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        OutlinedTextField(
                            value = code,
                            onValueChange = {
                                code = it
                                errorMsg = null
                                infoMsg = null
                            },
                            label = { Text("كود التفعيل") },
                            placeholder = { Text("مثال: GZ-XXXX-XXXX") },
                            leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showCode = !showCode }) {
                                    Icon(
                                        imageVector = if (showCode) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (showCode) "إخفاء الكود" else "إظهار الكود",
                                    )
                                }
                            },
                            visualTransformation = if (showCode) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { submit() }),
                            singleLine = true,
                            isError = errorMsg != null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("activation_code_input"),
                        )

                        Button(
                            onClick = submit,
                            enabled = !submitting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("activate_app_button"),
                        ) {
                            Text(
                                text = if (submitting) "جاري التحقق..." else "تفعيل البرنامج",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (errorMsg != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.badSoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMsg ?: "",
                        color = tokens.bad,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (infoMsg != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.goodSoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = infoMsg ?: "",
                        color = tokens.good,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (!userEmail.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(userEmail, style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                    TextButton(onClick = onSignOut) {
                        Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تبديل الحساب", style = MaterialTheme.typography.labelSmall)
                    }
                }
            } else {
                OutlinedButton(onClick = onSignOut, shape = RoundedCornerShape(10.dp)) {
                    Text("تسجيل الخروج")
                }
            }
        }
    }
}

internal fun openWhatsAppActivationRequest(context: Context, whatsappNumber: String, message: String) {
    val cleanNumber = whatsappNumber.filter { it.isDigit() }
    val encoded = try {
        URLEncoder.encode(message, "UTF-8")
    } catch (_: Exception) {
        message
    }
    try {
        if (cleanNumber.isNotBlank()) {
            val uri = Uri.parse("https://wa.me/$cleanNumber?text=$encoded")
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                setPackage("com.whatsapp")
            }
            context.startActivity(sendIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    } catch (_: Exception) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        runCatching {
            context.startActivity(Intent.createChooser(fallback, "إرسال طلب التفعيل").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
