package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.RouteStopDraft
import com.example.data.repository.TransitRepository
import com.example.domain.BackupSerializer
import com.example.domain.FareCalculationInput
import com.example.domain.FareCalculationResult
import com.example.domain.FareCalculatorEngine
import com.example.domain.RoundingMethod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: TransitRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TransitRepository(database)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("ByaheFare", context.getString(R.string.app_name))
    }

    @Test
    fun `seeding populates sample routes and allows registering 00 km place while protecting in-use place`() = runTest {
        repository.ensureInitialized()
        val places = repository.allPlaces.first()
        val routes = repository.allRoutes.first()
        assertTrue(places.isNotEmpty())
        assertTrue(routes.any { it.route.routeName == "Pasay City – Lingayen" })

        val saveZeroRes = repository.savePlace(
            editingId = null,
            placeName = "Origin Terminal Zero",
            registeredKm = BigDecimal("00"),
            description = "00 KM origin marker",
            isActive = true
        )
        assertTrue(saveZeroRes.isSuccess)

        val dau = places.first { it.placeName == "Dau" }
        val deleteResult = repository.deletePlace(dau.placeId)
        assertTrue(deleteResult.isFailure)
    }

    @Test
    fun `backup export validate and restore round trip preserves data and catches tampering`() = runTest {
        repository.ensureInitialized()

        // Issue a ticket before exporting
        val calc = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = 1L,
                routeName = "Pasay City – Lingayen",
                originPlaceId = 3L,
                originName = "Dau",
                originSequence = 2,
                originKm = BigDecimal("90.00"),
                destinationPlaceId = 6L,
                destinationName = "Lingayen",
                destinationSequence = 5,
                destinationKm = BigDecimal("220.00"),
                effectiveRatePerKm = BigDecimal("1.50"),
                usesCustomRouteRate = false,
                minimumFare = BigDecimal("15.00"),
                roundingMethod = RoundingMethod.EXACT_CENTAVO,
                passengerCategoryName = "Regular",
                isDiscountApplied = false,
                discountPerKm = BigDecimal("0.30"),
                passengerCount = 2
            )
        ) as FareCalculationResult.Valid

        val cfg = repository.fareConfig.first()
        val ticket = repository.issueTicket(calc, 3L, 6L, cfg).getOrThrow()
        assertTrue(ticket.ticketNumber.startsWith("BF-"))

        val json = repository.exportBackupJson().getOrThrow()
        val preview = BackupSerializer.parseAndValidate(json).getOrThrow()
        assertEquals(1, preview.ticketsCount)
        assertTrue(preview.terminalsCount > 0)

        // Tamper with JSON and verify checksum fails
        val tampered = json.replace("195.00", "999.00")
        assertTrue(BackupSerializer.parseAndValidate(tampered).isFailure)

        // Add another route and verify restore brings back exact snapshot
        val places = repository.allPlaces.first()
        repository.saveRoute(
            editingRouteId = null,
            routeCode = "TEST-1",
            routeName = "Temp Route",
            startTerminalId = null,
            endTerminalId = null,
            pesoPerKmRate = null,
            isActive = true,
            stops = listOf(
                RouteStopDraft(placeId = places[0].placeId, placeName = places[0].placeName, routeKmPosition = BigDecimal("0")),
                RouteStopDraft(placeId = places[1].placeId, placeName = places[1].placeName, routeKmPosition = BigDecimal("25"))
            )
        ).getOrThrow()

        repository.restoreFromBackup(preview.payload).getOrThrow()
        val restoredRoutes = repository.allRoutes.first()
        assertTrue(restoredRoutes.none { it.route.routeName == "Temp Route" })
        assertEquals(1, repository.allTickets.first().size)
    }

    @Test
    fun `single peso per km discount config persists and calculates discounted ticket`() = runTest {
        repository.ensureInitialized()
        val initialCfg = repository.fareConfig.first()
        val updatedCfg = initialCfg.copy(discountPerKm = BigDecimal("0.40"))
        repository.saveFareConfig(updatedCfg).getOrThrow()

        val persisted = repository.fareConfig.first()
        assertEquals(BigDecimal("0.40"), persisted.discountPerKm)

        val calc = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = 1L,
                routeName = "Pasay City – Lingayen",
                originPlaceId = 3L,
                originName = "Dau",
                originSequence = 2,
                originKm = BigDecimal("90.00"),
                destinationPlaceId = 6L,
                destinationName = "Lingayen",
                destinationSequence = 5,
                destinationKm = BigDecimal("220.00"),
                effectiveRatePerKm = BigDecimal("1.50"),
                usesCustomRouteRate = false,
                minimumFare = persisted.minimumFare,
                roundingMethod = persisted.roundingMethod,
                passengerCategoryName = "Discounted",
                isDiscountApplied = true,
                discountPerKm = persisted.discountPerKm,
                passengerCount = 1
            )
        ) as FareCalculationResult.Valid

        // 130 KM * (1.50 - 0.40) = 143.00
        assertEquals(BigDecimal("143.00"), calc.totalAmount)
        val ticket = repository.issueTicket(calc, 3L, 6L, persisted).getOrThrow()
        assertEquals("Discounted", ticket.passengerCategoryName)
        assertTrue(ticket.discountSummarySnapshot.contains("0.40/KM"))
    }

    @Test
    fun `trip grouping tracks all tickets per trip, calculates total gross, and preserves trips in backup`() = runTest {
        repository.ensureInitialized()
        val cfg = repository.fareConfig.first()
        val route = repository.allRoutes.first().first()

        // Create two trips linked to route
        val tripAId = repository.saveTrip(null, "Trip Alpha", routeId = route.route.routeId, notes = "Morning bus").getOrThrow()
        val tripBId = repository.saveTrip(null, "Trip Beta", routeId = route.route.routeId, notes = "Afternoon bus").getOrThrow()

        val calc1 = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = route.route.routeId,
                routeName = route.route.routeName,
                originPlaceId = 3L,
                originName = "Dau",
                originSequence = 2,
                originKm = BigDecimal("90.00"),
                destinationPlaceId = 6L,
                destinationName = "Lingayen",
                destinationSequence = 5,
                destinationKm = BigDecimal("220.00"),
                effectiveRatePerKm = BigDecimal("1.50"),
                usesCustomRouteRate = false,
                minimumFare = cfg.minimumFare,
                roundingMethod = cfg.roundingMethod,
                passengerCategoryName = "Regular",
                isDiscountApplied = false,
                discountPerKm = cfg.discountPerKm,
                passengerCount = 1
            )
        ) as FareCalculationResult.Valid

        val calc2 = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = route.route.routeId,
                routeName = route.route.routeName,
                originPlaceId = 3L,
                originName = "Dau",
                originSequence = 2,
                originKm = BigDecimal("90.00"),
                destinationPlaceId = 6L,
                destinationName = "Lingayen",
                destinationSequence = 5,
                destinationKm = BigDecimal("220.00"),
                effectiveRatePerKm = BigDecimal("1.50"),
                usesCustomRouteRate = false,
                minimumFare = cfg.minimumFare,
                roundingMethod = cfg.roundingMethod,
                passengerCategoryName = "Regular",
                isDiscountApplied = false,
                discountPerKm = cfg.discountPerKm,
                passengerCount = 2
            )
        ) as FareCalculationResult.Valid

        val t1 = repository.issueTicket(calc1, 3L, 6L, cfg, tripId = tripAId).getOrThrow()
        val t2 = repository.issueTicket(calc2, 3L, 6L, cfg, tripId = tripAId).getOrThrow()
        val t3 = repository.issueTicket(calc1, 3L, 6L, cfg, tripId = tripBId).getOrThrow()

        assertEquals(tripAId, t1.tripId)
        assertEquals("Trip Alpha", t1.tripNameSnapshot)
        assertEquals(tripBId, t3.tripId)

        val tripsWithTickets = repository.allTripsWithTickets.first()
        val tripA = tripsWithTickets.first { it.trip.tripId == tripAId }
        val tripB = tripsWithTickets.first { it.trip.tripId == tripBId }

        assertEquals(route.route.routeId, tripA.trip.routeId)
        assertEquals(route.route.originName, tripA.trip.startTerminalNameSnapshot)
        assertEquals(route.route.destinationName, tripA.trip.endTerminalNameSnapshot)
        assertEquals(2, tripA.ticketCount)
        assertEquals(3, tripA.totalPassengers)
        assertEquals(t1.totalAmount.add(t2.totalAmount), tripA.totalGross)
        assertEquals(1, tripB.ticketCount)
        assertEquals(t3.totalAmount, tripB.totalGross)

        // Backup includes trips and preserves them on restore
        val json = repository.exportBackupJson().getOrThrow()
        val preview = BackupSerializer.parseAndValidate(json).getOrThrow()
        assertTrue(preview.tripsCount >= 3)
        assertEquals(3, preview.ticketsCount)

        // Delete Trip Alpha and verify its tickets are removed while Trip Beta remains
        repository.deleteTrip(tripAId).getOrThrow()
        val remainingTickets = repository.allTickets.first()
        assertEquals(1, remainingTickets.size)
        assertEquals(tripBId, remainingTickets.first().tripId)

        // Restore snapshot and confirm Trip Alpha + all 3 tickets return
        repository.restoreFromBackup(preview.payload).getOrThrow()
        val restoredTrips = repository.allTripsWithTickets.first()
        val restoredAlpha = restoredTrips.first { it.trip.tripName == "Trip Alpha" }
        assertEquals(2, restoredAlpha.ticketCount)
        assertEquals(t1.totalAmount.add(t2.totalAmount), restoredAlpha.totalGross)
        assertEquals(route.route.routeId, restoredAlpha.trip.routeId)
    }

    @Test
    fun `seeded fare config uses 60 minimum fare in 21 km with 2_78 regular and 2_22 discounted`() = runTest {
        repository.ensureInitialized()
        val cfg = repository.fareConfig.first()
        assertEquals(BigDecimal("2.78"), cfg.defaultPesoPerKm)
        assertEquals(BigDecimal("0.56"), cfg.discountPerKm)
        assertEquals(BigDecimal("60.00"), cfg.minimumFare)
        assertEquals(BigDecimal("21.00"), cfg.minimumKm)
    }

    @Test
    fun `express registered km saves on place, preserves in backup, and records express ticket`() = runTest {
        repository.ensureInitialized()
        val cfg = repository.fareConfig.first()

        repository.savePlace(
            editingId = null,
            placeName = "Express Hub North",
            registeredKm = BigDecimal("120.00"),
            expressRegisteredKm = BigDecimal("95.00"),
            description = "SCTEX shortcut",
            isActive = true
        ).getOrThrow()

        val savedPlace = repository.allPlaces.first().first { it.placeName == "Express Hub North" }
        assertEquals(BigDecimal("120.00"), savedPlace.registeredKm)
        assertEquals(BigDecimal("95.00"), savedPlace.expressRegisteredKm)

        // Regular vs Express distance using the express KM
        val expressCalc = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = 1L,
                routeName = "Pasay City – Lingayen",
                originPlaceId = 1L,
                originName = "Pasay City",
                originSequence = 0,
                originKm = BigDecimal("0.00"),
                destinationPlaceId = savedPlace.placeId,
                destinationName = savedPlace.placeName,
                destinationSequence = 1,
                destinationKm = savedPlace.expressRegisteredKm!!,
                effectiveRatePerKm = cfg.defaultPesoPerKm,
                usesCustomRouteRate = false,
                minimumFare = cfg.minimumFare,
                minimumKm = cfg.minimumKm,
                roundingMethod = cfg.roundingMethod,
                passengerCategoryName = "Regular",
                isDiscountApplied = false,
                discountPerKm = cfg.discountPerKm,
                isExpressMode = true,
                passengerCount = 1
            )
        ) as FareCalculationResult.Valid

        assertEquals(BigDecimal("95.00"), expressCalc.distanceKm)
        assertTrue(expressCalc.isExpressMode)

        val expressTicket = repository.issueTicket(expressCalc, 1L, savedPlace.placeId, cfg).getOrThrow()
        assertTrue(expressTicket.isExpress)

        val backupJson = repository.exportBackupJson().getOrThrow()
        val preview = BackupSerializer.parseAndValidate(backupJson).getOrThrow()
        repository.restoreFromBackup(preview.payload).getOrThrow()

        val restoredPlace = repository.allPlaces.first().first { it.placeName == "Express Hub North" }
        assertEquals(BigDecimal("95.00"), restoredPlace.expressRegisteredKm)
        val restoredTicket = repository.allTickets.first().first { it.ticketNumber == expressTicket.ticketNumber }
        assertTrue(restoredTicket.isExpress)
    }

    @Test
    fun `terminals order route stops lowest to highest or highest to lowest and calculate bidirectional fares`() = runTest {
        repository.ensureInitialized()
        val cfg = repository.fareConfig.first()

        repository.saveTerminal(
            editingId = null,
            terminalName = "South Hub Zero",
            registeredKm = BigDecimal("00"),
            description = "Low KM terminal",
            isActive = true
        ).getOrThrow()
        repository.saveTerminal(
            editingId = null,
            terminalName = "North Peak Hub",
            registeredKm = BigDecimal("300"),
            description = "High KM terminal",
            isActive = true
        ).getOrThrow()

        val terminals = repository.allTerminals.first()
        val lowTerm = terminals.first { it.terminalName == "South Hub Zero" }
        val highTerm = terminals.first { it.terminalName == "North Peak Hub" }

        val dau = repository.allPlaces.first().first { it.placeName == "Dau" }
        val tarlac = repository.allPlaces.first().first { it.placeName == "Tarlac City" }

        // Ascending route (0 -> 300): passing places in reverse order should auto-sort Lowest -> Highest
        val ascRouteId = repository.saveRoute(
            editingRouteId = null,
            routeCode = "ASC-01",
            routeName = "South to North",
            startTerminalId = lowTerm.terminalId,
            endTerminalId = highTerm.terminalId,
            pesoPerKmRate = null,
            isActive = true,
            stops = listOf(
                RouteStopDraft(placeId = tarlac.placeId, placeName = tarlac.placeName, routeKmPosition = tarlac.registeredKm),
                RouteStopDraft(placeId = dau.placeId, placeName = dau.placeName, routeKmPosition = dau.registeredKm)
            )
        ).getOrThrow()

        // Descending route (300 -> 0): passing places in ascending order should auto-sort Highest -> Lowest
        val descRouteId = repository.saveRoute(
            editingRouteId = null,
            routeCode = "DESC-01",
            routeName = "North to South",
            startTerminalId = highTerm.terminalId,
            endTerminalId = lowTerm.terminalId,
            pesoPerKmRate = null,
            isActive = true,
            stops = listOf(
                RouteStopDraft(placeId = dau.placeId, placeName = dau.placeName, routeKmPosition = dau.registeredKm),
                RouteStopDraft(placeId = tarlac.placeId, placeName = tarlac.placeName, routeKmPosition = tarlac.registeredKm)
            )
        ).getOrThrow()

        val allRoutes = repository.allRoutes.first()
        val ascRoute = allRoutes.first { it.route.routeId == ascRouteId }
        val descRoute = allRoutes.first { it.route.routeId == descRouteId }

        assertEquals(
            listOf("South Hub Zero", "Dau", "Tarlac City", "North Peak Hub"),
            ascRoute.orderedStops.map { it.stopName }
        )
        assertTrue(!ascRoute.isDescendingOrder)

        assertEquals(
            listOf("North Peak Hub", "Tarlac City", "Dau", "South Hub Zero"),
            descRoute.orderedStops.map { it.stopName }
        )
        assertTrue(descRoute.isDescendingOrder)

        // Protecting in-use terminal from deletion
        assertTrue(repository.deleteTerminal(lowTerm.terminalId).isFailure)

        // Fare calculation on descending route (Tarlac 145 KM -> Dau 90 KM, sequence 2 -> 3)
        val tarlacStop = descRoute.orderedStops[1]
        val dauStop = descRoute.orderedStops[2]
        val descCalc = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = descRouteId,
                routeName = descRoute.route.routeName,
                originPlaceId = tarlacStop.effectivePlaceOrTerminalRefId,
                originName = tarlacStop.stopName,
                originSequence = tarlacStop.stop.stopSequence,
                originKm = tarlacStop.stop.routeKmPosition,
                destinationPlaceId = dauStop.effectivePlaceOrTerminalRefId,
                destinationName = dauStop.stopName,
                destinationSequence = dauStop.stop.stopSequence,
                destinationKm = dauStop.stop.routeKmPosition,
                effectiveRatePerKm = cfg.defaultPesoPerKm,
                usesCustomRouteRate = false,
                minimumFare = cfg.minimumFare,
                minimumKm = cfg.minimumKm,
                roundingMethod = cfg.roundingMethod,
                passengerCategoryName = "Regular",
                isDiscountApplied = false,
                discountPerKm = cfg.discountPerKm,
                passengerCount = 1
            )
        ) as FareCalculationResult.Valid

        assertEquals(BigDecimal("40.00"), descCalc.distanceKm)
        // 40 * 2.78 = 111.20 -> rounds .20 down to 111.00
        assertEquals(BigDecimal("111.00"), descCalc.totalAmount)
    }

    @Test
    fun `github version comparison detects newer releases accurately`() {
        assertTrue(com.example.domain.GitHubUpdateChecker.isRemoteNewer("1.8.0", "v1.8.1"))
        assertTrue(com.example.domain.GitHubUpdateChecker.isRemoteNewer("1.8.0", "v2.0.0"))
        assertTrue(!com.example.domain.GitHubUpdateChecker.isRemoteNewer("1.8.0", "v1.8.0"))
        assertTrue(!com.example.domain.GitHubUpdateChecker.isRemoteNewer("1.8.0", "v1.7.9"))
        assertEquals("1.8.0", BuildConfig.VERSION_NAME)
        assertEquals(9, BuildConfig.VERSION_CODE)
    }
}
