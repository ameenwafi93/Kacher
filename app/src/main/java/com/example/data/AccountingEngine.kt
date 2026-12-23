package com.example.data

import com.google.firebase.Timestamp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

fun round2(value: Double): Double = round(value * 100.0) / 100.0

fun round3(value: Double): Double = round(value * 1000.0) / 1000.0

fun round4(value: Double): Double = round(value * 10000.0) / 10000.0

private val kiloUnitTokens = setOf(
    "كيلو", "كغم", "كغ", "كجم", "كيلوغرام", "كيلوجرام", "kg", "kgs", "kilo",
)

private val weightUnitTokens = kiloUnitTokens + setOf(
    "غرام", "جرام", "جم", "غ", "g", "gr", "gm",
)

fun isKiloUnit(unit: String): Boolean {
    val norm = unit.trim().lowercase(Locale.ROOT)
    return norm in kiloUnitTokens
}

fun isWeightUnit(unit: String): Boolean {
    val norm = unit.trim().lowercase(Locale.ROOT)
    return norm in weightUnitTokens
}

fun formatWeightHint(qty: Double, unit: String): String {
    if (!isKiloUnit(unit) || qty <= 0.0) return ""
    val totalGrams = round(qty * 1000.0).toLong()
    val kg = totalGrams / 1000L
    val remGrams = totalGrams % 1000L
    return when {
        kg == 0L -> "$remGrams جم"
        remGrams == 0L -> ""
        else -> "$kg كغم و $remGrams جم"
    }
}

fun parseArabicNum(input: String): Double {
    if (input.isBlank()) return 0.0
    val normalized = buildString(input.length) {
        for (ch in input.trim()) {
            when (ch) {
                in '٠'..'٩' -> append('0' + (ch - '٠'))
                in '۰'..'۹' -> append('0' + (ch - '۰'))
                ',' -> append('.')
                '٫' -> append('.')
                '٬' -> Unit
                else -> append(ch)
            }
        }
    }
    return normalized.toDoubleOrNull() ?: 0.0
}

private val numSymbols = DecimalFormatSymbols(Locale.US)
private val moneyFormat = DecimalFormat("#,##0.00", numSymbols)
private val qtyFormat = DecimalFormat("#,##0.###", numSymbols)

fun fmtMoney(amount: Double): String {
    val clean = if (abs(amount) < 0.005) 0.0 else amount
    return moneyFormat.format(clean)
}

fun fmtQty(qty: Double): String {
    val clean = if (abs(qty) < 0.0005) 0.0 else qty
    return qtyFormat.format(clean)
}

fun fmtCurrency(amount: Double, currency: String): String = "${fmtMoney(amount)} $currency"

fun fmtDate(ts: Timestamp?): String {
    val date = ts?.toDate() ?: Date()
    return SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(date)
}

fun fmtDateTime(ts: Timestamp?): String {
    val date = ts?.toDate() ?: Date()
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ENGLISH).format(date)
}

fun fmtShortDay(date: Date): String {
    val cal = Calendar.getInstance().apply { time = date }
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> "سبت"
        Calendar.SUNDAY -> "أحد"
        Calendar.MONDAY -> "إثن"
        Calendar.TUESDAY -> "ثلا"
        Calendar.WEDNESDAY -> "أرب"
        Calendar.THURSDAY -> "خمي"
        Calendar.FRIDAY -> "جمع"
        else -> ""
    }
}

fun startOfDayMillis(offsetDays: Int = 0): Long {
    val cal = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, offsetDays)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun startOfMonthMillis(): Long {
    val cal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

enum class ReportPeriod(val label: String) {
    TODAY("اليوم"),
    WEEK("7 أيام"),
    MONTH("الشهر"),
    ALL("الكل"),
}

data class DailyBar(
    val label: String,
    val sales: Double,
    val isToday: Boolean,
)

data class TopProductStat(
    val productId: String,
    val name: String,
    val qty: Double,
    val unit: String,
    val revenue: Double,
    val profit: Double,
)

data class PeriodReport(
    val sales: Double,
    val returns: Double,
    val netSales: Double,
    val grossProfit: Double,
    val expenses: Double,
    val netProfit: Double,
    val purchases: Double,
    val cashIn: Double,
    val cashOut: Double,
    val invoiceCount: Int,
    val returnCount: Int,
    val topProducts: List<TopProductStat>,
    val expenseByCategory: Map<String, Double>,
)

data class StatementEntry(
    val timestampMillis: Long,
    val dateText: String,
    val title: String,
    val subtitle: String,
    val debit: Double,  // Increases balance (owed)
    val credit: Double, // Decreases balance (paid)
    val runningBalance: Double,
    val invoice: Invoice? = null,
    val purchase: Purchase? = null,
    val itemsSummary: String = "",
)

data class AccountIncomingEntry(
    val id: String,
    val timestampMillis: Long,
    val dateText: String,
    val kindLabel: String,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val isOutgoing: Boolean = false,
)

data class AccountIncomingReport(
    val totalIncoming: Double,
    val returnsTotal: Double = 0.0,
    val netTotal: Double = totalIncoming,
    val salesTotal: Double,
    val receiptsTotal: Double,
    val transfersTotal: Double,
    val openingAmount: Double,
    val currentBalance: Double,
    val entries: List<AccountIncomingEntry>,
)

object AccountingEngine {

    fun customerBalance(ledger: DaftarLedger, customerId: String): Double {
        val opening = ledger.customers.firstOrNull { it.id == customerId }?.openingBalance ?: 0.0
        var bal = opening
        for (inv in ledger.invoices) {
            if (inv.customerId == customerId) {
                val delta = inv.total - inv.paid
                bal += if (inv.kind == "return") -delta else delta
            }
        }
        for (v in ledger.vouchers) {
            if (v.kind == "receipt" && v.partyType == "customer" && v.partyId == customerId) {
                bal -= v.amount
            }
        }
        return round2(bal)
    }

    fun supplierBalance(ledger: DaftarLedger, supplierId: String): Double {
        val opening = ledger.suppliers.firstOrNull { it.id == supplierId }?.openingBalance ?: 0.0
        var bal = opening
        for (p in ledger.purchases) {
            if (p.supplierId == supplierId) {
                bal += (p.total - p.paid)
            }
        }
        for (v in ledger.vouchers) {
            if (v.kind == "payment" && v.partyType == "supplier" && v.partyId == supplierId) {
                bal -= v.amount
            }
        }
        return round2(bal)
    }

    fun accountBalance(ledger: DaftarLedger, accountId: String): Double {
        val opening = ledger.accounts.firstOrNull { it.id == accountId }?.openingBalance ?: 0.0
        var bal = opening
        for (inv in ledger.invoices) {
            for (split in inv.parsedPayments()) {
                if (split.accountId == accountId) {
                    bal += if (inv.kind == "return") -split.amount else split.amount
                }
            }
        }
        for (p in ledger.purchases) {
            for (split in p.parsedPayments()) {
                if (split.accountId == accountId) {
                    bal -= split.amount
                }
            }
        }
        for (v in ledger.vouchers) {
            when (v.kind) {
                "receipt" -> if (v.accountId == accountId) bal += v.amount
                "payment", "expense" -> if (v.accountId == accountId) bal -= v.amount
                "transfer" -> {
                    if (v.accountId == accountId) bal -= v.amount
                    if (v.toAccountId == accountId) bal += v.amount
                }
            }
        }
        return round2(bal)
    }

    fun accountHasActivity(ledger: DaftarLedger, accountId: String): Boolean {
        val acc = ledger.accounts.firstOrNull { it.id == accountId } ?: return false
        if (abs(acc.openingBalance) > 0.004) return true
        if (ledger.invoices.any { inv -> inv.parsedPayments().any { it.accountId == accountId && abs(it.amount) > 0.004 } }) return true
        if (ledger.purchases.any { p -> p.parsedPayments().any { it.accountId == accountId && abs(it.amount) > 0.004 } }) return true
        if (ledger.vouchers.any { v -> v.accountId == accountId || v.toAccountId == accountId }) return true
        return false
    }

    fun accountName(ledger: DaftarLedger, accountId: String): String =
        ledger.accounts.firstOrNull { it.id == accountId }?.name ?: "—"

    fun accountIncomingReport(
        ledger: DaftarLedger,
        accountId: String,
        period: ReportPeriod = ReportPeriod.ALL,
    ): AccountIncomingReport {
        val fromMillis = when (period) {
            ReportPeriod.TODAY -> startOfDayMillis(0)
            ReportPeriod.WEEK -> startOfDayMillis(-6)
            ReportPeriod.MONTH -> startOfMonthMillis()
            ReportPeriod.ALL -> 0L
        }

        val entries = mutableListOf<AccountIncomingEntry>()
        var salesTotal = 0.0
        var returnsTotal = 0.0
        var receiptsTotal = 0.0
        var transfersTotal = 0.0
        var openingAmount = 0.0

        val acc = ledger.accounts.firstOrNull { it.id == accountId }
        if (acc != null && acc.openingBalance > 0.004) {
            val accTs = acc.createdAt?.toDate()?.time ?: 0L
            if (period == ReportPeriod.ALL || accTs >= fromMillis) {
                val amt = round2(acc.openingBalance)
                openingAmount = amt
                entries.add(
                    AccountIncomingEntry(
                        id = "opening_${acc.id}",
                        timestampMillis = accTs,
                        dateText = fmtDate(acc.createdAt),
                        kindLabel = "افتتاحي",
                        title = "رصيد افتتاحي",
                        subtitle = acc.note.ifBlank { "الرصيد الافتتاحي للحساب" },
                        amount = amt,
                    )
                )
            }
        }

        for (inv in ledger.invoices) {
            val ts = inv.createdAt?.toDate()?.time ?: 0L
            if (ts < fromMillis) continue
            val isReturn = inv.kind == "return"
            val matched = inv.parsedPayments().filter { it.accountId == accountId && it.amount > 0.004 }
            matched.forEachIndexed { idx, split ->
                val amt = round2(split.amount)
                val customer = displayCustomerLabel(inv.customerName)
                if (isReturn) {
                    returnsTotal += amt
                    val sub = if (inv.notes.isNotBlank()) "ردّ من الحساب • $customer • ${inv.notes}" else "ردّ من الحساب • $customer"
                    entries.add(
                        AccountIncomingEntry(
                            id = "ret_${inv.id}_$idx",
                            timestampMillis = ts,
                            dateText = fmtDateTime(inv.createdAt),
                            kindLabel = "مرتجع",
                            title = "مرتجع مبيعات ${inv.number}",
                            subtitle = sub,
                            amount = amt,
                            isOutgoing = true,
                        )
                    )
                } else {
                    salesTotal += amt
                    val sub = if (inv.notes.isNotBlank()) "$customer • ${inv.notes}" else customer
                    entries.add(
                        AccountIncomingEntry(
                            id = "inv_${inv.id}_$idx",
                            timestampMillis = ts,
                            dateText = fmtDateTime(inv.createdAt),
                            kindLabel = "مبيعات",
                            title = "فاتورة بيع ${inv.number}",
                            subtitle = sub,
                            amount = amt,
                        )
                    )
                }
            }
        }

        for (v in ledger.vouchers) {
            val ts = v.createdAt?.toDate()?.time ?: 0L
            if (ts < fromMillis || v.amount <= 0.004) continue
            when {
                v.kind == "receipt" && v.accountId == accountId -> {
                    val amt = round2(v.amount)
                    receiptsTotal += amt
                    val party = v.partyName.ifBlank { "قبض عام" }
                    val sub = if (v.notes.isNotBlank()) "$party • ${v.notes}" else party
                    entries.add(
                        AccountIncomingEntry(
                            id = "v_rec_${v.id}",
                            timestampMillis = ts,
                            dateText = fmtDateTime(v.createdAt),
                            kindLabel = "سند قبض",
                            title = "سند قبض ${v.number}",
                            subtitle = sub,
                            amount = amt,
                        )
                    )
                }
                v.kind == "transfer" && v.toAccountId == accountId -> {
                    val amt = round2(v.amount)
                    transfersTotal += amt
                    val fromName = "من ${accountName(ledger, v.accountId)}"
                    val sub = if (v.notes.isNotBlank()) "$fromName • ${v.notes}" else fromName
                    entries.add(
                        AccountIncomingEntry(
                            id = "v_tr_${v.id}",
                            timestampMillis = ts,
                            dateText = fmtDateTime(v.createdAt),
                            kindLabel = "تحويل وارد",
                            title = "تحويل وارد ${v.number}",
                            subtitle = sub,
                            amount = amt,
                        )
                    )
                }
            }
        }

        val sorted = entries.sortedByDescending { it.timestampMillis }
        val total = round2(salesTotal + receiptsTotal + transfersTotal + openingAmount)
        val cleanReturns = round2(returnsTotal)
        val net = round2(total - cleanReturns)
        return AccountIncomingReport(
            totalIncoming = total,
            returnsTotal = cleanReturns,
            netTotal = net,
            salesTotal = round2(salesTotal),
            receiptsTotal = round2(receiptsTotal),
            transfersTotal = round2(transfersTotal),
            openingAmount = round2(openingAmount),
            currentBalance = accountBalance(ledger, accountId),
            entries = sorted,
        )
    }

    fun buildAccountIncomingReportText(
        account: Account,
        period: ReportPeriod,
        report: AccountIncomingReport,
        settings: ShopSettings,
    ): String {
        val cur = settings.currency
        val sb = StringBuilder()
        sb.appendLine("${settings.shopName} — تقرير حركات الحساب")
        sb.appendLine("الحساب: ${account.name} (${period.label})")
        sb.appendLine("إجمالي الوارد: ${fmtMoney(report.totalIncoming)} $cur (${report.entries.size} حركة)")
        if (report.returnsTotal > 0.004) {
            sb.appendLine("إجمالي المرتجعات المُردّة: -${fmtMoney(report.returnsTotal)} $cur")
            sb.appendLine("الصافي بعد المرتجعات: ${fmtMoney(report.netTotal)} $cur")
        }
        sb.appendLine("الرصيد الحالي: ${fmtMoney(report.currentBalance)} $cur")
        sb.appendLine("———————————————")
        if (report.entries.isEmpty()) {
            sb.appendLine("لا توجد حركات مسجلة في هذه الفترة")
        } else {
            report.entries.take(25).forEach { e ->
                val signed = if (e.isOutgoing) "-${fmtMoney(e.amount)}" else "+${fmtMoney(e.amount)}"
                sb.appendLine("${e.dateText} | ${e.title} ($signed $cur)")
                if (e.subtitle.isNotBlank()) sb.appendLine("  ${e.subtitle}")
            }
        }
        return sb.toString().trim()
    }

    fun totalCashBalance(ledger: DaftarLedger): Double =
        round2(ledger.accounts.sumOf { accountBalance(ledger, it.id) })

    fun totalReceivables(ledger: DaftarLedger): Double =
        round2(ledger.customers.sumOf { customerBalance(ledger, it.id).coerceAtLeast(0.0) })

    fun totalPayables(ledger: DaftarLedger): Double =
        round2(ledger.suppliers.sumOf { supplierBalance(ledger, it.id).coerceAtLeast(0.0) })

    fun inventoryValue(ledger: DaftarLedger): Double =
        round2(ledger.products.sumOf { (it.stock.coerceAtLeast(0.0)) * it.cost })

    fun lowStockProducts(ledger: DaftarLedger): List<Product> =
        ledger.products.filter { it.stock <= it.lowStockAlert }.sortedBy { it.stock }

    fun last7DaysBars(ledger: DaftarLedger): List<DailyBar> {
        val bars = mutableListOf<DailyBar>()
        for (offset in -6..0) {
            val start = startOfDayMillis(offset)
            val end = startOfDayMillis(offset + 1)
            val sales = ledger.invoices
                .filter {
                    val t = it.createdAt?.toDate()?.time ?: 0L
                    t in start until end
                }
                .sumOf { if (it.kind == "return") -it.total else it.total }
            bars.add(
                DailyBar(
                    label = if (offset == 0) "اليوم" else fmtShortDay(Date(start)),
                    sales = round2(sales.coerceAtLeast(0.0)),
                    isToday = offset == 0,
                )
            )
        }
        return bars
    }

    fun computeReport(ledger: DaftarLedger, period: ReportPeriod): PeriodReport {
        val fromMillis = when (period) {
            ReportPeriod.TODAY -> startOfDayMillis(0)
            ReportPeriod.WEEK -> startOfDayMillis(-6)
            ReportPeriod.MONTH -> startOfMonthMillis()
            ReportPeriod.ALL -> 0L
        }

        val invs = ledger.invoices.filter { (it.createdAt?.toDate()?.time ?: 0L) >= fromMillis }
        val purs = ledger.purchases.filter { (it.createdAt?.toDate()?.time ?: 0L) >= fromMillis }
        val vous = ledger.vouchers.filter { (it.createdAt?.toDate()?.time ?: 0L) >= fromMillis }

        var sales = 0.0
        var returns = 0.0
        var grossProfit = 0.0
        var cashIn = 0.0
        var cashOut = 0.0
        var saleCount = 0
        var returnCount = 0

        val prodStats = mutableMapOf<String, TopProductStat>()

        for (inv in invs) {
            if (inv.kind == "return") {
                returns += inv.total
                grossProfit -= inv.profit
                cashOut += inv.paid
                returnCount++
            } else {
                sales += inv.total
                grossProfit += inv.profit
                cashIn += inv.paid
                saleCount++
                for (line in inv.parsedItems()) {
                    val key = line.productId.ifBlank { line.name }
                    val prev = prodStats[key]
                    val rev = line.qty * line.price
                    val prof = (line.price - line.cost) * line.qty
                    prodStats[key] = TopProductStat(
                        productId = line.productId,
                        name = line.name,
                        qty = round2((prev?.qty ?: 0.0) + line.qty),
                        unit = line.unit,
                        revenue = round2((prev?.revenue ?: 0.0) + rev),
                        profit = round2((prev?.profit ?: 0.0) + prof),
                    )
                }
            }
        }

        var purchases = 0.0
        for (p in purs) {
            purchases += p.total
            cashOut += p.paid
        }

        var expenses = 0.0
        val expCats = mutableMapOf<String, Double>()
        for (v in vous) {
            when (v.kind) {
                "receipt" -> cashIn += v.amount
                "payment" -> cashOut += v.amount
                "expense" -> {
                    expenses += v.amount
                    cashOut += v.amount
                    val cat = v.category.ifBlank { "مصروفات عامة" }
                    expCats[cat] = round2((expCats[cat] ?: 0.0) + v.amount)
                }
            }
        }

        val netSales = round2(sales - returns)
        val netProfit = round2(grossProfit - expenses)
        return PeriodReport(
            sales = round2(sales),
            returns = round2(returns),
            netSales = netSales,
            grossProfit = round2(grossProfit),
            expenses = round2(expenses),
            netProfit = netProfit,
            purchases = round2(purchases),
            cashIn = round2(cashIn),
            cashOut = round2(cashOut),
            invoiceCount = saleCount,
            returnCount = returnCount,
            topProducts = prodStats.values.sortedByDescending { it.revenue }.take(8),
            expenseByCategory = expCats.entries.sortedByDescending { it.value }.associate { it.key to it.value },
        )
    }

    fun customerStatement(ledger: DaftarLedger, customerId: String): List<StatementEntry> {
        val c = ledger.customers.firstOrNull { it.id == customerId } ?: return emptyList()
        data class Raw(
            val ts: Long,
            val date: String,
            val title: String,
            val sub: String,
            val debit: Double,
            val credit: Double,
            val invoice: Invoice? = null,
            val itemsSummary: String = "",
        )
        val rows = mutableListOf<Raw>()
        if (abs(c.openingBalance) > 0.004) {
            rows.add(
                Raw(
                    ts = c.createdAt?.toDate()?.time ?: 0L,
                    date = fmtDate(c.createdAt),
                    title = "رصيد افتتاحي",
                    sub = "",
                    debit = c.openingBalance.coerceAtLeast(0.0),
                    credit = (-c.openingBalance).coerceAtLeast(0.0),
                )
            )
        }
        ledger.invoices.filter { it.customerId == customerId }.forEach { inv ->
            val ts = inv.createdAt?.toDate()?.time ?: 0L
            val parsed = inv.parsedItems()
            val summary = parsed.joinToString(" • ") { "${fmtQty(it.qty)} ${it.name}" }
            if (inv.kind == "return") {
                rows.add(
                    Raw(
                        ts = ts,
                        date = fmtDateTime(inv.createdAt),
                        title = "مرتجع ${inv.number}",
                        sub = if (inv.paid > 0) "رد نقدي: ${fmtMoney(inv.paid)}" else "خُصم من الحساب",
                        debit = inv.paid,
                        credit = inv.total,
                        invoice = inv,
                        itemsSummary = summary,
                    )
                )
            } else {
                rows.add(
                    Raw(
                        ts = ts,
                        date = fmtDateTime(inv.createdAt),
                        title = "فاتورة بيع ${inv.number}",
                        sub = if (inv.paid > 0) "مدفوع: ${fmtMoney(inv.paid)}" else "آجل بالكامل",
                        debit = inv.total,
                        credit = inv.paid,
                        invoice = inv,
                        itemsSummary = summary,
                    )
                )
            }
        }
        ledger.vouchers.filter { it.kind == "receipt" && it.partyType == "customer" && it.partyId == customerId }.forEach { v ->
            rows.add(
                Raw(
                    ts = v.createdAt?.toDate()?.time ?: 0L,
                    date = fmtDateTime(v.createdAt),
                    title = "سند قبض ${v.number}",
                    sub = v.notes.ifBlank { accountName(ledger, v.accountId) },
                    debit = 0.0,
                    credit = v.amount,
                )
            )
        }
        var running = 0.0
        return rows.sortedBy { it.ts }.map { r ->
            running = round2(running + r.debit - r.credit)
            StatementEntry(
                timestampMillis = r.ts,
                dateText = r.date,
                title = r.title,
                subtitle = r.sub,
                debit = r.debit,
                credit = r.credit,
                runningBalance = running,
                invoice = r.invoice,
                itemsSummary = r.itemsSummary,
            )
        }
    }

    fun supplierStatement(ledger: DaftarLedger, supplierId: String): List<StatementEntry> {
        val s = ledger.suppliers.firstOrNull { it.id == supplierId } ?: return emptyList()
        data class Raw(
            val ts: Long,
            val date: String,
            val title: String,
            val sub: String,
            val debit: Double,
            val credit: Double,
            val purchase: Purchase? = null,
            val itemsSummary: String = "",
        )
        val rows = mutableListOf<Raw>()
        if (abs(s.openingBalance) > 0.004) {
            rows.add(
                Raw(
                    ts = s.createdAt?.toDate()?.time ?: 0L,
                    date = fmtDate(s.createdAt),
                    title = "رصيد افتتاحي",
                    sub = "",
                    debit = s.openingBalance.coerceAtLeast(0.0),
                    credit = (-s.openingBalance).coerceAtLeast(0.0),
                )
            )
        }
        ledger.purchases.filter { it.supplierId == supplierId }.forEach { p ->
            val parsed = p.parsedItems()
            val summary = parsed.joinToString(" • ") { "${fmtQty(it.qty)} ${it.name}" }
            rows.add(
                Raw(
                    ts = p.createdAt?.toDate()?.time ?: 0L,
                    date = fmtDateTime(p.createdAt),
                    title = "مشتريات ${p.number}",
                    sub = if (p.paid > 0) "مدفوع: ${fmtMoney(p.paid)}" else "آجل بالكامل",
                    debit = p.total,
                    credit = p.paid,
                    purchase = p,
                    itemsSummary = summary,
                )
            )
        }
        ledger.vouchers.filter { it.kind == "payment" && it.partyType == "supplier" && it.partyId == supplierId }.forEach { v ->
            rows.add(
                Raw(
                    ts = v.createdAt?.toDate()?.time ?: 0L,
                    date = fmtDateTime(v.createdAt),
                    title = "سند صرف ${v.number}",
                    sub = v.notes.ifBlank { accountName(ledger, v.accountId) },
                    debit = 0.0,
                    credit = v.amount,
                )
            )
        }
        var running = 0.0
        return rows.sortedBy { it.ts }.map { r ->
            running = round2(running + r.debit - r.credit)
            StatementEntry(
                timestampMillis = r.ts,
                dateText = r.date,
                title = r.title,
                subtitle = r.sub,
                debit = r.debit,
                credit = r.credit,
                runningBalance = running,
                purchase = r.purchase,
                itemsSummary = r.itemsSummary,
            )
        }
    }

    fun buildReceiptText(invoice: Invoice, settings: ShopSettings): String {
        val cur = settings.currency
        val sb = StringBuilder()
        sb.appendLine(settings.shopName)
        if (settings.phone.isNotBlank()) sb.appendLine("هاتف: ${settings.phone}")
        sb.appendLine("———————————————")
        sb.appendLine(if (invoice.kind == "return") "إشعار مرتجع: ${invoice.number}" else "فاتورة بيع: ${invoice.number}")
        sb.appendLine("التاريخ: ${fmtDateTime(invoice.createdAt)}")
        sb.appendLine("العميل: ${displayCustomerLabel(invoice.customerName)}")
        sb.appendLine("———————————————")
        for (line in invoice.parsedItems()) {
            sb.appendLine("${line.name}")
            sb.appendLine("  ${fmtQty(line.qty)} ${line.unit} × ${fmtMoney(line.price)} = ${fmtMoney(line.qty * line.price)} $cur")
        }
        sb.appendLine("———————————————")
        if (invoice.discount > 0.0) {
            sb.appendLine("المجموع: ${fmtMoney(invoice.subtotal)} $cur")
            sb.appendLine("الخصم: -${fmtMoney(invoice.discount)} $cur")
        }
        sb.appendLine("الإجمالي: ${fmtMoney(invoice.total)} $cur")
        sb.appendLine("المدفوع: ${fmtMoney(invoice.paid)} $cur")
        val splits = invoice.parsedPayments()
        if (splits.isNotEmpty()) {
            sb.appendLine("طريقة الدفع: " + splits.joinToString(" ، ") { "${it.accountName.ifBlank { it.accountId }} (${fmtMoney(it.amount)} $cur)" })
        }
        val rem = round2(invoice.total - invoice.paid)
        if (rem > 0.004) sb.appendLine("المتبقي (آجل): ${fmtMoney(rem)} $cur")
        if (invoice.notes.isNotBlank()) sb.appendLine("ملاحظة: ${invoice.notes}")
        sb.appendLine("———————————————")
        sb.append("شكراً لتعاملكم معنا")
        return sb.toString()
    }

    fun buildPartyStatementText(
        partyName: String,
        balance: Double,
        entries: List<StatementEntry>,
        settings: ShopSettings,
        isSupplier: Boolean = false,
    ): String {
        val cur = settings.currency
        val sb = StringBuilder()
        sb.appendLine("${settings.shopName} — كشف حساب")
        sb.appendLine(if (isSupplier) "المورد: $partyName" else "العميل: $partyName")
        sb.appendLine("الرصيد الحالي: ${fmtMoney(balance)} $cur")
        sb.appendLine("———————————————")
        entries.takeLast(25).forEach { e ->
            sb.appendLine("${e.dateText} | ${e.title}")
            val inv = e.invoice
            if (inv != null) {
                val items = inv.parsedItems()
                if (items.isNotEmpty()) {
                    sb.appendLine("  الأصناف:")
                    items.forEach { item ->
                        sb.appendLine("   • ${item.name} (${fmtQty(item.qty)} ${item.unit} × ${fmtMoney(item.price)} = ${fmtMoney(item.qty * item.price)} $cur)")
                    }
                }
                if (inv.discount > 0.0) {
                    sb.appendLine("  المجموع: ${fmtMoney(inv.subtotal)} | الخصم: -${fmtMoney(inv.discount)} $cur")
                }
                sb.appendLine("  إجمالي الفاتورة: ${fmtMoney(inv.total)} $cur | المدفوع: ${fmtMoney(inv.paid)} $cur")
                val rem = round2(inv.total - inv.paid)
                if (rem > 0.004) {
                    sb.appendLine("  المتبقي (آجل): ${fmtMoney(rem)} $cur")
                }
                if (inv.notes.isNotBlank()) {
                    sb.appendLine("  ملاحظة: ${inv.notes}")
                }
            } else if (e.purchase != null) {
                val p = e.purchase
                val items = p.parsedItems()
                if (items.isNotEmpty()) {
                    sb.appendLine("  الأصناف:")
                    items.forEach { item ->
                        sb.appendLine("   • ${item.name} (${fmtQty(item.qty)} ${item.unit} × ${fmtMoney(item.price)} = ${fmtMoney(item.qty * item.price)} $cur)")
                    }
                }
                sb.appendLine("  الإجمالي: ${fmtMoney(p.total)} $cur | المدفوع: ${fmtMoney(p.paid)} $cur")
            }
            if (e.debit > 0) sb.appendLine("  الحركة (عليه): +${fmtMoney(e.debit)} $cur")
            if (e.credit > 0) sb.appendLine("  الحركة (له): -${fmtMoney(e.credit)} $cur")
            sb.appendLine("  الرصيد التراكمي: ${fmtMoney(e.runningBalance)} $cur")
            sb.appendLine("- - - - - - - - - - -")
        }
        sb.appendLine("———————————————")
        sb.appendLine("الرصيد النهائي المستحق: ${fmtMoney(balance)} $cur")
        return sb.toString().trim()
    }

    fun cleanWhatsAppPhone(rawPhone: String, countryCode: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.isBlank()) return ""
        val cc = countryCode.filter { it.isDigit() }.ifBlank { "972" }
        return when {
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith(cc) -> digits
            digits.startsWith("0") -> cc + digits.drop(1)
            else -> cc + digits
        }
    }
}
