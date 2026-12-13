package com.example.data.local

import androidx.room.withTransaction
import com.example.domain.RoundingMethod
import java.math.BigDecimal

object DatabaseSeeder {

    suspend fun seedIfEmpty(database: AppDatabase) {
        val configDao = database.fareConfigDao()
        val categoryDao = database.passengerCategoryDao()
        val placeDao = database.placeDao()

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

        val tripDao = database.tripDao()
        if (tripDao.getAllTripsSync().isEmpty()) {
            val now = System.currentTimeMillis()
            tripDao.insertTrip(
                TripEntity(
                    tripName = "Trip 1",
                    notes = "Default active trip",
                    isActive = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }

        if (placeDao.getAllPlacesSync().isNotEmpty()) return

        database.withTransaction {
            val now = System.currentTimeMillis()
            val pasayId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "Pasay City",
                    municipalityCity = "Pasay City",
                    province = "Metro Manila",
                    registeredKm = BigDecimal("0.00"),
                    description = "Southern Metro Manila provincial bus terminal hub",
                    isActive = true,
                    createdAt = now - 600_000,
                    updatedAt = now - 600_000
                )
            )
            val cubaoId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "Cubao",
                    municipalityCity = "Quezon City",
                    province = "Metro Manila",
                    registeredKm = BigDecimal("12.00"),
                    description = "EDSA Araneta Northbound dispatch terminal",
                    isActive = true,
                    createdAt = now - 550_000,
                    updatedAt = now - 550_000
                )
            )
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
            val lingayenId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "Lingayen",
                    municipalityCity = "Lingayen",
                    province = "Pangasinan",
                    registeredKm = BigDecimal("220.00"),
                    description = "Pangasinan Capitol provincial terminal",
                    isActive = true,
                    createdAt = now - 350_000,
                    updatedAt = now - 350_000
                )
            )
            val baguioId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "Baguio City",
                    municipalityCity = "Baguio City",
                    province = "Benguet",
                    registeredKm = BigDecimal("250.00"),
                    description = "Gov. Pack Road mountain terminal",
                    isActive = true,
                    createdAt = now - 300_000,
                    updatedAt = now - 300_000
                )
            )
            val pitxId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "PITX Parañaque",
                    municipalityCity = "Parañaque City",
                    province = "Metro Manila",
                    registeredKm = BigDecimal("0.00"),
                    description = "Parañaque Integrated Terminal Exchange",
                    isActive = true,
                    createdAt = now - 250_000,
                    updatedAt = now - 250_000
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
            val batangasId = placeDao.insertPlace(
                PlaceEntity(
                    placeName = "Batangas Pier",
                    municipalityCity = "Batangas City",
                    province = "Batangas",
                    registeredKm = BigDecimal("102.00"),
                    description = "Batangas Port Passenger Terminal",
                    isActive = true,
                    createdAt = now - 50_000,
                    updatedAt = now - 50_000
                )
            )

            val routeDao = database.routeDao()
            val stopDao = database.routeStopDao()
            val groupDao = database.routeGroupDao()

            // Route 1: Pasay City – Lingayen (Prompt Reference Route!)
            val route1Id = routeDao.insertRoute(
                RouteEntity(
                    routeCode = "NLX-01",
                    routeName = "Pasay City – Lingayen",
                    originName = "Pasay City",
                    destinationName = "Lingayen",
                    totalDistanceKm = BigDecimal("220.00"),
                    pesoPerKmRate = null, // Uses default ₱1.50/KM
                    isActive = true,
                    createdAt = now - 400_000,
                    updatedAt = now - 400_000
                )
            )
            stopDao.insertStops(
                listOf(
                    RouteStopEntity(routeId = route1Id, placeId = pasayId, stopSequence = 1, routeKmPosition = BigDecimal("0.00")),
                    RouteStopEntity(routeId = route1Id, placeId = dauId, stopSequence = 2, routeKmPosition = BigDecimal("90.00")),
                    RouteStopEntity(routeId = route1Id, placeId = tarlacId, stopSequence = 3, routeKmPosition = BigDecimal("130.00")),
                    RouteStopEntity(routeId = route1Id, placeId = urdanetaId, stopSequence = 4, routeKmPosition = BigDecimal("190.00")),
                    RouteStopEntity(routeId = route1Id, placeId = lingayenId, stopSequence = 5, routeKmPosition = BigDecimal("220.00"))
                )
            )

            // Route 2: Cubao – Baguio City (Demonstrates route-relative KM positions and custom ₱/KM rate!)
            val route2Id = routeDao.insertRoute(
                RouteEntity(
                    routeCode = "NLX-02",
                    routeName = "Cubao – Baguio City",
                    originName = "Cubao",
                    destinationName = "Baguio City",
                    totalDistanceKm = BigDecimal("242.00"),
                    pesoPerKmRate = BigDecimal("1.85"),
                    isActive = true,
                    createdAt = now - 300_000,
                    updatedAt = now - 300_000
                )
            )
            stopDao.insertStops(
                listOf(
                    RouteStopEntity(routeId = route2Id, placeId = cubaoId, stopSequence = 1, routeKmPosition = BigDecimal("0.00")),
                    RouteStopEntity(routeId = route2Id, placeId = dauId, stopSequence = 2, routeKmPosition = BigDecimal("78.00")),
                    RouteStopEntity(routeId = route2Id, placeId = tarlacId, stopSequence = 3, routeKmPosition = BigDecimal("118.00")),
                    RouteStopEntity(routeId = route2Id, placeId = urdanetaId, stopSequence = 4, routeKmPosition = BigDecimal("178.00")),
                    RouteStopEntity(routeId = route2Id, placeId = baguioId, stopSequence = 5, routeKmPosition = BigDecimal("242.00"))
                )
            )

            // Route 3: PITX – Batangas Pier
            val route3Id = routeDao.insertRoute(
                RouteEntity(
                    routeCode = "SLX-01",
                    routeName = "PITX – Batangas Pier",
                    originName = "PITX Parañaque",
                    destinationName = "Batangas Pier",
                    totalDistanceKm = BigDecimal("102.00"),
                    pesoPerKmRate = null,
                    isActive = true,
                    createdAt = now - 200_000,
                    updatedAt = now - 200_000
                )
            )
            stopDao.insertStops(
                listOf(
                    RouteStopEntity(routeId = route3Id, placeId = pitxId, stopSequence = 1, routeKmPosition = BigDecimal("0.00")),
                    RouteStopEntity(routeId = route3Id, placeId = alabangId, stopSequence = 2, routeKmPosition = BigDecimal("16.00")),
                    RouteStopEntity(routeId = route3Id, placeId = calambaId, stopSequence = 3, routeKmPosition = BigDecimal("46.00")),
                    RouteStopEntity(routeId = route3Id, placeId = lipaId, stopSequence = 4, routeKmPosition = BigDecimal("74.00")),
                    RouteStopEntity(routeId = route3Id, placeId = batangasId, stopSequence = 5, routeKmPosition = BigDecimal("102.00"))
                )
            )

            // Route 4: Pasay City – Dau Express
            val route4Id = routeDao.insertRoute(
                RouteEntity(
                    routeCode = "CLX-01",
                    routeName = "Pasay City – Dau Express",
                    originName = "Pasay City",
                    destinationName = "Dau",
                    totalDistanceKm = BigDecimal("90.00"),
                    pesoPerKmRate = BigDecimal("1.60"),
                    isActive = true,
                    createdAt = now - 100_000,
                    updatedAt = now - 100_000
                )
            )
            stopDao.insertStops(
                listOf(
                    RouteStopEntity(routeId = route4Id, placeId = pasayId, stopSequence = 1, routeKmPosition = BigDecimal("0.00")),
                    RouteStopEntity(routeId = route4Id, placeId = dauId, stopSequence = 2, routeKmPosition = BigDecimal("90.00"))
                )
            )

            val northGroupId = groupDao.insertGroup(
                RouteGroupEntity(
                    groupName = "Northern Luzon Routes",
                    description = "Pangasinan, Tarlac, and Cordillera provincial corridors",
                    createdAt = now - 300_000,
                    updatedAt = now - 300_000
                )
            )
            val centralGroupId = groupDao.insertGroup(
                RouteGroupEntity(
                    groupName = "Central Luzon Routes",
                    description = "Pampanga and Tarlac NLEX corridor services",
                    createdAt = now - 250_000,
                    updatedAt = now - 250_000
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
            val metroGroupId = groupDao.insertGroup(
                RouteGroupEntity(
                    groupName = "Metro Manila Routes",
                    description = "Inter-terminal Metro Manila shuttle corridors",
                    createdAt = now - 150_000,
                    updatedAt = now - 150_000
                )
            )

            groupDao.insertAssignments(
                listOf(
                    RouteGroupAssignmentEntity(groupId = northGroupId, routeId = route1Id),
                    RouteGroupAssignmentEntity(groupId = northGroupId, routeId = route2Id),
                    RouteGroupAssignmentEntity(groupId = centralGroupId, routeId = route4Id),
                    RouteGroupAssignmentEntity(groupId = centralGroupId, routeId = route1Id),
                    RouteGroupAssignmentEntity(groupId = southGroupId, routeId = route3Id),
                    RouteGroupAssignmentEntity(groupId = metroGroupId, routeId = route4Id)
                )
            )
        }
    }
}
