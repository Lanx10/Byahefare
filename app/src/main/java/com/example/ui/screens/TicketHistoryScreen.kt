package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.local.TicketEntity
import com.example.domain.MoneyFormatter
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TicketReceiptCard
import com.example.ui.components.TransitSearchBar
import com.example.ui.theme.MonoCodeSmall
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.viewmodel.CalculatorUiState
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TicketHistoryScreen(
    uiState: CalculatorUiState,
    onSearchChange: (String) -> Unit,
    onDeleteTicket: (Long) -> Unit,
    onClearAllTickets: () -> Unit,
    onOpenCalculator: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTicket by remember { mutableStateOf<TicketEntity?>(null) }
    var ticketToDelete by remember { mutableStateOf<TicketEntity?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val symbol = uiState.config.currencySymbol
    val totalFilteredRevenue = uiState.tickets.fold(BigDecimal.ZERO) { acc, t -> acc.add(t.totalAmount) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Ticket History",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "${uiState.tickets.size} tickets • Total ${MoneyFormatter.formatCurrency(totalFilteredRevenue, symbol)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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

                    TransitSearchBar(
                        query = uiState.ticketSearchQuery,
                        onQueryChange = onSearchChange,
                        placeholder = "Search ticket #, route, origin, or destination...",
                        testTag = "ticket_search_input"
                    )
                }
            }

            if (uiState.tickets.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ConfirmationNumber,
                        title = "No issued tickets yet",
                        message = "Use the Fare Calculator to compute passenger fares and generate official offline tickets.",
                        actionLabel = "Go to Calculator",
                        onAction = onOpenCalculator
                    )
                }
            } else {
                items(uiState.tickets, key = { it.ticketId }) { ticket ->
                    TicketHistoryRowCard(
                        ticket = ticket,
                        currencySymbol = symbol,
                        onView = { selectedTicket = ticket },
                        onDelete = { ticketToDelete = ticket }
                    )
                }
            }
        }
    }

    selectedTicket?.let { ticket ->
        AlertDialog(
            onDismissRequest = { selectedTicket = null },
            title = { Text("Ticket Receipt") },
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
            body = "Remove ticket ${ticket.ticketNumber} (${MoneyFormatter.formatCurrency(ticket.totalAmount, symbol)}) from local history?",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteTicket(ticket.ticketId)
                ticketToDelete = null
            },
            onDismiss = { ticketToDelete = null }
        )
    }

    if (showClearAllDialog) {
        ConfirmActionDialog(
            title = "Clear All Ticket History?",
            body = "This will permanently remove all ${uiState.tickets.size} ticket records from this device.",
            confirmLabel = "Clear All",
            onConfirm = {
                onClearAllTickets()
                showClearAllDialog = false
            },
            onDismiss = { showClearAllDialog = false }
        )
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
