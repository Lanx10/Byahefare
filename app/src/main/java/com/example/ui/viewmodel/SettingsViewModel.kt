package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.FareConfigEntity
import com.example.data.local.PassengerCategoryEntity
import com.example.data.local.RouteWithStops
import com.example.data.repository.TransitRepository
import com.example.domain.BackupPreview
import com.example.domain.DiscountType
import com.example.domain.GitHubUpdateChecker
import com.example.domain.GitHubUpdateInfo
import com.example.domain.RoundingMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class SettingsUiState(
    val config: FareConfigEntity = FareConfigEntity(),
    val categories: List<PassengerCategoryEntity> = emptyList(),
    val routes: List<RouteWithStops> = emptyList(),
    val pendingRestorePreview: BackupPreview? = null,
    val isCheckingUpdate: Boolean = false,
    val latestUpdateInfo: GitHubUpdateInfo? = null,
    val updateStatusMessage: String? = null,
    val message: String? = null,
    val errorMessage: String? = null
)

class SettingsViewModel(private val repository: TransitRepository) : ViewModel() {

    private val pendingRestorePreview = MutableStateFlow<BackupPreview?>(null)
    private val isCheckingUpdate = MutableStateFlow(false)
    private val latestUpdateInfo = MutableStateFlow<GitHubUpdateInfo?>(null)
    private val updateStatusMessage = MutableStateFlow<String?>(null)
    private val message = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val updateFlow = combine(
        isCheckingUpdate,
        latestUpdateInfo,
        updateStatusMessage
    ) { checking, info, status ->
        Triple(checking, info, status)
    }

    private val dialogFlow = combine(
        pendingRestorePreview,
        message,
        errorMessage
    ) { preview, msg, err ->
        Triple(preview, msg, err)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.fareConfig,
        repository.passengerCategories,
        repository.allRoutes,
        updateFlow,
        dialogFlow
    ) { config, categories, routes, (checking, updateInfo, updateStatus), (preview, msg, err) ->
        SettingsUiState(
            config = config,
            categories = categories,
            routes = routes,
            pendingRestorePreview = preview,
            isCheckingUpdate = checking,
            latestUpdateInfo = updateInfo,
            updateStatusMessage = updateStatus,
            message = msg,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun saveFareConfig(
        defaultRateText: String,
        minimumFareText: String,
        roundingMethod: RoundingMethod,
        companyName: String,
        ticketPrefix: String,
        ticketFooter: String,
        showBreakdownOnTicket: Boolean,
        githubRepoUrl: String
    ) {
        val defaultRate = defaultRateText.trim().toBigDecimalOrNull()
        val minFare = minimumFareText.trim().toBigDecimalOrNull()
        if (defaultRate == null || defaultRate <= BigDecimal.ZERO) {
            errorMessage.value = "Default ₱/KM rate must be a valid number greater than 0."
            return
        }
        if (minFare == null || minFare < BigDecimal.ZERO) {
            errorMessage.value = "Minimum fare must be 0 or greater."
            return
        }
        viewModelScope.launch {
            repository.saveFareConfig(
                uiState.value.config.copy(
                    defaultPesoPerKm = defaultRate,
                    minimumFare = minFare,
                    roundingMethod = roundingMethod,
                    companyName = companyName,
                    ticketPrefix = ticketPrefix,
                    ticketFooterMessage = ticketFooter,
                    showBreakdownOnTicket = showBreakdownOnTicket,
                    githubRepoUrl = githubRepoUrl
                )
            ).onSuccess {
                message.value = "Fare and ticket configuration saved."
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to save configuration."
            }
        }
    }

    fun fetchGitHubUpdate(repoInput: String) {
        val cleaned = repoInput.trim()
        if (cleaned.isEmpty()) {
            errorMessage.value = "Enter your GitHub repository (e.g. username/byahefare) first."
            return
        }
        viewModelScope.launch {
            isCheckingUpdate.value = true
            updateStatusMessage.value = null
            // Save repo URL locally so the user doesn't have to retype it
            val currentCfg = uiState.value.config
            if (currentCfg.githubRepoUrl != cleaned) {
                repository.saveFareConfig(currentCfg.copy(githubRepoUrl = cleaned))
            }

            GitHubUpdateChecker.fetchLatestRelease(
                rawRepoInput = cleaned,
                currentVersionName = BuildConfig.VERSION_NAME
            ).onSuccess { info ->
                latestUpdateInfo.value = info
                updateStatusMessage.value = if (info.apkDownloadUrl != null) {
                    "Latest release ${info.latestTag} found with APK ready."
                } else {
                    "Latest release ${info.latestTag} found on GitHub."
                }
                message.value = "Fetched latest update from GitHub (${info.latestTag})."
            }.onFailure { ex ->
                latestUpdateInfo.value = null
                val errText = ex.message ?: "Unable to fetch GitHub release."
                updateStatusMessage.value = errText
                errorMessage.value = errText
            }
            isCheckingUpdate.value = false
        }
    }

    fun updateRouteRateOverride(routeWithStops: RouteWithStops, newRateText: String?) {
        val parsed: BigDecimal? = if (newRateText.isNullOrBlank()) {
            null
        } else {
            val v = newRateText.trim().toBigDecimalOrNull()
            if (v == null || v <= BigDecimal.ZERO) {
                errorMessage.value = "Enter a valid positive ₱/KM rate or clear to use default."
                return
            }
            v
        }
        viewModelScope.launch {
            val stops = routeWithStops.orderedStops.map {
                com.example.data.repository.RouteStopDraft(
                    placeId = it.place.placeId,
                    placeName = it.place.placeName,
                    routeKmPosition = it.stop.routeKmPosition
                )
            }
            repository.saveRoute(
                editingRouteId = routeWithStops.route.routeId,
                routeCode = routeWithStops.route.routeCode,
                routeName = routeWithStops.route.routeName,
                pesoPerKmRate = parsed,
                isActive = routeWithStops.route.isActive,
                stops = stops
            ).onSuccess {
                message.value = if (parsed == null) {
                    "${routeWithStops.route.routeName} set to default rate."
                } else {
                    "Updated ${routeWithStops.route.routeName} rate."
                }
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to update route rate."
            }
        }
    }

    fun savePassengerCategory(
        editingId: Long?,
        name: String,
        discountType: DiscountType,
        discountValueText: String,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) {
        val parsedValue = discountValueText.trim().toBigDecimalOrNull()
        if (parsedValue == null || parsedValue < BigDecimal.ZERO) {
            errorMessage.value = "Enter a valid non-negative discount amount."
            return
        }
        if (discountType == DiscountType.PERCENTAGE && parsedValue > BigDecimal("100")) {
            errorMessage.value = "Percentage discount must be between 0 and 100."
            return
        }

        val pct = if (discountType == DiscountType.PERCENTAGE) parsedValue else BigDecimal.ZERO
        val perKm = if (discountType == DiscountType.PESO_PER_KM) parsedValue else BigDecimal.ZERO

        viewModelScope.launch {
            repository.savePassengerCategory(
                editingId = editingId,
                name = name,
                discountType = discountType,
                discountPercent = pct,
                discountPerKm = perKm,
                isActive = isActive
            ).onSuccess {
                message.value = "Passenger category saved."
                onSuccess()
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to save category."
            }
        }
    }

    fun deletePassengerCategory(category: PassengerCategoryEntity) {
        viewModelScope.launch {
            repository.deletePassengerCategory(category)
                .onSuccess { message.value = "Removed category \"${category.name}\"." }
                .onFailure { ex -> errorMessage.value = ex.message ?: "Cannot delete category." }
        }
    }

    suspend fun generateBackupJson(): Result<String> {
        return repository.exportBackupJson()
    }

    fun onBackupExported(success: Boolean, error: String? = null) {
        if (success) {
            message.value = "Offline backup file exported successfully."
        } else {
            errorMessage.value = error ?: "Failed to export backup file."
        }
    }

    fun validateImportedBackup(rawJson: String) {
        repository.validateBackupJson(rawJson)
            .onSuccess { preview ->
                pendingRestorePreview.value = preview
            }
            .onFailure { ex ->
                errorMessage.value = ex.message ?: "Invalid or corrupted backup file."
            }
    }

    fun confirmRestoreBackup() {
        val preview = pendingRestorePreview.value ?: return
        viewModelScope.launch {
            repository.restoreFromBackup(preview.payload)
                .onSuccess {
                    pendingRestorePreview.value = null
                    message.value = "Backup restored (${preview.placesCount} places, ${preview.routesCount} routes, ${preview.ticketsCount} tickets)."
                }
                .onFailure { ex ->
                    pendingRestorePreview.value = null
                    errorMessage.value = ex.message ?: "Failed to restore backup."
                }
        }
    }

    fun cancelRestorePreview() {
        pendingRestorePreview.value = null
    }

    fun clearFeedback() {
        message.value = null
        errorMessage.value = null
    }
}
