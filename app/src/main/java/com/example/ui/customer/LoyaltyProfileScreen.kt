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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Loyalty
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.LoyaltyTier
import com.example.model.LoyaltyTransaction
import com.example.model.MenuItem
import com.example.model.NotificationItem
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.formatCurrency
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightPurple
import com.example.ui.theme.MonoNumericStyle
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoyaltyProfileScreen(
    userProfile: UserProfile?,
    userDisplayName: String,
    userEmail: String,
    effectiveRole: UserRole,
    isBootstrapAdmin: Boolean,
    loyaltyTransactions: List<LoyaltyTransaction>,
    notifications: List<NotificationItem>,
    favoriteDishes: List<MenuItem>,
    onUpdateProfile: (String, String, String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onOpenDish: (MenuItem) -> Unit,
    onSwitchRolePreview: (UserRole?) -> Unit,
    onOpenAdminPortal: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nameInput by remember(userProfile, userDisplayName) {
        mutableStateOf(userProfile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName)
    }
    var phoneInput by remember(userProfile) { mutableStateOf(userProfile?.phone.orEmpty()) }
    var addressInput by remember(userProfile) { mutableStateOf(userProfile?.defaultAddress.orEmpty()) }

    val points = userProfile?.loyaltyPoints ?: 150L
    val tier = LoyaltyTier.fromPoints(points)
    val nextTierMin = when (tier) {
        LoyaltyTier.BRONZE -> LoyaltyTier.SILVER.minPoints
        LoyaltyTier.SILVER -> LoyaltyTier.GOLD.minPoints
        LoyaltyTier.GOLD -> LoyaltyTier.ROYAL.minPoints
        LoyaltyTier.ROYAL -> LoyaltyTier.ROYAL.minPoints
    }
    val progress = (points.toFloat() / nextTierMin.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Loyalty Crown Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(DeepPurple, RoyalPurple)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Stars, contentDescription = null, tint = GoldAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(tier.label, style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                            }
                            StatusPill(
                                label = effectiveRole.label,
                                containerColor = GoldAccent,
                                contentColor = DeepPurple
                            )
                        }
                        Text(
                            text = "$points Royal Points",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                        Text(
                            text = "Worth ${formatCurrency(points * 1000L)} in instant meal rewards",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            color = GoldAccent,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        Text(
                            text = if (tier == LoyaltyTier.ROYAL) "Highest Royal Circle status unlocked!" else "${(nextTierMin - points).coerceAtLeast(0L)} pts to next tier",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                }
            }
        }

        // Enterprise Role Switcher & Admin Portal Launcher (for Admin / Staff)
        if (isBootstrapAdmin || effectiveRole.isStaffRole) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = LightPurple.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, RoyalPurple)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = RoyalPurple)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enterprise Portal & RBAC Workspace", style = MaterialTheme.typography.titleMedium, color = DeepPurple)
                        }
                        Button(
                            onClick = onOpenAdminPortal,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_open_admin_button")
                        ) {
                            Text("Open Operations & Admin Dashboard")
                        }
                        if (isBootstrapAdmin) {
                            Text("Preview Platform as Role:", style = MaterialTheme.typography.labelMedium, color = DeepPurple)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                UserRole.entries.forEach { r ->
                                    FilterChip(
                                        selected = effectiveRole == r,
                                        onClick = { onSwitchRolePreview(if (r == UserRole.SUPER_ADMIN) null else r) },
                                        label = { Text(r.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = DeepPurple,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Account Profile Form
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = RoyalPurple)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Account Details", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Signed in: $userEmail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Display Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phoneInput, onValueChange = { phoneInput = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = addressInput, onValueChange = { addressInput = it }, label = { Text("Default Delivery Address") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onUpdateProfile(nameInput, phoneInput, addressInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Profile")
                    }
                }
            }
        }

        // Saved Favorites
        if (favoriteDishes.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Saved Favorite Meals (${favoriteDishes.size})", style = MaterialTheme.typography.titleMedium)
                        favoriteDishes.forEach { dish ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenDish(dish) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(dish.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(formatCurrency(dish.effectivePriceKobo), style = MonoNumericStyle, color = DeepPurple)
                            }
                        }
                    }
                }
            }
        }

        // Notifications Feed
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = RoyalPurple)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Notifications (${notifications.count { !it.readFlag }} unread)", style = MaterialTheme.typography.titleMedium)
                    }
                    if (notifications.isEmpty()) {
                        Text("Order alerts, dispatch updates, and VIP offers appear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        notifications.take(6).forEach { n ->
                            Surface(
                                color = if (n.readFlag) Color.Transparent else LightPink,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onMarkNotificationRead(n.id) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Loyalty Points Ledger
        if (loyaltyTransactions.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Loyalty, contentDescription = null, tint = GoldAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Points Ledger", style = MaterialTheme.typography.titleMedium)
                        }
                        loyaltyTransactions.take(6).forEach { tx ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(tx.reason, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Text(
                                    text = if (tx.pointsDelta >= 0) "+${tx.pointsDelta} pts" else "${tx.pointsDelta} pts",
                                    style = MonoNumericStyle,
                                    color = if (tx.pointsDelta >= 0) SuccessGreen else ErrorCrimson
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, ErrorCrimson),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = ErrorCrimson)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = ErrorCrimson, fontWeight = FontWeight.Bold)
            }
        }
    }
}
