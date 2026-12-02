package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.BrandBrandingCache
import com.example.data.RoyalTableRepository
import com.example.model.MenuItem
import com.example.model.UiState
import com.example.ui.admin.AdminHubScreen
import com.example.ui.admin.AdminSettingsScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.LoginIntent
import com.example.ui.auth.signOut
import com.example.ui.customer.CartCheckoutScreen
import com.example.ui.customer.CustomerHomeScreen
import com.example.ui.customer.DishDetailSheet
import com.example.ui.customer.LoyaltyProfileScreen
import com.example.ui.customer.OrdersTrackingScreen
import com.example.ui.customer.QrScannerScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightPurple
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.RoyalTableTheme
import com.example.viewmodel.AdminSettingsViewModel
import com.example.viewmodel.RoyalTableViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

@Serializable data object MenuRoute
@Serializable data object QrRoute
@Serializable data object CartRoute
@Serializable data object OrdersRoute
@Serializable data object ProfileRoute
@Serializable data object AdminHubRoute
@Serializable data object AdminSettingsRoute

private data class CustomerNavItem<T : Any>(
    val route: T,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RoyalTableTheme {
                RoyalTableAppRoot()
            }
        }
    }
}

@Composable
fun RoyalTableAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingLoginIntent by remember { mutableStateOf(LoginIntent.GENERAL) }
    var verifiedAdminUid by remember { mutableStateOf<String?>(null) }
    var authDeniedMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            currentUser = user
            if (user == null) {
                verifiedAdminUid = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val activeUser = currentUser
    if (activeUser == null) {
        AuthScreen(
            externalErrorMessage = authDeniedMessage,
            onAuthSuccess = { intent ->
                authDeniedMessage = null
                pendingLoginIntent = intent
                currentUser = Firebase.auth.currentUser
            }
        )
    } else if (pendingLoginIntent == LoginIntent.ADMIN) {
        val isFastBootstrapAdmin = activeUser.isEmailVerified &&
            RoyalTableRepository.isBootstrapAdminEmail(activeUser.email)

        if (!isFastBootstrapAdmin && verifiedAdminUid != activeUser.uid) {
            LaunchedEffect(activeUser.uid) {
                val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
                val repo = RoyalTableRepository(
                    db = FirebaseFirestore.getInstance(databaseId),
                    auth = Firebase.auth
                )
                val check = repo.verifyAdminLoginAccess(
                    uid = activeUser.uid,
                    displayName = activeUser.displayName.orEmpty(),
                    email = activeUser.email.orEmpty()
                )
                if (check.getOrNull() == true) {
                    authDeniedMessage = null
                    verifiedAdminUid = activeUser.uid
                } else {
                    val deniedEmail = activeUser.email.orEmpty().ifBlank { "This account" }
                    authDeniedMessage = "Admin access denied: \"$deniedEmail\" is not an authorized administrator account."
                    pendingLoginIntent = LoginIntent.GENERAL
                    signOut(credentialManager = credentialManager, scope = scope) {
                        currentUser = null
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = RoyalPurple)
                    Text(
                        text = "Verifying administrator access...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            key(activeUser.uid) {
                AuthenticatedRoyalTableShell(user = activeUser, startInAdminHub = true)
            }
        }
    } else {
        key(activeUser.uid) {
            AuthenticatedRoyalTableShell(user = activeUser, startInAdminHub = false)
        }
    }
}

@Composable
private fun AuthenticatedRoyalTableShell(
    user: FirebaseUser,
    startInAdminHub: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: RoyalTableViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    ?: error("Application key missing")
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = RoyalTableRepository(db = db, auth = Firebase.auth)
                RoyalTableViewModel(
                    repository = repo,
                    currentUserId = user.uid,
                    userDisplayName = user.displayName.orEmpty(),
                    userEmail = user.email.orEmpty(),
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    val adminSettingsViewModel: AdminSettingsViewModel = viewModel(
        key = "${user.uid}_admin_settings",
        factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    ?: error("Application key missing")
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = RoyalTableRepository(db = db, auth = Firebase.auth)
                AdminSettingsViewModel(
                    repository = repo,
                    currentUserId = user.uid,
                    userEmail = user.email.orEmpty(),
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val effectiveRole by viewModel.effectiveRole.collectAsStateWithLifecycle()
    val selectedBranchId by viewModel.selectedBranchId.collectAsStateWithLifecycle()
    val activeTableSession by viewModel.activeTableSession.collectAsStateWithLifecycle()
    val appliedPromoCode by viewModel.appliedPromoCode.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val branches by viewModel.branches.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val menuState by viewModel.menuItems.collectAsStateWithLifecycle()
    val tables by viewModel.tables.collectAsStateWithLifecycle()
    val promotions by viewModel.promotions.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val systemSettings by viewModel.systemSettings.collectAsStateWithLifecycle()

    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val loyaltyTransactions by viewModel.loyaltyTransactions.collectAsStateWithLifecycle()
    val customerOrdersState by viewModel.customerOrders.collectAsStateWithLifecycle()

    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val allCustomers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val inventoryItems by viewModel.inventoryItems.collectAsStateWithLifecycle()
    val financialConfigs by viewModel.financialConfigs.collectAsStateWithLifecycle()
    val paymentRecords by viewModel.paymentRecords.collectAsStateWithLifecycle()
    val staffAccounts by viewModel.staffAccounts.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isAdminRoute = currentDestination?.hasRoute(AdminHubRoute::class) == true ||
        currentDestination?.hasRoute(AdminSettingsRoute::class) == true

    var selectedDish by remember { mutableStateOf<MenuItem?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(systemSettings) {
        BrandBrandingCache.save(
            context = context,
            appName = systemSettings.restaurantName,
            logoKey = systemSettings.logoKey,
            logoUrl = systemSettings.logoUrl
        )
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    val cartBadgeCount = remember(cartItems) { cartItems.sumOf { it.quantity }.toInt() }
    val canAccessAdmin = viewModel.isBootstrapAdmin || effectiveRole.isStaffRole

    val navItems = remember {
        listOf(
            CustomerNavItem(MenuRoute, "Menu", Icons.Rounded.RestaurantMenu, "nav_menu"),
            CustomerNavItem(QrRoute, "QR Dine", Icons.Rounded.QrCodeScanner, "nav_qr"),
            CustomerNavItem(CartRoute, "Cart", Icons.Rounded.ShoppingBag, "nav_cart"),
            CustomerNavItem(OrdersRoute, "Orders", Icons.Rounded.ReceiptLong, "nav_orders"),
            CustomerNavItem(ProfileRoute, "Profile", Icons.Rounded.Person, "nav_profile")
        )
    }

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val allDishesList = (menuState as? UiState.Success)?.data.orEmpty()
    val favoriteDishes = remember(allDishesList, userProfile) {
        val favIds = userProfile?.favoriteItemIds.orEmpty()
        allDishesList.filter { favIds.contains(it.id) }
    }
    val customerOrdersList = (customerOrdersState as? UiState.Success)?.data.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useSideRail = maxWidth >= 720.dp && !isAdminRoute

        Scaffold(
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = DeepPurple,
                        contentColor = Color.White,
                        actionColor = GoldAccent
                    )
                }
            },
            contentWindowInsets = if (isAdminRoute) {
                WindowInsets(0, 0, 0, 0)
            } else {
                ScaffoldDefaults.contentWindowInsets
            },
            bottomBar = {
                if (!isAdminRoute && !useSideRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    if (item.route == CartRoute && cartBadgeCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = GoldAccent, contentColor = DeepPurple) {
                                                    Text(cartBadgeCount.coerceAtMost(99).toString())
                                                }
                                            }
                                        ) {
                                            Icon(item.icon, contentDescription = item.label)
                                        }
                                    } else {
                                        Icon(item.icon, contentDescription = item.label)
                                    }
                                },
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DeepPurple,
                                    selectedTextColor = RoyalPurple,
                                    indicatorColor = LightPurple
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useSideRail) {
                    NavigationRail(
                        containerColor = LightPurple.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    if (item.route == CartRoute && cartBadgeCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = GoldAccent, contentColor = DeepPurple) {
                                                    Text(cartBadgeCount.coerceAtMost(99).toString())
                                                }
                                            }
                                        ) {
                                            Icon(item.icon, contentDescription = item.label)
                                        }
                                    } else {
                                        Icon(item.icon, contentDescription = item.label)
                                    }
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = DeepPurple,
                                    selectedTextColor = RoyalPurple,
                                    indicatorColor = ChampagneGold
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = if (startInAdminHub) AdminHubRoute else MenuRoute,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable<MenuRoute> {
                            CustomerHomeScreen(
                                branches = branches,
                                selectedBranchId = selectedBranchId,
                                categories = categories,
                                menuState = menuState,
                                favoriteIds = userProfile?.favoriteItemIds.orEmpty(),
                                cartCount = cartBadgeCount,
                                activeTableSession = activeTableSession,
                                effectiveRole = effectiveRole,
                                canAccessAdmin = canAccessAdmin,
                                brandName = systemSettings.restaurantName.ifBlank { "E's Place Savory Meals" },
                                logoKey = systemSettings.logoKey,
                                logoUrl = systemSettings.logoUrl,
                                onSelectBranch = { viewModel.selectBranch(it) },
                                onOpenDish = { selectedDish = it },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onOpenCart = { navigateTopLevel(CartRoute) },
                                onOpenQrScanner = { navigateTopLevel(QrRoute) },
                                onClearTableSession = { viewModel.clearTableSession() },
                                onOpenAdminPortal = { navController.navigate(AdminHubRoute) },
                                onAdminLoginClick = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                },
                                onGeneralLoginClick = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }

                        composable<QrRoute> {
                            QrScannerScreen(
                                tables = tables,
                                activeTableSession = activeTableSession,
                                customerOrders = customerOrdersList,
                                onProcessQrCode = { viewModel.handleQrScan(it) },
                                onRequestTableBill = { viewModel.requestTableBill(it) },
                                onOpenMenuForTable = { navigateTopLevel(MenuRoute) },
                                onTrackOrderRef = { navigateTopLevel(OrdersRoute) }
                            )
                        }

                        composable<CartRoute> {
                            CartCheckoutScreen(
                                cartItems = cartItems,
                                userProfile = userProfile,
                                userDisplayName = user.displayName.orEmpty(),
                                userEmail = user.email.orEmpty(),
                                promotions = promotions,
                                appliedPromoCode = appliedPromoCode,
                                activeTableSession = activeTableSession,
                                gateways = financialConfigs,
                                isBusy = isBusy,
                                calculateTotals = { orderType, promo, redeem ->
                                    viewModel.calculateCheckoutTotals(cartItems, orderType, promo, redeem)
                                },
                                onUpdateQty = { id, qty -> viewModel.updateCartItemQty(id, qty) },
                                onRemoveItem = { id -> viewModel.removeCartItem(id) },
                                onApplyPromo = { viewModel.applyPromoCode(it) },
                                onPlaceOrder = { name, phone, email, type, table, address, notes, time, method, gateway, redeem ->
                                    viewModel.placeOrder(
                                        customerName = name,
                                        customerPhone = phone,
                                        customerEmail = email,
                                        orderType = type,
                                        tableNumber = table,
                                        deliveryAddress = address,
                                        deliveryInstructions = notes,
                                        preferredTime = time,
                                        paymentMethod = method,
                                        paymentGateway = gateway,
                                        redeemLoyaltyPoints = redeem,
                                        onOrderPlaced = { navigateTopLevel(OrdersRoute) }
                                    )
                                },
                                onBrowseMenu = { navigateTopLevel(MenuRoute) }
                            )
                        }

                        composable<OrdersRoute> {
                            OrdersTrackingScreen(
                                ordersState = customerOrdersState,
                                supportPhone = systemSettings.contactPhone,
                                supportEmail = systemSettings.contactEmail,
                                onReorder = { order ->
                                    viewModel.reorderFromPrevious(order)
                                    navigateTopLevel(CartRoute)
                                },
                                onRequestTableBill = { viewModel.requestTableBill(it) }
                            )
                        }

                        composable<ProfileRoute> {
                            LoyaltyProfileScreen(
                                userProfile = userProfile,
                                userDisplayName = user.displayName.orEmpty(),
                                userEmail = user.email.orEmpty(),
                                effectiveRole = effectiveRole,
                                isBootstrapAdmin = viewModel.isBootstrapAdmin,
                                loyaltyTransactions = loyaltyTransactions,
                                notifications = notifications,
                                favoriteDishes = favoriteDishes,
                                onUpdateProfile = { name, phone, addr -> viewModel.updateProfile(name, phone, addr) },
                                onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                                onOpenDish = { selectedDish = it },
                                onSwitchRolePreview = { role -> viewModel.setRolePreview(role) },
                                onOpenAdminPortal = { navController.navigate(AdminHubRoute) },
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }

                        composable<AdminHubRoute> {
                            AdminHubScreen(
                                effectiveRole = effectiveRole,
                                isBootstrapAdmin = viewModel.isBootstrapAdmin,
                                orders = allOrders,
                                customers = allCustomers,
                                menuItems = allDishesList,
                                categories = categories,
                                branches = branches,
                                tables = tables,
                                inventory = inventoryItems,
                                promotions = promotions,
                                financialConfigs = financialConfigs,
                                paymentRecords = paymentRecords,
                                staffAccounts = staffAccounts,
                                reviews = reviews,
                                auditLogs = auditLogs,
                                systemSettings = systemSettings,
                                adminSettingsViewModel = adminSettingsViewModel,
                                onSwitchRolePreview = { role -> viewModel.setRolePreview(role) },
                                onUpdateOrderStatus = { order, status, driver, reason ->
                                    viewModel.updateOrderStatus(order, status, driver, reason)
                                },
                                onRefundOrder = { order, reason -> viewModel.refundOrder(order, reason) },
                                onSaveMenuItem = { viewModel.saveMenuItem(it) },
                                onSaveCategory = { viewModel.saveCategory(it) },
                                onSaveTable = { viewModel.saveTable(it) },
                                onSaveInventory = { viewModel.saveInventoryItem(it) },
                                onSavePromotion = { viewModel.savePromotion(it) },
                                onSaveFinancialConfig = { viewModel.saveFinancialConfig(it) },
                                onSaveBranch = { viewModel.saveBranch(it) },
                                onSaveStaff = { viewModel.saveStaffAccount(it) },
                                onCreateUserAccount = { name, email, phone, role, branchId, branchName ->
                                    viewModel.createUserAccount(name, email, phone, role, branchId, branchName)
                                },
                                onUpdateUserRole = { targetUser, newRole, active ->
                                    viewModel.updateUserRole(targetUser, newRole, active)
                                },
                                onUpdateSettings = { viewModel.updateSystemSettings(it) },
                                onReplyToReview = { id, reply, moderated ->
                                    viewModel.replyToReview(id, reply, moderated)
                                },
                                onOpenBrandSettings = { navController.navigate(AdminSettingsRoute) },
                                onExitAdmin = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(MenuRoute) {
                                            popUpTo(AdminHubRoute) { inclusive = true }
                                        }
                                    }
                                },
                                modifier = Modifier.navigationBarsPadding()
                            )
                        }

                        composable<AdminSettingsRoute> {
                            AdminSettingsScreen(
                                viewModel = adminSettingsViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                showTopBar = true
                            )
                        }
                    }
                }
            }
        }

        val activeDish = selectedDish
        if (activeDish != null) {
            DishDetailSheet(
                dish = activeDish,
                reviews = reviews.filter { it.menuItemId == activeDish.id },
                onDismiss = { selectedDish = null },
                onAddToCart = { qty, unitPrice, portion, protein, extras, notes ->
                    viewModel.addToCart(
                        dish = activeDish,
                        quantity = qty,
                        unitPriceKobo = unitPrice,
                        portionSize = portion,
                        selectedProtein = protein,
                        selectedExtras = extras,
                        specialNotes = notes
                    )
                },
                onSubmitReview = { rating, comment ->
                    viewModel.submitReview(activeDish.id, activeDish.name, rating, comment)
                }
            )
        }
    }
}
