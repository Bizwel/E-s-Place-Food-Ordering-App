package com.example.ui.customer

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.QrScanOutcome
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.OrderType
import com.example.model.RestaurantTable
import com.example.model.formatCurrency
import com.example.ui.components.OrderStatusChip
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightPurple
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.ActiveTableSession
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrScannerScreen(
    tables: List<RestaurantTable>,
    activeTableSession: ActiveTableSession?,
    customerOrders: List<Order>,
    onProcessQrCode: (String) -> QrScanOutcome,
    onRequestTableBill: (String) -> Unit,
    onOpenMenuForTable: () -> Unit,
    onTrackOrderRef: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraEnabled by remember { mutableStateOf(false) }
    var manualCode by remember { mutableStateOf("") }
    var scanError by remember { mutableStateOf<String?>(null) }
    var scanSuccessMessage by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        cameraEnabled = granted
        if (!granted) {
            scanError = "Camera permission denied. Use manual QR code entry below."
        }
    }

    fun evaluateCode(raw: String) {
        scanError = null
        when (val result = onProcessQrCode(raw)) {
            is QrScanOutcome.TableSession -> {
                cameraEnabled = false
                scanSuccessMessage = "Connected to Table ${result.tableNumber} (${result.branchId}). Ready to order!"
            }
            is QrScanOutcome.MenuShortcut -> {
                cameraEnabled = false
                scanSuccessMessage = "Loaded digital menu for branch ${result.branchId}."
                onOpenMenuForTable()
            }
            is QrScanOutcome.PromoCode -> {
                cameraEnabled = false
                scanSuccessMessage = "Promo code ${result.code} applied to your cart!"
            }
            is QrScanOutcome.OrderTracking -> {
                cameraEnabled = false
                scanSuccessMessage = "Tracking order ${result.orderRef}"
                onTrackOrderRef(result.orderRef)
            }
            is QrScanOutcome.Invalid -> {
                scanError = result.reason
            }
        }
    }

    val activeTableOrders = remember(customerOrders, activeTableSession) {
        if (activeTableSession == null) emptyList()
        else customerOrders.filter {
            it.orderType == OrderType.DINE_IN.name &&
                it.tableNumber.equals(activeTableSession.tableNumber, ignoreCase = true) &&
                !OrderStatus.fromRaw(it.status).isTerminal
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("QR Table Ordering & Scanner", style = MaterialTheme.typography.headlineMedium, color = DeepPurple)
            Text(
                "Scan your table tent QR code to order directly from your seat, apply promo QRs, or track orders.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Active Table Session Card
        if (activeTableSession != null) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = LightPink),
                    border = BorderStroke(1.5.dp, GoldAccent)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.TableRestaurant, contentDescription = null, tint = DeepPurple)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    "Seated at Table ${activeTableSession.tableNumber}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DeepPurple
                                )
                                Text(
                                    activeTableSession.branchName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenMenuForTable,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.RestaurantMenu, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Food to Table")
                            }
                        }

                        if (activeTableOrders.isNotEmpty()) {
                            Text("Active Table Orders", style = MaterialTheme.typography.titleSmall, color = DeepPurple)
                            activeTableOrders.forEach { ord ->
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(ord.orderReference, style = MaterialTheme.typography.titleSmall)
                                            Text(formatCurrency(ord.totalKobo), style = MaterialTheme.typography.bodySmall)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            OrderStatusChip(OrderStatus.fromRaw(ord.status))
                                        }
                                        OutlinedButton(
                                            onClick = { onRequestTableBill(ord.id) },
                                            enabled = !ord.billRequested
                                        ) {
                                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (ord.billRequested) "Bill Requested" else "Request Bill")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Camera Scanner Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (cameraEnabled && hasCameraPermission) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            CameraQrPreview(
                                onQrDetected = { code -> evaluateCode(code) }
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    "Point camera at E's Place Savory Meals QR Code",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { cameraEnabled = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pause Camera Scanner")
                        }
                    } else {
                        Surface(
                            color = LightPurple.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = null,
                                    tint = RoyalPurple,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Live Camera QR Scanner", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Uses CameraX & ML Kit Vision to scan table, menu, promo, and order tracking codes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        if (hasCameraPermission) {
                                            cameraEnabled = true
                                        } else {
                                            permissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("launch_qr_camera_button")
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (hasCameraPermission) "Start Camera Scanner" else "Enable Camera & Scan")
                                }
                            }
                        }
                    }

                    if (!scanError.isNullOrBlank()) {
                        Surface(color = ErrorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = scanError.orEmpty(),
                                color = ErrorCrimson,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (!scanSuccessMessage.isNullOrBlank()) {
                        Surface(color = SuccessContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(scanSuccessMessage.orEmpty(), color = SuccessGreen, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // Manual QR Code Fallback
                    Text("Manual Code Entry Fallback", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = manualCode,
                            onValueChange = { manualCode = it },
                            placeholder = { Text("e.g. ROYALTABLE:branch_vi:T04") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_qr_input")
                        )
                        Button(
                            onClick = { evaluateCode(manualCode) },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                            modifier = Modifier.testTag("validate_qr_button")
                        ) {
                            Text("Verify")
                        }
                    }

                    // Active Table Quick-Select Pills for Testing/Emulator convenience
                    Text("Quick-Test Active Restaurant QR Codes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tables.filter { it.active }.forEach { tbl ->
                            OutlinedButton(
                                onClick = {
                                    manualCode = tbl.qrCodePayload
                                    evaluateCode(tbl.qrCodePayload)
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("${tbl.tableNumber} • ${tbl.label}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraQrPreview(
    onQrDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    var handled by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val scanner = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )

        val listener = Runnable {
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            val analysis = ImageAnalysis.Builder()
                .setTargetResolution(Size(1280, 720))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analysis.setAnalyzer(executor) { imageProxy ->
                val mediaImage = imageProxy.image
                if (mediaImage != null && !handled) {
                    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                    scanner.process(inputImage)
                        .addOnSuccessListener { barcodes ->
                            val value = barcodes.firstOrNull()?.rawValue
                            if (!value.isNullOrBlank() && !handled) {
                                handled = true
                                onQrDetected(value)
                            }
                        }
                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                } else {
                    imageProxy.close()
                }
            }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            } catch (_: Exception) {
                // Camera binding ignored if hardware absent (e.g. headless emulator)
            }
        }

        cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching { cameraProviderFuture.get().unbindAll() }
            scanner.close()
            executor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}
