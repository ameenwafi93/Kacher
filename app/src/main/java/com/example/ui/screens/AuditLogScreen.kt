package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AuditLogEntry
import com.example.data.DaftarLedger
import com.example.data.UiState
import com.example.ui.components.DaftarCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MoneyText
import com.example.ui.components.PillTone
import com.example.ui.components.SearchBarField
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.StatusPill
import com.example.ui.components.copyPlainText
import com.example.ui.components.sharePlainText
import com.example.ui.theme.DaftarThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AuditFilter(val label: String) {
    ALL("الكل"),
    DELETED("المحذوفة"),
    SALES("مبيعات ومرتجع"),
    PURCHASES("مشتريات"),
    VOUCHERS("سندات ودفع"),
}

@Composable
fun AuditLogScreen(
    auditLogState: UiState<List<AuditLogEntry>>,
    ledger: DaftarLedger,
    onNotify: (String) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val currency = ledger.settings.currency
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AuditFilter.ALL) }
    var selectedEntry by remember { mutableStateOf<AuditLogEntry?>(null) }

    when (auditLogState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        is UiState.Error -> {
            EmptyStateView(
                icon = Icons.Outlined.History,
                title = "تعذّر تحميل سجل الحركات",
                subtitle = auditLogState.message,
            )
        }
        is UiState.Success -> {
            val allEntries = auditLogState.data
            val deletedCount = remember(allEntries) { allEntries.count { it.action == "delete" } }
            val createdCount = remember(allEntries) { allEntries.count { it.action == "create" } }
            val filtered = remember(allEntries, filter, search) {
                val q = search.trim().lowercase()
                allEntries.filter { entry ->
                    val matchesFilter = when (filter) {
                        AuditFilter.ALL -> true
                        AuditFilter.DELETED -> entry.action == "delete"
                        AuditFilter.SALES -> entry.entityType in listOf("sale", "return")
                        AuditFilter.PURCHASES -> entry.entityType == "purchase"
                        AuditFilter.VOUCHERS -> entry.entityType in listOf("receipt", "payment", "expense", "transfer")
                    }
                    val matchesSearch = q.isEmpty() ||
                        entry.entityNumber.lowercase().contains(q) ||
                        entry.partyName.lowercase().contains(q) ||
                        entry.summary.lowercase().contains(q) ||
                        entry.details.lowercase().contains(q)
                    matchesFilter && matchesSearch
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("audit_log_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.brandSoft,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "سجل دائم وغير قابل للحذف أو التعديل",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    "جميع عمليات البيع والشراء والمرتجع والدفع وحذف العملاء تُحفظ هنا للأبد حتى لو حُذفت من النظام.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DaftarCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                            Text("إجمالي الحركات", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                            Text("${allEntries.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        DaftarCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                            Text("مسجّلة", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                            Text("$createdCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = tokens.good)
                        }
                        DaftarCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                            Text("محذوفة محفوظة", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                            Text("$deletedCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = tokens.bad)
                        }
                    }
                }

                item {
                    SearchBarField(
                        query = search,
                        onQueryChange = { search = it },
                        placeholder = "ابحث بالرقم أو الاسم أو التفاصيل...",
                    )
                }

                item {
                    SegmentedTabs(
                        items = AuditFilter.entries,
                        selected = filter,
                        labelOf = { it.label },
                        onSelect = { filter = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.History,
                            title = "لا توجد حركات مطابقة",
                            subtitle = "أي حركة مالية جديدة أو محذوفة ستظهر هنا تلقائياً بشكل دائم.",
                        )
                    }
                } else {
                    items(filtered, key = { it.id.ifBlank { "${it.entityNumber}_${it.action}_${it.entityId}" } }) { entry ->
                        AuditLogRow(
                            entry = entry,
                            currency = currency,
                            onClick = { selectedEntry = entry },
                        )
                    }
                }
            }
        }
    }

    selectedEntry?.let { entry ->
        AuditDetailDialog(
            entry = entry,
            currency = currency,
            onDismiss = { selectedEntry = null },
            onCopied = { onNotify("تم نسخ تفاصيل الحركة") },
        )
    }
}

@Composable
private fun AuditLogRow(
    entry: AuditLogEntry,
    currency: String,
    onClick: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val isDelete = entry.action == "delete"
    val dateText = remember(entry.createdAt) {
        entry.createdAt?.toDate()?.let {
            SimpleDateFormat("dd/MM/yyyy • HH:mm:ss", Locale.ENGLISH).format(it)
        } ?: "الآن"
    }
    val icon = when (entry.entityType) {
        "sale", "return" -> Icons.Outlined.ReceiptLong
        "purchase" -> Icons.Outlined.ShoppingBag
        "transfer" -> Icons.Outlined.SwapHoriz
        "reset" -> Icons.Outlined.RestartAlt
        "customer" -> Icons.Outlined.PeopleOutline
        else -> Icons.Outlined.AccountBalanceWallet
    }
    val typeLabel = auditEntityLabel(entry.entityType)

    DaftarCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audit_entry_${entry.id}"),
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isDelete) tokens.badSoft else tokens.goodSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isDelete) Icons.Outlined.DeleteForever else icon,
                    contentDescription = null,
                    tint = if (isDelete) tokens.bad else tokens.good,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = entry.summary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusPill(
                        text = if (isDelete) "محذوف" else "مسجّل",
                        tone = if (isDelete) PillTone.BAD else PillTone.GOOD,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$typeLabel • $dateText",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (entry.amount > 0.0) {
                        MoneyText(
                            amount = entry.amount,
                            currency = currency,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDelete) tokens.bad else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditDetailDialog(
    entry: AuditLogEntry,
    currency: String,
    onDismiss: () -> Unit,
    onCopied: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = DaftarThemeTokens.colors
    val isDelete = entry.action == "delete"
    val dateText = remember(entry.createdAt) {
        entry.createdAt?.toDate()?.let {
            SimpleDateFormat("dd/MM/yyyy • HH:mm:ss", Locale.ENGLISH).format(it)
        } ?: "الآن"
    }
    val fullBody = remember(entry, dateText, currency) {
        buildString {
            appendLine(entry.summary)
            appendLine("الحالة: ${if (isDelete) "تم الحذف (محفوظ في السجل الدائم)" else "تم التسجيل"}")
            appendLine("التاريخ والوقت: $dateText")
            if (entry.amount > 0.0) {
                appendLine("المبلغ: ${com.example.data.fmtMoney(entry.amount)} $currency")
            }
            if (entry.details.isNotBlank()) {
                appendLine("────────────")
                appendLine(entry.details)
            }
        }.trim()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.8f)
                .clip(RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                entry.entityNumber.isNotBlank() -> "سجل ${entry.entityNumber}"
                                entry.partyName.isNotBlank() -> "سجل ${entry.partyName}"
                                else -> "تفاصيل الحركة"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        StatusPill(
                            text = if (isDelete) "محذوف — نسخة محمية" else "مسجّل — نسخة محمية",
                            tone = if (isDelete) PillTone.BAD else PillTone.GOOD,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق", modifier = Modifier.size(26.dp))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.surface2)
                        .border(1.dp, tokens.line, RoundedCornerShape(14.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    Text(
                        text = fullBody,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 26.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = tokens.line)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = tokens.muted, modifier = Modifier.size(15.dp))
                    Text(
                        "هذا السجل للقراءة فقط ولا يمكن تعديله أو حذفه.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.muted,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { sharePlainText(context, "سجل حركة ${entry.entityNumber}", fullBody) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("مشاركة", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            copyPlainText(context, "audit_${entry.entityNumber}", fullBody)
                            onCopied()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, tokens.line),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("نسخ", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private fun auditEntityLabel(entityType: String): String = when (entityType) {
    "sale" -> "مبيعات"
    "return" -> "مرتجع"
    "purchase" -> "مشتريات"
    "receipt" -> "سند قبض"
    "payment" -> "سند صرف"
    "expense" -> "مصروف"
    "transfer" -> "تحويل"
    "reset" -> "تصفير بيانات"
    "customer" -> "العملاء"
    else -> "حركة مالية"
}
