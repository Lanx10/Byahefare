package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FareConfigEntity
import com.example.data.local.RouteStopWithPlace
import com.example.data.local.RouteWithStops
import com.example.data.local.TicketEntity
import com.example.data.local.TripWithTickets
import com.example.data.repository.TransitRepository
import com.example.domain.FareCalculationInput
import com.example.domain.FareCalculationResult
import com.example.domain.FareCalculatorEngine
import com.example.domain.MoneyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TicketRecordedNotice(
    val id: Long,
    val ticketNumber: String,
    val amountText: String,
    val tripName: String,
    val isExpress: Boolean
)

data class StopPassengerCountItem(
    val stop: RouteStopWithPlace,
    val effectiveKm: java.math.BigDecimal,
    val isUsingExpressKm: Boolean,
    val remainingPassengers: Int,
    val boardingCount: Int,
    val droppingCount: Int
)

data class CalculatorUiState(
    val activeRoutes: List<RouteWithStops> = emptyList(),
    val config: FareConfigEntity = FareConfigEntity(),
    val selectedRoute: RouteWithStops? = null,
    val selectedOriginStop: RouteStopWithPlace? = null,
    val selectedDestinationStop: RouteStopWithPlace? = null,
    val isDiscountApplied: Boolean = false,
    val isExpressMode: Boolean = false,
    val expressStopsCount: Int = 0,
    val passengerCount: Int = 1,
    val calculationResult: FareCalculationResult? = null,
    val trips: List<TripWithTickets> = emptyList(),
    val filteredTrips: List<TripWithTickets> = emptyList(),
    val selectedTrip: TripWithTickets? = null,
    val placePassengerBreakdown: List<StopPassengerCountItem> = emptyList(),
    val ungroupedTickets: List<TicketEntity> = emptyList(),
    val tickets: List<TicketEntity> = emptyList(),
    val ticketSearchQuery: String = "",
    val ticketRecordedNotice: TicketRecordedNotice? = null,
    val message: String? = null,
    val errorMessage: String? = null
)

class CalculatorViewModel(private val repository: TransitRepository) : ViewModel() {

    private val selectedRouteId = MutableStateFlow<Long?>(null)
    private val selectedOriginStopId = MutableStateFlow<Long?>(null)
    private val selectedDestinationStopId = MutableStateFlow<Long?>(null)
    private val selectedTripId = MutableStateFlow<Long?>(null)
    private val isDiscountApplied = MutableStateFlow(false)
    private val isExpressMode = MutableStateFlow(false)
    private val passengerCount = MutableStateFlow(1)
    private val ticketSearchQuery = MutableStateFlow("")
    private val ticketRecordedNotice = MutableStateFlow<TicketRecordedNotice?>(null)
    private val message = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val baseSelectionFlow = combine(
        selectedRouteId,
        selectedOriginStopId,
        selectedDestinationStopId,
        isDiscountApplied,
        passengerCount
    ) { routeId, originStopId, destinationStopId, discountApplied, paxCount ->
        SelectionState(
            routeId = routeId,
            originStopId = originStopId,
            destinationStopId = destinationStopId,
            isDiscountApplied = discountApplied,
            isExpressMode = false,
            passengerCount = paxCount
        )
    }

    private val selectionFlow = combine(baseSelectionFlow, isExpressMode) { base, express ->
        base.copy(isExpressMode = express)
    }

    private val tripAndFeedbackFlow = combine(
        selectedTripId,
        ticketSearchQuery,
        ticketRecordedNotice,
        message,
        errorMessage
    ) { tId, query, notice, msg, err ->
        TripAndFeedbackState(tId, query, notice, msg, err)
    }

    private val repoDataFlow = combine(
        repository.activeRoutes,
        repository.fareConfig,
        repository.allTripsWithTickets,
        repository.allTickets
    ) { routes, config, trips, tickets ->
        RepoDataBundle(routes, config, trips, tickets)
    }

    val uiState: StateFlow<CalculatorUiState> = combine(
        repoDataFlow,
        selectionFlow,
        tripAndFeedbackFlow
    ) { data, sel, tfb ->
        val routes = data.routes
        val config = data.config
        val trips = data.trips
        val allTickets = data.tickets

        val activeTrip = trips.firstOrNull { it.trip.tripId == tfb.tripId } ?: trips.firstOrNull()
        val route = activeTrip?.trip?.routeId?.let { tripRouteId ->
            routes.firstOrNull { it.route.routeId == tripRouteId }
        }
            ?: routes.firstOrNull { it.route.routeId == sel.routeId }
            ?: routes.firstOrNull()
        val orderedStops = route?.placeOnlyStops ?: emptyList()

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

        val calcResult = if (route != null && originStop != null && destinationStop != null) {
            val effectiveRate = route.route.pesoPerKmRate ?: config.defaultPesoPerKm
            val originExpKm = originStop.expressRegisteredKm
            val destExpKm = destinationStop.expressRegisteredKm
            val originUsesExpress = sel.isExpressMode && originExpKm != null
            val destUsesExpress = sel.isExpressMode && destExpKm != null
            val effectiveOriginKm = if (originUsesExpress) originExpKm!! else originStop.stop.routeKmPosition
            val effectiveDestKm = if (destUsesExpress) destExpKm!! else destinationStop.stop.routeKmPosition
            FareCalculatorEngine.calculate(
                FareCalculationInput(
                    routeId = route.route.routeId,
                    routeName = route.route.routeName,
                    originPlaceId = originStop.effectivePlaceOrTerminalRefId,
                    originName = originStop.stopName,
                    originSequence = originStop.stop.stopSequence,
                    originKm = effectiveOriginKm,
                    isOriginExpressKm = originUsesExpress,
                    destinationPlaceId = destinationStop.effectivePlaceOrTerminalRefId,
                    destinationName = destinationStop.stopName,
                    destinationSequence = destinationStop.stop.stopSequence,
                    destinationKm = effectiveDestKm,
                    isDestinationExpressKm = destUsesExpress,
                    effectiveRatePerKm = effectiveRate,
                    usesCustomRouteRate = route.route.pesoPerKmRate != null,
                    minimumFare = config.minimumFare,
                    minimumKm = config.minimumKm,
                    roundingMethod = config.roundingMethod,
                    passengerCategoryName = if (sel.isDiscountApplied) "Discounted" else "Regular",
                    isDiscountApplied = sel.isDiscountApplied,
                    discountPerKm = config.discountPerKm,
                    isExpressMode = sel.isExpressMode,
                    passengerCount = sel.passengerCount,
                    currencySymbol = config.currencySymbol
                )
            )
        } else if (route == null) {
            FareCalculationResult.Invalid("No active routes available. Activate or create a route first.")
        } else {
            FareCalculationResult.Invalid("Select valid From and To stops.")
        }

        val breakdown = computePlacePassengerBreakdown(
            orderedStops = orderedStops,
            tickets = activeTrip?.tickets ?: emptyList(),
            isExpressMode = sel.isExpressMode
        )

        val tq = tfb.ticketQuery.trim().lowercase()
        val filteredTickets = allTickets.filter { t ->
            tq.isEmpty() ||
                t.ticketNumber.lowercase().contains(tq) ||
                t.routeNameSnapshot.lowercase().contains(tq) ||
                t.originNameSnapshot.lowercase().contains(tq) ||
                t.destinationNameSnapshot.lowercase().contains(tq) ||
                t.passengerCategoryName.lowercase().contains(tq) ||
                t.tripNameSnapshot.lowercase().contains(tq)
        }

        val filteredTrips = trips.filter { tripWithTickets ->
            tq.isEmpty() ||
                tripWithTickets.trip.tripName.lowercase().contains(tq) ||
                tripWithTickets.trip.routeNameSnapshot.lowercase().contains(tq) ||
                tripWithTickets.trip.startTerminalNameSnapshot.lowercase().contains(tq) ||
                tripWithTickets.trip.endTerminalNameSnapshot.lowercase().contains(tq) ||
                tripWithTickets.trip.notes.lowercase().contains(tq) ||
                tripWithTickets.tickets.any { t ->
                    t.ticketNumber.lowercase().contains(tq) ||
                        t.routeNameSnapshot.lowercase().contains(tq) ||
                        t.originNameSnapshot.lowercase().contains(tq) ||
                        t.destinationNameSnapshot.lowercase().contains(tq)
                }
        }

        val ungrouped = filteredTickets.filter { it.tripId == null }

        CalculatorUiState(
            activeRoutes = routes,
            config = config,
            selectedRoute = route,
            selectedOriginStop = originStop,
            selectedDestinationStop = destinationStop,
            isDiscountApplied = sel.isDiscountApplied,
            isExpressMode = sel.isExpressMode,
            expressStopsCount = orderedStops.count { it.expressRegisteredKm != null },
            passengerCount = sel.passengerCount,
            calculationResult = calcResult,
            trips = trips,
            filteredTrips = filteredTrips,
            selectedTrip = activeTrip,
            placePassengerBreakdown = breakdown,
            ungroupedTickets = ungrouped,
            tickets = filteredTickets,
            ticketSearchQuery = tfb.ticketQuery,
            ticketRecordedNotice = tfb.recordedNotice,
            message = tfb.message,
            errorMessage = tfb.error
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
        val stops = currentRoute.placeOnlyStops
        val newOrigin = stops.firstOrNull { it.stop.stopId == stopId } ?: return
        val currentDest = stops.firstOrNull { it.stop.stopId == selectedDestinationStopId.value }
        if (currentDest == null || currentDest.stop.stopSequence <= newOrigin.stop.stopSequence) {
            selectedDestinationStopId.value = stops.lastOrNull { it.stop.stopSequence > newOrigin.stop.stopSequence }?.stop?.stopId
        }
    }

    fun selectDestinationStop(stopId: Long) {
        selectedDestinationStopId.value = stopId
    }

    fun selectTrip(tripId: Long) {
        selectedTripId.value = tripId
        val matchedTrip = uiState.value.trips.firstOrNull { it.trip.tripId == tripId }
        val tripRouteId = matchedTrip?.trip?.routeId
        if (tripRouteId != null && uiState.value.activeRoutes.any { it.route.routeId == tripRouteId }) {
            selectedRouteId.value = tripRouteId
            selectedOriginStopId.value = null
            selectedDestinationStopId.value = null
        }
    }

    fun createTrip(
        routeId: Long?,
        tripName: String,
        notes: String = "",
        selectAfterCreate: Boolean = true,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveTrip(
                editingTripId = null,
                tripName = tripName,
                routeId = routeId,
                notes = notes
            ).onSuccess { newId ->
                if (selectAfterCreate) {
                    selectedTripId.value = newId
                    if (routeId != null) {
                        selectedRouteId.value = routeId
                        selectedOriginStopId.value = null
                        selectedDestinationStopId.value = null
                    }
                }
                message.value = "Trip \"${tripName.trim()}\" created."
                onSuccess()
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to create trip."
            }
        }
    }

    fun renameTrip(
        tripId: Long,
        routeId: Long?,
        tripName: String,
        notes: String = "",
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveTrip(
                editingTripId = tripId,
                tripName = tripName,
                routeId = routeId,
                notes = notes
            ).onSuccess {
                if (selectedTripId.value == tripId && routeId != null) {
                    selectedRouteId.value = routeId
                    selectedOriginStopId.value = null
                    selectedDestinationStopId.value = null
                }
                message.value = "Trip updated."
                onSuccess()
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to update trip."
            }
        }
    }

    fun deleteTrip(tripId: Long) {
        viewModelScope.launch {
            repository.deleteTrip(tripId)
                .onSuccess {
                    if (selectedTripId.value == tripId) {
                        selectedTripId.value = null
                    }
                    message.value = "Trip deleted."
                }
                .onFailure { ex ->
                    errorMessage.value = ex.message ?: "Failed to delete trip."
                }
        }
    }

    fun setDiscountApplied(applied: Boolean) {
        isDiscountApplied.value = applied
    }

    fun setExpressMode(enabled: Boolean) {
        isExpressMode.value = enabled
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
                originPlaceId = origin.effectivePlaceOrTerminalRefId,
                destinationPlaceId = dest.effectivePlaceOrTerminalRefId,
                config = state.config,
                tripId = state.selectedTrip?.trip?.tripId
            ).onSuccess { ticket ->
                if (selectedTripId.value == null && ticket.tripId != null) {
                    selectedTripId.value = ticket.tripId
                }
                ticketRecordedNotice.value = TicketRecordedNotice(
                    id = System.nanoTime(),
                    ticketNumber = ticket.ticketNumber,
                    amountText = MoneyFormatter.formatCurrency(ticket.totalAmount, state.config.currencySymbol),
                    tripName = ticket.tripNameSnapshot,
                    isExpress = ticket.isExpress
                )
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to generate ticket."
            }
        }
    }

    fun dismissTicketRecordedNotice() {
        ticketRecordedNotice.value = null
    }

    fun onTicketSearchChange(query: String) {
        ticketSearchQuery.value = query
    }

    fun deleteTicket(ticketId: Long) {
        viewModelScope.launch {
            repository.deleteTicket(ticketId)
            message.value = "Ticket deleted from trip."
        }
    }

    fun clearTicketHistory() {
        viewModelScope.launch {
            repository.clearAllTickets()
            message.value = "All tickets cleared."
        }
    }

    fun clearFeedback() {
        message.value = null
        errorMessage.value = null
    }

    private data class RepoDataBundle(
        val routes: List<RouteWithStops>,
        val config: FareConfigEntity,
        val trips: List<TripWithTickets>,
        val tickets: List<TicketEntity>
    )

    private data class SelectionState(
        val routeId: Long?,
        val originStopId: Long?,
        val destinationStopId: Long?,
        val isDiscountApplied: Boolean,
        val isExpressMode: Boolean,
        val passengerCount: Int
    )

    private data class TripAndFeedbackState(
        val tripId: Long?,
        val ticketQuery: String,
        val recordedNotice: TicketRecordedNotice?,
        val message: String?,
        val error: String?
    )
}

internal fun computePlacePassengerBreakdown(
    orderedStops: List<RouteStopWithPlace>,
    tickets: List<TicketEntity>,
    isExpressMode: Boolean
): List<StopPassengerCountItem> {
    if (orderedStops.isEmpty()) return emptyList()

    data class TicketSegment(val originIdx: Int, val destIdx: Int, val pax: Int)

    val validSegments = tickets.mapNotNull { ticket ->
        val originIdx = findStopIndexForTicket(
            stops = orderedStops,
            placeOrTerminalId = ticket.originPlaceId,
            snapshotName = ticket.originNameSnapshot
        )
        val destIdx = findStopIndexForTicket(
            stops = orderedStops,
            placeOrTerminalId = ticket.destinationPlaceId,
            snapshotName = ticket.destinationNameSnapshot
        )
        if (originIdx >= 0 && destIdx > originIdx && ticket.passengerCount > 0) {
            TicketSegment(originIdx, destIdx, ticket.passengerCount)
        } else {
            null
        }
    }

    return orderedStops.mapIndexed { index, stop ->
        val expKm = stop.expressRegisteredKm
        val usingExpress = isExpressMode && expKm != null
        val effectiveKm = if (usingExpress) expKm!! else stop.stop.routeKmPosition

        val boarding = validSegments.sumOf { if (it.originIdx == index) it.pax else 0 }
        val dropping = validSegments.sumOf { if (it.destIdx == index) it.pax else 0 }
        // Present / remaining passengers onboard at this place: boarded at or before index, and To drop-off is strictly after index
        val remaining = validSegments.sumOf { if (it.originIdx <= index && index < it.destIdx) it.pax else 0 }

        StopPassengerCountItem(
            stop = stop,
            effectiveKm = effectiveKm,
            isUsingExpressKm = usingExpress,
            remainingPassengers = remaining,
            boardingCount = boarding,
            droppingCount = dropping
        )
    }
}

private fun findStopIndexForTicket(
    stops: List<RouteStopWithPlace>,
    placeOrTerminalId: Long?,
    snapshotName: String
): Int {
    val cleanName = snapshotName.trim()
    if (cleanName.isNotEmpty()) {
        val byName = stops.indexOfFirst { it.stopName.trim().equals(cleanName, ignoreCase = true) }
        if (byName >= 0) return byName
    }
    if (placeOrTerminalId != null) {
        val byId = stops.indexOfFirst { it.effectivePlaceOrTerminalRefId == placeOrTerminalId }
        if (byId >= 0) return byId
    }
    return -1
}
