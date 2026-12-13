package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DepartureBoard
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DepartureBoard
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.repository.TransitRepository
import com.example.ui.screens.AppDestination
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PlacesScreen
import com.example.ui.screens.RouteGroupsScreen
import com.example.ui.screens.RoutesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TerminalsScreen
import com.example.ui.screens.TicketHistoryScreen
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SignalEmerald
import com.example.ui.viewmodel.CalculatorViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.PlacesViewModel
import com.example.ui.viewmodel.RoutesViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.TerminalsViewModel
import com.example.ui.viewmodel.TransitViewModelFactory
import kotlinx.coroutines.delay

private enum class CompactTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    CALCULATOR("Fare", Icons.Rounded.Calculate, Icons.Outlined.Calculate, "nav_calculator"),
    NETWORK("Network", Icons.Rounded.Route, Icons.Outlined.Route, "nav_network"),
    HISTORY("Trips", Icons.Rounded.ConfirmationNumber, Icons.Outlined.ConfirmationNumber, "nav_history"),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

private data class RailItemSpec(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ByaheFareApp() {
    val context = LocalContext.current
    val repository = remember(context) {
        TransitRepository(AppDatabase.getInstance(context))
    }
    val factory = remember(repository) { TransitViewModelFactory(repository) }

    val dashboardVm: DashboardViewModel = viewModel(factory = factory)
    val terminalsVm: TerminalsViewModel = viewModel(factory = factory)
    val placesVm: PlacesViewModel = viewModel(factory = factory)
    val routesVm: RoutesViewModel = viewModel(factory = factory)
    val calculatorVm: CalculatorViewModel = viewModel(factory = factory)
    val settingsVm: SettingsViewModel = viewModel(factory = factory)

    val dashboardState by dashboardVm.uiState.collectAsStateWithLifecycle()
    val terminalsState by terminalsVm.uiState.collectAsStateWithLifecycle()
    val placesState by placesVm.uiState.collectAsStateWithLifecycle()
    val routesState by routesVm.uiState.collectAsStateWithLifecycle()
    val calculatorState by calculatorVm.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
    var lastNetworkSubDestination by rememberSaveable { mutableStateOf(AppDestination.ROUTES) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Forward ViewModel feedback messages & validation errors to Snackbar
    val activeFeedback = listOfNotNull(
        terminalsState.errorMessage ?: terminalsState.message,
        placesState.errorMessage ?: placesState.message,
        routesState.errorMessage ?: routesState.message,
        calculatorState.errorMessage ?: calculatorState.message,
        settingsState.errorMessage ?: settingsState.message
    ).firstOrNull()

    LaunchedEffect(activeFeedback) {
        if (activeFeedback != null) {
            snackbarHostState.showSnackbar(activeFeedback)
            terminalsVm.clearFeedback()
            placesVm.clearFeedback()
            routesVm.clearFeedback()
            calculatorVm.clearFeedback()
            settingsVm.clearFeedback()
        }
    }

    LaunchedEffect(calculatorState.ticketRecordedNotice?.id) {
        if (calculatorState.ticketRecordedNotice != null) {
            delay(2600)
            calculatorVm.dismissTicketRecordedNotice()
        }
    }

    val navigateTo: (AppDestination) -> Unit = { dest ->
        if (dest == AppDestination.TERMINALS ||
            dest == AppDestination.PLACES ||
            dest == AppDestination.ROUTES ||
            dest == AppDestination.GROUPS
        ) {
            lastNetworkSubDestination = dest
        }
        currentDestination = dest
    }

    BackHandler(enabled = currentDestination != AppDestination.DASHBOARD) {
        currentDestination = AppDestination.DASHBOARD
    }

    val railItems = remember {
        listOf(
            RailItemSpec(AppDestination.DASHBOARD, "Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "rail_dashboard"),
            RailItemSpec(AppDestination.CALCULATOR, "Calculator", Icons.Rounded.Calculate, Icons.Outlined.Calculate, "rail_calculator"),
            RailItemSpec(AppDestination.TERMINALS, "Terminals", Icons.Rounded.DepartureBoard, Icons.Outlined.DepartureBoard, "rail_terminals"),
            RailItemSpec(AppDestination.PLACES, "Places", Icons.Rounded.Place, Icons.Outlined.Place, "rail_places"),
            RailItemSpec(AppDestination.ROUTES, "Routes", Icons.Rounded.Route, Icons.Outlined.Route, "rail_routes"),
            RailItemSpec(AppDestination.GROUPS, "Groups", Icons.Rounded.FolderCopy, Icons.Outlined.FolderCopy, "rail_groups"),
            RailItemSpec(AppDestination.HISTORY, "Trips", Icons.Rounded.ConfirmationNumber, Icons.Outlined.ConfirmationNumber, "rail_history"),
            RailItemSpec(AppDestination.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "rail_settings")
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsBus,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    val activeCompactTab = when (currentDestination) {
                        AppDestination.DASHBOARD -> CompactTab.DASHBOARD
                        AppDestination.CALCULATOR -> CompactTab.CALCULATOR
                        AppDestination.TERMINALS,
                        AppDestination.PLACES,
                        AppDestination.ROUTES,
                        AppDestination.GROUPS -> CompactTab.NETWORK
                        AppDestination.HISTORY -> CompactTab.HISTORY
                        AppDestination.SETTINGS -> CompactTab.SETTINGS
                    }
                    NavigationBar {
                        CompactTab.entries.forEach { tab ->
                            val selected = activeCompactTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    when (tab) {
                                        CompactTab.DASHBOARD -> navigateTo(AppDestination.DASHBOARD)
                                        CompactTab.CALCULATOR -> navigateTo(AppDestination.CALCULATOR)
                                        CompactTab.NETWORK -> navigateTo(lastNetworkSubDestination)
                                        CompactTab.HISTORY -> navigateTo(AppDestination.HISTORY)
                                        CompactTab.SETTINGS -> navigateTo(AppDestination.SETTINGS)
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        railItems.forEach { item ->
                            val selected = currentDestination == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val isNetworkTab = currentDestination == AppDestination.TERMINALS ||
                        currentDestination == AppDestination.PLACES ||
                        currentDestination == AppDestination.ROUTES ||
                        currentDestination == AppDestination.GROUPS

                    if (!useNavigationRail && isNetworkTab) {
                        val subTabs = listOf(
                            AppDestination.TERMINALS to "Terminals",
                            AppDestination.PLACES to "Places",
                            AppDestination.ROUTES to "Routes",
                            AppDestination.GROUPS to "Groups"
                        )
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            if (maxWidth >= 420.dp) {
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    subTabs.forEachIndexed { index, (dest, label) ->
                                        SegmentedButton(
                                            selected = currentDestination == dest,
                                            onClick = { navigateTo(dest) },
                                            shape = SegmentedButtonDefaults.itemShape(index = index, count = subTabs.size),
                                            modifier = Modifier.testTag("network_segment_${label.lowercase()}")
                                        ) {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    subTabs.forEach { (dest, label) ->
                                        FilterChip(
                                            selected = currentDestination == dest,
                                            onClick = { navigateTo(dest) },
                                            label = {
                                                Text(
                                                    text = label,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag("network_segment_${label.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (currentDestination) {
                            AppDestination.DASHBOARD -> DashboardScreen(
                                uiState = dashboardState,
                                onNavigate = navigateTo
                            )

                            AppDestination.CALCULATOR -> CalculatorScreen(
                                uiState = calculatorState,
                                onSelectTrip = calculatorVm::selectTrip,
                                onCreateTrip = { routeId, name, notes, onSuccess ->
                                    calculatorVm.createTrip(
                                        routeId = routeId,
                                        tripName = name,
                                        notes = notes,
                                        selectAfterCreate = true,
                                        onSuccess = onSuccess
                                    )
                                },
                                onSelectRoute = calculatorVm::selectRoute,
                                onSelectOrigin = calculatorVm::selectOriginStop,
                                onSelectDestination = calculatorVm::selectDestinationStop,
                                onSetDiscountApplied = calculatorVm::setDiscountApplied,
                                onSetExpressMode = calculatorVm::setExpressMode,
                                onSetPassengerCount = calculatorVm::setPassengerCount,
                                onIssueTicket = calculatorVm::issueTicket,
                                onGoToRoutes = { navigateTo(AppDestination.ROUTES) }
                            )

                            AppDestination.TERMINALS -> TerminalsScreen(
                                uiState = terminalsState,
                                onSearchChange = terminalsVm::onSearchChange,
                                onStatusFilterChange = terminalsVm::onStatusFilterChange,
                                onSaveTerminal = terminalsVm::saveTerminal,
                                onToggleActive = terminalsVm::toggleTerminalActive,
                                onDeleteTerminal = terminalsVm::deleteTerminal
                            )

                            AppDestination.PLACES -> PlacesScreen(
                                uiState = placesState,
                                onSearchChange = placesVm::onSearchChange,
                                onStatusFilterChange = placesVm::onStatusFilterChange,
                                onSavePlace = placesVm::savePlace,
                                onToggleActive = placesVm::togglePlaceActive,
                                onDeletePlace = placesVm::deletePlace
                            )

                            AppDestination.ROUTES -> RoutesScreen(
                                uiState = routesState,
                                onSearchChange = routesVm::onRouteSearchChange,
                                onGroupFilterSelect = routesVm::onGroupFilterSelect,
                                onSaveRoute = routesVm::saveRoute,
                                onDeleteRoute = routesVm::deleteRoute
                            )

                            AppDestination.GROUPS -> RouteGroupsScreen(
                                uiState = routesState,
                                onGroupSearchChange = routesVm::onGroupSearchChange,
                                onSaveGroup = routesVm::saveRouteGroup,
                                onDeleteGroup = routesVm::deleteRouteGroup,
                                onRemoveRouteFromGroup = routesVm::removeRouteFromGroup
                            )

                            AppDestination.HISTORY -> TicketHistoryScreen(
                                uiState = calculatorState,
                                onSearchChange = calculatorVm::onTicketSearchChange,
                                onSelectTripForCalculator = calculatorVm::selectTrip,
                                onCreateTrip = { routeId, name, notes, onSuccess ->
                                    calculatorVm.createTrip(
                                        routeId = routeId,
                                        tripName = name,
                                        notes = notes,
                                        selectAfterCreate = true,
                                        onSuccess = onSuccess
                                    )
                                },
                                onRenameTrip = { tripId, routeId, name, notes, onSuccess ->
                                    calculatorVm.renameTrip(
                                        tripId = tripId,
                                        routeId = routeId,
                                        tripName = name,
                                        notes = notes,
                                        onSuccess = onSuccess
                                    )
                                },
                                onDeleteTrip = calculatorVm::deleteTrip,
                                onDeleteTicket = calculatorVm::deleteTicket,
                                onClearAllTickets = calculatorVm::clearTicketHistory,
                                onOpenCalculator = { navigateTo(AppDestination.CALCULATOR) }
                            )

                            AppDestination.SETTINGS -> SettingsScreen(
                                uiState = settingsState,
                                onSaveFareConfig = settingsVm::saveFareConfig,
                                onFetchGitHubUpdate = settingsVm::fetchGitHubUpdate,
                                onUpdateRouteRate = settingsVm::updateRouteRateOverride,
                                onGenerateBackupJson = settingsVm::generateBackupJson,
                                onBackupExported = settingsVm::onBackupExported,
                                onValidateImportedBackup = settingsVm::validateImportedBackup,
                                onConfirmRestoreBackup = settingsVm::confirmRestoreBackup,
                                onCancelRestorePreview = settingsVm::cancelRestorePreview
                            )
                        }
                    }
                }
            }
        }

        // Top-right sliding notification when a ticket is recorded (no blocking popup)
        val notice = calculatorState.ticketRecordedNotice
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 12.dp, end = 12.dp),
            contentAlignment = Alignment.TopEnd
        ) {
            AnimatedVisibility(
                visible = notice != null,
                enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
            ) {
                if (notice != null) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, SignalEmerald),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .clickable { calculatorVm.dismissTicketRecordedNotice() }
                            .testTag("ticket_recorded_notification")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Ticket recorded",
                                tint = SignalEmerald,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = "Ticket is recorded",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(notice.ticketNumber)
                                        append(" • ")
                                        append(notice.amountText)
                                        if (notice.isExpress) {
                                            append(" • Express")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
