package com.example.ui.admin

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.OrderType
import com.example.model.PaymentStatus
import com.example.model.UserProfile
import com.example.model.formatCurrency
import com.example.ui.components.BarAnalyticsChart
import com.example.ui.components.ChartBarEntry
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightPurple
import com.example.ui.theme.MonoNumericStyle
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOverviewTab(
    orders: List<Order>,
    customers: List<UserProfile>,
    menuItems: List<MenuItem>,
    branches: List<Branch>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var branchFilter by remember { mutableStateOf("ALL") }

    val scopedOrders = remember(orders, branchFilter) {
        if (branchFilter == "ALL") orders else orders.filter { it.branchId == branchFilter }
    }

    val nonCancelled = scopedOrders.filter {
        it.status != OrderStatus.CANCELLED.name && it.status != OrderStatus.REFUNDED.name
    }
    val totalRevenue = nonCancelled.sumOf { it.totalKobo }
    val todayCal = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.time
    }
    val todaySales = nonCancelled.filter { (it.createdAt?.toDate() ?: todayCal) >= todayCal }.sumOf { it.totalKobo }
    val pendingCount = scopedOrders.count { !OrderStatus.fromRaw(it.status).isTerminal }
    val completedCount = scopedOrders.count { it.status == OrderStatus.COMPLETED.name || it.status == OrderStatus.DELIVERED.name }
    val cancelledCount = scopedOrders.count { it.status == OrderStatus.CANCELLED.name || it.status == OrderStatus.REFUNDED.name }
    val avgOrderValue = if (nonCancelled.isNotEmpty()) totalRevenue / nonCancelled.size else 0L
    val outstandingPayments = scopedOrders.filter { it.paymentStatus == PaymentStatus.PENDING.name }.sumOf { it.totalKobo }

    val branchChartEntries = remember(scopedOrders, branches) {
        branches.mapIndexed { idx, branch ->
            val sum = orders.filter { it.branchId == branch.id && it.status != OrderStatus.CANCELLED.name }.sumOf { it.totalKobo }
            ChartBarEntry(
                label = branch.city,
                value = (sum / 100f),
                formattedValue = formatCurrency(sum),
                color = when (idx % 3) {
                    0 -> RoyalPurple
                    1 -> GoldAccent
                    else -> DeepPurple
                }
            )
        }
    }

    val fulfillmentEntries = remember(scopedOrders) {
        OrderType.entries.mapIndexed { idx, type ->
            val count = scopedOrders.count { it.orderType == type.name }
            ChartBarEntry(
                label = type.label.substringBefore(" "),
                value = count.toFloat(),
                formattedValue = "$count",
                color = when (idx) {
                    0 -> RoyalPurple
                    1 -> InfoIndigo
                    else -> GoldAccent
                }
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Executive Analytics", style = MaterialTheme.typography.headlineSmall, color = DeepPurple)
                    Text("Live metrics computed from Firestore orders & ledger", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(
                    onClick = {
                        val csv = buildString {
                            appendLine("OrderRef,Branch,Type,Status,PaymentStatus,TotalNGN")
                            scopedOrders.forEach { o ->
                                appendLine("${o.orderReference},${o.branchName},${o.orderType},${o.status},${o.paymentStatus},${o.totalKobo / 100.0}")
                            }
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_SUBJECT, "E's Place Savory Meals Sales Report")
                            putExtra(Intent.EXTRA_TEXT, csv)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export CSV Report"))
                    }
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export CSV")
                }
            }
        }

        // Branch Filter
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = branchFilter == "ALL",
                    onClick = { branchFilter = "ALL" },
                    label = { Text("All Branches") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalPurple, selectedLabelColor = Color.White)
                )
                branches.forEach { b ->
                    FilterChip(
                        selected = branchFilter == b.id,
                        onClick = { branchFilter = b.id },
                        label = { Text(b.name) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalPurple, selectedLabelColor = Color.White)
                    )
                }
            }
        }

        // KPI Grid
        item {
            val kpis = listOf(
                Triple("Total Revenue", formatCurrency(totalRevenue), "${nonCancelled.size} valid orders") to (Icons.Rounded.AccountBalanceWallet to RoyalPurple),
                Triple("Today's Sales", formatCurrency(todaySales), "Live NGN intake") to (Icons.Rounded.TrendingUp to SuccessGreen),
                Triple("Total Orders", scopedOrders.size.toString(), "Avg: ${formatCurrency(avgOrderValue)}") to (Icons.Rounded.ReceiptLong to DeepPurple),
                Triple("Pending / Active", pendingCount.toString(), "In kitchen / dispatch") to (Icons.Rounded.HourglassTop to WarningAmber),
                Triple("Completed", completedCount.toString(), "Cancelled/Refund: $cancelledCount") to (Icons.Rounded.CheckCircle to SuccessGreen),
                Triple("Outstanding Pay", formatCurrency(outstandingPayments), "${customers.size} registered users") to (Icons.Rounded.People to InfoIndigo)
            )
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = if (maxWidth >= 680.dp) 3 else 2
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    kpis.chunked(cols).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { (meta, visual) ->
                                KpiMetricCard(
                                    title = meta.first,
                                    value = meta.second,
                                    subtitle = meta.third,
                                    icon = visual.first,
                                    accentColor = visual.second,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(cols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        // Charts
        item {
            BarAnalyticsChart(title = "Branch Revenue Comparison (NGN)", entries = branchChartEntries)
        }
        item {
            BarAnalyticsChart(title = "Orders by Fulfillment Channel", entries = fulfillmentEntries)
        }

        // Top Menu Performers
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = GoldAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Best-Selling Menu Dishes", style = MaterialTheme.typography.titleMedium)
                    }
                    menuItems.sortedByDescending { it.reviewCount }.take(5).forEach { dish ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(dish.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text("${formatCurrency(dish.effectivePriceKobo)} • ★${dish.rating}", style = MonoNumericStyle, color = DeepPurple)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOrdersTab(
    orders: List<Order>,
    onUpdateStatus: (Order, OrderStatus, String?, String?) -> Unit,
    onRefundOrder: (Order, String) -> Unit,
    modifier: Modifier = Modifier,
    brandName: String = "E's Place Savory Meals"
) {
    var searchRef by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var assignDriverOrder by remember { mutableStateOf<Order?>(null) }
    var cancelOrderTarget by remember { mutableStateOf<Order?>(null) }
    var receiptOrder by remember { mutableStateOf<Order?>(null) }
    var driverInput by remember { mutableStateOf("Sadiq Bello") }
    var reasonInput by remember { mutableStateOf("") }

    if (assignDriverOrder != null) {
        AlertDialog(
            onDismissRequest = { assignDriverOrder = null },
            title = { Text("Dispatch Courier") },
            text = {
                OutlinedTextField(
                    value = driverInput,
                    onValueChange = { driverInput = it },
                    label = { Text("Delivery Personnel Name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    assignDriverOrder?.let { onUpdateStatus(it, OrderStatus.OUT_FOR_DELIVERY, driverInput, null) }
                    assignDriverOrder = null
                }) { Text("Dispatch") }
            },
            dismissButton = { TextButton(onClick = { assignDriverOrder = null }) { Text("Cancel") } }
        )
    }

    if (cancelOrderTarget != null) {
        AlertDialog(
            onDismissRequest = { cancelOrderTarget = null },
            title = { Text("Cancel / Refund ${cancelOrderTarget?.orderReference}") },
            text = {
                OutlinedTextField(
                    value = reasonInput,
                    onValueChange = { reasonInput = it },
                    label = { Text("Recorded Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson),
                    onClick = {
                        val target = cancelOrderTarget
                        if (target != null) {
                            if (target.paymentStatus == PaymentStatus.CONFIRMED.name) {
                                onRefundOrder(target, reasonInput.ifBlank { "Order cancelled & refunded" })
                            } else {
                                onUpdateStatus(target, OrderStatus.CANCELLED, null, reasonInput.ifBlank { "Cancelled by staff" })
                            }
                        }
                        cancelOrderTarget = null
                        reasonInput = ""
                    }
                ) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { cancelOrderTarget = null }) { Text("Close") } }
        )
    }

    if (receiptOrder != null) {
        val ord = receiptOrder!!
        AlertDialog(
            onDismissRequest = { receiptOrder = null },
            title = { Text("Receipt • ${ord.orderReference}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${brandName.ifBlank { "E's Place Savory Meals" }} • ${ord.branchName}", fontWeight = FontWeight.Bold)
                    Text("Guest: ${ord.customerName} (${ord.orderType})")
                    if (ord.tableNumber.isNotBlank()) Text("Table: ${ord.tableNumber}")
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    ord.parsedItems().forEach { item ->
                        Text("${item.quantity}x ${item.name} — ${formatCurrency(item.unitPriceKobo * item.quantity)}")
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    Text("Subtotal: ${formatCurrency(ord.subtotalKobo)}")
                    Text("Tax & Service: ${formatCurrency(ord.taxKobo + ord.serviceChargeKobo)}")
                    Text("Total: ${formatCurrency(ord.totalKobo)}", fontWeight = FontWeight.Bold)
                    Text("Payment: ${ord.paymentMethod} (${ord.paymentStatus})")
                }
            },
            confirmButton = { TextButton(onClick = { receiptOrder = null }) { Text("Done") } }
        )
    }

    val filtered = remember(orders, searchRef, statusFilter) {
        orders.filter { o ->
            val matchSearch = searchRef.isBlank() ||
                o.orderReference.contains(searchRef, ignoreCase = true) ||
                o.customerName.contains(searchRef, ignoreCase = true)
            val matchStatus = when (statusFilter) {
                "ACTIVE" -> !OrderStatus.fromRaw(o.status).isTerminal
                "DINE_IN" -> o.orderType == OrderType.DINE_IN.name
                "COMPLETED" -> o.status == OrderStatus.COMPLETED.name || o.status == OrderStatus.DELIVERED.name
                else -> true
            }
            matchSearch && matchStatus
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Live Orders, Kitchen & Dispatch", style = MaterialTheme.typography.headlineSmall, color = DeepPurple)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchRef,
                onValueChange = { searchRef = it },
                label = { Text("Search by Order Reference or Customer") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All (${orders.size})", "ACTIVE" to "Active Queue", "DINE_IN" to "Table Dine-In", "COMPLETED" to "Completed").forEach { (k, label) ->
                    FilterChip(
                        selected = statusFilter == k,
                        onClick = { statusFilter = k },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalPurple, selectedLabelColor = Color.White)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "No Orders in Queue",
                    message = "Customer delivery, pickup, and table dine-in orders appear here live."
                )
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                val st = OrderStatus.fromRaw(order.status)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (order.billRequested) GoldAccent else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(order.orderReference, style = MonoNumericStyle, color = DeepPurple)
                                Text("${order.customerName} • ${order.branchName}", style = MaterialTheme.typography.bodySmall)
                            }
                            OrderStatusChip(st)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(OrderType.fromRaw(order.orderType).label, LightPurple, DeepPurple)
                            if (order.tableNumber.isNotBlank()) StatusPill("Table ${order.tableNumber}", LightPink, DeepPurple)
                            if (order.billRequested) StatusPill("BILL REQUESTED", GoldAccent, DeepPurple)
                            StatusPill(formatCurrency(order.totalKobo), LightPurple, DeepPurple)
                        }

                        order.parsedItems().forEach { line ->
                            Text("• ${line.quantity}× ${line.name} (${line.customizationSummary})", style = MaterialTheme.typography.bodySmall)
                        }

                        if (!st.isTerminal) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (st == OrderStatus.ORDER_RECEIVED || st == OrderStatus.PAYMENT_PENDING || st == OrderStatus.PAYMENT_CONFIRMED) {
                                    Button(
                                        onClick = { onUpdateStatus(order, OrderStatus.ORDER_ACCEPTED, null, null) },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)
                                    ) { Text("Accept") }
                                }
                                if (st == OrderStatus.ORDER_ACCEPTED) {
                                    Button(
                                        onClick = { onUpdateStatus(order, OrderStatus.PREPARING, null, null) },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)
                                    ) { Text("Start Kitchen") }
                                }
                                if (st == OrderStatus.PREPARING) {
                                    Button(
                                        onClick = { onUpdateStatus(order, OrderStatus.READY_FOR_PICKUP, null, null) },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)
                                    ) { Text("Mark Ready") }
                                }
                                if (st == OrderStatus.READY_FOR_PICKUP && order.orderType == OrderType.DELIVERY.name) {
                                    Button(
                                        onClick = { assignDriverOrder = order },
                                        colors = ButtonDefaults.buttonColors(containerColor = InfoIndigo)
                                    ) {
                                        Icon(Icons.Rounded.DeliveryDining, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Dispatch")
                                    }
                                }
                                if (st == OrderStatus.READY_FOR_PICKUP || st == OrderStatus.OUT_FOR_DELIVERY) {
                                    Button(
                                        onClick = { onUpdateStatus(order, OrderStatus.COMPLETED, null, null) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                                    ) { Text("Complete") }
                                }
                                OutlinedButton(onClick = { receiptOrder = order }) { Text("Receipt") }
                                OutlinedButton(
                                    onClick = { cancelOrderTarget = order },
                                    border = BorderStroke(1.dp, ErrorCrimson)
                                ) {
                                    Icon(Icons.Rounded.Cancel, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (order.paymentStatus == PaymentStatus.CONFIRMED.name) "Refund" else "Cancel", color = ErrorCrimson)
                                }
                            }
                        } else {
                            OutlinedButton(onClick = { receiptOrder = order }) { Text("View Receipt") }
                        }
                    }
                }
            }
        }
    }
}
