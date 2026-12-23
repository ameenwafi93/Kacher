package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.data.Product
import com.example.data.fmtMoney
import com.example.data.fmtQty
import com.example.data.formatWeightHint
import com.example.data.isWeightUnit
import com.example.data.parseArabicNum
import com.example.data.round2
import com.example.data.round4
import com.example.ui.DaftarViewModel
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.DaftarCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MoneyText
import com.example.ui.components.PillTone
import com.example.ui.components.PosSoundEffects
import com.example.ui.components.SearchBarField
import com.example.ui.components.StatusPill
import com.example.ui.theme.DaftarThemeTokens
import com.example.ui.theme.ProductTileColors

@Composable
fun ProductsScreen(
    ledger: DaftarLedger,
    viewModel: DaftarViewModel,
    isBusy: Boolean,
) {
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    var search by remember { mutableStateOf("") }
    var lowOnly by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var adjustingProduct by remember { mutableStateOf<Product?>(null) }
    var deleteConfirm by remember { mutableStateOf<Product?>(null) }
    var showSearchScanner by remember { mutableStateOf(false) }
    var prefillBarcode by remember { mutableStateOf("") }

    val inventoryValue = remember(ledger.products) { AccountingEngine.inventoryValue(ledger) }
    val lowCount = remember(ledger.products) { ledger.products.count { it.stock <= it.lowStockAlert } }

    val filtered = remember(ledger.products, search, lowOnly) {
        val q = search.trim().lowercase()
        ledger.products.filter { p ->
            val okLow = !lowOnly || p.stock <= p.lowStockAlert
            val okQ = q.isBlank() ||
                p.name.lowercase().contains(q) ||
                p.barcode.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            okLow && okQ
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DaftarCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                        Text("عدد الأصناف", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                        Text("${ledger.products.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    DaftarCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                        Text("قيمة المخزون (بالتكلفة)", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                        MoneyText(amount = inventoryValue, currency = cur, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchBarField(
                        query = search,
                        onQueryChange = { search = it },
                        placeholder = "بحث في الأصناف أو الباركود...",
                        modifier = Modifier.weight(1f),
                        trailing = {
                            IconButton(
                                onClick = { showSearchScanner = true },
                                modifier = Modifier.testTag("products_scan_barcode_button"),
                            ) {
                                Icon(
                                    Icons.Outlined.QrCodeScanner,
                                    contentDescription = "مسح باركود لإضافة أو فتح صنف",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !lowOnly,
                        onClick = { lowOnly = false },
                        label = { Text("الكل (${ledger.products.size})") },
                    )
                    FilterChip(
                        selected = lowOnly,
                        onClick = { lowOnly = true },
                        label = { Text("منخفض / نافذ ($lowCount)") },
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.Inventory2,
                        title = "لا توجد أصناف",
                        subtitle = "أضف أول صنف مع سعر البيع والتكلفة والوحدة الكبرى إن وجدت",
                        actionLabel = "إضافة صنف جديد",
                        onAction = {
                            editingProduct = null
                            prefillBarcode = ""
                            showForm = true
                        },
                    )
                }
            } else {
                items(filtered, key = { it.id }) { p ->
                    val tileColor = ProductTileColors[p.colorIndex.toInt().coerceIn(0, ProductTileColors.lastIndex)]
                    val margin = if (p.price > 0) ((p.price - p.cost) / p.price * 100.0) else 0.0
                    DaftarCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp),
                        onClick = {
                            viewModel.requestOwnerAuth(
                                settings = ledger.settings,
                                reason = "أدخل كلمة سر صاحب المتجر لتعديل الصنف «${p.name}».",
                            ) {
                                editingProduct = p
                                prefillBarcode = ""
                                showForm = true
                            }
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(tileColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(p.name.take(1).ifEmpty { "ص" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "بيع ${p.unit}: ${fmtMoney(p.price)} $cur • تكلفة: ${fmtMoney(p.cost)} $cur",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.muted,
                                    )
                                    Text(
                                        text = "هامش الربح: ${String.format(java.util.Locale.US, "%.0f%%", margin)}${if (p.category.isNotBlank()) " • ${p.category}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (margin >= 0) tokens.good else tokens.bad,
                                    )
                                    if (isWeightUnit(p.unit)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.Scale,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = "يُباع بالوزن (${p.unit}) أو بالقيمة ($cur)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(
                                        onClick = { adjustingProduct = p },
                                        shape = RoundedCornerShape(99.dp),
                                        color = when {
                                            p.stock <= 0 -> tokens.badSoft
                                            p.stock <= p.lowStockAlert -> tokens.warnSoft
                                            else -> tokens.goodSoft
                                        },
                                    ) {
                                        Text(
                                            text = "${fmtQty(p.stock)} ${p.unit}",
                                            color = when {
                                                p.stock <= 0 -> tokens.bad
                                                p.stock <= p.lowStockAlert -> tokens.warn
                                                else -> tokens.good
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingProduct = p
                                            prefillBarcode = ""
                                            showForm = true
                                        }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "تعديل", modifier = Modifier.size(18.dp), tint = tokens.muted)
                                        }
                                        IconButton(onClick = { deleteConfirm = p }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", modifier = Modifier.size(18.dp), tint = tokens.bad)
                                        }
                                    }
                                }
                            }

                            if (p.hasBigUnit && p.bigUnitName.isNotBlank() && p.bigUnitFactor > 0.0) {
                                val factor = p.bigUnitFactor
                                val unitInBig = if (factor > 0) p.bigUnitPrice / factor else 0.0
                                val bigCost = p.cost * factor
                                val stockDetail = formatBigUnitStockBreakdown(p.stock, p.unit, p.bigUnitName, factor)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = tokens.brandSoft.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "1 ${p.bigUnitName} = ${fmtQty(factor)} ${p.unit}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                text = "سعر ${p.bigUnitName}: ${fmtMoney(p.bigUnitPrice)} $cur",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "سعر ${p.unit} داخلها: ${fmtMoney(unitInBig)} $cur",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.muted,
                                            )
                                            Text(
                                                text = "تكلفة ${p.bigUnitName}: ${fmtMoney(bigCost)} $cur",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.muted,
                                            )
                                        }
                                        Text(
                                            text = "المخزون المفصّل: $stockDetail",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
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
                editingProduct = null
                prefillBarcode = ""
                showForm = true
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 92.dp)
                .testTag("add_product_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "إضافة صنف")
        }
    }

    if (showForm) {
        val existingBarcodes = remember(ledger.products) {
            ledger.products.map { it.barcode.trim() }.filter { it.isNotEmpty() }.toSet()
        }
        ProductFormDialog(
            initial = editingProduct,
            initialBarcode = prefillBarcode,
            existingBarcodes = existingBarcodes,
            currency = cur,
            isBusy = isBusy,
            onDismiss = {
                showForm = false
                prefillBarcode = ""
            },
            onSave = { name, cat, barcode, unit, price, cost, stock, alert, colorIdx, hasBig, bigName, bigFactor, bigPrice ->
                viewModel.saveProduct(
                    id = editingProduct?.id,
                    name = name,
                    category = cat,
                    barcode = barcode,
                    unit = unit,
                    price = price,
                    cost = cost,
                    stock = stock,
                    lowStockAlert = alert,
                    colorIndex = colorIdx,
                    hasBigUnit = hasBig,
                    bigUnitName = bigName,
                    bigUnitFactor = bigFactor,
                    bigUnitPrice = bigPrice,
                    onDone = {
                        showForm = false
                        prefillBarcode = ""
                    },
                )
            },
        )
    }

    if (showSearchScanner) {
        BarcodeScannerDialog(
            title = "مسح باركود الصنف",
            onBarcodeScanned = { code ->
                showSearchScanner = false
                val match = ledger.products.firstOrNull {
                    it.barcode.trim().equals(code.trim(), ignoreCase = true)
                }
                if (match != null) {
                    editingProduct = match
                    prefillBarcode = ""
                    showForm = true
                    viewModel.notify("تم فتح الصنف: ${match.name}")
                } else {
                    editingProduct = null
                    prefillBarcode = code
                    showForm = true
                    viewModel.notify("صنف جديد — أدخل التفاصيل لحفظه")
                }
            },
            onDismiss = { showSearchScanner = false },
        )
    }

    adjustingProduct?.let { p ->
        var stockText by remember(p.id) { mutableStateOf(fmtQty(p.stock)) }
        val parsedNewStock = parseArabicNum(stockText)
        val hasBigInfo = p.hasBigUnit && p.bigUnitName.isNotBlank() && p.bigUnitFactor > 0.0
        AlertDialog(
            onDismissRequest = { adjustingProduct = null },
            title = { Text("جرد وتعديل مخزون: ${p.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (hasBigInfo) {
                            "الكمية الحالية: ${fmtQty(p.stock)} ${p.unit} (${formatBigUnitStockBreakdown(p.stock, p.unit, p.bigUnitName, p.bigUnitFactor)})"
                        } else {
                            "الكمية الحالية: ${fmtQty(p.stock)} ${p.unit}"
                        },
                        color = tokens.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text("إجمالي الكمية الجديدة (${p.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (hasBigInfo) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.brandSoft,
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "تفصيل الكمية: ${formatBigUnitStockBreakdown(parsedNewStock, p.unit, p.bigUnitName, p.bigUnitFactor)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            stockText = fmtQty((parsedNewStock - p.bigUnitFactor).coerceAtLeast(0.0))
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text("-1 ${p.bigUnitName}")
                                    }
                                    Button(
                                        onClick = {
                                            stockText = fmtQty(round2(parsedNewStock + p.bigUnitFactor))
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text("+1 ${p.bigUnitName}")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val qty = parseArabicNum(stockText)
                    viewModel.requestOwnerAuth(
                        settings = ledger.settings,
                        reason = "أدخل كلمة سر صاحب المتجر لتعديل مخزون «${p.name}».",
                    ) {
                        viewModel.adjustStock(p.id, qty) { adjustingProduct = null }
                    }
                }) { Text("حفظ الكمية") }
            },
            dismissButton = {
                TextButton(onClick = { adjustingProduct = null }) { Text("إلغاء") }
            },
        )
    }

    deleteConfirm?.let { p ->
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text("حذف الصنف") },
            text = { Text("هل أنت متأكد من حذف «${p.name}»؟") },
            confirmButton = {
                Button(onClick = {
                    viewModel.requestOwnerAuth(
                        settings = ledger.settings,
                        reason = "أدخل كلمة سر صاحب المتجر لحذف الصنف «${p.name}».",
                    ) {
                        viewModel.deleteProduct(p.id)
                        deleteConfirm = null
                    }
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirm = null }) { Text("إلغاء") }
            },
        )
    }
}

@Composable
private fun ProductFormDialog(
    initial: Product?,
    initialBarcode: String = "",
    existingBarcodes: Set<String> = emptySet(),
    currency: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double, Double, Double, Double, Long, Boolean, String, Double, Double) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "") }
    var barcode by remember { mutableStateOf(initial?.barcode?.ifBlank { initialBarcode } ?: initialBarcode) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var unit by remember { mutableStateOf(initial?.unit ?: "حبة") }
    var sellByWeight by remember { mutableStateOf(initial?.let { isWeightUnit(it.unit) } ?: false) }
    var price by remember { mutableStateOf(initial?.let { fmtQty(it.price) } ?: "") }
    var cost by remember { mutableStateOf(initial?.let { fmtQty(it.cost) } ?: "") }
    var stock by remember { mutableStateOf(initial?.let { fmtQty(it.stock) } ?: "0") }
    var alert by remember { mutableStateOf(initial?.let { fmtQty(it.lowStockAlert) } ?: "5") }
    var colorIndex by remember { mutableLongStateOf(initial?.colorIndex ?: 0L) }
    var hasBig by remember { mutableStateOf(initial?.hasBigUnit ?: false) }
    var bigName by remember { mutableStateOf(initial?.bigUnitName ?: "كرتونة") }
    var bigFactor by remember { mutableStateOf(initial?.let { fmtQty(it.bigUnitFactor) } ?: "12") }
    var bigPrice by remember { mutableStateOf(initial?.let { fmtQty(it.bigUnitPrice) } ?: "") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (initial == null) "إضافة صنف جديد" else "تعديل الصنف", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "إغلاق") }
                }

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصنف *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("التصنيف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text("الباركود") },
                    singleLine = true,
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            TextButton(
                                onClick = {
                                    PosSoundEffects.playNavTap()
                                    barcode = generateUniqueBarcode(existingBarcodes + barcode.trim())
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("product_form_generate_barcode_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = "توليد باركود",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "توليد",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(
                                onClick = { showBarcodeScanner = true },
                                modifier = Modifier.testTag("product_form_scan_barcode_button"),
                            ) {
                                Icon(
                                    Icons.Outlined.QrCodeScanner,
                                    contentDescription = "مسح الباركود بالكاميرا",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                val weightUnits = remember { listOf("كيلو", "غرام") }
                val activeUnitLabel = unit.trim().ifBlank { if (sellByWeight) "كيلو" else "حبة" }
                val parsedPriceForPreview = parseArabicNum(price)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (sellByWeight) tokens.brandSoft.copy(alpha = 0.65f) else tokens.surface2,
                    border = BorderStroke(
                        1.dp,
                        if (sellByWeight) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else tokens.line,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Scale,
                                    contentDescription = null,
                                    tint = if (sellByWeight) MaterialTheme.colorScheme.primary else tokens.muted,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column {
                                    Text(
                                        text = "صنف يُباع بالوزن / القيمة",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "مناسب للبهارات والمكسرات: بيع بالوزن أو إدخال المبلغ ليُخصم الوزن تلقائياً",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.muted,
                                    )
                                }
                            }
                            Switch(
                                checked = sellByWeight,
                                onCheckedChange = { enabled ->
                                    sellByWeight = enabled
                                    if (enabled && !isWeightUnit(unit)) {
                                        unit = "كيلو"
                                    } else if (!enabled && isWeightUnit(unit)) {
                                        unit = "حبة"
                                    }
                                },
                                modifier = Modifier.testTag("product_form_weight_toggle"),
                            )
                        }

                        if (sellByWeight) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                weightUnits.forEach { wUnit ->
                                    FilterChip(
                                        selected = unit.trim() == wUnit,
                                        onClick = { unit = wUnit },
                                        label = { Text(wUnit) },
                                        modifier = Modifier.testTag("weight_unit_preset_$wUnit"),
                                    )
                                }
                            }
                            if (parsedPriceForPreview > 0.0) {
                                val exampleAmount = round2(parsedPriceForPreview / 2.0)
                                val exampleQty = round4(exampleAmount / parsedPriceForPreview)
                                val exampleHint = formatWeightHint(exampleQty, activeUnitLabel)
                                Text(
                                    text = "مثال تلقائي: عند البيع بقيمة ${fmtQty(exampleAmount)} $currency سيُخصم ${fmtQty(exampleQty)} $activeUnitLabel${if (exampleHint.isNotBlank()) " ($exampleHint)" else ""} من المخزون",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            } else {
                                Text(
                                    text = "مثال: إذا كان سعر الـ $activeUnitLabel = 50 $currency وبيعت بـ 25 $currency يُخصم 0.5 $activeUnitLabel تلقائياً",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.muted,
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = {
                            Text(
                                if (sellByWeight) "سعر الـ $activeUnitLabel ($currency)"
                                else "سعر البيع ($currency)"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = cost,
                        onValueChange = { cost = it },
                        label = {
                            Text(
                                if (sellByWeight) "تكلفة الـ $activeUnitLabel ($currency)"
                                else "التكلفة ($currency)"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = {
                            unit = it
                            sellByWeight = isWeightUnit(it)
                        },
                        label = { Text("الوحدة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it },
                        label = {
                            Text(if (sellByWeight) "الوزن المتوفر" else "الكمية")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = alert,
                        onValueChange = { alert = it },
                        label = { Text("حد التنبيه") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                val quickUnits = remember { listOf("حبة", "كيلو", "غرام", "لتر", "علبة", "كيس", "متر") }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickUnits.forEach { preset ->
                        FilterChip(
                            selected = unit.trim() == preset,
                            onClick = {
                                unit = preset
                                sellByWeight = isWeightUnit(preset)
                            },
                            label = { Text(preset) },
                            modifier = Modifier.testTag("unit_preset_$preset"),
                        )
                    }
                }

                Text("لون البطاقة", style = MaterialTheme.typography.labelMedium, color = tokens.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProductTileColors.forEachIndexed { idx, col ->
                        val selected = colorIndex.toInt() == idx
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(if (selected) 2.5.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                .clickable { colorIndex = idx.toLong() },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (hasBig) tokens.brandSoft.copy(alpha = 0.55f) else tokens.surface2,
                    border = BorderStroke(
                        1.dp,
                        if (hasBig) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else tokens.line,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تفعيل وحدة كبرى (جملة / كرتونة / دزينة)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "تفصيل الوحدات المجزّأة داخل الوحدة الكبرى وحساب السعر والتكلفة والمخزون تلقائياً",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.muted,
                                )
                            }
                            Switch(checked = hasBig, onCheckedChange = { hasBig = it })
                        }

                        if (hasBig) {
                            val safeUnit = unit.trim().ifBlank { "حبة" }
                            val safeBig = bigName.trim().ifBlank { "وحدة كبرى" }
                            val factorVal = parseArabicNum(bigFactor).coerceAtLeast(1.0)
                            val smallPriceVal = parseArabicNum(price)
                            val smallCostVal = parseArabicNum(cost)
                            val bigPriceVal = parseArabicNum(bigPrice)
                            val stockVal = parseArabicNum(stock)
                            val unitInsideBig = if (factorVal > 0) round2(bigPriceVal / factorVal) else 0.0
                            val bigCostVal = round2(smallCostVal * factorVal)
                            val bigProfitVal = round2(bigPriceVal - bigCostVal)
                            val retailSumForBig = round2(smallPriceVal * factorVal)
                            val wholesaleSavingPerUnit = round2(smallPriceVal - unitInsideBig)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf("كرتونة", "باكيت", "دزينة", "صندوق", "شوال").forEach { preset ->
                                    FilterChip(
                                        selected = bigName.trim() == preset,
                                        onClick = { bigName = preset },
                                        label = { Text(preset) },
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = bigName,
                                onValueChange = { bigName = it },
                                label = { Text("اسم الوحدة الكبرى (مثلاً: كرتونة / باكيت)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = bigFactor,
                                    onValueChange = { bigFactor = it },
                                    label = { Text("عدد ($safeUnit) داخل $safeBig") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                OutlinedTextField(
                                    value = bigPrice,
                                    onValueChange = { bigPrice = it },
                                    label = { Text("سعر بيع $safeBig ($currency)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                )
                            }

                            if (smallPriceVal > 0.0 && factorVal > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedButton(
                                        onClick = { bigPrice = fmtQty(retailSumForBig) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = "حساب سعر $safeBig (${fmtMoney(retailSumForBig)} $currency)",
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                    if (bigPriceVal > 0.0 && smallPriceVal <= 0.0) {
                                        OutlinedButton(
                                            onClick = { price = fmtQty(unitInsideBig) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = "اعتماد سعر $safeUnit (${fmtMoney(unitInsideBig)})",
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }
                                }
                            } else if (bigPriceVal > 0.0 && factorVal > 0.0 && smallPriceVal <= 0.0) {
                                OutlinedButton(
                                    onClick = { price = fmtQty(unitInsideBig) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = "اعتماد سعر الـ $safeUnit تلقائياً (${fmtMoney(unitInsideBig)} $currency)",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }

                            // Clear live breakdown box for sub-units inside the Big Unit
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, tokens.line),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = "تفصيل الوحدات المجزّأة داخل «$safeBig»",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("التكوين", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                                        Text(
                                            "1 $safeBig = ${fmtQty(factorVal)} $safeUnit",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("سعر الـ $safeUnit داخل $safeBig", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                                        Text(
                                            text = "${fmtMoney(unitInsideBig)} $currency" +
                                                if (smallPriceVal > 0.0 && wholesaleSavingPerUnit > 0.004) " (وفر ${fmtMoney(wholesaleSavingPerUnit)})" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (wholesaleSavingPerUnit > 0.004) tokens.good else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("تكلفة $safeBig", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                                        Text(
                                            "${fmtMoney(bigCostVal)} $currency (${fmtMoney(smallCostVal)} × ${fmtQty(factorVal)})",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("صافي ربح $safeBig", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                                        Text(
                                            "${fmtMoney(bigProfitVal)} $currency",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (bigProfitVal >= 0) tokens.good else tokens.bad,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("تفصيل المخزون", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                                        Text(
                                            "${formatBigUnitStockBreakdown(stockVal, safeUnit, safeBig, factorVal)} (${fmtQty(stockVal)} $safeUnit)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { stock = fmtQty((stockVal - factorVal).coerceAtLeast(0.0)) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Text("-1 $safeBig", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { stock = fmtQty(round2(stockVal + factorVal)) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Text("+1 $safeBig", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onSave(
                                name, category, barcode, unit,
                                parseArabicNum(price), parseArabicNum(cost),
                                parseArabicNum(stock), parseArabicNum(alert),
                                colorIndex, hasBig, bigName,
                                parseArabicNum(bigFactor).coerceAtLeast(1.0),
                                parseArabicNum(bigPrice),
                            )
                        },
                        enabled = name.isNotBlank() && !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) { Text("حفظ الصنف") }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(10.dp)) { Text("إلغاء") }
                }
            }
        }
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            title = "مسح باركود الصنف",
            onBarcodeScanned = { code ->
                barcode = code
                showBarcodeScanner = false
            },
            onDismiss = { showBarcodeScanner = false },
        )
    }
}

private fun formatBigUnitStockBreakdown(
    stock: Double,
    smallUnit: String,
    bigUnit: String,
    factor: Double,
): String {
    val safeSmall = smallUnit.trim().ifBlank { "حبة" }
    val safeBig = bigUnit.trim()
    if (factor <= 0.0001 || safeBig.isBlank()) return "${fmtQty(stock)} $safeSmall"
    val isNeg = stock < -0.0001
    val absStock = if (isNeg) -stock else stock
    val wholeBig = kotlin.math.floor(absStock / factor + 1e-9).toLong()
    val remSmall = round2(absStock - wholeBig * factor).coerceAtLeast(0.0)
    val core = when {
        wholeBig > 0 && remSmall > 0.001 -> "$wholeBig $safeBig و ${fmtQty(remSmall)} $safeSmall"
        wholeBig > 0 -> "$wholeBig $safeBig"
        else -> "${fmtQty(remSmall)} $safeSmall"
    }
    return if (isNeg) "ناقص $core" else core
}

private fun generateUniqueBarcode(existingBarcodes: Set<String>): String {
    repeat(40) {
        val body = buildString(12) {
            append("200")
            repeat(9) {
                append(kotlin.random.Random.nextInt(0, 10))
            }
        }
        var sum = 0
        for (i in 0 until 12) {
            val d = body[i] - '0'
            sum += if (i % 2 == 0) d else d * 3
        }
        val checkDigit = (10 - (sum % 10)) % 10
        val candidate = "$body$checkDigit"
        if (candidate !in existingBarcodes) return candidate
    }
    return "200${(System.currentTimeMillis() % 1_000_000_000L).toString().padStart(9, '0')}0"
}
