package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlaceEntity
import com.example.data.repository.TransitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal

enum class PlaceStatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    INACTIVE("Inactive")
}

data class PlacesUiState(
    val places: List<PlaceEntity> = emptyList(),
    val searchQuery: String = "",
    val statusFilter: PlaceStatusFilter = PlaceStatusFilter.ALL,
    val totalCount: Int = 0,
    val message: String? = null,
    val errorMessage: String? = null
)

class PlacesViewModel(private val repository: TransitRepository) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val statusFilter = MutableStateFlow(PlaceStatusFilter.ALL)
    private val message = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PlacesUiState> = combine(
        repository.allPlaces,
        searchQuery,
        statusFilter,
        message,
        errorMessage
    ) { allPlaces, query, filter, msg, err ->
        val trimmed = query.trim().lowercase()
        val filtered = allPlaces.filter { place ->
            val matchesStatus = when (filter) {
                PlaceStatusFilter.ALL -> true
                PlaceStatusFilter.ACTIVE -> place.isActive
                PlaceStatusFilter.INACTIVE -> !place.isActive
            }
            val kmLabel = place.registeredKm.stripTrailingZeros().toPlainString()
            val matchesQuery = trimmed.isEmpty() ||
                place.placeName.lowercase().contains(trimmed) ||
                kmLabel.contains(trimmed) ||
                place.municipalityCity.lowercase().contains(trimmed) ||
                place.province.lowercase().contains(trimmed)
            matchesStatus && matchesQuery
        }.sortedWith(compareBy<PlaceEntity> { it.registeredKm }.thenBy { it.placeName })
        PlacesUiState(
            places = filtered,
            searchQuery = query,
            statusFilter = filter,
            totalCount = allPlaces.size,
            message = msg,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlacesUiState()
    )

    fun onSearchChange(query: String) {
        searchQuery.value = query
    }

    fun onStatusFilterChange(filter: PlaceStatusFilter) {
        statusFilter.value = filter
    }

    fun savePlace(
        editingId: Long?,
        placeName: String,
        kmText: String,
        expressKmText: String,
        description: String,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) {
        val parsedKm = kmText.trim().toBigDecimalOrNull()
        if (parsedKm == null || parsedKm < BigDecimal.ZERO) {
            errorMessage.value = "Enter a valid non-negative kilometer distance."
            return
        }
        val parsedExpressKm: BigDecimal? = if (expressKmText.trim().isEmpty()) {
            null
        } else {
            val v = expressKmText.trim().toBigDecimalOrNull()
            if (v == null || v < BigDecimal.ZERO) {
                errorMessage.value = "Enter a valid non-negative Express kilometer or leave blank."
                return
            }
            v
        }
        viewModelScope.launch {
            repository.savePlace(
                editingId = editingId,
                placeName = placeName,
                municipalityCity = "",
                province = "",
                registeredKm = parsedKm,
                expressRegisteredKm = parsedExpressKm,
                description = description,
                isActive = isActive
            ).onSuccess {
                message.value = if (editingId == null) "Place registered." else "Place updated."
                onSuccess()
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to save place."
            }
        }
    }

    fun togglePlaceActive(place: PlaceEntity) {
        viewModelScope.launch {
            repository.savePlace(
                editingId = place.placeId,
                placeName = place.placeName,
                municipalityCity = place.municipalityCity,
                province = place.province,
                registeredKm = place.registeredKm,
                expressRegisteredKm = place.expressRegisteredKm,
                description = place.description,
                isActive = !place.isActive
            ).onSuccess {
                message.value = "${place.placeName} marked ${if (!place.isActive) "Active" else "Inactive"}."
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to update status."
            }
        }
    }

    fun deletePlace(place: PlaceEntity) {
        viewModelScope.launch {
            repository.deletePlace(place.placeId)
                .onSuccess {
                    message.value = "Deleted \"${place.placeName}\"."
                }
                .onFailure { ex ->
                    errorMessage.value = ex.message ?: "Unable to delete place."
                }
        }
    }

    fun clearFeedback() {
        message.value = null
        errorMessage.value = null
    }
}
