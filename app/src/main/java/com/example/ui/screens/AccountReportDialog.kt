package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.SouthWest
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Account
import com.example.data.AccountingEngine
import com.example.data.DaftarLedger
import com.example.data.ReportPeriod
import com.example.data.fmtMoney
import com.example.ui.components.AccountIcon
import com.example.ui.components.MoneyText
import com.example.ui.components.PillTone
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.StatusPill
import com.example.ui.components.copyPlainText
import com.example.ui.theme.DaftarThemeTokens

@Composable
fun AccountIncomingReportDialog(
    account: Account,
    ledger: DaftarLedger,
    onDismiss: () -> Unit,
    onCopied: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    var period by remember { mutableStateOf(ReportPeriod.ALL) }
    val report = remember(ledger, account.id, period) {
        AccountingEngine.accountIncomingReport(ledger, account.id, period)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
                .testTag("account_incoming_report_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AccountIcon(account = account, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "سجل حركات الحساب والمرتجعات",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.muted,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_account_report_button"),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                    }
                }

                SegmentedTabs(
                    items = ReportPeriod.entries,
                    selected = period,
                    labelOf = { it.label },
                    onSelect = { period = it },
                    modifier = Modifier.fillMaxWidth(),
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.goodSoft,
                    border = BorderStroke(1.dp, tokens.good.copy(alpha = 0.25f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "إجمالي الوارد (${period.label})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.good,
                                )
                                MoneyText(
                                    amount = report.totalIncoming,
                                    currency = cur,
                                    color = tokens.good,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                StatusPill(
                                    text = "${report.entries.size} حركة",
                                    tone = PillTone.GOOD,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "الرصيد الحالي: ${fmtMoney(report.currentBalance)} $cur",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (report.returnsTotal > 0.004) {
                                    Text(
                                        text = "الصافي: ${fmtMoney(report.netTotal)} $cur",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        val breakdown = buildList {
                            if (report.salesTotal > 0.004) add("مبيعات: ${fmtMoney(report.salesTotal)}")
                            if (report.returnsTotal > 0.004) add("مرتجعات: -${fmtMoney(report.returnsTotal)}")
                            if (report.receiptsTotal > 0.004) add("سندات قبض: ${fmtMoney(report.receiptsTotal)}")
                            if (report.transfersTotal > 0.004) add("تحويلات: ${fmtMoney(report.transfersTotal)}")
                            if (report.openingAmount > 0.004) add("افتتاحي: ${fmtMoney(report.openingAmount)}")
                        }
                        if (breakdown.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(breakdown) { item ->
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, tokens.line),
                                    ) {
                                        Text(
                                            text = item,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (report.entries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp)
                            .background(tokens.surface2, RoundedCornerShape(12.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SouthWest,
                                contentDescription = null,
                                tint = tokens.muted,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = "لا توجد حركات مسجلة في هذه الفترة",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.muted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 310.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(report.entries, key = { it.id }) { entry ->
                            val isReturn = entry.isOutgoing
                            val tone = when (entry.kindLabel) {
                                "مبيعات" -> PillTone.GOOD
                                "مرتجع" -> PillTone.BAD
                                "سند قبض" -> PillTone.BRAND
                                else -> PillTone.NEUTRAL
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("account_entry_${entry.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isReturn) tokens.badSoft.copy(alpha = 0.45f) else tokens.surface2,
                                border = BorderStroke(
                                    1.dp,
                                    if (isReturn) tokens.bad.copy(alpha = 0.35f) else tokens.line,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            StatusPill(entry.kindLabel, tone)
                                        }
                                        if (entry.subtitle.isNotBlank()) {
                                            Text(
                                                text = entry.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = entry.dateText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.muted,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isReturn) "-${fmtMoney(entry.amount)} $cur" else "+${fmtMoney(entry.amount)} $cur",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isReturn) tokens.bad else tokens.good,
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = tokens.line)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val text = AccountingEngine.buildAccountIncomingReportText(
                                account = account,
                                period = period,
                                report = report,
                                settings = ledger.settings,
                            )
                            copyPlainText(context, "account_incoming_${account.id}", text)
                            onCopied()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_account_report_button"),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("نسخ التقرير")
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("إغلاق")
                    }
                }
            }
        }
    }
}
