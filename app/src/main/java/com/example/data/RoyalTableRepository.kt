package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AuditLog
import com.example.model.Branch
import com.example.model.CartItem
import com.example.model.FinancialConfig
import com.example.model.FoodCategory
import com.example.model.InventoryItem
import com.example.model.LoyaltyTier
import com.example.model.LoyaltyTransaction
import com.example.model.MenuItem
import com.example.model.NotificationItem
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.PaymentRecord
import com.example.model.PaymentStatus
import com.example.model.Promotion
import com.example.model.RestaurantTable
import com.example.model.Review
import com.example.model.StaffAccount
import com.example.model.SystemSettings
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RoyalTableRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "idowu.adewoye@gmail.com"
        val BOOTSTRAP_ADMIN_EMAILS = setOf(
            "idowu.adewoye@gmail.com",
            "idowu.adewoye1@gmail.com"
        )

        fun isBootstrapAdminEmail(email: String?): Boolean =
            !email.isNullOrBlank() && BOOTSTRAP_ADMIN_EMAILS.any { it.equals(email.trim(), ignoreCase = true) }

        fun normalizeEmailInviteKey(email: String): String =
            email.trim().lowercase(java.util.Locale.US).replace(Regex("[^a-z0-9]"), "_")
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun isBootstrapAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && isBootstrapAdminEmail(user.email)
    }

    suspend fun isAdminAccount(uid: String): Boolean {
        if (uid.isBlank()) return false
        if (isBootstrapAdmin()) return true
        val path = "admins/$uid"
        return try {
            val currentUid = requireUserId()
            if (currentUid != uid) return false
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    suspend fun verifyAdminLoginAccess(
        uid: String,
        displayName: String,
        email: String
    ): Result<Boolean> {
        if (uid.isBlank()) return Result.success(false)
        return try {
            val currentUser = auth.currentUser
            if (currentUser == null || currentUser.uid != uid) {
                return Result.success(false)
            }
            if (isBootstrapAdmin()) {
                ensureUserProfileAndSeedIfAdmin(uid, displayName, email)
                return Result.success(true)
            }
            val adminSnap = runCatching { db.collection("admins").document(uid).get().await() }.getOrNull()
            if (adminSnap?.exists() == true) {
                ensureUserProfileAndSeedIfAdmin(uid, displayName, email)
                return Result.success(true)
            }
            val userSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
            val userRole = userSnap?.getString("role").orEmpty()
            val userActive = userSnap?.getBoolean("active") == true
            val adminRoles = setOf(UserRole.SUPER_ADMIN.name, UserRole.RESTAURANT_OWNER.name)
            if (userSnap?.exists() == true && userActive && userRole in adminRoles) {
                runCatching {
                    db.collection("admins").document(uid).set(
                        mapOf(
                            "email" to email.take(120),
                            "role" to userRole,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                ensureUserProfileAndSeedIfAdmin(uid, displayName, email)
                return Result.success(true)
            }
            if (currentUser.isEmailVerified && email.isNotBlank()) {
                val inviteSnap = runCatching {
                    db.collection("role_invites").document(normalizeEmailInviteKey(email)).get().await()
                }.getOrNull()
                val inviteActive = inviteSnap?.exists() == true && inviteSnap.getBoolean("active") == true
                val inviteRole = inviteSnap?.getString("role").orEmpty()
                if (inviteActive && inviteRole in adminRoles) {
                    ensureUserProfileAndSeedIfAdmin(uid, displayName, email)
                    return Result.success(true)
                }
            }
            Result.success(false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private inline fun <reified T> Flow<List<T>>.guardSnapshots(
        path: String,
        expectedUid: String? = auth.currentUser?.uid
    ): Flow<List<T>> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    // --- USER PROFILE & BOOTSTRAP ---

    suspend fun ensureUserProfileAndSeedIfAdmin(
        uid: String,
        displayName: String,
        email: String
    ): Result<UserProfile> {
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            val profile = if (!snap.exists()) {
                val isBootAdmin = isBootstrapAdmin()
                val inviteSnap = if (!isBootAdmin && auth.currentUser?.isEmailVerified == true && email.isNotBlank()) {
                    runCatching {
                        db.collection("role_invites").document(normalizeEmailInviteKey(email)).get().await()
                    }.getOrNull()
                } else null
                val inviteActive = inviteSnap?.exists() == true && (inviteSnap.getBoolean("active") == true)
                val invitedRole = if (inviteActive) {
                    inviteSnap?.getString("role")?.takeIf { raw -> UserRole.entries.any { it.name == raw } }
                } else null
                val invitedBranch = if (inviteActive) {
                    inviteSnap?.getString("assignedBranchId").orEmpty().ifBlank { "branch_vi" }
                } else "branch_vi"
                val invitedPhone = if (inviteActive) inviteSnap?.getString("phone").orEmpty() else ""
                val invitedName = if (inviteActive) inviteSnap?.getString("displayName").orEmpty() else ""

                val role = when {
                    isBootAdmin -> UserRole.SUPER_ADMIN.name
                    invitedRole != null -> invitedRole
                    else -> UserRole.CUSTOMER.name
                }
                val resolvedName = displayName.ifBlank { invitedName.ifBlank { "Royal Guest" } }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to resolvedName,
                    "email" to email.ifBlank { "guest@royaltable.ng" }.take(120),
                    "phone" to invitedPhone.take(30),
                    "defaultAddress" to "",
                    "role" to role,
                    "assignedBranchId" to invitedBranch.take(64),
                    "active" to true,
                    "loyaltyPoints" to 150L,
                    "loyaltyTier" to LoyaltyTier.BRONZE.name,
                    "favoriteItemIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                if (!isBootAdmin && (role == UserRole.SUPER_ADMIN.name || role == UserRole.RESTAURANT_OWNER.name)) {
                    runCatching {
                        db.collection("admins").document(uid).set(
                            mapOf(
                                "email" to email.take(120),
                                "role" to role,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                if (isBootAdmin || role == UserRole.SUPER_ADMIN.name) {
                    seedDemoCatalogIfNeeded(uid, email)
                }
                docRef.get().await().toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(id = uid, userId = uid, displayName = resolvedName, email = email, role = role, loyaltyPoints = 150L)
            } else {
                if (isBootstrapAdmin()) {
                    seedDemoCatalogIfNeeded(uid, email)
                    migrateLegacyDefaultBrandNameIfNeeded()
                }
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(id = uid, userId = uid, displayName = displayName, email = email)
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun migrateLegacyDefaultBrandNameIfNeeded() {
        runCatching {
            val settingsRef = db.collection("system_settings").document("global_config")
            val snap = settingsRef.get().await()
            if (snap.exists() && snap.getString("restaurantName") == "Royal Table") {
                settingsRef.update(
                    mapOf(
                        "restaurantName" to "E's Place Savory Meals",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun seedDemoCatalogIfNeeded(actorUid: String, actorEmail: String): Result<Unit> {
        return try {
            val existingMenu = db.collection("menu_items").limit(1).get().await()
            if (!existingMenu.isEmpty) return Result.success(Unit)

            val batch = db.batch()

            DemoSeedData.branches.forEach { b ->
                batch.set(
                    db.collection("branches").document(b.id),
                    mapOf(
                        "name" to b.name,
                        "address" to b.address,
                        "city" to b.city,
                        "phone" to b.phone,
                        "operatingHours" to b.operatingHours,
                        "deliveryFeeKobo" to b.deliveryFeeKobo,
                        "minOrderKobo" to b.minOrderKobo,
                        "estimatedMinutes" to b.estimatedMinutes,
                        "active" to b.active,
                        "managerName" to b.managerName,
                        "deliveryZones" to b.deliveryZones,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            DemoSeedData.categories.forEach { c ->
                batch.set(
                    db.collection("categories").document(c.id),
                    mapOf(
                        "name" to c.name,
                        "subtitle" to c.subtitle,
                        "iconName" to c.iconName,
                        "sortOrder" to c.sortOrder,
                        "active" to c.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            DemoSeedData.menuItems.forEach { m ->
                batch.set(
                    db.collection("menu_items").document(m.id),
                    mapOf(
                        "name" to m.name,
                        "description" to m.description,
                        "categoryId" to m.categoryId,
                        "categoryName" to m.categoryName,
                        "imageKey" to m.imageKey,
                        "imageUrl" to m.imageUrl,
                        "regularPriceKobo" to m.regularPriceKobo,
                        "promoPriceKobo" to m.promoPriceKobo,
                        "portionSizes" to m.portionSizes,
                        "proteinOptions" to m.proteinOptions,
                        "extras" to m.extras,
                        "ingredients" to m.ingredients,
                        "allergens" to m.allergens,
                        "prepMinutes" to m.prepMinutes,
                        "available" to m.available,
                        "featured" to m.featured,
                        "bestSeller" to m.bestSeller,
                        "todaySpecial" to m.todaySpecial,
                        "rating" to m.rating,
                        "reviewCount" to m.reviewCount,
                        "stockCount" to m.stockCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            DemoSeedData.tables.forEach { t ->
                batch.set(
                    db.collection("tables").document(t.id),
                    mapOf(
                        "branchId" to t.branchId,
                        "branchName" to t.branchName,
                        "tableNumber" to t.tableNumber,
                        "qrCodePayload" to t.qrCodePayload,
                        "qrType" to t.qrType,
                        "capacity" to t.capacity,
                        "active" to t.active,
                        "label" to t.label,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            DemoSeedData.promotions.forEach { p ->
                batch.set(
                    db.collection("promotions").document(p.id),
                    mapOf(
                        "code" to p.code,
                        "title" to p.title,
                        "description" to p.description,
                        "discountType" to p.discountType,
                        "discountValue" to p.discountValue,
                        "minOrderKobo" to p.minOrderKobo,
                        "usageLimit" to p.usageLimit,
                        "usedCount" to p.usedCount,
                        "active" to p.active,
                        "validUntil" to p.validUntil,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            DemoSeedData.inventory.forEach { inv ->
                batch.set(
                    db.collection("inventory").document(inv.id),
                    mapOf(
                        "name" to inv.name,
                        "category" to inv.category,
                        "unit" to inv.unit,
                        "currentStock" to inv.currentStock,
                        "reorderLevel" to inv.reorderLevel,
                        "supplierName" to inv.supplierName,
                        "branchId" to inv.branchId,
                        "expiryDate" to inv.expiryDate,
                        "wastageNotes" to inv.wastageNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            DemoSeedData.financialConfigs.forEach { fc ->
                batch.set(
                    db.collection("financial_config").document(fc.id),
                    mapOf(
                        "configType" to fc.configType,
                        "providerName" to fc.providerName,
                        "accountHolderName" to fc.accountHolderName,
                        "bankName" to fc.bankName,
                        "bankCode" to fc.bankCode,
                        "accountNumberMasked" to fc.accountNumberMasked,
                        "currency" to fc.currency,
                        "accountType" to fc.accountType,
                        "defaultSettlement" to fc.defaultSettlement,
                        "verified" to fc.verified,
                        "enabled" to fc.enabled,
                        "sandboxMode" to fc.sandboxMode,
                        "publicKeyPreview" to fc.publicKeyPreview,
                        "supportedMethods" to fc.supportedMethods,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            DemoSeedData.staffAccounts.forEach { s ->
                batch.set(
                    db.collection("staff_accounts").document(s.id),
                    mapOf(
                        "name" to s.name,
                        "email" to s.email,
                        "phone" to s.phone,
                        "role" to s.role,
                        "branchId" to s.branchId,
                        "branchName" to s.branchName,
                        "permissions" to s.permissions,
                        "active" to s.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val st = DemoSeedData.defaultSettings
            batch.set(
                db.collection("system_settings").document(st.id),
                mapOf(
                    "restaurantName" to st.restaurantName,
                    "logoKey" to st.logoKey,
                    "logoUrl" to st.logoUrl,
                    "tagline" to st.tagline,
                    "contactEmail" to st.contactEmail,
                    "contactPhone" to st.contactPhone,
                    "currency" to st.currency,
                    "timezone" to st.timezone,
                    "taxRatePercent" to st.taxRatePercent,
                    "serviceChargePercent" to st.serviceChargePercent,
                    "autoAcceptOrders" to st.autoAcceptOrders,
                    "pointsPer1000Ngn" to st.pointsPer1000Ngn,
                    "koboPerPoint" to st.koboPerPoint,
                    "smsEnabled" to st.smsEnabled,
                    "emailEnabled" to st.emailEnabled,
                    "whatsappEnabled" to st.whatsappEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                db.collection("audit_logs").document("seed_init_${System.currentTimeMillis()}"),
                mapOf(
                    "actorUid" to actorUid,
                    "actorEmail" to actorEmail,
                    "actorRole" to UserRole.SUPER_ADMIN.name,
                    "action" to "INITIALIZE_PLATFORM_CATALOG",
                    "targetCollection" to "system_settings",
                    "targetId" to "global_config",
                    "summary" to "Seeded E's Place Savory Meals initial branches, menu, QR tables, gateways, and inventory.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_catalog")
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, "users/$userId")
                    }
                    throw error
                }
        )
    }

    suspend fun updateCustomerProfile(
        userId: String,
        displayName: String,
        phone: String,
        defaultAddress: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot update another user's profile." }
            db.collection("users").document(userId).update(
                mapOf(
                    "displayName" to displayName.trim().ifBlank { "Royal Guest" }.take(80),
                    "phone" to phone.trim().take(30),
                    "defaultAddress" to defaultAddress.trim().take(250),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFavoriteMenuItem(userId: String, currentFavorites: List<String>, menuItemId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val updated = if (currentFavorites.contains(menuItemId)) {
                currentFavorites - menuItemId
            } else {
                (currentFavorites + menuItemId).distinct().take(50)
            }
            db.collection("users").document(userId).update(
                mapOf(
                    "favoriteItemIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- PUBLIC CATALOG STREAMS (Authenticated Users) ---

    fun observeBranches(): Flow<List<Branch>> = flow {
        requireUserId()
        emitAll(
            db.collection("branches").snapshots()
                .map { it.toObjects(Branch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardSnapshots("branches")
        )
    }

    fun observeCategories(): Flow<List<FoodCategory>> = flow {
        requireUserId()
        emitAll(
            db.collection("categories").snapshots()
                .map { snap ->
                    snap.toObjects(FoodCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .guardSnapshots("categories")
        )
    }

    fun observeMenuItems(): Flow<List<MenuItem>> = flow {
        requireUserId()
        emitAll(
            db.collection("menu_items").snapshots()
                .map { it.toObjects(MenuItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardSnapshots("menu_items")
        )
    }

    fun observeTables(): Flow<List<RestaurantTable>> = flow {
        requireUserId()
        emitAll(
            db.collection("tables").snapshots()
                .map { it.toObjects(RestaurantTable::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardSnapshots("tables")
        )
    }

    fun observePromotions(): Flow<List<Promotion>> = flow {
        requireUserId()
        emitAll(
            db.collection("promotions").snapshots()
                .map { it.toObjects(Promotion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardSnapshots("promotions")
        )
    }

    fun observeReviews(): Flow<List<Review>> = flow {
        requireUserId()
        emitAll(
            db.collection("reviews").snapshots()
                .map { snap ->
                    snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt }
                }
                .guardSnapshots("reviews")
        )
    }

    fun observeSystemSettings(): Flow<SystemSettings?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("system_settings").document("global_config").snapshots()
                .map { it.toObject(SystemSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, "system_settings/global_config")
                    }
                    throw error
                }
        )
    }

    // --- USER-SCOPED CART, NOTIFICATIONS, LOYALTY, ORDERS ---

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("cart")
                .snapshots()
                .map { it.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardSnapshots("users/$userId/cart", uid)
        )
    }

    fun observeUserNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt }
                }
                .guardSnapshots("users/$userId/notifications", uid)
        )
    }

    fun observeLoyaltyTransactions(userId: String): Flow<List<LoyaltyTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("loyalty_transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LoyaltyTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt }
                }
                .guardSnapshots("users/$userId/loyalty_transactions", uid)
        )
    }

    fun observeCustomerOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt }
                }
                .guardSnapshots("orders", uid)
        )
    }

    // --- ADMIN / STAFF OBSERVATIONS ---

    fun observeAllOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt }
                }
                .guardSnapshots("orders", uid)
        )
    }

    fun observeInventory(): Flow<List<InventoryItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("inventory")
                .snapshots()
                .map { it.toObjects(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardSnapshots("inventory", uid)
        )
    }

    fun observeFinancialConfigs(): Flow<List<FinancialConfig>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("financial_config")
                .snapshots()
                .map { it.toObjects(FinancialConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardSnapshots("financial_config", uid)
        )
    }

    fun observePayments(): Flow<List<PaymentRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt }
                }
                .guardSnapshots("payments", uid)
        )
    }

    fun observeStaffAccounts(): Flow<List<StaffAccount>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("staff_accounts")
                .snapshots()
                .map { it.toObjects(StaffAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardSnapshots("staff_accounts", uid)
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardSnapshots("users", uid)
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("audit_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt }
                }
                .guardSnapshots("audit_logs", uid)
        )
    }

    // --- CART MUTATIONS ---

    suspend fun addToCart(item: CartItem): Result<Unit> {
        val docId = "c_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/${item.userId}/cart/$docId"
        return try {
            val uid = requireUserId()
            check(uid == item.userId)
            val payload = mapOf(
                "userId" to uid,
                "menuItemId" to item.menuItemId,
                "name" to item.name.take(120),
                "categoryId" to item.categoryId,
                "imageKey" to item.imageKey,
                "unitPriceKobo" to item.unitPriceKobo.coerceAtLeast(0L),
                "quantity" to item.quantity.coerceIn(1L, 99L),
                "portionSize" to item.portionSize.take(60),
                "selectedProtein" to item.selectedProtein.take(60),
                "selectedExtras" to item.selectedExtras.take(15),
                "specialNotes" to item.specialNotes.take(300),
                "branchId" to item.branchId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("cart").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(userId: String, cartItemId: String, newQty: Long): Result<Unit> {
        val path = "users/$userId/cart/$cartItemId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("cart").document(cartItemId)
            if (newQty <= 0L) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "quantity" to newQty.coerceIn(1L, 99L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeCartItem(userId: String, cartItemId: String): Result<Unit> {
        val path = "users/$userId/cart/$cartItemId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("cart").document(cartItemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CHECKOUT & ORDER PLACEMENT ---

    suspend fun placeOrder(
        order: Order,
        cartItemIds: List<String>,
        pointsEarned: Long,
        pointsRedeemed: Long,
        currentUserPoints: Long
    ): Result<String> {
        val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val payId = "pay_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val notifId = "ntf_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        return try {
            val uid = requireUserId()
            check(uid == order.userId)
            val batch = db.batch()

            val orderRef = db.collection("orders").document(orderId)
            batch.set(
                orderRef,
                mapOf(
                    "orderReference" to order.orderReference,
                    "userId" to uid,
                    "customerName" to order.customerName.take(100),
                    "customerPhone" to order.customerPhone.take(30),
                    "customerEmail" to order.customerEmail.take(120),
                    "branchId" to order.branchId,
                    "branchName" to order.branchName.take(100),
                    "orderType" to order.orderType,
                    "tableNumber" to order.tableNumber.take(40),
                    "deliveryAddress" to order.deliveryAddress.take(250),
                    "deliveryInstructions" to order.deliveryInstructions.take(300),
                    "preferredTime" to order.preferredTime.take(60),
                    "items" to order.items,
                    "subtotalKobo" to order.subtotalKobo,
                    "discountKobo" to order.discountKobo,
                    "deliveryFeeKobo" to order.deliveryFeeKobo,
                    "serviceChargeKobo" to order.serviceChargeKobo,
                    "taxKobo" to order.taxKobo,
                    "totalKobo" to order.totalKobo,
                    "promoCode" to order.promoCode.take(40),
                    "paymentMethod" to order.paymentMethod.take(60),
                    "paymentGateway" to order.paymentGateway.take(40),
                    "paymentStatus" to order.paymentStatus,
                    "paymentReference" to order.paymentReference.take(80),
                    "status" to order.status,
                    "assignedDriverName" to "",
                    "cancelReason" to "",
                    "billRequested" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Payment ledger entry
            val payStatus = if (order.paymentStatus == PaymentStatus.CONFIRMED.name) "VERIFIED" else "PENDING"
            batch.set(
                db.collection("payments").document(payId),
                mapOf(
                    "orderId" to orderId,
                    "orderReference" to order.orderReference,
                    "userId" to uid,
                    "gateway" to order.paymentGateway,
                    "method" to order.paymentMethod,
                    "amountKobo" to order.totalKobo,
                    "currency" to "NGN",
                    "status" to payStatus,
                    "transactionRef" to order.paymentReference.ifBlank { "TXN-${order.orderReference}" },
                    "settlementStatus" to if (payStatus == "VERIFIED") "QUEUED_T1" else "AWAITING_PAYMENT",
                    "refundReason" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Customer notification
            batch.set(
                db.collection("users").document(uid).collection("notifications").document(notifId),
                mapOf(
                    "userId" to uid,
                    "title" to "Order ${order.orderReference} Received",
                    "message" to "Your ${order.orderType.lowercase().replace('_', ' ')} order at ${order.branchName} (${order.status.replace('_', ' ')}) is being processed.",
                    "channel" to "IN_APP",
                    "readFlag" to false,
                    "orderReference" to order.orderReference,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            // Loyalty balance + transactions
            val netDelta = pointsEarned - pointsRedeemed
            val nextPoints = (currentUserPoints + netDelta).coerceAtLeast(0L)
            val nextTier = LoyaltyTier.fromPoints(nextPoints).name
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "loyaltyPoints" to nextPoints,
                    "loyaltyTier" to nextTier,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (pointsEarned > 0L) {
                val txEarnId = "ltx_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                batch.set(
                    db.collection("users").document(uid).collection("loyalty_transactions").document(txEarnId),
                    mapOf(
                        "userId" to uid,
                        "pointsDelta" to pointsEarned,
                        "reason" to "Order reward (${order.orderReference})",
                        "orderReference" to order.orderReference,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (pointsRedeemed > 0L) {
                val txRedeemId = "ltx_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                batch.set(
                    db.collection("users").document(uid).collection("loyalty_transactions").document(txRedeemId),
                    mapOf(
                        "userId" to uid,
                        "pointsDelta" to -pointsRedeemed,
                        "reason" to "Redeemed on order (${order.orderReference})",
                        "orderReference" to order.orderReference,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Clear purchased cart items
            cartItemIds.forEach { cId ->
                batch.delete(db.collection("users").document(uid).collection("cart").document(cId))
            }

            batch.commit().await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "orders/$orderId")
            Result.failure(e)
        }
    }

    suspend fun requestTableBill(orderId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "billRequested" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update("readFlag", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId/notifications/$notificationId")
            Result.failure(e)
        }
    }

    // --- REVIEWS ---

    suspend fun submitReview(review: Review): Result<Unit> {
        val revId = "rev_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        return try {
            val uid = requireUserId()
            db.collection("reviews").document(revId).set(
                mapOf(
                    "userId" to uid,
                    "authorName" to review.authorName.ifBlank { "Guest" }.take(80),
                    "menuItemId" to review.menuItemId,
                    "menuItemName" to review.menuItemName.take(120),
                    "orderId" to review.orderId,
                    "rating" to review.rating.coerceIn(1L, 5L),
                    "comment" to review.comment.take(600),
                    "adminReply" to "",
                    "moderated" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reviews/$revId")
            Result.failure(e)
        }
    }

    suspend fun replyToReview(reviewId: String, reply: String, moderated: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection("reviews").document(reviewId).update(
                mapOf(
                    "adminReply" to reply.take(600),
                    "moderated" to moderated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reviews/$reviewId")
            Result.failure(e)
        }
    }

    // --- ADMIN / STAFF OPERATIONS ---

    suspend fun updateOrderStatus(
        order: Order,
        newStatus: OrderStatus,
        driverName: String? = null,
        cancelReason: String? = null,
        paymentStatus: PaymentStatus? = null
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (driverName != null) updates["assignedDriverName"] = driverName.take(80)
            if (cancelReason != null) updates["cancelReason"] = cancelReason.take(250)
            if (paymentStatus != null) updates["paymentStatus"] = paymentStatus.name

            db.collection("orders").document(order.id).update(updates).await()

            // Push in-app notification to customer
            val notifId = "ntf_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("users").document(order.userId).collection("notifications").document(notifId).set(
                mapOf(
                    "userId" to order.userId,
                    "title" to "Order ${order.orderReference}: ${newStatus.label}",
                    "message" to "Your order status has been updated to ${newStatus.label}.",
                    "channel" to "IN_APP",
                    "readFlag" to false,
                    "orderReference" to order.orderReference,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordAuditLog(
                actorUid = uid,
                action = "ORDER_STATUS_${newStatus.name}",
                targetCollection = "orders",
                targetId = order.id,
                summary = "Updated ${order.orderReference} to ${newStatus.label}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
            Result.failure(e)
        }
    }

    suspend fun processRefund(order: Order, paymentRecord: PaymentRecord?, reason: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "status" to OrderStatus.REFUNDED.name,
                    "paymentStatus" to PaymentStatus.REFUNDED.name,
                    "cancelReason" to reason.take(250),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (paymentRecord != null && paymentRecord.id.isNotBlank()) {
                batch.update(
                    db.collection("payments").document(paymentRecord.id),
                    mapOf(
                        "status" to "REFUNDED",
                        "settlementStatus" to "REVERSED",
                        "refundReason" to reason.take(250),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            recordAuditLog(uid, "PROCESS_REFUND", "orders", order.id, "Refunded ${order.orderReference}: $reason")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
            Result.failure(e)
        }
    }

    suspend fun saveMenuItem(item: MenuItem): Result<Unit> {
        val docId = item.id.ifBlank { "dish_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        return try {
            val uid = requireUserId()
            val docRef = db.collection("menu_items").document(docId)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "name" to item.name.take(120),
                        "description" to item.description.take(600),
                        "categoryId" to item.categoryId,
                        "categoryName" to item.categoryName.take(80),
                        "imageKey" to item.imageKey.take(120),
                        "imageUrl" to item.imageUrl.take(500),
                        "regularPriceKobo" to item.regularPriceKobo.coerceAtLeast(0L),
                        "promoPriceKobo" to item.promoPriceKobo.coerceAtLeast(0L),
                        "prepMinutes" to item.prepMinutes.coerceIn(1L, 240L),
                        "available" to item.available,
                        "featured" to item.featured,
                        "bestSeller" to item.bestSeller,
                        "todaySpecial" to item.todaySpecial,
                        "stockCount" to item.stockCount.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "name" to item.name.take(120),
                        "description" to item.description.take(600),
                        "categoryId" to item.categoryId,
                        "categoryName" to item.categoryName.take(80),
                        "imageKey" to item.imageKey.ifBlank { "jollof" },
                        "imageUrl" to item.imageUrl.take(500),
                        "regularPriceKobo" to item.regularPriceKobo.coerceAtLeast(0L),
                        "promoPriceKobo" to item.promoPriceKobo.coerceAtLeast(0L),
                        "portionSizes" to item.portionSizes,
                        "proteinOptions" to item.proteinOptions,
                        "extras" to item.extras,
                        "ingredients" to item.ingredients,
                        "allergens" to item.allergens,
                        "prepMinutes" to item.prepMinutes.coerceIn(1L, 240L),
                        "available" to item.available,
                        "featured" to item.featured,
                        "bestSeller" to item.bestSeller,
                        "todaySpecial" to item.todaySpecial,
                        "rating" to 4.8,
                        "reviewCount" to 0L,
                        "stockCount" to item.stockCount.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordAuditLog(uid, "SAVE_MENU_ITEM", "menu_items", docId, "Saved menu dish: ${item.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "menu_items/$docId")
            Result.failure(e)
        }
    }

    suspend fun saveCategory(category: FoodCategory): Result<Unit> {
        val docId = category.id.ifBlank { "cat_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        return try {
            val uid = requireUserId()
            val ref = db.collection("categories").document(docId)
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "name" to category.name.take(80),
                        "subtitle" to category.subtitle.take(160),
                        "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
                        "active" to category.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "name" to category.name.take(80),
                        "subtitle" to category.subtitle.take(160),
                        "iconName" to category.iconName,
                        "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
                        "active" to category.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordAuditLog(uid, "SAVE_CATEGORY", "categories", docId, "Saved category: ${category.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "categories/$docId")
            Result.failure(e)
        }
    }

    suspend fun saveTable(table: RestaurantTable): Result<Unit> {
        val docId = table.id.ifBlank { "tbl_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        return try {
            val uid = requireUserId()
            val ref = db.collection("tables").document(docId)
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "branchId" to table.branchId,
                        "branchName" to table.branchName.take(100),
                        "tableNumber" to table.tableNumber.take(40),
                        "qrCodePayload" to table.qrCodePayload.take(160),
                        "qrType" to table.qrType,
                        "capacity" to table.capacity.coerceIn(1L, 50L),
                        "active" to table.active,
                        "label" to table.label.take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "branchId" to table.branchId,
                        "branchName" to table.branchName.take(100),
                        "tableNumber" to table.tableNumber.take(40),
                        "qrCodePayload" to table.qrCodePayload.take(160),
                        "qrType" to table.qrType,
                        "capacity" to table.capacity.coerceIn(1L, 50L),
                        "active" to table.active,
                        "label" to table.label.take(120),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordAuditLog(uid, "SAVE_QR_TABLE", "tables", docId, "Saved QR code: ${table.qrCodePayload}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tables/$docId")
            Result.failure(e)
        }
    }

    suspend fun saveBranch(branch: Branch): Result<Unit> {
        val docId = branch.id.ifBlank { "branch_${UUID.randomUUID().toString().replace("-", "").take(8)}" }
        return try {
            val uid = requireUserId()
            val ref = db.collection("branches").document(docId)
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "name" to branch.name.take(100),
                        "address" to branch.address.take(200),
                        "city" to branch.city.take(80),
                        "phone" to branch.phone.take(30),
                        "operatingHours" to branch.operatingHours.take(80),
                        "deliveryFeeKobo" to branch.deliveryFeeKobo.coerceAtLeast(0L),
                        "minOrderKobo" to branch.minOrderKobo.coerceAtLeast(0L),
                        "estimatedMinutes" to branch.estimatedMinutes.coerceIn(5L, 240L),
                        "active" to branch.active,
                        "managerName" to branch.managerName.take(80),
                        "deliveryZones" to branch.deliveryZones.take(25),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "name" to branch.name.take(100),
                        "address" to branch.address.take(200),
                        "city" to branch.city.take(80),
                        "phone" to branch.phone.take(30),
                        "operatingHours" to branch.operatingHours.take(80),
                        "deliveryFeeKobo" to branch.deliveryFeeKobo.coerceAtLeast(0L),
                        "minOrderKobo" to branch.minOrderKobo.coerceAtLeast(0L),
                        "estimatedMinutes" to branch.estimatedMinutes.coerceIn(5L, 240L),
                        "active" to branch.active,
                        "managerName" to branch.managerName.take(80),
                        "deliveryZones" to branch.deliveryZones.take(25),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordAuditLog(uid, "SAVE_BRANCH", "branches", docId, "Updated branch ${branch.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "branches/$docId")
            Result.failure(e)
        }
    }

    suspend fun saveInventoryItem(item: InventoryItem): Result<Unit> {
        val docId = item.id.ifBlank { "inv_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        return try {
            val uid = requireUserId()
            val ref = db.collection("inventory").document(docId)
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "name" to item.name.take(100),
                        "category" to item.category.take(60),
                        "unit" to item.unit.take(30),
                        "currentStock" to item.currentStock.coerceAtLeast(0.0),
                        "reorderLevel" to item.reorderLevel.coerceAtLeast(0.0),
                        "supplierName" to item.supplierName.take(100),
                        "branchId" to item.branchId,
                        "expiryDate" to item.expiryDate.take(40),
                        "wastageNotes" to item.wastageNotes.take(250),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "name" to item.name.take(100),
                        "category" to item.category.take(60),
                        "unit" to item.unit.take(30),
                        "currentStock" to item.currentStock.coerceAtLeast(0.0),
                        "reorderLevel" to item.reorderLevel.coerceAtLeast(0.0),
                        "supplierName" to item.supplierName.take(100),
                        "branchId" to item.branchId,
                        "expiryDate" to item.expiryDate.take(40),
                        "wastageNotes" to item.wastageNotes.take(250),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordAuditLog(uid, "UPDATE_INVENTORY", "inventory", docId, "Stock updated for ${item.name}: ${item.currentStock} ${item.unit}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "inventory/$docId")
            Result.failure(e)
        }
    }

    suspend fun savePromotion(promo: Promotion): Result<Unit> {
        val docId = promo.id.ifBlank { "promo_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        return try {
            val uid = requireUserId()
            val ref = db.collection("promotions").document(docId)
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "code" to promo.code.uppercase().take(40),
                        "title" to promo.title.take(120),
                        "description" to promo.description.take(300),
                        "discountType" to promo.discountType,
                        "discountValue" to promo.discountValue.coerceAtLeast(0L),
                        "minOrderKobo" to promo.minOrderKobo.coerceAtLeast(0L),
                        "usageLimit" to promo.usageLimit.coerceAtLeast(1L),
                        "active" to promo.active,
                        "validUntil" to promo.validUntil.take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "code" to promo.code.uppercase().take(40),
                        "title" to promo.title.take(120),
                        "description" to promo.description.take(300),
                        "discountType" to promo.discountType,
                        "discountValue" to promo.discountValue.coerceAtLeast(0L),
                        "minOrderKobo" to promo.minOrderKobo.coerceAtLeast(0L),
                        "usageLimit" to promo.usageLimit.coerceAtLeast(1L),
                        "usedCount" to 0L,
                        "active" to promo.active,
                        "validUntil" to promo.validUntil.take(40),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordAuditLog(uid, "SAVE_PROMOTION", "promotions", docId, "Saved promotion ${promo.code}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "promotions/$docId")
            Result.failure(e)
        }
    }

    suspend fun saveFinancialConfig(config: FinancialConfig): Result<Unit> {
        val docId = config.id.ifBlank { "fin_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        return try {
            val uid = requireUserId()
            val ref = db.collection("financial_config").document(docId)
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "configType" to config.configType,
                        "providerName" to config.providerName.take(80),
                        "accountHolderName" to config.accountHolderName.take(120),
                        "bankName" to config.bankName.take(100),
                        "bankCode" to config.bankCode.take(20),
                        "accountNumberMasked" to config.accountNumberMasked.take(30),
                        "currency" to config.currency.take(8),
                        "accountType" to config.accountType.take(40),
                        "defaultSettlement" to config.defaultSettlement,
                        "verified" to config.verified,
                        "enabled" to config.enabled,
                        "sandboxMode" to config.sandboxMode,
                        "publicKeyPreview" to config.publicKeyPreview.take(120),
                        "supportedMethods" to config.supportedMethods.take(15),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "configType" to config.configType,
                        "providerName" to config.providerName.take(80),
                        "accountHolderName" to config.accountHolderName.take(120),
                        "bankName" to config.bankName.take(100),
                        "bankCode" to config.bankCode.take(20),
                        "accountNumberMasked" to config.accountNumberMasked.take(30),
                        "currency" to config.currency.take(8),
                        "accountType" to config.accountType.take(40),
                        "defaultSettlement" to config.defaultSettlement,
                        "verified" to config.verified,
                        "enabled" to config.enabled,
                        "sandboxMode" to config.sandboxMode,
                        "publicKeyPreview" to config.publicKeyPreview.take(120),
                        "supportedMethods" to config.supportedMethods.take(15),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordAuditLog(uid, "UPDATE_FINANCIAL_CONFIG", "financial_config", docId, "Updated ${config.configType}: ${config.providerName}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "financial_config/$docId")
            Result.failure(e)
        }
    }

    suspend fun saveStaffAccount(staff: StaffAccount): Result<Unit> {
        val docId = staff.id.ifBlank { "staff_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        return try {
            val uid = requireUserId()
            val ref = db.collection("staff_accounts").document(docId)
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "name" to staff.name.take(80),
                        "email" to staff.email.take(120),
                        "phone" to staff.phone.take(30),
                        "role" to staff.role,
                        "branchId" to staff.branchId,
                        "branchName" to staff.branchName.take(100),
                        "permissions" to staff.permissions.take(30),
                        "active" to staff.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "name" to staff.name.take(80),
                        "email" to staff.email.take(120),
                        "phone" to staff.phone.take(30),
                        "role" to staff.role,
                        "branchId" to staff.branchId,
                        "branchName" to staff.branchName.take(100),
                        "permissions" to staff.permissions.take(30),
                        "active" to staff.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordAuditLog(uid, "SAVE_STAFF_ACCOUNT", "staff_accounts", docId, "Updated staff ${staff.name} (${staff.role})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "staff_accounts/$docId")
            Result.failure(e)
        }
    }

    suspend fun adminCreateUserAccount(
        name: String,
        email: String,
        phone: String,
        role: UserRole,
        branchId: String,
        branchName: String
    ): Result<Unit> {
        val cleanedName = name.trim()
        val cleanedEmail = email.trim().lowercase(java.util.Locale.US)
        val cleanedPhone = phone.trim().take(30)
        if (cleanedName.length < 2 || cleanedName.length > 80) {
            return Result.failure(IllegalArgumentException("Full name must be between 2 and 80 characters."))
        }
        if (cleanedEmail.length < 3 || cleanedEmail.length > 120 || !cleanedEmail.contains("@") || !cleanedEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }

        val inviteId = normalizeEmailInviteKey(cleanedEmail).take(80)
        val userDocId = "usr_${inviteId.take(60)}"
        val resolvedBranchId = branchId.ifBlank { "branch_vi" }.take(64)

        return try {
            val uid = requireUserId()

            // 1. Write role_invite keyed by normalized email so Google Sign-In automatically claims this role
            val inviteRef = db.collection("role_invites").document(inviteId)
            val inviteExists = inviteRef.get().await().exists()
            if (inviteExists) {
                inviteRef.update(
                    mapOf(
                        "email" to cleanedEmail,
                        "displayName" to cleanedName,
                        "phone" to cleanedPhone,
                        "role" to role.name,
                        "assignedBranchId" to resolvedBranchId,
                        "active" to true,
                        "createdByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                inviteRef.set(
                    mapOf(
                        "email" to cleanedEmail,
                        "displayName" to cleanedName,
                        "phone" to cleanedPhone,
                        "role" to role.name,
                        "assignedBranchId" to resolvedBranchId,
                        "active" to true,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 2. Write user directory profile in /users
            val userRef = db.collection("users").document(userDocId)
            val userExists = userRef.get().await().exists()
            if (userExists) {
                userRef.update(
                    mapOf(
                        "displayName" to cleanedName,
                        "email" to cleanedEmail,
                        "phone" to cleanedPhone,
                        "role" to role.name,
                        "assignedBranchId" to resolvedBranchId,
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userRef.set(
                    mapOf(
                        "userId" to userDocId,
                        "displayName" to cleanedName,
                        "email" to cleanedEmail,
                        "phone" to cleanedPhone,
                        "defaultAddress" to "",
                        "role" to role.name,
                        "assignedBranchId" to resolvedBranchId,
                        "active" to true,
                        "loyaltyPoints" to 0L,
                        "loyaltyTier" to LoyaltyTier.BRONZE.name,
                        "favoriteItemIds" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 3. Mirror to staff_accounts when role is a staff/admin role
            if (role.isStaffRole) {
                val perms = when (role) {
                    UserRole.SUPER_ADMIN -> listOf("ALL_ACCESS")
                    UserRole.RESTAURANT_OWNER -> listOf("FINANCE", "BRANCHES", "MENU", "ORDERS", "STAFF")
                    UserRole.BRANCH_MANAGER -> listOf("BRANCH_OPS", "MENU", "QR_TABLES", "INVENTORY")
                    UserRole.ORDER_MANAGER -> listOf("ORDERS", "DISPATCH")
                    UserRole.KITCHEN_STAFF -> listOf("KDS_VIEW", "KDS_PREP")
                    UserRole.CASHIER -> listOf("POS", "RECEIPTS")
                    UserRole.DELIVERY_PERSONNEL -> listOf("DELIVERY_UPDATES")
                    UserRole.CUSTOMER -> emptyList()
                }
                val staffRef = db.collection("staff_accounts").document("staff_${inviteId.take(60)}")
                val staffExists = staffRef.get().await().exists()
                if (staffExists) {
                    staffRef.update(
                        mapOf(
                            "name" to cleanedName,
                            "email" to cleanedEmail,
                            "phone" to cleanedPhone,
                            "role" to role.name,
                            "branchId" to resolvedBranchId,
                            "branchName" to branchName.ifBlank { "Victoria Island Flagship" }.take(100),
                            "permissions" to perms,
                            "active" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    staffRef.set(
                        mapOf(
                            "name" to cleanedName,
                            "email" to cleanedEmail,
                            "phone" to cleanedPhone,
                            "role" to role.name,
                            "branchId" to resolvedBranchId,
                            "branchName" to branchName.ifBlank { "Victoria Island Flagship" }.take(100),
                            "permissions" to perms,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            recordAuditLog(uid, "CREATE_USER", "users", userDocId, "Created user $cleanedName ($cleanedEmail) with role ${role.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userDocId")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserRole(targetUser: UserProfile, newRole: UserRole, active: Boolean): Result<Unit> {
        val docId = targetUser.id
        if (docId.isBlank()) return Result.failure(IllegalArgumentException("Invalid user ID."))
        return try {
            val uid = requireUserId()
            db.collection("users").document(docId).update(
                mapOf(
                    "role" to newRole.name,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (targetUser.email.contains("@")) {
                val inviteRef = db.collection("role_invites").document(normalizeEmailInviteKey(targetUser.email).take(80))
                if (inviteRef.get().await().exists()) {
                    inviteRef.update(
                        mapOf(
                            "role" to newRole.name,
                            "active" to active,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Keep /admins/{uid} synced for real Firebase Auth UIDs
            if (!docId.startsWith("usr_")) {
                val adminRef = db.collection("admins").document(docId)
                if (active && (newRole == UserRole.SUPER_ADMIN || newRole == UserRole.RESTAURANT_OWNER)) {
                    adminRef.set(
                        mapOf(
                            "email" to targetUser.email.take(120),
                            "role" to newRole.name,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (!isBootstrapAdminEmail(targetUser.email)) {
                    runCatching { adminRef.delete().await() }
                }
            }

            recordAuditLog(uid, "UPDATE_USER_ROLE", "users", docId, "Updated ${targetUser.email} role to ${newRole.name} (active=$active)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$docId")
            Result.failure(e)
        }
    }

    suspend fun updateSystemSettings(settings: SystemSettings): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanedName = settings.restaurantName.trim()
            if (cleanedName.length < 2 || cleanedName.length > 100) {
                return Result.failure(IllegalArgumentException("Restaurant name must be between 2 and 100 characters."))
            }
            val cleanedLogoUrl = settings.logoUrl.trim()
            if (cleanedLogoUrl.length > 65000) {
                return Result.failure(IllegalArgumentException("Uploaded logo is too large. Please select a smaller image."))
            }
            val ref = db.collection("system_settings").document("global_config")
            val exists = ref.get().await().exists()
            val map = mutableMapOf<String, Any>(
                "restaurantName" to cleanedName,
                "logoKey" to settings.logoKey.ifBlank { "emblem" }.take(60),
                "logoUrl" to cleanedLogoUrl,
                "tagline" to settings.tagline.take(160),
                "contactEmail" to settings.contactEmail.take(120),
                "contactPhone" to settings.contactPhone.take(30),
                "currency" to settings.currency.ifBlank { "NGN" }.take(8),
                "timezone" to settings.timezone.take(60),
                "taxRatePercent" to settings.taxRatePercent.coerceIn(0.0, 50.0),
                "serviceChargePercent" to settings.serviceChargePercent.coerceIn(0.0, 50.0),
                "autoAcceptOrders" to settings.autoAcceptOrders,
                "pointsPer1000Ngn" to settings.pointsPer1000Ngn.coerceAtLeast(0L),
                "koboPerPoint" to settings.koboPerPoint.coerceAtLeast(0L),
                "smsEnabled" to settings.smsEnabled,
                "emailEnabled" to settings.emailEnabled,
                "whatsappEnabled" to settings.whatsappEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                ref.update(map).await()
            } else {
                map["createdAt"] = FieldValue.serverTimestamp()
                ref.set(map).await()
            }
            recordAuditLog(uid, "UPDATE_SETTINGS", "system_settings", "global_config", "Updated restaurant name & brand settings ($cleanedName)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "system_settings/global_config")
            Result.failure(e)
        }
    }

    private suspend fun recordAuditLog(
        actorUid: String,
        action: String,
        targetCollection: String,
        targetId: String,
        summary: String
    ) {
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        try {
            db.collection("audit_logs").document(logId).set(
                mapOf(
                    "actorUid" to actorUid,
                    "actorEmail" to (auth.currentUser?.email ?: ""),
                    "actorRole" to UserRole.SUPER_ADMIN.name,
                    "action" to action.take(80),
                    "targetCollection" to targetCollection.take(60),
                    "targetId" to targetId.take(128),
                    "summary" to summary.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Best-effort audit write; main operation already logged if it failed
        }
    }
}
