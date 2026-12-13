package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Route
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PlaceEntity
import com.example.data.local.RouteWithStops
import com.example.data.repository.RouteStopDraft
import com.example.domain.MoneyFormatter
import com.example.ui.components.ActiveStatusPill
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RouteStopTimeline
import com.example.ui.components.StatusPill
import com.example.ui.components.TransitSearchBar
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
                            text = "Routes & Stop Sequences",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${uiState.allRoutesUnfiltered.size} routes configured • KM positions are relative per route",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        TransitSearchBar(
                            query = uiState.routeSearchQuery,
                            onQueryChange = onSearchChange,
                            placeholder = "Search route name, code, or stop...",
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
                            message = "Build a route by selecting registered places and assigning route-specific kilometer markers.",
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
            availablePlaces = uiState.places,
            defaultRate = uiState.fareConfig.defaultPesoPerKm,
            currencySymbol = uiState.fareConfig.currencySymbol,
            onDismiss = { showEditor = false },
            onSave = { code, name, useCustomRate, customRateText, active, stops ->
                onSaveRoute(
                    editingRoute?.route?.routeId,
                    code,
                    name,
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
            body = "Delete \"${candidate.route.routeName}\"? Historical tickets issued on this route will remain preserved in Ticket History.",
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
    val stops = routeWithStops.orderedStops
    val effectiveRate = route.pesoPerKmRate ?: defaultRate
    val isCustomRate = route.pesoPerKmRate != null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("route_card_${route.routeId}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))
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
    availablePlaces: List<PlaceEntity>,
    defaultRate: BigDecimal,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (
        routeCode: String,
        routeName: String,
        useCustomRate: Boolean,
        customRateText: String,
        isActive: Boolean,
        stops: List<RouteStopDraft>
    ) -> Unit
) {
    var routeCode by remember(existing) { mutableStateOf(existing?.route?.routeCode ?: "") }
    var routeName by remember(existing) { mutableStateOf(existing?.route?.routeName ?: "") }
    var useCustomRate by remember(existing) { mutableStateOf(existing?.route?.pesoPerKmRate != null) }
    var customRateText by remember(existing) {
        mutableStateOf(
            existing?.route?.pesoPerKmRate?.stripTrailingZeros()?.toPlainString()
                ?: defaultRate.stripTrailingZeros().toPlainString()
        )
    }
    var isActive by remember(existing) { mutableStateOf(existing?.route?.isActive ?: true) }

    val stopsList = remember(existing) {
        mutableStateListOf<EditableStopItem>().apply {
            existing?.orderedStops?.forEach { swp ->
                add(
                    EditableStopItem(
                        placeId = swp.place.placeId,
                        placeName = swp.place.placeName,
                        kmText = swp.stop.routeKmPosition.stripTrailingZeros().toPlainString()
                    )
                )
            }
        }
    }

    var placeDropdownExpanded by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val unusedPlaces = availablePlaces.filter { p -> stopsList.none { it.placeId == p.placeId } }

    // Live computed route distance preview
    val firstKm = stopsList.firstOrNull()?.kmText?.toBigDecimalOrNull()
    val lastKm = stopsList.lastOrNull()?.kmText?.toBigDecimalOrNull()
    val previewDistance = if (stopsList.size >= 2 && firstKm != null && lastKm != null && lastKm > firstKm) {
        MoneyFormatter.formatKm(lastKm.subtract(firstKm))
    } else {
        "—"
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
                        text = "Route Stops (${stopsList.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Total: $previewDistance",
                        style = MonoCodeSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Add stop picker
                ExposedDropdownMenuBox(
                    expanded = placeDropdownExpanded,
                    onExpandedChange = { placeDropdownExpanded = it }
                ) {
                    OutlinedButton(
                        onClick = { placeDropdownExpanded = true },
                        enabled = unusedPlaces.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (unusedPlaces.isEmpty()) "All registered places added"
                            else "Add Stop from Registered Places"
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = placeDropdownExpanded)
                    }

                    ExposedDropdownMenu(
                        expanded = placeDropdownExpanded,
                        onDismissRequest = { placeDropdownExpanded = false }
                    ) {
                        unusedPlaces.forEach { place ->
                            DropdownMenuItem(
                                text = {
                                    Text("${place.placeName} (${MoneyFormatter.formatKm(place.registeredKm)})")
                                },
                                onClick = {
                                    val suggestedKm = if (stopsList.isEmpty()) {
                                        "00"
                                    } else {
                                        val lastValid = stopsList.lastOrNull()?.kmText?.toBigDecimalOrNull()
                                        if (lastValid != null && place.registeredKm <= lastValid) {
                                            lastValid.add(BigDecimal("10")).stripTrailingZeros().toPlainString()
                                        } else if (place.registeredKm.compareTo(BigDecimal.ZERO) == 0) {
                                            "00"
                                        } else {
                                            place.registeredKm.stripTrailingZeros().toPlainString()
                                        }
                                    }
                                    stopsList.add(
                                        EditableStopItem(
                                            placeId = place.placeId,
                                            placeName = place.placeName,
                                            kmText = suggestedKm
                                        )
                                    )
                                    if (routeName.isBlank() && stopsList.size >= 2) {
                                        routeName = "${stopsList.first().placeName} – ${stopsList.last().placeName}"
                                    }
                                    placeDropdownExpanded = false
                                    localError = null
                                }
                            )
                        }
                    }
                }

                stopsList.forEachIndexed { index, item ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                                    text = "${index + 1}. ${item.placeName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f).padding(end = 4.dp)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (index > 0) {
                                                val moved = stopsList.removeAt(index)
                                                stopsList.add(index - 1, moved)
                                            }
                                        },
                                        enabled = index > 0,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move stop up")
                                    }
                                    IconButton(
                                        onClick = {
                                            if (index < stopsList.lastIndex) {
                                                val moved = stopsList.removeAt(index)
                                                stopsList.add(index + 1, moved)
                                            }
                                        },
                                        enabled = index < stopsList.lastIndex,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move stop down")
                                    }
                                    IconButton(
                                        onClick = { stopsList.removeAt(index) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove stop",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = item.kmText,
                                onValueChange = { newVal ->
                                    stopsList[index] = item.copy(kmText = newVal)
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
                    if (routeName.isBlank()) {
                        localError = "Route name is required."
                        return@Button
                    }
                    if (stopsList.size < 2) {
                        localError = "Add at least 2 stops (Origin and Destination)."
                        return@Button
                    }
                    val drafts = mutableListOf<RouteStopDraft>()
                    for (item in stopsList) {
                        val km = item.kmText.trim().toBigDecimalOrNull()
                        if (km == null || km < BigDecimal.ZERO) {
                            localError = "Enter a valid non-negative KM for ${item.placeName}."
                            return@Button
                        }
                        drafts.add(RouteStopDraft(item.placeId, item.placeName, km))
                    }
                    for (i in 1 until drafts.size) {
                        if (drafts[i].routeKmPosition <= drafts[i - 1].routeKmPosition) {
                            localError = "\"${drafts[i].placeName}\" (${drafts[i].routeKmPosition} KM) must be greater than \"${drafts[i - 1].placeName}\" (${drafts[i - 1].routeKmPosition} KM)."
                            return@Button
                        }
                    }
                    onSave(routeCode, routeName, useCustomRate, customRateText, isActive, drafts)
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
}
