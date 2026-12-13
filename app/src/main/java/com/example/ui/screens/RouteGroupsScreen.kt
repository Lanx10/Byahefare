package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.data.local.RouteGroupWithRoutes
import com.example.data.local.RouteWithStops
import com.example.domain.MoneyFormatter
import com.example.ui.components.ActiveStatusPill
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TransitSearchBar
import com.example.ui.viewmodel.RoutesUiState

@Composable
fun RouteGroupsScreen(
    uiState: RoutesUiState,
    onGroupSearchChange: (String) -> Unit,
    onSaveGroup: (
        editingGroupId: Long?,
        groupName: String,
        description: String,
        assignedRouteIds: Set<Long>,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteGroup: (Long, String) -> Unit,
    onRemoveRouteFromGroup: (groupId: Long, routeId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<RouteGroupWithRoutes?>(null) }
    var deleteCandidate by remember { mutableStateOf<RouteGroupWithRoutes?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingGroup = null
                    showEditor = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "Create route group") },
                text = { Text("New Group") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_group_fab")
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
                            text = "Route Groups",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Organize existing routes into regional corridors without duplicating records",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        TransitSearchBar(
                            query = uiState.groupSearchQuery,
                            onQueryChange = onGroupSearchChange,
                            placeholder = "Search route groups or assigned routes...",
                            testTag = "group_search_input"
                        )
                    }
                }

                if (uiState.filteredGroups.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.FolderCopy,
                            title = "No route groups found",
                            message = "Create groups such as Northern Luzon Routes or Metro Manila Routes and assign existing routes.",
                            actionLabel = "Create Group",
                            onAction = {
                                editingGroup = null
                                showEditor = true
                            }
                        )
                    }
                } else {
                    items(uiState.filteredGroups, key = { it.group.groupId }) { groupWithRoutes ->
                        RouteGroupCard(
                            groupWithRoutes = groupWithRoutes,
                            onEdit = {
                                editingGroup = groupWithRoutes
                                showEditor = true
                            },
                            onDelete = { deleteCandidate = groupWithRoutes },
                            onRemoveRoute = { routeId ->
                                onRemoveRouteFromGroup(groupWithRoutes.group.groupId, routeId)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        RouteGroupEditorDialog(
            existing = editingGroup,
            allRoutes = uiState.allRoutesUnfiltered,
            onDismiss = { showEditor = false },
            onSave = { name, desc, selectedIds ->
                onSaveGroup(editingGroup?.group?.groupId, name, desc, selectedIds) {
                    showEditor = false
                }
            }
        )
    }

    deleteCandidate?.let { group ->
        ConfirmActionDialog(
            title = "Delete Route Group?",
            body = "Delete group \"${group.group.groupName}\"? Routes inside this group will NOT be deleted.",
            confirmLabel = "Delete Group",
            onConfirm = {
                onDeleteGroup(group.group.groupId, group.group.groupName)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}

@Composable
private fun RouteGroupCard(
    groupWithRoutes: RouteGroupWithRoutes,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRemoveRoute: (Long) -> Unit
) {
    val group = groupWithRoutes.group
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("group_card_${group.groupId}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = group.groupName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        StatusPill(
                            label = "${groupWithRoutes.routes.size} routes",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                    if (group.description.isNotBlank()) {
                        Text(
                            text = group.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit ${group.groupName}")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${group.groupName}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (groupWithRoutes.routes.isEmpty()) {
                Text(
                    text = "No routes assigned yet. Tap Edit to assign existing routes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                groupWithRoutes.routes.forEach { route ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val isNarrowRow = maxWidth < 340.dp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Route,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = route.routeName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${route.originName} → ${route.destinationName} • ${MoneyFormatter.formatKm(route.totalDistanceKm)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (isNarrowRow) {
                                            ActiveStatusPill(isActive = route.isActive)
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!isNarrowRow) {
                                        ActiveStatusPill(isActive = route.isActive)
                                    }
                                    IconButton(
                                        onClick = { onRemoveRoute(route.routeId) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove ${route.routeName} from group",
                                            modifier = Modifier.size(18.dp)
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
}

@Composable
private fun RouteGroupEditorDialog(
    existing: RouteGroupWithRoutes?,
    allRoutes: List<RouteWithStops>,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, assignedRouteIds: Set<Long>) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.group?.groupName ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.group?.description ?: "") }
    val selectedRouteIds = remember(existing) {
        mutableStateListOf<Long>().apply {
            existing?.routes?.forEach { add(it.routeId) }
        }
    }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text(if (existing == null) "Create Route Group" else "Edit Route Group", fontWeight = FontWeight.Bold) },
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
                    label = { Text("Group Name *") },
                    placeholder = { Text("e.g. Northern Luzon Routes") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Text(
                    text = "Assign Existing Routes (${selectedRouteIds.size} selected)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (allRoutes.isEmpty()) {
                    Text(
                        text = "No routes available yet. Create routes first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    allRoutes.forEach { routeWithStops ->
                        val rId = routeWithStops.route.routeId
                        val checked = rId in selectedRouteIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedRouteIds.remove(rId) else selectedRouteIds.add(rId)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (rId !in selectedRouteIds) selectedRouteIds.add(rId)
                                    } else {
                                        selectedRouteIds.remove(rId)
                                    }
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = routeWithStops.route.routeName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${MoneyFormatter.formatKm(routeWithStops.route.totalDistanceKm)} • ${routeWithStops.orderedStops.size} stops",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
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
                    if (name.isBlank()) {
                        localError = "Group name is required."
                    } else {
                        onSave(name, description, selectedRouteIds.toSet())
                    }
                },
                modifier = Modifier.testTag("save_group_button")
            ) {
                Text(if (existing == null) "Create" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
