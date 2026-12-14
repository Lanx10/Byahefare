package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DepartureBoard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PlaceEntity
import com.example.data.local.RouteWithStops
import com.example.data.local.TerminalEntity
import com.example.data.repository.RouteStopDraft
import com.example.domain.MoneyFormatter
import com.example.ui.components.ActiveStatusPill
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RouteStopTimeline
import com.example.ui.components.StatusPill
import com.example.ui.components.TransitSearchBar
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MonoCodeSmall
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.viewmodel.RoutesUiState
import java.math.BigDecimal

@Composable
fun RoutesScreen(
    uiState: RoutesUiState,
    onSearchChange: (String) -> Unit,
    onGroupFilterSelect: (Long?) -> Unit,
    onSaveRoute: (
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
    ) -> Unit,
    onDeleteRoute: (Long, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingRoute by remember { mutableStateOf<RouteWithStops?>(null) }
    var deleteCandidate by remember { mutableStateOf<RouteWithStops?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingRoute = null
                    showEditor = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "Create route") },
                text = { Text("New Route") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_route_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Routes & Terminal Corridors",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${uiState.allRoutesUnfiltered.size} routes configured • Ordered automatically by Start & End Terminal KM",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        TransitSearchBar(
                            query = uiState.routeSearchQuery,
                            onQueryChange = onSearchChange,
                            placeholder = "Search route name, code, terminal, or stop...",
                            testTag = "route_search_input"
                        )

                        if (uiState.groups.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = uiState.selectedGroupFilterId == null,
                                    onClick = { onGroupFilterSelect(null) },
                                    label = { Text("All Groups") }
                                )
                                uiState.groups.forEach { groupWithRoutes ->
                                    FilterChip(
                                        selected = uiState.selectedGroupFilterId == groupWithRoutes.group.groupId,
                                        onClick = { onGroupFilterSelect(groupWithRoutes.group.groupId) },
                                        label = { Text(groupWithRoutes.group.groupName) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.routes.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Route,
                            title = "No routes found",
                            message = "Build a route by choosing a Starting Terminal, an Ending Terminal, and intermediate stops.",
                            actionLabel = "Create Route",
                            onAction = {
                                editingRoute = null
                                showEditor = true
                            }
                        )
                    }
                } else {
                    items(uiState.routes, key = { it.route.routeId }) { routeWithStops ->
                        RouteCard(
                            routeWithStops = routeWithStops,
                            defaultRate = uiState.fareConfig.defaultPesoPerKm,
                            currencySymbol = uiState.fareConfig.currencySymbol,
                            onEdit = {
                                editingRoute = routeWithStops
                                showEditor = true
                            },
                            onDelete = { deleteCandidate = routeWithStops }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        RouteEditorDialog(
            existing = editingRoute,
            availableTerminals = uiState.terminals,
            availablePlaces = uiState.places,
            defaultRate = uiState.fareConfig.defaultPesoPerKm,
            currencySymbol = uiState.fareConfig.currencySymbol,
            onDismiss = { showEditor = false },
            onSave = { code, name, startTerminalId, endTerminalId, useCustomRate, customRateText, active, stops ->
                onSaveRoute(
                    editingRoute?.route?.routeId,
                    code,
                    name,
                    startTerminalId,
                    endTerminalId,
                    useCustomRate,
                    customRateText,
                    active,
                    stops
                ) {
                    showEditor = false
                }
            }
        )
    }

    deleteCandidate?.let { candidate ->
        ConfirmActionDialog(
            title = "Delete Route?",
            body = "Delete \"${candidate.route.routeName}\"? Historical tickets issued on this route will remain preserved in Trip History.",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteRoute(candidate.route.routeId, candidate.route.routeName)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RouteCard(
    routeWithStops: RouteWithStops,
    defaultRate: BigDecimal,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val route = routeWithStops.route
    val stops = routeWithStops.placeOnlyStops
    val effectiveRate = route.pesoPerKmRate ?: defaultRate
    val isCustomRate = route.pesoPerKmRate != null
    val directionLabel = if (routeWithStops.isDescendingOrder) "High → Low KM" else "Low → High KM"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("route_card_${route.routeId}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isNarrowCard = maxWidth < 340.dp
                if (isNarrowCard) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            ) {
                                Text(
                                    text = route.routeCode.ifBlank { "RT-${route.routeId}" },
                                    style = MonoCodeSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            ActiveStatusPill(
                                isActive = route.isActive,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            StatusPill(
                                label = directionLabel,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                        Text(
                            text = route.routeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${route.originName} → ${route.destinationName} • ${stops.size} stops",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = MoneyFormatter.formatKm(route.totalDistanceKm),
                                style = MonoMetricMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            StatusPill(
                                label = "${MoneyFormatter.formatCurrency(effectiveRate, currencySymbol)}/KM" +
                                    if (isCustomRate) " Custom" else " Default",
                                containerColor = if (isCustomRate) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (isCustomRate) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }
                } else {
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
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                ) {
                                    Text(
                                        text = route.routeCode.ifBlank { "RT-${route.routeId}" },
                                        style = MonoCodeSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                ActiveStatusPill(
                                    isActive = route.isActive,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                StatusPill(
                                    label = directionLabel,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = route.routeName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${route.originName} → ${route.destinationName} • ${stops.size} stops",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = MoneyFormatter.formatKm(route.totalDistanceKm),
                                style = MonoMetricMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            StatusPill(
                                label = "${MoneyFormatter.formatCurrency(effectiveRate, currencySymbol)}/KM" +
                                    if (isCustomRate) " Custom" else " Default",
                                containerColor = if (isCustomRate) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (isCustomRate) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            if (routeWithStops.groups.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    routeWithStops.groups.forEach { group ->
                        StatusPill(
                            label = group.groupName,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Hide stops" else "Show stops"
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (expanded) "Hide Stops" else "View ${stops.size} Stops")
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_route_${route.routeId}")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit route ${route.routeName}")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_route_${route.routeId}")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete route ${route.routeName}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Terminals: ${route.originName} → ${route.destinationName} (excluded from From/To)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    RouteStopTimeline(stops = stops)
                }
            }
        }
    }
}

private data class EditableStopItem(
    val placeId: Long,
    val placeName: String,
    val kmText: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RouteEditorDialog(
    existing: RouteWithStops?,
    availableTerminals: List<TerminalEntity>,
    availablePlaces: List<PlaceEntity>,
    defaultRate: BigDecimal,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (
        routeCode: String,
        routeName: String,
        startTerminalId: Long?,
        endTerminalId: Long?,
        useCustomRate: Boolean,
        customRateText: String,
        isActive: Boolean,
        stops: List<RouteStopDraft>
    ) -> Unit
) {
    var routeCode by remember(existing) { mutableStateOf(existing?.route?.routeCode ?: "") }
    var routeName by remember(existing) { mutableStateOf(existing?.route?.routeName ?: "") }
    var lastAutoRouteName by remember(existing) { mutableStateOf("") }
    var useCustomRate by remember(existing) { mutableStateOf(existing?.route?.pesoPerKmRate != null) }
    var customRateText by remember(existing) {
        mutableStateOf(
            existing?.route?.pesoPerKmRate?.stripTrailingZeros()?.toPlainString()
                ?: defaultRate.stripTrailingZeros().toPlainString()
        )
    }
    var isActive by remember(existing) { mutableStateOf(existing?.route?.isActive ?: true) }

    val activeTerminals = remember(availableTerminals, existing) {
        availableTerminals.filter {
            it.isActive || it.terminalId == existing?.route?.startTerminalId || it.terminalId == existing?.route?.endTerminalId
        }
    }

    var startTerminalId by remember(existing) {
        mutableStateOf(existing?.route?.startTerminalId)
    }
    var endTerminalId by remember(existing) {
        mutableStateOf(existing?.route?.endTerminalId)
    }

    val startTerminal = activeTerminals.firstOrNull { it.terminalId == startTerminalId }
    val endTerminal = activeTerminals.firstOrNull { it.terminalId == endTerminalId }

    val intermediateStops = remember(existing) {
        mutableStateListOf<EditableStopItem>().apply {
            existing?.placeOnlyStops
                ?.filter { it.place != null }
                ?.forEach { swp ->
                    val place = swp.place!!
                    add(
                        EditableStopItem(
                            placeId = place.placeId,
                            placeName = place.placeName,
                            kmText = swp.stop.routeKmPosition.stripTrailingZeros().toPlainString()
                        )
                    )
                }
        }
    }

    var startTerminalExpanded by remember { mutableStateOf(false) }
    var endTerminalExpanded by remember { mutableStateOf(false) }
    var showPlacePickerDialog by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val isDescending = startTerminal != null && endTerminal != null &&
        startTerminal.registeredKm > endTerminal.registeredKm

    fun sortIntermediateStopsByDirection() {
        val sorted = if (isDescending) {
            intermediateStops.sortedByDescending { it.kmText.toBigDecimalOrNull() ?: BigDecimal.ZERO }
        } else {
            intermediateStops.sortedBy { it.kmText.toBigDecimalOrNull() ?: BigDecimal.ZERO }
        }
        intermediateStops.clear()
        intermediateStops.addAll(sorted)
    }

    fun maybeAutoUpdateRouteName(sTerm: TerminalEntity?, eTerm: TerminalEntity?) {
        if (sTerm != null && eTerm != null) {
            val generated = "${sTerm.terminalName} – ${eTerm.terminalName}"
            if (routeName.isBlank() || routeName == lastAutoRouteName) {
                routeName = generated
                lastAutoRouteName = generated
            }
        }
    }

    val unusedPlaces = remember(availablePlaces, intermediateStops.toList(), isDescending, startTerminal, endTerminal) {
        val candidates = availablePlaces.filter { p ->
            (p.isActive || intermediateStops.any { it.placeId == p.placeId }) &&
                intermediateStops.none { it.placeId == p.placeId }
        }
        val inRange = if (startTerminal != null && endTerminal != null) {
            val minKm = minOf(startTerminal.registeredKm, endTerminal.registeredKm)
            val maxKm = maxOf(startTerminal.registeredKm, endTerminal.registeredKm)
            candidates.filter { it.registeredKm in minKm..maxKm }
        } else {
            candidates
        }
        if (isDescending) {
            inRange.sortedByDescending { it.registeredKm }
        } else {
            inRange.sortedBy { it.registeredKm }
        }
    }

    val previewDistance = if (startTerminal != null && endTerminal != null) {
        MoneyFormatter.formatKm(endTerminal.registeredKm.subtract(startTerminal.registeredKm).abs())
    } else {
        "—"
    }

    val previewOrderedIntermediate = remember(intermediateStops.toList(), isDescending) {
        if (isDescending) {
            intermediateStops.sortedByDescending { it.kmText.toBigDecimalOrNull() ?: BigDecimal.ZERO }
        } else {
            intermediateStops.sortedBy { it.kmText.toBigDecimalOrNull() ?: BigDecimal.ZERO }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text(if (existing == null) "Create Route" else "Edit Route", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Starting Terminal Picker
                ExposedDropdownMenuBox(
                    expanded = startTerminalExpanded,
                    onExpandedChange = { startTerminalExpanded = it }
                ) {
                    OutlinedTextField(
                        value = startTerminal?.let {
                            "${it.terminalName} (${MoneyFormatter.formatKm(it.registeredKm)})"
                        } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Starting Terminal *") },
                        placeholder = { Text("Select Starting Terminal") },
                        leadingIcon = {
                            Icon(Icons.Rounded.DepartureBoard, contentDescription = null)
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = startTerminalExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("route_start_terminal_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = startTerminalExpanded,
                        onDismissRequest = { startTerminalExpanded = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        if (activeTerminals.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No registered terminals yet") },
                                enabled = false,
                                onClick = {}
                            )
                        } else {
                            activeTerminals.forEach { term ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${term.terminalName} (${MoneyFormatter.formatKm(term.registeredKm)})")
                                    },
                                    onClick = {
                                        startTerminalId = term.terminalId
                                        if (endTerminalId == term.terminalId) {
                                            endTerminalId = null
                                        }
                                        val newEnd = activeTerminals.firstOrNull { it.terminalId == endTerminalId }
                                        maybeAutoUpdateRouteName(term, newEnd)
                                        startTerminalExpanded = false
                                        localError = null
                                    }
                                )
                            }
                        }
                    }
                }

                // Ending Terminal Picker
                ExposedDropdownMenuBox(
                    expanded = endTerminalExpanded,
                    onExpandedChange = { endTerminalExpanded = it }
                ) {
                    OutlinedTextField(
                        value = endTerminal?.let {
                            "${it.terminalName} (${MoneyFormatter.formatKm(it.registeredKm)})"
                        } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Ending Terminal *") },
                        placeholder = { Text("Select Ending Terminal") },
                        leadingIcon = {
                            Icon(Icons.Rounded.DepartureBoard, contentDescription = null)
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = endTerminalExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("route_end_terminal_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = endTerminalExpanded,
                        onDismissRequest = { endTerminalExpanded = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        val candidateEndTerminals = activeTerminals.filter { it.terminalId != startTerminalId }
                        if (candidateEndTerminals.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Register another terminal first") },
                                enabled = false,
                                onClick = {}
                            )
                        } else {
                            candidateEndTerminals.forEach { term ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${term.terminalName} (${MoneyFormatter.formatKm(term.registeredKm)})")
                                    },
                                    onClick = {
                                        endTerminalId = term.terminalId
                                        maybeAutoUpdateRouteName(startTerminal, term)
                                        endTerminalExpanded = false
                                        localError = null
                                    }
                                )
                            }
                        }
                    }
                }

                // Direction Indicator Banner
                if (startTerminal != null && endTerminal != null) {
                    val orderText = if (startTerminal.registeredKm == endTerminal.registeredKm) {
                        "Terminals must have different KM markers"
                    } else if (isDescending) {
                        "Highest → Lowest KM (${MoneyFormatter.formatKm(startTerminal.registeredKm)} → ${MoneyFormatter.formatKm(endTerminal.registeredKm)})"
                    } else {
                        "Lowest → Highest KM (${MoneyFormatter.formatKm(startTerminal.registeredKm)} → ${MoneyFormatter.formatKm(endTerminal.registeredKm)})"
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Stop order direction",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Places auto-ordered: $orderText",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("route_direction_indicator")
                            )
                        }
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth < 340.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = routeCode,
                                onValueChange = { routeCode = it },
                                label = { Text("Code") },
                                placeholder = { Text("NLX-01") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = routeName,
                                onValueChange = { routeName = it; localError = null },
                                label = { Text("Route Name *") },
                                placeholder = { Text("Pasay – Lingayen") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("route_name_input")
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = routeCode,
                                onValueChange = { routeCode = it },
                                label = { Text("Code") },
                                placeholder = { Text("NLX-01") },
                                singleLine = true,
                                modifier = Modifier.weight(0.36f)
                            )
                            OutlinedTextField(
                                value = routeName,
                                onValueChange = { routeName = it; localError = null },
                                label = { Text("Route Name *") },
                                placeholder = { Text("Pasay – Lingayen") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(0.64f)
                                    .testTag("route_name_input")
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Custom Route ₱/KM Rate", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Off = inherits ${MoneyFormatter.formatCurrency(defaultRate, currencySymbol)}/KM",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = useCustomRate,
                        onCheckedChange = { useCustomRate = it }
                    )
                }

                if (useCustomRate) {
                    OutlinedTextField(
                        value = customRateText,
                        onValueChange = { customRateText = it; localError = null },
                        label = { Text("Route Rate ($currencySymbol/KM)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Route Active", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Route Places for From/To (${intermediateStops.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        text = "Corridor: $previewDistance",
                        style = MonoCodeSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (startTerminal != null && endTerminal != null) {
                    Text(
                        text = "Terminals (${startTerminal.terminalName} → ${endTerminal.terminalName}) set direction only and are not included in From/To picks.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Add Place button (opens searchable pure-white picker)
                OutlinedButton(
                    onClick = { showPlacePickerDialog = true },
                    enabled = unusedPlaces.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_intermediate_place_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (unusedPlaces.isEmpty()) "All places in range added"
                        else "Add Stop from Registered Places (${unusedPlaces.size})"
                    )
                }

                if (startTerminal != null && endTerminal != null && unusedPlaces.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            unusedPlaces.forEach { place ->
                                val kmValue = if (place.registeredKm.compareTo(BigDecimal.ZERO) == 0) {
                                    "00"
                                } else {
                                    place.registeredKm.stripTrailingZeros().toPlainString()
                                }
                                intermediateStops.add(
                                    EditableStopItem(
                                        placeId = place.placeId,
                                        placeName = place.placeName,
                                        kmText = kmValue
                                    )
                                )
                            }
                            sortIntermediateStopsByDirection()
                            localError = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_all_places_in_range_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Auto-Add All ${unusedPlaces.size} Places Between Terminals")
                    }
                }

                // Terminal Reference Summary (Excluded from From/To)
                if (startTerminal != null && endTerminal != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Terminals: ${startTerminal.terminalName} → ${endTerminal.terminalName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = "${MoneyFormatter.formatKm(startTerminal.registeredKm)} → ${MoneyFormatter.formatKm(endTerminal.registeredKm)}",
                                style = MonoCodeSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Pickable Places (Numbered 1..N, ordered Lowest->Highest or Highest->Lowest)
                previewOrderedIntermediate.forEachIndexed { idx, item ->
                    val actualIndex = intermediateStops.indexOfFirst { it.placeId == item.placeId }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. ${item.placeName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f).padding(end = 4.dp)
                                )
                                IconButton(
                                    onClick = {
                                        if (actualIndex >= 0) {
                                            intermediateStops.removeAt(actualIndex)
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove stop",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = item.kmText,
                                onValueChange = { newVal ->
                                    if (actualIndex >= 0) {
                                        intermediateStops[actualIndex] = item.copy(kmText = newVal)
                                    }
                                    localError = null
                                },
                                label = { Text("Route KM") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                localError?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sTerm = startTerminal
                    val eTerm = endTerminal
                    if (sTerm == null || eTerm == null) {
                        localError = "Select both a Starting Terminal and an Ending Terminal."
                        return@Button
                    }
                    if (sTerm.terminalId == eTerm.terminalId) {
                        localError = "Starting Terminal and Ending Terminal must be different."
                        return@Button
                    }
                    if (sTerm.registeredKm == eTerm.registeredKm) {
                        localError = "Starting Terminal and Ending Terminal cannot have the same KM."
                        return@Button
                    }
                    if (routeName.isBlank()) {
                        localError = "Route name is required."
                        return@Button
                    }
                    if (intermediateStops.size < 2) {
                        localError = "Add at least 2 places for From and To stops in this route."
                        return@Button
                    }

                    val minBoundKm = minOf(sTerm.registeredKm, eTerm.registeredKm)
                    val maxBoundKm = maxOf(sTerm.registeredKm, eTerm.registeredKm)
                    val parsedIntermediate = mutableListOf<RouteStopDraft>()
                    for (item in intermediateStops) {
                        val km = item.kmText.trim().toBigDecimalOrNull()
                        if (km == null || km < BigDecimal.ZERO) {
                            localError = "Enter a valid non-negative KM for ${item.placeName}."
                            return@Button
                        }
                        if (km < minBoundKm || km > maxBoundKm) {
                            localError = "\"${item.placeName}\" (${MoneyFormatter.formatKm(km)}) must be between ${MoneyFormatter.formatKm(minBoundKm)} and ${MoneyFormatter.formatKm(maxBoundKm)}."
                            return@Button
                        }
                        parsedIntermediate.add(
                            RouteStopDraft(
                                placeId = item.placeId,
                                terminalId = null,
                                placeName = item.placeName,
                                routeKmPosition = km,
                                isTerminal = false
                            )
                        )
                    }

                    val desc = sTerm.registeredKm > eTerm.registeredKm
                    val sortedPlaces = if (desc) {
                        parsedIntermediate.sortedByDescending { it.routeKmPosition }
                    } else {
                        parsedIntermediate.sortedBy { it.routeKmPosition }
                    }

                    for (i in 1 until sortedPlaces.size) {
                        val prev = sortedPlaces[i - 1]
                        val curr = sortedPlaces[i]
                        val ok = if (desc) {
                            curr.routeKmPosition < prev.routeKmPosition
                        } else {
                            curr.routeKmPosition > prev.routeKmPosition
                        }
                        if (!ok) {
                            localError = if (desc) {
                                "\"${curr.placeName}\" (${curr.routeKmPosition} KM) must be strictly lower than \"${prev.placeName}\" (${prev.routeKmPosition} KM) for Highest → Lowest KM order."
                            } else {
                                "\"${curr.placeName}\" (${curr.routeKmPosition} KM) must be strictly higher than \"${prev.placeName}\" (${prev.routeKmPosition} KM) for Lowest → Highest KM order."
                            }
                            return@Button
                        }
                    }

                    onSave(
                        routeCode,
                        routeName,
                        sTerm.terminalId,
                        eTerm.terminalId,
                        useCustomRate,
                        customRateText,
                        isActive,
                        sortedPlaces
                    )
                },
                modifier = Modifier.testTag("save_route_button")
            ) {
                Text(if (existing == null) "Create Route" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showPlacePickerDialog) {
        SearchableRoutePlacePickerDialog(
            places = unusedPlaces,
            onSelectPlace = { place ->
                val kmValue = if (place.registeredKm.compareTo(BigDecimal.ZERO) == 0) {
                    "00"
                } else {
                    place.registeredKm.stripTrailingZeros().toPlainString()
                }
                intermediateStops.add(
                    EditableStopItem(
                        placeId = place.placeId,
                        placeName = place.placeName,
                        kmText = kmValue
                    )
                )
                sortIntermediateStopsByDirection()
                localError = null
                showPlacePickerDialog = false
            },
            onDismiss = { showPlacePickerDialog = false }
        )
    }
}

@Composable
private fun SearchableRoutePlacePickerDialog(
    places: List<PlaceEntity>,
    onSelectPlace: (PlaceEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(places, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) places else places.filter { p ->
            p.placeName.lowercase().contains(q) ||
                MoneyFormatter.formatKm(p.registeredKm).lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        titleContentColor = InkDark,
        textContentColor = InkDark,
        title = { Text("Add Place Stop", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search place name or KM...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search place") },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, MaterialTheme.shapes.small)
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = "No matching registered places found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.placeId }) { place ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = Color.White,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSelectPlace(place) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = place.placeName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InkDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    Text(
                                        text = MoneyFormatter.formatKm(place.registeredKm),
                                        style = MonoCodeSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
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
