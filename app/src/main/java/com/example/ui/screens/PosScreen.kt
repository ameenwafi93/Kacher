package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CartLine
import com.example.data.DaftarLedger
import com.example.data.HeldCart
import com.example.data.PaymentSplit
import com.example.data.Product
import com.example.data.ThemePreferences
import com.example.data.WeightQuickShortcut
import com.example.data.fmtMoney
import com.example.data.fmtQty
import com.example.data.formatWeightHint
import com.example.data.isKiloUnit
import com.example.data.isWeightUnit
import com.example.data.parseArabicNum
import com.example.data.round2
import com.example.data.round3
import com.example.data.round4
import com.example.ui.CartUiState
import com.example.ui.DaftarViewModel
import kotlin.math.round
import com.example.ui.components.AccountIcon
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InlineBarcodeCameraCard
import com.example.ui.components.LtrNumberText
import com.example.ui.components.MoneyText
import com.example.ui.components.PillTone
import com.example.ui.components.PosIcons
import com.example.ui.components.PosSoundEffects
import com.example.ui.components.SearchBarField
import com.example.ui.components.StatusPill
import com.example.ui.theme.DaftarThemeTokens
import com.example.ui.theme.ProductTileColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    ledger: DaftarLedger,
    cart: CartUiState,
    viewModel: DaftarViewModel,
    isBusy: Boolean,
    isExternalOverlayOpen: Boolean = false,
    onGoToProducts: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    val carts by viewModel.carts.collectAsStateWithLifecycle()
    val activeCartIndex by viewModel.activeCartIndex.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themePrefs = remember(context) { ThemePreferences(context) }
    val pinnedIds by themePrefs.pinnedProductIds.collectAsStateWithLifecycle(initialValue = emptyList())
    val pinnedIndexMap = remember(pinnedIds) { pinnedIds.withIndex().associate { (i, id) -> id to i } }
    val pinnedExistingCount = remember(ledger.products, pinnedIndexMap) {
        ledger.products.count { pinnedIndexMap.containsKey(it.id) }
    }
    val weightShortcuts by themePrefs.weightQuickShortcuts.collectAsStateWithLifecycle(initialValue = emptyList())
    val candidateShortcutProducts = remember(ledger.products) {
        ledger.products.filter { it.price > 0.0 }
    }
    val resolvedWeightShortcuts = remember(weightShortcuts, ledger.products) {
        weightShortcuts.mapNotNull { shortcut ->
            ledger.products
                .firstOrNull { it.id == shortcut.productId && it.price > 0.0 }
                ?.let { shortcut to it }
        }
    }

    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var showPinnedOnly by remember { mutableStateOf(false) }
    var pinMode by remember { mutableStateOf(false) }
    var showPinMenu by remember { mutableStateOf(false) }
    var showWeightShortcutDialog by remember { mutableStateOf(false) }
    var showFreeScaleDialog by remember { mutableStateOf(false) }
    var shortcutToDelete by remember { mutableStateOf<Pair<WeightQuickShortcut, Product>?>(null) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var showNewCustomerDialog by remember { mutableStateOf(false) }
    var showHeldDialog by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var weightDialogTarget by remember { mutableStateOf<WeightDialogState?>(null) }
    var cameraExpanded by rememberSaveable { mutableStateOf(true) }
    var scanBanner by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val togglePin: (Product) -> Unit = { product ->
        val wasPinned = pinnedIndexMap.containsKey(product.id)
        scope.launch {
            themePrefs.togglePinnedProduct(product.id)
        }
        viewModel.notify(
            if (wasPinned) "تم إلغاء تثبيت «${product.name}»"
            else "تم تثبيت «${product.name}» في أعلى الكاشير"
        )
    }

    val pinWeightShortcut: (Product, Double) -> Unit = { product, amount ->
        val cleanAmt = round2(amount)
        if (cleanAmt > 0.0 && product.price > 0.0) {
            scope.launch {
                val added = themePrefs.addWeightQuickShortcut(product.id, cleanAmt)
                val isWeight = isWeightUnit(product.unit)
                val calcQty = round4(cleanAmt / product.price)
                val qtyText = if (isWeight) {
                    formatWeightHint(calcQty, product.unit).ifBlank { "${fmtQty(calcQty)} ${product.unit}" }
                } else {
                    "${fmtQty(calcQty)} ${product.unit}"
                }
                if (added) {
                    viewModel.notify("تم تثبيت زر ${fmtQty(cleanAmt)} $cur لـ «${product.name}» ($qtyText)")
                } else {
                    viewModel.notify("الزر ${fmtQty(cleanAmt)} $cur لـ «${product.name}» مثبّت مسبقاً")
                }
            }
        }
    }

    LaunchedEffect(scanBanner) {
        if (scanBanner != null) {
            delay(2200L)
            scanBanner = null
        }
    }

    val categories = remember(ledger.products) {
        listOf("الكل") + ledger.products.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredProducts = remember(ledger.products, search, selectedCategory, pinnedIndexMap, showPinnedOnly) {
        val q = search.trim().lowercase()
        ledger.products.filter { p ->
            val pinOk = !showPinnedOnly || pinnedIndexMap.containsKey(p.id)
            val catOk = selectedCategory == "الكل" || p.category == selectedCategory
            val qOk = q.isBlank() ||
                p.name.lowercase().contains(q) ||
                p.barcode.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            pinOk && catOk && qOk
        }.sortedWith(
            compareBy<Product> { if (pinnedIndexMap.containsKey(it.id)) 0 else 1 }
                .thenBy { pinnedIndexMap[it.id] ?: Int.MAX_VALUE }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isWide = maxWidth >= 820.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Left/Main product catalog side
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    if (cameraExpanded) {
                        InlineBarcodeCameraCard(
                            isActive = !showCartSheet && !showCheckoutDialog && !showHeldDialog && !showScanner && weightDialogTarget == null && !isExternalOverlayOpen,
                            lastStatusMessage = scanBanner?.first,
                            lastStatusSuccess = scanBanner?.second == true,
                            playSoundOnDetect = false,
                            onBarcodeScanned = { code ->
                                val match = ledger.products.firstOrNull {
                                    it.barcode.trim().equals(code.trim(), ignoreCase = true)
                                }
                                if (match != null) {
                                    PosSoundEffects.playBarcodeBeep()
                                    viewModel.addProductToCart(match, ledger, "small", playSound = false)
                                    scanBanner = "✓ تم إضافة «${match.name}»" to true
                                } else {
                                    PosSoundEffects.playBarcodeWarning()
                                    scanBanner = "غير موجود: $code" to false
                                }
                            },
                            onCollapse = { cameraExpanded = false },
                        )
                    }

                    SearchBarField(
                        query = search,
                        onQueryChange = { search = it },
                        placeholder = "ابحث بالاسم أو الباركود...",
                        trailing = {
                            IconButton(
                                onClick = {
                                    if (!cameraExpanded) {
                                        cameraExpanded = true
                                    } else {
                                        showScanner = true
                                    }
                                },
                                modifier = Modifier.testTag("pos_scan_barcode_button"),
                            ) {
                                Icon(
                                    Icons.Outlined.QrCodeScanner,
                                    contentDescription = if (cameraExpanded) "تكبير ماسح الباركود" else "فتح كاميرا الباركود",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                    )

                    CartSlotsBar(
                        carts = carts,
                        activeIndex = activeCartIndex,
                        onSelect = { viewModel.selectCartSlot(it) },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!cameraExpanded) {
                                FilterChip(
                                    selected = false,
                                    onClick = { cameraExpanded = true },
                                    label = { Text("الكاميرا") },
                                    leadingIcon = { Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                )
                            }
                            FilterChip(
                                selected = cart.returnMode,
                                onClick = { viewModel.setReturnMode(!cart.returnMode) },
                                label = { Text(if (cart.returnMode) "مرتجع ✓" else "مرتجع") },
                            )
                            FilterChip(
                                selected = false,
                                onClick = { showFreeScaleDialog = true },
                                label = { Text("ميزان حر") },
                                leadingIcon = { Icon(Icons.Outlined.Scale, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("pos_free_scale_button"),
                            )
                            if (ledger.heldCarts.isNotEmpty()) {
                                FilterChip(
                                    selected = false,
                                    onClick = { showHeldDialog = true },
                                    label = { Text("معلّقة (${ledger.heldCarts.size})") },
                                    leadingIcon = { Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                )
                            }
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = !showPinnedOnly && selectedCategory == cat,
                                    onClick = {
                                        showPinnedOnly = false
                                        selectedCategory = cat
                                    },
                                    label = { Text(cat) },
                                )
                            }
                        }

                        // Compact pin-settings button anchored at the left corner (RTL end)
                        Box {
                            val pinHighlight = pinMode || showPinnedOnly
                            IconButton(
                                onClick = { showPinMenu = true },
                                modifier = Modifier.testTag("pos_pin_settings_button"),
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (pinHighlight) tokens.brandSoft else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (pinHighlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else tokens.line,
                                        ),
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (pinMode) Icons.Filled.PushPin else Icons.Outlined.Settings,
                                                contentDescription = "إعدادات التثبيت",
                                                tint = if (pinHighlight) MaterialTheme.colorScheme.primary else tokens.muted,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    if ((pinnedExistingCount > 0 || resolvedWeightShortcuts.isNotEmpty()) && !pinMode) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                        )
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = showPinMenu,
                                onDismissRequest = { showPinMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (pinMode) "إنهاء وضع التثبيت" else "تثبيت الأصناف",
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (pinMode) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = null,
                                            tint = if (pinMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    onClick = {
                                        showPinMenu = false
                                        pinMode = !pinMode
                                    },
                                    modifier = Modifier.testTag("pos_pin_menu_toggle_mode"),
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (showPinnedOnly) "عرض كل الأصناف" else "المثبتة فقط ($pinnedExistingCount)",
                                            fontWeight = if (showPinnedOnly) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (showPinnedOnly) Icons.Outlined.Inventory2 else Icons.Filled.PushPin,
                                            contentDescription = null,
                                            tint = if (showPinnedOnly) MaterialTheme.colorScheme.primary else tokens.muted,
                                        )
                                    },
                                    enabled = pinnedExistingCount > 0 || showPinnedOnly,
                                    onClick = {
                                        showPinMenu = false
                                        showPinnedOnly = !showPinnedOnly
                                    },
                                    modifier = Modifier.testTag("pos_pin_menu_filter_pinned"),
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (resolvedWeightShortcuts.isNotEmpty()) {
                                                "أزرار أسعار الوزن (${resolvedWeightShortcuts.size})"
                                            } else {
                                                "تثبيت زر سعر للوزن"
                                            },
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Scale,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    onClick = {
                                        showPinMenu = false
                                        showWeightShortcutDialog = true
                                    },
                                    modifier = Modifier.testTag("pos_pin_menu_weight_shortcuts"),
                                )
                                if (pinnedExistingCount > 0) {
                                    HorizontalDivider(color = tokens.line)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "إلغاء تثبيت الكل",
                                                color = tokens.bad,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = null,
                                                tint = tokens.bad,
                                            )
                                        },
                                        onClick = {
                                            showPinMenu = false
                                            showPinnedOnly = false
                                            pinMode = false
                                            scope.launch { themePrefs.clearPinnedProducts() }
                                            viewModel.notify("تم إلغاء تثبيت جميع الأصناف")
                                        },
                                        modifier = Modifier.testTag("pos_pin_menu_clear_all"),
                                    )
                                }
                            }
                        }
                    }

                    if (pinMode) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.brandSoft,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "اضغط على أي صنف لتثبيته أو إلغاء تثبيته في أعلى القائمة",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = { pinMode = false },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("تم", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (resolvedWeightShortcuts.isNotEmpty()) {
                        WeightQuickShortcutsStrip(
                            shortcuts = resolvedWeightShortcuts,
                            currency = cur,
                            onUseShortcut = { shortcut, product ->
                                val calcQty = round4(shortcut.amount / product.price)
                                val ok = viewModel.addOrSetCartLineByQty(
                                    product = product,
                                    ledger = ledger,
                                    qty = calcQty,
                                    unitMode = "small",
                                    replaceExisting = false,
                                    playSound = true,
                                )
                                if (ok) {
                                    val isWeight = isWeightUnit(product.unit)
                                    val wText = if (isWeight) {
                                        formatWeightHint(calcQty, product.unit)
                                            .ifBlank { "${fmtQty(calcQty)} ${product.unit}" }
                                    } else {
                                        "${fmtQty(calcQty)} ${product.unit}"
                                    }
                                    viewModel.notify("تم إضافة «${product.name}» بـ ${fmtMoney(shortcut.amount)} $cur ($wText)")
                                }
                            },
                            onLongPressShortcut = { shortcut, product ->
                                shortcutToDelete = shortcut to product
                            },
                            onAddClick = { showWeightShortcutDialog = true },
                        )
                    }

                    if (filteredProducts.isEmpty()) {
                        EmptyStateView(
                            icon = if (showPinnedOnly) Icons.Outlined.PushPin else Icons.Outlined.Inventory2,
                            title = when {
                                ledger.products.isEmpty() -> "لا توجد أصناف بعد"
                                showPinnedOnly -> "لا توجد أصناف مثبتة"
                                else -> "لا توجد نتائج مطابقة"
                            },
                            subtitle = when {
                                ledger.products.isEmpty() -> "أضف أصنافك أولاً لتبدأ البيع من شاشة الكاشير"
                                showPinnedOnly -> "افتح زر إعداد التثبيت في الزاوية اليسرى أو اضغط مطولاً على أي صنف لتثبيته"
                                else -> "جرّب البحث باسم آخر أو مسح التصفية"
                            },
                            actionLabel = when {
                                ledger.products.isEmpty() -> "الذهاب للأصناف"
                                showPinnedOnly -> "عرض كل الأصناف"
                                else -> null
                            },
                            onAction = when {
                                ledger.products.isEmpty() -> onGoToProducts
                                showPinnedOnly -> { { showPinnedOnly = false } }
                                else -> null
                            },
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("pos_products_grid"),
                            contentPadding = PaddingValues(bottom = if (isWide) 24.dp else 82.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(filteredProducts, key = { it.id }) { product ->
                                val isPinned = pinnedIndexMap.containsKey(product.id)
                                ProductPosCard(
                                    product = product,
                                    currency = cur,
                                    isPinned = isPinned,
                                    pinMode = pinMode,
                                    onAddSmall = {
                                        if (pinMode) {
                                            togglePin(product)
                                        } else {
                                            val existingQtyBase = cart.lines
                                                .filter { it.productId == product.id }
                                                .sumOf { it.baseQty }
                                            val needWeightDialog = isWeightUnit(product.unit) &&
                                                !cart.returnMode &&
                                                !ledger.settings.allowNegativeStock &&
                                                product.stock > 0.0 &&
                                                existingQtyBase + 1.0 > product.stock + 0.0005
                                            if (needWeightDialog) {
                                                weightDialogTarget = WeightDialogState(product = product, line = null)
                                            } else {
                                                viewModel.addProductToCart(product, ledger, "small")
                                            }
                                        }
                                    },
                                    onTogglePin = { togglePin(product) },
                                )
                            }
                        }
                    }
                }

                // Floating cart summary bar on phones
                if (!isWide && cart.lines.isNotEmpty()) {
                    val activeCartBarColor = when {
                        cart.returnMode -> tokens.bad
                        else -> cartSlotAccentColor(activeCartIndex, MaterialTheme.colorScheme.primary)
                    }
                    Surface(
                        onClick = { showCartSheet = true },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                            .testTag("open_cart_bar"),
                        shape = RoundedCornerShape(18.dp),
                        color = activeCartBarColor,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        PosIcons.ModernCartFilled,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Text(
                                    text = if (cart.returnMode) "مرتجع سلة ${activeCartIndex + 1} (${cart.itemCount})"
                                    else "سلة ${activeCartIndex + 1} (${cart.itemCount} أصناف)",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            MoneyText(
                                amount = cart.total,
                                currency = cur,
                                color = Color.White,
                                currencyColor = Color.White.copy(alpha = 0.88f),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }

            // Persistent side cart panel on tablets / wide screens
            if (isWide) {
                Surface(
                    modifier = Modifier
                        .width(380.dp)
                        .fillMaxHeight()
                        .border(width = 1.dp, color = tokens.line),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    CartPanelContent(
                        ledger = ledger,
                        cart = cart,
                        carts = carts,
                        activeCartIndex = activeCartIndex,
                        viewModel = viewModel,
                        isBusy = isBusy,
                        onAddNewCustomer = { showNewCustomerDialog = true },
                        onOpenWeightPrice = { product, line ->
                            weightDialogTarget = WeightDialogState(product = product, line = line)
                        },
                        onCheckoutClick = { showCheckoutDialog = true },
                    )
                }
            }
        }
    }

    if (showCartSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Box(modifier = Modifier.heightIn(max = 720.dp)) {
                CartPanelContent(
                    ledger = ledger,
                    cart = cart,
                    carts = carts,
                    activeCartIndex = activeCartIndex,
                    viewModel = viewModel,
                    isBusy = isBusy,
                    onAddNewCustomer = { showNewCustomerDialog = true },
                    onOpenWeightPrice = { product, line ->
                        weightDialogTarget = WeightDialogState(product = product, line = line)
                    },
                    onCheckoutClick = {
                        showCartSheet = false
                        showCheckoutDialog = true
                    },
                )
            }
        }
    }

    if (showCheckoutDialog) {
        CheckoutDialog(
            ledger = ledger,
            cart = cart,
            isBusy = isBusy,
            onDismiss = { showCheckoutDialog = false },
            onAddNewCustomer = { showNewCustomerDialog = true },
            onConfirm = { payments, notes ->
                viewModel.checkoutCart(ledger, payments, notes) {
                    showCheckoutDialog = false
                }
            },
        )
    }

    if (showNewCustomerDialog) {
        QuickNewCustomerDialog(
            currency = cur,
            isBusy = isBusy,
            onDismiss = { showNewCustomerDialog = false },
            onSave = { name, phone, notes, openBal ->
                viewModel.saveCustomer(null, name, phone, notes, openBal) { newId ->
                    viewModel.setCartCustomer(newId, name)
                    viewModel.notify("تم إضافة العميل «$name» واختياره للسلة")
                    showNewCustomerDialog = false
                }
            },
        )
    }

    if (showHeldDialog) {
        HeldCartsDialog(
            heldCarts = ledger.heldCarts,
            currency = cur,
            onDismiss = { showHeldDialog = false },
            onRestore = {
                viewModel.loadHeldCart(it, ledger)
                showHeldDialog = false
            },
            onDelete = { viewModel.deleteHeldCart(it.id) },
        )
    }

    if (showScanner) {
        BarcodeScannerDialog(
            title = "مسح باركود المنتج",
            playSoundOnDetect = false,
            onBarcodeScanned = { code ->
                showScanner = false
                val match = ledger.products.firstOrNull {
                    it.barcode.trim().equals(code.trim(), ignoreCase = true)
                }
                if (match != null) {
                    PosSoundEffects.playBarcodeBeep()
                    viewModel.addProductToCart(match, ledger, "small", playSound = false)
                    viewModel.notify("تم إضافة «${match.name}» إلى السلة")
                } else {
                    PosSoundEffects.playBarcodeWarning()
                    search = code
                    viewModel.notify("لم يتم العثور على صنف بالباركود: $code")
                }
            },
            onDismiss = { showScanner = false },
        )
    }

    weightDialogTarget?.let { target ->
        WeightOrPriceDialog(
            product = target.product,
            existingLine = target.line,
            currency = cur,
            returnMode = cart.returnMode,
            allowNegativeStock = ledger.settings.allowNegativeStock,
            otherLinesBaseQty = run {
                val pid = target.line?.productId ?: target.product?.id ?: ""
                val skipKey = target.line?.key
                cart.lines
                    .filter { it.productId == pid && (skipKey == null || it.key != skipKey) }
                    .sumOf { it.baseQty }
            },
            onDismiss = { weightDialogTarget = null },
            onConfirmQty = { qty ->
                val line = target.line
                val product = target.product
                val ok = when {
                    line != null && product != null -> viewModel.addOrSetCartLineByQty(
                        product = product,
                        ledger = ledger,
                        qty = qty,
                        unitMode = line.unitMode,
                        replaceExisting = true,
                        playSound = false,
                    )
                    line != null -> {
                        viewModel.updateCartLineQty(line.key, qty)
                        true
                    }
                    product != null -> viewModel.addOrSetCartLineByQty(
                        product = product,
                        ledger = ledger,
                        qty = qty,
                        unitMode = "small",
                        replaceExisting = false,
                        playSound = true,
                    )
                    else -> false
                }
                if (ok) weightDialogTarget = null
            },
            onConfirmAmount = { amount, computedQty ->
                val line = target.line
                val product = target.product
                val ok = when {
                    line != null -> viewModel.updateCartLineByAmount(line.key, amount, ledger)
                    product != null -> viewModel.addOrSetCartLineByQty(
                        product = product,
                        ledger = ledger,
                        qty = computedQty,
                        unitMode = "small",
                        replaceExisting = false,
                        playSound = true,
                    )
                    else -> false
                }
                if (ok) weightDialogTarget = null
            },
            onPinShortcut = { product, amount ->
                pinWeightShortcut(product, amount)
            },
        )
    }

    if (showWeightShortcutDialog) {
        WeightQuickShortcutsDialog(
            products = candidateShortcutProducts,
            shortcuts = resolvedWeightShortcuts,
            currency = cur,
            onDismiss = { showWeightShortcutDialog = false },
            onAddShortcut = { product, amount -> pinWeightShortcut(product, amount) },
            onDeleteShortcut = { shortcut ->
                scope.launch { themePrefs.removeWeightQuickShortcut(shortcut.id) }
                viewModel.notify("تم حذف زر السعر السريع")
            },
            onClearAll = {
                scope.launch { themePrefs.clearWeightQuickShortcuts() }
                viewModel.notify("تم مسح جميع أزرار الأسعار للوزن")
            },
            onGoToProducts = {
                showWeightShortcutDialog = false
                onGoToProducts()
            },
        )
    }

    if (showFreeScaleDialog) {
        FreeScaleItemDialog(
            currency = cur,
            onDismiss = { showFreeScaleDialog = false },
            onConfirm = { name, unitPrice, qty ->
                val ok = viewModel.addCustomWeightItemToCart(name, unitPrice, qty, playSound = true)
                if (ok) {
                    viewModel.notify("تم إضافة «${name.ifBlank { "صنف وزن حر" }}» (${fmtQty(qty)} كجم) إلى السلة")
                    showFreeScaleDialog = false
                }
            },
        )
    }

    shortcutToDelete?.let { (shortcut, product) ->
        AlertDialog(
            onDismissRequest = { shortcutToDelete = null },
            title = { Text("حذف زر السعر السريع؟") },
            text = {
                Text(
                    "سيتم إزالة زر «${product.name} — ${fmtQty(shortcut.amount)} $cur» من شريط الكاشير السريع."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch { themePrefs.removeWeightQuickShortcut(shortcut.id) }
                        shortcutToDelete = null
                        viewModel.notify("تم حذف الزر من الكاشير")
                    },
                    modifier = Modifier.testTag("confirm_delete_weight_shortcut_button"),
                ) {
                    Text("حذف", color = tokens.bad, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { shortcutToDelete = null }) {
                    Text("إلغاء")
                }
            },
        )
    }
}

private data class WeightDialogState(
    val product: Product?,
    val line: CartLine?,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProductPosCard(
    product: Product,
    currency: String,
    isPinned: Boolean,
    pinMode: Boolean,
    onAddSmall: () -> Unit,
    onTogglePin: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val tileColor = ProductTileColors[(product.colorIndex.toInt()).coerceIn(0, ProductTileColors.lastIndex)]
    val low = product.stock <= product.lowStockAlert
    val weightBased = isWeightUnit(product.unit)

    val borderColor = when {
        pinMode && isPinned -> MaterialTheme.colorScheme.primary
        pinMode -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> tokens.line
    }
    val cardBg = if (isPinned) tokens.brandSoft.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onAddSmall,
                onLongClick = onTogglePin,
            )
            .testTag("pos_product_card_${product.id}"),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(if (isPinned || pinMode) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact color accent strip at top for instant visual scanning
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(tileColor),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isPinned || pinMode) {
                        Icon(
                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (isPinned) "صنف مثبت" else "اضغط للتثبيت",
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else tokens.muted,
                            modifier = Modifier.size(12.dp),
                        )
                    } else {
                        Spacer(modifier = Modifier.size(12.dp))
                    }
                    if (weightBased) {
                        Icon(
                            imageVector = Icons.Outlined.Scale,
                            contentDescription = "يُباع بالوزن",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp),
                        )
                    } else if (product.hasBigUnit && product.bigUnitName.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(tokens.brandSoft)
                                .padding(horizontal = 3.dp),
                        ) {
                            Text(
                                text = "ج",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                lineHeight = 11.sp,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(12.dp))
                    }
                }

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 13.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    MoneyText(
                        amount = product.price,
                        currency = currency,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    val stockBg = when {
                        product.stock <= 0 -> tokens.badSoft
                        low -> tokens.warnSoft
                        else -> tokens.goodSoft
                    }
                    val stockFg = when {
                        product.stock <= 0 -> tokens.bad
                        low -> tokens.warn
                        else -> tokens.good
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(stockBg)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = if (weightBased) "${fmtQty(product.stock)} ${product.unit}" else fmtQty(product.stock),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = stockFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 11.sp,
                        )
                    }
                }
            }
        }
    }
}

private fun cartSlotAccentColor(slotIndex: Int, themePrimary: Color): Color {
    // Distinct vivid colors for filled carts; automatically avoids clashing with the active app theme color
    fun isCloseToTheme(candidate: Color): Boolean {
        val dr = kotlin.math.abs(candidate.red - themePrimary.red)
        val dg = kotlin.math.abs(candidate.green - themePrimary.green)
        val db = kotlin.math.abs(candidate.blue - themePrimary.blue)
        return (dr + dg + db) < 0.45f
    }
    val raw = when (slotIndex) {
        0 -> Color(0xFF1565C0) // Royal Blue
        1 -> Color(0xFFD97706) // Warm Amber
        else -> Color(0xFF7B1FA2) // Deep Violet
    }
    if (!isCloseToTheme(raw)) return raw
    return when (slotIndex) {
        0 -> Color(0xFF00897B) // Teal fallback if theme is blue
        1 -> Color(0xFFC62828) // Crimson fallback if theme is amber
        else -> Color(0xFFAD1457) // Rose fallback if theme is violet
    }
}

@Composable
private fun CartSlotsBar(
    carts: List<CartUiState>,
    activeIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = DaftarThemeTokens.colors
    val themePrimary = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.surface2)
            .border(1.dp, tokens.line, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        carts.forEachIndexed { idx, slot ->
            val selected = idx == activeIndex
            val hasItems = slot.itemCount > 0
            val countScale by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (selected && slot.itemCount > 0) 1.15f else 1.0f,
                animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = androidx.compose.animation.core.Spring.StiffnessMedium),
                label = "slot_count_scale",
            )
            val slotAccent = when {
                slot.returnMode -> tokens.bad
                hasItems -> cartSlotAccentColor(idx, themePrimary)
                else -> themePrimary
            }
            val bg = when {
                selected -> slotAccent
                hasItems || slot.returnMode -> slotAccent.copy(alpha = 0.16f)
                else -> MaterialTheme.colorScheme.surface
            }
            val fg = when {
                selected -> Color.White
                hasItems || slot.returnMode -> slotAccent
                else -> themePrimary
            }
            val borderStroke = when {
                selected -> null
                hasItems || slot.returnMode -> BorderStroke(1.5.dp, slotAccent.copy(alpha = 0.70f))
                else -> BorderStroke(1.dp, themePrimary.copy(alpha = 0.35f))
            }
            Surface(
                onClick = { onSelect(idx) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("cart_slot_$idx"),
                shape = RoundedCornerShape(9.dp),
                color = bg,
                border = borderStroke,
                shadowElevation = if (selected) 2.dp else 0.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .graphicsLayer {
                            scaleX = countScale
                            scaleY = countScale
                        },
                ) {
                    Icon(
                        imageVector = if (selected || slot.itemCount > 0) PosIcons.ModernCartFilled else PosIcons.ModernCartOutlined,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = buildAnnotatedString {
                            append("سلة ${idx + 1}")
                            if (slot.itemCount > 0) {
                                append(" ")
                                withStyle(
                                    SpanStyle(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                ) {
                                    append("(${slot.itemCount})")
                                }
                            }
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected || slot.itemCount > 0) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CartPanelContent(
    ledger: DaftarLedger,
    cart: CartUiState,
    carts: List<CartUiState>,
    activeCartIndex: Int,
    viewModel: DaftarViewModel,
    isBusy: Boolean,
    onAddNewCustomer: () -> Unit,
    onOpenWeightPrice: (Product?, CartLine) -> Unit,
    onCheckoutClick: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    var customerExpanded by remember { mutableStateOf(false) }
    val activeHeaderColor = when {
        cart.returnMode -> tokens.bad
        cart.lines.isNotEmpty() -> cartSlotAccentColor(activeCartIndex, MaterialTheme.colorScheme.primary)
        else -> MaterialTheme.colorScheme.primary
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            CartSlotsBar(
                carts = carts,
                activeIndex = activeCartIndex,
                onSelect = { viewModel.selectCartSlot(it) },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (cart.returnMode) tokens.badSoft
                            else if (cart.lines.isNotEmpty()) activeHeaderColor.copy(alpha = 0.16f)
                            else tokens.brandSoft,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (cart.lines.isNotEmpty()) PosIcons.ModernCartFilled else PosIcons.ModernCartOutlined,
                        contentDescription = null,
                        tint = activeHeaderColor,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (cart.returnMode) "مرتجع — سلة ${activeCartIndex + 1}" else "سلة ${activeCartIndex + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (cart.returnMode) StatusPill("مرتجع", PillTone.BAD)
                    }
                    Text(
                        text = if (cart.lines.isEmpty()) "فارغة حالياً" else "${cart.itemCount} صنف في السلة",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.muted,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.setReturnMode(!cart.returnMode) },
                    modifier = Modifier.testTag("cart_return_toggle_button"),
                ) {
                    Icon(
                        Icons.Outlined.Restore,
                        contentDescription = "تبديل وضع المرتجع",
                        tint = if (cart.returnMode) tokens.bad else tokens.muted,
                    )
                }
                IconButton(
                    onClick = { viewModel.holdCurrentCart(ledger) },
                    enabled = cart.lines.isNotEmpty(),
                ) {
                    Icon(Icons.Outlined.PauseCircleOutline, contentDescription = "تعليق الفاتورة")
                }
                IconButton(
                    onClick = { viewModel.clearCart() },
                    enabled = cart.lines.isNotEmpty(),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "إفراغ السلة", tint = tokens.bad)
                }
            }
        }

        // Customer selector + Quick Add Customer Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                ExposedDropdownMenuBox(
                    expanded = customerExpanded,
                    onExpandedChange = { customerExpanded = it },
                ) {
                    OutlinedTextField(
                        value = cart.customerName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("العميل") },
                        leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                    )
                    ExposedDropdownMenu(
                        expanded = customerExpanded,
                        onDismissRequest = { customerExpanded = false },
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.PersonAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            text = {
                                Text(
                                    "+ إضافة عميل جديد",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            onClick = {
                                customerExpanded = false
                                onAddNewCustomer()
                            },
                            modifier = Modifier.testTag("pos_cart_menu_add_customer"),
                        )
                        HorizontalDivider(color = tokens.line)
                        DropdownMenuItem(
                            text = { Text("تحويل بنكي") },
                            onClick = {
                                viewModel.setCartCustomer("", "تحويل بنكي")
                                customerExpanded = false
                            },
                        )
                        ledger.customers.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.name) },
                                onClick = {
                                    viewModel.setCartCustomer(c.id, c.name)
                                    customerExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = onAddNewCustomer,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("pos_cart_quick_add_customer_button"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        Icons.Outlined.PersonAdd,
                        contentDescription = "إضافة عميل جديد",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = tokens.line)

        if (cart.lines.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = PosIcons.ModernCartOutlined,
                    contentDescription = null,
                    tint = tokens.muted.copy(alpha = 0.5f),
                    modifier = Modifier.size(36.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("اضغط على أي صنف لإضافته إلى السلة", color = tokens.muted, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 420.dp)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.45f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(cart.lines, key = { it.key }) { line ->
                    val product = remember(line.productId, ledger.products) {
                        ledger.products.firstOrNull { it.id == line.productId }
                    }
                    val otherBaseQty = remember(cart.lines, line.productId, line.key) {
                        cart.lines
                            .filter { it.productId == line.productId && it.key != line.key }
                            .sumOf { it.baseQty }
                    }
                    CartLineRow(
                        line = line,
                        currency = cur,
                        product = product,
                        returnMode = cart.returnMode,
                        allowNegativeStock = ledger.settings.allowNegativeStock,
                        otherLinesBaseQty = otherBaseQty,
                        onQtyChange = { viewModel.updateCartLineQty(line.key, it) },
                        onSelectUnit = { mode -> viewModel.switchCartLineUnit(line.key, mode, ledger) },
                        onAddBigUnit = { viewModel.addBigUnitToCart(line.productId, ledger) },
                        onOpenWeightPrice = { onOpenWeightPrice(product, line) },
                        onRemove = { viewModel.removeCartLine(line.key) },
                    )
                }
            }
        }

        // Totals Footer
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(BorderStroke(1.dp, tokens.line), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            color = tokens.surface2,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = if (cart.discount > 0.0) {
                                "الإجمالي (${cart.itemCount} صنف) • خصم ${fmtMoney(cart.discount)}"
                            } else {
                                "الإجمالي (${cart.itemCount} صنف)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        MoneyText(
                            amount = cart.total,
                            currency = cur,
                            color = if (cart.returnMode) tokens.bad else MaterialTheme.colorScheme.primary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    var discDraft by remember(cart.discount) {
                        mutableStateOf(if (cart.discount > 0) fmtQty(cart.discount) else "")
                    }
                    OutlinedTextField(
                        value = discDraft,
                        onValueChange = {
                            discDraft = it
                            viewModel.setCartDiscount(parseArabicNum(it))
                        },
                        label = { Text("خصم ($cur)") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.width(106.dp),
                        shape = RoundedCornerShape(10.dp),
                    )
                }
                Button(
                    onClick = onCheckoutClick,
                    enabled = cart.lines.isNotEmpty() && !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("checkout_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (cart.returnMode) tokens.bad else MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (cart.returnMode) "اعتماد المرتجع — ${fmtMoney(cart.total)} $cur"
                        else "إتمام البيع والدفع — ${fmtMoney(cart.total)} $cur",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun CartLineRow(
    line: CartLine,
    currency: String,
    product: Product?,
    returnMode: Boolean,
    allowNegativeStock: Boolean,
    otherLinesBaseQty: Double,
    onQtyChange: (Double) -> Unit,
    onSelectUnit: (String) -> Unit,
    onAddBigUnit: () -> Unit,
    onOpenWeightPrice: () -> Unit,
    onRemove: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val hasBig = line.hasBigUnit || (product?.hasBigUnit == true && !product.bigUnitName.isNullOrBlank())
    val bigName = line.bigUnitName.ifBlank { product?.bigUnitName ?: "" }
    val smallName = product?.unit?.ifBlank { "حبة" } ?: line.unit
    val weightBased = remember(line.unit) { isWeightUnit(line.unit) }
    val weightHint = remember(line.qty, line.unit) { formatWeightHint(line.qty, line.unit) }

    // Inline selling mode for weight-based items: default to "price" (selling by money value)
    var inlineMode by remember(line.key) { mutableStateOf("price") }
    var amountDraft by remember(line.key) { mutableStateOf(fmtQty(line.lineTotal)) }
    var inlineStockError by remember(line.key) { mutableStateOf<String?>(null) }

    // Sync amount draft if qty changed from outside (e.g. dialog/barcode/stepper) while not matching
    LaunchedEffect(line.lineTotal, inlineMode) {
        if (inlineMode == "price") {
            val parsed = parseArabicNum(amountDraft)
            if (parsed <= 0.0 || kotlin.math.abs(parsed - line.lineTotal) > 0.02) {
                amountDraft = fmtQty(line.lineTotal)
            }
        }
    }

    val applyInlineAmount: (String) -> Unit = { raw ->
        amountDraft = raw
        val amt = parseArabicNum(raw)
        if (amt > 0.0 && line.price > 0.0) {
            val calcQty = round4(amt / line.price)
            val projected = otherLinesBaseQty + calcQty * line.factor
            if (product != null && !returnMode && !allowNegativeStock && projected > product.stock + 0.0005) {
                val maxAmt = round2(((product.stock - otherLinesBaseQty).coerceAtLeast(0.0) / line.factor) * line.price)
                inlineStockError = "المتوفر ${fmtQty(product.stock)} ${product.unit} (الحد الأقصى ~${fmtMoney(maxAmt)} $currency)"
            } else {
                inlineStockError = null
                if (calcQty > 0.0) {
                    onQtyChange(calcQty)
                }
            }
        } else {
            inlineStockError = null
        }
    }

    val dotColor = ProductTileColors[((product?.colorIndex ?: 0L).toInt()).coerceIn(0, ProductTileColors.lastIndex)]

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (weightBased) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else tokens.line,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Column {
                        Text(
                            text = line.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${fmtMoney(line.price)} $currency / ${line.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.muted,
                        )
                    }
                }
                MoneyText(
                    amount = line.lineTotal,
                    currency = currency,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (weightBased) {
                    IconButton(
                        onClick = onOpenWeightPrice,
                        modifier = Modifier.testTag("cart_weight_price_button_${line.productId}"),
                    ) {
                        Icon(
                            Icons.Outlined.Scale,
                            contentDescription = "تحديد بالوزن أو السعر",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.Close, contentDescription = "حذف الصنف", tint = tokens.muted, modifier = Modifier.size(18.dp))
                }
            }

        if (weightBased) {
            // Segmented inline toggle: By Price (default) vs By Weight
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.surface2)
                    .border(1.dp, tokens.line, RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val priceActive = inlineMode == "price"
                Surface(
                    onClick = {
                        inlineMode = "price"
                        inlineStockError = null
                        amountDraft = fmtQty(line.lineTotal)
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = if (priceActive) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cart_inline_price_tab_${line.productId}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "بالقيمة ($currency)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (priceActive) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
                val weightActive = inlineMode == "weight"
                Surface(
                    onClick = {
                        inlineMode = "weight"
                        inlineStockError = null
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = if (weightActive) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cart_inline_weight_tab_${line.productId}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "بالوزن (${line.unit})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (weightActive) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (weightBased && inlineMode == "price") {
            val halfPrice = remember(line.price) { round2(line.price / 2.0) }
            val quickAmounts = remember(line.price) {
                val list = mutableListOf<Double>()
                list.addAll(listOf(5.0, 10.0, 15.0, 20.0, 25.0, 50.0))
                if (halfPrice > 0.0 && list.none { kotlin.math.abs(it - halfPrice) < 0.01 }) {
                    list.add(halfPrice)
                }
                list.distinct().sorted().map { fmtQty(it) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = amountDraft,
                        onValueChange = applyInlineAmount,
                        label = { Text("المبلغ ($currency)") },
                        placeholder = { Text("25") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cart_inline_amount_input_${line.productId}"),
                        shape = RoundedCornerShape(10.dp),
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "يُخصم من المخزون",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.muted,
                        )
                        Text(
                            text = "${fmtQty(line.qty)} ${line.unit}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (weightHint.isNotBlank()) {
                            Text(
                                text = weightHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        MoneyText(
                            amount = line.lineTotal,
                            currency = currency,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                if (inlineStockError != null) {
                    Text(
                        text = inlineStockError!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.bad,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickAmounts.forEach { amt ->
                        val isSelected = kotlin.math.abs(parseArabicNum(amountDraft) - parseArabicNum(amt)) < 0.01
                        FilterChip(
                            selected = isSelected,
                            onClick = { applyInlineAmount(amt) },
                            label = { Text("$amt $currency") },
                            modifier = Modifier.testTag("cart_quick_amount_${line.productId}_$amt"),
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        onClick = { onQtyChange(line.qty - 1.0) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, tokens.line),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Remove, contentDescription = "إنقاص الكمية", modifier = Modifier.size(18.dp))
                        }
                    }
                    if (weightBased) {
                        Surface(
                            onClick = onOpenWeightPrice,
                            shape = RoundedCornerShape(8.dp),
                            color = tokens.surface2,
                            border = BorderStroke(1.dp, tokens.line),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("cart_qty_pill_${line.productId}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                LtrNumberText(
                                    text = fmtQty(line.qty),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tokens.surface2,
                            border = BorderStroke(1.dp, tokens.line),
                            modifier = Modifier.testTag("cart_qty_pill_${line.productId}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                LtrNumberText(
                                    text = fmtQty(line.qty),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = { onQtyChange(line.qty + 1.0) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, tokens.line),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, contentDescription = "زيادة الكمية", modifier = Modifier.size(18.dp))
                        }
                    }

                    // Unit selection buttons (Small / Big)
                    if (hasBig && bigName.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, tokens.line, RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface),
                        ) {
                            val isBig = line.unitMode == "big"
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (!isBig) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable { onSelectUnit("small") }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = smallName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (!isBig) FontWeight.Bold else FontWeight.Normal,
                                    color = if (!isBig) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isBig) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable { onSelectUnit("big") }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = bigName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isBig) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isBig) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    } else {
                        Text(line.unit, style = MaterialTheme.typography.labelSmall, color = tokens.muted, modifier = Modifier.padding(start = 4.dp))
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (weightHint.isNotBlank()) {
                        Text(
                            text = weightHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else if (!hasBig) {
                        Text(
                            text = "${fmtQty(line.qty)} ${line.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.muted,
                        )
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutDialog(
    ledger: DaftarLedger,
    cart: CartUiState,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onAddNewCustomer: () -> Unit,
    onConfirm: (List<PaymentSplit>, String) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    val cur = ledger.settings.currency
    val availableAccounts = remember(ledger.accounts) { ledger.activeAccounts }
    val defaultAccount = remember(availableAccounts) {
        availableAccounts.firstOrNull { it.isDefault }
            ?: availableAccounts.firstOrNull { it.id == "a_jawwalpay" }
            ?: availableAccounts.firstOrNull()
    }
    var selectedAccountId by rememberSaveable {
        mutableStateOf("")
    }
    val selectedAccount = remember(availableAccounts, selectedAccountId, defaultAccount) {
        if (selectedAccountId.isNotBlank()) {
            availableAccounts.firstOrNull { it.id == selectedAccountId } ?: defaultAccount
        } else {
            defaultAccount
        }
    }
    val hasCustomer = cart.customerId.isNotBlank()
    var paidText by remember(cart.customerId, cart.total) {
        mutableStateOf(if (hasCustomer) "0" else fmtQty(cart.total))
    }
    var phoneLastDigits by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val paidAmount = parseArabicNum(paidText).coerceIn(0.0, cart.total)
    val remaining = round2((cart.total - paidAmount).coerceAtLeast(0.0))
    val isFullTransfer = cart.total > 0.0 && paidAmount >= cart.total - 0.004
    val isFullCredit = hasCustomer && paidAmount <= 0.004
    val isPhoneDigitsValid = phoneLastDigits.isEmpty() || phoneLastDigits.length in 3..4

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (cart.returnMode) "اعتماد المرتجع" else "إتمام الدفع",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (cart.returnMode) tokens.badSoft else tokens.brandSoft,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (cart.returnMode) "إجمالي المرتجع" else "الإجمالي المطلوب",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        MoneyText(
                            amount = cart.total,
                            currency = cur,
                            color = if (cart.returnMode) tokens.bad else MaterialTheme.colorScheme.primary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val renderTransferButton: @Composable (Modifier) -> Unit = { btnMod ->
                        OutlinedButton(
                            onClick = { paidText = fmtQty(cart.total) },
                            modifier = btnMod
                                .height(48.dp)
                                .testTag("checkout_full_transfer_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isFullTransfer) tokens.brandSoft else Color.Transparent,
                                contentColor = if (isFullTransfer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            ),
                            border = BorderStroke(
                                width = if (isFullTransfer) 1.5.dp else 1.dp,
                                color = if (isFullTransfer) MaterialTheme.colorScheme.primary else tokens.line,
                            ),
                        ) {
                            Text(
                                text = "تحويل بنكي",
                                fontWeight = if (isFullTransfer) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                    val renderCreditButton: @Composable (Modifier) -> Unit = { btnMod ->
                        OutlinedButton(
                            onClick = { paidText = "0" },
                            enabled = hasCustomer,
                            modifier = btnMod
                                .height(48.dp)
                                .testTag("checkout_full_credit_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isFullCredit) tokens.warnSoft else Color.Transparent,
                                contentColor = if (isFullCredit) tokens.warn else MaterialTheme.colorScheme.onSurface,
                            ),
                            border = BorderStroke(
                                width = if (isFullCredit) 1.5.dp else 1.dp,
                                color = when {
                                    isFullCredit -> tokens.warn
                                    hasCustomer -> tokens.line
                                    else -> tokens.line.copy(alpha = 0.45f)
                                },
                            ),
                        ) {
                            Text(
                                text = "دين",
                                fontWeight = if (isFullCredit) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                    if (hasCustomer) {
                        renderCreditButton(Modifier.weight(1f))
                        renderTransferButton(Modifier.weight(1f))
                    } else {
                        renderTransferButton(Modifier.weight(1f))
                        renderCreditButton(Modifier.weight(1f))
                    }
                }

                OutlinedTextField(
                    value = paidText,
                    onValueChange = { paidText = it },
                    label = { Text(if (cart.returnMode) "المبلغ المُردّ نقداً ($cur)" else "المبلغ المدفوع ($cur)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                )

                OutlinedTextField(
                    value = phoneLastDigits,
                    onValueChange = { raw ->
                        val normalized = buildString {
                            raw.forEach { ch ->
                                when (ch) {
                                    in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                                    in '0'..'9' -> append(ch)
                                }
                            }
                        }.take(4)
                        phoneLastDigits = normalized
                    },
                    label = { Text("آخر 3-4 أرقام من رقم الجوال (اختياري)") },
                    placeholder = { Text("مثال: 1234") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.PhoneAndroid,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    isError = !isPhoneDigitsValid,
                    supportingText = if (!isPhoneDigitsValid) {
                        { Text("أدخل 3 أو 4 أرقام أو اتركها فارغة") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_phone_last_digits_input"),
                    shape = RoundedCornerShape(10.dp),
                )

                if (paidAmount > 0.0) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (cart.returnMode) "اختر الحساب المُردّ منه (تُسجّل الحركة فيه)" else "اختر طريقة الدفع",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (defaultAccount != null) {
                                StatusPill(
                                    text = "الأساسي: ${defaultAccount.name}",
                                    tone = PillTone.BRAND,
                                )
                            }
                        }
                        val rows = remember(availableAccounts) { availableAccounts.chunked(2) }
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowItems.forEach { acc ->
                                    val isSelected = selectedAccount?.id == acc.id
                                    Surface(
                                        onClick = { selectedAccountId = acc.id },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 62.dp)
                                            .testTag("checkout_account_${acc.id}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) tokens.brandSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else tokens.line,
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            AccountIcon(account = acc, size = 38.dp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = acc.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                val subLabel = when {
                                                    acc.isDefault && acc.note.isNotBlank() -> "افتراضي • ${acc.note}"
                                                    acc.isDefault -> "الحساب الأساسي"
                                                    else -> acc.note
                                                }
                                                if (subLabel.isNotBlank()) {
                                                    Text(
                                                        text = subLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (acc.isDefault) MaterialTheme.colorScheme.primary else tokens.muted,
                                                        fontWeight = if (acc.isDefault) FontWeight.SemiBold else FontWeight.Normal,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = "محدد",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (remaining > 0.004) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (cart.customerId.isBlank()) tokens.badSoft else tokens.warnSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = when {
                                    cart.customerId.isBlank() && cart.returnMode -> {
                                        "لا يمكن تسجيل متبقي مرتجع (${fmtMoney(remaining)} $cur) بدون اختيار عميل مسجل."
                                    }
                                    cart.customerId.isBlank() -> {
                                        "لا يمكن تسجيل متبقٍ آجل (${fmtMoney(remaining)} $cur) لحساب تحويل بنكي. اختر أو أضف عميلاً مسجلاً."
                                    }
                                    cart.returnMode -> {
                                        "المتبقي يُخصم من حساب ${cart.customerName}: ${fmtMoney(remaining)} $cur"
                                    }
                                    else -> {
                                        "المتبقي آجل على حساب ${cart.customerName}: ${fmtMoney(remaining)} $cur"
                                    }
                                },
                                color = if (cart.customerId.isBlank()) tokens.bad else tokens.warn,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                            if (cart.customerId.isBlank()) {
                                OutlinedButton(
                                    onClick = onAddNewCustomer,
                                    modifier = Modifier.testTag("checkout_add_customer_button"),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, tokens.bad.copy(alpha = 0.5f)),
                                ) {
                                    Icon(
                                        Icons.Outlined.PersonAdd,
                                        contentDescription = null,
                                        tint = tokens.bad,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "+ إضافة عميل جديد الآن",
                                        color = tokens.bad,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات (اختياري)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 2,
                )

                Button(
                    onClick = {
                        val acc = selectedAccount
                        val splits = if (paidAmount > 0.004 && acc != null) {
                            listOf(PaymentSplit(acc.id, acc.name, paidAmount))
                        } else emptyList()
                        val combinedNotes = listOfNotNull(
                            phoneLastDigits.takeIf { it.isNotBlank() }?.let { "آخر أرقام الجوال: $it" },
                            notes.trim().takeIf { it.isNotBlank() },
                        ).joinToString(" • ")
                        onConfirm(splits, combinedNotes)
                    },
                    enabled = !isBusy && isPhoneDigitsValid && !(cart.customerId.isBlank() && remaining > 0.004),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_checkout_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(if (cart.returnMode) "تأكيد المرتجع" else "تأكيد وحفظ الفاتورة")
                }
            }
        }
    }
}

@Composable
private fun HeldCartsDialog(
    heldCarts: List<HeldCart>,
    currency: String,
    onDismiss: () -> Unit,
    onRestore: (HeldCart) -> Unit,
    onDelete: (HeldCart) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("الفواتير المعلّقة", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                    }
                }
                heldCarts.forEach { hc ->
                    val sum = hc.parsedItems().sumOf { it.qty * it.price } - hc.discount
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, tokens.line, RoundedCornerShape(10.dp))
                            .clickable { onRestore(hc) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hc.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${hc.parsedItems().size} أصناف • ${fmtMoney(sum)} $currency", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                        }
                        IconButton(onClick = { onDelete(hc) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = tokens.bad)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickNewCustomerDialog(
    currency: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, notes: String, openingBalance: Double) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var openingBalText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val isValid = name.trim().isNotBlank()

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("quick_new_customer_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.line),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tokens.brandSoft,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    Icons.Outlined.PersonAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Text(
                            text = "إضافة عميل جديد",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                    }
                }

                Text(
                    text = "سيتم حفظ العميل في النظام وتحديده تلقائياً للسلة الحالية لمتابعة البيع أو تسجيل الآجل.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم العميل *") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_customer_name_input"),
                    shape = RoundedCornerShape(10.dp),
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف / الجوال (اختياري)") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_customer_phone_input"),
                    shape = RoundedCornerShape(10.dp),
                )

                OutlinedTextField(
                    value = openingBalText,
                    onValueChange = { openingBalText = it },
                    label = { Text("الرصيد الافتتاحي السابق إن وجد ($currency)") },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_customer_opening_balance_input"),
                    shape = RoundedCornerShape(10.dp),
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات / العنوان (اختياري)") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_customer_notes_input"),
                    shape = RoundedCornerShape(10.dp),
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            val openBal = openingBalText.toDoubleOrNull() ?: 0.0
                            onSave(name.trim(), phone.trim(), notes.trim(), openBal)
                        },
                        enabled = !isBusy && isValid,
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                            .testTag("save_and_select_customer_button"),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ واختيار العميل")
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightOrPriceDialog(
    product: Product?,
    existingLine: CartLine?,
    currency: String,
    returnMode: Boolean,
    allowNegativeStock: Boolean,
    otherLinesBaseQty: Double,
    onDismiss: () -> Unit,
    onConfirmQty: (Double) -> Unit,
    onConfirmAmount: (amount: Double, computedQty: Double) -> Unit,
    onPinShortcut: ((Product, Double) -> Unit)? = null,
) {
    val tokens = DaftarThemeTokens.colors
    val itemName = existingLine?.name ?: product?.name ?: ""
    val unitLabel = existingLine?.unit ?: product?.unit ?: "كيلو"
    val unitPrice = existingLine?.price ?: product?.price ?: 0.0
    val factor = existingLine?.factor ?: 1.0
    val kiloEligible = remember(unitLabel) { isKiloUnit(unitLabel) }
    val weightBased = remember(unitLabel) { isWeightUnit(unitLabel) }
    val isEditing = existingLine != null

    // Modes: "weight" | "price" — default to "price" (by value) for weight-based items
    var mode by remember { mutableStateOf(if (weightBased) "price" else "weight") }
    var useGrams by remember { mutableStateOf(false) }

    var weightText by remember {
        mutableStateOf(
            if (existingLine != null && existingLine.qty > 0.0) fmtQty(existingLine.qty) else ""
        )
    }
    var priceText by remember {
        mutableStateOf(
            if (existingLine != null && existingLine.lineTotal > 0.0) fmtQty(existingLine.lineTotal) else ""
        )
    }

    val rawWeight = parseArabicNum(weightText)
    val resolvedWeightQty = when {
        mode == "weight" && useGrams && kiloEligible -> round4(rawWeight / 1000.0)
        mode == "weight" -> round4(rawWeight)
        else -> 0.0
    }
    val enteredAmount = parseArabicNum(priceText)
    val resolvedPriceQty = if (mode == "price" && unitPrice > 0.0 && enteredAmount > 0.0) {
        round4(enteredAmount / unitPrice)
    } else 0.0

    val activeQty = if (mode == "weight") resolvedWeightQty else resolvedPriceQty
    val activeTotal = round2(activeQty * unitPrice)
    val weightHint = remember(activeQty, unitLabel) { formatWeightHint(activeQty, unitLabel) }

    val availableBaseStock = product?.stock ?: 0.0
    val projectedBaseQty = otherLinesBaseQty + (if (isEditing) activeQty else (existingLine?.qty ?: 0.0) + activeQty) * factor
    val stockExceeded = product != null && !returnMode && !allowNegativeStock && activeQty > 0.0 && projectedBaseQty > availableBaseStock + 0.0005

    val canConfirm = activeQty > 0.0 && !stockExceeded && (mode == "weight" || (unitPrice > 0.0 && enteredAmount > 0.0))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.brandSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Scale,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = itemName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${fmtMoney(unitPrice)} $currency / $unitLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.muted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                    }
                }

                // Segmented mode toggle: By Weight vs By Price
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.surface2)
                        .border(1.dp, tokens.line, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val weightSelected = mode == "weight"
                    Surface(
                        onClick = { mode = "weight" },
                        shape = RoundedCornerShape(9.dp),
                        color = if (weightSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("weight_mode_tab"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "بالوزن ($unitLabel)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (weightSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                    val priceSelected = mode == "price"
                    Surface(
                        onClick = { mode = "price" },
                        shape = RoundedCornerShape(9.dp),
                        color = if (priceSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("price_mode_tab"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "بالسعر ($currency)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (priceSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (mode == "weight") {
                    if (kiloEligible) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "وحدة الإدخال:",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.muted,
                            )
                            FilterChip(
                                selected = !useGrams,
                                onClick = {
                                    if (useGrams) {
                                        val g = parseArabicNum(weightText)
                                        weightText = if (g > 0.0) fmtQty(round4(g / 1000.0)) else ""
                                        useGrams = false
                                    }
                                },
                                label = { Text("كيلو ($unitLabel)") },
                                modifier = Modifier.testTag("weight_subunit_kg"),
                            )
                            FilterChip(
                                selected = useGrams,
                                onClick = {
                                    if (!useGrams) {
                                        val kg = parseArabicNum(weightText)
                                        weightText = if (kg > 0.0) round(kg * 1000.0).toLong().toString() else ""
                                        useGrams = true
                                    }
                                },
                                label = { Text("غرام (جم)") },
                                modifier = Modifier.testTag("weight_subunit_gram"),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = {
                            Text(
                                if (useGrams && kiloEligible) "أدخل الوزن بالغرام (مثال: 250)"
                                else "أدخل الكمية / الوزن بـ $unitLabel (مثال: 0.5)"
                            )
                        },
                        placeholder = { Text(if (useGrams && kiloEligible) "250" else "0.5") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("weight_value_input"),
                        shape = RoundedCornerShape(10.dp),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (useGrams && kiloEligible) {
                            listOf("100", "250", "500", "750", "1000").forEach { g ->
                                val label = if (g == "1000") "1 كغم" else "$g جم"
                                FilterChip(
                                    selected = weightText.trim() == g,
                                    onClick = { weightText = g },
                                    label = { Text(label) },
                                )
                            }
                        } else {
                            listOf("0.25", "0.5", "0.75", "1", "1.5", "2").forEach { q ->
                                val label = when {
                                    kiloEligible && q == "0.25" -> "ربع ($q)"
                                    kiloEligible && q == "0.5" -> "نصف ($q)"
                                    kiloEligible && q == "0.75" -> "¾ ($q)"
                                    else -> "$q $unitLabel"
                                }
                                FilterChip(
                                    selected = weightText.trim() == q,
                                    onClick = { weightText = q },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("أدخل المبلغ المطلوب ($currency)") },
                        placeholder = { Text("10") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("price_value_input"),
                        shape = RoundedCornerShape(10.dp),
                    )

                    if (unitPrice <= 0.0) {
                        Text(
                            text = "سعر الوحدة غير محدد لهذا الصنف، حدد السعر أولاً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.bad,
                        )
                    }

                    val dialogHalfPrice = remember(unitPrice) { round2(unitPrice / 2.0) }
                    val dialogQuickAmounts = remember(unitPrice) {
                        val list = mutableListOf(5.0, 10.0, 15.0, 20.0, 25.0, 50.0)
                        if (dialogHalfPrice > 0.0 && list.none { kotlin.math.abs(it - dialogHalfPrice) < 0.01 }) {
                            list.add(dialogHalfPrice)
                        }
                        list.distinct().sorted().map { fmtQty(it) }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        dialogQuickAmounts.forEach { amt ->
                            FilterChip(
                                selected = priceText.trim() == amt,
                                onClick = { priceText = amt },
                                label = { Text("$amt $currency") },
                            )
                        }
                    }
                }

                // Live calculation summary
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (stockExceeded) tokens.bad.copy(alpha = 0.08f) else tokens.surface2,
                    border = BorderStroke(
                        1.dp,
                        if (stockExceeded) tokens.bad.copy(alpha = 0.45f) else tokens.line,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (returnMode) "الوزن / الكمية المرتجعة" else "الوزن المخصوم من المخزون",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.muted,
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (activeQty > 0.0) "${fmtQty(activeQty)} $unitLabel" else "—",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (weightHint.isNotBlank()) {
                                    Text(
                                        text = weightHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = tokens.line)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "الإجمالي",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.muted,
                            )
                            MoneyText(
                                amount = activeTotal,
                                currency = currency,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (product != null) {
                            val afterStock = round3(
                                if (returnMode) product.stock + projectedBaseQty else product.stock - projectedBaseQty
                            )
                            Text(
                                text = if (stockExceeded) {
                                    "المخزون غير كافٍ — المتوفر: ${fmtQty(product.stock)} ${product.unit}"
                                } else if (activeQty > 0.0) {
                                    "المتوفر: ${fmtQty(product.stock)} ${product.unit} • المتبقي بعد العملية: ${fmtQty(afterStock)} ${product.unit}"
                                } else {
                                    "المتوفر بالمخزون: ${fmtQty(product.stock)} ${product.unit}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (stockExceeded) tokens.bad else tokens.muted,
                                fontWeight = if (stockExceeded) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }

                val pinTargetAmount = if (mode == "price") enteredAmount else activeTotal
                if (
                    product != null &&
                    unitPrice > 0.0 &&
                    pinTargetAmount > 0.0 &&
                    onPinShortcut != null
                ) {
                    val pinLabel = if (mode == "price") {
                        "تثبيت زر ${fmtQty(pinTargetAmount)} $currency في الكاشير"
                    } else {
                        val wHint = if (weightHint.isNotBlank()) " ($weightHint)" else " (${fmtQty(activeQty)} $unitLabel)"
                        "تثبيت زر سريع للوزن والسعر (${fmtQty(pinTargetAmount)} $currency$wHint)"
                    }
                    OutlinedButton(
                        onClick = { onPinShortcut(product, pinTargetAmount) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pin_weight_price_shortcut_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = pinLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            if (mode == "weight") {
                                onConfirmQty(resolvedWeightQty)
                            } else {
                                onConfirmAmount(enteredAmount, resolvedPriceQty)
                            }
                        },
                        enabled = canConfirm,
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                            .testTag("confirm_weight_price_button"),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEditing) "تحديث الكمية" else "إضافة للسلة")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeightQuickShortcutsStrip(
    shortcuts: List<Pair<WeightQuickShortcut, Product>>,
    currency: String,
    onUseShortcut: (WeightQuickShortcut, Product) -> Unit,
    onLongPressShortcut: (WeightQuickShortcut, Product) -> Unit,
    onAddClick: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        shortcuts.forEach { (shortcut, product) ->
            val calcQty = round4(shortcut.amount / product.price)
            val weightText = formatWeightHint(calcQty, product.unit)
                .ifBlank { "${fmtQty(calcQty)} ${product.unit}" }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tokens.brandSoft.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(
                        onClick = { onUseShortcut(shortcut, product) },
                        onLongClick = { onLongPressShortcut(shortcut, product) },
                    )
                    .testTag("weight_shortcut_${shortcut.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Scale,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = "${fmtQty(shortcut.amount)} $currency",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                            Text(
                                text = "• $weightText",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.muted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        Surface(
            onClick = onAddClick,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.line),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .testTag("add_weight_shortcut_strip_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "إضافة زر سعر للوزن",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun WeightQuickShortcutsDialog(
    products: List<Product>,
    shortcuts: List<Pair<WeightQuickShortcut, Product>>,
    currency: String,
    onDismiss: () -> Unit,
    onAddShortcut: (Product, Double) -> Unit,
    onDeleteShortcut: (WeightQuickShortcut) -> Unit,
    onClearAll: () -> Unit,
    onGoToProducts: () -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    var selectedProductId by remember(products) {
        mutableStateOf(products.firstOrNull()?.id.orEmpty())
    }
    val selectedProduct = products.firstOrNull { it.id == selectedProductId }
    val isWeight = selectedProduct != null && isWeightUnit(selectedProduct.unit)
    val unitLabel = selectedProduct?.unit ?: "حبة"

    // Pinning input mode: by price ("price") or by weight/qty ("weight")
    var pinMode by remember { mutableStateOf("price") }
    var amountText by remember { mutableStateOf("5") }
    var qtyText by remember { mutableStateOf("0.5") }

    val parsedAmount = if (pinMode == "price") {
        round2(parseArabicNum(amountText))
    } else {
        val q = parseArabicNum(qtyText)
        if (selectedProduct != null && selectedProduct.price > 0.0 && q > 0.0) {
            round2(q * selectedProduct.price)
        } else 0.0
    }

    val previewQty = if (selectedProduct != null && selectedProduct.price > 0.0 && parsedAmount > 0.0) {
        round4(parsedAmount / selectedProduct.price)
    } else 0.0

    val previewHint = if (selectedProduct != null && previewQty > 0.0) {
        if (isWeight) {
            formatWeightHint(previewQty, selectedProduct.unit)
                .ifBlank { "${fmtQty(previewQty)} ${selectedProduct.unit}" }
        } else {
            "${fmtQty(previewQty)} ${selectedProduct.unit}"
        }
    } else ""

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.brandSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Scale,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "أزرار سريعة للوزن والسعر",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "ثبّت زراً بسعر أو وزن محدد يضيف الكمية تلقائياً في الكاشير",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.muted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                    }
                }

                if (products.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surface2,
                        border = BorderStroke(1.dp, tokens.line),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "لا توجد أصناف مسجلة بسعر محدد حالياً.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.muted,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onGoToProducts,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("الانتقال للأصناف")
                            }
                        }
                    }
                } else {
                    var productSearch by remember { mutableStateOf("") }
                    val filteredProducts = remember(products, productSearch) {
                        val q = productSearch.trim().lowercase()
                        if (q.isBlank()) products else products.filter { it.name.lowercase().contains(q) || it.barcode.lowercase().contains(q) }
                    }
                    if (filteredProducts.firstOrNull { it.id == selectedProductId } == null) {
                        filteredProducts.firstOrNull()?.let { selectedProductId = it.id }
                    }

                    OutlinedTextField(
                        value = productSearch,
                        onValueChange = { productSearch = it },
                        label = { Text("ابحث عن صنف بالاسم أو الباركود...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shortcut_product_search_input"),
                        shape = RoundedCornerShape(10.dp),
                    )

                    if (filteredProducts.isEmpty()) {
                        Text(
                            text = "لا توجد أصناف مطابقة للبحث",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            filteredProducts.forEach { product ->
                                val isProductWeight = isWeightUnit(product.unit)
                                FilterChip(
                                    selected = product.id == selectedProductId,
                                    onClick = { selectedProductId = product.id },
                                    label = {
                                        Text(
                                            text = "${product.name} (${fmtQty(product.price)} $currency/${product.unit})",
                                            maxLines = 1,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isProductWeight) Icons.Outlined.Scale else Icons.Outlined.PushPin,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("shortcut_product_chip_${product.id}"),
                                )
                            }
                        }
                    }

                    // Mode segmented switch: By Price vs By Weight/Qty
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.surface2)
                            .border(1.dp, tokens.line, RoundedCornerShape(10.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            onClick = { pinMode = "price" },
                            shape = RoundedCornerShape(8.dp),
                            color = if (pinMode == "price") MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("shortcut_mode_price_tab"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "تثبيت بالسعر ($currency)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pinMode == "price") Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Surface(
                            onClick = { pinMode = "weight" },
                            shape = RoundedCornerShape(8.dp),
                            color = if (pinMode == "weight") MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("shortcut_mode_weight_tab"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isWeight) "تثبيت بالوزن ($unitLabel)" else "تثبيت بالكمية ($unitLabel)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pinMode == "weight") Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    if (pinMode == "price") {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text("السعر المثبّت للزر ($currency)") },
                            placeholder = { Text("5") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shortcut_amount_input"),
                            shape = RoundedCornerShape(10.dp),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("2", "3", "5", "10", "15", "20", "25", "50").forEach { amt ->
                                FilterChip(
                                    selected = amountText.trim() == amt,
                                    onClick = { amountText = amt },
                                    label = { Text("$amt $currency") },
                                    modifier = Modifier.testTag("shortcut_preset_amount_$amt"),
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it },
                            label = { Text("الوزن / الكمية المثبّتة ($unitLabel)") },
                            placeholder = { Text("0.5") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shortcut_qty_input"),
                            shape = RoundedCornerShape(10.dp),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("0.25", "0.5", "0.75", "1", "1.5", "2", "3").forEach { q ->
                                val label = when (q) {
                                    "0.25" -> "ربع ($q)"
                                    "0.5" -> "نصف ($q)"
                                    "0.75" -> "¾ ($q)"
                                    else -> "$q $unitLabel"
                                }
                                FilterChip(
                                    selected = qtyText.trim() == q,
                                    onClick = { qtyText = q },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("shortcut_preset_qty_$q"),
                                )
                            }
                        }
                    }

                    if (selectedProduct != null && previewQty > 0.0) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.brandSoft.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "معاينة الزر: ${selectedProduct.name} • ${fmtQty(parsedAmount)} $currency",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "يخصم $previewHint",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (selectedProduct != null && parsedAmount > 0.0) {
                                onAddShortcut(selectedProduct, parsedAmount)
                            }
                        },
                        enabled = selectedProduct != null && parsedAmount > 0.0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_weight_shortcut_confirm_button"),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (pinMode == "price") "تثبيت الزر بالسعر (${fmtQty(parsedAmount)} $currency)"
                            else "تثبيت الزر بالوزن (${previewHint})"
                        )
                    }
                }

                if (shortcuts.isNotEmpty()) {
                    HorizontalDivider(color = tokens.line)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "الأزرار المثبّتة حالياً (${shortcuts.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(
                            onClick = onClearAll,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("مسح الكل", color = tokens.bad)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        shortcuts.forEach { (shortcut, product) ->
                            val q = round4(shortcut.amount / product.price)
                            val hint = formatWeightHint(q, product.unit).ifBlank { "${fmtQty(q)} ${product.unit}" }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.surface2,
                                border = BorderStroke(1.dp, tokens.line),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${product.name} — ${fmtQty(shortcut.amount)} $currency",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "يخصم $hint من المخزون",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.muted,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteShortcut(shortcut) },
                                        modifier = Modifier.testTag("delete_weight_shortcut_${shortcut.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "حذف الزر",
                                            tint = tokens.bad,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "ملاحظة: يمكنك أيضاً حذف أي زر بسرعة عبر الضغط المطوّل عليه في شريط الكاشير.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.muted,
                    )
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("تم")
                }
            }
        }
    }
}

@Composable
private fun FreeScaleItemDialog(
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, unitPrice: Double, qty: Double) -> Unit,
) {
    val tokens = DaftarThemeTokens.colors
    var itemName by remember { mutableStateOf("") }
    var unitPriceText by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("1") }

    val parsedPrice = parseArabicNum(unitPriceText)
    val parsedWeight = parseArabicNum(weightText)
    val totalAmount = round2(parsedPrice * parsedWeight)
    val isValid = parsedPrice > 0.0 && parsedWeight > 0.0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("free_scale_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.brandSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Scale,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "ميزان حر / صنف سريع",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "بيع أي صنف بالوزن بدون اختيار صنف مسبقاً",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.muted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                    }
                }

                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text("اسم الصنف (مثال: بندورة، خيار)") },
                    placeholder = { Text("صنف وزن حر") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("free_scale_name_input"),
                    shape = RoundedCornerShape(10.dp),
                )

                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it },
                    label = { Text("سعر الكيلو الواحد ($currency) *") },
                    placeholder = { Text("5") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("free_scale_price_input"),
                    shape = RoundedCornerShape(10.dp),
                )

                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("الوزن / الكمية (كيلو) *") },
                    placeholder = { Text("1") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("free_scale_weight_input"),
                    shape = RoundedCornerShape(10.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("0.25", "0.5", "0.75", "1", "1.5", "2", "3", "5").forEach { w ->
                        FilterChip(
                            selected = weightText.trim() == w,
                            onClick = { weightText = w },
                            label = { Text("$w كيلو") },
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.surface2,
                    border = BorderStroke(1.dp, tokens.line),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "الإجمالي المحسوب",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.muted,
                        )
                        MoneyText(
                            amount = totalAmount,
                            currency = currency,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            onConfirm(itemName, parsedPrice, parsedWeight)
                        },
                        enabled = isValid,
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                            .testTag("free_scale_confirm_button"),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إضافة للسلة")
                    }
                }
            }
        }
    }
}
