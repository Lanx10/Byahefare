package com.example.data.local

import androidx.room.withTransaction
import com.example.domain.RoundingMethod
import java.math.BigDecimal

object DatabaseSeeder {

    suspend fun seedIfEmpty(database: AppDatabase) {
        val configDao = database.fareConfigDao()
        val categoryDao = database.passengerCategoryDao()
        val terminalDao = database.terminalDao()
        val placeDao = database.placeDao()
        val tripDao = database.tripDao()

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
        val existingTerminals = terminalDao.getAllTerminalsSync()

        if (existingPlaces.isNotEmpty()) {
            // Ensure sample terminals exist for upgraded DBs that didn't have terminals yet
            if (existingTerminals.isEmpty()) {
                val now = System.currentTimeMillis()
                terminalDao.insertAll(
                    listOf(
                        TerminalEntity(
                            terminalName = "Pasay Terminal",
                            registeredKm = BigDecimal("0.00"),
                            description = "Southern Metro Manila dispatch terminal",
                            isActive = true,
                            createdAt = now,
                            updatedAt = now
                        ),
                        TerminalEntity(
                            terminalName = "Lingayen Terminal",
                            registeredKm = BigDecimal("220.00"),
                            description = "Pangasinan Capitol provincial terminal",
                            isActive = true,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                )
            }
            if (tripDao.getAllTripsSync().isEmpty()) {
                val now = System.currentTimeMillis()
                val firstRoute = database.routeDao().getAllRoutesSync().firstOrNull()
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
            val now = System.currentTimeMillis()

            // Seed Terminals
            val pasayTermId = terminalDao.insertTerminal(
                TerminalEntity(
                    terminalName = "Pasay Terminal",
                    registeredKm = BigDecimal("0.00"),
                    description = "Southern Metro Manila provincial bus terminal hub",
                    isActive = true,
                    createdAt = now - 600_000,
                    updatedAt = now - 600_000
                )
            )
            val cubaoTermId = terminalDao.insertTerminal(
                TerminalEntity(
                    terminalName = "Cubao Terminal",
                    registeredKm = BigDecimal("12.00"),
                    description = "EDSA Araneta Northbound dispatch terminal",
                    isActive = true,
                    createdAt = now - 550_000,
                    updatedAt = now - 550_000
                )
            )
            val lingayenTermId = terminalDao.insertTerminal(
                TerminalEntity(
                    terminalName = "Lingayen Terminal",
                    registeredKm = BigDecimal("220.00"),
                    description = "Pangasinan Capitol provincial terminal",
                    isActive = true,
                    createdAt = now - 500_000,
                    updatedAt = now - 500_000
                )
            )
            val baguioTermId = terminalDao.insertTerminal(
                TerminalEntity(
                    terminalName = "Baguio Terminal",
                    registeredKm = BigDecimal("254.00"),
                    description = "Gov. Pack Road mountain terminal",
                    isActive = true,
                    createdAt = now - 450_000,
                    updatedAt = now - 450_000
                )
            )
            val pitxTermId = terminalDao.insertTerminal(
                TerminalEntity(
                    terminalName = "PITX Terminal",
                    registeredKm = BigDecimal("0.00"),
                    description = "Parañaque Integrated Terminal Exchange",
                    isActive = true,
                    createdAt = now - 400_000,
                    updatedAt = now - 400_000
                )
            )
            val batangasTermId = terminalDao.insertTerminal(
                TerminalEntity(
                    terminalName = "Batangas Pier Terminal",
                    registeredKm = BigDecimal("102.00"),
                    description = "Batangas Port Passenger Terminal",
                    isActive = true,
                    createdAt = now - 350_000,
                    updatedAt = now - 350_000
                )
            )

            // Seed Places (intermediate stops)
            val dauId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "Dau",
                    municipalityCity = "Mabalacat City",
                    province = "Pampanga",
                    registeredKm = BigDecimal("90.00"),
                    description = "Dau Common Bus Terminal via NLEX",
                    isActive = true,
                    createdAt = now - 500_000,
                    updatedAt = now - 500_000
                )
            )
            val tarlacId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "Tarlac City",
                    municipalityCity = "Tarlac City",
                    province = "Tarlac",
                    registeredKm = BigDecimal("130.00"),
                    description = "Siesta / MacArthur Highway central junction",
                    isActive = true,
                    createdAt = now - 450_000,
                    updatedAt = now - 450_000
                )
            )
            val urdanetaId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "Urdaneta",
                    municipalityCity = "Urdaneta City",
                    province = "Pangasinan",
                    registeredKm = BigDecimal("190.00"),
                    description = "Urdaneta TPLEX Exit & Commercial Stop",
                    isActive = true,
                    createdAt = now - 400_000,
                    updatedAt = now - 400_000
                )
            )
            val alabangId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "Alabang",
                    municipalityCity = "Muntinlupa City",
                    province = "Metro Manila",
                    registeredKm = BigDecimal("16.00"),
                    description = "South Station / SLEX Alabang viaduct stop",
                    isActive = true,
                    createdAt = now - 200_000,
                    updatedAt = now - 200_000
                )
            )
            val calambaId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "Calamba",
                    municipalityCity = "Calamba City",
                    province = "Laguna",
                    registeredKm = BigDecimal("46.00"),
                    description = "Turbina / Calamba Grand Terminal",
                    isActive = true,
                    createdAt = now - 150_000,
                    updatedAt = now - 150_000
                )
            )
            val lipaId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "Lipa City",
                    municipalityCity = "Lipa City",
                    province = "Batangas",
                    registeredKm = BigDecimal("74.00"),
                    description = "SM Lipa / STAR Tollway exit terminal",
                    isActive = true,
                    createdAt = now - 100_000,
                    updatedAt = now - 100_000
                )
            )

            val routeDao = database.routeDao()
            val stopDao = database.routeStopDao()
            val groupDao = database.routeGroupDao()

            // Route 1: Pasay Terminal (00) -> Lingayen Terminal (220) — Lowest to Highest KM
            val route1Id = routeDao.insertRoute(
                RouteEntity(
                    routeCode = "NLX-01",
                    routeName = "Pasay City – Lingayen",
                    startTerminalId = pasayTermId,
                    endTerminalId = lingayenTermId,
                    originName = "Pasay Terminal",
                    destinationName = "Lingayen Terminal",
                    totalDistanceKm = BigDecimal("220.00"),
                    pesoPerKmRate = null,
                    isActive = true,
                    createdAt = now - 400_000,
                    updatedAt = now - 400_000
                )
            )
            stopDao.insertStops(
                listOf(
                    RouteStopEntity(routeId = route1Id, terminalId = pasayTermId, stopSequence = 1, routeKmPosition = BigDecimal("0.00")),
                    RouteStopEntity(routeId = route1Id, placeId = dauId, stopSequence = 2, routeKmPosition = BigDecimal("90.00")),
                    RouteStopEntity(routeId = route1Id, placeId = tarlacId, stopSequence = 3, routeKmPosition = BigDecimal("130.00")),
                    RouteStopEntity(routeId = route1Id, placeId = urdanetaId, stopSequence = 4, routeKmPosition = BigDecimal("190.00")),
                    RouteStopEntity(routeId = route1Id, terminalId = lingayenTermId, stopSequence = 5, routeKmPosition = BigDecimal("220.00"))
                )
            )

            // Route 2: Lingayen Terminal (220) -> Pasay Terminal (00) — Highest to Lowest KM
            val route2ReturnId = routeDao.insertRoute(
                RouteEntity(
                    routeCode = "NLX-01R",
                    routeName = "Lingayen – Pasay (Return)",
                    startTerminalId = lingayenTermId,
                    endTerminalId = pasayTermId,
                    originName = "Lingayen Terminal",
                    destinationName = "Pasay Terminal",
                    totalDistanceKm = BigDecimal("220.00"),
                    pesoPerKmRate = null,
                    isActive = true,
                    createdAt = now - 350_000,
                    updatedAt = now - 350_000
                )
            )
            stopDao.insertStops(
                listOf(
                    RouteStopEntity(routeId = route2ReturnId, terminalId = lingayenTermId, stopSequence = 1, routeKmPosition = BigDecimal("220.00")),
                    RouteStopEntity(routeId = route2ReturnId, placeId = urdanetaId, stopSequence = 2, routeKmPosition = BigDecimal("190.00")),
                    RouteStopEntity(routeId = route2ReturnId, placeId = tarlacId, stopSequence = 3, routeKmPosition = BigDecimal("130.00")),
                    RouteStopEntity(routeId = route2ReturnId, placeId = dauId, stopSequence = 4, routeKmPosition = BigDecimal("90.00")),
                    RouteStopEntity(routeId = route2ReturnId, terminalId = pasayTermId, stopSequence = 5, routeKmPosition = BigDecimal("0.00"))
                )
            )

            // Route 3: Cubao Terminal (12) -> Baguio Terminal (254)
            val route3Id = routeDao.insertRoute(
                RouteEntity(
                    routeCode = "NLX-02",
                    routeName = "Cubao – Baguio City",
                    startTerminalId = cubaoTermId,
                    endTerminalId = baguioTermId,
                    originName = "Cubao Terminal",
                    destinationName = "Baguio Terminal",
                    totalDistanceKm = BigDecimal("242.00"),
                    pesoPerKmRate = null,
                    isActive = true,
                    createdAt = now - 300_000,
                    updatedAt = now - 300_000
                )
            )
            stopDao.insertStops(
                listOf(
                    RouteStopEntity(routeId = route3Id, terminalId = cubaoTermId, stopSequence = 1, routeKmPosition = BigDecimal("12.00")),
                    RouteStopEntity(routeId = route3Id, placeId = dauId, stopSequence = 2, routeKmPosition = BigDecimal("90.00")),
                    RouteStopEntity(routeId = route3Id, placeId = tarlacId, stopSequence = 3, routeKmPosition = BigDecimal("130.00")),
                    RouteStopEntity(routeId = route3Id, placeId = urdanetaId, stopSequence = 4, routeKmPosition = BigDecimal("190.00")),
                    RouteStopEntity(routeId = route3Id, terminalId = baguioTermId, stopSequence = 5, routeKmPosition = BigDecimal("254.00"))
                )
            )

            // Route 4: PITX Terminal (00) -> Batangas Pier Terminal (102)
            val route4Id = routeDao.insertRoute(
                RouteEntity(
                    routeCode = "SLX-01",
                    routeName = "PITX – Batangas Pier",
                    startTerminalId = pitxTermId,
                    endTerminalId = batangasTermId,
                    originName = "PITX Terminal",
                    destinationName = "Batangas Pier Terminal",
                    totalDistanceKm = BigDecimal("102.00"),
                    pesoPerKmRate = null,
                    isActive = true,
                    createdAt = now - 200_000,
                    updatedAt = now - 200_000
                )
            )
            stopDao.insertStops(
                listOf(
                    RouteStopEntity(routeId = route4Id, terminalId = pitxTermId, stopSequence = 1, routeKmPosition = BigDecimal("0.00")),
                    RouteStopEntity(routeId = route4Id, placeId = alabangId, stopSequence = 2, routeKmPosition = BigDecimal("16.00")),
                    RouteStopEntity(routeId = route4Id, placeId = calambaId, stopSequence = 3, routeKmPosition = BigDecimal("46.00")),
                    RouteStopEntity(routeId = route4Id, placeId = lipaId, stopSequence = 4, routeKmPosition = BigDecimal("74.00")),
                    RouteStopEntity(routeId = route4Id, terminalId = batangasTermId, stopSequence = 5, routeKmPosition = BigDecimal("102.00"))
                )
            )

            if (tripDao.getAllTripsSync().isEmpty()) {
                tripDao.insertTrip(
                    TripEntity(
                        tripName = "Trip 1",
                        routeId = route1Id,
                        routeNameSnapshot = "Pasay City – Lingayen",
                        startTerminalNameSnapshot = "Pasay Terminal",
                        endTerminalNameSnapshot = "Lingayen Terminal",
                        notes = "Default active trip",
                        isActive = true,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }

            val northGroupId = groupDao.insertGroup(
                RouteGroupEntity(
                    groupName = "Northern Luzon Routes",
                    description = "Pangasinan, Tarlac, and Cordillera provincial corridors",
                    createdAt = now - 300_000,
                    updatedAt = now - 300_000
                )
            )
            val southGroupId = groupDao.insertGroup(
                RouteGroupEntity(
                    groupName = "Southern Luzon Routes",
                    description = "Laguna and Batangas SLEX / STAR corridor services",
                    createdAt = now - 200_000,
                    updatedAt = now - 200_000
                )
            )

            groupDao.insertAssignments(
                listOf(
                    RouteGroupAssignmentEntity(groupId = northGroupId, routeId = route1Id),
                    RouteGroupAssignmentEntity(groupId = northGroupId, routeId = route2ReturnId),
                    RouteGroupAssignmentEntity(groupId = northGroupId, routeId = route3Id),
                    RouteGroupAssignmentEntity(groupId = southGroupId, routeId = route4Id)
                )
            )
        }
    }
}
