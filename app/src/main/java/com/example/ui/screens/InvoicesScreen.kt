package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Account
import com.example.data.DaftarLedger
import com.example.data.Invoice
import com.example.data.fmtDateTime
import com.example.data.fmtMoney
import com.example.ui.DaftarViewModel
import com.example.ui.components.AccountIcon
import com.example.ui.components.DaftarCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MoneyText
import com.example.ui.components.PillTone
import com.example.ui.components.SearchBarField
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.StatusPill
import com.example.ui.theme.DaftarThemeTokens

private enum class InvoiceFilter(val label: String) {
    ALL("الكل"),
    SALES("مبيعات"),
    RETURNS("مرتجعات"),
    CREDIT("آجلة"),
}

@Composable
fun InvoicesScreen(
    ledger: DaftarLedger,
    viewModel: DaftarViewModel,
    onOpenReceipt: (Invoice) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    var filter by remember { mutableStateOf(InvoiceFilter.ALL) }
    var search by remember { mutableStateOf("") }
    var returnTarget by remember { mutableStateOf<Invoice?>(null) }
    var deleteTarget by remember { mutableStateOf<Invoice?>(null) }

    val filtered = remember(ledger.invoices, filter, search) {
        val q = search.trim().lowercase()
        ledger.invoices.filter { inv ->
            val fOk = when (filter) {
                InvoiceFilter.ALL -> true
                InvoiceFilter.SALES -> inv.kind == "sale"
                InvoiceFilter.RETURNS -> inv.kind == "return"
                InvoiceFilter.CREDIT -> inv.kind == "sale" && (inv.total - inv.paid) > 0.01
            }
            val qOk = q.isBlank() ||
                inv.number.lowercase().contains(q) ||
                com.example.data.displayCustomerLabel(inv.customerName).lowercase().contains(q)
            fOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SearchBarField(
                query = search,
                onQueryChange = { search = it },
                placeholder = "ابحث برقم الفاتورة أو اسم العميل...",
            )
            SegmentedTabs(
                items = InvoiceFilter.entries,
                selected = filter,
                labelOf = { it.label },
                onSelect = { filter = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.ReceiptLong,
                title = "لا توجد فواتير",
                subtitle = "الفواتير الصادرة من الكاشير والمرتجعات ستظهر هنا",
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { inv ->
                    val remaining = (inv.total - inv.paid).coerceAtLeast(0.0)
                    val isReturn = inv.kind == "return"
                    val splits = remember(inv) { inv.parsedPayments() }
                    val receivingLabel = remember(splits, ledger.accounts) {
                        splits.joinToString(" ، ") { s ->
                            ledger.accounts.firstOrNull { it.id == s.accountId }?.name
                                ?: s.accountName.ifBlank { s.accountId }
                        }
                    }
                    val primaryAcc = remember(splits, ledger.accounts) {
                        splits.firstOrNull()?.let { s ->
                            ledger.accounts.firstOrNull { it.id == s.accountId }
                                ?: Account(id = s.accountId, name = s.accountName)
                        }
                    }
                    val alreadyReturned = remember(ledger.invoices, inv.id) {
                        ledger.invoices.any { it.kind == "return" && it.originalInvoiceId == inv.id }
                    }
                    DaftarCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onOpenReceipt(inv) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(inv.number, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    when {
                                        isReturn -> StatusPill("مرتجع", PillTone.BAD)
                                        remaining > 0.01 -> StatusPill("آجل (${fmtMoney(remaining)})", PillTone.WARN)
                                        else -> StatusPill("مدفوعة", PillTone.GOOD)
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${com.example.data.displayCustomerLabel(inv.customerName)} • ${inv.parsedItems().size} أصناف",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${fmtDateTime(inv.createdAt)}${if (!isReturn) " • الربح: ${fmtMoney(inv.profit)} $cur" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.muted,
                                )
                                if (primaryAcc != null && receivingLabel.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        AccountIcon(account = primaryAcc, size = 18.dp)
                                        Text(
                                            text = if (isReturn) "ردّ من: $receivingLabel" else "استلم في: $receivingLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (inv.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = inv.notes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MoneyText(
                                    amount = inv.total,
                                    currency = cur,
                                    color = if (isReturn) tokens.bad else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row {
                                    if (!isReturn && !alreadyReturned) {
                                        IconButton(
                                            onClick = { returnTarget = inv },
                                            modifier = Modifier.testTag("return_invoice_btn_${inv.id}"),
                                        ) {
                                            Icon(Icons.Outlined.Undo, contentDescription = "إرجاع الفاتورة", tint = tokens.warn, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (alreadyReturned) {
                                                viewModel.notify("لا يمكن حذف فاتورة تم إجراء مرتجع لها", isError = true)
                                            } else {
                                                deleteTarget = inv
                                            }
                                        },
                                        modifier = Modifier.testTag("delete_invoice_btn_${inv.id}"),
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = if (alreadyReturned) "غير قابلة للحذف لوجود مرتجع" else "حذف الفاتورة",
                                            tint = if (alreadyReturned) tokens.muted.copy(alpha = 0.45f) else tokens.bad,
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
    }

    returnTarget?.let { inv ->
        val activeAccounts = remember(ledger.accounts) { ledger.activeAccounts }
        val defaultRefundAcc = remember(activeAccounts) {
            activeAccounts.firstOrNull { it.isDefault } ?: activeAccounts.firstOrNull()
        }
        var selectedRefundAccId by remember(inv.id) {
            mutableStateOf(defaultRefundAcc?.id.orEmpty())
        }
        val selectedRefundAcc = remember(activeAccounts, selectedRefundAccId, defaultRefundAcc) {
            activeAccounts.firstOrNull { it.id == selectedRefundAccId } ?: defaultRefundAcc
        }

        AlertDialog(
            onDismissRequest = { returnTarget = null },
            title = { Text("إرجاع الفاتورة ${inv.number}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("سيتم إنشاء إشعار مرتجع كامل وإعادة الكميات إلى المخزون وعكس المبلغ المدفوع.")
                    if (inv.paid > 0.004 && activeAccounts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "سيُخصم المبلغ المُردّ (${fmtMoney(inv.paid)} $cur) من:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                activeAccounts.forEach { acc ->
                                    val selected = acc.id == selectedRefundAcc?.id
                                    Surface(
                                        onClick = { selectedRefundAccId = acc.id },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) tokens.brandSoft else tokens.surface2,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else tokens.line,
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("return_refund_account_${acc.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            AccountIcon(account = acc, size = 20.dp)
                                            Text(
                                                text = if (acc.isDefault) "${acc.name} (الأساسي)" else acc.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = "محدد",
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
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.requestOwnerAuth(
                        settings = ledger.settings,
                        reason = "أدخل كلمة سر صاحب المتجر لاعتماد مرتجع الفاتورة ${inv.number}.",
                    ) {
                        viewModel.returnInvoiceFully(
                            ledger = ledger,
                            invoice = inv,
                            refundAccountId = selectedRefundAcc?.id,
                        ) { returnTarget = null }
                    }
                }) { Text("اعتماد المرتجع") }
            },
            dismissButton = {
                TextButton(onClick = { returnTarget = null }) { Text("إلغاء") }
            },
        )
    }

    deleteTarget?.let { inv ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف ${inv.number}") },
            text = { Text("سيتم حذف الفاتورة وإعادة تعديل المخزون. هل تريد المتابعة؟") },
            confirmButton = {
                Button(onClick = {
                    viewModel.requestOwnerAuth(
                        settings = ledger.settings,
                        reason = "أدخل كلمة سر صاحب المتجر لحذف الفاتورة ${inv.number}.",
                    ) {
                        viewModel.deleteInvoice(ledger, inv)
                        deleteTarget = null
                    }
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("إلغاء") }
            },
        )
    }
}
