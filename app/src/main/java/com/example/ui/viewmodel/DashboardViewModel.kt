package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.FareConfigEntity
import com.example.data.local.PlaceEntity
import com.example.data.local.RouteGroupWithRoutes
import com.example.data.local.RouteWithStops
import com.example.data.local.TerminalEntity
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
    val totalTerminals: Int = 0,
    val activeTerminals: Int = 0,
    val totalPlaces: Int = 0,
    val activePlaces: Int = 0,
    val totalRoutes: Int = 0,
    val activeRoutes: Int = 0,
    val totalGroups: Int = 0,
    val totalTrips: Int = 0,
    val totalTicketsIssued: Int = 0,
    val totalRevenue: BigDecimal = BigDecimal.ZERO,
    val defaultRatePerKm: BigDecimal = BigDecimal("2.78"),
    val discountedRatePerKm: BigDecimal = BigDecimal("2.22"),
    val minimumFare: BigDecimal = BigDecimal("60.00"),
    val minimumKm: BigDecimal = BigDecimal("21.00"),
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

    private data class NetworkBundle(
        val terminals: List<TerminalEntity>,
        val places: List<PlaceEntity>,
        val routes: List<RouteWithStops>,
        val groups: List<RouteGroupWithRoutes>
    )

    private val networkFlow = combine(
        repository.allTerminals,
        repository.allPlaces,
        repository.allRoutes,
        repository.allRouteGroups
    ) { terminals, places, routes, groups ->
        NetworkBundle(terminals, places, routes, groups)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        networkFlow,
        repository.fareConfig,
        repository.allTickets,
        repository.allTripsWithTickets
    ) { net, config, tickets, trips ->
        val customRateEntries = net.routes
            .filter { it.route.pesoPerKmRate != null }
            .map { it.route.routeName to it.route.pesoPerKmRate!! }

        val discountedDefault = config.defaultPesoPerKm.subtract(config.discountPerKm).max(BigDecimal.ZERO)
        val rateSummary = buildList {
            add("Regular Rate (Default)" to config.defaultPesoPerKm)
            add("Discounted Rate" to discountedDefault)
            addAll(customRateEntries)
        }

        val revenue = tickets.fold(BigDecimal.ZERO) { acc, ticket -> acc.add(ticket.totalAmount) }

        DashboardUiState(
            isLoading = false,
            totalTerminals = net.terminals.size,
            activeTerminals = net.terminals.count { it.isActive },
            totalPlaces = net.places.size,
            activePlaces = net.places.count { it.isActive },
            totalRoutes = net.routes.size,
            activeRoutes = net.routes.count { it.route.isActive },
            totalGroups = net.groups.size,
            totalTrips = trips.size,
            totalTicketsIssued = tickets.size,
            totalRevenue = revenue,
            defaultRatePerKm = config.defaultPesoPerKm,
            discountedRatePerKm = discountedDefault,
            minimumFare = config.minimumFare,
            minimumKm = config.minimumKm,
            currencySymbol = config.currencySymbol,
            configuredRatesSummary = rateSummary,
            recentPlaces = net.places.sortedByDescending { it.createdAt }.take(5),
            recentRoutes = net.routes.sortedByDescending { it.route.updatedAt }.take(5),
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
            modelClass.isAssignableFrom(TerminalsViewModel::class.java) -> TerminalsViewModel(repository) as T
            modelClass.isAssignableFrom(PlacesViewModel::class.java) -> PlacesViewModel(repository) as T
            modelClass.isAssignableFrom(RoutesViewModel::class.java) -> RoutesViewModel(repository) as T
            modelClass.isAssignableFrom(CalculatorViewModel::class.java) -> CalculatorViewModel(repository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
