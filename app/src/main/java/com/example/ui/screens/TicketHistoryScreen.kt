package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TicketEntity
import com.example.data.local.TripWithTickets
import com.example.domain.MoneyFormatter
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TicketReceiptCard
import com.example.ui.components.TransitSearchBar
import com.example.ui.components.TripEditorDialog
import com.example.ui.theme.FareDisplayHero
import com.example.ui.theme.MonoCodeSmall
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoPriceLarge
import com.example.ui.viewmodel.CalculatorUiState
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TicketHistoryScreen(
    uiState: CalculatorUiState,
    onSearchChange: (String) -> Unit,
    onSelectTripForCalculator: (Long) -> Unit,
    onCreateTrip: (routeId: Long?, name: String, notes: String, onSuccess: () -> Unit) -> Unit,
    onRenameTrip: (tripId: Long, routeId: Long?, name: String, notes: String, onSuccess: () -> Unit) -> Unit,
    onDeleteTrip: (Long) -> Unit,
    onDeleteTicket: (Long) -> Unit,
    onClearAllTickets: () -> Unit,
    onOpenCalculator: () -> Unit,
    modifier: Modifier = Modifier
) {
    var openedTripId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showUngrouped by rememberSaveable { mutableStateOf(false) }

    var selectedTicket by remember { mutableStateOf<TicketEntity?>(null) }
    var ticketToDelete by remember { mutableStateOf<TicketEntity?>(null) }
    var tripToDelete by remember { mutableStateOf<TripWithTickets?>(null) }
    var editingTrip by remember { mutableStateOf<TripWithTickets?>(null) }
    var showCreateTripDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val openedTrip = openedTripId?.let { id ->
        uiState.trips.firstOrNull { it.trip.tripId == id }
    }

    BackHandler(enabled = openedTrip != null || showUngrouped) {
        openedTripId = null
        showUngrouped = false
    }

    val symbol = uiState.config.currencySymbol
    val totalFilteredRevenue = uiState.tickets.fold(BigDecimal.ZERO) { acc, t -> acc.add(t.totalAmount) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        if (openedTrip != null) {
            TripDetailContent(
                tripWithTickets = openedTrip,
                isActiveTrip = openedTrip.trip.tripId == uiState.selectedTrip?.trip?.tripId,
                currencySymbol = symbol,
                onBack = { openedTripId = null },
                onUseInCalculator = {
                    onSelectTripForCalculator(openedTrip.trip.tripId)
                    onOpenCalculator()
                },
                onEditTrip = { editingTrip = openedTrip },
                onDeleteTrip = { tripToDelete = openedTrip },
                onViewTicket = { selectedTicket = it },
                onDeleteTicket = { ticketToDelete = it }
            )
        } else if (showUngrouped) {
            UngroupedTicketsContent(
                tickets = uiState.ungroupedTickets,
                currencySymbol = symbol,
                onBack = { showUngrouped = false },
                onViewTicket = { selectedTicket = it },
                onDeleteTicket = { ticketToDelete = it }
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val isCompactHeader = maxWidth < 360.dp
                            if (isCompactHeader) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column {
                                        Text(
                                            text = "Trip History",
                                            style = MaterialTheme.typography.headlineSmall
                                        )
                                        Text(
                                            text = "${uiState.trips.size} trips • ${uiState.tickets.size} tickets • Gross ${MoneyFormatter.formatCurrency(totalFilteredRevenue, symbol)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilledTonalButton(
                                            onClick = { showCreateTripDialog = true },
                                            modifier = Modifier.testTag("trip_history_new_trip_button")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("New Trip")
                                        }
                                        if (uiState.tickets.isNotEmpty()) {
                                            OutlinedButton(
                                                onClick = { showClearAllDialog = true },
                                                modifier = Modifier.testTag("clear_tickets_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteSweep,
                                                    contentDescription = "Clear all tickets",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "Trip History",
                                            style = MaterialTheme.typography.headlineSmall
                                        )
                                        Text(
                                            text = "${uiState.trips.size} trips • ${uiState.tickets.size} tickets • Gross ${MoneyFormatter.formatCurrency(totalFilteredRevenue, symbol)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilledTonalButton(
                                            onClick = { showCreateTripDialog = true },
                                            modifier = Modifier.testTag("trip_history_new_trip_button")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("New Trip")
                                        }
                                        if (uiState.tickets.isNotEmpty()) {
                                            OutlinedButton(
                                                onClick = { showClearAllDialog = true },
                                                modifier = Modifier.testTag("clear_tickets_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteSweep,
                                                    contentDescription = "Clear all tickets",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        TransitSearchBar(
                            query = uiState.ticketSearchQuery,
                            onQueryChange = onSearchChange,
                            placeholder = "Search trip name, route, or ticket #...",
                            testTag = "ticket_search_input"
                        )
                    }
                }

                if (uiState.filteredTrips.isEmpty() && uiState.ungroupedTickets.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.DirectionsBus,
                            title = "No trips recorded yet",
                            message = "Create a trip or use the Fare Calculator to issue tickets grouped by trip.",
                            actionLabel = "Go to Calculator",
                            onAction = onOpenCalculator
                        )
                    }
                } else {
                    items(uiState.filteredTrips, key = { it.trip.tripId }) { tripItem ->
                        TripSummaryCard(
                            tripWithTickets = tripItem,
                            isCurrentCalculatorTrip = tripItem.trip.tripId == uiState.selectedTrip?.trip?.tripId,
                            currencySymbol = symbol,
                            onClick = { openedTripId = tripItem.trip.tripId }
                        )
                    }

                    if (uiState.ungroupedTickets.isNotEmpty()) {
                        item(key = "ungrouped_tickets") {
                            val ungroupedGross = uiState.ungroupedTickets.fold(BigDecimal.ZERO) { acc, t ->
                                acc.add(t.totalAmount)
                            }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showUngrouped = true }
                                    .testTag("ungrouped_tickets_card"),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = "Earlier / Ungrouped Tickets",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${uiState.ungroupedTickets.size} tickets • Tap to view",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Gross",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = MoneyFormatter.formatCurrency(ungroupedGross, symbol),
                                            style = MonoMetricMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedTicket?.let { ticket ->
        AlertDialog(
            onDismissRequest = { selectedTicket = null },
            containerColor = Color.White,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Ticket Receipt", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TicketReceiptCard(
                        ticket = ticket,
                        currencySymbol = symbol,
                        showBreakdown = uiState.config.showBreakdownOnTicket
                    )
                }
            },
            confirmButton = {
                Button(onClick = { selectedTicket = null }) {
                    Text("Close")
                }
            }
        )
    }

    ticketToDelete?.let { ticket ->
        ConfirmActionDialog(
            title = "Delete Ticket?",
            body = "Remove ticket ${ticket.ticketNumber} (${MoneyFormatter.formatCurrency(ticket.totalAmount, symbol)}) from this trip?",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteTicket(ticket.ticketId)
                ticketToDelete = null
            },
            onDismiss = { ticketToDelete = null }
        )
    }

    tripToDelete?.let { trip ->
        ConfirmActionDialog(
            title = "Delete Trip \"${trip.trip.tripName}\"?",
            body = "This will permanently delete this trip and all ${trip.ticketCount} ticket(s) inside it (Gross ${MoneyFormatter.formatCurrency(trip.totalGross, symbol)}).",
            confirmLabel = "Delete Trip",
            onConfirm = {
                onDeleteTrip(trip.trip.tripId)
                if (openedTripId == trip.trip.tripId) {
                    openedTripId = null
                }
                tripToDelete = null
            },
            onDismiss = { tripToDelete = null }
        )
    }

    if (showCreateTripDialog) {
        TripEditorDialog(
            title = "New Trip Group",
            routes = uiState.activeRoutes,
            initialRouteId = uiState.selectedRoute?.route?.routeId,
            initialName = "Trip ${uiState.trips.size + 1}",
            initialNotes = "",
            confirmLabel = "Create Trip",
            onDismiss = { showCreateTripDialog = false },
            onSave = { routeId, name, notes ->
                onCreateTrip(routeId, name, notes) {
                    showCreateTripDialog = false
                }
            }
        )
    }

    editingTrip?.let { trip ->
        TripEditorDialog(
            title = "Edit Trip",
            routes = uiState.activeRoutes,
            initialRouteId = trip.trip.routeId,
            initialName = trip.trip.tripName,
            initialNotes = trip.trip.notes,
            confirmLabel = "Save Changes",
            onDismiss = { editingTrip = null },
            onSave = { routeId, name, notes ->
                onRenameTrip(trip.trip.tripId, routeId, name, notes) {
                    editingTrip = null
                }
            }
        )
    }

    if (showClearAllDialog) {
        ConfirmActionDialog(
            title = "Clear All Ticket History?",
            body = "This will permanently remove all ${uiState.tickets.size} ticket records across all trips from this device.",
            confirmLabel = "Clear All",
            onConfirm = {
                onClearAllTickets()
                showClearAllDialog = false
            },
            onDismiss = { showClearAllDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripSummaryCard(
    tripWithTickets: TripWithTickets,
    isCurrentCalculatorTrip: Boolean,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("trip_card_${tripWithTickets.trip.tripId}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            width = if (isCurrentCalculatorTrip) 2.dp else 1.dp,
            color = if (isCurrentCalculatorTrip) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = tripWithTickets.trip.tripName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        if (isCurrentCalculatorTrip) {
                            StatusPill(
                                label = "Current Trip",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }
                    if (tripWithTickets.trip.routeNameSnapshot.isNotBlank()) {
                        val routePath = if (tripWithTickets.trip.startTerminalNameSnapshot.isNotBlank() &&
                            tripWithTickets.trip.endTerminalNameSnapshot.isNotBlank()
                        ) {
                            "${tripWithTickets.trip.routeNameSnapshot} (${tripWithTickets.trip.startTerminalNameSnapshot} → ${tripWithTickets.trip.endTerminalNameSnapshot})"
                        } else {
                            tripWithTickets.trip.routeNameSnapshot
                        }
                        Text(
                            text = routePath,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (tripWithTickets.trip.notes.isNotBlank()) {
                        Text(
                            text = tripWithTickets.trip.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${tripWithTickets.ticketCount} tickets • ${tripWithTickets.totalPassengers} passengers",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "TOTAL GROSS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = MoneyFormatter.formatCurrency(tripWithTickets.totalGross, currencySymbol),
                            style = MonoMetricMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateFormat.format(Date(tripWithTickets.trip.createdAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "View Tickets",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open trip tickets",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripDetailContent(
    tripWithTickets: TripWithTickets,
    isActiveTrip: Boolean,
    currencySymbol: String,
    onBack: () -> Unit,
    onUseInCalculator: () -> Unit,
    onEditTrip: () -> Unit,
    onDeleteTrip: () -> Unit,
    onViewTicket: (TicketEntity) -> Unit,
    onDeleteTicket: (TicketEntity) -> Unit
) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US)
    val sortedTickets = tripWithTickets.sortedTickets

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 960.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("back_to_trips_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to all trips",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("All Trips")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditTrip,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_trip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename trip",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDeleteTrip,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_trip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete trip",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Trip Total Gross Banner Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = tripWithTickets.trip.tripName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        if (isActiveTrip) {
                            StatusPill(
                                label = "Current Trip",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }

                    if (tripWithTickets.trip.routeNameSnapshot.isNotBlank()) {
                        val routePath = if (tripWithTickets.trip.startTerminalNameSnapshot.isNotBlank() &&
                            tripWithTickets.trip.endTerminalNameSnapshot.isNotBlank()
                        ) {
                            "${tripWithTickets.trip.routeNameSnapshot} (${tripWithTickets.trip.startTerminalNameSnapshot} → ${tripWithTickets.trip.endTerminalNameSnapshot})"
                        } else {
                            tripWithTickets.trip.routeNameSnapshot
                        }
                        Text(
                            text = "Route: $routePath",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (tripWithTickets.trip.notes.isNotBlank()) {
                        Text(
                            text = tripWithTickets.trip.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "Started ${dateFormat.format(Date(tripWithTickets.trip.createdAt))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "TRIP TOTAL GROSS",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = MoneyFormatter.formatCurrency(tripWithTickets.totalGross, currencySymbol),
                            style = FareDisplayHero,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("trip_total_gross_text")
                        )
                        Text(
                            text = "${tripWithTickets.ticketCount} tickets • ${tripWithTickets.totalPassengers} passengers",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Button(
                        onClick = onUseInCalculator,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("use_trip_in_calculator_button")
                    ) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Issue Tickets in This Trip", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text(
                text = "Tickets in ${tripWithTickets.trip.tripName} (${sortedTickets.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (sortedTickets.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ConfirmationNumber,
                    title = "No tickets in this trip yet",
                    message = "Select this trip in the Fare Calculator to issue tickets.",
                    actionLabel = "Open Fare Calculator",
                    onAction = onUseInCalculator
                )
            }
        } else {
            items(sortedTickets, key = { it.ticketId }) { ticket ->
                TicketHistoryRowCard(
                    ticket = ticket,
                    currencySymbol = currencySymbol,
                    onView = { onViewTicket(ticket) },
                    onDelete = { onDeleteTicket(ticket) }
                )
            }
        }
    }
}

@Composable
private fun UngroupedTicketsContent(
    tickets: List<TicketEntity>,
    currencySymbol: String,
    onBack: () -> Unit,
    onViewTicket: (TicketEntity) -> Unit,
    onDeleteTicket: (TicketEntity) -> Unit
) {
    val totalGross = tickets.fold(BigDecimal.ZERO) { acc, t -> acc.add(t.totalAmount) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 960.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("All Trips")
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Earlier / Ungrouped Tickets",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${tickets.size} tickets",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = MoneyFormatter.formatCurrency(totalGross, currencySymbol),
                        style = MonoPriceLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        items(tickets, key = { it.ticketId }) { ticket ->
            TicketHistoryRowCard(
                ticket = ticket,
                currencySymbol = currencySymbol,
                onView = { onViewTicket(ticket) },
                onDelete = { onDeleteTicket(ticket) }
            )
        }
    }
}

@Composable
private fun TicketHistoryRowCard(
    ticket: TicketEntity,
    currencySymbol: String,
    onView: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onView)
            .testTag("ticket_card_${ticket.ticketId}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = ticket.ticketNumber,
                        style = MonoCodeSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = ticket.routeNameSnapshot,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${ticket.originNameSnapshot} → ${ticket.destinationNameSnapshot} (${MoneyFormatter.formatKm(ticket.distanceKm)})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = MoneyFormatter.formatCurrency(ticket.totalAmount, currencySymbol),
                        style = MonoMetricMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${ticket.passengerCount} pax",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(
                        label = ticket.passengerCategoryName,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    if (ticket.isExpress) {
                        StatusPill(
                            label = "Express",
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                    Text(
                        text = dateFormat.format(Date(ticket.issuedAt)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ticket ${ticket.ticketNumber}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
