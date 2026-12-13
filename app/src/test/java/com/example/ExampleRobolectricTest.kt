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
            municipalityCity = "Manila",
            province = "Metro Manila",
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

        // Tamper with JSON and verify checksum fails
        val tampered = json.replace("195.00", "999.00")
        assertTrue(BackupSerializer.parseAndValidate(tampered).isFailure)

        // Add another route and verify restore brings back exact snapshot
        val places = repository.allPlaces.first()
        repository.saveRoute(
            editingRouteId = null,
            routeCode = "TEST-1",
            routeName = "Temp Route",
            pesoPerKmRate = null,
            isActive = true,
            stops = listOf(
                RouteStopDraft(places[0].placeId, places[0].placeName, BigDecimal("0")),
                RouteStopDraft(places[1].placeId, places[1].placeName, BigDecimal("25"))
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
}

