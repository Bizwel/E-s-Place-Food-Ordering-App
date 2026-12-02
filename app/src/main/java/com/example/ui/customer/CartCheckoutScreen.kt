package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CartItem
import com.example.model.FinancialConfig
import com.example.model.OrderType
import com.example.model.Promotion
import com.example.model.UserProfile
import com.example.model.formatCurrency
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FoodImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightPurple
import com.example.ui.theme.MonoNumericStyle
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftPink
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.ActiveTableSession
import com.example.viewmodel.CheckoutTotals

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItem>,
    userProfile: UserProfile?,
    userDisplayName: String,
    userEmail: String,
    promotions: List<Promotion>,
    appliedPromoCode: String,
    activeTableSession: ActiveTableSession?,
    gateways: List<FinancialConfig>,
    isBusy: Boolean,
    calculateTotals: (OrderType, String, Boolean) -> CheckoutTotals,
    onUpdateQty: (String, Long) -> Unit,
    onRemoveItem: (String) -> Unit,
    onApplyPromo: (String) -> Unit,
    onPlaceOrder: (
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
        redeemLoyaltyPoints: Boolean
    ) -> Unit,
    onBrowseMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    var orderType by remember(activeTableSession) {
        mutableStateOf(if (activeTableSession != null) OrderType.DINE_IN else OrderType.DELIVERY)
    }
    var customerName by remember(userProfile, userDisplayName) {
        mutableStateOf(userProfile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName)
    }
    var customerPhone by remember(userProfile) {
        mutableStateOf(userProfile?.phone?.ifBlank { "+234 800 000 0000" } ?: "+234 800 000 0000")
    }
    var customerEmail by remember(userProfile, userEmail) {
        mutableStateOf(userProfile?.email?.ifBlank { userEmail } ?: userEmail)
    }
    var deliveryAddress by remember(userProfile) {
        mutableStateOf(userProfile?.defaultAddress?.ifBlank { "18 Adeola Odeku, Victoria Island, Lagos" } ?: "18 Adeola Odeku, Victoria Island, Lagos")
    }
    var deliveryInstructions by remember { mutableStateOf("") }
    var preferredTime by remember { mutableStateOf("ASAP (30-40 mins)") }
    var tableNumber by remember(activeTableSession) {
        mutableStateOf(activeTableSession?.tableNumber ?: "T04")
    }
    var promoInput by remember(appliedPromoCode) { mutableStateOf(appliedPromoCode) }
    var redeemPoints by remember { mutableStateOf(false) }

    val enabledGateways = remember(gateways) {
        gateways.filter { it.configType == "GATEWAY" && it.enabled }
    }
    val paymentOptions = remember(enabledGateways) {
        buildList {
            enabledGateways.forEach { gw ->
                val gwKey = gw.providerName.uppercase().substringBefore(" ")
                gw.supportedMethods.forEach { m ->
                    add("${gw.providerName} • $m" to gwKey)
                }
            }
            add("Cash on Delivery / Counter" to "CASH")
        }
    }
    var selectedPayment by remember(paymentOptions) {
        mutableStateOf(paymentOptions.firstOrNull() ?: ("Paystack • Card" to "PAYSTACK"))
    }
    LaunchedEffect(activeTableSession) {
        if (activeTableSession != null) {
            orderType = OrderType.DINE_IN
            tableNumber = activeTableSession.tableNumber
        }
    }

    val totals = calculateTotals(orderType, appliedPromoCode, redeemPoints)

    if (cartItems.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyStatePanel(
                    title = "Your Royal Cart is Empty",
                    message = "Explore our smoky Party Jollof, Egusi, Suya grills, and chilled drinks to start your order.",
                    icon = Icons.Rounded.ShoppingBag
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onBrowseMenu,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Browse Menu")
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Cart & Checkout", style = MaterialTheme.typography.headlineMedium, color = DeepPurple)
            Text(
                "${cartItems.sumOf { it.quantity }} item(s) saved to your account",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Cart Items
        items(cartItems, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FoodImage(
                        imageKey = item.imageKey,
                        contentDescription = item.name,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${item.portionSize} • ${item.selectedProtein}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.selectedExtras.isNotEmpty()) {
                            Text(
                                "+ ${item.selectedExtras.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalPurple
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            formatCurrency(item.unitPriceKobo * item.quantity),
                            style = MonoNumericStyle,
                            color = DeepPurple
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        IconButton(onClick = { onRemoveItem(item.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove item", tint = ErrorCrimson, modifier = Modifier.size(18.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onUpdateQty(item.id, item.quantity - 1) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                            }
                            Text(item.quantity.toString(), style = MonoNumericStyle)
                            IconButton(onClick = { onUpdateQty(item.id, item.quantity + 1) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Order Type & Fulfillment Details
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Fulfillment & Customer Details", style = MaterialTheme.typography.titleMedium)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OrderType.entries.forEach { type ->
                            FilterChip(
                                selected = orderType == type,
                                onClick = { orderType = type },
                                label = { Text(type.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalPurple,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            label = { Text("Phone Number") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = preferredTime,
                            onValueChange = { preferredTime = it },
                            label = { Text("Preferred Time") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = customerEmail,
                        onValueChange = { customerEmail = it },
                        label = { Text("Receipt Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (orderType == OrderType.DELIVERY) {
                        OutlinedTextField(
                            value = deliveryAddress,
                            onValueChange = { deliveryAddress = it },
                            label = { Text("Delivery Address") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = deliveryInstructions,
                            onValueChange = { deliveryInstructions = it },
                            label = { Text("Delivery Instructions (gate code, landmarks)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (orderType == OrderType.DINE_IN) {
                        OutlinedTextField(
                            value = tableNumber,
                            onValueChange = { tableNumber = it },
                            label = { Text("Table Number (e.g. T04)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Promo Code & Loyalty Points
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = GoldAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Promotions & Loyalty Rewards", style = MaterialTheme.typography.titleMedium)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = promoInput,
                            onValueChange = { promoInput = it.uppercase() },
                            label = { Text("Promo Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { onApplyPromo(promoInput) }) {
                            Text("Apply")
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        promotions.filter { it.active }.take(4).forEach { p ->
                            StatusPill(
                                label = "${p.code}: ${p.title}",
                                containerColor = if (appliedPromoCode == p.code) RoyalPurple else LightPink,
                                contentColor = if (appliedPromoCode == p.code) Color.White else DeepPurple,
                                modifier = Modifier.clickable {
                                    promoInput = p.code
                                    onApplyPromo(p.code)
                                }
                            )
                        }
                    }

                    val pts = userProfile?.loyaltyPoints ?: 0L
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Redeem Royal Points ($pts pts available)", style = MaterialTheme.typography.titleSmall)
                            Text("1 point = ₦10 discount (up to 50% of subtotal)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = redeemPoints,
                            onCheckedChange = { redeemPoints = it },
                            enabled = pts > 0L,
                            colors = SwitchDefaults.colors(checkedTrackColor = RoyalPurple)
                        )
                    }
                }
            }
        }

        // Payment Gateway Selection
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = RoyalPurple)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Payment Method & Gateway", style = MaterialTheme.typography.titleMedium)
                    }
                    Surface(
                        color = SuccessContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Tokenized checkout • No raw card numbers or CVV stored",
                                style = MaterialTheme.typography.bodySmall,
                                color = SuccessGreen
                            )
                        }
                    }

                    paymentOptions.take(8).forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPayment = opt }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedPayment.first == opt.first,
                                onClick = { selectedPayment = opt },
                                colors = RadioButtonDefaults.colors(selectedColor = RoyalPurple)
                            )
                            Text(opt.first, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Order Summary & Confirm Button
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = LightPurple.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Charge Breakdown (NGN)", style = MaterialTheme.typography.titleMedium, color = DeepPurple)
                    PriceLine("Subtotal", totals.subtotalKobo)
                    if (totals.discountKobo > 0L) PriceLine("Promo Discount ($appliedPromoCode)", -totals.discountKobo, highlight = SuccessGreen)
                    if (totals.loyaltyDiscountKobo > 0L) PriceLine("Loyalty Points Redeemed", -totals.loyaltyDiscountKobo, highlight = SuccessGreen)
                    PriceLine("Delivery Fee", totals.deliveryFeeKobo)
                    PriceLine("Service Charge", totals.serviceChargeKobo)
                    PriceLine("VAT (7.5%)", totals.taxKobo)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Payable", style = MaterialTheme.typography.titleLarge, color = DeepPurple)
                        Text(formatCurrency(totals.totalKobo), style = MonoNumericStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize), color = DeepPurple)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            onPlaceOrder(
                                customerName,
                                customerPhone,
                                customerEmail,
                                orderType,
                                tableNumber,
                                deliveryAddress,
                                deliveryInstructions,
                                preferredTime,
                                selectedPayment.first,
                                selectedPayment.second,
                                redeemPoints
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("place_order_button")
                    ) {
                        Text(
                            text = if (isBusy) "Processing Order..." else "Confirm Order • ${formatCurrency(totals.totalKobo)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceLine(label: String, amountKobo: Long, highlight: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = if (amountKobo < 0) "-${formatCurrency(-amountKobo)}" else formatCurrency(amountKobo),
            style = MonoNumericStyle,
            color = highlight
        )
    }
}
