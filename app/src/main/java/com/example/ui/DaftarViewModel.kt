package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuditLogEntry
import com.example.data.CartLine
import com.example.data.CloudSyncStatus
import com.example.data.DaftarLedger
import com.example.data.DaftarRepository
import com.example.data.HeldCart
import com.example.data.Invoice
import com.example.data.LicensingConstants
import com.example.data.LineItem
import com.example.data.PaymentSplit
import com.example.data.PendingRegistration
import com.example.data.Product
import com.example.data.Purchase
import com.example.data.ShopSettings
import com.example.data.UiState
import com.example.data.Voucher
import com.example.data.fmtQty
import com.example.data.friendlyArabicError
import com.example.data.round2
import com.example.data.round4
import com.example.ui.components.PosSoundEffects
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DaftarRoute(val title: String) {
    HOME("الرئيسية"),
    POS("الكاشير"),
    PRODUCTS("الأصناف"),
    INVOICES("الفواتير"),
    CUSTOMERS("العملاء"),
    SUPPLIERS("الموردون"),
    PURCHASES("المشتريات"),
    VOUCHERS("السندات"),
    ACCOUNTS("الحسابات"),
    REPORTS("التقارير"),
    AUDIT_LOG("سجل الحركات"),
    SETTINGS("الإعدادات"),
    ADMIN_LICENSES("إدارة التفعيلات"),
}

data class CartUiState(
    val lines: List<CartLine> = emptyList(),
    val customerId: String = "",
    val customerName: String = "تحويل بنكي",
    val discountText: String = "",
    val discount: Double = 0.0,
    val returnMode: Boolean = false,
) {
    val subtotal: Double get() = round2(lines.sumOf { it.lineTotal })
    val total: Double get() = round2((subtotal - discount).coerceAtLeast(0.0))
    val itemCount: Int get() = lines.size
}

data class ToastMessage(val text: String, val isError: Boolean = false)

data class OwnerAuthPrompt(
    val reason: String,
    val error: String? = null,
    val onApproved: () -> Unit,
)

class DaftarViewModel(
    private val repository: DaftarRepository,
    private val currentUserId: String,
    private val initialRegistration: PendingRegistration? = null,
) : ViewModel() {

    val ledgerState: StateFlow<UiState<DaftarLedger>> = repository.observeLedger(currentUserId)
        .map<DaftarLedger, UiState<DaftarLedger>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing ledger", rootError)
            emit(UiState.Error(friendlyArabicError(rootError)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val auditLogState: StateFlow<UiState<List<AuditLogEntry>>> = repository.observeAuditLog(currentUserId)
        .map<List<AuditLogEntry>, UiState<List<AuditLogEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing audit log", rootError)
            emit(UiState.Error(friendlyArabicError(rootError)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val cloudSyncStatus: StateFlow<CloudSyncStatus> = repository.observeCloudSyncStatus(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            emit(CloudSyncStatus(hasPendingWrites = false, isFromCache = true))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudSyncStatus(),
        )

    private val _carts = MutableStateFlow(List(CART_SLOT_COUNT) { CartUiState() })
    val carts: StateFlow<List<CartUiState>> = _carts.asStateFlow()

    private val _activeCartIndex = MutableStateFlow(0)
    val activeCartIndex: StateFlow<Int> = _activeCartIndex.asStateFlow()

    val cart: StateFlow<CartUiState> = combine(_carts, _activeCartIndex) { list, idx ->
        list[idx.coerceIn(0, list.lastIndex)]
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CartUiState(),
    )

    private fun currentCart(): CartUiState {
        val list = _carts.value
        val idx = _activeCartIndex.value.coerceIn(0, list.lastIndex)
        return list[idx]
    }

    private fun updateActiveCart(transform: (CartUiState) -> CartUiState) {
        val idx = _activeCartIndex.value.coerceIn(0, CART_SLOT_COUNT - 1)
        _carts.update { list ->
            list.mapIndexed { i, state -> if (i == idx) transform(state) else state }
        }
    }

    fun selectCartSlot(index: Int) {
        if (index in 0 until CART_SLOT_COUNT && index != _activeCartIndex.value) {
            _activeCartIndex.value = index
            PosSoundEffects.playCartSwitch()
        }
    }

    private val _toasts = MutableSharedFlow<ToastMessage>(extraBufferCapacity = 8)
    val toasts = _toasts.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _lastReceiptInvoice = MutableStateFlow<Invoice?>(null)
    val lastReceiptInvoice: StateFlow<Invoice?> = _lastReceiptInvoice.asStateFlow()

    private val _ownerAuthPrompt = MutableStateFlow<OwnerAuthPrompt?>(null)
    val ownerAuthPrompt: StateFlow<OwnerAuthPrompt?> = _ownerAuthPrompt.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialSetup(
                defaultShopName = initialRegistration?.shopName?.ifBlank { "محلي" } ?: "محلي",
                defaultOwnerName = initialRegistration?.ownerName.orEmpty(),
                defaultPhone = initialRegistration?.phone.orEmpty(),
                defaultEmail = initialRegistration?.email.orEmpty(),
            ).onFailure { notify(friendlyArabicError(it), isError = true) }
        }
    }

    fun notify(text: String, isError: Boolean = false) {
        _toasts.tryEmit(ToastMessage(text, isError))
    }

    fun dismissReceipt() {
        _lastReceiptInvoice.value = null
    }

    fun showReceipt(invoice: Invoice) {
        _lastReceiptInvoice.value = invoice
    }

    private var sessionOwnerVerified = false

    fun requestOwnerAuth(
        settings: ShopSettings,
        reason: String,
        forceRequire: Boolean = false,
        onApproved: () -> Unit,
    ) {
        if (!forceRequire && !settings.ownerPasswordEnabled) {
            onApproved()
            return
        }
        if (sessionOwnerVerified) {
            onApproved()
            return
        }
        _ownerAuthPrompt.value = OwnerAuthPrompt(reason = reason, error = null, onApproved = onApproved)
    }

    fun submitOwnerAuthPassword(settings: ShopSettings, input: String) {
        val current = _ownerAuthPrompt.value ?: return
        if (LicensingConstants.verifyOwnerPassword(settings, input)) {
            sessionOwnerVerified = true
            _ownerAuthPrompt.value = null
            current.onApproved()
        } else {
            _ownerAuthPrompt.value = current.copy(error = "كلمة السر غير صحيحة")
        }
    }

    fun markSessionOwnerVerified() {
        sessionOwnerVerified = true
    }

    fun dismissOwnerAuth() {
        _ownerAuthPrompt.value = null
    }

    // ---------- POS Cart Operations ----------
    fun addProductToCart(
        product: Product,
        ledger: DaftarLedger,
        unitMode: String = "small",
        playSound: Boolean = true,
    ) {
        val useBig = unitMode == "big" && product.hasBigUnit && product.bigUnitName.isNotBlank()
        val factor = if (useBig) product.bigUnitFactor else 1.0
        val unitPrice = if (useBig) product.bigUnitPrice else product.price
        val unitLabel = if (useBig) product.bigUnitName else product.unit
        val lineKey = "${product.id}_$unitMode"

        val current = currentCart()
        val existingQtyBase = current.lines.filter { it.productId == product.id }.sumOf { it.baseQty }
        if (!current.returnMode && !ledger.settings.allowNegativeStock && existingQtyBase + factor > product.stock + 0.0001) {
            notify("المخزون غير كافٍ للصنف ${product.name}", isError = true)
            return
        }

        updateActiveCart { state ->
            val idx = state.lines.indexOfFirst { it.key == lineKey }
            val updatedLines = if (idx >= 0) {
                state.lines.mapIndexed { i, line ->
                    if (i == idx) line.copy(qty = round4(line.qty + 1.0)) else line
                }
            } else {
                state.lines + CartLine(
                    key = lineKey,
                    productId = product.id,
                    name = product.name,
                    unit = unitLabel,
                    bigUnitName = product.bigUnitName,
                    hasBigUnit = product.hasBigUnit,
                    bigUnitFactor = product.bigUnitFactor,
                    smallUnitPrice = product.price,
                    bigUnitPrice = product.bigUnitPrice,
                    unitMode = if (useBig) "big" else "small",
                    factor = factor,
                    qty = 1.0,
                    price = unitPrice,
                    cost = round2(product.cost * factor),
                )
            }
            state.copy(lines = updatedLines)
        }
        if (playSound) {
            PosSoundEffects.playItemAdded()
        }
    }

    fun updateCartLineQty(lineKey: String, newQty: Double) {
        updateActiveCart { state ->
            if (newQty <= 0.0) {
                state.copy(lines = state.lines.filterNot { it.key == lineKey })
            } else {
                state.copy(lines = state.lines.map { if (it.key == lineKey) it.copy(qty = round4(newQty)) else it })
            }
        }
    }

    fun addOrSetCartLineByQty(
        product: Product,
        ledger: DaftarLedger,
        qty: Double,
        unitMode: String = "small",
        replaceExisting: Boolean = false,
        playSound: Boolean = true,
    ): Boolean {
        val cleanQty = round4(qty)
        if (cleanQty <= 0.0) {
            notify("أدخل وزناً أو كمية أكبر من صفر", isError = true)
            return false
        }
        val useBig = unitMode == "big" && product.hasBigUnit && product.bigUnitName.isNotBlank()
        val factor = if (useBig) product.bigUnitFactor else 1.0
        val unitPrice = if (useBig) product.bigUnitPrice else product.price
        val unitLabel = if (useBig) product.bigUnitName else product.unit
        val lineKey = "${product.id}_$unitMode"

        val current = currentCart()
        val otherBaseQty = current.lines
            .filter { it.productId == product.id && !(replaceExisting && it.key == lineKey) }
            .sumOf { it.baseQty }
        val existingLineQty = if (replaceExisting) 0.0 else (current.lines.firstOrNull { it.key == lineKey }?.qty ?: 0.0)
        val targetQty = round4(existingLineQty + cleanQty)
        val targetBaseQty = otherBaseQty + targetQty * factor

        if (!current.returnMode && !ledger.settings.allowNegativeStock && targetBaseQty > product.stock + 0.0005) {
            notify("المخزون غير كافٍ للصنف ${product.name} (المتوفر: ${fmtQty(product.stock)} ${product.unit})", isError = true)
            return false
        }

        updateActiveCart { state ->
            val idx = state.lines.indexOfFirst { it.key == lineKey }
            val updatedLines = if (idx >= 0) {
                state.lines.mapIndexed { i, line ->
                    if (i == idx) line.copy(qty = targetQty) else line
                }
            } else {
                state.lines + CartLine(
                    key = lineKey,
                    productId = product.id,
                    name = product.name,
                    unit = unitLabel,
                    bigUnitName = product.bigUnitName,
                    hasBigUnit = product.hasBigUnit,
                    bigUnitFactor = product.bigUnitFactor,
                    smallUnitPrice = product.price,
                    bigUnitPrice = product.bigUnitPrice,
                    unitMode = if (useBig) "big" else "small",
                    factor = factor,
                    qty = cleanQty,
                    price = unitPrice,
                    cost = round2(product.cost * factor),
                )
            }
            state.copy(lines = updatedLines)
        }
        if (playSound) {
            PosSoundEffects.playItemAdded()
        }
        return true
    }

    fun updateCartLineByAmount(lineKey: String, amount: Double, ledger: DaftarLedger): Boolean {
        val current = currentCart()
        val line = current.lines.firstOrNull { it.key == lineKey } ?: return false
        if (amount <= 0.0) {
            notify("أدخل مبلغاً أكبر من صفر", isError = true)
            return false
        }
        if (line.price <= 0.0) {
            notify("سعر الوحدة غير محدد لهذا الصنف", isError = true)
            return false
        }
        val calculatedQty = round4(amount / line.price)
        if (calculatedQty <= 0.0) {
            notify("المبلغ صغير جداً مقارنة بسعر الوحدة", isError = true)
            return false
        }
        val product = ledger.products.firstOrNull { it.id == line.productId }
        if (product != null && !current.returnMode && !ledger.settings.allowNegativeStock) {
            val otherBaseQty = current.lines.filter { it.productId == product.id && it.key != lineKey }.sumOf { it.baseQty }
            if (otherBaseQty + calculatedQty * line.factor > product.stock + 0.0005) {
                notify("المخزون غير كافٍ للصنف ${product.name} (المتوفر: ${fmtQty(product.stock)} ${product.unit})", isError = true)
                return false
            }
        }
        updateActiveCart { state ->
            state.copy(lines = state.lines.map { if (it.key == lineKey) it.copy(qty = calculatedQty) else it })
        }
        return true
    }

    fun addCustomWeightItemToCart(
        name: String,
        unitPrice: Double,
        qty: Double,
        playSound: Boolean = true,
    ): Boolean {
        val cleanName = name.trim().ifBlank { "صنف وزن حر" }
        val cleanPrice = round2(unitPrice)
        val cleanQty = round4(qty)
        if (cleanQty <= 0.0) {
            notify("أدخل وزناً أو كمية أكبر من صفر", isError = true)
            return false
        }
        if (cleanPrice <= 0.0) {
            notify("أدخل سعر وحدة صحيحاً", isError = true)
            return false
        }
        val lineKey = "custom_scale_${System.currentTimeMillis()}"
        updateActiveCart { state ->
            state.copy(
                lines = state.lines + CartLine(
                    key = lineKey,
                    productId = "",
                    name = cleanName,
                    unit = "كيلو",
                    qty = cleanQty,
                    price = cleanPrice,
                    cost = 0.0,
                )
            )
        }
        if (playSound) PosSoundEffects.playItemAdded()
        return true
    }

    fun updateCartLinePrice(lineKey: String, newPrice: Double) {
        updateActiveCart { state ->
            state.copy(lines = state.lines.map { if (it.key == lineKey) it.copy(price = round2(newPrice.coerceAtLeast(0.0))) else it })
        }
    }

    fun switchCartLineUnit(lineKey: String, targetUnitMode: String, ledger: DaftarLedger) {
        updateActiveCart { state ->
            val targetLine = state.lines.firstOrNull { it.key == lineKey } ?: return@updateActiveCart state
            val product = ledger.products.firstOrNull { it.id == targetLine.productId }
            val hasBig = targetLine.hasBigUnit || (product?.hasBigUnit == true && !product.bigUnitName.isNullOrBlank())
            if (!hasBig) return@updateActiveCart state

            val isBig = targetUnitMode == "big"
            val bigUnitName = targetLine.bigUnitName.ifBlank { product?.bigUnitName ?: "وحدة كبرى" }
            val smallUnitName = product?.unit?.ifBlank { "حبة" } ?: targetLine.unit
            val factor = if (isBig) (if (targetLine.bigUnitFactor > 1.0) targetLine.bigUnitFactor else (product?.bigUnitFactor ?: 1.0)) else 1.0
            val price = if (isBig) (if (targetLine.bigUnitPrice > 0.0) targetLine.bigUnitPrice else (product?.bigUnitPrice ?: 0.0)) else (if (targetLine.smallUnitPrice > 0.0) targetLine.smallUnitPrice else (product?.price ?: targetLine.price))
            val baseCost = product?.cost ?: (if (targetLine.factor > 0) targetLine.cost / targetLine.factor else targetLine.cost)
            val newKey = "${targetLine.productId}_$targetUnitMode"

            // Check if cart already has another line with newKey
            val existingIndex = state.lines.indexOfFirst { it.key == newKey }
            val updatedLines = if (existingIndex >= 0 && state.lines[existingIndex].key != targetLine.key) {
                // Merge quantities with existing line
                state.lines.filterNot { it.key == targetLine.key }.map { line ->
                    if (line.key == newKey) {
                        line.copy(qty = round4(line.qty + targetLine.qty))
                    } else line
                }
            } else {
                state.lines.map { line ->
                    if (line.key == targetLine.key) {
                        line.copy(
                            key = newKey,
                            unitMode = targetUnitMode,
                            unit = if (isBig) bigUnitName else smallUnitName,
                            factor = factor,
                            price = price,
                            cost = round2(baseCost * factor),
                        )
                    } else line
                }
            }
            state.copy(lines = updatedLines)
        }
    }

    fun toggleCartLineUnit(lineKey: String, ledger: DaftarLedger) {
        val currentLine = currentCart().lines.firstOrNull { it.key == lineKey } ?: return
        val targetMode = if (currentLine.unitMode == "big") "small" else "big"
        switchCartLineUnit(lineKey, targetMode, ledger)
    }

    fun addBigUnitToCart(productId: String, ledger: DaftarLedger) {
        val product = ledger.products.firstOrNull { it.id == productId } ?: return
        addProductToCart(product, ledger, unitMode = "big")
    }

    fun removeCartLine(lineKey: String) {
        updateActiveCart { state -> state.copy(lines = state.lines.filterNot { it.key == lineKey }) }
    }

    fun setCartCustomer(customerId: String, customerName: String) {
        updateActiveCart { it.copy(customerId = customerId, customerName = customerName.ifBlank { "تحويل بنكي" }) }
    }

    fun setCartDiscount(discount: Double) {
        updateActiveCart { state ->
            val d = discount.coerceIn(0.0, state.subtotal)
            state.copy(discount = round2(d), discountText = if (d == 0.0) "" else d.toString())
        }
    }

    fun setReturnMode(enabled: Boolean) {
        updateActiveCart { it.copy(returnMode = enabled) }
    }

    fun clearCart() {
        updateActiveCart { CartUiState() }
    }

    fun loadHeldCart(held: HeldCart, ledger: DaftarLedger) {
        val mapped = held.parsedItems().mapIndexed { idx, li ->
            val p = ledger.products.firstOrNull { it.id == li.productId }
            CartLine(
                key = "${li.productId}_${li.unitMode}_$idx",
                productId = li.productId,
                name = li.name,
                unit = li.unit,
                bigUnitName = p?.bigUnitName ?: "",
                hasBigUnit = p?.hasBigUnit ?: false,
                bigUnitFactor = p?.bigUnitFactor ?: 1.0,
                smallUnitPrice = p?.price ?: li.price,
                bigUnitPrice = p?.bigUnitPrice ?: li.price,
                unitMode = li.unitMode,
                factor = li.factor,
                qty = li.qty,
                price = li.price,
                cost = li.cost,
            )
        }
        updateActiveCart {
            CartUiState(
                lines = mapped,
                customerId = held.customerId,
                customerName = com.example.data.displayCustomerLabel(held.customerName),
                discount = held.discount,
                discountText = if (held.discount > 0) held.discount.toString() else "",
            )
        }
        viewModelScope.launch { repository.deleteHeldCart(held.id) }
        notify("تم استرجاع الفاتورة المعلّقة")
    }

    fun holdCurrentCart(ledger: DaftarLedger) {
        val c = currentCart()
        if (c.lines.isEmpty()) {
            notify("السلة فارغة", isError = true)
            return
        }
        val label = "طلب #${ledger.heldCarts.size + 1} (${c.customerName})"
        val items = c.lines.map {
            LineItem(it.productId, it.name, it.unit, it.unitMode, it.factor, it.qty, it.price, it.cost)
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.holdCart(label, c.customerId, c.customerName, c.discount, items)
                .onSuccess {
                    clearCart()
                    notify("تم تعليق الفاتورة")
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun deleteHeldCart(id: String) {
        viewModelScope.launch {
            repository.deleteHeldCart(id)
                .onFailure { notify(friendlyArabicError(it), isError = true) }
        }
    }

    fun checkoutCart(
        ledger: DaftarLedger,
        payments: List<PaymentSplit>,
        notes: String,
        onDone: () -> Unit = {},
    ) {
        val c = currentCart()
        if (c.lines.isEmpty()) {
            notify("السلة فارغة", isError = true)
            return
        }
        val paid = payments.sumOf { it.amount }
        if (c.customerId.isBlank() && paid + 0.01 < c.total) {
            notify("للبيع الآجل يرجى اختيار عميل مسجل", isError = true)
            return
        }
        val lineItems = c.lines.map {
            LineItem(it.productId, it.name, it.unit, it.unitMode, it.factor, it.qty, it.price, it.cost)
        }
        val kind = if (c.returnMode) "return" else "sale"
        viewModelScope.launch {
            _isBusy.value = true
            repository.createInvoice(
                ledger = ledger,
                kind = kind,
                customerId = c.customerId,
                customerName = c.customerName,
                lines = lineItems,
                discount = c.discount,
                payments = payments,
                notes = notes,
            ).onSuccess { inv ->
                PosSoundEffects.playPaymentSuccess()
                clearCart()
                _lastReceiptInvoice.value = inv
                notify(if (kind == "return") "تم تسجيل المرتجع ${inv.number}" else "تم حفظ الفاتورة ${inv.number}")
                onDone()
            }.onFailure {
                notify(friendlyArabicError(it), isError = true)
            }
            _isBusy.value = false
        }
    }

    // ---------- Repository Facade Actions ----------
    fun saveProduct(
        id: String?, name: String, category: String, barcode: String, unit: String,
        price: Double, cost: Double, stock: Double, lowStockAlert: Double, colorIndex: Long,
        hasBigUnit: Boolean, bigUnitName: String, bigUnitFactor: Double, bigUnitPrice: Double,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveProduct(
                id, name, category, barcode, unit, price, cost, stock, lowStockAlert, colorIndex,
                hasBigUnit, bigUnitName, bigUnitFactor, bigUnitPrice,
            ).onSuccess {
                notify(if (id.isNullOrBlank()) "تم إضافة الصنف" else "تم تحديث الصنف")
                onDone()
            }.onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun adjustStock(productId: String, newStock: Double, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.adjustProductStock(productId, newStock)
                .onSuccess {
                    notify("تم تعديل المخزون")
                    onDone()
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
        }
    }

    fun deleteProduct(id: String) {
        viewModelScope.launch {
            repository.deleteProduct(id)
                .onSuccess { notify("تم حذف الصنف") }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
        }
    }

    fun saveCustomer(id: String?, name: String, phone: String, notes: String, openingBalance: Double, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveCustomer(id, name, phone, notes, openingBalance)
                .onSuccess { savedId ->
                    notify(if (id.isNullOrBlank()) "تم إضافة العميل" else "تم تحديث بيانات العميل")
                    onDone(savedId)
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun deleteCustomer(ledger: DaftarLedger, id: String) {
        val customer = ledger.customers.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            repository.deleteCustomer(ledger, customer)
                .onSuccess { notify("تم حذف العميل (مع تسجيل العملية في سجل الحركات)") }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
        }
    }

    fun saveSupplier(id: String?, name: String, phone: String, notes: String, openingBalance: Double, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveSupplier(id, name, phone, notes, openingBalance)
                .onSuccess { savedId ->
                    notify(if (id.isNullOrBlank()) "تم إضافة المورد" else "تم تحديث بيانات المورد")
                    onDone(savedId)
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun deleteSupplier(id: String) {
        viewModelScope.launch {
            repository.deleteSupplier(id)
                .onSuccess { notify("تم حذف المورد") }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
        }
    }

    fun saveAccount(id: String?, name: String, type: String, openingBalance: Double, isDefault: Boolean, note: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveAccount(id, name, type, openingBalance, isDefault, note)
                .onSuccess {
                    notify("تم تحديث الحساب")
                    onDone()
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun setDefaultAccount(accountId: String) {
        viewModelScope.launch {
            repository.setDefaultAccount(accountId)
                .onSuccess { notify("تم تعيين الحساب الافتراضي للدفع") }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
        }
    }

    fun setExtraAccountEnabled(accountId: String, defaultName: String, type: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.setExtraAccountEnabled(accountId, defaultName, type, enabled)
                .onSuccess {
                    notify(if (enabled) "تم تفعيل «$defaultName» وإضافته لإتمام الدفع" else "تم تعطيل «$defaultName»")
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
        }
    }

    fun createPurchase(
        ledger: DaftarLedger,
        supplierId: String,
        supplierName: String,
        lines: List<LineItem>,
        payments: List<PaymentSplit>,
        notes: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createPurchase(ledger, supplierId, supplierName, lines, payments, notes)
                .onSuccess {
                    notify("تم تسجيل فاتورة المشتريات وتحديث المخزون")
                    onDone()
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun deletePurchase(ledger: DaftarLedger, purchase: Purchase) {
        viewModelScope.launch {
            repository.deletePurchase(ledger, purchase)
                .onSuccess { notify("تم حذف فاتورة المشتريات") }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
        }
    }

    fun deleteInvoice(ledger: DaftarLedger, invoice: Invoice) {
        viewModelScope.launch {
            repository.deleteInvoice(ledger, invoice)
                .onSuccess { notify("تم حذف الفاتورة وإعادة المخزون") }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
        }
    }

    fun returnInvoiceFully(
        ledger: DaftarLedger,
        invoice: Invoice,
        refundAccountId: String? = null,
        onDone: () -> Unit = {},
    ) {
        val active = ledger.activeAccounts
        val account = if (!refundAccountId.isNullOrBlank()) {
            active.firstOrNull { it.id == refundAccountId }
                ?: ledger.accounts.firstOrNull { it.id == refundAccountId }
        } else {
            active.firstOrNull { it.isDefault }
                ?: active.firstOrNull()
                ?: ledger.accounts.firstOrNull()
        }
        val refunds = if (invoice.paid > 0 && account != null) {
            listOf(PaymentSplit(account.id, account.name, invoice.paid))
        } else emptyList()
        viewModelScope.launch {
            _isBusy.value = true
            repository.createInvoice(
                ledger = ledger,
                kind = "return",
                customerId = invoice.customerId,
                customerName = invoice.customerName,
                lines = invoice.parsedItems(),
                discount = invoice.discount,
                payments = refunds,
                notes = "مرتجع للفاتورة ${invoice.number}",
                originalInvoiceId = invoice.id,
            ).onSuccess { ret ->
                _lastReceiptInvoice.value = ret
                notify("تم إصدار مرتجع ${ret.number}")
                onDone()
            }.onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun createVoucher(
        ledger: DaftarLedger,
        kind: String,
        partyType: String,
        partyId: String,
        partyName: String,
        accountId: String,
        toAccountId: String,
        category: String,
        amount: Double,
        notes: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createVoucher(ledger, kind, partyType, partyId, partyName, accountId, toAccountId, category, amount, notes)
                .onSuccess {
                    val label = when (kind) {
                        "receipt" -> "تم تسجيل سند القبض"
                        "payment" -> "تم تسجيل سند الصرف"
                        "expense" -> "تم تسجيل المصروف"
                        else -> "تم تنفيذ التحويل"
                    }
                    notify(label)
                    onDone()
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun deleteVoucher(ledger: DaftarLedger, voucher: Voucher) {
        viewModelScope.launch {
            repository.deleteVoucher(ledger, voucher)
                .onSuccess { notify("تم حذف السند (مع بقاء نسخة في سجل الحركات)") }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
        }
    }

    fun applyRegistrationProfile(
        shopName: String,
        ownerName: String,
        phone: String,
        email: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveRegistrationProfile(shopName, ownerName, phone, email)
                .onSuccess {
                    notify("تم تسجيل بيانات السوبر ماركت بنجاح")
                    onDone()
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun updateSettings(
        shopName: String,
        ownerName: String,
        phone: String,
        email: String,
        currency: String,
        countryCode: String,
        allowNegative: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateSettings(shopName, ownerName, phone, email, currency, countryCode, allowNegative)
                .onSuccess {
                    notify("تم حفظ الإعدادات")
                    onDone()
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun updateOwnerPassword(enabled: Boolean, passwordHash: String, message: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateOwnerPassword(enabled, passwordHash)
                .onSuccess {
                    notify(message)
                    onDone()
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.clearAllUserData()
                .onSuccess {
                    clearCart()
                    notify("تم تصفير البيانات بنجاح")
                }
                .onFailure { notify(friendlyArabicError(it), isError = true) }
            _isBusy.value = false
        }
    }

    companion object {
        private const val TAG = "DaftarVM"
        const val CART_SLOT_COUNT = 3
    }
}
