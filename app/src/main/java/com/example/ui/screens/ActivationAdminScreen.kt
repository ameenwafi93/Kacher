package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ActivationCodeRecord
import com.example.data.LicensePlan
import com.example.data.LicensingConfig
import com.example.data.LicensingConstants
import com.example.data.LicensingRepository
import com.example.data.ShopLicense
import com.example.data.friendlyArabicError
import com.example.ui.components.DaftarCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PillTone
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.StatusPill
import com.example.ui.components.copyPlainText
import com.example.ui.theme.DaftarThemeTokens
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminTab(val label: String) {
    SHOPS("المتاجر"),
    CODES("أكواد التفعيل"),
    SETTINGS("إعدادات القفل"),
}

@Composable
fun ActivationAdminScreen(
    licensingRepo: LicensingRepository,
    config: LicensingConfig,
    onNotify: (String) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    val licenses by remember(licensingRepo) { licensingRepo.observeAllLicenses() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val codes by remember(licensingRepo) { licensingRepo.observeAllCodes() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SegmentedTabs(
            items = AdminTab.entries,
            selected = AdminTab.entries[selectedTab],
            labelOf = { it.label },
            onSelect = { selectedTab = it.ordinal },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )

        when (AdminTab.entries[selectedTab]) {
            AdminTab.SHOPS -> AdminShopsTab(
                licenses = licenses,
                licensingRepo = licensingRepo,
                onNotify = onNotify,
            )
            AdminTab.CODES -> AdminCodesTab(
                codes = codes,
                licensingRepo = licensingRepo,
                onNotify = onNotify,
            )
            AdminTab.SETTINGS -> AdminConfigTab(
                config = config,
                licensingRepo = licensingRepo,
                onNotify = onNotify,
            )
        }
    }
}

@Composable
private fun AdminShopsTab(
    licenses: List<ShopLicense>,
    licensingRepo: LicensingRepository,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val tokens = DaftarThemeTokens.colors
    val scope = rememberCoroutineScope()
    var deleteTarget by remember { mutableStateOf<ShopLicense?>(null) }

    val activeCount = licenses.count { it.isActive }
    val trialCount = licenses.count { it.isTrialActive }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp, top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DaftarCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                    Text("حسابات مفعّلة", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                    Text("$activeCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = tokens.good)
                }
                DaftarCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                    Text("فترة تجريبية", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                    Text("$trialCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = tokens.warn)
                }
            }
        }

        if (licenses.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Storefront,
                    title = "لا توجد متاجر مسجلة بعد",
                    subtitle = "أي مستخدم يسجل دخوله بحساب Google سيظهر هنا تلقائياً لتفعيله أو إيقافه.",
                )
            }
        } else {
            items(licenses, key = { it.userId.ifBlank { it.id } }) { lic ->
                val expText = remember(lic.expiresAtMillis, lic.plan) {
                    when {
                        lic.planEnum == LicensePlan.LIFETIME && lic.status == "active" -> "مدى الحياة"
                        lic.expiresAtMillis > 0L -> SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(Date(lic.expiresAtMillis))
                        else -> "غير محدد"
                    }
                }
                DaftarCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = lic.shopName.ifBlank { "سوبر ماركت جديد" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            if (lic.ownerName.isNotBlank()) {
                                Text(
                                    text = "المستخدم: ${lic.ownerName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (lic.phone.isNotBlank()) {
                                Text(
                                    text = "الجوال: ${lic.phone}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.muted,
                                )
                            }
                            Text(lic.email.ifBlank { lic.userId.take(12) }, style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                        }
                        StatusPill(
                            text = when {
                                lic.isSuspended -> "موقوف"
                                lic.isLifetimeActive -> "دائم"
                                lic.isTimeActive -> "مفعّل (${lic.remainingDays}ي)"
                                lic.isTrialActive -> "تجريبي (${lic.remainingDays}ي)"
                                lic.isTrial -> "انتهى التجريبي"
                                lic.status == "pending" -> "بانتظار التفعيل"
                                else -> "منتهي"
                            },
                            tone = when {
                                lic.isSuspended -> PillTone.BAD
                                lic.isActive -> PillTone.GOOD
                                lic.isTrialActive -> PillTone.WARN
                                lic.status == "pending" -> PillTone.WARN
                                else -> PillTone.BAD
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("الجهاز:", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                            Text(lic.deviceId.ifBlank { "—" }, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            if (lic.deviceId.isNotBlank()) {
                                IconButton(onClick = {
                                    copyPlainText(context, "dev", lic.deviceId)
                                    onNotify("تم نسخ رقم الجهاز")
                                }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Text("الانتهاء: $expText", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = tokens.line)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    licensingRepo.adminSetLicenseStatus(lic, "active", LicensePlan.MONTHLY)
                                        .onSuccess { onNotify("تم التفعيل الشهري (+30 يوم)") }
                                        .onFailure { onNotify(friendlyArabicError(it)) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) { Text("شهري", style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    licensingRepo.adminSetLicenseStatus(lic, "active", LicensePlan.YEARLY)
                                        .onSuccess { onNotify("تم التفعيل السنوي (+365 يوم)") }
                                        .onFailure { onNotify(friendlyArabicError(it)) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) { Text("سنوي", style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    licensingRepo.adminSetLicenseStatus(lic, "active", LicensePlan.LIFETIME)
                                        .onSuccess { onNotify("تم التفعيل الدائم مدى الحياة") }
                                        .onFailure { onNotify(friendlyArabicError(it)) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) { Text("دائم", style = MaterialTheme.typography.labelSmall) }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    val nextStatus = if (lic.isSuspended) "active" else "suspended"
                                    licensingRepo.adminSetLicenseStatus(lic, nextStatus, lic.planEnum, extendFromCurrent = false)
                                        .onSuccess { onNotify(if (nextStatus == "suspended") "تم إيقاف الحساب" else "تم إعادة التفعيل") }
                                        .onFailure { onNotify(friendlyArabicError(it)) }
                                }
                            },
                        ) {
                            Icon(
                                Icons.Outlined.Block,
                                contentDescription = if (lic.isSuspended) "رفع الإيقاف" else "إيقاف الحساب",
                                tint = if (lic.isSuspended) tokens.good else tokens.bad,
                            )
                        }
                        IconButton(onClick = { deleteTarget = lic }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف السجل", tint = tokens.muted)
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { lic ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف سجل الترخيص") },
            text = { Text("سيتم حذف سجل التفعيل الخاص بـ «${lic.shopName.ifBlank { lic.email }}» فقط (لن تُحذف بيانات المحل).") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            licensingRepo.adminDeleteLicense(lic.userId.ifBlank { lic.id })
                                .onSuccess { onNotify("تم حذف السجل") }
                            deleteTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.bad),
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun AdminCodesTab(
    codes: List<ActivationCodeRecord>,
    licensingRepo: LicensingRepository,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val tokens = DaftarThemeTokens.colors
    val scope = rememberCoroutineScope()

    var isResetPinMode by remember { mutableStateOf(false) }
    var plainCode by remember { mutableStateOf(LicensingConstants.generateReadableCode()) }
    var label by remember { mutableStateOf("") }
    var targetDeviceId by remember { mutableStateOf("") }
    var selectedPlan by remember { mutableStateOf(LicensePlan.MONTHLY) }
    var creating by remember { mutableStateOf(false) }
    // Triple(code, isResetPin, plan)
    var lastCreatedCode by remember { mutableStateOf<Triple<String, Boolean, LicensePlan>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp, top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            DaftarCard(modifier = Modifier.fillMaxWidth()) {
                Text("توليد كود إداري (لمرة واحدة)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isResetPinMode,
                        onClick = {
                            if (isResetPinMode) {
                                isResetPinMode = false
                                plainCode = LicensingConstants.generateReadableCode()
                            }
                        },
                        label = { Text("تفعيل اشتراك") },
                        modifier = Modifier.testTag("admin_code_type_activation"),
                    )
                    FilterChip(
                        selected = isResetPinMode,
                        onClick = {
                            if (!isResetPinMode) {
                                isResetPinMode = true
                                plainCode = LicensingConstants.generateReadableCode(LicensingConstants.RESET_CODE_PREFIX)
                            }
                        },
                        label = { Text("استبدال الرقم السري") },
                        modifier = Modifier.testTag("admin_code_type_reset_pin"),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = plainCode,
                    onValueChange = { plainCode = it.uppercase() },
                    label = { Text(if (isResetPinMode) "كود استبدال الرقم السري" else "كود التفعيل") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = {
                            plainCode = if (isResetPinMode) {
                                LicensingConstants.generateReadableCode(LicensingConstants.RESET_CODE_PREFIX)
                            } else {
                                LicensingConstants.generateReadableCode()
                            }
                        }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "توليد كود عشوائي")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!isResetPinMode) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LicensePlan.entries.forEach { plan ->
                            FilterChip(
                                selected = selectedPlan == plan,
                                onClick = { selectedPlan = plan },
                                label = { Text(plan.label) },
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "يُستخدم هذا الكود لمرة واحدة فقط في إعدادات المتجر لاستبدال الرقم السري الخاص بتصفير الحسابات.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.muted,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = targetDeviceId,
                    onValueChange = { targetDeviceId = it.uppercase() },
                    label = { Text("ربط برقم جهاز (اختياري)") },
                    placeholder = { Text("اتركه فارغاً لأي جهاز أو أدخل GZ-XXXX-XXXX") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("ملاحظة / اسم المحل (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        creating = true
                        scope.launch {
                            val res = if (isResetPinMode) {
                                licensingRepo.adminCreateResetPinCode(plainCode, label, targetDeviceId)
                            } else {
                                licensingRepo.adminCreateCode(plainCode, label, selectedPlan, targetDeviceId)
                            }
                            res.onSuccess { created ->
                                lastCreatedCode = Triple(created, isResetPinMode, selectedPlan)
                                copyPlainText(context, "admin_code", created)
                                plainCode = if (isResetPinMode) {
                                    LicensingConstants.generateReadableCode(LicensingConstants.RESET_CODE_PREFIX)
                                } else {
                                    LicensingConstants.generateReadableCode()
                                }
                                label = ""
                                targetDeviceId = ""
                                onNotify("تم إنشاء الكود ونسخه: $created")
                            }.onFailure { onNotify(friendlyArabicError(it)) }
                            creating = false
                        }
                    },
                    enabled = plainCode.trim().length >= 4 && !creating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_create_code_button"),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isResetPinMode) "إنشاء كود استبدال الرقم السري" else "إنشاء وحفظ الكود")
                }

                lastCreatedCode?.let { (created, wasReset, plan) ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.goodSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (wasReset) "تم إنشاء كود استبدال الرقم السري:" else "تم إنشاء كود التفعيل بنجاح:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.good,
                                )
                                Text(created, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = tokens.good)
                            }
                            IconButton(onClick = {
                                val msg = if (wasReset) {
                                    "كود استبدال الرقم السري لتصفير الحسابات في تطبيق كاشير غزة برو:\n$created\nيُستخدم لمرة واحدة فقط."
                                } else {
                                    "كود تفعيل تطبيق كاشير غزة برو (${plan.label}):\n$created\nيُستخدم لمرة واحدة فقط."
                                }
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, msg)
                                }
                                context.startActivity(Intent.createChooser(send, "مشاركة الكود"))
                            }) {
                                Icon(Icons.Outlined.Share, contentDescription = "مشاركة الكود", tint = tokens.good)
                            }
                        }
                    }
                }
            }
        }

        if (codes.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Key,
                    title = "لا توجد أكواد منشأة بعد",
                    subtitle = "يمكنك إنشاء كود تفعيل أو كود استبدال الرقم السري ومشاركته مع العميل.",
                )
            }
        } else {
            items(codes, key = { it.id }) { rec ->
                DaftarCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    rec.isResetPinCode -> rec.displayLabel.ifBlank { "استبدال الرقم السري" }
                                    else -> rec.label.ifBlank { "كود تفعيل" }
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = buildString {
                                    append(if (rec.isResetPinCode) "استبدال الرقم السري للتصفير" else rec.planEnum.label)
                                    if (rec.targetDeviceId.isNotBlank()) append(" • جهاز: ${rec.targetDeviceId}")
                                    if (rec.used && rec.usedByDevice.isNotBlank()) append(" • استُخدم على: ${rec.usedByDevice}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.muted,
                            )
                        }
                        StatusPill(
                            text = if (rec.used) "مُستخدم" else "متاح",
                            tone = if (rec.used) PillTone.NEUTRAL else PillTone.GOOD,
                        )
                        IconButton(onClick = {
                            scope.launch {
                                licensingRepo.adminDeleteCode(rec.id)
                                    .onSuccess { onNotify("تم حذف الكود") }
                            }
                        }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف الكود", tint = tokens.bad)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminConfigTab(
    config: LicensingConfig,
    licensingRepo: LicensingRepository,
    onNotify: (String) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val scope = rememberCoroutineScope()

    var lockEnabled by remember(config.mode) { mutableStateOf(config.lockEnabled) }
    var defaultPlan by remember(config.defaultPlan) { mutableStateOf(config.defaultPlanEnum) }
    var whatsapp by remember(config.whatsappNumber) { mutableStateOf(config.whatsappNumber) }
    var newMasterCode by remember { mutableStateOf("") }
    var showCode by remember { mutableStateOf(false) }
    var disableMasterCode by remember(config.masterCodeHash) { mutableStateOf(config.masterCodeHash.isBlank()) }
    var saving by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 110.dp, top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DaftarCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("تفعيل قفل البرنامج لجميع المستخدمين", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (lockEnabled) "مفعّل: يظهر طلب التفعيل لكل محل غير مفعّل" else "معطّل: شاشة التفعيل ملغاة والبرنامج مفتوح للجميع",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )
                }
                Switch(
                    checked = lockEnabled,
                    onCheckedChange = { lockEnabled = it },
                    modifier = Modifier.testTag("admin_lock_toggle"),
                )
            }
        }

        DaftarCard(modifier = Modifier.fillMaxWidth()) {
            Text("المدة الافتراضية للكود العام", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LicensePlan.entries.forEach { plan ->
                    FilterChip(
                        selected = defaultPlan == plan,
                        onClick = { defaultPlan = plan },
                        label = { Text(plan.label) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = whatsapp,
                onValueChange = { whatsapp = it },
                label = { Text("رقم واتساب الإدارة (مع رمز الدولة)") },
                placeholder = { Text("مثال: 970591234567") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("إلغاء الكود العام الموحّد", style = MaterialTheme.typography.bodyMedium)
                    Text("عند التفعيل، يعمل التفعيل عبر السحابة أو الأكواد الفردية فقط", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                }
                Switch(checked = disableMasterCode, onCheckedChange = { disableMasterCode = it })
            }
            if (!disableMasterCode) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newMasterCode,
                    onValueChange = { newMasterCode = it },
                    label = { Text("تغيير الكود العام (اتركه فارغاً للإبقاء على الحالي)") },
                    singleLine = true,
                    visualTransformation = if (showCode) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { showCode = !showCode }) {
                            Text(if (showCode) "إخفاء" else "إظهار")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    saving = true
                    scope.launch {
                        val finalHash = when {
                            disableMasterCode -> ""
                            newMasterCode.isNotBlank() -> LicensingConstants.sha256Hex(newMasterCode)
                            else -> config.masterCodeHash.ifBlank { LicensingConstants.DEFAULT_MASTER_HASH }
                        }
                        licensingRepo.saveConfig(
                            mode = if (lockEnabled) "required" else "disabled",
                            defaultPlan = defaultPlan,
                            whatsappNumber = whatsapp,
                            masterCodeHash = finalHash,
                        ).onSuccess {
                            newMasterCode = ""
                            onNotify("تم حفظ إعدادات التفعيل السحابية بنجاح")
                        }.onFailure {
                            onNotify(friendlyArabicError(it))
                        }
                        saving = false
                    }
                },
                enabled = !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_config_button"),
                shape = RoundedCornerShape(10.dp),
            ) { Text("حفظ الإعدادات") }
        }
    }
}
