package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.RouteStopWithPlace
import com.example.domain.DiscountType
import com.example.domain.FareCalculationResult
import com.example.domain.MoneyFormatter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RouteStopTimeline
import com.example.ui.components.StatusPill
import com.example.ui.components.TicketReceiptCard
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoPriceLarge
import com.example.ui.viewmodel.CalculatorUiState
import java.math.BigDecimal

@Composable
fun CalculatorScreen(
    uiState: CalculatorUiState,
    onSelectRoute: (Long) -> Unit,
    onSelectOrigin: (Long) -> Unit,
    onSelectDestination: (Long) -> Unit,
    onSelectCategory: (Long) -> Unit,
    onSetPassengerCount: (Int) -> Unit,
    onIssueTicket: () -> Unit,
    onDismissIssuedTicket: () -> Unit,
    onGoToRoutes: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                            text = "Fare Calculator & Ticketing",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Select route, boarding origin, destination, and passenger category",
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
                                onSelectRoute = onSelectRoute,
                                onSelectOrigin = onSelectOrigin,
                                onSelectDestination = onSelectDestination,
                                onSelectCategory = onSelectCategory,
                                onSetPassengerCount = onSetPassengerCount,
                                modifier = Modifier.weight(1.05f)
                            )
                            FareBreakdownPanel(
                                uiState = uiState,
                                onIssueTicket = onIssueTicket,
                                modifier = Modifier.weight(0.95f)
                            )
                        }
                    } else {
                        SelectionPanel(
                            uiState = uiState,
                            onSelectRoute = onSelectRoute,
                            onSelectOrigin = onSelectOrigin,
                            onSelectDestination = onSelectDestination,
                            onSelectCategory = onSelectCategory,
                            onSetPassengerCount = onSetPassengerCount
                        )
                        FareBreakdownPanel(
                            uiState = uiState,
                            onIssueTicket = onIssueTicket
                        )
                    }
                }
            }
        }
    }

    uiState.lastIssuedTicket?.let { ticket ->
        AlertDialog(
            onDismissRequest = onDismissIssuedTicket,
            title = { Text("Ticket Issued") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TicketReceiptCard(
                        ticket = ticket,
                        currencySymbol = uiState.config.currencySymbol,
                        showBreakdown = uiState.config.showBreakdownOnTicket
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismissIssuedTicket,
                    modifier = Modifier.testTag("close_issued_ticket_button")
                ) {
                    Text("Done")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionPanel(
    uiState: CalculatorUiState,
    onSelectRoute: (Long) -> Unit,
    onSelectOrigin: (Long) -> Unit,
    onSelectDestination: (Long) -> Unit,
    onSelectCategory: (Long) -> Unit,
    onSetPassengerCount: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var routeMenuExpanded by remember { mutableStateOf(false) }
    var originMenuExpanded by remember { mutableStateOf(false) }
    var destMenuExpanded by remember { mutableStateOf(false) }
    var showRouteMap by remember { mutableStateOf(false) }

    val selectedRoute = uiState.selectedRoute
    val orderedStops = selectedRoute?.orderedStops ?: emptyList()
    val originStop = uiState.selectedOriginStop
    val destinationStop = uiState.selectedDestinationStop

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
            // Route Picker
            ExposedDropdownMenuBox(
                expanded = routeMenuExpanded,
                onExpandedChange = { routeMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedRoute?.route?.routeName ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Selected Route") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = routeMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("calc_route_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = routeMenuExpanded,
                    onDismissRequest = { routeMenuExpanded = false }
                ) {
                    uiState.activeRoutes.forEach { r ->
                        val rate = r.route.pesoPerKmRate ?: uiState.config.defaultPesoPerKm
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(r.route.routeName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${MoneyFormatter.formatKm(r.route.totalDistanceKm)} • ${MoneyFormatter.formatCurrency(rate, uiState.config.currencySymbol)}/KM",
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

            // Origin Picker
            ExposedDropdownMenuBox(
                expanded = originMenuExpanded,
                onExpandedChange = { originMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = originStop?.let {
                        "${it.place.placeName} (${MoneyFormatter.formatKm(it.stop.routeKmPosition)})"
                    } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Passenger Origin") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = originMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("calc_origin_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = originMenuExpanded,
                    onDismissRequest = { originMenuExpanded = false }
                ) {
                    // Any stop except the final stop can be an origin
                    orderedStops.dropLast(1).forEach { stop ->
                        DropdownMenuItem(
                            text = {
                                Text("${stop.stop.stopSequence}. ${stop.place.placeName} (${MoneyFormatter.formatKm(stop.stop.routeKmPosition)})")
                            },
                            onClick = {
                                onSelectOrigin(stop.stop.stopId)
                                originMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // Destination Picker
            ExposedDropdownMenuBox(
                expanded = destMenuExpanded,
                onExpandedChange = { destMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = destinationStop?.let {
                        "${it.place.placeName} (${MoneyFormatter.formatKm(it.stop.routeKmPosition)})"
                    } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Passenger Destination") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = destMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("calc_destination_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = destMenuExpanded,
                    onDismissRequest = { destMenuExpanded = false }
                ) {
                    orderedStops.forEach { stop ->
                        val isAfterOrigin = originStop != null && stop.stop.stopSequence > originStop.stop.stopSequence
                        DropdownMenuItem(
                            text = {
                                val suffix = if (!isAfterOrigin) " (Before/Same)" else ""
                                Text("${stop.stop.stopSequence}. ${stop.place.placeName} (${MoneyFormatter.formatKm(stop.stop.routeKmPosition)})$suffix")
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

            // Passenger Type Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Passenger Type",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.categories.forEach { cat ->
                        val suffix = when (cat.discountType) {
                            DiscountType.PERCENTAGE ->
                                if (cat.discountPercent > BigDecimal.ZERO) " (-${MoneyFormatter.formatDecimalPlain(cat.discountPercent, 0)}%)" else ""
                            DiscountType.PESO_PER_KM ->
                                if (cat.discountPerKm > BigDecimal.ZERO) " (-${MoneyFormatter.formatCurrency(cat.discountPerKm, uiState.config.currencySymbol)}/KM)" else ""
                        }
                        FilterChip(
                            selected = uiState.selectedCategory?.categoryId == cat.categoryId,
                            onClick = { onSelectCategory(cat.categoryId) },
                            label = { Text("${cat.name}$suffix") },
                            modifier = Modifier.testTag("calc_category_${cat.categoryId}")
                        )
                    }
                }
            }

            // Passenger Count Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Number of Passengers",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "Multiplies final fare per passenger",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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

            // Optional expandable route stop timeline
            if (orderedStops.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TextButton(
                    onClick = { showRouteMap = !showRouteMap },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (showRouteMap) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showRouteMap) "Hide Route Stop Map" else "Preview Route Stop Map (${orderedStops.size} stops)")
                }
                AnimatedVisibility(visible = showRouteMap) {
                    RouteStopTimeline(
                        stops = orderedStops,
                        highlightedOriginId = originStop?.stop?.stopId,
                        highlightedDestinationId = destinationStop?.stop?.stopId
                    )
                }
            }
        }
    }
}

@Composable
private fun FareBreakdownPanel(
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Fare Calculation",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(
                    label = "PHP ($symbol)",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            when (result) {
                is FareCalculationResult.Valid -> {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = result.routeName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${result.originName} (${MoneyFormatter.formatKm(result.originKm)}) → ${result.destinationName} (${MoneyFormatter.formatKm(result.destinationKm)})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Distance = ${MoneyFormatter.formatKm(result.destinationKm)} - ${MoneyFormatter.formatKm(result.originKm)} = ${MoneyFormatter.formatKm(result.distanceKm)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    BreakdownRow("Selected Route", result.routeName)
                    BreakdownRow("Origin", "${result.originName} (${MoneyFormatter.formatKm(result.originKm)})")
                    BreakdownRow("Destination", "${result.destinationName} (${MoneyFormatter.formatKm(result.destinationKm)})")
                    BreakdownRow("Distance Traveled", MoneyFormatter.formatKm(result.distanceKm))
                    BreakdownRow(
                        label = if (result.usesCustomRouteRate) "Route Rate (Custom)" else "System Rate (Default)",
                        value = "${MoneyFormatter.formatCurrency(result.ratePerKm, symbol)} / KM"
                    )
                    if (result.discountAmountPerPassenger > BigDecimal.ZERO) {
                        BreakdownRow(
                            label = "Discounted Rate / KM",
                            value = "${MoneyFormatter.formatCurrency(result.effectiveRatePerKmAfterDiscount, symbol)} / KM"
                        )
                    }
                    BreakdownRow(
                        label = "Base Fare${if (result.minimumFareApplied) " (Min. Fare Applied)" else ""}",
                        value = MoneyFormatter.formatCurrency(result.baseFarePerPassenger, symbol)
                    )
                    val discountLabel = when (result.discountType) {
                        DiscountType.PERCENTAGE ->
                            "Discount (${result.passengerCategoryName} ${MoneyFormatter.formatDecimalPlain(result.discountPercent, 0)}%)"
                        DiscountType.PESO_PER_KM ->
                            "Discount (${result.passengerCategoryName} -${MoneyFormatter.formatCurrency(result.discountPerKmAmount, symbol)}/KM)"
                    }
                    BreakdownRow(
                        label = discountLabel,
                        value = if (result.discountAmountPerPassenger > BigDecimal.ZERO) {
                            "-${MoneyFormatter.formatCurrency(result.discountAmountPerPassenger, symbol)}"
                        } else {
                            MoneyFormatter.formatCurrency(BigDecimal.ZERO, symbol)
                        }
                    )
                    BreakdownRow(
                        label = "Final Fare / Passenger",
                        value = MoneyFormatter.formatCurrency(result.finalFarePerPassenger, symbol)
                    )
                    BreakdownRow("Passengers", "${result.passengerCount}")

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "TOTAL AMOUNT",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = result.roundingMethod.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Text(
                            text = MoneyFormatter.formatCurrency(result.totalAmount, symbol),
                            style = MonoPriceLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("calc_total_amount_text")
                        )
                    }

                    Button(
                        onClick = onIssueTicket,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("issue_ticket_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ConfirmationNumber,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate & Issue Ticket", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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

@Composable
private fun BreakdownRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
