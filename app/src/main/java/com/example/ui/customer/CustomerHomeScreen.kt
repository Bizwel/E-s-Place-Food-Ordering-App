package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Branch
import com.example.model.FoodCategory
import com.example.model.MenuItem
import com.example.model.UiState
import com.example.model.UserRole
import com.example.model.formatCurrency
import com.example.ui.components.BrandLogo
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FoodImage
import com.example.ui.components.StatusPill
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.example.ui.theme.BrandWhite
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightPurple
import com.example.ui.theme.MenuCardBorder
import com.example.ui.theme.MenuListBackground
import com.example.ui.theme.MonoNumericStyle
import com.example.ui.theme.PriceBadgeBackground
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.PurplePatchSoft
import com.example.ui.theme.PurplePatchVivid
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftPink
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.ActiveTableSession

@Composable
fun CustomerHomeScreen(
    branches: List<Branch>,
    selectedBranchId: String,
    categories: List<FoodCategory>,
    menuState: UiState<List<MenuItem>>,
    favoriteIds: List<String>,
    cartCount: Int,
    activeTableSession: ActiveTableSession?,
    effectiveRole: UserRole,
    canAccessAdmin: Boolean,
    brandName: String = "E's Place Savory Meals",
    logoKey: String = "emblem",
    logoUrl: String = "",
    onSelectBranch: (String) -> Unit,
    onOpenDish: (MenuItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenCart: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onClearTableSession: () -> Unit,
    onOpenAdminPortal: () -> Unit,
    onAdminLoginClick: () -> Unit = onOpenAdminPortal,
    onGeneralLoginClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf("ALL") }
    var branchDropdownOpen by remember { mutableStateOf(false) }

    val selectedBranch = branches.firstOrNull { it.id == selectedBranchId } ?: branches.firstOrNull()
    val activeCategories = remember(categories) { categories.filter { it.active } }
    val resolvedBrandName = brandName.ifBlank { "E's Place Savory Meals" }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MenuListBackground)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            PurplePatchVivid.copy(alpha = 0.18f),
                            PurplePatchSoft.copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.22f),
                        radius = size.minDimension * 0.62f
                    ),
                    radius = size.minDimension * 0.62f,
                    center = Offset(size.width * 0.92f, size.height * 0.22f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            PurplePatchSoft.copy(alpha = 0.78f),
                            LightPurple.copy(alpha = 0.42f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.08f, size.height * 0.52f),
                        radius = size.minDimension * 0.66f
                    ),
                    radius = size.minDimension * 0.66f,
                    center = Offset(size.width * 0.08f, size.height * 0.52f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RoyalPurple.copy(alpha = 0.13f),
                            PurplePatchVivid.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.86f, size.height * 0.80f),
                        radius = size.minDimension * 0.64f
                    ),
                    radius = size.minDimension * 0.64f,
                    center = Offset(size.width * 0.86f, size.height * 0.80f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SoftPink.copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.20f, size.height * 0.92f),
                        radius = size.minDimension * 0.46f
                    ),
                    radius = size.minDimension * 0.46f,
                    center = Offset(size.width * 0.20f, size.height * 0.92f)
                )
            }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
        // Brand Header + Branch Selector + Cart / Admin Quick Access
        item {
            Surface(
                color = BrandWhite.copy(alpha = 0.96f),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            BrandLogo(
                                logoKey = logoKey,
                                logoUrl = logoUrl,
                                contentDescription = "$resolvedBrandName logo",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .testTag("storefront_brand_logo")
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = resolvedBrandName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = DeepPurple,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("storefront_brand_name")
                                )
                                Box {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable { branchDropdownOpen = true }
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = "Branch location",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = selectedBranch?.name ?: "Select Branch",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = branchDropdownOpen,
                                        onDismissRequest = { branchDropdownOpen = false }
                                    ) {
                                        branches.filter { it.active }.forEach { b ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(b.name, fontWeight = FontWeight.SemiBold)
                                                        Text("${b.city} • ${b.estimatedMinutes} min", style = MaterialTheme.typography.bodySmall)
                                                    }
                                                },
                                                onClick = {
                                                    onSelectBranch(b.id)
                                                    branchDropdownOpen = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (canAccessAdmin) LightPurple else PriceBadgeBackground,
                                border = BorderStroke(1.dp, if (canAccessAdmin) RoyalPurple.copy(alpha = 0.25f) else SubtleBorder),
                                modifier = Modifier
                                    .clickable {
                                        if (canAccessAdmin) onOpenAdminPortal() else onAdminLoginClick()
                                    }
                                    .testTag("open_admin_portal_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = if (canAccessAdmin) "Admin Portal" else "Admin Login",
                                        tint = RoyalPurple,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (canAccessAdmin) "Admin" else "Admin Login",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurple
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))

                            IconButton(
                                onClick = onOpenQrScanner,
                                modifier = Modifier.testTag("header_qr_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = "Scan Table QR",
                                    tint = RoyalPurple
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = onOpenCart,
                                    modifier = Modifier.testTag("header_cart_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShoppingBag,
                                        contentDescription = "Open Cart",
                                        tint = RoyalPurple
                                    )
                                }
                                if (cartCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = GoldAccent,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(18.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = cartCount.coerceAtMost(99).toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = DeepPurple
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search Jollof, Egusi, Suya, drinks...") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = RoyalPurple)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalPurple,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = LightPurple.copy(alpha = 0.25f),
                            unfocusedContainerColor = LightPurple.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("menu_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LightPurple.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, SubtleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onGeneralLoginClick)
                                .testTag("main_general_login_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "General Login",
                                    tint = RoyalPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "General Login",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurple
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (canAccessAdmin) RoyalPurple else PriceBadgeBackground,
                            border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    if (canAccessAdmin) onOpenAdminPortal() else onAdminLoginClick()
                                }
                                .testTag("main_admin_login_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = if (canAccessAdmin) "Admin Portal" else "Admin Login",
                                    tint = if (canAccessAdmin) GoldAccent else RoyalPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (canAccessAdmin) "Admin Portal" else "Admin Login",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (canAccessAdmin) Color.White else DeepPurple
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active QR Table Dining Banner
        if (activeTableSession != null) {
            item {
                Surface(
                    color = LightPink,
                    border = BorderStroke(1.dp, GoldAccent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Rounded.TableRestaurant,
                                contentDescription = null,
                                tint = DeepPurple
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Dine-In Session • Table ${activeTableSession.tableNumber}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepPurple
                                )
                                Text(
                                    text = "${activeTableSession.branchName} • Orders route directly to your table",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(onClick = onClearTableSession) {
                            Text("Exit Table", color = RoyalPurple)
                        }
                    }
                }
            }
        }

        // Promotional Hero Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .height(190.dp),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = "E's Place Savory Meals Feast Promo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        DeepPurple.copy(alpha = 0.92f),
                                        RoyalPurple.copy(alpha = 0.65f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ChampagneGold
                        ) {
                            Text(
                                text = "USE CODE: ROYAL15 • 15% OFF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurple,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Chef's Royal Feast",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Wood-smoked Party Jollof, Suya Lamb & Pounded Yam delivered hot in ${selectedBranch?.estimatedMinutes ?: 30} mins.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 2
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenQrScanner,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldAccent,
                                    contentColor = DeepPurple
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan Table QR", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Category Filter Pills
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == "ALL",
                        onClick = { selectedCategoryId = "ALL" },
                        label = { Text("All Dishes") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalPurple,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(activeCategories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                        label = { Text(cat.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalPurple,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        when (menuState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = RoyalPurple)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStatePanel(
                        title = "Unable to load menu",
                        message = menuState.message,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            is UiState.Success -> {
                val allDishes = menuState.data
                val filteredDishes = allDishes.filter { dish ->
                    val matchesCategory = selectedCategoryId == "ALL" || dish.categoryId == selectedCategoryId
                    val q = searchQuery.trim()
                    val matchesSearch = q.isBlank() ||
                        dish.name.contains(q, ignoreCase = true) ||
                        dish.categoryName.contains(q, ignoreCase = true) ||
                        dish.description.contains(q, ignoreCase = true)
                    matchesCategory && matchesSearch
                }

                // Today's Specials & Best Sellers carousel (shown when unfiltered)
                if (searchQuery.isBlank() && selectedCategoryId == "ALL") {
                    val specials = allDishes.filter { it.todaySpecial || it.featured }
                    if (specials.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "Today's Specials & Featured",
                                badge = "${specials.size} Picks"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(specials, key = { "spec_${it.id}" }) { dish ->
                                    FeaturedDishCard(
                                        dish = dish,
                                        isFavorite = favoriteIds.contains(dish.id),
                                        onToggleFavorite = { onToggleFavorite(dish.id) },
                                        onClick = { onOpenDish(dish) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                        }
                    }

                    val bestSellers = allDishes.filter { it.bestSeller }.take(6)
                    if (bestSellers.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "Recommended & Best Sellers",
                                badge = "Top Rated"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(bestSellers, key = { "best_${it.id}" }) { dish ->
                                    FeaturedDishCard(
                                        dish = dish,
                                        isFavorite = favoriteIds.contains(dish.id),
                                        onToggleFavorite = { onToggleFavorite(dish.id) },
                                        onClick = { onOpenDish(dish) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = if (selectedCategoryId == "ALL") "Full Culinary Menu" else {
                            activeCategories.firstOrNull { it.id == selectedCategoryId }?.name ?: "Menu"
                        },
                        badge = "${filteredDishes.size} Items"
                    )
                }

                if (filteredDishes.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No matching dishes found",
                            message = "Try clearing your search or switching food categories.",
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    item {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            val columns = when {
                                maxWidth >= 900.dp -> 3
                                maxWidth >= 580.dp -> 2
                                else -> 1
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                filteredDishes.chunked(columns).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowItems.forEach { dish ->
                                            MenuDishCard(
                                                dish = dish,
                                                isFavorite = favoriteIds.contains(dish.id),
                                                onToggleFavorite = { onToggleFavorite(dish.id) },
                                                onClick = { onOpenDish(dish) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(columns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SectionHeader(title: String, badge: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        StatusPill(
            label = badge,
            containerColor = SoftPink,
            contentColor = DeepPurple
        )
    }
}

@Composable
private fun FeaturedDishCard(
    dish: MenuItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(240.dp)
            .clickable(onClick = onClick)
            .testTag("featured_dish_${dish.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BrandWhite),
        border = BorderStroke(1.dp, MenuCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                FoodImage(
                    imageKey = dish.imageKey,
                    imageUrl = dish.imageUrl,
                    contentDescription = dish.name,
                    modifier = Modifier.fillMaxSize()
                )
                if (dish.promoPriceKobo in 1 until dish.regularPriceKobo) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GoldAccent,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "SPECIAL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurple,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Toggle favorite",
                        tint = if (isFavorite) Color(0xFFE91E63) else Color.White
                    )
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = dish.categoryName,
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalPurple
                )
                Text(
                    text = dish.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PriceBadgeBackground,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Text(
                            text = formatCurrency(dish.effectivePriceKobo),
                            style = MonoNumericStyle,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurple,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${dish.rating}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MenuDishCard(
    dish: MenuItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("menu_dish_card_${dish.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BrandWhite),
        border = BorderStroke(1.dp, MenuCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                FoodImage(
                    imageKey = dish.imageKey,
                    imageUrl = dish.imageUrl,
                    contentDescription = dish.name,
                    modifier = Modifier.fillMaxSize()
                )
                if (!dish.available || dish.stockCount <= 0L) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "SOLD OUT",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dish.categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalPurple,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite ${dish.name}",
                            tint = if (isFavorite) ErrorCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = dish.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = dish.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PriceBadgeBackground,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Text(
                                    text = formatCurrency(dish.effectivePriceKobo),
                                    style = MonoNumericStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurple,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (dish.promoPriceKobo in 1 until dish.regularPriceKobo) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = formatCurrency(dish.regularPriceKobo),
                                    style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                    color = SecondaryText
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("${dish.prepMinutes}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("${dish.rating}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (dish.available && dish.stockCount > 0L) RoyalPurple else ErrorContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Customize dish",
                                tint = if (dish.available && dish.stockCount > 0L) Color.White else ErrorCrimson,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (dish.available && dish.stockCount > 0L) "Order" else "Out",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dish.available && dish.stockCount > 0L) Color.White else ErrorCrimson,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
