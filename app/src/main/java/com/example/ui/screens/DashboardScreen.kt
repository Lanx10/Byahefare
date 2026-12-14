package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DepartureBoard
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.MoneyFormatter
import com.example.ui.components.ActiveStatusPill
import com.example.ui.components.MetricStatCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoCodeSmall
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.viewmodel.DashboardUiState

enum class AppDestination {
    DASHBOARD,
    CALCULATOR,
    TERMINALS,
    PLACES,
    ROUTES,
    GROUPS,
    HISTORY,
    SETTINGS
}

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 720.dp
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1040.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    HeroBannerCard(
                        defaultRate = uiState.defaultRatePerKm,
                        currencySymbol = uiState.currencySymbol,
                        onOpenCalculator = { onNavigate(AppDestination.CALCULATOR) }
                    )
                }

                // Core Metrics Grid
                item {
                    if (isWide) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricStatCard(
                                    title = "Terminals",
                                    value = uiState.totalTerminals.toString(),
                                    subtitle = "${uiState.activeTerminals} active hubs",
                                    icon = Icons.Rounded.DepartureBoard,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    onClick = { onNavigate(AppDestination.TERMINALS) },
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    title = "Registered Places",
                                    value = uiState.totalPlaces.toString(),
                                    subtitle = "${uiState.activePlaces} active stops",
                                    icon = Icons.Rounded.Place,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onClick = { onNavigate(AppDestination.PLACES) },
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    title = "Total Routes",
                                    value = uiState.totalRoutes.toString(),
                                    subtitle = "${uiState.activeRoutes} active routes",
                                    icon = Icons.Rounded.Route,
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    onClick = { onNavigate(AppDestination.ROUTES) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricStatCard(
                                    title = "Route Groups",
                                    value = uiState.totalGroups.toString(),
                                    subtitle = "Corridor groups",
                                    icon = Icons.Rounded.FolderCopy,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    onClick = { onNavigate(AppDestination.GROUPS) },
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    title = "Trip History",
                                    value = "${uiState.totalTrips} trips",
                                    subtitle = "${uiState.totalTicketsIssued} tickets • ${MoneyFormatter.formatCurrency(uiState.totalRevenue, uiState.currencySymbol)}",
                                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onClick = { onNavigate(AppDestination.HISTORY) },
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    title = "Default Rate",
                                    value = MoneyFormatter.formatCurrency(uiState.defaultRatePerKm, uiState.currencySymbol) + "/KM",
                                    subtitle = "Min ${MoneyFormatter.formatCurrency(uiState.minimumFare, uiState.currencySymbol)} / ${MoneyFormatter.formatKm(uiState.minimumKm)}",
                                    icon = Icons.Rounded.Payments,
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    onClick = { onNavigate(AppDestination.SETTINGS) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricStatCard(
                                    title = "Terminals",
                                    value = uiState.totalTerminals.toString(),
                                    subtitle = "${uiState.activeTerminals} active",
                                    icon = Icons.Rounded.DepartureBoard,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    onClick = { onNavigate(AppDestination.TERMINALS) },
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    title = "Places",
                                    value = uiState.totalPlaces.toString(),
                                    subtitle = "${uiState.activePlaces} active",
                                    icon = Icons.Rounded.Place,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onClick = { onNavigate(AppDestination.PLACES) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricStatCard(
                                    title = "Routes",
                                    value = uiState.totalRoutes.toString(),
                                    subtitle = "${uiState.activeRoutes} active",
                                    icon = Icons.Rounded.Route,
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    onClick = { onNavigate(AppDestination.ROUTES) },
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    title = "Trip History",
                                    value = "${uiState.totalTrips} trips",
                                    subtitle = "${uiState.totalTicketsIssued} tix • ${MoneyFormatter.formatCurrency(uiState.totalRevenue, uiState.currencySymbol)}",
                                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onClick = { onNavigate(AppDestination.HISTORY) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Quick Modules Shortcuts
                item {
                    QuickActionsCard(onNavigate = onNavigate)
                }

                // Configured Peso per KM Rates
                item {
                    ConfiguredRatesCard(
                        rates = uiState.configuredRatesSummary,
                        currencySymbol = uiState.currencySymbol,
                        onConfigure = { onNavigate(AppDestination.SETTINGS) }
                    )
                }

                // Recent Places & Recent Routes
                item {
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RecentPlacesCard(
                                uiState = uiState,
                                onViewAll = { onNavigate(AppDestination.PLACES) },
                                modifier = Modifier.weight(1f)
                            )
                            RecentRoutesCard(
                                uiState = uiState,
                                onViewAll = { onNavigate(AppDestination.ROUTES) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            RecentPlacesCard(
                                uiState = uiState,
                                onViewAll = { onNavigate(AppDestination.PLACES) }
                            )
                            RecentRoutesCard(
                                uiState = uiState,
                                onViewAll = { onNavigate(AppDestination.ROUTES) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroBannerCard(
    defaultRate: java.math.BigDecimal,
    currencySymbol: String,
    onOpenCalculator: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_transit_hero_1797134809687),
                contentDescription = stringResource(R.string.cd_transit_hero),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xD90E7490),
                                Color(0xB30891B2),
                                Color(0x6606B6D4)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 184.dp)
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = "100% Offline",
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "100% Offline SQLite",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFD97706)
                    ) {
                        Text(
                            text = "${MoneyFormatter.formatCurrency(defaultRate, currencySymbol)}/KM",
                            style = MonoCodeSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Route Fare & Ticketing",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Button(
                        onClick = onOpenCalculator,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFBBF24),
                            contentColor = Color(0xFF291400)
                        ),
                        modifier = Modifier.testTag("dashboard_open_calculator_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Fare Calculator", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionsCard(onNavigate: (AppDestination) -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumns = maxWidth < 340.dp
            val items = listOf(
                Triple("Terminals", Icons.Rounded.DepartureBoard, AppDestination.TERMINALS),
                Triple("Places", Icons.Rounded.Place, AppDestination.PLACES),
                Triple("Routes", Icons.Rounded.Route, AppDestination.ROUTES),
                Triple("Groups", Icons.Rounded.FolderCopy, AppDestination.GROUPS),
                Triple("Calculator", Icons.Rounded.Calculate, AppDestination.CALCULATOR),
                Triple("Trip History", Icons.Rounded.ConfirmationNumber, AppDestination.HISTORY),
                Triple("Settings", Icons.Rounded.Settings, AppDestination.SETTINGS)
            )
            val cols = if (useTwoColumns) 2 else 3

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Transit Modules",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                items.chunked(cols).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (label, icon, dest) ->
                            QuickModuleButton(
                                label = label,
                                icon = icon,
                                onClick = { onNavigate(dest) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickModuleButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ConfiguredRatesCard(
    rates: List<Pair<String, java.math.BigDecimal>>,
    currencySymbol: String,
    onConfigure: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Configured Peso per KM Rates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                OutlinedButton(onClick = onConfigure) {
                    Text("Configure")
                }
            }
            rates.forEachIndexed { index, (label, rate) ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    StatusPill(
                        label = "${MoneyFormatter.formatCurrency(rate, currencySymbol)} / KM",
                        containerColor = if (index == 0) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (index == 0) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentPlacesCard(
    uiState: DashboardUiState,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recently Added Places",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                OutlinedButton(onClick = onViewAll) {
                    Text("Manage")
                }
            }
            if (uiState.recentPlaces.isEmpty()) {
                Text(
                    text = "No places registered yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                uiState.recentPlaces.forEachIndexed { index, place ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = place.placeName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val locationLabel = listOf(place.municipalityCity, place.province)
                                .filter { it.isNotBlank() }
                                .joinToString(", ")
                            if (locationLabel.isNotBlank()) {
                                Text(
                                    text = locationLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = MoneyFormatter.formatKm(place.registeredKm),
                            style = MonoMetricMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentRoutesCard(
    uiState: DashboardUiState,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recently Updated Routes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                OutlinedButton(onClick = onViewAll) {
                    Text("Manage")
                }
            }
            if (uiState.recentRoutes.isEmpty()) {
                Text(
                    text = "No routes configured yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                uiState.recentRoutes.forEachIndexed { index, routeWithStops ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = routeWithStops.route.routeName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${routeWithStops.placeOnlyStops.size} stops • ${MoneyFormatter.formatKm(routeWithStops.route.totalDistanceKm)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ActiveStatusPill(isActive = routeWithStops.route.isActive)
                    }
                }
            }
        }
    }
}

