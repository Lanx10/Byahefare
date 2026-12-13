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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.domain.FareCalculationResult
import com.example.domain.MoneyFormatter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TripEditorDialog
import com.example.ui.theme.FareDisplayHero
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.viewmodel.CalculatorUiState

@Composable
fun CalculatorScreen(
    uiState: CalculatorUiState,
    onSelectTrip: (Long) -> Unit,
    onCreateTrip: (routeId: Long?, name: String, notes: String, onSuccess: () -> Unit) -> Unit,
    onSelectRoute: (Long) -> Unit,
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
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Pick route, From, To, and fast ₱/KM discount",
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
                                onSelectRoute = onSelectRoute,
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
                            onSelectRoute = onSelectRoute,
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
    onSelectRoute: (Long) -> Unit,
    onSelectOrigin: (Long) -> Unit,
    onSelectDestination: (Long) -> Unit,
    onSetDiscountApplied: (Boolean) -> Unit,
    onSetExpressMode: (Boolean) -> Unit,
    onSetPassengerCount: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var tripMenuExpanded by remember { mutableStateOf(false) }
    var routeMenuExpanded by remember { mutableStateOf(false) }
    var originMenuExpanded by remember { mutableStateOf(false) }
    var destMenuExpanded by remember { mutableStateOf(false) }

    val selectedTrip = uiState.selectedTrip
    val selectedRoute = uiState.selectedRoute
    val orderedStops = selectedRoute?.orderedStops ?: emptyList()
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
            // Active Trip Picker + New Trip Button
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Text("New Trip")
                        }
                    }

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
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${tripItem.ticketCount} tickets • Gross ${MoneyFormatter.formatCurrency(tripItem.totalGross, symbol)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                }
            }

            // Route Picker
            ExposedDropdownMenuBox(
                expanded = routeMenuExpanded,
                onExpandedChange = { routeMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedRoute?.route?.routeName ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Route") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = routeMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("calc_route_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = routeMenuExpanded,
                    onDismissRequest = { routeMenuExpanded = false },
                    modifier = Modifier.background(Color.White)
                ) {
                    uiState.activeRoutes.forEach { r ->
                        val rate = r.route.pesoPerKmRate ?: uiState.config.defaultPesoPerKm
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(r.route.routeName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${r.route.originName} → ${r.route.destinationName} • ${MoneyFormatter.formatKm(r.route.totalDistanceKm)} • ${MoneyFormatter.formatCurrency(rate, symbol)}/KM",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                onSelectRoute(r.route.routeId)
                                routeMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // FROM Picker
            ExposedDropdownMenuBox(
                expanded = originMenuExpanded,
                onExpandedChange = { originMenuExpanded = it }
            ) {
                val originDisplayKm = originStop?.let {
                    if (uiState.isExpressMode) it.expressRegisteredKm ?: it.stop.routeKmPosition else it.stop.routeKmPosition
                }
                OutlinedTextField(
                    value = if (originStop != null && originDisplayKm != null) {
                        "${originStop.stopName} (${MoneyFormatter.formatKm(originDisplayKm)})"
                    } else {
                        ""
                    },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (uiState.isExpressMode) "From (Express KM)" else "From") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = originMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("calc_origin_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = originMenuExpanded,
                    onDismissRequest = { originMenuExpanded = false },
                    modifier = Modifier.background(Color.White)
                ) {
                    orderedStops.dropLast(1).forEach { stop ->
                        val stopKm = if (uiState.isExpressMode) {
                            stop.expressRegisteredKm ?: stop.stop.routeKmPosition
                        } else {
                            stop.stop.routeKmPosition
                        }
                        DropdownMenuItem(
                            text = {
                                val badge = if (stop.isTerminal) " [Terminal]" else ""
                                Text("${stop.stopName}$badge (${MoneyFormatter.formatKm(stopKm)})")
                            },
                            onClick = {
                                onSelectOrigin(stop.stop.stopId)
                                originMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // TO Picker
            ExposedDropdownMenuBox(
                expanded = destMenuExpanded,
                onExpandedChange = { destMenuExpanded = it }
            ) {
                val destDisplayKm = destinationStop?.let {
                    if (uiState.isExpressMode) it.expressRegisteredKm ?: it.stop.routeKmPosition else it.stop.routeKmPosition
                }
                OutlinedTextField(
                    value = if (destinationStop != null && destDisplayKm != null) {
                        "${destinationStop.stopName} (${MoneyFormatter.formatKm(destDisplayKm)})"
                    } else {
                        ""
                    },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (uiState.isExpressMode) "To (Express KM)" else "To") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = destMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("calc_destination_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = destMenuExpanded,
                    onDismissRequest = { destMenuExpanded = false },
                    modifier = Modifier.background(Color.White)
                ) {
                    orderedStops.forEach { stop ->
                        val isAfterOrigin = originStop != null && stop.stop.stopSequence > originStop.stop.stopSequence
                        val stopKm = if (uiState.isExpressMode) {
                            stop.expressRegisteredKm ?: stop.stop.routeKmPosition
                        } else {
                            stop.stop.routeKmPosition
                        }
                        DropdownMenuItem(
                            text = {
                                val badge = if (stop.isTerminal) " [Terminal]" else ""
                                val suffix = if (!isAfterOrigin) " (Before/Same)" else ""
                                Text("${stop.stopName}$badge (${MoneyFormatter.formatKm(stopKm)})$suffix")
                            },
                            enabled = isAfterOrigin,
                            onClick = {
                                onSelectDestination(stop.stop.stopId)
                                destMenuExpanded = false
                            }
                        )
                    }
                }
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
                        val discountedRate = effectiveRegularRate.subtract(uiState.config.discountPerKm).max(java.math.BigDecimal.ZERO)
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
                        text = "Express: ON (Using Express KM)",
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
                        val kmSize = if (isCompactCard) 18.sp else 20.sp
                        val fareSize = if (isCompactCard) 34.sp else 42.sp

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // FROM (Big)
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
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = MoneyFormatter.formatKm(result.originKm),
                                            fontSize = kmSize,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                .testTag("calc_from_km_text")
                                        )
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

                            // TO (Big)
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
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = MoneyFormatter.formatKm(result.destinationKm),
                                            fontSize = kmSize,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                .testTag("calc_to_km_text")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                            // BIG FARE DISPLAY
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
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                    if (result.minimumFareApplied) {
                                        val minLabel = if (result.minimumKm > java.math.BigDecimal.ZERO) {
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
                                        lineHeight = fareSize * 1.15f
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
                            fontWeight = FontWeight.SemiBold,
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
