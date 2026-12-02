package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BrandLogoPreset
import com.example.model.UiState
import com.example.ui.components.BrandLogo
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightPurple
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.AdminSettingsViewModel

@Composable
fun AdminSettingsScreen(
    viewModel: AdminSettingsViewModel,
    onNavigateBack: (() -> Unit)? = null,
    showTopBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }

    val context = LocalContext.current
    val isAuthorizedAdmin by viewModel.isAuthorizedAdmin.collectAsStateWithLifecycle()
    val isCheckingAdmin by viewModel.isCheckingAdmin.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(formState.statusMessage) {
        val msg = formState.statusMessage ?: return@LaunchedEffect
        if (showTopBar) {
            snackbarHostState.showSnackbar(msg)
        }
    }

    val pickLogoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onUploadLogoFromUri(context, uri)
        }
    }

    val screenContent: @Composable (PaddingValues) -> Unit = { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                isCheckingAdmin || (settingsState is UiState.Loading && !formState.hasInitializedFromRemote) -> {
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
                                text = "Verifying administrator permissions...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                !isAuthorizedAdmin -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.widthIn(max = 520.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            EmptyStatePanel(
                                title = "Administrator Access Required",
                                message = "Only verified administrators can update the restaurant name and brand logo in Firestore.",
                                icon = Icons.Rounded.Lock
                            )
                            if (onNavigateBack != null) {
                                OutlinedButton(
                                    onClick = onNavigateBack,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("admin_settings_unauthorized_back")
                                ) {
                                    Text("Return")
                                }
                            }
                        }
                    }
                }

                else -> {
                    val previewName = formState.restaurantName.trim().ifBlank { "E's Place Savory Meals" }
                    val hasUploadedPhoto = formState.logoUrl.startsWith("data:image", ignoreCase = true)

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (settingsState is UiState.Error) {
                            item {
                                val errMsg = (settingsState as UiState.Error).message
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ErrorContainer,
                                    border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = ErrorCrimson
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = errMsg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ErrorCrimson
                                        )
                                    }
                                }
                            }
                        }

                        // Live Brand Showcase Card
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                shadowElevation = 4.dp,
                                border = BorderStroke(1.5.dp, ChampagneGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(DeepPurple, RoyalPurple)
                                            )
                                        )
                                        .padding(18.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = DeepPurple,
                                            border = BorderStroke(2.5.dp, GoldAccent),
                                            modifier = Modifier.size(72.dp)
                                        ) {
                                            BrandLogo(
                                                logoKey = formState.logoKey,
                                                logoUrl = formState.logoUrl,
                                                contentDescription = "$previewName brand logo preview",
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                                    .testTag("admin_settings_logo_preview")
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                StatusPill(
                                                    label = "LIVE BRAND PREVIEW",
                                                    containerColor = GoldAccent,
                                                    contentColor = DeepPurple
                                                )
                                                if (formState.hasLocalEdits) {
                                                    StatusPill(
                                                        label = "Unsaved",
                                                        containerColor = LightPink,
                                                        contentColor = DeepPurple
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = previewName,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("admin_settings_name_preview")
                                            )
                                            if (formState.tagline.isNotBlank()) {
                                                Text(
                                                    text = formState.tagline,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ChampagneGold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Restaurant Name & Tagline Card
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = RoyalPurple)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Restaurant Identity",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = DeepPurple,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    OutlinedTextField(
                                        value = formState.restaurantName,
                                        onValueChange = viewModel::onRestaurantNameChange,
                                        label = { Text("Restaurant / App Name") },
                                        supportingText = {
                                            Text("${formState.restaurantName.trim().length}/100 characters (min 2)")
                                        },
                                        singleLine = true,
                                        isError = formState.restaurantName.trim().length < 2,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_settings_name_input")
                                    )

                                    OutlinedTextField(
                                        value = formState.tagline,
                                        onValueChange = viewModel::onTaglineChange,
                                        label = { Text("Brand Tagline") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_settings_tagline_input")
                                    )
                                }
                            }
                        }

                        // Logo Upload & Presets Card
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = GoldAccent)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Brand Logo",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = DeepPurple,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            pickLogoLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !formState.isProcessingLogo && !formState.isSaving,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("admin_settings_upload_logo_button")
                                    ) {
                                        if (formState.isProcessingLogo) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = RoyalPurple
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Processing Logo...")
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoLibrary,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Upload New Brand Logo")
                                        }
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
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    BrandLogo(
                                                        logoKey = formState.logoKey,
                                                        logoUrl = formState.logoUrl,
                                                        contentDescription = "Uploaded logo thumbnail",
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(CircleShape)
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = "Custom uploaded logo active",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = SuccessGreen,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                TextButton(
                                                    onClick = viewModel::onClearUploadedLogo,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("admin_settings_clear_logo_button")
                                                ) {
                                                    Text("Clear")
                                                }
                                            }
                                        }
                                    } else {
                                        OutlinedTextField(
                                            value = formState.logoUrl,
                                            onValueChange = viewModel::onCustomLogoUrlChange,
                                            label = { Text("Or enter HTTPS Logo URL") },
                                            placeholder = { Text("https://example.com/logo.png") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("admin_settings_logo_url_input")
                                        )
                                    }

                                    Text(
                                        text = "Built-in Culinary Emblems",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeepPurple,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(BrandLogoPreset.entries, key = { it.key }) { preset ->
                                            val selected = formState.logoUrl.isBlank() &&
                                                formState.logoKey.equals(preset.key, ignoreCase = true)
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (selected) LightPurple else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) RoyalPurple else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { viewModel.onSelectPresetLogo(preset.key) }
                                                    .testTag("admin_settings_preset_${preset.key}")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                                    Spacer(modifier = Modifier.height(6.dp))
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
                                }
                            }
                        }

                        // Status / Error Feedback
                        item {
                            AnimatedVisibility(visible = !formState.errorMessage.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ErrorContainer,
                                    border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ErrorCrimson)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = formState.errorMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ErrorCrimson,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = !formState.statusMessage.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SuccessContainer,
                                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = formState.statusMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SuccessGreen,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // Action Buttons
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.resetToDefaults(context) },
                                    enabled = !formState.isSaving && !formState.isProcessingLogo,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("admin_settings_reset_button")
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reset Default")
                                }
                                Button(
                                    onClick = { viewModel.saveSettings(context) },
                                    enabled = !formState.isSaving && !formState.isProcessingLogo,
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(50.dp)
                                        .testTag("admin_settings_save_button")
                                ) {
                                    if (formState.isSaving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Saving...", fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save Preferences", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (showTopBar) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
            topBar = {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (onNavigateBack != null) {
                                IconButton(
                                    onClick = onNavigateBack,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_settings_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back",
                                        tint = Color.White
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Brand & Logo Settings",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Synced via Firestore",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GoldAccent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = DeepPurple,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Admin",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurple
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.navigationBarsPadding()) {
                screenContent(innerPadding)
            }
        }
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            screenContent(PaddingValues(0.dp))
        }
    }
}
