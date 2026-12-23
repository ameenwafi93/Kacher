package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.ActivationPreferences
import com.example.data.EffectiveAccess
import com.example.data.LicensingConstants
import com.example.data.LicensingRepository
import com.example.data.ResetPinState
import com.example.ui.components.copyPlainText
import com.example.ui.theme.DaftarThemeTokens
import kotlinx.coroutines.launch

@Composable
fun ResetPinVerifyDialog(
    activationPrefs: ActivationPreferences,
    pinState: ResetPinState,
    onVerified: () -> Unit,
    onRequestAdminReplace: () -> Unit,
    onOpenSetup: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!checking) onDismiss() },
        title = {
            Text(
                text = if (pinState.hasPin) "الرقم السري لتصفير الحسابات" else "تعيين رقم سري للتصفير",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!pinState.hasPin) {
                    Text(
                        text = "لحماية بيانات متجرك، يجب تعيين رقم سري (4–6 أرقام) أولاً قبل استخدام خاصية تصفير الحسابات والبيانات.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )
                } else {
                    Text(
                        text = "أدخل الرقم السري لتصفير الحسابات للمتابعة. في حال نسيانه يمكن استبداله بكود من الإدارة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                                pin = it
                                errorMsg = null
                            }
                        },
                        label = { Text("الرقم السري (4–6 أرقام)") },
                        singleLine = true,
                        visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        trailingIcon = {
                            IconButton(onClick = { showPin = !showPin }) {
                                Icon(
                                    imageVector = if (showPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPin) "إخفاء الرقم السري" else "إظهار الرقم السري",
                                )
                            }
                        },
                        isError = errorMsg != null,
                        supportingText = errorMsg?.let { msg -> { Text(msg) } },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_pin_verify_input"),
                    )
                    TextButton(
                        onClick = onRequestAdminReplace,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reset_pin_forgot_admin_button"),
                    ) {
                        Text("نسيت الرقم السري؟ استبداله بكود من الإدارة")
                    }
                }
            }
        },
        confirmButton = {
            if (!pinState.hasPin) {
                Button(
                    onClick = onOpenSetup,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reset_pin_open_setup_button"),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("تعيين الرقم السري") }
            } else {
                Button(
                    onClick = {
                        checking = true
                        scope.launch {
                            val ok = activationPrefs.verifyResetPin(pin)
                            checking = false
                            if (ok) {
                                onVerified()
                            } else {
                                errorMsg = "الرقم السري غير صحيح"
                            }
                        }
                    },
                    enabled = pin.length >= 4 && !checking,
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.bad),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reset_pin_verify_confirm_button"),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("تحقق ومتابعة") }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !checking,
                modifier = Modifier.height(48.dp),
            ) { Text("إلغاء") }
        },
    )
}

@Composable
fun ResetPinSetupDialog(
    activationPrefs: ActivationPreferences,
    pinState: ResetPinState,
    onRequestAdminReplace: () -> Unit,
    onSaved: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val scope = rememberCoroutineScope()
    val hasExisting = pinState.hasPin
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = {
            Text(
                text = if (hasExisting) "تغيير الرقم السري للتصفير" else "تعيين الرقم السري للتصفير",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "يُستخدم هذا الرقم السري لحماية تصفير الحسابات والبيانات، وفي حال نسيانه يُستبدل بكود من الإدارة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                )
                if (hasExisting) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = {
                            if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                                currentPin = it
                                errorMsg = null
                            }
                        },
                        label = { Text("الرقم السري الحالي") },
                        singleLine = true,
                        visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        trailingIcon = {
                            IconButton(onClick = { showPin = !showPin }) {
                                Icon(
                                    imageVector = if (showPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPin) "إخفاء" else "إظهار",
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_pin_current_input"),
                    )
                }
                OutlinedTextField(
                    value = newPin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                            newPin = it
                            errorMsg = null
                        }
                    },
                    label = { Text("الرقم السري الجديد (4–6 أرقام)") },
                    singleLine = true,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    trailingIcon = if (!hasExisting) {
                        {
                            IconButton(onClick = { showPin = !showPin }) {
                                Icon(
                                    imageVector = if (showPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPin) "إخفاء" else "إظهار",
                                )
                            }
                        }
                    } else null,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_pin_new_input"),
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                            confirmPin = it
                            errorMsg = null
                        }
                    },
                    label = { Text("تأكيد الرقم السري الجديد") },
                    singleLine = true,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_pin_confirm_input"),
                )
                if (hasExisting) {
                    TextButton(
                        onClick = onRequestAdminReplace,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("نسيت الرقم الحالي؟ استبدله بكود من الإدارة")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        when {
                            hasExisting && !activationPrefs.verifyResetPin(currentPin) ->
                                errorMsg = "الرقم السري الحالي غير صحيح"
                            newPin.length !in 4..6 || !newPin.all { it.isDigit() } ->
                                errorMsg = "الرقم السري يجب أن يتكون من 4 إلى 6 أرقام"
                            newPin != confirmPin ->
                                errorMsg = "الرقمان غير متطابقين"
                            else -> {
                                saving = true
                                runCatching { activationPrefs.saveResetPin(newPin) }
                                    .onSuccess {
                                        saving = false
                                        onSaved(
                                            if (hasExisting) "تم تحديث الرقم السري لتصفير الحسابات"
                                            else "تم تعيين الرقم السري لتصفير الحسابات",
                                        )
                                    }
                                    .onFailure {
                                        saving = false
                                        errorMsg = it.message ?: "تعذّر حفظ الرقم السري"
                                    }
                            }
                        }
                    }
                },
                enabled = !saving,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("reset_pin_save_button"),
                shape = RoundedCornerShape(10.dp),
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !saving,
                modifier = Modifier.height(48.dp),
            ) { Text("إلغاء") }
        },
    )
}

@Composable
fun ResetPinAdminCodeReplaceDialog(
    activationPrefs: ActivationPreferences,
    licensingRepo: LicensingRepository,
    access: EffectiveAccess,
    shopPhone: String,
    onReplaced: () -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = DaftarThemeTokens.colors
    val scope = rememberCoroutineScope()

    var adminCode by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var showCode by remember { mutableStateOf(false) }
    var showPin by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }

    val targetSupportWa = access.whatsappNumber.ifBlank { LicensingConstants.SUPPORT_WHATSAPP_NUMBER }
    val requestMsg = buildString {
        appendLine("السلام عليكم، أرغب في كود استبدال الرقم السري لتصفير الحسابات في تطبيق كاشير غزة برو.")
        if (access.deviceId.isNotBlank()) {
            appendLine("رقم الجهاز: ${access.deviceId}")
        }
        if (shopPhone.isNotBlank()) {
            appendLine("رقم الواتساب: $shopPhone")
        }
    }.trim()

    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = { Text("استبدال الرقم السري بكود من الإدارة", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "أرسل رقم الجهاز للإدارة عبر واتساب للحصول على كود استبدال يُستخدم لمرة واحدة، ثم أدخله مع الرقم السري الجديد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                )

                if (access.deviceId.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.surface2,
                        border = BorderStroke(1.dp, tokens.line),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "الجهاز: ${access.deviceId}",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(
                                onClick = {
                                    copyPlainText(context, "device_id", access.deviceId)
                                    onNotify("تم نسخ رقم الجهاز")
                                },
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ رقم الجهاز", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Button(
                    onClick = { openWhatsAppActivationRequest(context, targetSupportWa, requestMsg) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_admin_whatsapp_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1F8F51),
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("طلب كود من الإدارة عبر واتساب", fontWeight = FontWeight.SemiBold)
                }

                HorizontalDivider(color = tokens.line, modifier = Modifier.padding(vertical = 2.dp))

                OutlinedTextField(
                    value = adminCode,
                    onValueChange = {
                        adminCode = it.uppercase()
                        errorMsg = null
                    },
                    label = { Text("كود الإدارة") },
                    placeholder = { Text("مثال: RST-XXXX-XXXX") },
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
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_admin_code_input"),
                )

                OutlinedTextField(
                    value = newPin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                            newPin = it
                            errorMsg = null
                        }
                    },
                    label = { Text("الرقم السري الجديد (4–6 أرقام)") },
                    singleLine = true,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                imageVector = if (showPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPin) "إخفاء" else "إظهار",
                            )
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_admin_new_pin_input"),
                )

                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                            confirmPin = it
                            errorMsg = null
                        }
                    },
                    label = { Text("تأكيد الرقم السري الجديد") },
                    singleLine = true,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_admin_confirm_pin_input"),
                )

                if (errorMsg != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = tokens.badSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMsg ?: "",
                            color = tokens.bad,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        adminCode.trim().length < 4 ->
                            errorMsg = "يرجى إدخال كود الإدارة الصحيح"
                        newPin.length !in 4..6 || !newPin.all { it.isDigit() } ->
                            errorMsg = "الرقم السري يجب أن يتكون من 4 إلى 6 أرقام"
                        newPin != confirmPin ->
                            errorMsg = "الرقمان السريان غير متطابقين"
                        else -> {
                            working = true
                            scope.launch {
                                val res = licensingRepo.tryRedeemResetPinCode(adminCode, access.deviceId)
                                res.onSuccess {
                                    runCatching { activationPrefs.saveResetPin(newPin) }
                                        .onSuccess {
                                            working = false
                                            onReplaced()
                                        }
                                        .onFailure {
                                            working = false
                                            errorMsg = it.message ?: "تعذّر حفظ الرقم السري الجديد"
                                        }
                                }.onFailure { err ->
                                    working = false
                                    errorMsg = err.message ?: "تعذّر التحقق من كود الإدارة"
                                }
                            }
                        }
                    }
                },
                enabled = !working,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("reset_admin_confirm_button"),
                shape = RoundedCornerShape(10.dp),
            ) { Text(if (working) "جاري التحقق..." else "تفعيل الرقم السري") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !working,
                modifier = Modifier.height(48.dp),
            ) { Text("إلغاء") }
        },
    )
}
