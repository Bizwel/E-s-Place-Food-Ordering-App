package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BrandBrandingCache
import com.example.data.DemoSeedData
import com.example.data.RoyalTableRepository
import com.example.data.encodeLogoUriToDataUrl
import com.example.model.SystemSettings
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminSettingsFormState(
    val restaurantName: String = "E's Place Savory Meals",
    val tagline: String = "Authentic Nigerian & Continental Fine Dining",
    val logoKey: String = "emblem",
    val logoUrl: String = "",
    val isProcessingLogo: Boolean = false,
    val isSaving: Boolean = false,
    val hasInitializedFromRemote: Boolean = false,
    val hasLocalEdits: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class AdminSettingsViewModel(
    private val repository: RoyalTableRepository,
    val currentUserId: String,
    val userEmail: String,
    val isEmailVerified: Boolean
) : ViewModel() {

    val isBootstrapAdmin: Boolean =
        isEmailVerified && RoyalTableRepository.isBootstrapAdminEmail(userEmail)

    private val _isAuthorizedAdmin = MutableStateFlow(isBootstrapAdmin)
    val isAuthorizedAdmin: StateFlow<Boolean> = _isAuthorizedAdmin.asStateFlow()

    private val _isCheckingAdmin = MutableStateFlow(!isBootstrapAdmin)
    val isCheckingAdmin: StateFlow<Boolean> = _isCheckingAdmin.asStateFlow()

    private val _formState = MutableStateFlow(AdminSettingsFormState())
    val formState: StateFlow<AdminSettingsFormState> = _formState.asStateFlow()

    private var latestRemoteSettings: SystemSettings = DemoSeedData.defaultSettings

    val settingsState: StateFlow<UiState<SystemSettings>> = repository.observeSystemSettings()
        .map { remote -> remote ?: DemoSeedData.defaultSettings }
        .onEach { resolved ->
            latestRemoteSettings = resolved
            _formState.update { current ->
                if (!current.hasInitializedFromRemote || !current.hasLocalEdits) {
                    current.copy(
                        restaurantName = resolved.restaurantName.ifBlank { "E's Place Savory Meals" },
                        tagline = resolved.tagline,
                        logoKey = resolved.logoKey.ifBlank { "emblem" },
                        logoUrl = resolved.logoUrl,
                        hasInitializedFromRemote = true
                    )
                } else {
                    current
                }
            }
        }
        .map<SystemSettings, UiState<SystemSettings>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: "Unable to load restaurant settings from Firestore."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        verifyAdminAccess()
    }

    private fun verifyAdminAccess() {
        if (currentUserId.isBlank()) {
            _isAuthorizedAdmin.value = false
            _isCheckingAdmin.value = false
            return
        }
        if (isBootstrapAdmin) {
            _isAuthorizedAdmin.value = true
            _isCheckingAdmin.value = false
            return
        }
        viewModelScope.launch {
            _isCheckingAdmin.value = true
            _isAuthorizedAdmin.value = repository.isAdminAccount(currentUserId)
            _isCheckingAdmin.value = false
        }
    }

    fun onRestaurantNameChange(value: String) {
        _formState.update {
            it.copy(
                restaurantName = value.take(100),
                hasLocalEdits = true,
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    fun onTaglineChange(value: String) {
        _formState.update {
            it.copy(
                tagline = value.take(160),
                hasLocalEdits = true,
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    fun onSelectPresetLogo(logoKey: String) {
        _formState.update {
            it.copy(
                logoKey = logoKey.ifBlank { "emblem" },
                logoUrl = "",
                hasLocalEdits = true,
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    fun onCustomLogoUrlChange(url: String) {
        _formState.update {
            it.copy(
                logoUrl = url,
                hasLocalEdits = true,
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    fun onClearUploadedLogo() {
        _formState.update {
            it.copy(
                logoUrl = "",
                hasLocalEdits = true,
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    fun onUploadLogoFromUri(context: Context, uri: Uri) {
        if (_formState.value.isProcessingLogo || _formState.value.isSaving) return
        viewModelScope.launch {
            _formState.update {
                it.copy(
                    isProcessingLogo = true,
                    errorMessage = null,
                    statusMessage = null
                )
            }
            val encoded = encodeLogoUriToDataUrl(context, uri)
            if (encoded != null) {
                _formState.update {
                    it.copy(
                        logoUrl = encoded,
                        isProcessingLogo = false,
                        hasLocalEdits = true,
                        statusMessage = "Logo image ready. Tap Save Changes to publish."
                    )
                }
            } else {
                _formState.update {
                    it.copy(
                        isProcessingLogo = false,
                        errorMessage = "Could not process the selected image. Please choose a smaller photo."
                    )
                }
            }
        }
    }

    fun saveSettings(context: Context) {
        if (!_isAuthorizedAdmin.value) {
            _formState.update {
                it.copy(errorMessage = "Only authenticated administrators can update restaurant settings.")
            }
            return
        }
        val current = _formState.value
        if (current.isSaving || current.isProcessingLogo) return

        val cleanedName = current.restaurantName.trim()
        if (cleanedName.length < 2 || cleanedName.length > 100) {
            _formState.update {
                it.copy(errorMessage = "Restaurant name must be between 2 and 100 characters.")
            }
            return
        }

        val cleanedLogoUrl = current.logoUrl.trim()
        val isDataUrl = cleanedLogoUrl.startsWith("data:image/", ignoreCase = true)
        val isHttpUrl = cleanedLogoUrl.startsWith("https://", ignoreCase = true) ||
            cleanedLogoUrl.startsWith("http://", ignoreCase = true)
        if (cleanedLogoUrl.isNotEmpty() && !isDataUrl && !isHttpUrl) {
            _formState.update {
                it.copy(errorMessage = "Logo URL must start with https:// or http://, or upload a photo.")
            }
            return
        }
        if (cleanedLogoUrl.length > 65000) {
            _formState.update {
                it.copy(errorMessage = "Logo payload exceeds maximum allowed size (65 KB).")
            }
            return
        }

        val cleanedLogoKey = current.logoKey.ifBlank { "emblem" }
        val cleanedTagline = current.tagline.trim()

        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            val updated = latestRemoteSettings.copy(
                restaurantName = cleanedName,
                tagline = cleanedTagline,
                logoKey = cleanedLogoKey,
                logoUrl = cleanedLogoUrl
            )
            val result = repository.updateSystemSettings(updated)
            if (result.isSuccess) {
                BrandBrandingCache.save(
                    context = context,
                    appName = cleanedName,
                    logoKey = cleanedLogoKey,
                    logoUrl = cleanedLogoUrl
                )
                _formState.update {
                    it.copy(
                        restaurantName = cleanedName,
                        tagline = cleanedTagline,
                        logoKey = cleanedLogoKey,
                        logoUrl = cleanedLogoUrl,
                        isSaving = false,
                        hasLocalEdits = false,
                        statusMessage = "Restaurant name and logo saved to Firestore."
                    )
                }
            } else {
                _formState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = result.exceptionOrNull()?.localizedMessage
                            ?: "Unable to save settings. Verify administrator permissions."
                    )
                }
            }
        }
    }

    fun resetToDefaults(context: Context) {
        if (!_isAuthorizedAdmin.value) {
            _formState.update {
                it.copy(errorMessage = "Only authenticated administrators can reset brand defaults.")
            }
            return
        }
        if (_formState.value.isSaving || _formState.value.isProcessingLogo) return

        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            val defaults = latestRemoteSettings.copy(
                restaurantName = "E's Place Savory Meals",
                tagline = DemoSeedData.defaultSettings.tagline,
                logoKey = "emblem",
                logoUrl = ""
            )
            val result = repository.updateSystemSettings(defaults)
            if (result.isSuccess) {
                BrandBrandingCache.save(
                    context = context,
                    appName = defaults.restaurantName,
                    logoKey = defaults.logoKey,
                    logoUrl = defaults.logoUrl
                )
                _formState.update {
                    it.copy(
                        restaurantName = defaults.restaurantName,
                        tagline = defaults.tagline,
                        logoKey = defaults.logoKey,
                        logoUrl = defaults.logoUrl,
                        isSaving = false,
                        hasLocalEdits = false,
                        statusMessage = "Restored default E's Place Savory Meals branding."
                    )
                }
            } else {
                _formState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Failed to reset defaults."
                    )
                }
            }
        }
    }

    fun clearMessages() {
        _formState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
