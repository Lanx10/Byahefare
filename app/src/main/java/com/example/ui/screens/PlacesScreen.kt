package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PlaceEntity
import com.example.domain.MoneyFormatter
import com.example.ui.components.ActiveStatusPill
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TransitSearchBar
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.viewmodel.PlaceStatusFilter
import com.example.ui.viewmodel.PlacesUiState

@Composable
fun PlacesScreen(
    uiState: PlacesUiState,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (PlaceStatusFilter) -> Unit,
    onSavePlace: (
        editingId: Long?,
        placeName: String,
        municipalityCity: String,
        province: String,
        kmText: String,
        description: String,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleActive: (PlaceEntity) -> Unit,
    onDeletePlace: (PlaceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingPlace by remember { mutableStateOf<PlaceEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<PlaceEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingPlace = null
                    showEditor = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "Add place") },
                text = { Text("Add Place") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_place_fab")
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
                    .widthIn(max = 900.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Registered Places",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = "${uiState.totalCount} terminals & stops registered offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        TransitSearchBar(
                            query = uiState.searchQuery,
                            onQueryChange = onSearchChange,
                            placeholder = "Search place, city, or province...",
                            testTag = "place_search_input"
                        )

                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PlaceStatusFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = uiState.statusFilter == filter,
                                    onClick = { onStatusFilterChange(filter) },
                                    label = { Text(filter.label) },
                                    modifier = Modifier.testTag("place_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (uiState.places.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Place,
                            title = "No matching places",
                            message = if (uiState.searchQuery.isNotBlank()) {
                                "Try clearing your search or filter to see registered places."
                            } else {
                                "Register your first bus terminal, stop, or city with its reference kilometer."
                            },
                            actionLabel = "Register Place",
                            onAction = {
                                editingPlace = null
                                showEditor = true
                            }
                        )
                    }
                } else {
                    items(uiState.places, key = { it.placeId }) { place ->
                        PlaceCard(
                            place = place,
                            onEdit = {
                                editingPlace = place
                                showEditor = true
                            },
                            onToggleActive = { onToggleActive(place) },
                            onDelete = { deleteCandidate = place }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        PlaceEditorDialog(
            existing = editingPlace,
            onDismiss = { showEditor = false },
            onSave = { name, city, prov, km, desc, active ->
                onSavePlace(editingPlace?.placeId, name, city, prov, km, desc, active) {
                    showEditor = false
                }
            }
        )
    }

    deleteCandidate?.let { place ->
        ConfirmActionDialog(
            title = "Delete Place?",
            body = "Delete \"${place.placeName}\" (${place.municipalityCity}, ${place.province})? Places currently used in routes cannot be deleted.",
            confirmLabel = "Delete",
            onConfirm = {
                onDeletePlace(place)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}

@Composable
private fun PlaceCard(
    place: PlaceEntity,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("place_card_${place.placeId}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                Row(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = place.placeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${place.municipalityCity}, ${place.province}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = MoneyFormatter.formatKm(place.registeredKm),
                        style = MonoMetricMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (place.description.isNotBlank()) {
                Text(
                    text = place.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActiveStatusPill(isActive = place.isActive)
                    Text(
                        text = "ID #${place.placeId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onToggleActive,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(if (place.isActive) "Deactivate" else "Activate")
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_place_${place.placeId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit ${place.placeName}"
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_place_${place.placeId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${place.placeName}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceEditorDialog(
    existing: PlaceEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, city: String, province: String, km: String, description: String, isActive: Boolean) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.placeName ?: "") }
    var city by remember(existing) { mutableStateOf(existing?.municipalityCity ?: "") }
    var province by remember(existing) { mutableStateOf(existing?.province ?: "") }
    var kmText by remember(existing) {
        mutableStateOf(
            when {
                existing == null -> "00"
                existing.registeredKm.compareTo(java.math.BigDecimal.ZERO) == 0 -> "00"
                else -> existing.registeredKm.stripTrailingZeros().toPlainString()
            }
        )
    }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var isActive by remember(existing) { mutableStateOf(existing?.isActive ?: true) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "Register New Place" else "Edit Place")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; localError = null },
                    label = { Text("Place Name *") },
                    placeholder = { Text("e.g. Dau Terminal") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("place_name_input")
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; localError = null },
                    label = { Text("Municipality / City *") },
                    placeholder = { Text("e.g. Mabalacat City") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("place_city_input")
                )
                OutlinedTextField(
                    value = province,
                    onValueChange = { province = it; localError = null },
                    label = { Text("Province *") },
                    placeholder = { Text("e.g. Pampanga") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("place_province_input")
                )
                OutlinedTextField(
                    value = kmText,
                    onValueChange = { kmText = it; localError = null },
                    label = { Text("Reference Kilometer (KM) *") },
                    placeholder = { Text("00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    supportingText = { Text("Enter 00 (or 0) for origin hubs, or distance in KM") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("place_km_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("place_desc_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active Status", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        modifier = Modifier.testTag("place_active_switch")
                    )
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
                    val parsedKm = kmText.trim().toBigDecimalOrNull()
                    when {
                        name.isBlank() -> localError = "Place name is required."
                        city.isBlank() -> localError = "Municipality / City is required."
                        province.isBlank() -> localError = "Province is required."
                        parsedKm == null || parsedKm < java.math.BigDecimal.ZERO ->
                            localError = "Enter a valid non-negative KM value."
                        else -> onSave(name, city, province, kmText, description, isActive)
                    }
                },
                modifier = Modifier.testTag("save_place_button")
            ) {
                Text(if (existing == null) "Register" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
