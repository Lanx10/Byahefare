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
import androidx.compose.material.icons.rounded.DepartureBoard
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.TerminalEntity
import com.example.domain.MoneyFormatter
import com.example.ui.components.ActiveStatusPill
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TransitSearchBar
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.viewmodel.TerminalStatusFilter
import com.example.ui.viewmodel.TerminalsUiState
import java.math.BigDecimal

@Composable
fun TerminalsScreen(
    uiState: TerminalsUiState,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (TerminalStatusFilter) -> Unit,
    onSaveTerminal: (
        editingId: Long?,
        terminalName: String,
        kmText: String,
        expressKmText: String,
        description: String,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleActive: (TerminalEntity) -> Unit,
    onDeleteTerminal: (TerminalEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingTerminal by remember { mutableStateOf<TerminalEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<TerminalEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingTerminal = null
                    showEditor = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "Add terminal") },
                text = { Text("Add Terminal") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_terminal_fab")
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
                        Column {
                            Text(
                                text = "Registered Terminals",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "${uiState.totalCount} terminals used as Route Start & End hubs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        TransitSearchBar(
                            query = uiState.searchQuery,
                            onQueryChange = onSearchChange,
                            placeholder = "Search registered terminals...",
                            testTag = "terminal_search_input"
                        )

                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TerminalStatusFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = uiState.statusFilter == filter,
                                    onClick = { onStatusFilterChange(filter) },
                                    label = { Text(filter.label) },
                                    modifier = Modifier.testTag("terminal_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (uiState.terminals.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.DepartureBoard,
                            title = "No matching terminals",
                            message = if (uiState.searchQuery.isNotBlank()) {
                                "Try clearing your search or filter to see registered terminals."
                            } else {
                                "Register starting and ending bus terminals with their kilometer markers for building routes."
                            },
                            actionLabel = "Register Terminal",
                            onAction = {
                                editingTerminal = null
                                showEditor = true
                            }
                        )
                    }
                } else {
                    items(uiState.terminals, key = { it.terminalId }) { terminal ->
                        TerminalCard(
                            terminal = terminal,
                            onEdit = {
                                editingTerminal = terminal
                                showEditor = true
                            },
                            onToggleActive = { onToggleActive(terminal) },
                            onDelete = { deleteCandidate = terminal }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        TerminalEditorDialog(
            existing = editingTerminal,
            onDismiss = { showEditor = false },
            onSave = { name, km, expressKm, desc, active ->
                onSaveTerminal(editingTerminal?.terminalId, name, km, expressKm, desc, active) {
                    showEditor = false
                }
            }
        )
    }

    deleteCandidate?.let { terminal ->
        ConfirmActionDialog(
            title = "Delete Terminal?",
            body = "Delete \"${terminal.terminalName}\"? Terminals assigned to existing routes cannot be deleted.",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteTerminal(terminal)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}

@Composable
private fun TerminalCard(
    terminal: TerminalEntity,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("terminal_card_${terminal.terminalId}"),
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
                Row(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsBus,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = terminal.terminalName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Terminal Hub",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = MoneyFormatter.formatKm(terminal.registeredKm),
                            style = MonoMetricMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    terminal.expressRegisteredKm?.let { expKm ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Express ${MoneyFormatter.formatKm(expKm)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (terminal.description.isNotBlank()) {
                Text(
                    text = terminal.description,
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
                    ActiveStatusPill(isActive = terminal.isActive)
                    Text(
                        text = "ID #${terminal.terminalId}",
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
                        Text(if (terminal.isActive) "Deactivate" else "Activate")
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_terminal_${terminal.terminalId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit ${terminal.terminalName}"
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_terminal_${terminal.terminalId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${terminal.terminalName}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TerminalEditorDialog(
    existing: TerminalEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, km: String, expressKm: String, description: String, isActive: Boolean) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.terminalName ?: "") }
    var kmText by remember(existing) {
        mutableStateOf(
            when {
                existing == null -> "00"
                existing.registeredKm.compareTo(BigDecimal.ZERO) == 0 -> "00"
                else -> existing.registeredKm.stripTrailingZeros().toPlainString()
            }
        )
    }
    var expressKmText by remember(existing) {
        mutableStateOf(
            existing?.expressRegisteredKm?.let {
                if (it.compareTo(BigDecimal.ZERO) == 0) "00"
                else it.stripTrailingZeros().toPlainString()
            } ?: ""
        )
    }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var isActive by remember(existing) { mutableStateOf(existing?.isActive ?: true) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                text = if (existing == null) "Register New Terminal" else "Edit Terminal",
                fontWeight = FontWeight.Bold
            )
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
                    label = { Text("Terminal Name *") },
                    placeholder = { Text("e.g. Pasay Terminal") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("terminal_name_input")
                )
                OutlinedTextField(
                    value = kmText,
                    onValueChange = { kmText = it; localError = null },
                    label = { Text("Registered Kilometer (KM) *") },
                    placeholder = { Text("00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    supportingText = { Text("Used to order route stops (Lowest → Highest or Highest → Lowest)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("terminal_km_input")
                )
                OutlinedTextField(
                    value = expressKmText,
                    onValueChange = { expressKmText = it; localError = null },
                    label = { Text("Express Registered KM (Optional)") },
                    placeholder = { Text("Leave blank if same as regular KM") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    supportingText = { Text("Only used when Express button is turned ON on Calculator") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("terminal_express_km_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("terminal_desc_input")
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
                        modifier = Modifier.testTag("terminal_active_switch")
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
                    val parsedExpressKm = if (expressKmText.trim().isEmpty()) {
                        null
                    } else {
                        expressKmText.trim().toBigDecimalOrNull()
                    }
                    when {
                        name.isBlank() -> localError = "Terminal name is required."
                        parsedKm == null || parsedKm < BigDecimal.ZERO ->
                            localError = "Enter a valid non-negative KM value."
                        expressKmText.trim().isNotEmpty() &&
                            (parsedExpressKm == null || parsedExpressKm < BigDecimal.ZERO) ->
                            localError = "Enter a valid non-negative Express KM or leave blank."
                        else -> onSave(name, kmText, expressKmText, description, isActive)
                    }
                },
                modifier = Modifier.testTag("save_terminal_button")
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
