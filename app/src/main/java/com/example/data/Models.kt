package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

const val DEFAULT_WALKIN_CUSTOMER_LABEL = "تحويل بنكي"

fun displayCustomerLabel(raw: String): String {
    val clean = raw.trim()
    return if (clean.isEmpty() || clean == "عميل نقدي") DEFAULT_WALKIN_CUSTOMER_LABEL else clean
}

@Keep
@IgnoreExtraProperties
data class ShopSettings(
    @DocumentId val id: String = "shop",
    val userId: String = "",
    val shopName: String = "محلي",
    val ownerName: String = "",
    val phone: String = "",
    val email: String = "",
    val currency: String = "₪",
    val countryCode: String = "972",
    val allowNegativeStock: Boolean = true,
    val seededDemo: Boolean = false,
    val ownerPasswordEnabled: Boolean = false,
    val ownerPasswordHash: String = "",
    val nextSaleNo: Long = 1L,
    val nextReturnNo: Long = 1L,
    val nextPurchaseNo: Long = 1L,
    val nextVoucherNo: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Account(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: String = "cash", // cash | bank | wallet
    val openingBalance: Double = 0.0,
    @get:PropertyName("isDefault")
    @set:PropertyName("isDefault")
    var isDefault: Boolean = false,
    val checkoutEnabled: Boolean = false,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val isExtraAccount: Boolean get() = id in EXTRA_ACCOUNT_IDS
}

data class ExtraAccountSpec(
    val id: String,
    val defaultName: String,
    val type: String,
)

val EXTRA_ACCOUNT_SPECS = listOf(
    ExtraAccountSpec("a_jawwalpay_2", "جوال بي 2", "wallet"),
    ExtraAccountSpec("a_palpay_2", "بالي بي 2", "wallet"),
    ExtraAccountSpec("a_bop_2", "بنك فلسطين 2", "bank"),
    ExtraAccountSpec("a_cash_2", "نقدي 2", "cash"),
)

val EXTRA_ACCOUNT_IDS: Set<String> = EXTRA_ACCOUNT_SPECS.map { it.id }.toSet()

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "",
    val barcode: String = "",
    val unit: String = "حبة",
    val price: Double = 0.0,
    val cost: Double = 0.0,
    val stock: Double = 0.0,
    val lowStockAlert: Double = 5.0,
    val colorIndex: Long = 0L,
    val hasBigUnit: Boolean = false,
    val bigUnitName: String = "",
    val bigUnitFactor: Double = 1.0,
    val bigUnitPrice: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val notes: String = "",
    val openingBalance: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Supplier(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val notes: String = "",
    val openingBalance: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LineItem(
    val productId: String = "",
    val name: String = "",
    val unit: String = "حبة",
    val unitMode: String = "small", // small | big
    val factor: Double = 1.0,
    val qty: Double = 1.0,
    val price: Double = 0.0,
    val cost: Double = 0.0,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "name" to name,
        "unit" to unit,
        "unitMode" to unitMode,
        "factor" to factor,
        "qty" to qty,
        "price" to price,
        "cost" to cost,
    )
}

@Keep
@IgnoreExtraProperties
data class PaymentSplit(
    val accountId: String = "",
    val accountName: String = "",
    val amount: Double = 0.0,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "accountId" to accountId,
        "accountName" to accountName,
        "amount" to amount,
    )
}

@Keep
@IgnoreExtraProperties
data class Invoice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val number: String = "",
    val kind: String = "sale", // sale | return
    val customerId: String = "",
    val customerName: String = DEFAULT_WALKIN_CUSTOMER_LABEL,
    val items: List<Map<String, Any?>> = emptyList(),
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val total: Double = 0.0,
    val paid: Double = 0.0,
    val payments: List<Map<String, Any?>> = emptyList(),
    val profit: Double = 0.0,
    val notes: String = "",
    val originalInvoiceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedItems(): List<LineItem> = items.map { map ->
        LineItem(
            productId = map["productId"] as? String ?: "",
            name = map["name"] as? String ?: "",
            unit = map["unit"] as? String ?: "",
            unitMode = map["unitMode"] as? String ?: "small",
            factor = (map["factor"] as? Number)?.toDouble() ?: 1.0,
            qty = (map["qty"] as? Number)?.toDouble() ?: 0.0,
            price = (map["price"] as? Number)?.toDouble() ?: 0.0,
            cost = (map["cost"] as? Number)?.toDouble() ?: 0.0,
        )
    }

    fun parsedPayments(): List<PaymentSplit> = payments.map { map ->
        PaymentSplit(
            accountId = map["accountId"] as? String ?: "",
            accountName = map["accountName"] as? String ?: "",
            amount = (map["amount"] as? Number)?.toDouble() ?: 0.0,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class Purchase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val number: String = "",
    val supplierId: String = "",
    val supplierName: String = "",
    val items: List<Map<String, Any?>> = emptyList(),
    val total: Double = 0.0,
    val paid: Double = 0.0,
    val payments: List<Map<String, Any?>> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedItems(): List<LineItem> = items.map { map ->
        LineItem(
            productId = map["productId"] as? String ?: "",
            name = map["name"] as? String ?: "",
            unit = map["unit"] as? String ?: "",
            unitMode = map["unitMode"] as? String ?: "small",
            factor = (map["factor"] as? Number)?.toDouble() ?: 1.0,
            qty = (map["qty"] as? Number)?.toDouble() ?: 0.0,
            price = (map["price"] as? Number)?.toDouble() ?: 0.0,
            cost = (map["cost"] as? Number)?.toDouble() ?: 0.0,
        )
    }

    fun parsedPayments(): List<PaymentSplit> = payments.map { map ->
        PaymentSplit(
            accountId = map["accountId"] as? String ?: "",
            accountName = map["accountName"] as? String ?: "",
            amount = (map["amount"] as? Number)?.toDouble() ?: 0.0,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class Voucher(
    @DocumentId val id: String = "",
    val userId: String = "",
    val number: String = "",
    val kind: String = "receipt", // receipt | payment | expense | transfer
    val partyType: String = "none", // customer | supplier | other | none
    val partyId: String = "",
    val partyName: String = "",
    val accountId: String = "",
    val toAccountId: String = "",
    val category: String = "",
    val amount: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HeldCart(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val customerId: String = "",
    val customerName: String = DEFAULT_WALKIN_CUSTOMER_LABEL,
    val discount: Double = 0.0,
    val items: List<Map<String, Any?>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedItems(): List<LineItem> = items.map { map ->
        LineItem(
            productId = map["productId"] as? String ?: "",
            name = map["name"] as? String ?: "",
            unit = map["unit"] as? String ?: "",
            unitMode = map["unitMode"] as? String ?: "small",
            factor = (map["factor"] as? Number)?.toDouble() ?: 1.0,
            qty = (map["qty"] as? Number)?.toDouble() ?: 0.0,
            price = (map["price"] as? Number)?.toDouble() ?: 0.0,
            cost = (map["cost"] as? Number)?.toDouble() ?: 0.0,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val action: String = "create", // create | delete | update
    val entityType: String = "sale", // sale | return | purchase | receipt | payment | expense | transfer | reset
    val entityId: String = "",
    val entityNumber: String = "",
    val partyName: String = "",
    val amount: Double = 0.0,
    val paid: Double = 0.0,
    val summary: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

// ---------- In-memory POS Cart & Ledger State ----------
data class CartLine(
    val key: String,
    val productId: String,
    val name: String,
    val unit: String,
    val bigUnitName: String = "",
    val hasBigUnit: Boolean = false,
    val bigUnitFactor: Double = 1.0,
    val smallUnitPrice: Double = 0.0,
    val bigUnitPrice: Double = 0.0,
    val unitMode: String = "small",
    val factor: Double = 1.0,
    val qty: Double = 1.0,
    val price: Double = 0.0,
    val cost: Double = 0.0,
) {
    val lineTotal: Double get() = round2(qty * price)
    val baseQty: Double get() = qty * factor
}

data class DaftarLedger(
    val settings: ShopSettings = ShopSettings(),
    val accounts: List<Account> = emptyList(),
    val products: List<Product> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val invoices: List<Invoice> = emptyList(),
    val purchases: List<Purchase> = emptyList(),
    val vouchers: List<Voucher> = emptyList(),
    val heldCarts: List<HeldCart> = emptyList(),
) {
    val activeAccounts: List<Account>
        get() = accounts
            .filter { !it.isExtraAccount || it.checkoutEnabled }
            .sortedByDescending { it.isDefault }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
