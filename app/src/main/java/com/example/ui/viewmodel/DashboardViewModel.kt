package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.FareConfigEntity
import com.example.data.local.PlaceEntity
import com.example.data.local.RouteGroupWithRoutes
import com.example.data.local.RouteWithStops
import com.example.data.local.TicketEntity
import com.example.data.repository.TransitRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class DashboardUiState(
    val isLoading: Boolean = true,
    val totalPlaces: Int = 0,
    val activePlaces: Int = 0,
    val totalRoutes: Int = 0,
    val activeRoutes: Int = 0,
    val totalGroups: Int = 0,
    val totalTicketsIssued: Int = 0,
    val totalRevenue: BigDecimal = BigDecimal.ZERO,
    val defaultRatePerKm: BigDecimal = BigDecimal("1.50"),
    val minimumFare: BigDecimal = BigDecimal("15.00"),
    val currencySymbol: String = "₱",
    val configuredRatesSummary: List<Pair<String, BigDecimal>> = emptyList(),
    val recentPlaces: List<PlaceEntity> = emptyList(),
    val recentRoutes: List<RouteWithStops> = emptyList(),
    val recentTickets: List<TicketEntity> = emptyList()
)

class DashboardViewModel(private val repository: TransitRepository) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.allPlaces,
        repository.allRoutes,
        repository.allRouteGroups,
        repository.fareConfig,
        repository.allTickets
    ) { places, routes, groups, config, tickets ->
        val customRateEntries = routes
            .filter { it.route.pesoPerKmRate != null }
            .map { it.route.routeName to it.route.pesoPerKmRate!! }

        val rateSummary = buildList {
            add("Default System Rate" to config.defaultPesoPerKm)
            addAll(customRateEntries)
        }

        val revenue = tickets.fold(BigDecimal.ZERO) { acc, ticket -> acc.add(ticket.totalAmount) }

        DashboardUiState(
            isLoading = false,
            totalPlaces = places.size,
            activePlaces = places.count { it.isActive },
            totalRoutes = routes.size,
            activeRoutes = routes.count { it.route.isActive },
            totalGroups = groups.size,
            totalTicketsIssued = tickets.size,
            totalRevenue = revenue,
            defaultRatePerKm = config.defaultPesoPerKm,
            minimumFare = config.minimumFare,
            currencySymbol = config.currencySymbol,
            configuredRatesSummary = rateSummary,
            recentPlaces = places.sortedByDescending { it.createdAt }.take(5),
            recentRoutes = routes.sortedByDescending { it.route.updatedAt }.take(5),
            recentTickets = tickets.take(5)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )
}

class TransitViewModelFactory(private val repository: TransitRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> DashboardViewModel(repository) as T
            modelClass.isAssignableFrom(PlacesViewModel::class.java) -> PlacesViewModel(repository) as T
            modelClass.isAssignableFrom(RoutesViewModel::class.java) -> RoutesViewModel(repository) as T
            modelClass.isAssignableFrom(CalculatorViewModel::class.java) -> CalculatorViewModel(repository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
