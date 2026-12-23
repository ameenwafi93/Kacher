package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AssignmentReturn
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AccountingEngine
import com.example.data.DaftarLedger
import com.example.data.Invoice
import com.example.data.fmtMoney
import com.example.data.fmtQty
import com.example.data.parseArabicNum
import com.example.data.round2
import com.example.ui.DaftarViewModel
import com.example.ui.components.DaftarCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MoneyText
import com.example.ui.components.PillTone
import com.example.ui.components.ReceiptDialog
import com.example.ui.components.SearchBarField
import com.example.ui.components.StatusPill
import com.example.ui.components.sharePlainText
import com.example.ui.theme.DaftarThemeTokens

private data class PartyItem(
    val id: String,
    val name: String,
    val phone: String,
    val notes: String,
    val openingBalance: Double,
    val balance: Double,
)

@Composable
fun PartiesScreen(
    ledger: DaftarLedger,
    viewModel: DaftarViewModel,
    isSupplier: Boolean,
    isBusy: Boolean,
) {
    val tokens = DaftarThemeTokens.colors
    val context = LocalContext.current
    val cur = ledger.settings.currency
    var search by remember { mutableStateOf("") }
    var debtOnly by remember { mutableStateOf(false) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<PartyItem?>(null) }
    var statementTarget by remember { mutableStateOf<PartyItem?>(null) }
    var deleteTarget by remember { mutableStateOf<PartyItem?>(null) }
    var blockedDeleteTarget by remember { mutableStateOf<PartyItem?>(null) }

    val allParties = remember(ledger, isSupplier) {
        if (isSupplier) {
            ledger.suppliers.map {
                PartyItem(it.id, it.name, it.phone, it.notes, it.openingBalance, AccountingEngine.supplierBalance(ledger, it.id))
            }
        } else {
            ledger.customers.map {
                PartyItem(it.id, it.name, it.phone, it.notes, it.openingBalance, AccountingEngine.customerBalance(ledger, it.id))
            }
        }
    }

    val totalBalance = remember(allParties) { allParties.sumOf { it.balance.coerceAtLeast(0.0) } }
    val filtered = remember(allParties, search, debtOnly) {
        val q = search.trim().lowercase()
        allParties.filter { p ->
            val okDebt = !debtOnly || p.balance > 0.01
            val okQ = q.isBlank() || p.name.lowercase().contains(q) || p.phone.contains(q)
            okDebt && okQ
        }.sortedByDescending { it.balance }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSupplier) tokens.warnSoft else tokens.brandSoft,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = if (isSupplier) "إجمالي المستحق للموردين" else "إجمالي ديون العملاء (لك)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSupplier) tokens.warn else MaterialTheme.colorScheme.primary,
                            )
                            MoneyText(
                                amount = totalBalance,
                                currency = cur,
                                color = if (isSupplier) tokens.warn else MaterialTheme.colorScheme.primary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        StatusPill("${allParties.size} ${if (isSupplier) "مورد" else "عميل"}", PillTone.NEUTRAL)
                    }
                }
            }

            item {
                SearchBarField(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = if (isSupplier) "ابحث عن مورد..." else "ابحث عن عميل...",
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !debtOnly, onClick = { debtOnly = false }, label = { Text("الكل") })
                    FilterChip(
                        selected = debtOnly,
                        onClick = { debtOnly = true },
                        label = { Text(if (isSupplier) "لهم رصيد مستحق" else "عليهم دين") },
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = if (isSupplier) Icons.Outlined.LocalShipping else Icons.Outlined.PeopleOutline,
                        title = if (isSupplier) "لا يوجد موردون" else "لا يوجد عملاء",
                        subtitle = if (isSupplier) "أضف مورديك لتسجيل فواتير المشتريات والدفعات" else "أضف عملاءك لمتابعة البيع الآجل والدفعات",
                        actionLabel = if (isSupplier) "إضافة مورد" else "إضافة عميل",
                        onAction = {
                            editing = null
                            showForm = true
                        },
                    )
                }
            } else {
                items(filtered, key = { it.id }) { p ->
                    DaftarCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp),
                        onClick = { statementTarget = p },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                if (p.phone.isNotBlank()) {
                                    Text(p.phone, style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                                }
                                if (p.notes.isNotBlank()) {
                                    Text(p.notes, style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MoneyText(
                                    amount = p.balance,
                                    currency = cur,
                                    color = when {
                                        p.balance > 0.01 && isSupplier -> tokens.bad
                                        p.balance > 0.01 -> tokens.good
                                        else -> tokens.muted
                                    },
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row {
                                    if (p.phone.isNotBlank()) {
                                        IconButton(onClick = {
                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${p.phone}"))
                                            context.startActivity(intent)
                                        }) {
                                            Icon(Icons.Outlined.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(onClick = {
                                        viewModel.requestOwnerAuth(
                                            settings = ledger.settings,
                                            reason = "أدخل كلمة سر صاحب المتجر لتعديل بيانات «${p.name}».",
                                        ) {
                                            editing = p
                                            showForm = true
                                        }
                                    }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "تعديل", tint = tokens.muted, modifier = Modifier.size(18.dp))
                                    }
                                    val hasCustomerBalance = !isSupplier && kotlin.math.abs(p.balance) > 0.01
                                    IconButton(
                                        onClick = {
                                            if (hasCustomerBalance) {
                                                blockedDeleteTarget = p
                                            } else {
                                                viewModel.requestOwnerAuth(
                                                    settings = ledger.settings,
                                                    reason = "أدخل كلمة سر صاحب المتجر لحذف «${p.name}».",
                                                ) {
                                                    deleteTarget = p
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("party_delete_${p.id}"),
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "حذف",
                                            tint = if (hasCustomerBalance) tokens.muted.copy(alpha = 0.55f) else tokens.bad,
                                            modifier = Modifier.size(18.dp),
                                        )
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
                editing = null
                showForm = true
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 92.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(Icons.Outlined.Add, contentDescription = if (isSupplier) "إضافة مورد" else "إضافة عميل")
        }
    }

    if (showForm) {
        PartyFormDialog(
            isSupplier = isSupplier,
            initial = editing,
            currency = cur,
            isBusy = isBusy,
            onDismiss = { showForm = false },
            onSave = { name, phone, notes, openBal ->
                if (isSupplier) {
                    viewModel.saveSupplier(editing?.id, name, phone, notes, openBal) { showForm = false }
                } else {
                    viewModel.saveCustomer(editing?.id, name, phone, notes, openBal) { showForm = false }
                }
            },
        )
    }

    statementTarget?.let { party ->
        val entries = remember(ledger, party.id, isSupplier) {
            if (isSupplier) AccountingEngine.supplierStatement(ledger, party.id)
            else AccountingEngine.customerStatement(ledger, party.id)
        }
        val shareText = AccountingEngine.buildPartyStatementText(party.name, party.balance, entries, ledger.settings, isSupplier)
        var expandedEntryKeys by remember(party.id) { mutableStateOf(setOf<String>()) }
        var showAllDetails by remember(party.id) { mutableStateOf(false) }
        var selectedReceiptInvoice by remember { mutableStateOf<Invoice?>(null) }

        val invoicesCount = remember(entries) { entries.count { it.invoice != null } }

        Dialog(
            onDismissRequest = { statementTarget = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.90f),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, tokens.line),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (isSupplier) "كشف حساب مورد: ${party.name}" else "كشف حساب: ${party.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (party.phone.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${party.phone}"))
                                            context.startActivity(intent)
                                        },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Call,
                                            contentDescription = "اتصال",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "الرصيد الحالي: ${fmtMoney(party.balance)} $cur",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when {
                                        party.balance > 0.01 && isSupplier -> tokens.bad
                                        party.balance > 0.01 -> tokens.good
                                        else -> tokens.muted
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                                if (party.balance > 0.01) {
                                    StatusPill(if (isSupplier) "مستحق له" else "مستحق عليه", PillTone.WARN)
                                } else if (party.balance < -0.01) {
                                    StatusPill(if (isSupplier) "دائن لنا" else "له نقود", PillTone.GOOD)
                                } else {
                                    StatusPill("خالص", PillTone.NEUTRAL)
                                }
                            }
                        }
                        IconButton(onClick = { statementTarget = null }) {
                            Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                        }
                    }

                    // Action bar & stats
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${entries.size} حركة • ${invoicesCount} فواتير",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.muted,
                        )
                        if (invoicesCount > 0) {
                            TextButton(
                                onClick = { showAllDetails = !showAllDetails },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = if (showAllDetails) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (showAllDetails) "طي تفاصيل الفواتير" else "إبراز تفاصيل الفواتير",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.line)

                    // Statement Entries
                    if (entries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "لا توجد حركات مسجلة لهذا الحساب بعد",
                                color = tokens.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            entries.forEach { e ->
                                val entryKey = "${e.title}_${e.timestampMillis}"
                                val isExpanded = showAllDetails || expandedEntryKeys.contains(entryKey)
                                val inv = e.invoice
                                val purch = e.purchase

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (isExpanded && (inv != null || purch != null)) 1.5.dp else 1.dp,
                                            color = if (isExpanded && (inv != null || purch != null)) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else tokens.line,
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .let { m ->
                                            if (inv != null || purch != null) {
                                                m.clickable {
                                                    expandedEntryKeys = if (expandedEntryKeys.contains(entryKey)) {
                                                        expandedEntryKeys - entryKey
                                                    } else {
                                                        expandedEntryKeys + entryKey
                                                    }
                                                }
                                            } else m
                                        },
                                    color = if (isExpanded && (inv != null || purch != null)) tokens.brandSoft.copy(alpha = 0.4f) else tokens.surface2,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        // Row header
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = when {
                                                        inv?.kind == "return" -> tokens.badSoft
                                                        inv != null -> tokens.brandSoft
                                                        purch != null -> tokens.brandSoft
                                                        e.credit > 0 -> tokens.goodSoft
                                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                                    },
                                                    modifier = Modifier.size(36.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                        Icon(
                                                            imageVector = when {
                                                                inv?.kind == "return" -> Icons.Outlined.AssignmentReturn
                                                                inv != null -> Icons.Outlined.ReceiptLong
                                                                purch != null -> Icons.Outlined.LocalShipping
                                                                e.credit > 0 -> Icons.Outlined.Payments
                                                                else -> Icons.Outlined.AccountBalance
                                                            },
                                                            contentDescription = null,
                                                            tint = when {
                                                                inv?.kind == "return" -> tokens.bad
                                                                inv != null -> MaterialTheme.colorScheme.primary
                                                                purch != null -> MaterialTheme.colorScheme.primary
                                                                e.credit > 0 -> tokens.good
                                                                else -> tokens.muted
                                                            },
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Text(
                                                            text = e.title,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                        if (inv != null) {
                                                            val rem = round2(inv.total - inv.paid)
                                                            if (inv.kind == "return") {
                                                                StatusPill("مرتجع", PillTone.BAD)
                                                            } else if (rem > 0.004) {
                                                                StatusPill("آجل", PillTone.WARN)
                                                            } else {
                                                                StatusPill("مسددة", PillTone.GOOD)
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = "${e.dateText}${if (e.subtitle.isNotBlank()) " • ${e.subtitle}" else ""}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = tokens.muted,
                                                    )
                                                    if (!isExpanded && e.itemsSummary.isNotBlank()) {
                                                        Text(
                                                            text = "الأصناف: ${e.itemsSummary}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }

                                            Column(horizontalAlignment = Alignment.End) {
                                                if (e.debit > 0) Text("+${fmtMoney(e.debit)}", color = tokens.bad, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                if (e.credit > 0) Text("-${fmtMoney(e.credit)}", color = tokens.good, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                Text("رصيد: ${fmtMoney(e.runningBalance)}", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                                                if (inv != null || purch != null) {
                                                    Icon(
                                                        imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                        contentDescription = if (isExpanded) "طي التفاصيل" else "عرض التفاصيل",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }

                                        // Highlighted Invoice Details when expanded
                                        if (isExpanded && inv != null) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, tokens.line),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        text = "تفاصيل أصناف الفاتورة (${inv.parsedItems().size}):",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    inv.parsedItems().forEach { item ->
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(item.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                                                Text(
                                                                    "${fmtQty(item.qty)} ${item.unit} × ${fmtMoney(item.price)} $cur",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = tokens.muted,
                                                                )
                                                            }
                                                            MoneyText(
                                                                amount = item.qty * item.price,
                                                                currency = cur,
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.Bold,
                                                            )
                                                        }
                                                        HorizontalDivider(color = tokens.line.copy(alpha = 0.5f))
                                                    }

                                                    // Financial breakdown
                                                    if (inv.discount > 0.0) {
                                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                            Text("المجموع: ${fmtMoney(inv.subtotal)} $cur", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                                                            Text("الخصم: -${fmtMoney(inv.discount)} $cur", style = MaterialTheme.typography.labelSmall, color = tokens.good, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text("الإجمالي المطلوب: ${fmtMoney(inv.total)} $cur", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                                        Text("المدفوع: ${fmtMoney(inv.paid)} $cur", style = MaterialTheme.typography.bodySmall, color = tokens.good, fontWeight = FontWeight.SemiBold)
                                                    }

                                                    val remDebt = round2(inv.total - inv.paid)
                                                    if (remDebt > 0.004) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = tokens.badSoft,
                                                            modifier = Modifier.fillMaxWidth(),
                                                        ) {
                                                            Text(
                                                                text = "المتبقي آجل على حساب ${party.name}: ${fmtMoney(remDebt)} $cur",
                                                                color = tokens.bad,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                            )
                                                        }
                                                    }

                                                    val splits = inv.parsedPayments()
                                                    if (splits.isNotEmpty()) {
                                                        Text(
                                                            text = "طريقة الدفع: " + splits.joinToString(" ، ") { "${it.accountName.ifBlank { it.accountId }} (${fmtMoney(it.amount)} $cur)" },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = tokens.muted,
                                                        )
                                                    }
                                                    if (inv.notes.isNotBlank()) {
                                                        Text(
                                                            text = "ملاحظات الفاتورة: ${inv.notes}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = tokens.muted,
                                                        )
                                                    }

                                                    // Action buttons
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(top = 4.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        OutlinedButton(
                                                            onClick = { selectedReceiptInvoice = inv },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(38.dp),
                                                            shape = RoundedCornerShape(8.dp),
                                                        ) {
                                                            Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("عرض / طباعة", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                val receiptText = AccountingEngine.buildReceiptText(inv, ledger.settings)
                                                                sharePlainText(context, "فاتورة ${inv.number}", receiptText)
                                                            },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(38.dp),
                                                            shape = RoundedCornerShape(8.dp),
                                                        ) {
                                                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("مشاركة الفاتورة", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Highlighted Purchase Details for suppliers
                                        if (isExpanded && purch != null) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, tokens.line),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        text = "تفاصيل أصناف المشتريات (${purch.parsedItems().size}):",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    purch.parsedItems().forEach { item ->
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(item.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                                                Text(
                                                                    "${fmtQty(item.qty)} ${item.unit} × ${fmtMoney(item.price)} $cur",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = tokens.muted,
                                                                )
                                                            }
                                                            MoneyText(
                                                                amount = item.qty * item.price,
                                                                currency = cur,
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.Bold,
                                                            )
                                                        }
                                                        HorizontalDivider(color = tokens.line.copy(alpha = 0.5f))
                                                    }
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text("الإجمالي: ${fmtMoney(purch.total)} $cur", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                                        Text("المدفوع: ${fmtMoney(purch.paid)} $cur", style = MaterialTheme.typography.bodySmall, color = tokens.good, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.line)

                    // Bottom actions: Share statement / WhatsApp
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = { sharePlainText(context, "كشف حساب ${party.name}", shareText) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مشاركة الكشف مع التفاصيل")
                        }
                        if (party.phone.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val clean = AccountingEngine.cleanWhatsAppPhone(party.phone, ledger.settings.countryCode)
                                    val uri = Uri.parse("https://wa.me/$clean?text=${Uri.encode(shareText)}")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("واتساب")
                            }
                        }
                    }
                }
            }
        }

        selectedReceiptInvoice?.let { inv ->
            ReceiptDialog(
                invoice = inv,
                settings = ledger.settings,
                onDismiss = { selectedReceiptInvoice = null },
                onCopied = { viewModel.notify("تم نسخ نص الفاتورة") },
            )
        }
    }

    blockedDeleteTarget?.let { p ->
        AlertDialog(
            onDismissRequest = { blockedDeleteTarget = null },
            title = { Text("لا يمكن حذف العميل") },
            text = {
                val msg = if (p.balance > 0.01) {
                    "لا يمكن حذف «${p.name}» لأن في حسابه رصيداً مستحقاً بقيمة ${fmtMoney(p.balance)} $cur. يرجى تصفية الحساب ليصبح صفر أولاً."
                } else {
                    "لا يمكن حذف «${p.name}» لأن في حسابه نقوداً (رصيد دائن) بقيمة ${fmtMoney(-p.balance)} $cur. يرجى تصفية الحساب ليصبح صفر أولاً."
                }
                Text(msg)
            },
            confirmButton = {
                Button(onClick = { blockedDeleteTarget = null }) { Text("حسناً") }
            },
        )
    }

    deleteTarget?.let { p ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف ${p.name}") },
            text = {
                Text(
                    if (isSupplier) "هل أنت متأكد من حذف هذا السجل؟"
                    else "هل أنت متأكد من حذف العميل «${p.name}»؟ سيتم تسجيل عملية الحذف في سجل الحركات."
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (isSupplier) viewModel.deleteSupplier(p.id) else viewModel.deleteCustomer(ledger, p.id)
                    deleteTarget = null
                }) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun PartyFormDialog(
    isSupplier: Boolean,
    initial: PartyItem?,
    currency: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var opening by remember { mutableStateOf(initial?.let { fmtQty(it.openingBalance) } ?: "0") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = when {
                        initial == null && isSupplier -> "إضافة مورد جديد"
                        initial == null -> "إضافة عميل جديد"
                        isSupplier -> "تعديل المورد"
                        else -> "تعديل العميل"
                    },
                    style = MaterialTheme.typography.titleLarge,
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opening, onValueChange = { opening = it }, label = { Text("الرصيد الافتتاحي ($currency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSave(name, phone, notes, parseArabicNum(opening)) },
                        enabled = name.isNotBlank() && !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) { Text("حفظ") }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(10.dp)) { Text("إلغاء") }
                }
            }
        }
    }
}
