package com.example.data.local

import androidx.room.withTransaction
import com.example.domain.RoundingMethod
import java.math.BigDecimal

object DatabaseSeeder {

    private val LEGACY_EXAMPLE_PLACE_NAMES = setOf(
        "Dau",
        "Tarlac City",
        "Urdaneta",
        "Alabang",
        "Calamba",
        "Lipa City"
    )

    private val OFFICIAL_REGISTERED_PLACES: List<Pair<String, String>> = listOf(
        "0.00" to "Calamba / Turbina / Sta. Rosa",
        "53.00" to "Pasay / Buendia / Magallanes",
        "62.00" to "Camachile / Balintawak",
        "131.00" to "San Fernando",
        "137.00" to "Bacolor",
        "140.00" to "Betis",
        "142.00" to "Guagua",
        "145.00" to "Sta. Monica / Sto. Tomas / Concepcion",
        "150.00" to "Pasbul",
        "151.00" to "Remedius / Mircur",
        "153.00" to "Sta. Cruz Lubao",
        "155.00" to "Palcaragan",
        "156.00" to "Sn. Roque / Double",
        "157.00" to "Luacpao",
        "159.00" to "Sn. Isidro",
        "160.00" to "Prado Sionco",
        "161.00" to "Prado Saba",
        "162.00" to "Balsic",
        "164.00" to "Daang Bago",
        "165.00" to "Layac",
        "166.00" to "Dinalupian",
        "169.00" to "Luacan",
        "171.00" to "Sagu / Cono",
        "172.00" to "Sn. Benito",
        "173.00" to "Magsaysay / Colo",
        "174.00" to "Naparing",
        "175.00" to "Happy Valley",
        "177.00" to "Pinulot / Casa Bonita",
        "178.00" to "San Pablo / Sacrifice",
        "179.00" to "Roosevelt",
        "180.00" to "Pitong Gatang",
        "181.00" to "Tipo",
        "184.00" to "Bangal",
        "187.00" to "N. Cabalan / Calapati",
        "193.00" to "Olongapo",
        "198.00" to "Barreto",
        "199.00" to "Matain",
        "201.00" to "Calapuan",
        "203.00" to "Calapandayan",
        "204.00" to "Subic",
        "206.00" to "Manggahan",
        "208.00" to "Aningway",
        "210.00" to "Pamatawan",
        "212.00" to "Castillejos",
        "216.00" to "Nagbunga",
        "217.00" to "Sto. Domingo",
        "219.00" to "San Marcilino",
        "220.00" to "Limasin",
        "223.00" to "Loong",
        "227.00" to "San Antonio",
        "229.00" to "San Miguel",
        "231.00" to "Beddeng",
        "236.00" to "San Narciso",
        "240.00" to "San Felipe",
        "241.00" to "Sindol",
        "246.00" to "Maloma",
        "247.00" to "Anonang",
        "248.00" to "Longos",
        "251.00" to "Cabangan",
        "253.00" to "Sta. Rita",
        "255.00" to "Apo-Apo",
        "256.00" to "Sapang Bato",
        "257.00" to "Mabanglit",
        "258.00" to "Panan",
        "261.00" to "Binaliktad",
        "263.00" to "Porac",
        "265.00" to "Bucao",
        "268.00" to "Carael",
        "269.00" to "Botolan",
        "271.00" to "Bangcal / Cauayan",
        "275.00" to "Iba"
    )

    suspend fun seedIfEmpty(database: AppDatabase) {
        val configDao = database.fareConfigDao()
        val categoryDao = database.passengerCategoryDao()
        val terminalDao = database.terminalDao()
        val placeDao = database.placeDao()
        val routeDao = database.routeDao()
        val stopDao = database.routeStopDao()
        val groupDao = database.routeGroupDao()
        val tripDao = database.tripDao()
        val ticketDao = database.ticketDao()

        if (configDao.getConfigSync() == null) {
            configDao.upsertConfig(
                FareConfigEntity(
                    configId = 1,
                    defaultPesoPerKm = BigDecimal("2.78"),
                    discountPerKm = BigDecimal("0.56"),
                    minimumFare = BigDecimal("60.00"),
                    minimumKm = BigDecimal("21.00"),
                    roundingMethod = RoundingMethod.NEAREST_PESO,
                    currencyCode = "PHP",
                    currencySymbol = "₱",
                    companyName = "ByaheFare Transit Lines",
                    ticketPrefix = "BF",
                    ticketFooterMessage = "Please retain this ticket for inspection. Safe travels!"
                )
            )
        }

        if (categoryDao.getAllCategoriesSync().isEmpty()) {
            categoryDao.insertAll(
                listOf(
                    PassengerCategoryEntity(
                        name = "Regular",
                        discountPercent = BigDecimal("0.00"),
                        isActive = true,
                        isDefault = true
                    ),
                    PassengerCategoryEntity(
                        name = "Student",
                        discountPercent = BigDecimal("20.00"),
                        isActive = true,
                        isDefault = false
                    ),
                    PassengerCategoryEntity(
                        name = "Senior Citizen",
                        discountPercent = BigDecimal("20.00"),
                        isActive = true,
                        isDefault = false
                    ),
                    PassengerCategoryEntity(
                        name = "PWD",
                        discountPercent = BigDecimal("20.00"),
                        isActive = true,
                        isDefault = false
                    )
                )
            )
        }

        val existingPlaces = placeDao.getAllPlacesSync()
        val existingTickets = ticketDao.getAllTicketsSync()

        // If an existing install still has only the old untouched example dataset (no tickets recorded),
        // cleanly replace the example records with the real Calamba–Iba terminals, places, and routes.
        val isUntouchedLegacyExampleSeed = existingPlaces.isNotEmpty() &&
            existingTickets.isEmpty() &&
            existingPlaces.all { it.placeName in LEGACY_EXAMPLE_PLACE_NAMES }

        if (existingPlaces.isNotEmpty() && !isUntouchedLegacyExampleSeed) {
            val existingTerminals = terminalDao.getAllTerminalsSync()
            if (existingTerminals.isEmpty()) {
                val now = System.currentTimeMillis()
                terminalDao.insertAll(
                    listOf(
                        TerminalEntity(
                            terminalName = "Calamba Terminal",
                            registeredKm = BigDecimal("0.00"),
                            description = "Calamba origin dispatch terminal",
                            isActive = true,
                            createdAt = now,
                            updatedAt = now
                        ),
                        TerminalEntity(
                            terminalName = "Iba Terminal",
                            registeredKm = BigDecimal("275.00"),
                            description = "Iba Zambales provincial terminal",
                            isActive = true,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                )
            }
            if (tripDao.getAllTripsSync().isEmpty()) {
                val now = System.currentTimeMillis()
                val firstRoute = routeDao.getAllRoutesSync().firstOrNull()
                tripDao.insertTrip(
                    TripEntity(
                        tripName = "Trip 1",
                        routeId = firstRoute?.routeId,
                        routeNameSnapshot = firstRoute?.routeName ?: "",
                        startTerminalNameSnapshot = firstRoute?.originName ?: "",
                        endTerminalNameSnapshot = firstRoute?.destinationName ?: "",
                        notes = "Default active trip",
                        isActive = true,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
            return
        }

        database.withTransaction {
            if (isUntouchedLegacyExampleSeed) {
                tripDao.deleteAll()
                groupDao.deleteAllAssignments()
                stopDao.deleteAll()
                groupDao.deleteAllGroups()
                routeDao.deleteAll()
                placeDao.deleteAll()
                terminalDao.deleteAll()
            }

            val now = System.currentTimeMillis()

            // Seed Terminals (Calamba Terminal = 00 KM, Iba Terminal = 275 KM)
            val calambaTermId = terminalDao.insertTerminal(
                TerminalEntity(
                    terminalName = "Calamba Terminal",
                    registeredKm = BigDecimal("0.00"),
                    description = "Calamba dispatch terminal (00 KM)",
                    isActive = true,
                    createdAt = now - 200_000,
                    updatedAt = now - 200_000
                )
            )
            val ibaTermId = terminalDao.insertTerminal(
                TerminalEntity(
                    terminalName = "Iba Terminal",
                    registeredKm = BigDecimal("275.00"),
                    description = "Iba Zambales terminal (275 KM)",
                    isActive = true,
                    createdAt = now - 190_000,
                    updatedAt = now - 190_000
                )
            )

            // Seed Official Registered Places (71 places from 0 KM to 275 KM)
            val insertedPlaces = OFFICIAL_REGISTERED_PLACES.mapIndexed { index, (kmStr, placeName) ->
                val km = BigDecimal(kmStr)
                val ts = now - (OFFICIAL_REGISTERED_PLACES.size - index) * 1_000L
                val placeId = placeDao.insertPlace(
                    PlaceEntity(
                        placeName = placeName,
                        municipalityCity = "",
                        province = "",
                        registeredKm = km,
                        expressRegisteredKm = null,
                        description = "",
                        isActive = true,
                        createdAt = ts,
                        updatedAt = ts
                    )
                )
                placeId to km
            }

            // Route 1: Calamba Terminal (00 KM) -> Iba Terminal (275 KM) — Lowest to Highest KM
            // Route stops contain Places ONLY so Terminals are never pickable in Calculator From/To
            val calambaToIbaRouteId = routeDao.insertRoute(
                RouteEntity(
                    routeCode = "CAL-IBA",
                    routeName = "Calamba Terminal – Iba Terminal",
                    startTerminalId = calambaTermId,
                    endTerminalId = ibaTermId,
                    originName = "Calamba Terminal",
                    destinationName = "Iba Terminal",
                    totalDistanceKm = BigDecimal("275.00"),
                    pesoPerKmRate = null,
                    isActive = true,
                    createdAt = now - 100_000,
                    updatedAt = now - 100_000
                )
            )
            stopDao.insertStops(
                insertedPlaces.mapIndexed { index, (placeId, km) ->
                    RouteStopEntity(
                        routeId = calambaToIbaRouteId,
                        placeId = placeId,
                        terminalId = null,
                        stopSequence = index + 1,
                        routeKmPosition = km
                    )
                }
            )

            // Route 2: Iba Terminal (275 KM) -> Calamba Terminal (00 KM) — Highest to Lowest KM
            val ibaToCalambaRouteId = routeDao.insertRoute(
                RouteEntity(
                    routeCode = "IBA-CAL",
                    routeName = "Iba Terminal – Calamba Terminal",
                    startTerminalId = ibaTermId,
                    endTerminalId = calambaTermId,
                    originName = "Iba Terminal",
                    destinationName = "Calamba Terminal",
                    totalDistanceKm = BigDecimal("275.00"),
                    pesoPerKmRate = null,
                    isActive = true,
                    createdAt = now - 90_000,
                    updatedAt = now - 90_000
                )
            )
            stopDao.insertStops(
                insertedPlaces.asReversed().mapIndexed { index, (placeId, km) ->
                    RouteStopEntity(
                        routeId = ibaToCalambaRouteId,
                        placeId = placeId,
                        terminalId = null,
                        stopSequence = index + 1,
                        routeKmPosition = km
                    )
                }
            )

            if (tripDao.getAllTripsSync().isEmpty()) {
                tripDao.insertTrip(
                    TripEntity(
                        tripName = "Trip 1",
                        routeId = calambaToIbaRouteId,
                        routeNameSnapshot = "Calamba Terminal – Iba Terminal",
                        startTerminalNameSnapshot = "Calamba Terminal",
                        endTerminalNameSnapshot = "Iba Terminal",
                        notes = "Default active trip",
                        isActive = true,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
    }
}
