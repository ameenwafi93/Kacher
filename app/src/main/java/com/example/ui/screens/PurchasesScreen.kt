package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DaftarLedger
import com.example.data.LineItem
import com.example.data.PaymentSplit
import com.example.data.Purchase
import com.example.data.fmtDateTime
import com.example.data.fmtMoney
import com.example.data.fmtQty
import com.example.data.parseArabicNum
import com.example.data.round2
import com.example.ui.DaftarViewModel
import com.example.ui.components.DaftarCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MoneyText
import com.example.ui.components.PillTone
import com.example.ui.components.PosSoundEffects
import com.example.ui.components.StatusPill
import com.example.ui.theme.DaftarThemeTokens

@Composable
fun PurchasesScreen(
    ledger: DaftarLedger,
    viewModel: DaftarViewModel,
    isBusy: Boolean,
) {
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    var showNew by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Purchase?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (ledger.purchases.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.ShoppingBag,
                title = "لا توجد مشتريات مسجلة",
                subtitle = "سجّل فواتير الشراء من الموردين ليتم تحديث المخزون والتكلفة تلقائياً",
                actionLabel = "فاتورة مشتريات جديدة",
                onAction = { showNew = true },
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(ledger.purchases, key = { it.id }) { pur ->
                    val rem = (pur.total - pur.paid).coerceAtLeast(0.0)
                    DaftarCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(pur.number, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (rem > 0.01) StatusPill("متبقٍ ${fmtMoney(rem)}", PillTone.WARN)
                                    else StatusPill("مدفوعة", PillTone.GOOD)
                                }
                                Text(pur.supplierName.ifBlank { "مورد عام" }, style = MaterialTheme.typography.bodySmall)
                                Text("${pur.parsedItems().size} أصناف • ${fmtDateTime(pur.createdAt)}", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MoneyText(amount = pur.total, currency = cur, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { deleteTarget = pur }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = tokens.bad, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showNew = true },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 92.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "فاتورة مشتريات جديدة")
        }
    }

    if (showNew) {
        NewPurchaseDialog(
            ledger = ledger,
            isBusy = isBusy,
            onDismiss = { showNew = false },
            onSave = { supId, supName, lines, payments, notes ->
                viewModel.createPurchase(ledger, supId, supName, lines, payments, notes) {
                    showNew = false
                }
            },
        )
    }

    deleteTarget?.let { p ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف ${p.number}") },
            text = { Text("سيتم خصم كميات الفاتورة من المخزون. هل تريد المتابعة؟") },
            confirmButton = {
                Button(onClick = {
                    viewModel.requestOwnerAuth(
                        settings = ledger.settings,
                        reason = "أدخل كلمة سر صاحب المتجر لحذف فاتورة المشتريات ${p.number}.",
                    ) {
                        viewModel.deletePurchase(ledger, p)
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
private fun NewPurchaseDialog(
    ledger: DaftarLedger,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, List<LineItem>, List<PaymentSplit>, String) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    var supExpanded by remember { mutableStateOf(false) }
    var selectedSup by remember { mutableStateOf(ledger.suppliers.firstOrNull()) }
    var prodExpanded by remember { mutableStateOf(false) }
    var selectedProd by remember { mutableStateOf(ledger.products.firstOrNull()) }
    var qtyText by remember { mutableStateOf("1") }
    var costText by remember { mutableStateOf(ledger.products.firstOrNull()?.let { fmtQty(it.cost) } ?: "") }
    val lines = remember { mutableStateListOf<LineItem>() }
    val total = round2(lines.sumOf { it.qty * it.price })
    var paidText by remember { mutableStateOf("0") }
    var accExpanded by remember { mutableStateOf(false) }
    var selectedAcc by remember(ledger.activeAccounts) {
        mutableStateOf(
            ledger.activeAccounts.firstOrNull { it.isDefault } ?: ledger.activeAccounts.firstOrNull()
        )
    }
    var notes by remember { mutableStateOf("") }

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
                    Text("فاتورة مشتريات جديدة", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "إغلاق") }
                }

                ExposedDropdownMenuBox(expanded = supExpanded, onExpandedChange = { supExpanded = it }) {
                    OutlinedTextField(
                        value = selectedSup?.name ?: "مورد عام (بدون سجل)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("المورد") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = supExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = supExpanded, onDismissRequest = { supExpanded = false }) {
                        DropdownMenuItem(text = { Text("مورد عام (بدون سجل)") }, onClick = { selectedSup = null; supExpanded = false })
                        ledger.suppliers.forEach { s ->
                            DropdownMenuItem(text = { Text(s.name) }, onClick = { selectedSup = s; supExpanded = false })
                        }
                    }
                }

                if (ledger.products.isNotEmpty()) {
                    HorizontalDivider(color = tokens.line)
                    Text("إضافة صنف للفاتورة", style = MaterialTheme.typography.labelLarge)
                    ExposedDropdownMenuBox(expanded = prodExpanded, onExpandedChange = { prodExpanded = it }) {
                        OutlinedTextField(
                            value = selectedProd?.name ?: "اختر صنفاً",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = prodExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = prodExpanded, onDismissRequest = { prodExpanded = false }) {
                            ledger.products.forEach { p ->
                                DropdownMenuItem(text = { Text(p.name) }, onClick = {
                                    selectedProd = p
                                    costText = fmtQty(p.cost)
                                    prodExpanded = false
                                })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = costText, onValueChange = { costText = it }, label = { Text("سعر الشراء ($cur)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        Button(
                            onClick = {
                                val p = selectedProd ?: return@Button
                                val q = parseArabicNum(qtyText)
                                val c = parseArabicNum(costText)
                                if (q > 0) {
                                    lines.add(LineItem(p.id, p.name, p.unit, "small", 1.0, q, c, c))
                                    PosSoundEffects.playItemAdded()
                                    val newTotal = round2(lines.sumOf { it.qty * it.price })
                                    paidText = fmtQty(newTotal)
                                    qtyText = "1"
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(54.dp),
                        ) { Text("إضافة") }
                    }
                } else {
                    Text("أضف أصنافاً من شاشة الأصناف أولاً لتتمكن من شرائها.", color = tokens.bad, style = MaterialTheme.typography.bodySmall)
                }

                if (lines.isNotEmpty()) {
                    HorizontalDivider(color = tokens.line)
                    lines.forEachIndexed { idx, l ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${l.name} (${fmtQty(l.qty)} × ${fmtMoney(l.price)})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text("${fmtMoney(l.qty * l.price)} $cur", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = { lines.removeAt(idx) }) { Icon(Icons.Outlined.Close, contentDescription = "إزالة", modifier = Modifier.size(16.dp)) }
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = tokens.surface2, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("إجمالي المشتريات", fontWeight = FontWeight.SemiBold)
                            MoneyText(amount = total, currency = cur, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedTextField(value = paidText, onValueChange = { paidText = it }, label = { Text("المدفوع للمورد ($cur)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    ExposedDropdownMenuBox(expanded = accExpanded, onExpandedChange = { accExpanded = it }) {
                        OutlinedTextField(
                            value = selectedAcc?.name ?: "اختر الحساب",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("حساب الدفع") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                            ledger.activeAccounts.forEach { acc ->
                                DropdownMenuItem(text = { Text(acc.name) }, onClick = { selectedAcc = acc; accExpanded = false })
                            }
                        }
                    }
                }

                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val paid = parseArabicNum(paidText).coerceIn(0.0, total)
                            val acc = selectedAcc
                            val splits = if (paid > 0.004 && acc != null) listOf(PaymentSplit(acc.id, acc.name, paid)) else emptyList()
                            onSave(selectedSup?.id ?: "", selectedSup?.name ?: "مورد عام", lines.toList(), splits, notes)
                        },
                        enabled = lines.isNotEmpty() && !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) { Text("حفظ المشتريات") }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(10.dp)) { Text("إلغاء") }
                }
            }
        }
    }
}
