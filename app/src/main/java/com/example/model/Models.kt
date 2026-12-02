package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val label: String, val isStaffRole: Boolean, val isAdminLevel: Boolean) {
    CUSTOMER("Customer", false, false),
    DELIVERY_PERSONNEL("Delivery Personnel", true, false),
    CASHIER("Cashier", true, false),
    KITCHEN_STAFF("Kitchen Staff", true, false),
    ORDER_MANAGER("Order Manager", true, false),
    BRANCH_MANAGER("Branch Manager", true, true),
    RESTAURANT_OWNER("Restaurant Owner", true, true),
    SUPER_ADMIN("Super Administrator", true, true);

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class LoyaltyTier(val label: String, val minPoints: Long) {
    BRONZE("Bronze Member", 0L),
    SILVER("Silver Connoisseur", 500L),
    GOLD("Gold Patron", 2000L),
    ROYAL("Royal Circle", 5000L);

    companion object {
        fun fromPoints(points: Long): LoyaltyTier = when {
            points >= ROYAL.minPoints -> ROYAL
            points >= GOLD.minPoints -> GOLD
            points >= SILVER.minPoints -> SILVER
            else -> BRONZE
        }

        fun fromRaw(raw: String?): LoyaltyTier =
            entries.firstOrNull { it.name == raw } ?: BRONZE
    }
}

enum class OrderType(val label: String) {
    DELIVERY("Delivery"),
    PICKUP("Pickup"),
    DINE_IN("Dine-In (Table)");

    companion object {
        fun fromRaw(raw: String?): OrderType =
            entries.firstOrNull { it.name == raw } ?: DELIVERY
    }
}

enum class OrderStatus(val label: String, val stepIndex: Int, val isTerminal: Boolean) {
    ORDER_RECEIVED("Order Received", 0, false),
    PAYMENT_PENDING("Payment Pending", 1, false),
    PAYMENT_CONFIRMED("Payment Confirmed", 2, false),
    ORDER_ACCEPTED("Order Accepted", 3, false),
    PREPARING("Preparing", 4, false),
    READY_FOR_PICKUP("Ready for Pickup", 5, false),
    OUT_FOR_DELIVERY("Out for Delivery", 6, false),
    DELIVERED("Delivered", 7, false),
    COMPLETED("Completed", 8, true),
    CANCELLED("Cancelled", -1, true),
    REFUNDED("Refunded", -2, true);

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: ORDER_RECEIVED

        val progressFlow: List<OrderStatus> = listOf(
            ORDER_RECEIVED,
            PAYMENT_CONFIRMED,
            ORDER_ACCEPTED,
            PREPARING,
            READY_FOR_PICKUP,
            OUT_FOR_DELIVERY,
            DELIVERED,
            COMPLETED
        )
    }
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    FAILED("Failed"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PromoDiscountType(val label: String) {
    PERCENTAGE("% Discount"),
    FIXED_KOBO("Fixed Amount"),
    FREE_DELIVERY("Free Delivery"),
    BOGO("Buy 1 Get 1");

    companion object {
        fun fromRaw(raw: String?): PromoDiscountType =
            entries.firstOrNull { it.name == raw } ?: PERCENTAGE
    }
}

enum class QrCodeType(val label: String) {
    TABLE("Table Ordering"),
    MENU("Branch Menu"),
    PROMO("Promo Campaign"),
    TRACKING("Order Tracking");

    companion object {
        fun fromRaw(raw: String?): QrCodeType =
            entries.firstOrNull { it.name == raw } ?: TABLE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val defaultAddress: String = "",
    val role: String = UserRole.CUSTOMER.name,
    val assignedBranchId: String = "",
    val active: Boolean = true,
    val loyaltyPoints: Long = 0L,
    val loyaltyTier: String = LoyaltyTier.BRONZE.name,
    val favoriteItemIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val menuItemId: String = "",
    val name: String = "",
    val categoryId: String = "",
    val imageKey: String = "jollof",
    val unitPriceKobo: Long = 0L,
    val quantity: Long = 1L,
    val portionSize: String = "Regular",
    val selectedProtein: String = "Grilled Chicken",
    val selectedExtras: List<String> = emptyList(),
    val specialNotes: String = "",
    val branchId: String = "branch_vi",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Branch(
    @DocumentId val id: String = "",
    val name: String = "",
    val address: String = "",
    val city: String = "",
    val phone: String = "",
    val operatingHours: String = "08:00 AM - 11:00 PM",
    val deliveryFeeKobo: Long = 150000L,
    val minOrderKobo: Long = 300000L,
    val estimatedMinutes: Long = 35L,
    val active: Boolean = true,
    val managerName: String = "",
    val deliveryZones: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FoodCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val iconName: String = "restaurant",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenuItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val imageKey: String = "jollof",
    val imageUrl: String = "",
    val regularPriceKobo: Long = 0L,
    val promoPriceKobo: Long = 0L,
    val portionSizes: List<String> = listOf("Regular", "Large (+₦1,500)", "Royal Feast (+₦3,500)"),
    val proteinOptions: List<String> = listOf("Grilled Chicken", "Peppered Beef", "Assorted Meat", "Grilled Prawns (+₦2,500)"),
    val extras: List<String> = listOf("Sweet Plantain (Dodo):80000", "Coleslaw:60000", "Extra Pepper Sauce:50000", "Chilled Zobo (350ml):120000"),
    val ingredients: List<String> = emptyList(),
    val allergens: List<String> = emptyList(),
    val prepMinutes: Long = 20L,
    val available: Boolean = true,
    val featured: Boolean = false,
    val bestSeller: Boolean = false,
    val todaySpecial: Boolean = false,
    val rating: Double = 4.8,
    val reviewCount: Long = 0L,
    val stockCount: Long = 25L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectivePriceKobo: Long
        get() = if (promoPriceKobo in 1 until regularPriceKobo) promoPriceKobo else regularPriceKobo
}

@Keep
@IgnoreExtraProperties
data class RestaurantTable(
    @DocumentId val id: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val tableNumber: String = "",
    val qrCodePayload: String = "",
    val qrType: String = QrCodeType.TABLE.name,
    val capacity: Long = 4L,
    val active: Boolean = true,
    val label: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val menuItemId: String = "",
    val name: String = "",
    val quantity: Long = 1L,
    val unitPriceKobo: Long = 0L,
    val customizationSummary: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "menuItemId" to menuItemId,
        "name" to name,
        "quantity" to quantity,
        "unitPriceKobo" to unitPriceKobo,
        "customizationSummary" to customizationSummary
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderReference: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val orderType: String = OrderType.DELIVERY.name,
    val tableNumber: String = "",
    val deliveryAddress: String = "",
    val deliveryInstructions: String = "",
    val preferredTime: String = "ASAP (30-40 mins)",
    val items: List<Map<String, Any>> = emptyList(),
    val subtotalKobo: Long = 0L,
    val discountKobo: Long = 0L,
    val deliveryFeeKobo: Long = 0L,
    val serviceChargeKobo: Long = 0L,
    val taxKobo: Long = 0L,
    val totalKobo: Long = 0L,
    val promoCode: String = "",
    val paymentMethod: String = "Paystack Card",
    val paymentGateway: String = "PAYSTACK",
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val paymentReference: String = "",
    val status: String = OrderStatus.ORDER_RECEIVED.name,
    val assignedDriverName: String = "",
    val cancelReason: String = "",
    val billRequested: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedItems(): List<OrderLineItem> = items.map { map ->
        OrderLineItem(
            menuItemId = map["menuItemId"] as? String ?: "",
            name = map["name"] as? String ?: "",
            quantity = (map["quantity"] as? Number)?.toLong() ?: 1L,
            unitPriceKobo = (map["unitPriceKobo"] as? Number)?.toLong() ?: 0L,
            customizationSummary = map["customizationSummary"] as? String ?: ""
        )
    }
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "Ingredients",
    val unit: String = "kg",
    val currentStock: Double = 0.0,
    val reorderLevel: Double = 5.0,
    val supplierName: String = "",
    val branchId: String = "branch_vi",
    val expiryDate: String = "",
    val wastageNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val needsReorder: Boolean get() = currentStock <= reorderLevel
}

@Keep
@IgnoreExtraProperties
data class Promotion(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val discountType: String = PromoDiscountType.PERCENTAGE.name,
    val discountValue: Long = 10L,
    val minOrderKobo: Long = 0L,
    val usageLimit: Long = 100L,
    val usedCount: Long = 0L,
    val active: Boolean = true,
    val validUntil: String = "2026-12-31",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val menuItemId: String = "",
    val menuItemName: String = "",
    val orderId: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val adminReply: String = "",
    val moderated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinancialConfig(
    @DocumentId val id: String = "",
    val configType: String = "GATEWAY", // BANK_ACCOUNT or GATEWAY
    val providerName: String = "",
    val accountHolderName: String = "",
    val bankName: String = "",
    val bankCode: String = "",
    val accountNumberMasked: String = "",
    val currency: String = "NGN",
    val accountType: String = "Corporate Current",
    val defaultSettlement: Boolean = false,
    val verified: Boolean = false,
    val enabled: Boolean = true,
    val sandboxMode: Boolean = true,
    val publicKeyPreview: String = "",
    val supportedMethods: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val orderReference: String = "",
    val userId: String = "",
    val gateway: String = "PAYSTACK",
    val method: String = "CARD",
    val amountKobo: Long = 0L,
    val currency: String = "NGN",
    val status: String = "VERIFIED",
    val transactionRef: String = "",
    val settlementStatus: String = "PENDING_SETTLEMENT",
    val refundReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffAccount(
    @DocumentId val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.KITCHEN_STAFF.name,
    val branchId: String = "branch_vi",
    val branchName: String = "Victoria Island Flagship",
    val permissions: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemSettings(
    @DocumentId val id: String = "",
    val restaurantName: String = "E's Place Savory Meals",
    val logoKey: String = "emblem",
    val logoUrl: String = "",
    val tagline: String = "Authentic Nigerian & Continental Fine Dining",
    val contactEmail: String = "concierge@royaltable.ng",
    val contactPhone: String = "+234 800 769 2582",
    val currency: String = "NGN",
    val timezone: String = "Africa/Lagos (WAT)",
    val taxRatePercent: Double = 7.5,
    val serviceChargePercent: Double = 5.0,
    val autoAcceptOrders: Boolean = false,
    val pointsPer1000Ngn: Long = 10L,
    val koboPerPoint: Long = 1000L,
    val smsEnabled: Boolean = true,
    val emailEnabled: Boolean = true,
    val whatsappEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val channel: String = "IN_APP",
    val readFlag: Boolean = false,
    val orderReference: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoyaltyTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pointsDelta: Long = 0L,
    val reason: String = "",
    val orderReference: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun formatCurrency(amountKobo: Long, currency: String = "NGN"): String {
    val major = amountKobo / 100.0
    val symbol = when (currency.uppercase(Locale.US)) {
        "NGN" -> "₦"
        "USD" -> "$"
        "GBP" -> "£"
        "EUR" -> "€"
        else -> "$currency "
    }
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = if (amountKobo % 100L == 0L) 0 else 2
        minimumFractionDigits = if (amountKobo % 100L == 0L) 0 else 2
    }
    return "$symbol${formatter.format(major)}"
}
