package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DemoSeedData
import com.example.data.QrCodeUtils
import com.example.data.QrScanOutcome
import com.example.data.RoyalTableRepository
import com.example.model.AuditLog
import com.example.model.Branch
import com.example.model.CartItem
import com.example.model.FinancialConfig
import com.example.model.FoodCategory
import com.example.model.InventoryItem
import com.example.model.LoyaltyTransaction
import com.example.model.MenuItem
import com.example.model.NotificationItem
import com.example.model.Order
import com.example.model.OrderLineItem
import com.example.model.OrderStatus
import com.example.model.OrderType
import com.example.model.PaymentRecord
import com.example.model.PaymentStatus
import com.example.model.PromoDiscountType
import com.example.model.Promotion
import com.example.model.RestaurantTable
import com.example.model.Review
import com.example.model.StaffAccount
import com.example.model.SystemSettings
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

data class ActiveTableSession(
    val branchId: String,
    val branchName: String,
    val tableNumber: String,
    val qrPayload: String
)

data class CheckoutTotals(
    val subtotalKobo: Long = 0L,
    val discountKobo: Long = 0L,
    val deliveryFeeKobo: Long = 0L,
    val serviceChargeKobo: Long = 0L,
    val taxKobo: Long = 0L,
    val loyaltyDiscountKobo: Long = 0L,
    val totalKobo: Long = 0L
)

@OptIn(ExperimentalCoroutinesApi::class)
class RoyalTableViewModel(
    private val repository: RoyalTableRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    val isEmailVerified: Boolean
) : ViewModel() {

    val isBootstrapAdmin: Boolean =
        isEmailVerified && RoyalTableRepository.isBootstrapAdminEmail(userEmail)

    private val _selectedBranchId = MutableStateFlow("branch_vi")
    val selectedBranchId: StateFlow<String> = _selectedBranchId.asStateFlow()

    private val _activeTableSession = MutableStateFlow<ActiveTableSession?>(null)
    val activeTableSession: StateFlow<ActiveTableSession?> = _activeTableSession.asStateFlow()

    private val _appliedPromoCode = MutableStateFlow("")
    val appliedPromoCode: StateFlow<String> = _appliedPromoCode.asStateFlow()

    private val _activeRolePreview = MutableStateFlow<UserRole?>(null)
    val activeRolePreview: StateFlow<UserRole?> = _activeRolePreview.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfileAndSeedIfAdmin(
                uid = currentUserId,
                displayName = userDisplayName,
                email = userEmail
            )
        }
    }

    private fun <T> Flow<T>.toUiState(errorMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(UiState.Error(root.message ?: errorMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val effectiveRole: StateFlow<UserRole> = combine(userProfile, activeRolePreview) { profile, preview ->
        if (preview != null && isBootstrapAdmin) preview
        else if (isBootstrapAdmin) UserRole.SUPER_ADMIN
        else UserRole.fromRaw(profile?.role)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        if (isBootstrapAdmin) UserRole.SUPER_ADMIN else UserRole.CUSTOMER
    )

    val branches: StateFlow<List<Branch>> = repository.observeBranches()
        .map { list -> list.ifEmpty { DemoSeedData.branches } }
        .catch { emit(DemoSeedData.branches) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DemoSeedData.branches)

    val categories: StateFlow<List<FoodCategory>> = repository.observeCategories()
        .map { list -> list.ifEmpty { DemoSeedData.categories } }
        .catch { emit(DemoSeedData.categories) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DemoSeedData.categories)

    val menuItems: StateFlow<UiState<List<MenuItem>>> = repository.observeMenuItems()
        .map { list -> list.ifEmpty { DemoSeedData.menuItems } }
        .toUiState("Unable to load restaurant menu.")

    val tables: StateFlow<List<RestaurantTable>> = repository.observeTables()
        .map { list -> list.ifEmpty { DemoSeedData.tables } }
        .catch { emit(DemoSeedData.tables) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DemoSeedData.tables)

    val promotions: StateFlow<List<Promotion>> = repository.observePromotions()
        .map { list -> list.ifEmpty { DemoSeedData.promotions } }
        .catch { emit(DemoSeedData.promotions) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DemoSeedData.promotions)

    val reviews: StateFlow<List<Review>> = repository.observeReviews()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val systemSettings: StateFlow<SystemSettings> = repository.observeSystemSettings()
        .map { it ?: DemoSeedData.defaultSettings }
        .catch { emit(DemoSeedData.defaultSettings) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DemoSeedData.defaultSettings)

    val cartItems: StateFlow<List<CartItem>> = repository.observeCart(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = repository.observeUserNotifications(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val loyaltyTransactions: StateFlow<List<LoyaltyTransaction>> = repository.observeLoyaltyTransactions(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customerOrders: StateFlow<UiState<List<Order>>> = repository.observeCustomerOrders(currentUserId)
        .toUiState("Unable to load your orders.")

    private val hasFullAdminAccess: StateFlow<Boolean> = userProfile
        .map { profile ->
            isBootstrapAdmin ||
                (profile?.active == true && profile.role in setOf(UserRole.SUPER_ADMIN.name, UserRole.RESTAURANT_OWNER.name))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), isBootstrapAdmin)

    // Admin-scoped streams (attached for bootstrap admins and verified Super Admin / Owner accounts)
    val allOrders: StateFlow<List<Order>> = hasFullAdminAccess
        .flatMapLatest { isAdmin ->
            if (isAdmin) repository.observeAllOrders().catch { emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val inventoryItems: StateFlow<List<InventoryItem>> = hasFullAdminAccess
        .flatMapLatest { isAdmin ->
            if (isAdmin) repository.observeInventory().map { it.ifEmpty { DemoSeedData.inventory } }.catch { emit(DemoSeedData.inventory) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), if (isBootstrapAdmin) DemoSeedData.inventory else emptyList())

    val financialConfigs: StateFlow<List<FinancialConfig>> = hasFullAdminAccess
        .flatMapLatest { isAdmin ->
            if (isAdmin) repository.observeFinancialConfigs().map { it.ifEmpty { DemoSeedData.financialConfigs } }.catch { emit(DemoSeedData.financialConfigs) }
            else flowOf(DemoSeedData.financialConfigs.filter { it.configType == "GATEWAY" })
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            if (isBootstrapAdmin) DemoSeedData.financialConfigs else DemoSeedData.financialConfigs.filter { it.configType == "GATEWAY" }
        )

    val paymentRecords: StateFlow<List<PaymentRecord>> = hasFullAdminAccess
        .flatMapLatest { isAdmin ->
            if (isAdmin) repository.observePayments().catch { emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val staffAccounts: StateFlow<List<StaffAccount>> = hasFullAdminAccess
        .flatMapLatest { isAdmin ->
            if (isAdmin) repository.observeStaffAccounts().map { it.ifEmpty { DemoSeedData.staffAccounts } }.catch { emit(DemoSeedData.staffAccounts) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), if (isBootstrapAdmin) DemoSeedData.staffAccounts else emptyList())

    val allCustomers: StateFlow<List<UserProfile>> = hasFullAdminAccess
        .flatMapLatest { isAdmin ->
            if (isAdmin) repository.observeAllUsers().catch { emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val auditLogs: StateFlow<List<AuditLog>> = hasFullAdminAccess
        .flatMapLatest { isAdmin ->
            if (isAdmin) repository.observeAuditLogs().catch { emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun selectBranch(branchId: String) {
        _selectedBranchId.value = branchId
    }

    fun setRolePreview(role: UserRole?) {
        if (isBootstrapAdmin) {
            _activeRolePreview.value = role
            _toastMessage.value = if (role == null) {
                "Restored Super Administrator workspace"
            } else {
                "Switched workspace preview to ${role.label}"
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearTableSession() {
        _activeTableSession.value = null
    }

    fun handleQrScan(rawCode: String): QrScanOutcome {
        val outcome = QrCodeUtils.parseQrPayload(rawCode)
        when (outcome) {
            is QrScanOutcome.TableSession -> {
                val matchedTable = tables.value.firstOrNull {
                    it.branchId == outcome.branchId && it.tableNumber.equals(outcome.tableNumber, ignoreCase = true)
                }
                if (matchedTable != null && !matchedTable.active) {
                    return QrScanOutcome.Invalid("Table ${outcome.tableNumber} QR code is currently deactivated.")
                }
                val branch = branches.value.firstOrNull { it.id == outcome.branchId } ?: branches.value.firstOrNull()
                val branchId = branch?.id ?: outcome.branchId
                val branchName = branch?.name ?: "Victoria Island Flagship"
                _selectedBranchId.value = branchId
                _activeTableSession.value = ActiveTableSession(
                    branchId = branchId,
                    branchName = branchName,
                    tableNumber = outcome.tableNumber.uppercase(),
                    qrPayload = outcome.raw
                )
                _toastMessage.value = "Table ${outcome.tableNumber.uppercase()} connected at $branchName"
            }
            is QrScanOutcome.MenuShortcut -> {
                val branch = branches.value.firstOrNull { it.id == outcome.branchId }
                if (branch != null) {
                    _selectedBranchId.value = branch.id
                    _toastMessage.value = "Opened menu for ${branch.name}"
                }
            }
            is QrScanOutcome.PromoCode -> {
                val promo = promotions.value.firstOrNull { it.code.equals(outcome.code, ignoreCase = true) && it.active }
                if (promo == null) {
                    return QrScanOutcome.Invalid("Promo code ${outcome.code} is invalid or expired.")
                }
                _appliedPromoCode.value = promo.code
                _toastMessage.value = "Applied promo ${promo.code}: ${promo.title}"
            }
            is QrScanOutcome.OrderTracking -> {
                _toastMessage.value = "Tracking reference ${outcome.orderRef}"
            }
            is QrScanOutcome.Invalid -> Unit
        }
        return outcome
    }

    fun applyPromoCode(code: String) {
        val cleaned = code.trim().uppercase()
        if (cleaned.isBlank()) {
            _appliedPromoCode.value = ""
            return
        }
        val promo = promotions.value.firstOrNull { it.code.equals(cleaned, ignoreCase = true) && it.active }
        if (promo == null) {
            _toastMessage.value = "Promo code \"$cleaned\" is invalid or inactive."
        } else {
            _appliedPromoCode.value = promo.code
            _toastMessage.value = "Promo ${promo.code} applied!"
        }
    }

    fun calculateCheckoutTotals(
        items: List<CartItem>,
        orderType: OrderType,
        promoCode: String,
        redeemLoyaltyPoints: Boolean
    ): CheckoutTotals {
        val subtotal = items.sumOf { it.unitPriceKobo * it.quantity }
        if (subtotal <= 0L) return CheckoutTotals()

        val branch = branches.value.firstOrNull { it.id == _selectedBranchId.value } ?: branches.value.firstOrNull()
        val settings = systemSettings.value
        val promo = promotions.value.firstOrNull { it.code.equals(promoCode.trim(), ignoreCase = true) && it.active }

        var discount = 0L
        var deliveryFee = if (orderType == OrderType.DELIVERY) (branch?.deliveryFeeKobo ?: 150000L) else 0L

        if (promo != null && subtotal >= promo.minOrderKobo) {
            when (PromoDiscountType.fromRaw(promo.discountType)) {
                PromoDiscountType.PERCENTAGE -> discount = (subtotal * promo.discountValue) / 100L
                PromoDiscountType.FIXED_KOBO -> discount = promo.discountValue.coerceAtMost(subtotal)
                PromoDiscountType.FREE_DELIVERY -> deliveryFee = 0L
                PromoDiscountType.BOGO -> discount = promo.discountValue.coerceAtMost(subtotal / 2L)
            }
        }

        val availablePoints = userProfile.value?.loyaltyPoints ?: 0L
        val maxLoyaltyKobo = availablePoints * settings.koboPerPoint
        val loyaltyDiscount = if (redeemLoyaltyPoints && availablePoints > 0L) {
            maxLoyaltyKobo.coerceAtMost((subtotal - discount).coerceAtLeast(0L) / 2L)
        } else {
            0L
        }

        val taxableBase = (subtotal - discount - loyaltyDiscount).coerceAtLeast(0L)
        val serviceCharge = ((taxableBase * settings.serviceChargePercent) / 100.0).roundToLong()
        val tax = ((taxableBase * settings.taxRatePercent) / 100.0).roundToLong()
        val total = (taxableBase + deliveryFee + serviceCharge + tax).coerceAtLeast(0L)

        return CheckoutTotals(
            subtotalKobo = subtotal,
            discountKobo = discount,
            deliveryFeeKobo = deliveryFee,
            serviceChargeKobo = serviceCharge,
            taxKobo = tax,
            loyaltyDiscountKobo = loyaltyDiscount,
            totalKobo = total
        )
    }

    fun addToCart(
        dish: MenuItem,
        quantity: Int,
        unitPriceKobo: Long,
        portionSize: String,
        selectedProtein: String,
        selectedExtras: List<String>,
        specialNotes: String
    ) {
        if (!dish.available || dish.stockCount <= 0L) {
            _toastMessage.value = "${dish.name} is currently unavailable."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addToCart(
                CartItem(
                    userId = currentUserId,
                    menuItemId = dish.id,
                    name = dish.name,
                    categoryId = dish.categoryId,
                    imageKey = dish.imageKey,
                    unitPriceKobo = unitPriceKobo,
                    quantity = quantity.toLong(),
                    portionSize = portionSize,
                    selectedProtein = selectedProtein,
                    selectedExtras = selectedExtras,
                    specialNotes = specialNotes,
                    branchId = _selectedBranchId.value
                )
            )
            _isBusy.value = false
            _toastMessage.value = if (res.isSuccess) {
                "Added ${dish.name} to cart"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to add item"
            }
        }
    }

    fun updateCartItemQty(cartItemId: String, newQty: Long) {
        viewModelScope.launch {
            repository.updateCartQuantity(currentUserId, cartItemId, newQty)
        }
    }

    fun removeCartItem(cartItemId: String) {
        viewModelScope.launch {
            repository.removeCartItem(currentUserId, cartItemId)
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        orderType: OrderType,
        tableNumber: String,
        deliveryAddress: String,
        deliveryInstructions: String,
        preferredTime: String,
        paymentMethod: String,
        paymentGateway: String,
        redeemLoyaltyPoints: Boolean,
        onOrderPlaced: (String) -> Unit
    ) {
        val currentCart = cartItems.value
        if (currentCart.isEmpty()) {
            _toastMessage.value = "Your cart is empty."
            return
        }

        val menuLookup = (menuItems.value as? UiState.Success)?.data.orEmpty().associateBy { it.id }
        val unavailableItem = currentCart.firstOrNull { cartItem ->
            val liveDish = menuLookup[cartItem.menuItemId]
            liveDish != null && (!liveDish.available || liveDish.stockCount <= 0L)
        }
        if (unavailableItem != null) {
            _toastMessage.value = "${unavailableItem.name} is no longer available. Please remove it before checkout."
            return
        }

        val branch = branches.value.firstOrNull { it.id == _selectedBranchId.value } ?: branches.value.firstOrNull()
        val totals = calculateCheckoutTotals(currentCart, orderType, _appliedPromoCode.value, redeemLoyaltyPoints)
        val settings = systemSettings.value

        val currentPoints = userProfile.value?.loyaltyPoints ?: 0L
        val pointsRedeemed = if (redeemLoyaltyPoints && settings.koboPerPoint > 0L) {
            (totals.loyaltyDiscountKobo / settings.koboPerPoint).coerceAtMost(currentPoints)
        } else 0L
        val pointsEarned = ((totals.subtotalKobo / 100000L) * settings.pointsPer1000Ngn).coerceAtLeast(5L)

        val isInstantPaidGateway = paymentGateway != "CASH"
        val orderRef = "RT-${(100000..999999).random()}"
        val payRef = if (isInstantPaidGateway) "${paymentGateway.take(3)}-${System.currentTimeMillis().toString().takeLast(8)}" else "CASH-${orderRef}"

        val initialStatus = when {
            isInstantPaidGateway && settings.autoAcceptOrders -> OrderStatus.ORDER_ACCEPTED
            isInstantPaidGateway -> OrderStatus.PAYMENT_CONFIRMED
            else -> OrderStatus.PAYMENT_PENDING
        }

        val lineMaps = currentCart.map { item ->
            val extrasLabel = if (item.selectedExtras.isEmpty()) "" else " + ${item.selectedExtras.joinToString(", ")}"
            OrderLineItem(
                menuItemId = item.menuItemId,
                name = item.name,
                quantity = item.quantity,
                unitPriceKobo = item.unitPriceKobo,
                customizationSummary = "${item.portionSize} • ${item.selectedProtein}$extrasLabel"
            ).toMap()
        }

        val order = Order(
            orderReference = orderRef,
            userId = currentUserId,
            customerName = customerName.trim().ifBlank { userDisplayName },
            customerPhone = customerPhone.trim(),
            customerEmail = customerEmail.trim().ifBlank { userEmail },
            branchId = branch?.id ?: "branch_vi",
            branchName = branch?.name ?: "Victoria Island Flagship",
            orderType = orderType.name,
            tableNumber = if (orderType == OrderType.DINE_IN) tableNumber.trim() else "",
            deliveryAddress = if (orderType == OrderType.DELIVERY) deliveryAddress.trim() else "",
            deliveryInstructions = deliveryInstructions.trim(),
            preferredTime = preferredTime.trim().ifBlank { "ASAP" },
            items = lineMaps,
            subtotalKobo = totals.subtotalKobo,
            discountKobo = totals.discountKobo + totals.loyaltyDiscountKobo,
            deliveryFeeKobo = totals.deliveryFeeKobo,
            serviceChargeKobo = totals.serviceChargeKobo,
            taxKobo = totals.taxKobo,
            totalKobo = totals.totalKobo,
            promoCode = _appliedPromoCode.value,
            paymentMethod = paymentMethod,
            paymentGateway = paymentGateway,
            paymentStatus = if (isInstantPaidGateway) PaymentStatus.CONFIRMED.name else PaymentStatus.PENDING.name,
            paymentReference = payRef,
            status = initialStatus.name
        )

        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.placeOrder(
                order = order,
                cartItemIds = currentCart.map { it.id },
                pointsEarned = pointsEarned,
                pointsRedeemed = pointsRedeemed,
                currentUserPoints = currentPoints
            )
            _isBusy.value = false
            if (res.isSuccess) {
                _appliedPromoCode.value = ""
                _toastMessage.value = "Order $orderRef confirmed! Earned +$pointsEarned Royal Points."
                onOrderPlaced(orderRef)
            } else {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Checkout failed."
            }
        }
    }

    fun reorderFromPrevious(order: Order) {
        viewModelScope.launch {
            _isBusy.value = true
            order.parsedItems().forEach { line ->
                repository.addToCart(
                    CartItem(
                        userId = currentUserId,
                        menuItemId = line.menuItemId,
                        name = line.name,
                        unitPriceKobo = line.unitPriceKobo,
                        quantity = line.quantity,
                        portionSize = "Reorder",
                        selectedProtein = line.customizationSummary,
                        branchId = order.branchId
                    )
                )
            }
            _isBusy.value = false
            _toastMessage.value = "Added items from ${order.orderReference} to your cart!"
        }
    }

    fun requestTableBill(orderId: String) {
        viewModelScope.launch {
            val res = repository.requestTableBill(orderId)
            _toastMessage.value = if (res.isSuccess) {
                "Bill requested! A server is coming to your table."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not request bill."
            }
        }
    }

    fun toggleFavorite(menuItemId: String) {
        val currentFavs = userProfile.value?.favoriteItemIds ?: emptyList()
        viewModelScope.launch {
            repository.toggleFavoriteMenuItem(currentUserId, currentFavs, menuItemId)
        }
    }

    fun updateProfile(displayName: String, phone: String, address: String) {
        viewModelScope.launch {
            val res = repository.updateCustomerProfile(currentUserId, displayName, phone, address)
            _toastMessage.value = if (res.isSuccess) "Profile saved!" else "Failed to update profile."
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, id)
        }
    }

    fun submitReview(menuItemId: String, menuItemName: String, rating: Long, comment: String) {
        if (comment.isBlank()) return
        viewModelScope.launch {
            val res = repository.submitReview(
                Review(
                    userId = currentUserId,
                    authorName = userProfile.value?.displayName ?: userDisplayName,
                    menuItemId = menuItemId,
                    menuItemName = menuItemName,
                    rating = rating,
                    comment = comment.trim()
                )
            )
            _toastMessage.value = if (res.isSuccess) "Thank you for your review!" else "Could not submit review."
        }
    }

    // --- ADMIN / STAFF ACTIONS ---

    fun updateOrderStatus(order: Order, nextStatus: OrderStatus, driverName: String? = null, cancelReason: String? = null) {
        viewModelScope.launch {
            val res = repository.updateOrderStatus(
                order = order,
                newStatus = nextStatus,
                driverName = driverName,
                cancelReason = cancelReason,
                paymentStatus = if (nextStatus == OrderStatus.PAYMENT_CONFIRMED) PaymentStatus.CONFIRMED else null
            )
            _toastMessage.value = if (res.isSuccess) {
                "Order ${order.orderReference} → ${nextStatus.label}"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Status update failed."
            }
        }
    }

    fun refundOrder(order: Order, reason: String) {
        val payment = paymentRecords.value.firstOrNull { it.orderId == order.id || it.orderReference == order.orderReference }
        viewModelScope.launch {
            val res = repository.processRefund(order, payment, reason.ifBlank { "Customer refund approved" })
            _toastMessage.value = if (res.isSuccess) "Refund processed for ${order.orderReference}" else "Refund failed."
        }
    }

    fun saveMenuItem(item: MenuItem) {
        viewModelScope.launch {
            val res = repository.saveMenuItem(item)
            _toastMessage.value = if (res.isSuccess) "Menu item saved" else res.exceptionOrNull()?.localizedMessage ?: "Save failed"
        }
    }

    fun saveCategory(category: FoodCategory) {
        viewModelScope.launch {
            val res = repository.saveCategory(category)
            _toastMessage.value = if (res.isSuccess) "Category saved" else "Save failed"
        }
    }

    fun saveTable(table: RestaurantTable) {
        viewModelScope.launch {
            val res = repository.saveTable(table)
            _toastMessage.value = if (res.isSuccess) "QR Table saved" else "Save failed"
        }
    }

    fun saveBranch(branch: Branch) {
        viewModelScope.launch {
            val res = repository.saveBranch(branch)
            _toastMessage.value = if (res.isSuccess) "Branch saved" else "Save failed"
        }
    }

    fun saveInventoryItem(item: InventoryItem) {
        viewModelScope.launch {
            val res = repository.saveInventoryItem(item)
            _toastMessage.value = if (res.isSuccess) "Inventory updated" else "Update failed"
        }
    }

    fun savePromotion(promo: Promotion) {
        viewModelScope.launch {
            val res = repository.savePromotion(promo)
            _toastMessage.value = if (res.isSuccess) "Promotion saved" else "Save failed"
        }
    }

    fun saveFinancialConfig(config: FinancialConfig) {
        viewModelScope.launch {
            val res = repository.saveFinancialConfig(config)
            _toastMessage.value = if (res.isSuccess) "Financial config updated" else "Update failed"
        }
    }

    fun saveStaffAccount(staff: StaffAccount) {
        viewModelScope.launch {
            val res = repository.saveStaffAccount(staff)
            _toastMessage.value = if (res.isSuccess) "Staff account updated" else "Update failed"
        }
    }

    fun createUserAccount(
        name: String,
        email: String,
        phone: String,
        role: UserRole,
        branchId: String,
        branchName: String
    ) {
        viewModelScope.launch {
            val res = repository.adminCreateUserAccount(name, email, phone, role, branchId, branchName)
            _toastMessage.value = if (res.isSuccess) {
                "User $name (${role.label}) created"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not create user"
            }
        }
    }

    fun updateUserRole(user: UserProfile, newRole: UserRole, active: Boolean) {
        viewModelScope.launch {
            val res = repository.adminUpdateUserRole(user, newRole, active)
            _toastMessage.value = if (res.isSuccess) {
                "Updated ${user.displayName.ifBlank { user.email }} to ${newRole.label}"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Role update failed"
            }
        }
    }

    fun replyToReview(reviewId: String, reply: String, moderated: Boolean) {
        viewModelScope.launch {
            val res = repository.replyToReview(reviewId, reply, moderated)
            _toastMessage.value = if (res.isSuccess) "Review updated" else "Update failed"
        }
    }

    fun updateSystemSettings(settings: SystemSettings) {
        viewModelScope.launch {
            val res = repository.updateSystemSettings(settings)
            _toastMessage.value = if (res.isSuccess) "System settings saved" else "Save failed"
        }
    }
}
