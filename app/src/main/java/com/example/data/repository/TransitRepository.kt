package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.DatabaseSeeder
import com.example.data.local.FareConfigEntity
import com.example.data.local.PassengerCategoryEntity
import com.example.data.local.PlaceEntity
import com.example.data.local.RouteEntity
import com.example.data.local.RouteGroupAssignmentEntity
import com.example.data.local.RouteGroupEntity
import com.example.data.local.RouteGroupWithRoutes
import com.example.data.local.RouteStopEntity
import com.example.data.local.RouteWithStops
import com.example.data.local.TerminalEntity
import com.example.data.local.TicketEntity
import com.example.data.local.TripEntity
import com.example.data.local.TripWithTickets
import com.example.domain.BackupPayload
import com.example.domain.BackupPreview
import com.example.domain.BackupSerializer
import com.example.domain.DiscountType
import com.example.domain.FareCalculationResult
import com.example.domain.MoneyFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RouteStopDraft(
    val placeId: Long? = null,
    val terminalId: Long? = null,
    val placeName: String,
    val routeKmPosition: BigDecimal,
    val isTerminal: Boolean = terminalId != null
)

class TransitRepository(private val database: AppDatabase) {
    private val terminalDao = database.terminalDao()
    private val placeDao = database.placeDao()
    private val routeDao = database.routeDao()
    private val stopDao = database.routeStopDao()
    private val groupDao = database.routeGroupDao()
    private val configDao = database.fareConfigDao()
    private val categoryDao = database.passengerCategoryDao()
    private val tripDao = database.tripDao()
    private val ticketDao = database.ticketDao()

    val allTerminals: Flow<List<TerminalEntity>> = terminalDao.observeAllTerminals()
    val activeTerminals: Flow<List<TerminalEntity>> = terminalDao.observeActiveTerminals()
    val allPlaces: Flow<List<PlaceEntity>> = placeDao.observeAllPlaces()
    val recentPlaces: Flow<List<PlaceEntity>> = placeDao.observeRecentPlaces(5)
    val allRoutes: Flow<List<RouteWithStops>> = routeDao.observeAllRoutesWithStops()
    val recentRoutes: Flow<List<RouteWithStops>> = routeDao.observeRecentRoutesWithStops(5)
    val activeRoutes: Flow<List<RouteWithStops>> = routeDao.observeActiveRoutesWithStops()
    val allRouteGroups: Flow<List<RouteGroupWithRoutes>> = groupDao.observeAllGroupsWithRoutes()
    val fareConfig: Flow<FareConfigEntity> = configDao.observeConfig().map { it ?: FareConfigEntity() }
    val passengerCategories: Flow<List<PassengerCategoryEntity>> = categoryDao.observeAllCategories()
    val activePassengerCategories: Flow<List<PassengerCategoryEntity>> = categoryDao.observeActiveCategories()
    val allTripsWithTickets: Flow<List<TripWithTickets>> = tripDao.observeAllTripsWithTickets()
    val allTickets: Flow<List<TicketEntity>> = ticketDao.observeAllTickets()
    val recentTickets: Flow<List<TicketEntity>> = ticketDao.observeRecentTickets(5)

    suspend fun ensureInitialized() {
        DatabaseSeeder.seedIfEmpty(database)
    }

    // --- Terminal Management ---

    suspend fun saveTerminal(
        editingId: Long?,
        terminalName: String,
        registeredKm: BigDecimal,
        expressRegisteredKm: BigDecimal? = null,
        description: String = "",
        isActive: Boolean = true
    ): Result<Unit> = runCatching {
        val cleanName = terminalName.trim()
        require(cleanName.isNotEmpty()) { "Terminal name is required." }
        require(registeredKm >= BigDecimal.ZERO) { "Registered Kilometer must be 0 or greater." }
        if (expressRegisteredKm != null) {
            require(expressRegisteredKm >= BigDecimal.ZERO) { "Express Kilometer must be 0 or greater." }
        }

        val existing = terminalDao.findByNameIgnoreCase(cleanName)
        if (existing != null && existing.terminalId != (editingId ?: -1L)) {
            throw IllegalArgumentException("A terminal named \"$cleanName\" is already registered.")
        }

        val now = System.currentTimeMillis()
        if (editingId == null) {
            terminalDao.insertTerminal(
                TerminalEntity(
                    terminalName = cleanName,
                    registeredKm = registeredKm,
                    expressRegisteredKm = expressRegisteredKm,
                    description = description.trim(),
                    isActive = isActive,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            val current = terminalDao.getTerminalById(editingId)
                ?: throw IllegalArgumentException("Terminal not found.")
            terminalDao.updateTerminal(
                current.copy(
                    terminalName = cleanName,
                    registeredKm = registeredKm,
                    expressRegisteredKm = expressRegisteredKm,
                    description = description.trim(),
                    isActive = isActive,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun deleteTerminal(terminalId: Long): Result<Unit> = runCatching {
        val routeNames = (routeDao.getRouteNamesUsingTerminal(terminalId) +
            stopDao.getRouteNamesUsingTerminal(terminalId)).distinct()
        if (routeNames.isNotEmpty()) {
            val sample = routeNames.take(2).joinToString(", ")
            val suffix = if (routeNames.size > 2) " and ${routeNames.size - 2} more" else ""
            throw IllegalStateException(
                "Cannot delete this terminal because it is assigned to route(s): $sample$suffix. Deactivate it or edit those routes first."
            )
        }
        terminalDao.deleteTerminalById(terminalId)
    }

    // --- Place Management ---

    suspend fun savePlace(
        editingId: Long?,
        placeName: String,
        municipalityCity: String = "",
        province: String = "",
        registeredKm: BigDecimal,
        expressRegisteredKm: BigDecimal? = null,
        description: String,
        isActive: Boolean
    ): Result<Unit> = runCatching {
        val cleanName = placeName.trim()
        val cleanCity = municipalityCity.trim()
        val cleanProvince = province.trim()
        require(cleanName.isNotEmpty()) { "Place name is required." }
        require(registeredKm >= BigDecimal.ZERO) { "Registered Kilometer must be 0 or greater." }
        if (expressRegisteredKm != null) {
            require(expressRegisteredKm >= BigDecimal.ZERO) { "Express Kilometer must be 0 or greater." }
        }

        val existing = placeDao.findByNameIgnoreCase(cleanName)
        if (existing != null && existing.placeId != (editingId ?: -1L)) {
            throw IllegalArgumentException("A place named \"$cleanName\" is already registered.")
        }

        val now = System.currentTimeMillis()
        if (editingId == null) {
            placeDao.insertPlace(
                PlaceEntity(
                    placeName = cleanName,
                    municipalityCity = cleanCity,
                    province = cleanProvince,
                    registeredKm = registeredKm,
                    expressRegisteredKm = expressRegisteredKm,
                    description = description.trim(),
                    isActive = isActive,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            val current = placeDao.getPlaceById(editingId)
                ?: throw IllegalArgumentException("Place not found.")
            placeDao.updatePlace(
                current.copy(
                    placeName = cleanName,
                    municipalityCity = cleanCity,
                    province = cleanProvince,
                    registeredKm = registeredKm,
                    expressRegisteredKm = expressRegisteredKm,
                    description = description.trim(),
                    isActive = isActive,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun deletePlace(placeId: Long): Result<Unit> = runCatching {
        val routeNames = stopDao.getRouteNamesUsingPlace(placeId)
        if (routeNames.isNotEmpty()) {
            val sample = routeNames.take(2).joinToString(", ")
            val suffix = if (routeNames.size > 2) " and ${routeNames.size - 2} more" else ""
            throw IllegalStateException(
                "Cannot delete this place because it is assigned to route(s): $sample$suffix. Deactivate it or remove it from those routes first."
            )
        }
        placeDao.deletePlaceById(placeId)
    }

    // --- Route Management ---

    suspend fun saveRoute(
        editingRouteId: Long?,
        routeCode: String,
        routeName: String,
        startTerminalId: Long? = null,
        endTerminalId: Long? = null,
        pesoPerKmRate: BigDecimal?,
        isActive: Boolean,
        stops: List<RouteStopDraft>
    ): Result<Long> = runCatching {
        val cleanName = routeName.trim()
        val cleanCode = routeCode.trim().uppercase(Locale.US)
        require(cleanName.isNotEmpty()) { "Route name is required." }

        if (pesoPerKmRate != null) {
            require(pesoPerKmRate > BigDecimal.ZERO) { "Route Peso per KM rate must be greater than ₱0.00." }
        }

        val orderedStops: List<RouteStopDraft> = if (startTerminalId != null || endTerminalId != null) {
            require(startTerminalId != null && endTerminalId != null) {
                "Please select both a Starting Terminal and an Ending Terminal."
            }
            require(startTerminalId != endTerminalId) {
                "Starting Terminal and Ending Terminal must be different."
            }
            val startTerminal = terminalDao.getTerminalById(startTerminalId)
                ?: throw IllegalArgumentException("Selected Starting Terminal was not found.")
            val endTerminal = terminalDao.getTerminalById(endTerminalId)
                ?: throw IllegalArgumentException("Selected Ending Terminal was not found.")
            require(startTerminal.registeredKm != endTerminal.registeredKm) {
                "Starting Terminal and Ending Terminal cannot share the same registered KM."
            }

            val isDescending = startTerminal.registeredKm > endTerminal.registeredKm
            val intermediatePlaces = stops.filter { !it.isTerminal && it.placeId != null }
            val seenPlaceIds = mutableSetOf<Long>()
            for (stop in intermediatePlaces) {
                require(stop.routeKmPosition >= BigDecimal.ZERO) {
                    "Stop \"${stop.placeName}\" cannot have a negative kilometer position."
                }
                val pid = stop.placeId!!
                require(seenPlaceIds.add(pid)) {
                    "Duplicate stop \"${stop.placeName}\" detected. Each place can appear once in a route."
                }
            }

            val sortedIntermediate = if (isDescending) {
                intermediatePlaces.sortedByDescending { it.routeKmPosition }
            } else {
                intermediatePlaces.sortedBy { it.routeKmPosition }
            }

            val assembled = buildList {
                add(
                    RouteStopDraft(
                        placeId = null,
                        terminalId = startTerminal.terminalId,
                        placeName = startTerminal.terminalName,
                        routeKmPosition = startTerminal.registeredKm,
                        isTerminal = true
                    )
                )
                addAll(sortedIntermediate)
                add(
                    RouteStopDraft(
                        placeId = null,
                        terminalId = endTerminal.terminalId,
                        placeName = endTerminal.terminalName,
                        routeKmPosition = endTerminal.registeredKm,
                        isTerminal = true
                    )
                )
            }

            for (i in 1 until assembled.size) {
                val prev = assembled[i - 1]
                val curr = assembled[i]
                val validOrder = if (isDescending) {
                    curr.routeKmPosition < prev.routeKmPosition
                } else {
                    curr.routeKmPosition > prev.routeKmPosition
                }
                require(validOrder) {
                    if (isDescending) {
                        "For Highest-to-Lowest KM (${startTerminal.registeredKm} → ${endTerminal.registeredKm}), \"${curr.placeName}\" (${curr.routeKmPosition} KM) must be lower than \"${prev.placeName}\" (${prev.routeKmPosition} KM)."
                    } else {
                        "For Lowest-to-Highest KM (${startTerminal.registeredKm} → ${endTerminal.registeredKm}), \"${curr.placeName}\" (${curr.routeKmPosition} KM) must be greater than \"${prev.placeName}\" (${prev.routeKmPosition} KM)."
                    }
                }
            }
            assembled
        } else {
            require(stops.size >= 2) { "A route must have at least 2 stops (origin and destination)." }
            val seenPlaceIds = mutableSetOf<Long>()
            val seenTerminalIds = mutableSetOf<Long>()
            for (stop in stops) {
                require(stop.routeKmPosition >= BigDecimal.ZERO) {
                    "Stop \"${stop.placeName}\" cannot have a negative kilometer position."
                }
                if (stop.placeId != null) {
                    require(seenPlaceIds.add(stop.placeId)) {
                        "Duplicate stop \"${stop.placeName}\" detected. Each place can appear once in a route."
                    }
                }
                if (stop.terminalId != null) {
                    require(seenTerminalIds.add(stop.terminalId)) {
                        "Duplicate terminal \"${stop.placeName}\" detected."
                    }
                }
            }

            val isDescending = stops.first().routeKmPosition > stops.last().routeKmPosition
            for (i in 1 until stops.size) {
                val prev = stops[i - 1]
                val curr = stops[i]
                val validOrder = if (isDescending) {
                    curr.routeKmPosition < prev.routeKmPosition
                } else {
                    curr.routeKmPosition > prev.routeKmPosition
                }
                require(validOrder) {
                    "Invalid KM sequence between \"${prev.placeName}\" (${prev.routeKmPosition} KM) and \"${curr.placeName}\" (${curr.routeKmPosition} KM)."
                }
            }
            stops
        }

        val duplicateName = routeDao.findByNameIgnoreCase(cleanName)
        if (duplicateName != null && duplicateName.routeId != (editingRouteId ?: -1L)) {
            throw IllegalArgumentException("A route named \"$cleanName\" already exists.")
        }

        val originName = orderedStops.first().placeName
        val destinationName = orderedStops.last().placeName
        val totalDistance = orderedStops.last().routeKmPosition
            .subtract(orderedStops.first().routeKmPosition)
            .abs()
        val now = System.currentTimeMillis()

        database.withTransaction {
            val routeId = if (editingRouteId == null) {
                val finalCode = cleanCode.ifEmpty {
                    "RT-${(100..999).random()}"
                }
                routeDao.insertRoute(
                    RouteEntity(
                        routeCode = finalCode,
                        routeName = cleanName,
                        startTerminalId = startTerminalId,
                        endTerminalId = endTerminalId,
                        originName = originName,
                        destinationName = destinationName,
                        totalDistanceKm = totalDistance,
                        pesoPerKmRate = pesoPerKmRate,
                        isActive = isActive,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                val existing = routeDao.getRouteById(editingRouteId)
                    ?: throw IllegalArgumentException("Route not found.")
                routeDao.updateRoute(
                    existing.copy(
                        routeCode = cleanCode.ifEmpty { existing.routeCode },
                        routeName = cleanName,
                        startTerminalId = startTerminalId,
                        endTerminalId = endTerminalId,
                        originName = originName,
                        destinationName = destinationName,
                        totalDistanceKm = totalDistance,
                        pesoPerKmRate = pesoPerKmRate,
                        isActive = isActive,
                        updatedAt = now
                    )
                )
                stopDao.deleteStopsForRoute(editingRouteId)
                editingRouteId
            }

            val stopEntities = orderedStops.mapIndexed { index, draft ->
                RouteStopEntity(
                    routeId = routeId,
                    placeId = draft.placeId,
                    terminalId = draft.terminalId,
                    stopSequence = index + 1,
                    routeKmPosition = draft.routeKmPosition
                )
            }
            stopDao.insertStops(stopEntities)
            routeId
        }
    }

    suspend fun deleteRoute(routeId: Long): Result<Unit> = runCatching {
        routeDao.deleteRouteById(routeId)
    }

    // --- Route Grouping ---

    suspend fun saveRouteGroup(
        editingGroupId: Long?,
        groupName: String,
        description: String,
        assignedRouteIds: Set<Long>
    ): Result<Unit> = runCatching {
        val cleanName = groupName.trim()
        require(cleanName.isNotEmpty()) { "Group name is required." }

        val existing = groupDao.findByNameIgnoreCase(cleanName)
        if (existing != null && existing.groupId != (editingGroupId ?: -1L)) {
            throw IllegalArgumentException("A route group named \"$cleanName\" already exists.")
        }

        val now = System.currentTimeMillis()
        database.withTransaction {
            val groupId = if (editingGroupId == null) {
                groupDao.insertGroup(
                    RouteGroupEntity(
                        groupName = cleanName,
                        description = description.trim(),
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                val current = groupDao.getAllGroupsSync().firstOrNull { it.groupId == editingGroupId }
                    ?: throw IllegalArgumentException("Route group not found.")
                groupDao.updateGroup(
                    current.copy(
                        groupName = cleanName,
                        description = description.trim(),
                        updatedAt = now
                    )
                )
                groupDao.clearAssignmentsForGroup(editingGroupId)
                editingGroupId
            }

            if (assignedRouteIds.isNotEmpty()) {
                groupDao.insertAssignments(
                    assignedRouteIds.map { routeId ->
                        RouteGroupAssignmentEntity(groupId = groupId, routeId = routeId)
                    }
                )
            }
        }
    }

    suspend fun deleteRouteGroup(groupId: Long): Result<Unit> = runCatching {
        groupDao.deleteGroupById(groupId)
    }

    suspend fun removeRouteFromGroup(groupId: Long, routeId: Long) {
        groupDao.removeRouteFromGroup(groupId, routeId)
    }

    // --- Configuration & Passenger Categories ---

    suspend fun saveFareConfig(config: FareConfigEntity): Result<Unit> = runCatching {
        require(config.defaultPesoPerKm > BigDecimal.ZERO) {
            "Default Peso per KM rate must be greater than ₱0.00."
        }
        require(config.discountPerKm >= BigDecimal.ZERO) {
            "Discount per KM cannot be negative."
        }
        require(config.minimumFare >= BigDecimal.ZERO) {
            "Minimum fare cannot be negative."
        }
        require(config.minimumKm >= BigDecimal.ZERO) {
            "Minimum KM cannot be negative."
        }
        require(config.companyName.trim().isNotEmpty()) {
            "Operator / Company name is required."
        }
        require(config.ticketPrefix.trim().isNotEmpty()) {
            "Ticket serial prefix is required."
        }
        configDao.upsertConfig(
            config.copy(
                configId = 1,
                companyName = config.companyName.trim(),
                ticketPrefix = config.ticketPrefix.trim().uppercase(Locale.US),
                ticketFooterMessage = config.ticketFooterMessage.trim(),
                githubRepoUrl = config.githubRepoUrl.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun savePassengerCategory(
        editingId: Long?,
        name: String,
        discountType: DiscountType,
        discountPercent: BigDecimal,
        discountPerKm: BigDecimal,
        isActive: Boolean
    ): Result<Unit> = runCatching {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Category name is required." }
        require(discountPercent >= BigDecimal.ZERO && discountPercent <= BigDecimal("100")) {
            "Discount percentage must be between 0% and 100%."
        }
        require(discountPerKm >= BigDecimal.ZERO) {
            "Discount per KM cannot be negative."
        }
        val duplicate = categoryDao.findByNameIgnoreCase(cleanName)
        if (duplicate != null && duplicate.categoryId != (editingId ?: -1L)) {
            throw IllegalArgumentException("Category \"$cleanName\" already exists.")
        }

        if (editingId == null) {
            categoryDao.insertCategory(
                PassengerCategoryEntity(
                    name = cleanName,
                    discountPercent = discountPercent,
                    discountType = discountType,
                    discountPerKm = discountPerKm,
                    isActive = isActive,
                    isDefault = false
                )
            )
        } else {
            val current = categoryDao.getAllCategoriesSync().firstOrNull { it.categoryId == editingId }
                ?: throw IllegalArgumentException("Passenger category not found.")
            categoryDao.updateCategory(
                current.copy(
                    name = if (current.isDefault) current.name else cleanName,
                    discountPercent = discountPercent,
                    discountType = discountType,
                    discountPerKm = discountPerKm,
                    isActive = if (current.isDefault) true else isActive
                )
            )
        }
    }

    suspend fun deletePassengerCategory(category: PassengerCategoryEntity): Result<Unit> = runCatching {
        require(!category.isDefault) { "The default Regular passenger category cannot be deleted." }
        categoryDao.deleteCategoryById(category.categoryId)
    }

    // --- Trips & Ticketing ---

    suspend fun saveTrip(
        editingTripId: Long?,
        tripName: String,
        routeId: Long? = null,
        notes: String = ""
    ): Result<Long> = runCatching {
        val cleanName = tripName.trim()
        require(cleanName.isNotEmpty()) { "Trip name is required." }
        val route = if (routeId != null) {
            routeDao.getRouteById(routeId)
                ?: throw IllegalArgumentException("Selected route was not found.")
        } else {
            null
        }
        val routeNameSnapshot = route?.routeName ?: ""
        val startSnapshot = route?.originName ?: ""
        val endSnapshot = route?.destinationName ?: ""

        val now = System.currentTimeMillis()
        if (editingTripId == null) {
            tripDao.insertTrip(
                TripEntity(
                    tripName = cleanName,
                    routeId = routeId,
                    routeNameSnapshot = routeNameSnapshot,
                    startTerminalNameSnapshot = startSnapshot,
                    endTerminalNameSnapshot = endSnapshot,
                    notes = notes.trim(),
                    isActive = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            val current = tripDao.getTripById(editingTripId)
                ?: throw IllegalArgumentException("Trip not found.")
            tripDao.updateTrip(
                current.copy(
                    tripName = cleanName,
                    routeId = routeId ?: current.routeId,
                    routeNameSnapshot = if (route != null) routeNameSnapshot else current.routeNameSnapshot,
                    startTerminalNameSnapshot = if (route != null) startSnapshot else current.startTerminalNameSnapshot,
                    endTerminalNameSnapshot = if (route != null) endSnapshot else current.endTerminalNameSnapshot,
                    notes = notes.trim(),
                    updatedAt = now
                )
            )
            editingTripId
        }
    }

    suspend fun deleteTrip(tripId: Long): Result<Unit> = runCatching {
        database.withTransaction {
            ticketDao.deleteTicketsForTrip(tripId)
            tripDao.deleteTripById(tripId)
        }
    }

    suspend fun issueTicket(
        calculation: FareCalculationResult.Valid,
        originPlaceId: Long,
        destinationPlaceId: Long,
        config: FareConfigEntity,
        tripId: Long? = null
    ): Result<TicketEntity> = runCatching {
        val now = System.currentTimeMillis()
        val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(now))
        val prefix = config.ticketPrefix.ifBlank { "BF" }
        val dayPrefix = "$prefix-$datePart-"

        database.withTransaction {
            val targetTrip = if (tripId != null) {
                tripDao.getTripById(tripId)
            } else {
                tripDao.getLatestTripSync()
            } ?: run {
                val route = routeDao.getRouteById(calculation.routeId)
                val defaultName = "Trip 1"
                val newId = tripDao.insertTrip(
                    TripEntity(
                        tripName = defaultName,
                        routeId = route?.routeId ?: calculation.routeId,
                        routeNameSnapshot = route?.routeName ?: calculation.routeName,
                        startTerminalNameSnapshot = route?.originName ?: calculation.originName,
                        endTerminalNameSnapshot = route?.destinationName ?: calculation.destinationName,
                        notes = "Default active trip",
                        isActive = true,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                TripEntity(
                    tripId = newId,
                    tripName = defaultName,
                    routeId = route?.routeId ?: calculation.routeId,
                    routeNameSnapshot = route?.routeName ?: calculation.routeName,
                    startTerminalNameSnapshot = route?.originName ?: calculation.originName,
                    endTerminalNameSnapshot = route?.destinationName ?: calculation.destinationName,
                    notes = "Default active trip",
                    isActive = true,
                    createdAt = now,
                    updatedAt = now
                )
            }

            val existingTodayCount = ticketDao.countTicketsWithPrefix("$dayPrefix%")
            var seq = existingTodayCount + 1
            var candidateNumber = "$dayPrefix${seq.toString().padStart(4, '0')}"

            // Guarantee uniqueness even if tickets were deleted earlier in the day
            while (ticketDao.countTicketsWithPrefix(candidateNumber) > 0) {
                seq++
                candidateNumber = "$dayPrefix${seq.toString().padStart(4, '0')}"
            }

            val discountSummary = if (calculation.isDiscountApplied) {
                "-${MoneyFormatter.formatCurrency(calculation.discountPerKmAmount, config.currencySymbol)}/KM (${MoneyFormatter.formatCurrency(calculation.effectiveRatePerKmAfterDiscount, config.currencySymbol)}/KM)"
            } else {
                "Regular"
            }

            val ticket = TicketEntity(
                ticketNumber = candidateNumber,
                routeId = calculation.routeId,
                routeNameSnapshot = calculation.routeName,
                originPlaceId = originPlaceId,
                originNameSnapshot = calculation.originName,
                originKmSnapshot = calculation.originKm,
                destinationPlaceId = destinationPlaceId,
                destinationNameSnapshot = calculation.destinationName,
                destinationKmSnapshot = calculation.destinationKm,
                distanceKm = calculation.distanceKm,
                ratePerKm = calculation.ratePerKm,
                passengerCategoryName = calculation.passengerCategoryName,
                discountPercent = BigDecimal.ZERO,
                passengerCount = calculation.passengerCount,
                baseFarePerPassenger = calculation.baseFarePerPassenger,
                discountAmountPerPassenger = calculation.discountAmountPerPassenger,
                finalFarePerPassenger = calculation.finalFarePerPassenger,
                totalAmount = calculation.totalAmount,
                minimumFareApplied = calculation.minimumFareApplied,
                roundingMethodSnapshot = calculation.roundingMethod.label,
                companyNameSnapshot = config.companyName,
                footerSnapshot = config.ticketFooterMessage,
                discountSummarySnapshot = discountSummary,
                isExpress = calculation.isExpressMode,
                tripId = targetTrip.tripId,
                tripNameSnapshot = targetTrip.tripName,
                issuedAt = now
            )
            val id = ticketDao.insertTicket(ticket)
            tripDao.updateTrip(targetTrip.copy(updatedAt = now))
            ticket.copy(ticketId = id)
        }
    }

    suspend fun deleteTicket(ticketId: Long) {
        ticketDao.deleteTicketById(ticketId)
    }

    suspend fun clearAllTickets() {
        ticketDao.deleteAll()
    }

    // --- Offline Backup & Restore ---

    suspend fun exportBackupJson(): Result<String> = runCatching {
        val payload = BackupPayload(
            exportedAt = System.currentTimeMillis(),
            fareConfig = configDao.getConfigSync() ?: FareConfigEntity(),
            passengerCategories = categoryDao.getAllCategoriesSync(),
            terminals = terminalDao.getAllTerminalsSync(),
            places = placeDao.getAllPlacesSync(),
            routes = routeDao.getAllRoutesSync(),
            routeStops = stopDao.getAllStopsSync(),
            routeGroups = groupDao.getAllGroupsSync(),
            routeGroupAssignments = groupDao.getAllAssignmentsSync(),
            trips = tripDao.getAllTripsSync(),
            tickets = ticketDao.getAllTicketsSync()
        )
        BackupSerializer.serializeToJson(payload)
    }

    fun validateBackupJson(rawJson: String): Result<BackupPreview> {
        return BackupSerializer.parseAndValidate(rawJson)
    }

    suspend fun restoreFromBackup(payload: BackupPayload): Result<Unit> = runCatching {
        database.withTransaction {
            // Clear child tables first to respect foreign key constraints
            ticketDao.deleteAll()
            tripDao.deleteAll()
            groupDao.deleteAllAssignments()
            stopDao.deleteAll()
            groupDao.deleteAllGroups()
            routeDao.deleteAll()
            placeDao.deleteAll()
            terminalDao.deleteAll()
            categoryDao.deleteAll()
            configDao.deleteAll()

            // Insert parents before children
            configDao.upsertConfig(payload.fareConfig)
            categoryDao.insertAll(payload.passengerCategories)
            terminalDao.insertAll(payload.terminals)
            placeDao.insertAll(payload.places)
            routeDao.insertAll(payload.routes)
            stopDao.insertStops(payload.routeStops)
            groupDao.insertAllGroups(payload.routeGroups)
            groupDao.insertAssignments(payload.routeGroupAssignments)
            tripDao.insertAll(payload.trips)
            ticketDao.insertAll(payload.tickets)
        }
    }
}
