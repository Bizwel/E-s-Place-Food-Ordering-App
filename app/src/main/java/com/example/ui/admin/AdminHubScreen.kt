package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AuditLog
import com.example.model.Branch
import com.example.model.FinancialConfig
import com.example.model.FoodCategory
import com.example.model.InventoryItem
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.PaymentRecord
import com.example.model.Promotion
import com.example.model.RestaurantTable
import com.example.model.Review
import com.example.model.StaffAccount
import com.example.model.SystemSettings
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.BrandLogo
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightPurple
import com.example.ui.theme.RoyalPurple
import com.example.viewmodel.AdminSettingsViewModel

enum class AdminModule(val title: String, val shortLabel: String, val icon: ImageVector) {
    OVERVIEW("Overview", "Overview", Icons.Rounded.Analytics),
    ORDERS("Orders & KDS", "Orders", Icons.Rounded.ReceiptLong),
    MENU("Menu", "Menu", Icons.Rounded.RestaurantMenu),
    QR_CODES("QR Codes", "QR", Icons.Rounded.QrCode2),
    FINANCE("Finance", "Finance", Icons.Rounded.AccountBalance),
    STOCK_PROMOS("Stock & Promos", "Stock", Icons.Rounded.Inventory2),
    BRANCHES_RBAC("Branches & RBAC", "RBAC", Icons.Rounded.Storefront),
    BRAND_SETTINGS("Brand & Logo", "Brand", Icons.Rounded.Palette),
    SETTINGS_AUDIT("Settings & Audit", "Settings", Icons.Rounded.Settings)
}

fun allowedModulesForRole(role: UserRole): List<AdminModule> = when (role) {
    UserRole.SUPER_ADMIN, UserRole.RESTAURANT_OWNER -> AdminModule.entries
    UserRole.BRANCH_MANAGER -> listOf(
        AdminModule.OVERVIEW,
        AdminModule.ORDERS,
        AdminModule.MENU,
        AdminModule.QR_CODES,
        AdminModule.STOCK_PROMOS
    )
    UserRole.ORDER_MANAGER -> listOf(
        AdminModule.OVERVIEW,
        AdminModule.ORDERS,
        AdminModule.MENU,
        AdminModule.STOCK_PROMOS
    )
    UserRole.CASHIER -> listOf(AdminModule.ORDERS, AdminModule.FINANCE)
    UserRole.KITCHEN_STAFF -> listOf(AdminModule.ORDERS, AdminModule.STOCK_PROMOS)
    UserRole.DELIVERY_PERSONNEL -> listOf(AdminModule.ORDERS)
    UserRole.CUSTOMER -> emptyList()
}

@Composable
fun AdminHubScreen(
    effectiveRole: UserRole,
    isBootstrapAdmin: Boolean,
    orders: List<Order>,
    customers: List<UserProfile>,
    menuItems: List<MenuItem>,
    categories: List<FoodCategory>,
    branches: List<Branch>,
    tables: List<RestaurantTable>,
    inventory: List<InventoryItem>,
    promotions: List<Promotion>,
    financialConfigs: List<FinancialConfig>,
    paymentRecords: List<PaymentRecord>,
    staffAccounts: List<StaffAccount>,
    reviews: List<Review>,
    auditLogs: List<AuditLog>,
    systemSettings: SystemSettings,
    adminSettingsViewModel: AdminSettingsViewModel,
    onSwitchRolePreview: (UserRole?) -> Unit,
    onUpdateOrderStatus: (Order, OrderStatus, String?, String?) -> Unit,
    onRefundOrder: (Order, String) -> Unit,
    onSaveMenuItem: (MenuItem) -> Unit,
    onSaveCategory: (FoodCategory) -> Unit,
    onSaveTable: (RestaurantTable) -> Unit,
    onSaveInventory: (InventoryItem) -> Unit,
    onSavePromotion: (Promotion) -> Unit,
    onSaveFinancialConfig: (FinancialConfig) -> Unit,
    onSaveBranch: (Branch) -> Unit,
    onSaveStaff: (StaffAccount) -> Unit,
    onCreateUserAccount: (String, String, String, UserRole, String, String) -> Unit,
    onUpdateUserRole: (UserProfile, UserRole, Boolean) -> Unit,
    onUpdateSettings: (SystemSettings) -> Unit,
    onReplyToReview: (String, String, Boolean) -> Unit,
    onOpenBrandSettings: () -> Unit,
    onExitAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExitAdmin)

    val allowedModules = remember(effectiveRole) { allowedModulesForRole(effectiveRole) }
    var selectedModule by remember(effectiveRole) {
        mutableStateOf(allowedModules.firstOrNull() ?: AdminModule.ORDERS)
    }
    var roleMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(allowedModules) {
        if (allowedModules.isNotEmpty() && selectedModule !in allowedModules) {
            selectedModule = allowedModules.first()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Operations Top Command Bar
        Surface(
            color = DeepPurple,
            contentColor = Color.White,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val resolvedBrandName = systemSettings.restaurantName.ifBlank { "E's Place Savory Meals" }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(
                        onClick = onExitAdmin,
                        modifier = Modifier.testTag("admin_back_to_storefront")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Customer Storefront",
                            tint = Color.White
                        )
                    }
                    BrandLogo(
                        logoKey = systemSettings.logoKey,
                        logoUrl = systemSettings.logoUrl,
                        contentDescription = "$resolvedBrandName logo",
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "$resolvedBrandName Ops",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("admin_ops_brand_title")
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(
                                label = effectiveRole.label,
                                containerColor = GoldAccent,
                                contentColor = DeepPurple
                            )
                        }
                    }
                }

                if (isBootstrapAdmin) {
                    Box {
                        OutlinedButton(
                            onClick = { roleMenuExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SupervisorAccount,
                                contentDescription = "Switch active RBAC role preview",
                                tint = ChampagneGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Role", color = ChampagneGold, style = MaterialTheme.typography.labelMedium)
                        }
                        DropdownMenu(
                            expanded = roleMenuExpanded,
                            onDismissRequest = { roleMenuExpanded = false }
                        ) {
                            UserRole.entries.filter { it != UserRole.CUSTOMER }.forEach { role ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = role.label,
                                            fontWeight = if (effectiveRole == role) FontWeight.Bold else FontWeight.Normal,
                                            color = if (effectiveRole == role) RoyalPurple else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        onSwitchRolePreview(if (role == UserRole.SUPER_ADMIN) null else role)
                                        roleMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (allowedModules.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePanel(
                    title = "Customer View Active",
                    message = "Administrative modules are restricted to authorized restaurant staff and administrators."
                )
            }
            return@Column
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val useRail = maxWidth >= 720.dp
            if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = LightPurple.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        allowedModules.forEach { mod ->
                            NavigationRailItem(
                                selected = selectedModule == mod,
                                onClick = { selectedModule = mod },
                                icon = { Icon(mod.icon, contentDescription = mod.title) },
                                label = { Text(mod.shortLabel, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = DeepPurple,
                                    selectedTextColor = DeepPurple,
                                    indicatorColor = ChampagneGold
                                )
                            )
                        }
                    }
                    AdminModuleContent(
                        module = selectedModule,
                        orders = orders,
                        customers = customers,
                        menuItems = menuItems,
                        categories = categories,
                        branches = branches,
                        tables = tables,
                        inventory = inventory,
                        promotions = promotions,
                        financialConfigs = financialConfigs,
                        paymentRecords = paymentRecords,
                        staffAccounts = staffAccounts,
                        reviews = reviews,
                        auditLogs = auditLogs,
                        systemSettings = systemSettings,
                        adminSettingsViewModel = adminSettingsViewModel,
                        onUpdateOrderStatus = onUpdateOrderStatus,
                        onRefundOrder = onRefundOrder,
                        onSaveMenuItem = onSaveMenuItem,
                        onSaveCategory = onSaveCategory,
                        onSaveTable = onSaveTable,
                        onSaveInventory = onSaveInventory,
                        onSavePromotion = onSavePromotion,
                        onSaveFinancialConfig = onSaveFinancialConfig,
                        onSaveBranch = onSaveBranch,
                        onSaveStaff = onSaveStaff,
                        onCreateUserAccount = onCreateUserAccount,
                        onUpdateUserRole = onUpdateUserRole,
                        onUpdateSettings = onUpdateSettings,
                        onReplyToReview = onReplyToReview,
                        onOpenBrandSettings = onOpenBrandSettings,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(allowedModules, key = { it.name }) { mod ->
                                FilterChip(
                                    selected = selectedModule == mod,
                                    onClick = { selectedModule = mod },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = mod.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(mod.title) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalPurple,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = GoldAccent
                                    ),
                                    modifier = Modifier.testTag("admin_tab_${mod.name.lowercase()}")
                                )
                            }
                        }
                    }
                    AdminModuleContent(
                        module = selectedModule,
                        orders = orders,
                        customers = customers,
                        menuItems = menuItems,
                        categories = categories,
                        branches = branches,
                        tables = tables,
                        inventory = inventory,
                        promotions = promotions,
                        financialConfigs = financialConfigs,
                        paymentRecords = paymentRecords,
                        staffAccounts = staffAccounts,
                        reviews = reviews,
                        auditLogs = auditLogs,
                        systemSettings = systemSettings,
                        adminSettingsViewModel = adminSettingsViewModel,
                        onUpdateOrderStatus = onUpdateOrderStatus,
                        onRefundOrder = onRefundOrder,
                        onSaveMenuItem = onSaveMenuItem,
                        onSaveCategory = onSaveCategory,
                        onSaveTable = onSaveTable,
                        onSaveInventory = onSaveInventory,
                        onSavePromotion = onSavePromotion,
                        onSaveFinancialConfig = onSaveFinancialConfig,
                        onSaveBranch = onSaveBranch,
                        onSaveStaff = onSaveStaff,
                        onCreateUserAccount = onCreateUserAccount,
                        onUpdateUserRole = onUpdateUserRole,
                        onUpdateSettings = onUpdateSettings,
                        onReplyToReview = onReplyToReview,
                        onOpenBrandSettings = onOpenBrandSettings,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminModuleContent(
    module: AdminModule,
    orders: List<Order>,
    customers: List<UserProfile>,
    menuItems: List<MenuItem>,
    categories: List<FoodCategory>,
    branches: List<Branch>,
    tables: List<RestaurantTable>,
    inventory: List<InventoryItem>,
    promotions: List<Promotion>,
    financialConfigs: List<FinancialConfig>,
    paymentRecords: List<PaymentRecord>,
    staffAccounts: List<StaffAccount>,
    reviews: List<Review>,
    auditLogs: List<AuditLog>,
    systemSettings: SystemSettings,
    adminSettingsViewModel: AdminSettingsViewModel,
    onUpdateOrderStatus: (Order, OrderStatus, String?, String?) -> Unit,
    onRefundOrder: (Order, String) -> Unit,
    onSaveMenuItem: (MenuItem) -> Unit,
    onSaveCategory: (FoodCategory) -> Unit,
    onSaveTable: (RestaurantTable) -> Unit,
    onSaveInventory: (InventoryItem) -> Unit,
    onSavePromotion: (Promotion) -> Unit,
    onSaveFinancialConfig: (FinancialConfig) -> Unit,
    onSaveBranch: (Branch) -> Unit,
    onSaveStaff: (StaffAccount) -> Unit,
    onCreateUserAccount: (String, String, String, UserRole, String, String) -> Unit,
    onUpdateUserRole: (UserProfile, UserRole, Boolean) -> Unit,
    onUpdateSettings: (SystemSettings) -> Unit,
    onReplyToReview: (String, String, Boolean) -> Unit,
    onOpenBrandSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (module) {
        AdminModule.OVERVIEW -> AdminOverviewTab(
            orders = orders,
            customers = customers,
            menuItems = menuItems,
            branches = branches,
            modifier = modifier
        )
        AdminModule.ORDERS -> AdminOrdersTab(
            orders = orders,
            brandName = systemSettings.restaurantName.ifBlank { "E's Place Savory Meals" },
            onUpdateStatus = onUpdateOrderStatus,
            onRefundOrder = onRefundOrder,
            modifier = modifier
        )
        AdminModule.MENU -> AdminMenuCategoriesTab(
            menuItems = menuItems,
            categories = categories,
            onSaveMenuItem = onSaveMenuItem,
            onSaveCategory = onSaveCategory,
            modifier = modifier
        )
        AdminModule.QR_CODES -> AdminQrTablesTab(
            tables = tables,
            branches = branches,
            onSaveTable = onSaveTable,
            modifier = modifier
        )
        AdminModule.FINANCE -> AdminFinanceTab(
            financialConfigs = financialConfigs,
            paymentRecords = paymentRecords,
            orders = orders,
            onSaveFinancialConfig = onSaveFinancialConfig,
            onRefundOrder = onRefundOrder,
            modifier = modifier
        )
        AdminModule.STOCK_PROMOS -> AdminInventoryPromoTab(
            inventory = inventory,
            promotions = promotions,
            onSaveInventory = onSaveInventory,
            onSavePromotion = onSavePromotion,
            modifier = modifier
        )
        AdminModule.BRANCHES_RBAC -> AdminBranchesStaffTab(
            branches = branches,
            staffAccounts = staffAccounts,
            customers = customers,
            onSaveBranch = onSaveBranch,
            onSaveStaff = onSaveStaff,
            onCreateUserAccount = onCreateUserAccount,
            onUpdateUserRole = onUpdateUserRole,
            modifier = modifier
        )
        AdminModule.BRAND_SETTINGS -> AdminSettingsScreen(
            viewModel = adminSettingsViewModel,
            showTopBar = false,
            modifier = modifier
        )
        AdminModule.SETTINGS_AUDIT -> AdminReviewsAuditSettingsTab(
            settings = systemSettings,
            reviews = reviews,
            auditLogs = auditLogs,
            onUpdateSettings = onUpdateSettings,
            onReplyToReview = onReplyToReview,
            onOpenBrandSettings = onOpenBrandSettings,
            modifier = modifier
        )
    }
}
