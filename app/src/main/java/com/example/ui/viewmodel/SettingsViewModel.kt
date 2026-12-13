package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FareConfigEntity
import com.example.data.local.PassengerCategoryEntity
import com.example.data.local.RouteWithStops
import com.example.data.repository.TransitRepository
import com.example.domain.BackupPreview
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
    val message: String? = null,
    val errorMessage: String? = null
)

class SettingsViewModel(private val repository: TransitRepository) : ViewModel() {

    private val pendingRestorePreview = MutableStateFlow<BackupPreview?>(null)
    private val message = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.fareConfig,
        repository.passengerCategories,
        repository.allRoutes,
        combine(pendingRestorePreview, message, errorMessage) { preview, msg, err ->
            Triple(preview, msg, err)
        }
    ) { config, categories, routes, (preview, msg, err) ->
        SettingsUiState(
            config = config,
            categories = categories,
            routes = routes,
            pendingRestorePreview = preview,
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
        showBreakdownOnTicket: Boolean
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
                    showBreakdownOnTicket = showBreakdownOnTicket
                )
            ).onSuccess {
                message.value = "Fare and ticket configuration saved."
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to save configuration."
            }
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
        discountText: String,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) {
        val discount = discountText.trim().toBigDecimalOrNull()
        if (discount == null || discount < BigDecimal.ZERO || discount > BigDecimal("100")) {
            errorMessage.value = "Discount percentage must be between 0 and 100."
            return
        }
        viewModelScope.launch {
            repository.savePassengerCategory(editingId, name, discount, isActive)
                .onSuccess {
                    message.value = "Passenger category saved."
                    onSuccess()
                }
                .onFailure { ex ->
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
