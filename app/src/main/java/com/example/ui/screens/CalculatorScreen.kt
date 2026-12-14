package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.RouteStopWithPlace
import com.example.domain.FareCalculationResult
import com.example.domain.MoneyFormatter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TripEditorDialog
import com.example.ui.theme.FareDisplayHero
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.viewmodel.CalculatorUiState
import java.math.BigDecimal

@Composable
fun CalculatorScreen(
    uiState: CalculatorUiState,
    onSelectTrip: (Long) -> Unit,
    onCreateTrip: (routeId: Long?, name: String, notes: String, onSuccess: () -> Unit) -> Unit,
    onSelectOrigin: (Long) -> Unit,
    onSelectDestination: (Long) -> Unit,
    onSetDiscountApplied: (Boolean) -> Unit,
    onSetExpressMode: (Boolean) -> Unit,
    onSetPassengerCount: (Int) -> Unit,
    onIssueTicket: () -> Unit,
    onGoToRoutes: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showNewTripDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        if (uiState.activeRoutes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.Route,
                    title = "No Active Routes Available",
                    message = "Create or activate a route with at least two stops to calculate fares and issue tickets.",
                    actionLabel = "Manage Routes",
                    onAction = onGoToRoutes,
                    modifier = Modifier.widthIn(max = 500.dp)
                )
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 760.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1120.dp)
                        .align(Alignment.TopCenter)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column {
                        Text(
                            text = "Fare Calculator",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pick trip, From, To, and fast ₱/KM discount",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            SelectionPanel(
                                uiState = uiState,
                                onSelectTrip = onSelectTrip,
                                onOpenNewTripDialog = { showNewTripDialog = true },
                                onSelectOrigin = onSelectOrigin,
                                onSelectDestination = onSelectDestination,
                                onSetDiscountApplied = onSetDiscountApplied,
                                onSetExpressMode = onSetExpressMode,
                                onSetPassengerCount = onSetPassengerCount,
                                modifier = Modifier.weight(1f)
                            )
                            SimpleBigFarePanel(
                                uiState = uiState,
                                onIssueTicket = onIssueTicket,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        SelectionPanel(
                            uiState = uiState,
                            onSelectTrip = onSelectTrip,
                            onOpenNewTripDialog = { showNewTripDialog = true },
                            onSelectOrigin = onSelectOrigin,
                            onSelectDestination = onSelectDestination,
                            onSetDiscountApplied = onSetDiscountApplied,
                            onSetExpressMode = onSetExpressMode,
                            onSetPassengerCount = onSetPassengerCount
                        )
                        SimpleBigFarePanel(
                            uiState = uiState,
                            onIssueTicket = onIssueTicket
                        )
                    }
                }
            }
        }
    }

    if (showNewTripDialog) {
        TripEditorDialog(
            title = "New Trip Group",
            routes = uiState.activeRoutes,
            initialRouteId = uiState.selectedRoute?.route?.routeId,
            initialName = "Trip ${uiState.trips.size + 1}",
            initialNotes = "",
            confirmLabel = "Create & Select",
            onDismiss = { showNewTripDialog = false },
            onSave = { routeId, name, notes ->
                onCreateTrip(routeId, name, notes) {
                    showNewTripDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SelectionPanel(
    uiState: CalculatorUiState,
    onSelectTrip: (Long) -> Unit,
    onOpenNewTripDialog: () -> Unit,
    onSelectOrigin: (Long) -> Unit,
    onSelectDestination: (Long) -> Unit,
    onSetDiscountApplied: (Boolean) -> Unit,
    onSetExpressMode: (Boolean) -> Unit,
    onSetPassengerCount: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var tripMenuExpanded by remember { mutableStateOf(false) }
    var passengerBreakdownExpanded by remember { mutableStateOf(false) }
    var showOriginPickerDialog by remember { mutableStateOf(false) }
    var showDestPickerDialog by remember { mutableStateOf(false) }

    val selectedTrip = uiState.selectedTrip
    val selectedRoute = uiState.selectedRoute
    val orderedStops = selectedRoute?.placeOnlyStops ?: emptyList()
    val originStop = uiState.selectedOriginStop
    val destinationStop = uiState.selectedDestinationStop
    val symbol = uiState.config.currencySymbol

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Current Trip Group: Header + Route Title + Active Trip Picker + Per-Place Passenger Breakdown Dropdown
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsBus,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Current Trip Group",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenNewTripDialog,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("new_trip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Create new trip",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Trip", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Route Title Display (Route is chosen during Trip creation)
                    selectedRoute?.let { routeWithStops ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Route,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = routeWithStops.route.routeName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = InkDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("calc_route_title_text")
                                        )
                                        Text(
                                            text = "${routeWithStops.route.originName} → ${routeWithStops.route.destinationName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                StatusPill(
                                    label = if (routeWithStops.isDescendingOrder) "High → Low" else "Low → High",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    // Active Trip Dropdown
                    ExposedDropdownMenuBox(
                        expanded = tripMenuExpanded,
                        onExpandedChange = { tripMenuExpanded = it }
                    ) {
                        val tripSummaryText = selectedTrip?.let {
                            "${it.trip.tripName} (${it.ticketCount} tickets • ${MoneyFormatter.formatCurrency(it.totalGross, symbol)})"
                        } ?: "Default Trip (auto-created)"

                        OutlinedTextField(
                            value = tripSummaryText,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Active Trip") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tripMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White, MaterialTheme.shapes.small)
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .testTag("calc_trip_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = tripMenuExpanded,
                            onDismissRequest = { tripMenuExpanded = false },
                            modifier = Modifier.background(Color.White)
                        ) {
                            uiState.trips.forEach { tripItem ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = tripItem.trip.tripName,
                                                fontWeight = FontWeight.Bold,
                                                color = InkDark
                                            )
                                            val routeHint = tripItem.trip.routeNameSnapshot.takeIf { it.isNotBlank() }
                                                ?.let { "$it • " } ?: ""
                                            Text(
                                                text = "$routeHint${tripItem.ticketCount} tickets • Gross ${MoneyFormatter.formatCurrency(tripItem.totalGross, symbol)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkMuted
                                            )
                                        }
                                    },
                                    onClick = {
                                        onSelectTrip(tripItem.trip.tripId)
                                        tripMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Per-Place Onboard Passenger Head Count Dropdown
                    if (uiState.placePassengerBreakdown.isNotEmpty()) {
                        ExposedDropdownMenuBox(
                            expanded = passengerBreakdownExpanded,
                            onExpandedChange = { passengerBreakdownExpanded = it }
                        ) {
                            val currentOriginBreakdown = originStop?.let { origin ->
                                uiState.placePassengerBreakdown.firstOrNull { it.stop.stop.stopId == origin.stop.stopId }
                            }
                            val totalIssuedPax = selectedTrip?.totalPassengers ?: 0
                            val summaryValue = if (currentOriginBreakdown != null) {
                                "${currentOriginBreakdown.remainingPassengers} onboard at ${currentOriginBreakdown.stop.stopName} ($totalIssuedPax issued)"
                            } else {
                                "$totalIssuedPax passengers issued across ${uiState.placePassengerBreakdown.size} stops"
                            }

                            OutlinedTextField(
                                value = summaryValue,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Onboard Passenger Count by Place") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = "Onboard passenger count",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = passengerBreakdownExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White, MaterialTheme.shapes.small)
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .testTag("calc_trip_passengers_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = passengerBreakdownExpanded,
                                onDismissRequest = { passengerBreakdownExpanded = false },
                                modifier = Modifier.background(Color.White)
                            ) {
                                uiState.placePassengerBreakdown.forEachIndexed { idx, item ->
                                    if (idx > 0) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(end = 10.dp)
                                                ) {
                                                    Text(
                                                        text = "${item.stop.stop.stopSequence}. ${item.stop.stopName}",
                                                        fontWeight = FontWeight.Bold,
                                                        color = InkDark,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val kmLabel = buildString {
                                                        append(MoneyFormatter.formatKm(item.effectiveKm))
                                                        if (item.isUsingExpressKm) append(" (Express)")
                                                    }
                                                    val deltaParts = buildList {
                                                        if (item.boardingCount > 0) add("+${item.boardingCount} boarded")
                                                        if (item.droppingCount > 0) add("-${item.droppingCount} dropped")
                                                    }
                                                    val detailLine = if (deltaParts.isEmpty()) {
                                                        kmLabel
                                                    } else {
                                                        "$kmLabel • ${deltaParts.joinToString(" • ")}"
                                                    }
                                                    Text(
                                                        text = detailLine,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = InkMuted
                                                    )
                                                }
                                                StatusPill(
                                                    label = "${item.remainingPassengers} pax",
                                                    containerColor = if (item.remainingPassengers > 0) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceVariant
                                                    },
                                                    contentColor = if (item.remainingPassengers > 0) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        InkMuted
                                                    }
                                                )
                                            }
                                        },
                                        onClick = { passengerBreakdownExpanded = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Searchable FROM Picker
            val originDisplayKm = originStop?.let {
                if (uiState.isExpressMode) it.expressRegisteredKm ?: it.stop.routeKmPosition else it.stop.routeKmPosition
            }
            val originUsesExpress = uiState.isExpressMode && originStop?.expressRegisteredKm != null
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = if (originStop != null && originDisplayKm != null) {
                        val expSuffix = if (originUsesExpress) " • Express" else ""
                        "${originStop.stopName} (${MoneyFormatter.formatKm(originDisplayKm)}$expSuffix)"
                    } else {
                        ""
                    },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (uiState.isExpressMode) "From (Express KM)" else "From") },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = "Choose From place"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, MaterialTheme.shapes.small)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showOriginPickerDialog = true }
                        .testTag("calc_origin_dropdown")
                )
            }

            // Searchable TO Picker
            val destDisplayKm = destinationStop?.let {
                if (uiState.isExpressMode) it.expressRegisteredKm ?: it.stop.routeKmPosition else it.stop.routeKmPosition
            }
            val destUsesExpress = uiState.isExpressMode && destinationStop?.expressRegisteredKm != null
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = if (destinationStop != null && destDisplayKm != null) {
                        val expSuffix = if (destUsesExpress) " • Express" else ""
                        "${destinationStop.stopName} (${MoneyFormatter.formatKm(destDisplayKm)}$expSuffix)"
                    } else {
                        ""
                    },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (uiState.isExpressMode) "To (Express KM)" else "To") },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = "Choose To place"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, MaterialTheme.shapes.small)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showDestPickerDialog = true }
                        .testTag("calc_destination_dropdown")
                )
            }

            // Single Fast Peso-per-KM Discount Toggle
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (uiState.isDiscountApplied) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    if (uiState.isDiscountApplied) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onSetDiscountApplied(!uiState.isDiscountApplied) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Apply Discount",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val effectiveRegularRate = uiState.selectedRoute?.route?.pesoPerKmRate ?: uiState.config.defaultPesoPerKm
                        val discountedRate = effectiveRegularRate.subtract(uiState.config.discountPerKm).max(BigDecimal.ZERO)
                        Text(
                            text = "${MoneyFormatter.formatCurrency(discountedRate, symbol)}/KM (-${MoneyFormatter.formatCurrency(uiState.config.discountPerKm, symbol)}/KM)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.isDiscountApplied,
                        onCheckedChange = onSetDiscountApplied,
                        modifier = Modifier.testTag("calc_discount_switch")
                    )
                }
            }

            // Express Mode Toggle Button (ON / OFF)
            if (uiState.isExpressMode) {
                Button(
                    onClick = { onSetExpressMode(false) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("calc_express_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Express mode on",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.expressStopsCount > 0) {
                            "Express: ON (${uiState.expressStopsCount} Express KM stops)"
                        } else {
                            "Express: ON (No Express KM set on route)"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                OutlinedButton(
                    onClick = { onSetExpressMode(true) },
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("calc_express_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Express mode off",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Express: OFF (Tap for Express KM)",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Passenger Count Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Passengers",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { onSetPassengerCount(uiState.passengerCount - 1) },
                        enabled = uiState.passengerCount > 1,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("passenger_minus_button")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease passengers")
                    }
                    Text(
                        text = uiState.passengerCount.toString(),
                        style = MonoMetricMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("passenger_count_text")
                    )
                    FilledTonalIconButton(
                        onClick = { onSetPassengerCount(uiState.passengerCount + 1) },
                        enabled = uiState.passengerCount < 50,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("passenger_plus_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase passengers")
                    }
                }
            }
        }
    }

    if (showOriginPickerDialog) {
        SearchableStopPickerDialog(
            title = "Select From Place",
            subtitle = selectedRoute?.let {
                "${it.route.routeName} (${if (it.isDescendingOrder) "Highest → Lowest KM" else "Lowest → Highest KM"})"
            } ?: "",
            stops = orderedStops.dropLast(1),
            selectedStopId = originStop?.stop?.stopId,
            isExpressMode = uiState.isExpressMode,
            isStopEnabled = { true },
            disabledHint = { "" },
            searchTestTag = "calc_origin_search_input",
            onSelectStop = { stop ->
                onSelectOrigin(stop.stop.stopId)
                showOriginPickerDialog = false
            },
            onDismiss = { showOriginPickerDialog = false }
        )
    }

    if (showDestPickerDialog) {
        SearchableStopPickerDialog(
            title = "Select To Place",
            subtitle = selectedRoute?.let {
                "${it.route.routeName} (${if (it.isDescendingOrder) "Highest → Lowest KM" else "Lowest → Highest KM"})"
            } ?: "",
            stops = orderedStops,
            selectedStopId = destinationStop?.stop?.stopId,
            isExpressMode = uiState.isExpressMode,
            isStopEnabled = { stop ->
                originStop != null && stop.stop.stopSequence > originStop.stop.stopSequence
            },
            disabledHint = { "Before/Same as From" },
            searchTestTag = "calc_destination_search_input",
            onSelectStop = { stop ->
                onSelectDestination(stop.stop.stopId)
                showDestPickerDialog = false
            },
            onDismiss = { showDestPickerDialog = false }
        )
    }
}

@Composable
private fun SearchableStopPickerDialog(
    title: String,
    subtitle: String,
    stops: List<RouteStopWithPlace>,
    selectedStopId: Long?,
    isExpressMode: Boolean,
    isStopEnabled: (RouteStopWithPlace) -> Boolean,
    disabledHint: (RouteStopWithPlace) -> String,
    searchTestTag: String,
    onSelectStop: (RouteStopWithPlace) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredStops = remember(stops, searchQuery, isExpressMode) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            stops
        } else {
            stops.filter { stop ->
                val regKm = MoneyFormatter.formatKm(stop.stop.routeKmPosition).lowercase()
                val expKm = stop.expressRegisteredKm?.let { MoneyFormatter.formatKm(it).lowercase() }.orEmpty()
                stop.stopName.lowercase().contains(q) ||
                    regKm.contains(q) ||
                    expKm.contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        titleContentColor = InkDark,
        textContentColor = InkDark,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, fontWeight = FontWeight.Bold)
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search place name or KM...") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = "Search place")
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, MaterialTheme.shapes.small)
                        .testTag(searchTestTag)
                )

                if (filteredStops.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching places found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredStops, key = { it.stop.stopId }) { stop ->
                            val enabled = isStopEnabled(stop)
                            val isSelected = stop.stop.stopId == selectedStopId
                            val hasExpress = stop.expressRegisteredKm != null
                            val activeExpress = isExpressMode && hasExpress
                            val displayedKm = if (activeExpress) {
                                stop.expressRegisteredKm!!
                            } else {
                                stop.stop.routeKmPosition
                            }

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    enabled -> Color.White
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable(enabled = enabled) { onSelectStop(stop) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${stop.stop.stopSequence}. ${stop.stopName}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (enabled) InkDark else InkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        val subParts = buildList {
                                            if (stop.isTerminal) add("Terminal")
                                            if (!enabled) {
                                                val hint = disabledHint(stop)
                                                if (hint.isNotBlank()) add(hint)
                                            } else if (hasExpress) {
                                                if (activeExpress) {
                                                    add("Reg: ${MoneyFormatter.formatKm(stop.stop.routeKmPosition)}")
                                                } else {
                                                    add("Express: ${MoneyFormatter.formatKm(stop.expressRegisteredKm!!)}")
                                                }
                                            }
                                        }
                                        if (subParts.isNotEmpty()) {
                                            Text(
                                                text = subParts.joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (activeExpress) MaterialTheme.colorScheme.secondary else InkMuted
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (activeExpress) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        }
                                    ) {
                                        Text(
                                            text = if (activeExpress) {
                                                "${MoneyFormatter.formatKm(displayedKm)} EXP"
                                            } else {
                                                MoneyFormatter.formatKm(displayedKm)
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (activeExpress) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else if (enabled) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                InkMuted
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SimpleBigFarePanel(
    uiState: CalculatorUiState,
    onIssueTicket: () -> Unit,
    modifier: Modifier = Modifier
) {
    val result = uiState.calculationResult
    val symbol = uiState.config.currencySymbol

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (result) {
                is FareCalculationResult.Valid -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isCompactCard = maxWidth < 330.dp
                        val placeSize = if (isCompactCard) 20.sp else 24.sp
                        val kmSize = if (isCompactCard) 20.sp else 23.sp
                        val fareSize = if (isCompactCard) 36.sp else 44.sp

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // FROM (Big + Bolder KM)
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = "FROM",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = result.originName,
                                            fontSize = placeSize,
                                            lineHeight = placeSize * 1.25f,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("calc_from_name_text")
                                        )
                                    }
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = if (result.isOriginExpressKm) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            if (result.isOriginExpressKm) {
                                                Text(
                                                    text = "EXPRESS KM",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                            Text(
                                                text = MoneyFormatter.formatKm(result.originKm),
                                                fontSize = kmSize,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (result.isOriginExpressKm) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                },
                                                modifier = Modifier.testTag("calc_from_km_text")
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "To",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            // TO (Big + Bolder KM)
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = "TO",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = result.destinationName,
                                            fontSize = placeSize,
                                            lineHeight = placeSize * 1.25f,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("calc_to_name_text")
                                        )
                                    }
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = if (result.isDestinationExpressKm) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            if (result.isDestinationExpressKm) {
                                                Text(
                                                    text = "EXPRESS KM",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                            Text(
                                                text = MoneyFormatter.formatKm(result.destinationKm),
                                                fontSize = kmSize,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (result.isDestinationExpressKm) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                },
                                                modifier = Modifier.testTag("calc_to_km_text")
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                            // BIG BOLDER FARE DISPLAY
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.large)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "FARE",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                    if (result.minimumFareApplied) {
                                        val minLabel = if (result.minimumKm > BigDecimal.ZERO) {
                                            "Min. (≤ ${MoneyFormatter.formatKm(result.minimumKm)})"
                                        } else {
                                            "Min. Fare"
                                        }
                                        StatusPill(
                                            label = minLabel,
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            contentColor = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                    }
                                    if (result.isExpressMode) {
                                        StatusPill(
                                            label = "Express",
                                            containerColor = MaterialTheme.colorScheme.tertiary,
                                            contentColor = MaterialTheme.colorScheme.onTertiary,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                    }
                                    if (result.isDiscountApplied) {
                                        StatusPill(
                                            label = "Discounted",
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                    }
                                    if (result.passengerCount > 1) {
                                        StatusPill(
                                            label = "${result.passengerCount} pax",
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                    }
                                }
                                Text(
                                    text = MoneyFormatter.formatCurrency(result.totalAmount, symbol),
                                    style = FareDisplayHero.copy(
                                        fontSize = fareSize,
                                        lineHeight = fareSize * 1.15f,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("calc_total_amount_text")
                                )
                            }
                        }
                    }

                    uiState.selectedTrip?.let { activeTrip ->
                        Text(
                            text = "Grouped into: ${activeTrip.trip.tripName} • Trip Gross ${MoneyFormatter.formatCurrency(activeTrip.totalGross, symbol)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("calc_active_trip_summary")
                        )
                    }

                    Button(
                        onClick = onIssueTicket,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("issue_ticket_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ConfirmationNumber,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Issue Ticket",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                is FareCalculationResult.Invalid -> {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Validation error",
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = result.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                null -> Unit
            }
        }
    }
}
