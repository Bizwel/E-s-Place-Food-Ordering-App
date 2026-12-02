package com.example.ui.admin

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Branch
import com.example.model.FoodCategory
import com.example.model.InventoryItem
import com.example.model.MenuItem
import com.example.model.PromoDiscountType
import com.example.model.Promotion
import com.example.model.QrCodeType
import com.example.model.RestaurantTable
import com.example.model.formatCurrency
import com.example.ui.components.QrCodeBitmapView
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandWhite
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
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import androidx.compose.foundation.background

@Composable
fun AdminMenuCategoriesTab(
    menuItems: List<MenuItem>,
    categories: List<FoodCategory>,
    onSaveMenuItem: (MenuItem) -> Unit,
    onSaveCategory: (FoodCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDish by remember { mutableStateOf(false) }
    var showAddCat by remember { mutableStateOf(false) }

    var dishName by remember { mutableStateOf("") }
    var dishDesc by remember { mutableStateOf("") }
    var dishPriceNgn by remember { mutableStateOf("6500") }
    var dishStock by remember { mutableStateOf("25") }
    var dishCat by remember(categories) { mutableStateOf(categories.firstOrNull()) }

    var catName by remember { mutableStateOf("") }
    var catSub by remember { mutableStateOf("") }

    if (showAddDish) {
        AlertDialog(
            onDismissRequest = { showAddDish = false },
            title = { Text("Create New Menu Dish") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dishName, onValueChange = { dishName = it }, label = { Text("Dish Name") })
                    OutlinedTextField(value = dishDesc, onValueChange = { dishDesc = it }, label = { Text("Description") })
                    OutlinedTextField(value = dishPriceNgn, onValueChange = { dishPriceNgn = it }, label = { Text("Price (NGN)") })
                    OutlinedTextField(value = dishStock, onValueChange = { dishStock = it }, label = { Text("Initial Stock") })
                    Text("Category: ${dishCat?.name ?: "Rice Dishes"}", style = MaterialTheme.typography.labelMedium)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val priceKobo = (dishPriceNgn.toLongOrNull() ?: 5000L) * 100L
                    val stock = dishStock.toLongOrNull() ?: 25L
                    if (dishName.isNotBlank()) {
                        onSaveMenuItem(
                            MenuItem(
                                name = dishName.trim(),
                                description = dishDesc.trim().ifBlank { "Freshly prepared chef specialty." },
                                categoryId = dishCat?.id ?: "cat_rice",
                                categoryName = dishCat?.name ?: "Rice Dishes",
                                imageKey = "jollof",
                                regularPriceKobo = priceKobo,
                                available = true,
                                stockCount = stock
                            )
                        )
                    }
                    dishName = ""
                    dishDesc = ""
                    showAddDish = false
                }) { Text("Save Dish") }
            },
            dismissButton = { TextButton(onClick = { showAddDish = false }) { Text("Cancel") } }
        )
    }

    if (showAddCat) {
        AlertDialog(
            onDismissRequest = { showAddCat = false },
            title = { Text("Create Food Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = catName, onValueChange = { catName = it }, label = { Text("Category Name") })
                    OutlinedTextField(value = catSub, onValueChange = { catSub = it }, label = { Text("Subtitle") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (catName.isNotBlank()) {
                        onSaveCategory(
                            FoodCategory(
                                name = catName.trim(),
                                subtitle = catSub.trim(),
                                sortOrder = (categories.size + 1).toLong(),
                                active = true
                            )
                        )
                    }
                    catName = ""
                    catSub = ""
                    showAddCat = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddCat = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MenuListBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Menu & Categories", style = MaterialTheme.typography.headlineSmall, color = DeepPurple)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showAddCat = true }) { Text("+ Category") }
                    Button(onClick = { showAddDish = true }, colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dish")
                    }
                }
            }
        }

        items(menuItems, key = { it.id }) { dish ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BrandWhite),
                border = BorderStroke(1.dp, MenuCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dish.name, style = MaterialTheme.typography.titleSmall, color = PrimaryText)
                        Text("${dish.categoryName} • Stock: ${dish.stockCount}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp)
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
                            if (dish.bestSeller) StatusPill("Best Seller", GoldAccent, DeepPurple)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Switch(
                            checked = dish.available,
                            onCheckedChange = { onSaveMenuItem(dish.copy(available = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = RoyalPurple)
                        )
                        Text(if (dish.available) "Available" else "Hidden", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminQrTablesTab(
    tables: List<RestaurantTable>,
    branches: List<Branch>,
    onSaveTable: (RestaurantTable) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCreate by remember { mutableStateOf(false) }
    var tableNumber by remember { mutableStateOf("T10") }
    var label by remember { mutableStateOf("VIP Terrace") }
    var capacity by remember { mutableStateOf("4") }
    var selectedType by remember { mutableStateOf(QrCodeType.TABLE) }
    val defaultBranch = branches.firstOrNull()

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Generate Restaurant QR Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = tableNumber, onValueChange = { tableNumber = it.uppercase() }, label = { Text("Table / Code ID (e.g. T10)") })
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label / Location") })
                    OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("Seat Capacity") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val bId = defaultBranch?.id ?: "branch_vi"
                    val bName = defaultBranch?.name ?: "Victoria Island Flagship"
                    val payload = when (selectedType) {
                        QrCodeType.TABLE -> "ROYALTABLE:$bId:$tableNumber"
                        QrCodeType.MENU -> "RTMENU:$bId"
                        QrCodeType.PROMO -> "RTPROMO:$tableNumber"
                        QrCodeType.TRACKING -> "RTTRACK:$tableNumber"
                    }
                    onSaveTable(
                        RestaurantTable(
                            branchId = bId,
                            branchName = bName,
                            tableNumber = tableNumber,
                            qrCodePayload = payload,
                            qrType = selectedType.name,
                            capacity = capacity.toLongOrNull() ?: 4L,
                            active = true,
                            label = label
                        )
                    )
                    showCreate = false
                }) { Text("Generate QR") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Table & Campaign QR Codes", style = MaterialTheme.typography.headlineSmall, color = DeepPurple)
                    Text("Generate scannable QR codes for tables, menus, and promos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { showCreate = true }, colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New QR")
                }
            }
        }

        items(tables, key = { it.id }) { tbl ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    QrCodeBitmapView(payload = tbl.qrCodePayload, caption = tbl.tableNumber)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tbl.label.ifBlank { tbl.tableNumber }, style = MaterialTheme.typography.titleMedium)
                        Text(tbl.branchName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(QrCodeType.fromRaw(tbl.qrType).label, LightPurple, DeepPurple)
                            StatusPill(if (tbl.active) "Active" else "Disabled", if (tbl.active) SuccessContainer else ErrorContainer, if (tbl.active) SuccessGreen else ErrorCrimson)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Switch(
                                checked = tbl.active,
                                onCheckedChange = { onSaveTable(tbl.copy(active = it)) },
                                colors = SwitchDefaults.colors(checkedTrackColor = RoyalPurple)
                            )
                            OutlinedButton(onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Royal Table QR: ${tbl.label}")
                                    putExtra(Intent.EXTRA_TEXT, "Royal Table QR Code\nBranch: ${tbl.branchName}\nTable: ${tbl.tableNumber}\nCode: ${tbl.qrCodePayload}")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Table QR"))
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Print/Share")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminInventoryPromoTab(
    inventory: List<InventoryItem>,
    promotions: List<Promotion>,
    onSaveInventory: (InventoryItem) -> Unit,
    onSavePromotion: (Promotion) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddPromo by remember { mutableStateOf(false) }
    var promoCode by remember { mutableStateOf("") }
    var promoTitle by remember { mutableStateOf("") }
    var promoPct by remember { mutableStateOf("10") }

    if (showAddPromo) {
        AlertDialog(
            onDismissRequest = { showAddPromo = false },
            title = { Text("Create Promo Campaign") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = promoCode, onValueChange = { promoCode = it.uppercase() }, label = { Text("Code (e.g. WEEKEND20)") })
                    OutlinedTextField(value = promoTitle, onValueChange = { promoTitle = it }, label = { Text("Title") })
                    OutlinedTextField(value = promoPct, onValueChange = { promoPct = it }, label = { Text("Discount %") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (promoCode.isNotBlank() && promoTitle.isNotBlank()) {
                        onSavePromotion(
                            Promotion(
                                code = promoCode.trim().uppercase(),
                                title = promoTitle.trim(),
                                description = "Created by administrator",
                                discountType = PromoDiscountType.PERCENTAGE.name,
                                discountValue = promoPct.toLongOrNull() ?: 10L,
                                active = true
                            )
                        )
                    }
                    promoCode = ""
                    promoTitle = ""
                    showAddPromo = false
                }) { Text("Launch Promo") }
            },
            dismissButton = { TextButton(onClick = { showAddPromo = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Inventory & Stock Control", style = MaterialTheme.typography.headlineSmall, color = DeepPurple)
        }
        items(inventory, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (item.needsReorder) WarningAmber else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall)
                            if (item.needsReorder) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Rounded.WarningAmber, contentDescription = "Low stock", tint = WarningAmber, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text("${item.category} • Supplier: ${item.supplierName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Stock: ${item.currentStock} ${item.unit} (Reorder ≤ ${item.reorderLevel})",
                            style = MonoNumericStyle,
                            color = if (item.needsReorder) WarningAmber else SuccessGreen
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            onSaveInventory(item.copy(currentStock = (item.currentStock - 2.0).coerceAtLeast(0.0)))
                        }) { Text("-2") }
                        Button(
                            onClick = { onSaveInventory(item.copy(currentStock = item.currentStock + 10.0)) },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)
                        ) { Text("+10") }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Promotions & Discount Codes", style = MaterialTheme.typography.headlineSmall, color = DeepPurple)
                Button(onClick = { showAddPromo = true }, colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)) {
                    Text("+ Promo")
                }
            }
        }
        items(promotions, key = { it.id }) { promo ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LightPink.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${promo.code} — ${promo.title}", style = MaterialTheme.typography.titleSmall, color = DeepPurple)
                        Text(promo.description, style = MaterialTheme.typography.bodySmall)
                        Text("Used: ${promo.usedCount}/${promo.usageLimit} • Valid until ${promo.validUntil}", style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(
                        checked = promo.active,
                        onCheckedChange = { onSavePromotion(promo.copy(active = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = RoyalPurple)
                    )
                }
            }
        }
    }
}
