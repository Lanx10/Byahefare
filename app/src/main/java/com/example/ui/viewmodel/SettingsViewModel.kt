package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.FareConfigEntity
import com.example.data.local.RouteWithStops
import com.example.data.repository.TransitRepository
import com.example.domain.BackupPreview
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
        repository.allRoutes,
        updateFlow,
        dialogFlow
    ) { config, routes, (checking, updateInfo, updateStatus), (preview, msg, err) ->
        SettingsUiState(
            config = config,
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
        discountedRateText: String,
        minimumFareText: String,
        minimumKmText: String,
        roundingMethod: RoundingMethod,
        companyName: String,
        ticketPrefix: String,
        ticketFooter: String,
        showBreakdownOnTicket: Boolean,
        githubRepoUrl: String
    ) {
        val defaultRate = defaultRateText.trim().toBigDecimalOrNull()
        val discountedRate = discountedRateText.trim().toBigDecimalOrNull()
        val minFare = minimumFareText.trim().toBigDecimalOrNull()
        val minKm = minimumKmText.trim().toBigDecimalOrNull()
        if (defaultRate == null || defaultRate <= BigDecimal.ZERO) {
            errorMessage.value = "Regular ₱/KM rate must be a valid number greater than 0."
            return
        }
        if (discountedRate == null || discountedRate < BigDecimal.ZERO) {
            errorMessage.value = "Discounted ₱/KM rate must be 0 or greater."
            return
        }
        if (discountedRate > defaultRate) {
            errorMessage.value = "Discounted ₱/KM rate cannot exceed Regular ₱/KM rate."
            return
        }
        if (minFare == null || minFare < BigDecimal.ZERO) {
            errorMessage.value = "Minimum fare must be 0 or greater."
            return
        }
        if (minKm == null || minKm < BigDecimal.ZERO) {
            errorMessage.value = "Minimum KM must be 0 or greater."
            return
        }
        val discountPerKm = defaultRate.subtract(discountedRate).max(BigDecimal.ZERO)
        viewModelScope.launch {
            repository.saveFareConfig(
                uiState.value.config.copy(
                    defaultPesoPerKm = defaultRate,
                    discountPerKm = discountPerKm,
                    minimumFare = minFare,
                    minimumKm = minKm,
                    roundingMethod = roundingMethod,
                    companyName = companyName,
                    ticketPrefix = ticketPrefix,
                    ticketFooterMessage = ticketFooter,
                    showBreakdownOnTicket = showBreakdownOnTicket,
                    githubRepoUrl = githubRepoUrl
                )
            ).onSuccess {
                message.value = "Fare and discount settings saved."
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
            val currentCfg = uiState.value.config
            if (currentCfg.githubRepoUrl != cleaned) {
                repository.saveFareConfig(currentCfg.copy(githubRepoUrl = cleaned))
            }

            GitHubUpdateChecker.fetchLatestRelease(
                rawRepoInput = cleaned,
                currentVersionName = BuildConfig.VERSION_NAME
            ).onSuccess { info ->
                latestUpdateInfo.value = info
                val versionsCount = info.releases.size.coerceAtLeast(1)
                updateStatusMessage.value = when {
                    info.isUpdateAvailable && info.apkDownloadUrl != null ->
                        "Update ${info.latestTag} available ($versionsCount release(s) loaded)."
                    info.isUpdateAvailable ->
                        "Release ${info.latestTag} found on GitHub ($versionsCount release(s) loaded)."
                    else ->
                        "You are on the latest version v${BuildConfig.VERSION_NAME} ($versionsCount release(s) loaded)."
                }
                message.value = "Fetched ${info.releases.size.coerceAtLeast(1)} release(s) from GitHub (latest ${info.latestTag})."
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
                    placeId = it.place?.placeId,
                    terminalId = it.terminal?.terminalId,
                    placeName = it.stopName,
                    routeKmPosition = it.stop.routeKmPosition,
                    isTerminal = it.isTerminal
                )
            }
            repository.saveRoute(
                editingRouteId = routeWithStops.route.routeId,
                routeCode = routeWithStops.route.routeCode,
                routeName = routeWithStops.route.routeName,
                startTerminalId = routeWithStops.route.startTerminalId,
                endTerminalId = routeWithStops.route.endTerminalId,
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
