package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.DeviceAuthCapabilities
import com.example.auth.authenticateWithBiometricOrDeviceLock
import com.example.auth.createDeviceCredentialIntent
import com.example.auth.findActivity
import com.example.auth.getDeviceAuthCapabilities
import com.example.auth.openDeviceSecuritySettings
import com.example.data.Account
import com.example.data.AccountingEngine
import com.example.data.ActivationPreferences
import com.example.data.DaftarLedger
import com.example.data.EXTRA_ACCOUNT_SPECS
import com.example.data.EffectiveAccess
import com.example.data.LicensePlan
import com.example.data.LicensingConstants
import com.example.data.LicensingRepository
import com.example.data.ReportPeriod
import com.example.data.ResetPinState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.data.fmtMoney
import com.example.data.fmtQty
import com.example.data.parseArabicNum
import com.example.ui.DaftarViewModel
import com.example.ui.components.AccountIcon
import com.example.ui.components.DaftarCard
import com.example.ui.components.MoneyText
import com.example.ui.components.PillTone
import com.example.ui.components.PosSoundEffects
import com.example.ui.components.copyPlainText
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.SevenDaySalesChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.AppColorPalette
import com.example.ui.theme.DaftarThemeTokens
import com.example.ui.theme.ThemeMode

// ================= ACCOUNTS SCREEN =================
@Composable
fun AccountsScreen(
    ledger: DaftarLedger,
    viewModel: DaftarViewModel,
    isBusy: Boolean,
) {
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    val total = remember(ledger) { AccountingEngine.totalCashBalance(ledger) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Account?>(null) }
    var reportTarget by remember { mutableStateOf<Account?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primary) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("إجمالي السيولة المتاحة", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        MoneyText(
                            amount = total, currency = cur,
                            color = MaterialTheme.colorScheme.onPrimary,
                            currencyColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            fontSize = 28.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            item {
                val activeList = ledger.activeAccounts
                val currentDefault = activeList.firstOrNull { it.isDefault } ?: activeList.firstOrNull()
                if (activeList.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("default_account_selector_card"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, tokens.line),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Payments,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "الحساب الأساسي للدفع",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                if (currentDefault != null) {
                                    StatusPill(
                                        text = currentDefault.name,
                                        tone = PillTone.BRAND,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                activeList.forEach { acc ->
                                    val selected = acc.id == currentDefault?.id
                                    Surface(
                                        onClick = {
                                            if (!selected) viewModel.setDefaultAccount(acc.id)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) tokens.brandSoft else tokens.surface2,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else tokens.line,
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("default_account_picker_${acc.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            AccountIcon(account = acc, size = 22.dp)
                                            Text(
                                                text = acc.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = "الحساب الأساسي",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.surface2,
                    border = BorderStroke(1.dp, tokens.line),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = tokens.muted, modifier = Modifier.size(18.dp))
                        Text(
                            text = "الحسابات الأساسية الأربعة ثابتة ولا يمكن حذفها، ويُقفل تعديل أي حساب بعد دخول رصيد إليه إلا بصلاحية صاحب المتجر.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted,
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "إضافي:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.muted,
                        modifier = Modifier.padding(end = 2.dp),
                    )
                    EXTRA_ACCOUNT_SPECS.forEach { spec ->
                        val existingAcc = ledger.accounts.firstOrNull { it.id == spec.id }
                        val displayAcc = existingAcc ?: Account(id = spec.id, name = spec.defaultName, type = spec.type)
                        val isOn = existingAcc?.checkoutEnabled == true
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    viewModel.setExtraAccountEnabled(spec.id, spec.defaultName, spec.type, !isOn)
                                }
                                .testTag("account_extra_btn_${spec.id}"),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (isOn) {
                                    tokens.brandSoft
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                                },
                                border = BorderStroke(
                                    width = if (isOn) 1.dp else 0.75.dp,
                                    color = if (isOn) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                    } else {
                                        tokens.line.copy(alpha = 0.6f)
                                    },
                                ),
                                modifier = Modifier.height(32.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(modifier = Modifier.alpha(if (isOn) 1f else 0.45f)) {
                                        AccountIcon(account = displayAcc, size = 16.dp)
                                    }
                                    Text(
                                        text = displayAcc.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isOn) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isOn) MaterialTheme.colorScheme.primary else tokens.muted,
                                        maxLines = 1,
                                    )
                                    Icon(
                                        imageVector = if (isOn) Icons.Outlined.Check else Icons.Outlined.Add,
                                        contentDescription = if (isOn) "مفعّل" else "تفعيل",
                                        tint = if (isOn) MaterialTheme.colorScheme.primary else tokens.muted,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(ledger.activeAccounts, key = { it.id }) { acc ->
                val bal = AccountingEngine.accountBalance(ledger, acc.id)
                val isLocked = remember(ledger, acc.id) { AccountingEngine.accountHasActivity(ledger, acc.id) }
                val typeLabel = when (acc.type) {
                    "bank" -> "بنك"
                    "wallet" -> "محفظة إلكترونية"
                    else -> "صندوق نقدي"
                }
                DaftarCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_card_${acc.id}"),
                    contentPadding = PaddingValues(14.dp),
                    onClick = { reportTarget = acc },
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccountIcon(account = acc, size = 44.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(acc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                if (acc.isDefault) {
                                    StatusPill(text = "افتراضي للدفع", tone = PillTone.BRAND)
                                }
                                if (isLocked) {
                                    StatusPill(text = "مقفول", tone = PillTone.WARN)
                                }
                            }
                            Text(
                                text = buildString {
                                    append("$typeLabel • افتتاحي: ${fmtMoney(acc.openingBalance)}")
                                    if (acc.note.isNotBlank()) append(" • ${acc.note}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "اضغط لعرض سجل حركات الحساب والمرتجعات",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            MoneyText(
                                amount = bal, currency = cur,
                                color = if (bal < 0) tokens.bad else MaterialTheme.colorScheme.onSurface,
                                fontSize = 16.sp, fontWeight = FontWeight.Bold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!acc.isDefault) {
                                    TextButton(
                                        onClick = { viewModel.setDefaultAccount(acc.id) },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    ) {
                                        Text("جعلها افتراضي", fontSize = 11.sp)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.requestOwnerAuth(
                                            settings = ledger.settings,
                                            reason = if (isLocked) {
                                                "الحساب «${acc.name}» دخل إليه رصيد وتم قفله. أدخل كلمة سر صاحب المتجر للتعديل."
                                            } else {
                                                "أدخل كلمة سر صاحب المتجر لتعديل «${acc.name}»."
                                            },
                                            forceRequire = isLocked,
                                        ) {
                                            editing = acc
                                            showForm = true
                                        }
                                    },
                                    modifier = Modifier.testTag("edit_account_${acc.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (isLocked) Icons.Outlined.Lock else Icons.Outlined.Edit,
                                        contentDescription = if (isLocked) "تعديل محمي بكلمة سر" else "تعديل",
                                        tint = if (isLocked) tokens.warn else tokens.muted,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm && editing != null) {
        val target = editing!!
        var name by remember(target.id) { mutableStateOf(target.name) }
        var type by remember(target.id) { mutableStateOf(target.type) }
        var opening by remember(target.id) { mutableStateOf(fmtQty(target.openingBalance)) }
        var isDefault by remember(target.id) { mutableStateOf(target.isDefault) }
        var note by remember(target.id) { mutableStateOf(target.note) }

        Dialog(onDismissRequest = { showForm = false }) {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, tokens.line)) {
                Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تعديل الحساب", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الحساب *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    SegmentedTabs(
                        items = listOf("cash", "bank", "wallet"),
                        selected = type,
                        labelOf = { when (it) { "bank" -> "بنك"; "wallet" -> "محفظة"; else -> "صندوق" } },
                        onSelect = { type = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(value = opening, onValueChange = { opening = it }, label = { Text("الرصيد الافتتاحي ($cur)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظة الحساب (تظهر في إتمام الدفع)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("جعل هذا الحساب افتراضياً للدفع", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isDefault, onCheckedChange = { isDefault = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                viewModel.saveAccount(target.id, name, type, parseArabicNum(opening), isDefault, note) { showForm = false }
                            },
                            enabled = name.isNotBlank() && !isBusy,
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text("حفظ") }
                        OutlinedButton(onClick = { showForm = false }, modifier = Modifier.height(48.dp)) { Text("إلغاء") }
                    }
                }
            }
        }
    }

    reportTarget?.let { acc ->
        AccountIncomingReportDialog(
            account = acc,
            ledger = ledger,
            onDismiss = { reportTarget = null },
            onCopied = { viewModel.notify("تم نسخ تقرير الحساب") },
        )
    }
}

// ================= REPORTS SCREEN =================
@Composable
fun ReportsScreen(ledger: DaftarLedger) {
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    var period by remember { mutableStateOf(ReportPeriod.MONTH) }
    val report = remember(ledger, period) { AccountingEngine.computeReport(ledger, period) }
    val bars = remember(ledger) { AccountingEngine.last7DaysBars(ledger) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SegmentedTabs(
                items = ReportPeriod.entries,
                selected = period,
                labelOf = { it.label },
                onSelect = { period = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primary) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("صافي الربح (${period.label})", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                    MoneyText(
                        amount = report.netProfit, currency = cur,
                        color = MaterialTheme.colorScheme.onPrimary,
                        currencyColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        fontSize = 30.sp, fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "صافي المبيعات: ${fmtMoney(report.netSales)} $cur • ${report.invoiceCount} فاتورة بيع",
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        item {
            DaftarCard(modifier = Modifier.fillMaxWidth()) {
                Text("ملخص الأرباح والخسائر", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                ReportRow("إجمالي المبيعات", report.sales, cur)
                ReportRow("المرتجعات", -report.returns, cur, tokens.bad)
                HorizontalDivider(color = tokens.line, modifier = Modifier.padding(vertical = 6.dp))
                ReportRow("صافي المبيعات", report.netSales, cur, bold = true)
                ReportRow("إجمالي الربح (قبل المصروفات)", report.grossProfit, cur, tokens.good)
                ReportRow("المصروفات التشغيلية", -report.expenses, cur, tokens.bad)
                HorizontalDivider(color = tokens.line, modifier = Modifier.padding(vertical = 6.dp))
                ReportRow("صافي الربح", report.netProfit, cur, if (report.netProfit >= 0) tokens.good else tokens.bad, bold = true)
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DaftarCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    Text("النقد الداخل", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                    MoneyText(amount = report.cashIn, currency = cur, color = tokens.good, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                DaftarCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    Text("النقد الخارج", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                    MoneyText(amount = report.cashOut, currency = cur, color = tokens.bad, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            DaftarCard(modifier = Modifier.fillMaxWidth()) {
                Text("رسم بياني — آخر 7 أيام", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                SevenDaySalesChart(bars = bars, currency = cur)
            }
        }

        if (report.topProducts.isNotEmpty()) {
            item {
                DaftarCard(modifier = Modifier.fillMaxWidth()) {
                    Text("الأصناف الأكثر مبيعاً", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    report.topProducts.forEachIndexed { idx, stat ->
                        if (idx > 0) HorizontalDivider(color = tokens.line, modifier = Modifier.padding(vertical = 6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stat.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("${fmtQty(stat.qty)} ${stat.unit} • ربح: ${fmtMoney(stat.profit)} $cur", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                            }
                            MoneyText(amount = stat.revenue, currency = cur, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (report.expenseByCategory.isNotEmpty()) {
            item {
                DaftarCard(modifier = Modifier.fillMaxWidth()) {
                    Text("توزيع المصروفات", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    report.expenseByCategory.entries.forEachIndexed { idx, (cat, amt) ->
                        if (idx > 0) HorizontalDivider(color = tokens.line, modifier = Modifier.padding(vertical = 6.dp))
                        ReportRow(cat, amt, cur, tokens.bad)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportRow(
    label: String,
    amount: Double,
    currency: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        )
        MoneyText(
            amount = amount,
            currency = currency,
            color = valueColor,
            fontSize = if (bold) 16.sp else 14.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
        )
    }
}

// ================= SETTINGS SCREEN =================
private data class SubscriptionPriceItem(
    val tag: String,
    val title: String,
    val price: String,
    val duration: String,
    val featured: Boolean = false,
)

@Composable
fun SettingsScreen(
    ledger: DaftarLedger,
    viewModel: DaftarViewModel,
    currentUserId: String = "",
    userDisplayName: String? = null,
    userEmail: String?,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    accentPalette: AppColorPalette,
    onAccentPaletteChange: (AppColorPalette) -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    access: EffectiveAccess,
    licensingRepo: LicensingRepository,
    onActivateCode: suspend (String) -> String?,
    onOpenAdminPanel: (() -> Unit)? = null,
    onSignOut: () -> Unit,
    isBusy: Boolean,
) {
    val context = LocalContext.current
    val tokens = DaftarThemeTokens.colors
    val scope = rememberCoroutineScope()
    val activationPrefs = remember(context) { ActivationPreferences(context) }
    val resetPinState by activationPrefs.resetPinState.collectAsStateWithLifecycle(initialValue = ResetPinState())
    val savedAccounts by activationPrefs.savedAccounts.collectAsStateWithLifecycle(initialValue = emptyList())
    val biometricLoginEnabled by activationPrefs.biometricLoginEnabled.collectAsStateWithLifecycle(initialValue = false)
    val lifecycleOwner = LocalLifecycleOwner.current
    var deviceAuth by remember { mutableStateOf(DeviceAuthCapabilities.Default) }
    LaunchedEffect(context) {
        deviceAuth = withContext(Dispatchers.IO) { getDeviceAuthCapabilities(context) }
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    val fresh = withContext(Dispatchers.IO) { getDeviceAuthCapabilities(context) }
                    deviceAuth = fresh
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var biometricSettingsError by remember { mutableStateOf<String?>(null) }
    val biometricEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                activationPrefs.setBiometricLoginEnabled(true)
                biometricSettingsError = null
                PosSoundEffects.playActionSuccess()
                viewModel.notify("تم تفعيل الدخول بالبصمة أو رمز/نمط الجوال")
            }
        }
    }
    val currentSavedAccount = remember(savedAccounts, currentUserId) {
        savedAccounts.firstOrNull { it.uid == currentUserId }
    }
    val s = ledger.settings
    var shopName by remember(s.shopName) { mutableStateOf(s.shopName) }
    var ownerName by remember(s.ownerName) { mutableStateOf(s.ownerName) }
    var phone by remember(s.phone) { mutableStateOf(s.phone) }
    var email by remember(s.email, userEmail) { mutableStateOf(s.email.ifBlank { userEmail.orEmpty() }) }
    var currency by remember(s.currency) { mutableStateOf(s.currency) }
    var countryCode by remember(s.countryCode) { mutableStateOf(s.countryCode) }
    var allowNeg by remember(s.allowNegativeStock) { mutableStateOf(s.allowNegativeStock) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showResetPinVerify by remember { mutableStateOf(false) }
    var showResetPinSetup by remember { mutableStateOf(false) }
    var showResetPinAdminCode by remember { mutableStateOf(false) }
    var showRenewDialog by remember { mutableStateOf(false) }
    var showPasswordSetupDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DaftarCard(modifier = Modifier.fillMaxWidth()) {
            Text("بيانات السوبر ماركت والمستخدم", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("اسم السوبر ماركت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("اسم المستخدم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الجوال") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("الإيميل") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("العملة") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = countryCode, onValueChange = { countryCode = it }, label = { Text("رمز الدولة للواتساب") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("₪", "ر.س", "د.أ", "ج.م", "د.إ", "$").forEach { preset ->
                    Surface(
                        onClick = { currency = preset },
                        shape = RoundedCornerShape(8.dp),
                        color = if (currency == preset) tokens.brandSoft else tokens.surface2,
                        border = BorderStroke(1.dp, if (currency == preset) MaterialTheme.colorScheme.primary else tokens.line),
                    ) {
                        Text(preset, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontWeight = FontWeight.Medium)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("السماح بالبيع بالسالب", style = MaterialTheme.typography.bodyMedium)
                    Text("السماح بإصدار فاتورة حتى لو وصل المخزون لصفر", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                }
                Switch(checked = allowNeg, onCheckedChange = { allowNeg = it })
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    viewModel.requestOwnerAuth(
                        settings = s,
                        reason = "أدخل كلمة سر صاحب المتجر لحفظ تعديلات إعدادات المحل.",
                    ) {
                        viewModel.updateSettings(shopName, ownerName, phone, email, currency, countryCode, allowNeg) {
                            scope.launch {
                                licensingRepo.ensureLicenseRegistered(
                                    email = email.trim().ifBlank { userEmail.orEmpty() },
                                    shopName = shopName,
                                    ownerName = ownerName,
                                    phone = phone,
                                    deviceId = access.deviceId,
                                )
                            }
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(10.dp),
            ) { Text("حفظ إعدادات المحل") }
        }

        DaftarCard(modifier = Modifier.fillMaxWidth()) {
            Text("المظهر", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            SegmentedTabs(
                items = ThemeMode.entries,
                selected = themeMode,
                labelOf = {
                    when (it) {
                        ThemeMode.SYSTEM -> "تلقائي"
                        ThemeMode.LIGHT -> "فاتح"
                        ThemeMode.DARK -> "داكن"
                    }
                },
                onSelect = onThemeModeChange,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("لون البرنامج", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                StatusPill(text = accentPalette.label, tone = PillTone.BRAND)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppColorPalette.entries.forEach { palette ->
                    val selected = palette == accentPalette
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (selected) 2.5.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape,
                            )
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(palette.lightPrimary)
                            .clickable { onAccentPaletteChange(palette) }
                            .testTag("accent_color_${palette.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = palette.label,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = tokens.line)
            Spacer(modifier = Modifier.height(12.dp))

            val fontPct = (fontScale * 100f).roundToInt()
            val fontLabel = when {
                fontScale < 0.96f -> "صغير"
                fontScale <= 1.04f -> "عادي"
                fontScale <= 1.16f -> "كبير"
                else -> "كبير جداً"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatSize,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text("حجم الخط", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (abs(fontScale - 1.0f) > 0.01f) {
                        TextButton(
                            onClick = { onFontScaleChange(1.0f) },
                            modifier = Modifier.testTag("font_scale_reset_button"),
                        ) {
                            Text("افتراضي")
                        }
                    }
                    StatusPill(text = "$fontLabel ($fontPct%)", tone = PillTone.BRAND)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        val next = (((fontScale - 0.05f) * 20f).roundToInt() / 20f).coerceIn(0.85f, 1.30f)
                        onFontScaleChange(next)
                    },
                    enabled = fontScale > 0.855f,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("font_scale_decrease_button"),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "تصغير الخط", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصغير الخط", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        val next = (((fontScale + 0.05f) * 20f).roundToInt() / 20f).coerceIn(0.85f, 1.30f)
                        onFontScaleChange(next)
                    },
                    enabled = fontScale < 1.295f,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("font_scale_increase_button"),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "تكبير الخط", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تكبير الخط", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = tokens.surface2,
                border = BorderStroke(1.dp, tokens.line),
            ) {
                Text(
                    text = "معاينة الخط: كاشير غزة برو — الإجمالي 125.00 $currency",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }

        DaftarCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (s.ownerPasswordEnabled) tokens.good else tokens.muted,
                        modifier = Modifier.size(20.dp),
                    )
                    Text("صلاحية صاحب المتجر", style = MaterialTheme.typography.titleMedium)
                }
                StatusPill(
                    text = if (s.ownerPasswordEnabled) "مفعّلة" else "غير مفعّلة",
                    tone = if (s.ownerPasswordEnabled) PillTone.GOOD else PillTone.NEUTRAL,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "عند التفعيل، تتطلب أي عملية تعديل أو حذف إدخال كلمة سر صاحب المتجر. تغيير كلمة السر يتطلب إدخال الكلمة الحالية.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("تفعيل كلمة سر التعديلات", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = s.ownerPasswordEnabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            if (s.ownerPasswordHash.isBlank()) {
                                showPasswordSetupDialog = true
                            } else {
                                viewModel.requestOwnerAuth(
                                    settings = s,
                                    reason = "أدخل كلمة سر صاحب المتجر لإعادة تفعيل الحماية.",
                                    forceRequire = true,
                                ) {
                                    viewModel.updateOwnerPassword(true, s.ownerPasswordHash, "تم تفعيل كلمة سر صاحب المتجر")
                                }
                            }
                        } else {
                            viewModel.requestOwnerAuth(
                                settings = s,
                                reason = "أدخل كلمة سر صاحب المتجر لتعطيل الحماية.",
                                forceRequire = true,
                            ) {
                                viewModel.updateOwnerPassword(false, s.ownerPasswordHash, "تم تعطيل كلمة سر صاحب المتجر")
                            }
                        }
                    },
                    modifier = Modifier.testTag("owner_password_switch"),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showPasswordSetupDialog = true },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("owner_password_manage_button"),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(if (s.ownerPasswordHash.isBlank()) "تعيين كلمة سر صاحب المتجر" else "تغيير كلمة سر صاحب المتجر")
            }
        }

        DaftarCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("إدارة البيانات", style = MaterialTheme.typography.titleMedium)
                StatusPill(
                    text = if (resetPinState.hasPin) "محمي برقم سري" else "بدون رقم سري",
                    tone = if (resetPinState.hasPin) PillTone.GOOD else PillTone.WARN,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showResetPinSetup = true },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("manage_reset_pin_button"),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(if (resetPinState.hasPin) "تغيير الرقم السري لتصفير الحسابات" else "تعيين رقم سري لتصفير الحسابات")
            }
            if (resetPinState.hasPin) {
                TextButton(
                    onClick = { showResetPinAdminCode = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("replace_reset_pin_admin_button"),
                ) {
                    Text("استبدال الرقم السري بكود من الإدارة")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = { showResetPinVerify = true },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("reset_all_data_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, tokens.bad),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.bad),
            ) { Text("تصفير الحسابات والبيانات") }
        }

        DaftarCard(modifier = Modifier.fillMaxWidth()) {
            val expText = remember(access.expiresAtMillis) {
                if (access.expiresAtMillis > 0L) {
                    SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(Date(access.expiresAtMillis))
                } else {
                    "—"
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = if (access.allowed) tokens.good else tokens.bad,
                        modifier = Modifier.size(20.dp),
                    )
                    Text("الترخيص والتفعيل", style = MaterialTheme.typography.titleMedium)
                }
                StatusPill(
                    text = when {
                        access.isAdmin -> "مدير النظام"
                        access.lockDisabled -> "مفتوح للجميع"
                        access.isLifetime -> "تفعيل دائم"
                        access.isTrial -> "تجريبي (${access.remainingDays}ي)"
                        access.allowed -> "متبقٍ ${access.remainingDays} يوم"
                        else -> "منتهي"
                    },
                    tone = when {
                        access.isAdmin || access.lockDisabled || access.isLifetime -> PillTone.GOOD
                        access.isTrial -> PillTone.WARN
                        access.allowed -> if (access.remainingDays <= 5) PillTone.WARN else PillTone.GOOD
                        else -> PillTone.BAD
                    },
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when {
                    access.isAdmin -> "حساب الإدارة يملك صلاحية كاملة دون انتهاء."
                    access.lockDisabled -> "قفل التفعيل معطّل حالياً من الإدارة."
                    access.isLifetime -> "نسخة مفعّلة مدى الحياة (${LicensePlan.LIFETIME.label})."
                    access.isTrial -> "فترة تجريبية مجانية (7 أيام) • صالحة حتى $expText"
                    access.allowed -> "الخطة: ${access.plan.label} • صالح حتى $expText"
                    else -> "يرجى إدخال كود تجديد التفعيل"
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted,
            )
            if (access.deviceId.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "رقم الجهاز: ${access.deviceId}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(onClick = {
                        copyPlainText(context, "device_id", access.deviceId)
                        viewModel.notify("تم نسخ رقم الجهاز")
                    }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ رقم الجهاز", modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = tokens.line)
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "أسعار الاشتراكات",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "اضغط على الباقة المناسبة لطلب التفعيل أو التجديد",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.muted,
            )
            Spacer(modifier = Modifier.height(8.dp))

            val subscriptionPlans = remember {
                listOf(
                    SubscriptionPriceItem(
                        tag = "monthly",
                        title = "شهري",
                        price = "100 شيكل",
                        duration = "30 يوم",
                        featured = false,
                    ),
                    SubscriptionPriceItem(
                        tag = "3months",
                        title = "3 شهور",
                        price = "280 شيكل",
                        duration = "90 يوم",
                        featured = false,
                    ),
                    SubscriptionPriceItem(
                        tag = "yearly",
                        title = "سنوي",
                        price = "800 شيكل",
                        duration = "365 يوم",
                        featured = false,
                    ),
                    SubscriptionPriceItem(
                        tag = "lifetime",
                        title = "دائم",
                        price = "1200 شيكل",
                        duration = "مدى الحياة",
                        featured = true,
                    ),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                subscriptionPlans.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { plan ->
                            Surface(
                                onClick = {
                                    val targetSupportWa = access.whatsappNumber.ifBlank { LicensingConstants.SUPPORT_WHATSAPP_NUMBER }
                                    val displaySupportWa = access.whatsappNumber.ifBlank { LicensingConstants.SUPPORT_WHATSAPP_DISPLAY }
                                    val msg = buildString {
                                        appendLine("السلام عليكم، أرغب في الاشتراك في باقة (${plan.title} - ${plan.price}) لتطبيق كاشير غزة برو.")
                                        if (access.deviceId.isNotBlank()) {
                                            appendLine("رقم الجهاز: ${access.deviceId}")
                                        }
                                        appendLine("رقم الواتساب: $displaySupportWa")
                                    }.trim()
                                    openWhatsAppActivationRequest(context, targetSupportWa, msg)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("subscription_plan_${plan.tag}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (plan.featured) tokens.brandSoft else tokens.surface2,
                                border = BorderStroke(
                                    width = if (plan.featured) 1.5.dp else 1.dp,
                                    color = if (plan.featured) MaterialTheme.colorScheme.primary else tokens.line,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = plan.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (plan.featured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = plan.duration,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.muted,
                                        )
                                    }
                                    Text(
                                        text = plan.price,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!access.isAdmin && !access.isLifetime) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showRenewDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_renew_activation_button"),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("تجديد / تغيير التفعيل بكود") }
            }
            if (access.isAdmin && onOpenAdminPanel != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onOpenAdminPanel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_admin_panel_button"),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إدارة تفعيلات المتاجر والأكواد")
                }
            }
        }

        DaftarCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("التواصل والدعم الفني (واتساب)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(LicensingConstants.SUPPORT_WHATSAPP_DISPLAY, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        openWhatsAppActivationRequest(
                            context,
                            access.whatsappNumber.ifBlank { LicensingConstants.SUPPORT_WHATSAPP_NUMBER },
                            "السلام عليكم، لدي استفسار أو اقتراح بخصوص تطبيق كاشير غزة برو.",
                        )
                    },
                    modifier = Modifier.height(48.dp).testTag("whatsapp_support_button"),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("مراسلة واتساب")
                }
            }
        }

        DaftarCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("الحساب السحابي", style = MaterialTheme.typography.titleMedium)
                StatusPill(
                    text = if (biometricLoginEnabled) "القفل السريع مفعّل" else "القفل السريع متوقف",
                    tone = if (biometricLoginEnabled) PillTone.GOOD else PillTone.BRAND,
                )
            }
            if (!userEmail.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(userEmail, style = MaterialTheme.typography.bodySmall, color = tokens.muted)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (biometricLoginEnabled && deviceAuth.canAuthenticate) tokens.brandSoft else tokens.surface2,
                border = BorderStroke(
                    1.dp,
                    if (biometricLoginEnabled && deviceAuth.canAuthenticate) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    } else {
                        tokens.line
                    },
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = null,
                        tint = if (biometricLoginEnabled && deviceAuth.canAuthenticate) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            tokens.muted
                        },
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الدخول بالبصمة أو الرمز / النمط",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = deviceAuth.statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.muted,
                        )
                    }
                    Switch(
                        checked = biometricLoginEnabled,
                        onCheckedChange = { enable ->
                            biometricSettingsError = null
                            if (!enable) {
                                scope.launch {
                                    activationPrefs.setBiometricLoginEnabled(false)
                                    PosSoundEffects.playNavTap()
                                    viewModel.notify("تم إيقاف قفل البصمة والرمز/النمط")
                                }
                            } else {
                                val activity = context.findActivity()
                                val liveCaps = getDeviceAuthCapabilities(activity ?: context)
                                deviceAuth = liveCaps
                                if (!liveCaps.canAuthenticate) {
                                    PosSoundEffects.playBarcodeWarning()
                                    biometricSettingsError = "لم يكتشف النظام بصمة أو رمز/نمط قفل شاشة مفعّل على هذا الجهاز. إذا كنت تستخدم المعاينة/المحاكي فالقفل غير مفعّل عليه."
                                } else if (activity == null) {
                                    biometricSettingsError = "تعذّر فتح نافذة التحقق على هذا الجهاز."
                                } else {
                                    val title = "تفعيل قفل كاشير غزة برو"
                                    val subtitle = "أكّد هويتك بالبصمة أو رمز/نمط الجوال لتفعيل الدخول السريع"
                                    authenticateWithBiometricOrDeviceLock(
                                        activity = activity,
                                        title = title,
                                        subtitle = subtitle,
                                        onSuccess = {
                                            scope.launch {
                                                activationPrefs.setBiometricLoginEnabled(true)
                                                PosSoundEffects.playActionSuccess()
                                                viewModel.notify("تم تفعيل الدخول بالبصمة أو رمز/نمط الجوال")
                                            }
                                        },
                                        onCancel = {},
                                        onError = { msg ->
                                            PosSoundEffects.playBarcodeWarning()
                                            biometricSettingsError = msg
                                        },
                                        onFallbackDeviceCredential = {
                                            val intent = createDeviceCredentialIntent(
                                                context = activity,
                                                title = title,
                                                subtitle = subtitle,
                                            )
                                            if (intent != null) {
                                                biometricEnableLauncher.launch(intent)
                                            } else {
                                                PosSoundEffects.playBarcodeWarning()
                                                biometricSettingsError = "تعذّر فتح شاشة رمز/نمط القفل على هذا الجهاز."
                                            }
                                        },
                                    )
                                }
                            }
                        },
                        modifier = Modifier.testTag("settings_biometric_login_switch"),
                    )
                }
            }
            if (biometricSettingsError != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = biometricSettingsError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.bad,
                )
            }
            if (!deviceAuth.canAuthenticate && deviceAuth != DeviceAuthCapabilities.Default) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = { openDeviceSecuritySettings(context) },
                    modifier = Modifier.height(48.dp).testTag("open_security_settings_button"),
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فتح إعدادات أمان وقفل الجوال", style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("قفل الجلسة / تسجيل الخروج")
            }
        }

        DaftarCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("كاشير غزة برو", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("نظام إدارة المبيعات ونقاط البيع والحسابات", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                }
                StatusPill("الإصدار 2.0", PillTone.BRAND)
            }
        }
    }

    if (showResetPinVerify) {
        ResetPinVerifyDialog(
            activationPrefs = activationPrefs,
            pinState = resetPinState,
            onVerified = {
                showResetPinVerify = false
                showResetConfirm = true
            },
            onRequestAdminReplace = {
                showResetPinVerify = false
                showResetPinAdminCode = true
            },
            onOpenSetup = {
                showResetPinVerify = false
                showResetPinSetup = true
            },
            onDismiss = { showResetPinVerify = false },
        )
    }

    if (showResetPinSetup) {
        ResetPinSetupDialog(
            activationPrefs = activationPrefs,
            pinState = resetPinState,
            onRequestAdminReplace = {
                showResetPinSetup = false
                showResetPinAdminCode = true
            },
            onSaved = { msg ->
                showResetPinSetup = false
                viewModel.notify(msg)
            },
            onDismiss = { showResetPinSetup = false },
        )
    }

    if (showResetPinAdminCode) {
        ResetPinAdminCodeReplaceDialog(
            activationPrefs = activationPrefs,
            licensingRepo = licensingRepo,
            access = access,
            shopPhone = phone.trim().ifBlank { s.phone.trim() },
            onReplaced = {
                showResetPinAdminCode = false
                viewModel.notify("تم استبدال الرقم السري لتصفير الحسابات بنجاح")
            },
            onNotify = { viewModel.notify(it) },
            onDismiss = { showResetPinAdminCode = false },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("تصفير الحسابات والبيانات") },
            text = { Text("سيتم حذف جميع الأصناف، العملاء، الموردين، الفواتير، المشتريات، والسندات نهائياً.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllData()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.bad),
                    modifier = Modifier.height(48.dp),
                ) { Text("نعم، صفّر البيانات") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirm = false },
                    modifier = Modifier.height(48.dp),
                ) { Text("إلغاء") }
            },
        )
    }

    if (showRenewDialog) {
        var code by remember { mutableStateOf("") }
        var showCode by remember { mutableStateOf(false) }
        var codeError by remember { mutableStateOf<String?>(null) }
        var checking by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!checking) showRenewDialog = false },
            title = { Text("تجديد التفعيل بكود") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "أدخل كود التفعيل (الشهري / السنوي / الدائم) لتحديث صلاحية البرنامج.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = {
                            code = it
                            codeError = null
                        },
                        label = { Text("كود التفعيل") },
                        singleLine = true,
                        visualTransformation = if (showCode) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showCode = !showCode }) {
                                Icon(
                                    imageVector = if (showCode) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showCode) "إخفاء الكود" else "إظهار الكود",
                                )
                            }
                        },
                        isError = codeError != null,
                        supportingText = codeError?.let { msg -> { Text(msg) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_activation_code_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        checking = true
                        scope.launch {
                            val err = onActivateCode(code)
                            checking = false
                            if (err == null) {
                                showRenewDialog = false
                                viewModel.notify("تم تحديث التفعيل بنجاح")
                            } else {
                                codeError = err
                            }
                        }
                    },
                    enabled = code.isNotBlank() && !checking,
                    modifier = Modifier.testTag("settings_confirm_renew_button"),
                ) { Text("تفعيل") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRenewDialog = false },
                    enabled = !checking,
                ) { Text("إلغاء") }
            },
        )
    }

    if (showPasswordSetupDialog) {
        val hasExisting = s.ownerPasswordHash.isNotBlank()
        var currentPw by remember { mutableStateOf("") }
        var newPw by remember { mutableStateOf("") }
        var confirmPw by remember { mutableStateOf("") }
        var showPw by remember { mutableStateOf(false) }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPasswordSetupDialog = false },
            title = { Text(if (hasExisting) "تغيير كلمة سر صاحب المتجر" else "تعيين كلمة سر صاحب المتجر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasExisting) {
                        OutlinedTextField(
                            value = currentPw,
                            onValueChange = { currentPw = it; errorMsg = null },
                            label = { Text("كلمة السر الحالية للمتجر") },
                            singleLine = true,
                            visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPw = !showPw }) {
                                    Icon(
                                        imageVector = if (showPw) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (showPw) "إخفاء" else "إظهار",
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("owner_pw_current_input"),
                            shape = RoundedCornerShape(10.dp),
                        )
                    }
                    OutlinedTextField(
                        value = newPw,
                        onValueChange = { newPw = it; errorMsg = null },
                        label = { Text("كلمة السر الجديدة") },
                        singleLine = true,
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = if (!hasExisting) {
                            {
                                IconButton(onClick = { showPw = !showPw }) {
                                    Icon(
                                        imageVector = if (showPw) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (showPw) "إخفاء" else "إظهار",
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier.fillMaxWidth().testTag("owner_pw_new_input"),
                        shape = RoundedCornerShape(10.dp),
                    )
                    OutlinedTextField(
                        value = confirmPw,
                        onValueChange = { confirmPw = it; errorMsg = null },
                        label = { Text("تأكيد كلمة السر الجديدة") },
                        singleLine = true,
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        isError = errorMsg != null,
                        supportingText = errorMsg?.let { msg -> { Text(msg) } },
                        modifier = Modifier.fillMaxWidth().testTag("owner_pw_confirm_input"),
                        shape = RoundedCornerShape(10.dp),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            hasExisting && !LicensingConstants.verifyOwnerPassword(s, currentPw) ->
                                errorMsg = "كلمة السر الحالية غير صحيحة"
                            newPw.trim().length < 4 ->
                                errorMsg = "أدخل كلمة سر من 4 أحرف أو أرقام على الأقل"
                            newPw.trim() != confirmPw.trim() ->
                                errorMsg = "كلمتا السر غير متطابقتين"
                            else -> {
                                val hash = LicensingConstants.sha256Hex(newPw.trim())
                                viewModel.updateOwnerPassword(
                                    enabled = true,
                                    passwordHash = hash,
                                    message = if (hasExisting) "تم تغيير كلمة سر صاحب المتجر" else "تم تعيين وتفعيل كلمة سر صاحب المتجر",
                                ) {
                                    showPasswordSetupDialog = false
                                }
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.height(48.dp).testTag("owner_pw_save_button"),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPasswordSetupDialog = false },
                    modifier = Modifier.height(48.dp),
                ) { Text("إلغاء") }
            },
        )
    }
}
