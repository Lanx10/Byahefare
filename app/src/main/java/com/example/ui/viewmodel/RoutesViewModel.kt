package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FareConfigEntity
import com.example.data.local.PlaceEntity
import com.example.data.local.RouteGroupWithRoutes
import com.example.data.local.RouteWithStops
import com.example.data.local.TerminalEntity
import com.example.data.repository.RouteStopDraft
import com.example.data.repository.TransitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class RoutesUiState(
    val routes: List<RouteWithStops> = emptyList(),
    val allRoutesUnfiltered: List<RouteWithStops> = emptyList(),
    val terminals: List<TerminalEntity> = emptyList(),
    val places: List<PlaceEntity> = emptyList(),
    val groups: List<RouteGroupWithRoutes> = emptyList(),
    val filteredGroups: List<RouteGroupWithRoutes> = emptyList(),
    val fareConfig: FareConfigEntity = FareConfigEntity(),
    val routeSearchQuery: String = "",
    val selectedGroupFilterId: Long? = null,
    val groupSearchQuery: String = "",
    val message: String? = null,
    val errorMessage: String? = null
)

class RoutesViewModel(private val repository: TransitRepository) : ViewModel() {

    private val routeSearchQuery = MutableStateFlow("")
    private val selectedGroupFilterId = MutableStateFlow<Long?>(null)
    private val groupSearchQuery = MutableStateFlow("")
    private val message = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val filterFlow = combine(
        routeSearchQuery,
        selectedGroupFilterId,
        groupSearchQuery,
        message,
        errorMessage
    ) { rQuery, gFilterId, gQuery, msg, err ->
        FilterBundle(rQuery, gFilterId, gQuery, msg, err)
    }

    private val networkDataFlow = combine(
        repository.allRoutes,
        repository.allTerminals,
        repository.allPlaces
    ) { allRoutes, terminals, places ->
        Triple(allRoutes, terminals, places)
    }

    val uiState: StateFlow<RoutesUiState> = combine(
        networkDataFlow,
        repository.allRouteGroups,
        repository.fareConfig,
        filterFlow
    ) { networkTriple, groups, config, filters ->
        val (allRoutes, terminals, places) = networkTriple
        val rq = filters.routeQuery.trim().lowercase()
        val filteredRoutes = allRoutes.filter { routeWithStops ->
            val matchesGroup = filters.groupFilterId == null ||
                routeWithStops.groups.any { it.groupId == filters.groupFilterId }
            val matchesQuery = rq.isEmpty() ||
                routeWithStops.route.routeName.lowercase().contains(rq) ||
                routeWithStops.route.routeCode.lowercase().contains(rq) ||
                routeWithStops.route.originName.lowercase().contains(rq) ||
                routeWithStops.route.destinationName.lowercase().contains(rq) ||
                routeWithStops.stops.any { it.stopName.lowercase().contains(rq) }
            matchesGroup && matchesQuery
        }

        val gq = filters.groupQuery.trim().lowercase()
        val filteredGroups = groups.filter { groupWithRoutes ->
            gq.isEmpty() ||
                groupWithRoutes.group.groupName.lowercase().contains(gq) ||
                groupWithRoutes.group.description.lowercase().contains(gq) ||
                groupWithRoutes.routes.any { it.routeName.lowercase().contains(gq) }
        }

        RoutesUiState(
            routes = filteredRoutes,
            allRoutesUnfiltered = allRoutes,
            terminals = terminals,
            places = places,
            groups = groups,
            filteredGroups = filteredGroups,
            fareConfig = config,
            routeSearchQuery = filters.routeQuery,
            selectedGroupFilterId = filters.groupFilterId,
            groupSearchQuery = filters.groupQuery,
            message = filters.message,
            errorMessage = filters.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RoutesUiState()
    )

    fun onRouteSearchChange(query: String) {
        routeSearchQuery.value = query
    }

    fun onGroupFilterSelect(groupId: Long?) {
        selectedGroupFilterId.value = groupId
    }

    fun onGroupSearchChange(query: String) {
        groupSearchQuery.value = query
    }

    fun saveRoute(
        editingRouteId: Long?,
        routeCode: String,
        routeName: String,
        startTerminalId: Long?,
        endTerminalId: Long?,
        useCustomRate: Boolean,
        customRateText: String,
        isActive: Boolean,
        stops: List<RouteStopDraft>,
        onSuccess: () -> Unit
    ) {
        val rate: BigDecimal? = if (useCustomRate) {
            val parsed = customRateText.trim().toBigDecimalOrNull()
            if (parsed == null || parsed <= BigDecimal.ZERO) {
                errorMessage.value = "Enter a valid positive ₱/KM rate for this route."
                return
            }
            parsed
        } else {
            null
        }

        viewModelScope.launch {
            repository.saveRoute(
                editingRouteId = editingRouteId,
                routeCode = routeCode,
                routeName = routeName,
                startTerminalId = startTerminalId,
                endTerminalId = endTerminalId,
                pesoPerKmRate = rate,
                isActive = isActive,
                stops = stops
            ).onSuccess {
                message.value = if (editingRouteId == null) "Route created." else "Route updated."
                onSuccess()
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to save route."
            }
        }
    }

    fun deleteRoute(routeId: Long, routeName: String) {
        viewModelScope.launch {
            repository.deleteRoute(routeId)
                .onSuccess { message.value = "Deleted route \"$routeName\"." }
                .onFailure { ex -> errorMessage.value = ex.message ?: "Failed to delete route." }
        }
    }

    fun saveRouteGroup(
        editingGroupId: Long?,
        groupName: String,
        description: String,
        assignedRouteIds: Set<Long>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.saveRouteGroup(
                editingGroupId = editingGroupId,
                groupName = groupName,
                description = description,
                assignedRouteIds = assignedRouteIds
            ).onSuccess {
                message.value = if (editingGroupId == null) "Route group created." else "Route group updated."
                onSuccess()
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to save route group."
            }
        }
    }

    fun deleteRouteGroup(groupId: Long, groupName: String) {
        viewModelScope.launch {
            repository.deleteRouteGroup(groupId)
                .onSuccess { message.value = "Deleted group \"$groupName\"." }
                .onFailure { ex -> errorMessage.value = ex.message ?: "Failed to delete route group." }
        }
    }

    fun removeRouteFromGroup(groupId: Long, routeId: Long) {
        viewModelScope.launch {
            repository.removeRouteFromGroup(groupId, routeId)
            message.value = "Route removed from group."
        }
    }

    fun clearFeedback() {
        message.value = null
        errorMessage.value = null
    }

    private data class FilterBundle(
        val routeQuery: String,
        val groupFilterId: Long?,
        val groupQuery: String,
        val message: String?,
        val error: String?
    )
}
