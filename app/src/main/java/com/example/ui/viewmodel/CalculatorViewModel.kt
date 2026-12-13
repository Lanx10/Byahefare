package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FareConfigEntity
import com.example.data.local.PassengerCategoryEntity
import com.example.data.local.RouteStopWithPlace
import com.example.data.local.RouteWithStops
import com.example.data.local.TicketEntity
import com.example.data.repository.TransitRepository
import com.example.domain.FareCalculationInput
import com.example.domain.FareCalculationResult
import com.example.domain.FareCalculatorEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CalculatorUiState(
    val activeRoutes: List<RouteWithStops> = emptyList(),
    val categories: List<PassengerCategoryEntity> = emptyList(),
    val config: FareConfigEntity = FareConfigEntity(),
    val selectedRoute: RouteWithStops? = null,
    val selectedOriginStop: RouteStopWithPlace? = null,
    val selectedDestinationStop: RouteStopWithPlace? = null,
    val selectedCategory: PassengerCategoryEntity? = null,
    val passengerCount: Int = 1,
    val calculationResult: FareCalculationResult? = null,
    val tickets: List<TicketEntity> = emptyList(),
    val ticketSearchQuery: String = "",
    val lastIssuedTicket: TicketEntity? = null,
    val message: String? = null,
    val errorMessage: String? = null
)

class CalculatorViewModel(private val repository: TransitRepository) : ViewModel() {

    private val selectedRouteId = MutableStateFlow<Long?>(null)
    private val selectedOriginStopId = MutableStateFlow<Long?>(null)
    private val selectedDestinationStopId = MutableStateFlow<Long?>(null)
    private val selectedCategoryId = MutableStateFlow<Long?>(null)
    private val passengerCount = MutableStateFlow(1)
    private val ticketSearchQuery = MutableStateFlow("")
    private val lastIssuedTicket = MutableStateFlow<TicketEntity?>(null)
    private val message = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val selectionFlow = combine(
        selectedRouteId,
        selectedOriginStopId,
        selectedDestinationStopId,
        selectedCategoryId,
        passengerCount
    ) { rId, oId, dId, cId, count ->
        SelectionState(rId, oId, dId, cId, count)
    }

    private val feedbackFlow = combine(
        ticketSearchQuery,
        lastIssuedTicket,
        message,
        errorMessage
    ) { query, issued, msg, err ->
        FeedbackState(query, issued, msg, err)
    }

    val uiState: StateFlow<CalculatorUiState> = combine(
        repository.activeRoutes,
        repository.activePassengerCategories,
        repository.fareConfig,
        repository.allTickets,
        combine(selectionFlow, feedbackFlow) { sel, fb -> sel to fb }
    ) { routes, categories, config, allTickets, (sel, fb) ->
        val route = routes.firstOrNull { it.route.routeId == sel.routeId } ?: routes.firstOrNull()
        val orderedStops = route?.orderedStops ?: emptyList()

        val originStop = orderedStops.firstOrNull { it.stop.stopId == sel.originStopId }
            ?: orderedStops.firstOrNull()

        val validDestinations = if (originStop != null) {
            orderedStops.filter { it.stop.stopSequence > originStop.stop.stopSequence }
        } else {
            emptyList()
        }

        val destinationStop = validDestinations.firstOrNull { it.stop.stopId == sel.destinationStopId }
            ?: orderedStops.firstOrNull { it.stop.stopId == sel.destinationStopId }
            ?: validDestinations.lastOrNull()

        val category = categories.firstOrNull { it.categoryId == sel.categoryId }
            ?: categories.firstOrNull()

        val calcResult = if (route != null && originStop != null && destinationStop != null && category != null) {
            val effectiveRate = route.route.pesoPerKmRate ?: config.defaultPesoPerKm
            FareCalculatorEngine.calculate(
                FareCalculationInput(
                    routeId = route.route.routeId,
                    routeName = route.route.routeName,
                    originPlaceId = originStop.place.placeId,
                    originName = originStop.place.placeName,
                    originSequence = originStop.stop.stopSequence,
                    originKm = originStop.stop.routeKmPosition,
                    destinationPlaceId = destinationStop.place.placeId,
                    destinationName = destinationStop.place.placeName,
                    destinationSequence = destinationStop.stop.stopSequence,
                    destinationKm = destinationStop.stop.routeKmPosition,
                    effectiveRatePerKm = effectiveRate,
                    usesCustomRouteRate = route.route.pesoPerKmRate != null,
                    minimumFare = config.minimumFare,
                    roundingMethod = config.roundingMethod,
                    passengerCategoryName = category.name,
                    discountType = category.discountType,
                    discountPercent = category.discountPercent,
                    discountPerKm = category.discountPerKm,
                    passengerCount = sel.passengerCount,
                    currencySymbol = config.currencySymbol
                )
            )
        } else if (route == null) {
            FareCalculationResult.Invalid("No active routes available. Activate or create a route first.")
        } else {
            FareCalculationResult.Invalid("Select valid origin and destination stops.")
        }

        val tq = fb.ticketQuery.trim().lowercase()
        val filteredTickets = allTickets.filter { t ->
            tq.isEmpty() ||
                t.ticketNumber.lowercase().contains(tq) ||
                t.routeNameSnapshot.lowercase().contains(tq) ||
                t.originNameSnapshot.lowercase().contains(tq) ||
                t.destinationNameSnapshot.lowercase().contains(tq) ||
                t.passengerCategoryName.lowercase().contains(tq)
        }

        CalculatorUiState(
            activeRoutes = routes,
            categories = categories,
            config = config,
            selectedRoute = route,
            selectedOriginStop = originStop,
            selectedDestinationStop = destinationStop,
            selectedCategory = category,
            passengerCount = sel.passengerCount,
            calculationResult = calcResult,
            tickets = filteredTickets,
            ticketSearchQuery = fb.ticketQuery,
            lastIssuedTicket = fb.lastIssued,
            message = fb.message,
            errorMessage = fb.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalculatorUiState()
    )

    fun selectRoute(routeId: Long) {
        selectedRouteId.value = routeId
        selectedOriginStopId.value = null
        selectedDestinationStopId.value = null
    }

    fun selectOriginStop(stopId: Long) {
        selectedOriginStopId.value = stopId
        val currentRoute = uiState.value.selectedRoute ?: return
        val stops = currentRoute.orderedStops
        val newOrigin = stops.firstOrNull { it.stop.stopId == stopId } ?: return
        val currentDest = stops.firstOrNull { it.stop.stopId == selectedDestinationStopId.value }
        if (currentDest == null || currentDest.stop.stopSequence <= newOrigin.stop.stopSequence) {
            selectedDestinationStopId.value = stops.lastOrNull { it.stop.stopSequence > newOrigin.stop.stopSequence }?.stop?.stopId
        }
    }

    fun selectDestinationStop(stopId: Long) {
        selectedDestinationStopId.value = stopId
    }

    fun selectCategory(categoryId: Long) {
        selectedCategoryId.value = categoryId
    }

    fun setPassengerCount(count: Int) {
        passengerCount.value = count.coerceIn(1, 50)
    }

    fun issueTicket() {
        val state = uiState.value
        val validCalc = state.calculationResult as? FareCalculationResult.Valid
        val origin = state.selectedOriginStop
        val dest = state.selectedDestinationStop
        if (validCalc == null || origin == null || dest == null) {
            errorMessage.value = (state.calculationResult as? FareCalculationResult.Invalid)?.reason
                ?: "Cannot issue ticket for an invalid selection."
            return
        }

        viewModelScope.launch {
            repository.issueTicket(
                calculation = validCalc,
                originPlaceId = origin.place.placeId,
                destinationPlaceId = dest.place.placeId,
                config = state.config
            ).onSuccess { ticket ->
                lastIssuedTicket.value = ticket
                message.value = "Ticket ${ticket.ticketNumber} issued!"
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to generate ticket."
            }
        }
    }

    fun dismissIssuedTicket() {
        lastIssuedTicket.value = null
    }

    fun onTicketSearchChange(query: String) {
        ticketSearchQuery.value = query
    }

    fun deleteTicket(ticketId: Long) {
        viewModelScope.launch {
            repository.deleteTicket(ticketId)
            message.value = "Ticket deleted from history."
        }
    }

    fun clearTicketHistory() {
        viewModelScope.launch {
            repository.clearAllTickets()
            message.value = "Ticket history cleared."
        }
    }

    fun clearFeedback() {
        message.value = null
        errorMessage.value = null
    }

    private data class SelectionState(
        val routeId: Long?,
        val originStopId: Long?,
        val destinationStopId: Long?,
        val categoryId: Long?,
        val passengerCount: Int
    )

    private data class FeedbackState(
        val ticketQuery: String,
        val lastIssued: TicketEntity?,
        val message: String?,
        val error: String?
    )
}
