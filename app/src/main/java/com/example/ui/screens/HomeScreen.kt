package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccountingEngine
import com.example.data.DaftarLedger
import com.example.data.Invoice
import com.example.data.ReportPeriod
import com.example.data.fmtDateTime
import com.example.data.fmtMoney
import com.example.data.fmtQty
import com.example.ui.DaftarRoute
import com.example.ui.components.DaftarCard
import com.example.ui.components.MoneyText
import com.example.ui.components.PillTone
import com.example.ui.components.PosIcons
import com.example.ui.components.PosSoundEffects
import com.example.ui.components.SevenDaySalesChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.DaftarThemeTokens

@Composable
fun HomeScreen(
    ledger: DaftarLedger,
    onNavigate: (DaftarRoute) -> Unit,
    onOpenReceipt: (Invoice) -> Unit,
    onRecordExpense: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val primary = MaterialTheme.colorScheme.primary
    val cur = ledger.settings.currency
    val today = remember(ledger) { AccountingEngine.computeReport(ledger, ReportPeriod.TODAY) }
    val bars = remember(ledger) { AccountingEngine.last7DaysBars(ledger) }
    val totalCash = remember(ledger) { AccountingEngine.totalCashBalance(ledger) }
    val receivables = remember(ledger) { AccountingEngine.totalReceivables(ledger) }
    val payables = remember(ledger) { AccountingEngine.totalPayables(ledger) }
    val lowStock = remember(ledger) { AccountingEngine.lowStockProducts(ledger) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // First-launch onboarding banner when catalog is empty
        if (ledger.products.isEmpty() && ledger.invoices.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.brandSoft,
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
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
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = primary,
                            )
                            Text(
                                text = "أهلاً بك في ${ledger.settings.shopName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = primary,
                            )
                        }
                        Text(
                            text = "ابدأ بإضافة أصنافك يدوياً من شاشة الأصناف للبدء في تسجيل المبيعات.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Button(
                            onClick = {
                                PosSoundEffects.playNavTap()
                                onNavigate(DaftarRoute.PRODUCTS)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("إضافة صنف")
                        }
                    }
                }
            }
        }

        // Primary Hero KPI Card with atmospheric luminous gradient & geometric arcs
        item {
            val heroShape = RoundedCornerShape(22.dp)
            val heroHighlight = lerp(primary, Color.White, 0.22f)
            val heroDeep = lerp(primary, Color.Black, 0.28f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 10.dp,
                        shape = heroShape,
                        ambientColor = primary.copy(alpha = 0.30f),
                        spotColor = primary.copy(alpha = 0.42f),
                    )
                    .clip(heroShape)
                    .background(Brush.linearGradient(colors = listOf(heroHighlight, primary, heroDeep)))
                    .drawBehind {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.09f),
                            radius = size.height * 0.68f,
                            center = Offset(size.width * 0.92f, size.height * 0.12f),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = size.height * 0.48f,
                            center = Offset(size.width * 0.10f, size.height * 0.95f),
                        )
                    }
                    .border(1.dp, Color.White.copy(alpha = 0.22f), heroShape)
                    .padding(20.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color.White.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = "مبيعات اليوم الصافية",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(99.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${today.invoiceCount} فاتورة",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MoneyText(
                        amount = today.netSales,
                        currency = cur,
                        color = Color.White,
                        currencyColor = Color.White.copy(alpha = 0.85f),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.20f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                "صافي الربح اليوم",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f),
                            )
                            MoneyText(
                                amount = today.netProfit,
                                currency = cur,
                                color = Color.White,
                                currencyColor = Color.White.copy(alpha = 0.80f),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable {
                                    PosSoundEffects.playNavTap()
                                    onRecordExpense()
                                }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("hero_today_expenses"),
                        ) {
                            Text(
                                "مصروفات اليوم • تسجيل +",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.90f),
                            )
                            MoneyText(
                                amount = today.expenses,
                                currency = cur,
                                color = Color.White,
                                currencyColor = Color.White.copy(alpha = 0.80f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Secondary KPIs row with leading circular icons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DaftarCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    onClick = {
                        PosSoundEffects.playNavTap()
                        onNavigate(DaftarRoute.ACCOUNTS)
                    },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(tokens.brandSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = primary, modifier = Modifier.size(14.dp))
                        }
                        Text("إجمالي السيولة", style = MaterialTheme.typography.labelMedium, color = tokens.muted)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    MoneyText(amount = totalCash, currency = cur, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("${ledger.activeAccounts.size} حسابات نشطة", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                }
                DaftarCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    onClick = {
                        PosSoundEffects.playNavTap()
                        onNavigate(DaftarRoute.CUSTOMERS)
                    },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(tokens.goodSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = tokens.good, modifier = Modifier.size(14.dp))
                        }
                        Text("ديون العملاء", style = MaterialTheme.typography.labelMedium, color = tokens.muted)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    MoneyText(
                        amount = receivables,
                        currency = cur,
                        color = if (receivables > 0) tokens.good else MaterialTheme.colorScheme.onSurface,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("للموردين: ${fmtMoney(payables)}", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                }
            }
        }

        // Quick Actions Grid with spring press feedback & rounded icons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FeaturedCashierTile(
                    label = "كاشير",
                    modifier = Modifier.weight(1f).testTag("quick_pos"),
                    onClick = {
                        onNavigate(DaftarRoute.POS)
                    },
                )
                QuickActionTile(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    label = "سند جديد",
                    color = tokens.good,
                    bg = tokens.goodSoft,
                    modifier = Modifier.weight(1f).testTag("quick_voucher"),
                    onClick = {
                        PosSoundEffects.playNavTap()
                        onNavigate(DaftarRoute.VOUCHERS)
                    },
                )
                QuickActionTile(
                    icon = Icons.Rounded.LocalShipping,
                    label = "مشتريات",
                    color = tokens.warn,
                    bg = tokens.warnSoft,
                    modifier = Modifier.weight(1f).testTag("quick_purchase"),
                    onClick = {
                        PosSoundEffects.playNavTap()
                        onNavigate(DaftarRoute.PURCHASES)
                    },
                )
                QuickActionTile(
                    icon = Icons.Rounded.Analytics,
                    label = "التقارير",
                    color = primary,
                    bg = tokens.brandSoft,
                    modifier = Modifier.weight(1f).testTag("quick_reports"),
                    onClick = {
                        PosSoundEffects.playNavTap()
                        onNavigate(DaftarRoute.REPORTS)
                    },
                )
            }
        }

        // Prominent Record Expense quick button
        item {
            Surface(
                onClick = {
                    PosSoundEffects.playNavTap()
                    onRecordExpense()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_record_expense_button"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.5.dp,
                border = BorderStroke(1.dp, tokens.bad.copy(alpha = 0.28f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.badSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = tokens.bad,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تسجيل مصروف",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "إيجار، كهرباء، رواتب أو مصاريف المحل اليومية",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.badSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "تسجيل مصروف",
                            tint = tokens.bad,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // 7-day sales bar chart
        item {
            DaftarCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("مبيعات آخر 7 أيام", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = {
                        PosSoundEffects.playNavTap()
                        onNavigate(DaftarRoute.REPORTS)
                    }) {
                        Text("التقرير الكامل")
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                SevenDaySalesChart(bars = bars, currency = cur)
            }
        }

        // Low stock alerts
        if (lowStock.isNotEmpty()) {
            item {
                DaftarCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = tokens.warnSoft.copy(alpha = 0.55f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = tokens.warn, modifier = Modifier.size(22.dp))
                            Text(
                                text = "تنبيه مخزون منخفض (${lowStock.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.warn,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        TextButton(onClick = {
                            PosSoundEffects.playNavTap()
                            onNavigate(DaftarRoute.PRODUCTS)
                        }) {
                            Text("عرض الكل", color = tokens.warn)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    lowStock.take(4).forEachIndexed { idx, p ->
                        if (idx > 0) HorizontalDivider(color = tokens.warn.copy(alpha = 0.15f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = p.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            StatusPill(
                                text = if (p.stock <= 0) "نفذ (${fmtQty(p.stock)})" else "${fmtQty(p.stock)} ${p.unit}",
                                tone = if (p.stock <= 0) PillTone.BAD else PillTone.WARN,
                            )
                        }
                    }
                }
            }
        }

        // Recent Invoices
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("آخر الفواتير", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = {
                    PosSoundEffects.playNavTap()
                    onNavigate(DaftarRoute.INVOICES)
                }) {
                    Text("عرض السجل")
                }
            }
        }

        if (ledger.invoices.isEmpty()) {
            item {
                DaftarCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = tokens.muted)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("لا توجد فواتير بعد", style = MaterialTheme.typography.bodyMedium)
                            Text("اضغط على الكاشير لإصدار أول فاتورة بيع", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                        }
                        Button(
                            onClick = {
                                onNavigate(DaftarRoute.POS)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("بيع")
                        }
                    }
                }
            }
        } else {
            items(ledger.invoices.take(5), key = { it.id }) { inv ->
                val remaining = (inv.total - inv.paid).coerceAtLeast(0.0)
                DaftarCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    onClick = {
                        PosSoundEffects.playNavTap()
                        onOpenReceipt(inv)
                    },
                ) {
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
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        when {
                                            inv.kind == "return" -> tokens.badSoft
                                            remaining > 0.01 -> tokens.warnSoft
                                            else -> tokens.goodSoft
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = when {
                                        inv.kind == "return" -> tokens.bad
                                        remaining > 0.01 -> tokens.warn
                                        else -> tokens.good
                                    },
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(inv.number, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (inv.kind == "return") {
                                        StatusPill("مرتجع", PillTone.BAD)
                                    } else if (remaining > 0.01) {
                                        StatusPill("آجل", PillTone.WARN)
                                    } else {
                                        StatusPill("مدفوعة", PillTone.GOOD)
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${com.example.data.displayCustomerLabel(inv.customerName)} • ${fmtDateTime(inv.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        MoneyText(
                            amount = inv.total,
                            currency = cur,
                            color = if (inv.kind == "return") tokens.bad else MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    color: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "quick_tile_scale",
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, tokens.line),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 13.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(22.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun FeaturedCashierTile(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val highlight = lerp(primary, Color.White, 0.24f)
    val deep = lerp(primary, Color.Black, 0.24f)
    val shape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "featured_tile_scale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = primary.copy(alpha = 0.40f),
                spotColor = primary.copy(alpha = 0.50f),
            )
            .clip(shape)
            .background(Brush.linearGradient(colors = listOf(highlight, primary, deep)))
            .border(1.2.dp, Color.White.copy(alpha = 0.36f), shape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color.White.copy(alpha = 0.24f))
                    .border(1.2.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PosIcons.ModernCartFilled,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(25.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}
