package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BrandLogoPreset
import com.example.data.encodeLogoUriToDataUrl
import com.example.model.AuditLog
import com.example.model.Branch
import com.example.model.FinancialConfig
import com.example.model.Order
import com.example.model.PaymentRecord
import com.example.model.PaymentStatus
import com.example.model.Review
import com.example.model.StaffAccount
import com.example.model.SystemSettings
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.formatCurrency
import com.example.ui.components.BrandLogo
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPurple
import kotlinx.coroutines.launch
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightPurple
import com.example.ui.theme.MonoNumericStyle
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminFinanceTab(
    financialConfigs: List<FinancialConfig>,
    paymentRecords: List<PaymentRecord>,
    orders: List<Order>,
    onSaveFinancialConfig: (FinancialConfig) -> Unit,
    onRefundOrder: (Order, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddBank by remember { mutableStateOf(false) }
    var bankNameInput by remember { mutableStateOf("") }
    var bankCodeInput by remember { mutableStateOf("") }
    var holderNameInput by remember { mutableStateOf("Royal Table Culinary Ltd") }
    var maskedAcctInput by remember { mutableStateOf("") }
    var acctTypeInput by remember { mutableStateOf("Corporate Current") }

    var editingGateway by remember { mutableStateOf<FinancialConfig?>(null) }
    var keyPreviewInput by remember { mutableStateOf("") }

    var refundTargetOrder by remember { mutableStateOf<Order?>(null) }
    var refundReason by remember { mutableStateOf("Customer requested reversal") }

    val bankAccounts = remember(financialConfigs) { financialConfigs.filter { it.configType == "BANK_ACCOUNT" } }
    val gateways = remember(financialConfigs) { financialConfigs.filter { it.configType == "GATEWAY" } }

    if (showAddBank) {
        AlertDialog(
            onDismissRequest = { showAddBank = false },
            title = { Text("Add Settlement Bank Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bankNameInput,
                        onValueChange = { bankNameInput = it },
                        label = { Text("Bank Name (e.g. Zenith Bank)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bankCodeInput,
                        onValueChange = { bankCodeInput = it },
                        label = { Text("Bank / Routing Code (e.g. 057)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = holderNameInput,
                        onValueChange = { holderNameInput = it },
                        label = { Text("Account Holder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = maskedAcctInput,
                        onValueChange = { maskedAcctInput = it },
                        label = { Text("Last 4 Digits / Masked (e.g. **** 8410)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = acctTypeInput,
                        onValueChange = { acctTypeInput = it },
                        label = { Text("Account Type") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (bankNameInput.isNotBlank()) {
                            val cleanMask = maskedAcctInput.trim().let {
                                if (it.startsWith("****")) it else "**** ${it.takeLast(4).padStart(4, '*')}"
                            }
                            onSaveFinancialConfig(
                                FinancialConfig(
                                    configType = "BANK_ACCOUNT",
                                    providerName = bankNameInput.trim(),
                                    bankName = bankNameInput.trim(),
                                    bankCode = bankCodeInput.trim().ifBlank { "057" },
                                    accountHolderName = holderNameInput.trim(),
                                    accountNumberMasked = cleanMask,
                                    currency = "NGN",
                                    accountType = acctTypeInput.trim().ifBlank { "Corporate Current" },
                                    defaultSettlement = bankAccounts.isEmpty(),
                                    verified = false,
                                    enabled = true
                                )
                            )
                        }
                        bankNameInput = ""
                        bankCodeInput = ""
                        maskedAcctInput = ""
                        showAddBank = false
                    }
                ) { Text("Save Bank") }
            },
            dismissButton = { TextButton(onClick = { showAddBank = false }) { Text("Cancel") } }
        )
    }

    if (editingGateway != null) {
        val gw = editingGateway!!
        AlertDialog(
            onDismissRequest = { editingGateway = null },
            title = { Text("Configure ${gw.providerName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Store tokenized public key prefix only. Never place raw secret keys in client config.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = keyPreviewInput,
                        onValueChange = { keyPreviewInput = it },
                        label = { Text("Public Key Preview") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveFinancialConfig(gw.copy(publicKeyPreview = keyPreviewInput.trim()))
                    editingGateway = null
                }) { Text("Update Key") }
            },
            dismissButton = { TextButton(onClick = { editingGateway = null }) { Text("Cancel") } }
        )
    }

    if (refundTargetOrder != null) {
        val ord = refundTargetOrder!!
        AlertDialog(
            onDismissRequest = { refundTargetOrder = null },
            title = { Text("Refund ${ord.orderReference}") },
            text = {
                OutlinedTextField(
                    value = refundReason,
                    onValueChange = { refundReason = it },
                    label = { Text("Audit Refund Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson),
                    onClick = {
                        onRefundOrder(ord, refundReason)
                        refundTargetOrder = null
                    }
                ) { Text("Issue Refund") }
            },
            dismissButton = { TextButton(onClick = { refundTargetOrder = null }) { Text("Cancel") } }
        )
    }

    val totalSettled = paymentRecords.filter { it.status == "VERIFIED" }.sumOf { it.amountKobo }
    val totalPending = paymentRecords.filter { it.status == "PENDING" }.sumOf { it.amountKobo }
    val totalRefunded = paymentRecords.filter { it.status == "REFUNDED" }.sumOf { it.amountKobo }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Finance, Payouts & Payment Gateways", style = MaterialTheme.typography.headlineSmall, color = DeepPurple)
            Text(
                "Configure bank settlement accounts, toggle Paystack/Flutterwave/Stripe modes, and reconcile transactions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Financial Reconciliation Summary
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = LightPurple.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Verified", style = MaterialTheme.typography.labelSmall, color = DeepPurple)
                        Text(formatCurrency(totalSettled), style = MonoNumericStyle, color = SuccessGreen)
                    }
                    Column {
                        Text("Pending", style = MaterialTheme.typography.labelSmall, color = DeepPurple)
                        Text(formatCurrency(totalPending), style = MonoNumericStyle, color = WarningAmber)
                    }
                    Column {
                        Text("Refunded", style = MaterialTheme.typography.labelSmall, color = DeepPurple)
                        Text(formatCurrency(totalRefunded), style = MonoNumericStyle, color = ErrorCrimson)
                    }
                }
            }
        }

        // Settlement Bank Accounts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = RoyalPurple)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Settlement Bank Accounts", style = MaterialTheme.typography.titleMedium)
                }
                Button(
                    onClick = { showAddBank = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                    modifier = Modifier.testTag("add_bank_account_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Bank")
                }
            }
        }

        items(bankAccounts, key = { it.id }) { bank ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (bank.defaultSettlement) GoldAccent else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bank.bankName.ifBlank { bank.providerName }, style = MaterialTheme.typography.titleSmall, color = DeepPurple)
                            Text("${bank.accountHolderName} • ${bank.accountNumberMasked}", style = MaterialTheme.typography.bodySmall)
                            Text("Code: ${bank.bankCode} • ${bank.currency} • ${bank.accountType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (bank.defaultSettlement) {
                            StatusPill("DEFAULT", ChampagneGold, DeepPurple)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            label = if (bank.verified) "Verified Account" else "Pending Verification",
                            containerColor = if (bank.verified) SuccessContainer else WarningContainer,
                            contentColor = if (bank.verified) SuccessGreen else WarningAmber
                        )
                        if (!bank.verified) {
                            OutlinedButton(onClick = { onSaveFinancialConfig(bank.copy(verified = true)) }) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Verify Account")
                            }
                        }
                        if (!bank.defaultSettlement) {
                            OutlinedButton(onClick = {
                                bankAccounts.filter { it.defaultSettlement }.forEach { prev ->
                                    onSaveFinancialConfig(prev.copy(defaultSettlement = false))
                                }
                                onSaveFinancialConfig(bank.copy(defaultSettlement = true))
                            }) {
                                Text("Set Default")
                            }
                        }
                    }
                }
            }
        }

        // Payment Gateways
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = RoyalPurple)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Payment Gateways (Paystack, Flutterwave, Stripe)", style = MaterialTheme.typography.titleMedium)
            }
        }

        items(gateways, key = { it.id }) { gw ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(gw.providerName, style = MaterialTheme.typography.titleMedium, color = DeepPurple)
                            Text("Key: ${gw.publicKeyPreview.ifBlank { "pk_test_configured" }}", style = MonoNumericStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize))
                        }
                        Switch(
                            checked = gw.enabled,
                            onCheckedChange = { onSaveFinancialConfig(gw.copy(enabled = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = RoyalPurple)
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        gw.supportedMethods.forEach { method ->
                            StatusPill(method, LightPink, DeepPurple)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (gw.sandboxMode) "Sandbox Test Mode" else "Live Production Mode",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (gw.sandboxMode) WarningAmber else SuccessGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = !gw.sandboxMode,
                                onCheckedChange = { isLive -> onSaveFinancialConfig(gw.copy(sandboxMode = !isLive)) },
                                colors = SwitchDefaults.colors(checkedTrackColor = SuccessGreen)
                            )
                        }
                        OutlinedButton(onClick = {
                            keyPreviewInput = gw.publicKeyPreview
                            editingGateway = gw
                        }) {
                            Text("Configure Key")
                        }
                    }
                }
            }
        }

        // Payment Ledger
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Transaction Ledger & Reconciliation (${paymentRecords.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (paymentRecords.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "No Payment Records Yet",
                    message = "Customer checkouts automatically log tokenized payment ledger entries here."
                )
            }
        } else {
            items(paymentRecords, key = { it.id }) { pay ->
                val matchingOrder = orders.firstOrNull { it.id == pay.orderId || it.orderReference == pay.orderReference }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${pay.orderReference} • ${pay.gateway}", style = MaterialTheme.typography.titleSmall)
                            Text("${pay.transactionRef} • ${pay.settlementStatus}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            StatusPill(
                                label = pay.status,
                                containerColor = when (pay.status) {
                                    "VERIFIED" -> SuccessContainer
                                    "REFUNDED" -> ErrorContainer
                                    else -> WarningContainer
                                },
                                contentColor = when (pay.status) {
                                    "VERIFIED" -> SuccessGreen
                                    "REFUNDED" -> ErrorCrimson
                                    else -> WarningAmber
                                },
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatCurrency(pay.amountKobo, pay.currency), style = MonoNumericStyle, color = DeepPurple)
                            if (pay.status == "VERIFIED" && matchingOrder != null && matchingOrder.paymentStatus != PaymentStatus.REFUNDED.name) {
                                TextButton(onClick = { refundTargetOrder = matchingOrder }) {
                                    Text("Refund", color = ErrorCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminBranchesStaffTab(
    branches: List<Branch>,
    staffAccounts: List<StaffAccount>,
    customers: List<UserProfile>,
    onSaveBranch: (Branch) -> Unit,
    onSaveStaff: (StaffAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddBranch by remember { mutableStateOf(false) }
    var bName by remember { mutableStateOf("") }
    var bCity by remember { mutableStateOf("Lagos") }
    var bAddress by remember { mutableStateOf("") }
    var bPhone by remember { mutableStateOf("+234 800 769 2582") }
    var bDeliveryFeeNgn by remember { mutableStateOf("1500") }

    var showAddStaff by remember { mutableStateOf(false) }
    var sName by remember { mutableStateOf("") }
    var sEmail by remember { mutableStateOf("") }
    var sPhone by remember { mutableStateOf("") }
    var sRole by remember { mutableStateOf(UserRole.ORDER_MANAGER) }
    var sBranch by remember(branches) { mutableStateOf(branches.firstOrNull()) }

    if (showAddBranch) {
        AlertDialog(
            onDismissRequest = { showAddBranch = false },
            title = { Text("Add Restaurant Branch") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bName, onValueChange = { bName = it }, label = { Text("Branch Name") })
                    OutlinedTextField(value = bCity, onValueChange = { bCity = it }, label = { Text("City") })
                    OutlinedTextField(value = bAddress, onValueChange = { bAddress = it }, label = { Text("Street Address") })
                    OutlinedTextField(value = bPhone, onValueChange = { bPhone = it }, label = { Text("Phone") })
                    OutlinedTextField(value = bDeliveryFeeNgn, onValueChange = { bDeliveryFeeNgn = it }, label = { Text("Delivery Fee (NGN)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (bName.isNotBlank()) {
                        onSaveBranch(
                            Branch(
                                name = bName.trim(),
                                city = bCity.trim().ifBlank { "Lagos" },
                                address = bAddress.trim().ifBlank { "1 Royal Way" },
                                phone = bPhone.trim(),
                                deliveryFeeKobo = (bDeliveryFeeNgn.toLongOrNull() ?: 1500L) * 100L,
                                minOrderKobo = 300000L,
                                estimatedMinutes = 35L,
                                active = true
                            )
                        )
                    }
                    bName = ""
                    bAddress = ""
                    showAddBranch = false
                }) { Text("Save Branch") }
            },
            dismissButton = { TextButton(onClick = { showAddBranch = false }) { Text("Cancel") } }
        )
    }

    if (showAddStaff) {
        AlertDialog(
            onDismissRequest = { showAddStaff = false },
            title = { Text("Create Staff Role & Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("Full Name") })
                    OutlinedTextField(value = sEmail, onValueChange = { sEmail = it }, label = { Text("Work Email") })
                    OutlinedTextField(value = sPhone, onValueChange = { sPhone = it }, label = { Text("Phone Number") })
                    Text("Assign RBAC Role:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        UserRole.entries.filter { it != UserRole.CUSTOMER }.forEach { role ->
                            FilterChip(
                                selected = sRole == role,
                                onClick = { sRole = role },
                                label = { Text(role.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalPurple, selectedLabelColor = Color.White)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (sName.isNotBlank() && sEmail.isNotBlank()) {
                        val defaultPerms = when (sRole) {
                            UserRole.SUPER_ADMIN -> listOf("ALL_ACCESS")
                            UserRole.RESTAURANT_OWNER -> listOf("FINANCE", "BRANCHES", "MENU", "ORDERS", "STAFF")
                            UserRole.BRANCH_MANAGER -> listOf("BRANCH_OPS", "MENU", "QR_TABLES", "INVENTORY")
                            UserRole.ORDER_MANAGER -> listOf("ORDERS", "DISPATCH")
                            UserRole.KITCHEN_STAFF -> listOf("KDS_VIEW", "KDS_PREP")
                            UserRole.CASHIER -> listOf("POS", "RECEIPTS")
                            UserRole.DELIVERY_PERSONNEL -> listOf("DELIVERY_UPDATES")
                            UserRole.CUSTOMER -> emptyList()
                        }
                        onSaveStaff(
                            StaffAccount(
                                name = sName.trim(),
                                email = sEmail.trim(),
                                phone = sPhone.trim(),
                                role = sRole.name,
                                branchId = sBranch?.id ?: "branch_vi",
                                branchName = sBranch?.name ?: "Victoria Island Flagship",
                                permissions = defaultPerms,
                                active = true
                            )
                        )
                    }
                    sName = ""
                    sEmail = ""
                    sPhone = ""
                    showAddStaff = false
                }) { Text("Create Staff") }
            },
            dismissButton = { TextButton(onClick = { showAddStaff = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = RoyalPurple)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Branches (${branches.size})", style = MaterialTheme.typography.headlineSmall, color = DeepPurple)
                }
                Button(onClick = { showAddBranch = true }, colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)) {
                    Text("+ Branch")
                }
            }
        }

        items(branches, key = { it.id }) { branch ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(branch.name, style = MaterialTheme.typography.titleMedium, color = DeepPurple)
                        Text("${branch.address}, ${branch.city}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Delivery: ${formatCurrency(branch.deliveryFeeKobo)} • Min: ${formatCurrency(branch.minOrderKobo)} • ETA ${branch.estimatedMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = branch.active,
                        onCheckedChange = { onSaveBranch(branch.copy(active = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = RoyalPurple)
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = RoyalPurple)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Staff & RBAC (${staffAccounts.size})", style = MaterialTheme.typography.headlineSmall, color = DeepPurple)
                }
                Button(onClick = { showAddStaff = true }, colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)) {
                    Text("+ Staff")
                }
            }
        }

        items(staffAccounts, key = { it.id }) { staff ->
            val roleEnum = UserRole.fromRaw(staff.role)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(staff.name, style = MaterialTheme.typography.titleSmall)
                            Text("${staff.email} • ${staff.branchName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = staff.active,
                            onCheckedChange = { onSaveStaff(staff.copy(active = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = RoyalPurple)
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(roleEnum.label, LightPurple, DeepPurple)
                        staff.permissions.forEach { perm ->
                            StatusPill(perm, LightPink, DeepPurple)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Registered Customer Accounts (${customers.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(customers.take(20), key = { it.id }) { cust ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cust.displayName.ifBlank { "Royal Guest" }, style = MaterialTheme.typography.titleSmall)
                        Text(cust.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        StatusPill(UserRole.fromRaw(cust.role).label, LightPurple, DeepPurple)
                        Text("${cust.loyaltyPoints} pts", style = MonoNumericStyle, color = DeepPurple)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminReviewsAuditSettingsTab(
    settings: SystemSettings,
    reviews: List<Review>,
    auditLogs: List<AuditLog>,
    onUpdateSettings: (SystemSettings) -> Unit,
    onReplyToReview: (String, String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nameInput by remember(settings) { mutableStateOf(settings.restaurantName) }
    var taglineInput by remember(settings) { mutableStateOf(settings.tagline) }
    var logoKeyInput by remember(settings) { mutableStateOf(settings.logoKey.ifBlank { "emblem" }) }
    var logoUrlInput by remember(settings) { mutableStateOf(settings.logoUrl) }
    var logoPickError by remember { mutableStateOf<String?>(null) }

    var phoneInput by remember(settings) { mutableStateOf(settings.contactPhone) }
    var taxInput by remember(settings) { mutableStateOf(settings.taxRatePercent.toString()) }
    var serviceInput by remember(settings) { mutableStateOf(settings.serviceChargePercent.toString()) }
    var autoAccept by remember(settings) { mutableStateOf(settings.autoAcceptOrders) }
    var smsEnabled by remember(settings) { mutableStateOf(settings.smsEnabled) }
    var emailEnabled by remember(settings) { mutableStateOf(settings.emailEnabled) }
    var whatsappEnabled by remember(settings) { mutableStateOf(settings.whatsappEnabled) }

    var replyTarget by remember { mutableStateOf<Review?>(null) }
    var replyText by remember { mutableStateOf("") }

    val pickLogoMedia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = encodeLogoUriToDataUrl(context, uri)
                if (encoded != null) {
                    logoUrlInput = encoded
                    logoPickError = null
                } else {
                    logoPickError = "Unable to process selected image. Please try a smaller photo."
                }
            }
        }
    }

    if (replyTarget != null) {
        AlertDialog(
            onDismissRequest = { replyTarget = null },
            title = { Text("Reply to ${replyTarget?.authorName}") },
            text = {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("Official Management Response") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    replyTarget?.let { onReplyToReview(it.id, replyText, true) }
                    replyText = ""
                    replyTarget = null
                }) { Text("Post & Approve") }
            },
            dismissButton = { TextButton(onClick = { replyTarget = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // App Name & Brand Logo Customization
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = GoldAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text("App Name & Brand Logo", style = MaterialTheme.typography.headlineSmall, color = DeepPurple)
            }
        }
        item {
            val previewName = nameInput.trim().ifBlank { "Royal Table" }
            val hasUploadedPhoto = logoUrlInput.startsWith("data:image", ignoreCase = true)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Live Brand Preview
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LightPurple.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, ChampagneGold)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = DeepPurple,
                                border = BorderStroke(2.dp, GoldAccent),
                                modifier = Modifier.size(56.dp)
                            ) {
                                BrandLogo(
                                    logoKey = logoKeyInput,
                                    logoUrl = logoUrlInput,
                                    contentDescription = "$previewName logo preview",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Live Brand Preview", style = MaterialTheme.typography.labelSmall, color = RoyalPurple, fontWeight = FontWeight.Bold)
                                Text(
                                    text = previewName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DeepPurple,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (taglineInput.isNotBlank()) {
                                    Text(
                                        text = taglineInput,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("App / Restaurant Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_app_name_input")
                    )

                    Text("Built-in Logo Presets", style = MaterialTheme.typography.labelMedium, color = DeepPurple, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BrandLogoPreset.entries, key = { it.key }) { preset ->
                            val selected = logoUrlInput.isBlank() && logoKeyInput.equals(preset.key, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) LightPurple else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) RoyalPurple else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clickable {
                                        logoKeyInput = preset.key
                                        logoUrlInput = ""
                                        logoPickError = null
                                    }
                                    .testTag("admin_logo_preset_${preset.key}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    BrandLogo(
                                        logoKey = preset.key,
                                        logoUrl = "",
                                        contentDescription = preset.label,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) DeepPurple else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            pickLogoMedia.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_pick_logo_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload Logo Photo from Gallery")
                    }

                    if (hasUploadedPhoto) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SuccessContainer,
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Custom uploaded photo active",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(
                                    onClick = { logoUrlInput = "" },
                                    modifier = Modifier.testTag("admin_clear_uploaded_logo_button")
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = logoUrlInput,
                            onValueChange = {
                                logoUrlInput = it
                                logoPickError = null
                            },
                            label = { Text("Custom Logo HTTPS URL (optional)") },
                            placeholder = { Text("https://example.com/logo.png") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_logo_url_input")
                        )
                    }

                    if (!logoPickError.isNullOrBlank()) {
                        Text(
                            text = logoPickError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorCrimson
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                nameInput = "Royal Table"
                                logoKeyInput = "emblem"
                                logoUrlInput = ""
                                logoPickError = null
                                onUpdateSettings(
                                    settings.copy(
                                        restaurantName = "Royal Table",
                                        logoKey = "emblem",
                                        logoUrl = ""
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_reset_branding_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Default")
                        }
                        Button(
                            onClick = {
                                onUpdateSettings(
                                    settings.copy(
                                        restaurantName = previewName,
                                        tagline = taglineInput.trim(),
                                        logoKey = logoKeyInput.ifBlank { "emblem" },
                                        logoUrl = logoUrlInput.trim()
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("admin_save_branding_button")
                        ) {
                            Text("Apply Name & Logo", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Global Restaurant System Settings
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = RoyalPurple)
                Spacer(modifier = Modifier.width(8.dp))
                Text("System Configuration & Notifications", style = MaterialTheme.typography.headlineSmall, color = DeepPurple)
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Brand Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = taglineInput, onValueChange = { taglineInput = it }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phoneInput, onValueChange = { phoneInput = it }, label = { Text("Concierge Phone") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = taxInput, onValueChange = { taxInput = it }, label = { Text("VAT %") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = serviceInput, onValueChange = { serviceInput = it }, label = { Text("Service %") }, modifier = Modifier.weight(1f))
                    }
                    ToggleLine("Auto-accept paid online orders", autoAccept) { autoAccept = it }
                    ToggleLine("SMS Order Alerts", smsEnabled) { smsEnabled = it }
                    ToggleLine("Email Digital Receipts", emailEnabled) { emailEnabled = it }
                    ToggleLine("WhatsApp Dispatch Updates", whatsappEnabled) { whatsappEnabled = it }

                    Button(
                        onClick = {
                            onUpdateSettings(
                                settings.copy(
                                    restaurantName = nameInput.trim().ifBlank { "Royal Table" },
                                    tagline = taglineInput.trim(),
                                    contactPhone = phoneInput.trim(),
                                    logoKey = logoKeyInput.ifBlank { "emblem" },
                                    logoUrl = logoUrlInput.trim(),
                                    taxRatePercent = taxInput.toDoubleOrNull() ?: 7.5,
                                    serviceChargePercent = serviceInput.toDoubleOrNull() ?: 5.0,
                                    autoAcceptOrders = autoAccept,
                                    smsEnabled = smsEnabled,
                                    emailEnabled = emailEnabled,
                                    whatsappEnabled = whatsappEnabled
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_system_settings_button")
                    ) {
                        Text("Save System Configuration", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Guest Reviews & Moderation
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.RateReview, contentDescription = null, tint = GoldAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guest Reviews & Moderation (${reviews.size})", style = MaterialTheme.typography.titleLarge)
            }
        }
        if (reviews.isEmpty()) {
            item {
                Text("Customer dish ratings and feedback appear here for moderation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(reviews, key = { it.id }) { rev ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${rev.menuItemName} • ★${rev.rating}", style = MaterialTheme.typography.titleSmall, color = DeepPurple)
                            StatusPill(if (rev.moderated) "Moderated" else "Published", LightPink, DeepPurple)
                        }
                        Text("${rev.authorName}: ${rev.comment}", style = MaterialTheme.typography.bodySmall)
                        if (rev.adminReply.isNotBlank()) {
                            Text("Reply: ${rev.adminReply}", style = MaterialTheme.typography.labelSmall, color = RoyalPurple)
                        }
                        OutlinedButton(onClick = {
                            replyText = rev.adminReply
                            replyTarget = rev
                        }) {
                            Text(if (rev.adminReply.isBlank()) "Reply / Moderate" else "Edit Reply")
                        }
                    }
                }
            }
        }

        // Immutable Audit Trail
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = RoyalPurple)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Security & Operations Audit Log (${auditLogs.size})", style = MaterialTheme.typography.titleLarge)
            }
        }
        if (auditLogs.isEmpty()) {
            item {
                Text("Administrative changes, refunds, and order transitions are permanently logged here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(auditLogs.take(25), key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LightPurple.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.action, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = DeepPurple)
                            Text(log.targetCollection, style = MaterialTheme.typography.labelSmall, color = RoyalPurple)
                        }
                        Text(log.summary, style = MaterialTheme.typography.bodySmall)
                        Text("Actor: ${log.actorEmail.ifBlank { log.actorUid }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleLine(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = RoyalPurple)
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
}
