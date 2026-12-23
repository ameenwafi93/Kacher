package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AccountingEngine
import com.example.data.DaftarLedger
import com.example.data.Voucher
import com.example.data.fmtDateTime
import com.example.data.parseArabicNum
import com.example.ui.DaftarViewModel
import com.example.ui.components.DaftarCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MoneyText
import com.example.ui.components.PillTone
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.StatusPill
import com.example.ui.theme.DaftarThemeTokens

private enum class VoucherFilter(val label: String, val kind: String?) {
    ALL("الكل", null),
    RECEIPT("قبض", "receipt"),
    PAYMENT("صرف", "payment"),
    EXPENSE("مصروفات", "expense"),
    TRANSFER("تحويلات", "transfer"),
}

private val QUICK_EXPENSE_CATEGORIES = listOf(
    "كهرباء ومياه",
    "إيجار",
    "رواتب",
    "نقل ومواصلات",
    "صيانة",
    "مستلزمات",
    "أخرى",
)

@Composable
fun VouchersScreen(
    ledger: DaftarLedger,
    viewModel: DaftarViewModel,
    isBusy: Boolean,
) {
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    var filter by remember { mutableStateOf(VoucherFilter.ALL) }
    var dialogKind by remember { mutableStateOf<String?>(null) }
    var lockDialogToExpense by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Voucher?>(null) }

    val filtered = remember(ledger.vouchers, filter) {
        if (filter.kind == null) ledger.vouchers else ledger.vouchers.filter { it.kind == filter.kind }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            SegmentedTabs(
                items = VoucherFilter.entries,
                selected = filter,
                labelOf = { it.label },
                onSelect = { filter = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )

            OutlinedButton(
                onClick = {
                    lockDialogToExpense = true
                    dialogKind = "expense"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                    .height(48.dp)
                    .testTag("vouchers_record_expense_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, tokens.bad.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = tokens.badSoft,
                    contentColor = tokens.bad,
                ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Payments,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = "  تسجيل مصروف",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = if (filter == VoucherFilter.EXPENSE) "لا توجد مصروفات" else "لا توجد سندات",
                    subtitle = "سجّل سندات القبض من العملاء، الصرف للموردين، المصروفات اليومية أو التحويل بين الحسابات",
                    actionLabel = if (filter == VoucherFilter.EXPENSE) "تسجيل مصروف" else "إضافة سند جديد",
                    onAction = {
                        lockDialogToExpense = filter == VoucherFilter.EXPENSE
                        dialogKind = if (filter == VoucherFilter.EXPENSE) "expense" else "receipt"
                    },
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { v ->
                        val (label, tone) = when (v.kind) {
                            "receipt" -> "سند قبض" to PillTone.GOOD
                            "payment" -> "سند صرف" to PillTone.WARN
                            "expense" -> "مصروف" to PillTone.BAD
                            else -> "تحويل داخلي" to PillTone.BRAND
                        }
                        val accName = AccountingEngine.accountName(ledger, v.accountId)
                        val detail = when (v.kind) {
                            "transfer" -> "$accName ← ${AccountingEngine.accountName(ledger, v.toAccountId)}"
                            "expense" -> "${v.category.ifBlank { "مصروف عام" }} • $accName"
                            else -> "${v.partyName.ifBlank { "حركة مباشرة" }} • $accName"
                        }
                        DaftarCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(v.number, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        StatusPill(label, tone)
                                    }
                                    Text(detail, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${fmtDateTime(v.createdAt)}${if (v.notes.isNotBlank()) " • ${v.notes}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.muted,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    MoneyText(
                                        amount = v.amount,
                                        currency = cur,
                                        color = when (v.kind) {
                                            "receipt" -> tokens.good
                                            "expense", "payment" -> tokens.bad
                                            else -> MaterialTheme.colorScheme.primary
                                        },
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    IconButton(onClick = { deleteTarget = v }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف السند", tint = tokens.bad, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                lockDialogToExpense = false
                dialogKind = if (filter == VoucherFilter.EXPENSE) "expense" else "receipt"
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 92.dp)
                .testTag("vouchers_fab_add"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "سند جديد")
        }
    }

    dialogKind?.let { initialKind ->
        NewVoucherDialog(
            ledger = ledger,
            isBusy = isBusy,
            initialKind = initialKind,
            lockKind = lockDialogToExpense,
            onDismiss = { dialogKind = null },
            onSave = { kind, partyType, partyId, partyName, accId, toAccId, cat, amount, notes ->
                viewModel.createVoucher(ledger, kind, partyType, partyId, partyName, accId, toAccId, cat, amount, notes) {
                    dialogKind = null
                }
            },
        )
    }

    deleteTarget?.let { v ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف ${v.number}") },
            text = { Text("سيتم إلغاء أثر هذا السند على الحسابات والأرصدة مع حفظ نسخة دائمة منه في سجل الحركات. هل تريد المتابعة؟") },
            confirmButton = {
                Button(onClick = {
                    viewModel.requestOwnerAuth(
                        settings = ledger.settings,
                        reason = "أدخل كلمة سر صاحب المتجر لحذف السند ${v.number}.",
                    ) {
                        viewModel.deleteVoucher(ledger, v)
                        deleteTarget = null
                    }
                }) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("إلغاء") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewVoucherDialog(
    ledger: DaftarLedger,
    isBusy: Boolean,
    initialKind: String = "receipt",
    lockKind: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, Double, String) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    var kind by remember(initialKind) { mutableStateOf(initialKind) }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("كهرباء ومياه") }
    var notes by remember { mutableStateOf("") }

    var accExpanded by remember { mutableStateOf(false) }
    var selectedAcc by remember(ledger.activeAccounts) {
        mutableStateOf(ledger.activeAccounts.firstOrNull { it.isDefault } ?: ledger.activeAccounts.firstOrNull())
    }
    var toAccExpanded by remember { mutableStateOf(false) }
    var selectedToAcc by remember(ledger.activeAccounts) {
        mutableStateOf(ledger.activeAccounts.firstOrNull { it.id != selectedAcc?.id })
    }

    var partyExpanded by remember { mutableStateOf(false) }
    var selectedCust by remember { mutableStateOf(ledger.customers.firstOrNull()) }
    var selectedSup by remember { mutableStateOf(ledger.suppliers.firstOrNull()) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (lockKind && kind == "expense") "تسجيل مصروف" else "إضافة سند جديد",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "إغلاق") }
                }

                if (!lockKind) {
                    SegmentedTabs(
                        items = listOf("receipt", "payment", "expense", "transfer"),
                        selected = kind,
                        labelOf = {
                            when (it) {
                                "receipt" -> "قبض"
                                "payment" -> "صرف"
                                "expense" -> "مصروف"
                                else -> "تحويل"
                            }
                        },
                        onSelect = { kind = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("المبلغ ($cur) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("voucher_amount_input"),
                )

                if (kind == "receipt") {
                    ExposedDropdownMenuBox(expanded = partyExpanded, onExpandedChange = { partyExpanded = it }) {
                        OutlinedTextField(
                            value = selectedCust?.name ?: "بدون عميل (قبض عام)",
                            onValueChange = {}, readOnly = true, label = { Text("من العميل") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = partyExpanded, onDismissRequest = { partyExpanded = false }) {
                            DropdownMenuItem(text = { Text("بدون عميل (قبض عام)") }, onClick = { selectedCust = null; partyExpanded = false })
                            ledger.customers.forEach { c ->
                                DropdownMenuItem(text = { Text(c.name) }, onClick = { selectedCust = c; partyExpanded = false })
                            }
                        }
                    }
                } else if (kind == "payment") {
                    ExposedDropdownMenuBox(expanded = partyExpanded, onExpandedChange = { partyExpanded = it }) {
                        OutlinedTextField(
                            value = selectedSup?.name ?: "بدون مورد (صرف عام)",
                            onValueChange = {}, readOnly = true, label = { Text("إلى المورد") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = partyExpanded, onDismissRequest = { partyExpanded = false }) {
                            DropdownMenuItem(text = { Text("بدون مورد (صرف عام)") }, onClick = { selectedSup = null; partyExpanded = false })
                            ledger.suppliers.forEach { s ->
                                DropdownMenuItem(text = { Text(s.name) }, onClick = { selectedSup = s; partyExpanded = false })
                            }
                        }
                    }
                } else if (kind == "expense") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(QUICK_EXPENSE_CATEGORIES) { preset ->
                            FilterChip(
                                selected = category.trim() == preset,
                                onClick = { category = preset },
                                label = { Text(preset) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("بند المصروف (إيجار، كهرباء، رواتب...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("expense_category_input"),
                    )
                }

                ExposedDropdownMenuBox(expanded = accExpanded, onExpandedChange = { accExpanded = it }) {
                    OutlinedTextField(
                        value = selectedAcc?.name ?: "اختر الحساب",
                        onValueChange = {}, readOnly = true,
                        label = { Text(if (kind == "transfer") "من الحساب" else "الحساب المالي") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                        ledger.activeAccounts.forEach { a ->
                            DropdownMenuItem(text = { Text(a.name) }, onClick = { selectedAcc = a; accExpanded = false })
                        }
                    }
                }

                if (kind == "transfer") {
                    ExposedDropdownMenuBox(expanded = toAccExpanded, onExpandedChange = { toAccExpanded = it }) {
                        OutlinedTextField(
                            value = selectedToAcc?.name ?: "اختر الحساب المستلم",
                            onValueChange = {}, readOnly = true,
                            label = { Text("إلى الحساب") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toAccExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = toAccExpanded, onDismissRequest = { toAccExpanded = false }) {
                            ledger.activeAccounts.forEach { a ->
                                DropdownMenuItem(text = { Text(a.name) }, onClick = { selectedToAcc = a; toAccExpanded = false })
                            }
                        }
                    }
                }

                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات / بيان") }, modifier = Modifier.fillMaxWidth())

                val amount = parseArabicNum(amountText)
                val canSave = amount > 0.0 && selectedAcc != null &&
                    (kind != "transfer" || (selectedToAcc != null && selectedToAcc?.id != selectedAcc?.id)) && !isBusy

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val (pt, pid, pname) = when (kind) {
                                "receipt" -> if (selectedCust != null) Triple("customer", selectedCust!!.id, selectedCust!!.name) else Triple("other", "", "قبض عام")
                                "payment" -> if (selectedSup != null) Triple("supplier", selectedSup!!.id, selectedSup!!.name) else Triple("other", "", "صرف عام")
                                else -> Triple("none", "", "")
                            }
                            onSave(
                                kind, pt, pid, pname,
                                selectedAcc?.id ?: "",
                                if (kind == "transfer") selectedToAcc?.id ?: "" else "",
                                if (kind == "expense") category else "",
                                amount,
                                notes,
                            )
                        },
                        enabled = canSave,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_voucher_button"),
                        shape = RoundedCornerShape(10.dp),
                    ) { Text(if (kind == "expense") "حفظ المصروف" else "حفظ السند") }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(10.dp)) { Text("إلغاء") }
                }
            }
        }
    }
}
