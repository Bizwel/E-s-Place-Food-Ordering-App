package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.OrderType
import com.example.model.UiState
import com.example.model.formatCurrency
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.OrderProgressStepper
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightPurple
import com.example.ui.theme.MonoNumericStyle
import com.example.ui.theme.RoyalPurple
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun OrdersTrackingScreen(
    ordersState: UiState<List<Order>>,
    supportPhone: String,
    supportEmail: String,
    onReorder: (Order) -> Unit,
    onRequestTableBill: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var supportOrder by remember { mutableStateOf<Order?>(null) }
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    if (supportOrder != null) {
        AlertDialog(
            onDismissRequest = { supportOrder = null },
            title = { Text("Royal Concierge Support") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Reference: ${supportOrder?.orderReference}")
                    Text("Call Branch Desk: $supportPhone")
                    Text("Email Support: $supportEmail")
                    Text("Our dispatch & kitchen team monitors live orders continuously.")
                }
            },
            confirmButton = {
                TextButton(onClick = { supportOrder = null }) { Text("Close") }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Live Order Tracking & History", style = MaterialTheme.typography.headlineMedium, color = DeepPurple)
            Text(
                "Track preparation, kitchen readiness, dispatch, and reorder previous favorites.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when (ordersState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = RoyalPurple)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStatePanel(title = "Could not load orders", message = ordersState.message)
                }
            }
            is UiState.Success -> {
                val orders = ordersState.data
                if (orders.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No Orders Placed Yet",
                            message = "Your real-time order progress, table dine-in bills, and past orders will appear here.",
                            icon = Icons.Rounded.ReceiptLong
                        )
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        val status = OrderStatus.fromRaw(order.status)
                        val type = OrderType.fromRaw(order.orderType)
                        val timestampText = (order.updatedAt ?: order.createdAt)?.toDate()?.let { dateFormat.format(it) } ?: "Just now"

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(order.orderReference, style = MonoNumericStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize), color = DeepPurple)
                                        Text("${order.branchName} • $timestampText", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OrderStatusChip(status = status)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(label = type.label, containerColor = LightPurple, contentColor = DeepPurple)
                                    if (order.tableNumber.isNotBlank()) {
                                        StatusPill(label = "Table ${order.tableNumber}", containerColor = LightPink, contentColor = DeepPurple)
                                    }
                                    StatusPill(label = "${order.paymentGateway} • ${order.paymentStatus}", containerColor = LightPink, contentColor = DeepPurple)
                                }

                                OrderProgressStepper(currentStatus = status)

                                HorizontalDivider()

                                order.parsedItems().forEach { line ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${line.quantity}× ${line.name}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            if (line.customizationSummary.isNotBlank()) {
                                                Text(line.customizationSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text(formatCurrency(line.unitPriceKobo * line.quantity), style = MonoNumericStyle)
                                    }
                                }

                                if (order.assignedDriverName.isNotBlank()) {
                                    Text(
                                        "Assigned Courier: ${order.assignedDriverName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RoyalPurple
                                    )
                                }

                                HorizontalDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Total Paid", style = MaterialTheme.typography.titleSmall)
                                    Text(formatCurrency(order.totalKobo), style = MonoNumericStyle, color = DeepPurple)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { supportOrder = order },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Support")
                                    }
                                    if (type == OrderType.DINE_IN && !status.isTerminal) {
                                        OutlinedButton(
                                            onClick = { onRequestTableBill(order.id) },
                                            enabled = !order.billRequested,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(if (order.billRequested) "Bill Requested" else "Request Bill")
                                        }
                                    }
                                    Button(
                                        onClick = { onReorder(order) },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Reorder")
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
