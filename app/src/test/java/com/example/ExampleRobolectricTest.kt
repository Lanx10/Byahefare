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
import org.junit.Assert.assertFalse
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
    fun `seeding populates 71 official places, Calamba and Iba terminals, bidirectional terminal-free routes, and protects in-use places`() = runTest {
        repository.ensureInitialized()
        val places = repository.allPlaces.first()
        val terminals = repository.allTerminals.first()
        val routes = repository.allRoutes.first()
        val trips = repository.allTripsWithTickets.first()

        val placesSortedByKm = places.sortedBy { it.registeredKm }
        assertEquals(71, placesSortedByKm.size)
        assertTrue(placesSortedByKm.none { it.placeName == "Dau" || it.placeName == "Tarlac City" || it.placeName == "Lingayen" })
        assertEquals(BigDecimal("0.00"), placesSortedByKm.first().registeredKm.setScale(2))
        assertEquals("Calamba / Turbina / Sta. Rosa", placesSortedByKm.first().placeName)
        assertEquals(BigDecimal("275.00"), placesSortedByKm.last().registeredKm.setScale(2))
        assertEquals("Iba", placesSortedByKm.last().placeName)

        assertEquals(2, terminals.size)
        val calambaTerminal = terminals.first { it.terminalName == "Calamba Terminal" }
        val ibaTerminal = terminals.first { it.terminalName == "Iba Terminal" }
        assertEquals(BigDecimal("0.00"), calambaTerminal.registeredKm.setScale(2))
        assertEquals(BigDecimal("275.00"), ibaTerminal.registeredKm.setScale(2))

        val calToIba = routes.first { it.route.routeCode == "CAL-IBA" }
        val ibaToCal = routes.first { it.route.routeCode == "IBA-CAL" }
        assertEquals("Calamba Terminal – Iba Terminal", calToIba.route.routeName)
        assertEquals("Iba Terminal – Calamba Terminal", ibaToCal.route.routeName)
        assertFalse(calToIba.isDescendingOrder)
        assertTrue(ibaToCal.isDescendingOrder)

        // Terminals are NEVER included in From/To pickable stops
        assertEquals(71, calToIba.placeOnlyStops.size)
        assertEquals(71, calToIba.orderedStops.size)
        assertTrue(calToIba.orderedStops.none { it.isTerminal })
        assertEquals("Calamba / Turbina / Sta. Rosa", calToIba.placeOnlyStops.first().stopName)
        assertEquals("Iba", calToIba.placeOnlyStops.last().stopName)

        assertEquals(71, ibaToCal.placeOnlyStops.size)
        assertTrue(ibaToCal.orderedStops.none { it.isTerminal })
        assertEquals("Iba", ibaToCal.placeOnlyStops.first().stopName)
        assertEquals("Calamba / Turbina / Sta. Rosa", ibaToCal.placeOnlyStops.last().stopName)

        assertTrue(trips.any { it.trip.tripName == "Trip 1" && it.trip.routeId == calToIba.route.routeId })

        val saveZeroRes = repository.savePlace(
            editingId = null,
            placeName = "Additional Zero KM Stop",
            registeredKm = BigDecimal("00"),
            description = "00 KM test stop",
            isActive = true
        )
        assertTrue(saveZeroRes.isSuccess)

        val sanFernando = places.first { it.placeName == "San Fernando" }
        val deleteResult = repository.deletePlace(sanFernando.placeId)
        assertTrue(deleteResult.isFailure)
    }

    @Test
    fun `backup export validate and restore round trip preserves data and catches tampering`() = runTest {
        repository.ensureInitialized()
        val places = repository.allPlaces.first()
        val sanFernando = places.first { it.placeName == "San Fernando" } // 131 KM
        val iba = places.first { it.placeName == "Iba" } // 275 KM
        val route = repository.allRoutes.first().first { it.route.routeCode == "CAL-IBA" }

        // Issue a ticket before exporting: 144 KM * 1.50 * 2 = 432.00
        val calc = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = route.route.routeId,
                routeName = route.route.routeName,
                originPlaceId = sanFernando.placeId,
                originName = sanFernando.placeName,
                originSequence = 4,
                originKm = sanFernando.registeredKm,
                destinationPlaceId = iba.placeId,
                destinationName = iba.placeName,
                destinationSequence = 71,
                destinationKm = iba.registeredKm,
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
        val ticket = repository.issueTicket(calc, sanFernando.placeId, iba.placeId, cfg).getOrThrow()
        assertTrue(ticket.ticketNumber.startsWith("BF-"))

        val json = repository.exportBackupJson().getOrThrow()
        val preview = BackupSerializer.parseAndValidate(json).getOrThrow()
        assertEquals(1, preview.ticketsCount)
        assertEquals(2, preview.terminalsCount)

        // Tamper with JSON and verify checksum fails
        val tampered = json.replace("432.00", "999.00")
        assertTrue(BackupSerializer.parseAndValidate(tampered).isFailure)

        // Add another route and verify restore brings back exact snapshot
        repository.saveRoute(
            editingRouteId = null,
            routeCode = "TEST-1",
            routeName = "Temp Route",
            startTerminalId = null,
            endTerminalId = null,
            pesoPerKmRate = null,
            isActive = true,
            stops = listOf(
                RouteStopDraft(placeId = sanFernando.placeId, placeName = sanFernando.placeName, routeKmPosition = sanFernando.registeredKm),
                RouteStopDraft(placeId = iba.placeId, placeName = iba.placeName, routeKmPosition = iba.registeredKm)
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

        val places = repository.allPlaces.first()
        val sanFernando = places.first { it.placeName == "San Fernando" } // 131 KM
        val iba = places.first { it.placeName == "Iba" } // 275 KM
        val route = repository.allRoutes.first().first { it.route.routeCode == "CAL-IBA" }

        val calc = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = route.route.routeId,
                routeName = route.route.routeName,
                originPlaceId = sanFernando.placeId,
                originName = sanFernando.placeName,
                originSequence = 4,
                originKm = sanFernando.registeredKm,
                destinationPlaceId = iba.placeId,
                destinationName = iba.placeName,
                destinationSequence = 71,
                destinationKm = iba.registeredKm,
                effectiveRatePerKm = BigDecimal("1.50"),
                usesCustomRouteRate = false,
                minimumFare = persisted.minimumFare,
                minimumKm = persisted.minimumKm,
                roundingMethod = persisted.roundingMethod,
                passengerCategoryName = "Discounted",
                isDiscountApplied = true,
                discountPerKm = persisted.discountPerKm,
                passengerCount = 1
            )
        ) as FareCalculationResult.Valid

        // 144 KM * (1.50 - 0.40 = 1.10) = 158.40 -> rounds .40 down to 158.00
        assertEquals(BigDecimal("158.00"), calc.totalAmount)
        val ticket = repository.issueTicket(calc, sanFernando.placeId, iba.placeId, persisted).getOrThrow()
        assertEquals("Discounted", ticket.passengerCategoryName)
        assertTrue(ticket.discountSummarySnapshot.contains("0.40/KM"))
    }

    @Test
    fun `trip grouping tracks all tickets per trip, calculates total gross, and preserves trips in backup`() = runTest {
        repository.ensureInitialized()
        val cfg = repository.fareConfig.first()
        val route = repository.allRoutes.first().first { it.route.routeCode == "CAL-IBA" }
        val places = repository.allPlaces.first()
        val sanFernando = places.first { it.placeName == "San Fernando" }
        val iba = places.first { it.placeName == "Iba" }

        // Create two trips linked to route
        val tripAId = repository.saveTrip(null, "Trip Alpha", routeId = route.route.routeId, notes = "Morning bus").getOrThrow()
        val tripBId = repository.saveTrip(null, "Trip Beta", routeId = route.route.routeId, notes = "Afternoon bus").getOrThrow()

        val calc1 = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = route.route.routeId,
                routeName = route.route.routeName,
                originPlaceId = sanFernando.placeId,
                originName = sanFernando.placeName,
                originSequence = 4,
                originKm = sanFernando.registeredKm,
                destinationPlaceId = iba.placeId,
                destinationName = iba.placeName,
                destinationSequence = 71,
                destinationKm = iba.registeredKm,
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

        val calc2 = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = route.route.routeId,
                routeName = route.route.routeName,
                originPlaceId = sanFernando.placeId,
                originName = sanFernando.placeName,
                originSequence = 4,
                originKm = sanFernando.registeredKm,
                destinationPlaceId = iba.placeId,
                destinationName = iba.placeName,
                destinationSequence = 71,
                destinationKm = iba.registeredKm,
                effectiveRatePerKm = cfg.defaultPesoPerKm,
                usesCustomRouteRate = false,
                minimumFare = cfg.minimumFare,
                minimumKm = cfg.minimumKm,
                roundingMethod = cfg.roundingMethod,
                passengerCategoryName = "Regular",
                isDiscountApplied = false,
                discountPerKm = cfg.discountPerKm,
                passengerCount = 2
            )
        ) as FareCalculationResult.Valid

        val t1 = repository.issueTicket(calc1, sanFernando.placeId, iba.placeId, cfg, tripId = tripAId).getOrThrow()
        val t2 = repository.issueTicket(calc2, sanFernando.placeId, iba.placeId, cfg, tripId = tripAId).getOrThrow()
        val t3 = repository.issueTicket(calc1, sanFernando.placeId, iba.placeId, cfg, tripId = tripBId).getOrThrow()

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
        val places = repository.allPlaces.first()
        val calambaStop = places.first { it.placeName == "Calamba / Turbina / Sta. Rosa" }
        val ibaStop = places.first { it.placeName == "Iba" }
        val route = repository.allRoutes.first().first { it.route.routeCode == "CAL-IBA" }

        // Update Iba with Express Registered KM = 312 (while regular stays 275)
        repository.savePlace(
            editingId = ibaStop.placeId,
            placeName = ibaStop.placeName,
            registeredKm = ibaStop.registeredKm,
            expressRegisteredKm = BigDecimal("312.00"),
            description = "Express via SCTEX/NLEX",
            isActive = true
        ).getOrThrow()

        val savedIba = repository.allPlaces.first().first { it.placeId == ibaStop.placeId }
        assertEquals(BigDecimal("275.00"), savedIba.registeredKm.setScale(2))
        assertEquals(BigDecimal("312.00"), savedIba.expressRegisteredKm?.setScale(2))

        val expressCalc = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = route.route.routeId,
                routeName = route.route.routeName,
                originPlaceId = calambaStop.placeId,
                originName = calambaStop.placeName,
                originSequence = 1,
                originKm = calambaStop.registeredKm,
                isOriginExpressKm = false,
                destinationPlaceId = savedIba.placeId,
                destinationName = savedIba.placeName,
                destinationSequence = 71,
                destinationKm = savedIba.expressRegisteredKm!!,
                isDestinationExpressKm = true,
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

        assertEquals(BigDecimal("312.00"), expressCalc.distanceKm.setScale(2))
        assertTrue(expressCalc.isExpressMode)
        assertTrue(expressCalc.isDestinationExpressKm)

        val expressTicket = repository.issueTicket(expressCalc, calambaStop.placeId, savedIba.placeId, cfg).getOrThrow()
        assertTrue(expressTicket.isExpress)

        val backupJson = repository.exportBackupJson().getOrThrow()
        val preview = BackupSerializer.parseAndValidate(backupJson).getOrThrow()
        repository.restoreFromBackup(preview.payload).getOrThrow()

        val restoredIba = repository.allPlaces.first().first { it.placeName == "Iba" }
        assertEquals(BigDecimal("312.00"), restoredIba.expressRegisteredKm?.setScale(2))
        val restoredTicket = repository.allTickets.first().first { it.ticketNumber == expressTicket.ticketNumber }
        assertTrue(restoredTicket.isExpress)
    }

    @Test
    fun `terminals order route stops lowest to highest or highest to lowest while excluding terminals from From and To stops`() = runTest {
        repository.ensureInitialized()
        val cfg = repository.fareConfig.first()

        val terminals = repository.allTerminals.first()
        val calambaTerm = terminals.first { it.terminalName == "Calamba Terminal" } // 00 KM
        val ibaTerm = terminals.first { it.terminalName == "Iba Terminal" } // 275 KM

        val places = repository.allPlaces.first()
        val calambaPlace = places.first { it.placeName == "Calamba / Turbina / Sta. Rosa" } // 0 KM
        val sanFernando = places.first { it.placeName == "San Fernando" } // 131 KM
        val olongapo = places.first { it.placeName == "Olongapo" } // 193 KM
        val ibaPlace = places.first { it.placeName == "Iba" } // 275 KM

        // Ascending route (00 -> 275): passing places in reverse order should auto-sort Lowest -> Highest
        // and allow boundary 0 KM & 275 KM places while excluding terminals from stops
        val ascRouteId = repository.saveRoute(
            editingRouteId = null,
            routeCode = "CUSTOM-ASC",
            routeName = "Calamba Express Asc",
            startTerminalId = calambaTerm.terminalId,
            endTerminalId = ibaTerm.terminalId,
            pesoPerKmRate = null,
            isActive = true,
            stops = listOf(
                RouteStopDraft(placeId = ibaPlace.placeId, placeName = ibaPlace.placeName, routeKmPosition = ibaPlace.registeredKm),
                RouteStopDraft(placeId = sanFernando.placeId, placeName = sanFernando.placeName, routeKmPosition = sanFernando.registeredKm),
                RouteStopDraft(placeId = calambaPlace.placeId, placeName = calambaPlace.placeName, routeKmPosition = calambaPlace.registeredKm)
            )
        ).getOrThrow()

        // Descending route (275 -> 00): passing places in ascending order should auto-sort Highest -> Lowest
        val descRouteId = repository.saveRoute(
            editingRouteId = null,
            routeCode = "CUSTOM-DESC",
            routeName = "Iba Express Desc",
            startTerminalId = ibaTerm.terminalId,
            endTerminalId = calambaTerm.terminalId,
            pesoPerKmRate = null,
            isActive = true,
            stops = listOf(
                RouteStopDraft(placeId = calambaPlace.placeId, placeName = calambaPlace.placeName, routeKmPosition = calambaPlace.registeredKm),
                RouteStopDraft(placeId = sanFernando.placeId, placeName = sanFernando.placeName, routeKmPosition = sanFernando.registeredKm),
                RouteStopDraft(placeId = olongapo.placeId, placeName = olongapo.placeName, routeKmPosition = olongapo.registeredKm),
                RouteStopDraft(placeId = ibaPlace.placeId, placeName = ibaPlace.placeName, routeKmPosition = ibaPlace.registeredKm)
            )
        ).getOrThrow()

        val allRoutes = repository.allRoutes.first()
        val ascRoute = allRoutes.first { it.route.routeId == ascRouteId }
        val descRoute = allRoutes.first { it.route.routeId == descRouteId }

        assertEquals(
            listOf("Calamba / Turbina / Sta. Rosa", "San Fernando", "Iba"),
            ascRoute.placeOnlyStops.map { it.stopName }
        )
        assertTrue(ascRoute.orderedStops.none { it.isTerminal })
        assertFalse(ascRoute.isDescendingOrder)

        assertEquals(
            listOf("Iba", "Olongapo", "San Fernando", "Calamba / Turbina / Sta. Rosa"),
            descRoute.placeOnlyStops.map { it.stopName }
        )
        assertTrue(descRoute.orderedStops.none { it.isTerminal })
        assertTrue(descRoute.isDescendingOrder)

        // Protecting in-use terminal from deletion
        assertTrue(repository.deleteTerminal(calambaTerm.terminalId).isFailure)

        // Fare calculation on descending route (Olongapo 193 KM -> San Fernando 131 KM = 62 KM)
        val olongapoStop = descRoute.placeOnlyStops[1]
        val sanFernandoStop = descRoute.placeOnlyStops[2]
        val descCalc = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = descRouteId,
                routeName = descRoute.route.routeName,
                originPlaceId = olongapoStop.effectivePlaceOrTerminalRefId,
                originName = olongapoStop.stopName,
                originSequence = olongapoStop.stop.stopSequence,
                originKm = olongapoStop.stop.routeKmPosition,
                destinationPlaceId = sanFernandoStop.effectivePlaceOrTerminalRefId,
                destinationName = sanFernandoStop.stopName,
                destinationSequence = sanFernandoStop.stop.stopSequence,
                destinationKm = sanFernandoStop.stop.routeKmPosition,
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

        assertEquals(BigDecimal("62.00"), descCalc.distanceKm.setScale(2))
        // 62 * 2.78 = 172.36 -> rounds .36 down to 172.00
        assertEquals(BigDecimal("172.00"), descCalc.totalAmount)
    }

    @Test
    fun `onboard passenger head count subtracts dropped passengers at To stop and uses place express km`() = runTest {
        repository.ensureInitialized()
        val cfg = repository.fareConfig.first()

        val terminals = repository.allTerminals.first()
        val calambaTerm = terminals.first { it.terminalName == "Calamba Terminal" }
        val ibaTerm = terminals.first { it.terminalName == "Iba Terminal" }
        val places = repository.allPlaces.first()
        val calambaPlace = places.first { it.placeName == "Calamba / Turbina / Sta. Rosa" } // 0 KM
        val sanFernando = places.first { it.placeName == "San Fernando" } // 131 KM
        val olongapo = places.first { it.placeName == "Olongapo" } // 193 KM
        val ibaPlace = places.first { it.placeName == "Iba" } // 275 KM -> Express 312 KM

        repository.savePlace(
            editingId = ibaPlace.placeId,
            placeName = ibaPlace.placeName,
            registeredKm = ibaPlace.registeredKm,
            expressRegisteredKm = BigDecimal("312.00"),
            description = ibaPlace.description,
            isActive = true
        ).getOrThrow()

        val routeId = repository.saveRoute(
            editingRouteId = null,
            routeCode = "ZMB-EXP",
            routeName = "Calamba–Iba Express Corridor",
            startTerminalId = calambaTerm.terminalId,
            endTerminalId = ibaTerm.terminalId,
            pesoPerKmRate = null,
            isActive = true,
            stops = listOf(
                RouteStopDraft(placeId = calambaPlace.placeId, placeName = calambaPlace.placeName, routeKmPosition = calambaPlace.registeredKm),
                RouteStopDraft(placeId = sanFernando.placeId, placeName = sanFernando.placeName, routeKmPosition = sanFernando.registeredKm),
                RouteStopDraft(placeId = olongapo.placeId, placeName = olongapo.placeName, routeKmPosition = olongapo.registeredKm),
                RouteStopDraft(placeId = ibaPlace.placeId, placeName = ibaPlace.placeName, routeKmPosition = ibaPlace.registeredKm)
            )
        ).getOrThrow()

        val tripId = repository.saveTrip(null, "Morning Zambales", routeId = routeId).getOrThrow()
        val route = repository.allRoutes.first().first { it.route.routeId == routeId }
        val stops = route.placeOnlyStops // [Calamba / Turbina (0), San Fernando (131), Olongapo (193), Iba (275 / Exp 312)]
        assertEquals(4, stops.size)
        assertTrue(stops.none { it.isTerminal })

        // Ticket 1: Calamba / Turbina -> Olongapo (3 pax)
        val t1Calc = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = routeId,
                routeName = route.route.routeName,
                originPlaceId = stops[0].effectivePlaceOrTerminalRefId,
                originName = stops[0].stopName,
                originSequence = stops[0].stop.stopSequence,
                originKm = stops[0].stop.routeKmPosition,
                destinationPlaceId = stops[2].effectivePlaceOrTerminalRefId,
                destinationName = stops[2].stopName,
                destinationSequence = stops[2].stop.stopSequence,
                destinationKm = stops[2].stop.routeKmPosition,
                effectiveRatePerKm = cfg.defaultPesoPerKm,
                usesCustomRouteRate = false,
                minimumFare = cfg.minimumFare,
                minimumKm = cfg.minimumKm,
                roundingMethod = cfg.roundingMethod,
                passengerCount = 3
            )
        ) as FareCalculationResult.Valid
        repository.issueTicket(t1Calc, stops[0].effectivePlaceOrTerminalRefId, stops[2].effectivePlaceOrTerminalRefId, cfg, tripId).getOrThrow()

        // Ticket 2: Calamba / Turbina -> San Fernando (4 pax)
        val t2Calc = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = routeId,
                routeName = route.route.routeName,
                originPlaceId = stops[0].effectivePlaceOrTerminalRefId,
                originName = stops[0].stopName,
                originSequence = stops[0].stop.stopSequence,
                originKm = stops[0].stop.routeKmPosition,
                destinationPlaceId = stops[1].effectivePlaceOrTerminalRefId,
                destinationName = stops[1].stopName,
                destinationSequence = stops[1].stop.stopSequence,
                destinationKm = stops[1].stop.routeKmPosition,
                effectiveRatePerKm = cfg.defaultPesoPerKm,
                usesCustomRouteRate = false,
                minimumFare = cfg.minimumFare,
                minimumKm = cfg.minimumKm,
                roundingMethod = cfg.roundingMethod,
                passengerCount = 4
            )
        ) as FareCalculationResult.Valid
        repository.issueTicket(t2Calc, stops[0].effectivePlaceOrTerminalRefId, stops[1].effectivePlaceOrTerminalRefId, cfg, tripId).getOrThrow()

        // Ticket 3: San Fernando -> Iba (2 pax, Express KM 312)
        val t3Calc = FareCalculatorEngine.calculate(
            FareCalculationInput(
                routeId = routeId,
                routeName = route.route.routeName,
                originPlaceId = stops[1].effectivePlaceOrTerminalRefId,
                originName = stops[1].stopName,
                originSequence = stops[1].stop.stopSequence,
                originKm = stops[1].stop.routeKmPosition,
                destinationPlaceId = stops[3].effectivePlaceOrTerminalRefId,
                destinationName = stops[3].stopName,
                destinationSequence = stops[3].stop.stopSequence,
                destinationKm = stops[3].expressRegisteredKm!!,
                isDestinationExpressKm = true,
                effectiveRatePerKm = cfg.defaultPesoPerKm,
                usesCustomRouteRate = false,
                minimumFare = cfg.minimumFare,
                minimumKm = cfg.minimumKm,
                roundingMethod = cfg.roundingMethod,
                isExpressMode = true,
                passengerCount = 2
            )
        ) as FareCalculationResult.Valid
        repository.issueTicket(t3Calc, stops[1].effectivePlaceOrTerminalRefId, stops[3].effectivePlaceOrTerminalRefId, cfg, tripId).getOrThrow()

        val trip = repository.allTripsWithTickets.first().first { it.trip.tripId == tripId }
        val breakdown = com.example.ui.viewmodel.computePlacePassengerBreakdown(
            orderedStops = stops,
            tickets = trip.tickets,
            isExpressMode = true
        )

        // Calamba / Turbina / Sta. Rosa: +7 boarded -> 7 onboard
        assertEquals(7, breakdown[0].remainingPassengers)
        assertEquals(7, breakdown[0].boardingCount)
        assertEquals(0, breakdown[0].droppingCount)

        // San Fernando: -4 dropped (T2), +2 boarded (T3) -> 3 + 2 = 5 onboard
        assertEquals(5, breakdown[1].remainingPassengers)
        assertEquals(2, breakdown[1].boardingCount)
        assertEquals(4, breakdown[1].droppingCount)

        // Olongapo: -3 dropped (T1) -> 2 onboard
        assertEquals(2, breakdown[2].remainingPassengers)
        assertEquals(3, breakdown[2].droppingCount)

        // Iba (Express KM 312): -2 dropped (T3) -> 0 onboard
        assertEquals(0, breakdown[3].remainingPassengers)
        assertEquals(2, breakdown[3].droppingCount)
        assertEquals(BigDecimal("312.00"), breakdown[3].effectiveKm.setScale(2))
        assertTrue(breakdown[3].isUsingExpressKm)
    }

    @Test
    fun `github version comparison detects newer releases accurately`() {
        assertTrue(com.example.domain.GitHubUpdateChecker.isRemoteNewer("1.10.0", "v1.10.1"))
        assertTrue(com.example.domain.GitHubUpdateChecker.isRemoteNewer("1.10.0", "v2.0.0"))
        assertFalse(com.example.domain.GitHubUpdateChecker.isRemoteNewer("1.10.0", "v1.10.0"))
        assertFalse(com.example.domain.GitHubUpdateChecker.isRemoteNewer("1.10.0", "v1.9.0"))
        assertEquals("1.10.0", BuildConfig.VERSION_NAME)
        assertEquals(11000, BuildConfig.VERSION_CODE)
    }
}
