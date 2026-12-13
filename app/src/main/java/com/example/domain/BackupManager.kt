package com.example.domain

import com.example.data.local.FareConfigEntity
import com.example.data.local.PassengerCategoryEntity
import com.example.data.local.PlaceEntity
import com.example.data.local.RouteEntity
import com.example.data.local.RouteGroupAssignmentEntity
import com.example.data.local.RouteGroupEntity
import com.example.data.local.RouteStopEntity
import com.example.data.local.TicketEntity
import com.example.data.local.TripEntity
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.security.MessageDigest

data class BackupPayload(
    val backupVersion: Int = CURRENT_BACKUP_VERSION,
    val exportedAt: Long,
    val fareConfig: FareConfigEntity,
    val passengerCategories: List<PassengerCategoryEntity>,
    val places: List<PlaceEntity>,
    val routes: List<RouteEntity>,
    val routeStops: List<RouteStopEntity>,
    val routeGroups: List<RouteGroupEntity>,
    val routeGroupAssignments: List<RouteGroupAssignmentEntity>,
    val trips: List<TripEntity> = emptyList(),
    val tickets: List<TicketEntity>
) {
    companion object {
        const val CURRENT_BACKUP_VERSION = 1
    }
}

data class BackupPreview(
    val exportedAt: Long,
    val placesCount: Int,
    val routesCount: Int,
    val stopsCount: Int,
    val groupsCount: Int,
    val categoriesCount: Int,
    val tripsCount: Int,
    val ticketsCount: Int,
    val payload: BackupPayload
)

object BackupSerializer {

    fun serializeToJson(payload: BackupPayload): String {
        val dataObj = JSONObject().apply {
            put("fareConfig", JSONObject().apply {
                put("configId", payload.fareConfig.configId)
                put("defaultPesoPerKm", payload.fareConfig.defaultPesoPerKm.toPlainString())
                put("discountPerKm", payload.fareConfig.discountPerKm.toPlainString())
                put("minimumFare", payload.fareConfig.minimumFare.toPlainString())
                put("minimumKm", payload.fareConfig.minimumKm.toPlainString())
                put("roundingMethod", payload.fareConfig.roundingMethod.name)
                put("currencyCode", payload.fareConfig.currencyCode)
                put("currencySymbol", payload.fareConfig.currencySymbol)
                put("companyName", payload.fareConfig.companyName)
                put("ticketPrefix", payload.fareConfig.ticketPrefix)
                put("ticketFooterMessage", payload.fareConfig.ticketFooterMessage)
                put("showBreakdownOnTicket", payload.fareConfig.showBreakdownOnTicket)
                put("githubRepoUrl", payload.fareConfig.githubRepoUrl)
                put("updatedAt", payload.fareConfig.updatedAt)
            })

            put("passengerCategories", JSONArray().apply {
                payload.passengerCategories.forEach { cat ->
                    put(JSONObject().apply {
                        put("categoryId", cat.categoryId)
                        put("name", cat.name)
                        put("discountPercent", cat.discountPercent.toPlainString())
                        put("discountType", cat.discountType.name)
                        put("discountPerKm", cat.discountPerKm.toPlainString())
                        put("isActive", cat.isActive)
                        put("isDefault", cat.isDefault)
                    })
                }
            })

            put("places", JSONArray().apply {
                payload.places.forEach { p ->
                    put(JSONObject().apply {
                        put("placeId", p.placeId)
                        put("placeName", p.placeName)
                        put("municipalityCity", p.municipalityCity)
                        put("province", p.province)
                        put("registeredKm", p.registeredKm.toPlainString())
                        if (p.expressRegisteredKm != null) {
                            put("expressRegisteredKm", p.expressRegisteredKm.toPlainString())
                        } else {
                            put("expressRegisteredKm", JSONObject.NULL)
                        }
                        put("description", p.description)
                        put("isActive", p.isActive)
                        put("createdAt", p.createdAt)
                        put("updatedAt", p.updatedAt)
                    })
                }
            })

            put("routes", JSONArray().apply {
                payload.routes.forEach { r ->
                    put(JSONObject().apply {
                        put("routeId", r.routeId)
                        put("routeCode", r.routeCode)
                        put("routeName", r.routeName)
                        put("originName", r.originName)
                        put("destinationName", r.destinationName)
                        put("totalDistanceKm", r.totalDistanceKm.toPlainString())
                        if (r.pesoPerKmRate != null) {
                            put("pesoPerKmRate", r.pesoPerKmRate.toPlainString())
                        } else {
                            put("pesoPerKmRate", JSONObject.NULL)
                        }
                        put("isActive", r.isActive)
                        put("createdAt", r.createdAt)
                        put("updatedAt", r.updatedAt)
                    })
                }
            })

            put("routeStops", JSONArray().apply {
                payload.routeStops.forEach { s ->
                    put(JSONObject().apply {
                        put("stopId", s.stopId)
                        put("routeId", s.routeId)
                        put("placeId", s.placeId)
                        put("stopSequence", s.stopSequence)
                        put("routeKmPosition", s.routeKmPosition.toPlainString())
                    })
                }
            })

            put("routeGroups", JSONArray().apply {
                payload.routeGroups.forEach { g ->
                    put(JSONObject().apply {
                        put("groupId", g.groupId)
                        put("groupName", g.groupName)
                        put("description", g.description)
                        put("createdAt", g.createdAt)
                        put("updatedAt", g.updatedAt)
                    })
                }
            })

            put("routeGroupAssignments", JSONArray().apply {
                payload.routeGroupAssignments.forEach { a ->
                    put(JSONObject().apply {
                        put("groupId", a.groupId)
                        put("routeId", a.routeId)
                    })
                }
            })

            put("trips", JSONArray().apply {
                payload.trips.forEach { tr ->
                    put(JSONObject().apply {
                        put("tripId", tr.tripId)
                        put("tripName", tr.tripName)
                        put("notes", tr.notes)
                        put("isActive", tr.isActive)
                        put("createdAt", tr.createdAt)
                        put("updatedAt", tr.updatedAt)
                    })
                }
            })

            put("tickets", JSONArray().apply {
                payload.tickets.forEach { t ->
                    put(JSONObject().apply {
                        put("ticketId", t.ticketId)
                        put("ticketNumber", t.ticketNumber)
                        put("routeId", t.routeId ?: JSONObject.NULL)
                        put("routeNameSnapshot", t.routeNameSnapshot)
                        put("originPlaceId", t.originPlaceId ?: JSONObject.NULL)
                        put("originNameSnapshot", t.originNameSnapshot)
                        put("originKmSnapshot", t.originKmSnapshot.toPlainString())
                        put("destinationPlaceId", t.destinationPlaceId ?: JSONObject.NULL)
                        put("destinationNameSnapshot", t.destinationNameSnapshot)
                        put("destinationKmSnapshot", t.destinationKmSnapshot.toPlainString())
                        put("distanceKm", t.distanceKm.toPlainString())
                        put("ratePerKm", t.ratePerKm.toPlainString())
                        put("passengerCategoryName", t.passengerCategoryName)
                        put("discountPercent", t.discountPercent.toPlainString())
                        put("passengerCount", t.passengerCount)
                        put("baseFarePerPassenger", t.baseFarePerPassenger.toPlainString())
                        put("discountAmountPerPassenger", t.discountAmountPerPassenger.toPlainString())
                        put("finalFarePerPassenger", t.finalFarePerPassenger.toPlainString())
                        put("totalAmount", t.totalAmount.toPlainString())
                        put("minimumFareApplied", t.minimumFareApplied)
                        put("roundingMethodSnapshot", t.roundingMethodSnapshot)
                        put("companyNameSnapshot", t.companyNameSnapshot)
                        put("footerSnapshot", t.footerSnapshot)
                        put("discountSummarySnapshot", t.discountSummarySnapshot)
                        put("isExpress", t.isExpress)
                        put("tripId", t.tripId ?: JSONObject.NULL)
                        put("tripNameSnapshot", t.tripNameSnapshot)
                        put("issuedAt", t.issuedAt)
                    })
                }
            })
        }

        val canonicalDataString = dataObj.toString()
        val checksum = sha256(canonicalDataString)

        val root = JSONObject().apply {
            put("app", "ByaheFare")
            put("backupVersion", payload.backupVersion)
            put("exportedAt", payload.exportedAt)
            put("checksum", checksum)
            put("data", dataObj)
        }
        return root.toString(2)
    }

    fun parseAndValidate(rawJson: String): Result<BackupPreview> {
        return runCatching {
            val root = JSONObject(rawJson)
            require(root.optString("app") == "ByaheFare") {
                "Invalid backup file: not a ByaheFare offline backup."
            }
            val version = root.optInt("backupVersion", -1)
            require(version in 1..BackupPayload.CURRENT_BACKUP_VERSION) {
                "Unsupported backup version ($version)."
            }
            val exportedAt = root.getLong("exportedAt")
            val expectedChecksum = root.getString("checksum")
            val dataObj = root.getJSONObject("data")

            val actualChecksum = sha256(dataObj.toString())
            require(actualChecksum.equals(expectedChecksum, ignoreCase = true)) {
                "Backup integrity check failed (checksum mismatch). The file may be corrupted or modified."
            }

            val cfgObj = dataObj.getJSONObject("fareConfig")
            val fareConfig = FareConfigEntity(
                configId = cfgObj.optInt("configId", 1),
                defaultPesoPerKm = parsePositiveOrZeroDecimal(cfgObj.getString("defaultPesoPerKm"), "defaultPesoPerKm"),
                discountPerKm = parsePositiveOrZeroDecimal(cfgObj.optString("discountPerKm", "0.56"), "discountPerKm"),
                minimumFare = parsePositiveOrZeroDecimal(cfgObj.getString("minimumFare"), "minimumFare"),
                minimumKm = parsePositiveOrZeroDecimal(cfgObj.optString("minimumKm", "21.00"), "minimumKm"),
                roundingMethod = RoundingMethod.valueOf(cfgObj.getString("roundingMethod")),
                currencyCode = cfgObj.optString("currencyCode", "PHP"),
                currencySymbol = cfgObj.optString("currencySymbol", "₱"),
                companyName = cfgObj.optString("companyName", "ByaheFare Transit Lines"),
                ticketPrefix = cfgObj.optString("ticketPrefix", "BF"),
                ticketFooterMessage = cfgObj.optString("ticketFooterMessage", ""),
                showBreakdownOnTicket = cfgObj.optBoolean("showBreakdownOnTicket", true),
                githubRepoUrl = cfgObj.optString("githubRepoUrl", ""),
                updatedAt = cfgObj.optLong("updatedAt", System.currentTimeMillis())
            )
            require(fareConfig.defaultPesoPerKm > BigDecimal.ZERO) {
                "Backup has invalid default ₱/KM rate."
            }

            val catArr = dataObj.getJSONArray("passengerCategories")
            val categories = (0 until catArr.length()).map { i ->
                val obj = catArr.getJSONObject(i)
                val dType = runCatching {
                    DiscountType.valueOf(obj.optString("discountType", DiscountType.PERCENTAGE.name))
                }.getOrDefault(DiscountType.PERCENTAGE)
                val dPerKm = parsePositiveOrZeroDecimal(obj.optString("discountPerKm", "0"), "discountPerKm")
                PassengerCategoryEntity(
                    categoryId = obj.getLong("categoryId"),
                    name = obj.getString("name").trim(),
                    discountPercent = parsePositiveOrZeroDecimal(obj.getString("discountPercent"), "discountPercent"),
                    discountType = dType,
                    discountPerKm = dPerKm,
                    isActive = obj.optBoolean("isActive", true),
                    isDefault = obj.optBoolean("isDefault", false)
                )
            }
            require(categories.isNotEmpty()) { "Backup must include at least one passenger category." }

            val placesArr = dataObj.getJSONArray("places")
            val places = (0 until placesArr.length()).map { i ->
                val obj = placesArr.getJSONObject(i)
                PlaceEntity(
                    placeId = obj.getLong("placeId"),
                    placeName = obj.getString("placeName").trim(),
                    municipalityCity = obj.optString("municipalityCity", "").trim(),
                    province = obj.optString("province", "").trim(),
                    registeredKm = parsePositiveOrZeroDecimal(obj.getString("registeredKm"), "registeredKm"),
                    expressRegisteredKm = if (!obj.has("expressRegisteredKm") || obj.isNull("expressRegisteredKm") || obj.optString("expressRegisteredKm").isBlank()) {
                        null
                    } else {
                        parsePositiveOrZeroDecimal(obj.getString("expressRegisteredKm"), "expressRegisteredKm")
                    },
                    description = obj.optString("description", ""),
                    isActive = obj.optBoolean("isActive", true),
                    createdAt = obj.optLong("createdAt", exportedAt),
                    updatedAt = obj.optLong("updatedAt", exportedAt)
                )
            }
            val placeIds = places.map { it.placeId }.toSet()

            val routesArr = dataObj.getJSONArray("routes")
            val routes = (0 until routesArr.length()).map { i ->
                val obj = routesArr.getJSONObject(i)
                val customRate = if (obj.isNull("pesoPerKmRate")) {
                    null
                } else {
                    parsePositiveOrZeroDecimal(obj.getString("pesoPerKmRate"), "pesoPerKmRate").also {
                        require(it > BigDecimal.ZERO) { "Route rate must be > 0." }
                    }
                }
                RouteEntity(
                    routeId = obj.getLong("routeId"),
                    routeCode = obj.optString("routeCode", ""),
                    routeName = obj.getString("routeName").trim(),
                    originName = obj.getString("originName").trim(),
                    destinationName = obj.getString("destinationName").trim(),
                    totalDistanceKm = parsePositiveOrZeroDecimal(obj.getString("totalDistanceKm"), "totalDistanceKm"),
                    pesoPerKmRate = customRate,
                    isActive = obj.optBoolean("isActive", true),
                    createdAt = obj.optLong("createdAt", exportedAt),
                    updatedAt = obj.optLong("updatedAt", exportedAt)
                )
            }
            val routeIds = routes.map { it.routeId }.toSet()

            val stopsArr = dataObj.getJSONArray("routeStops")
            val routeStops = (0 until stopsArr.length()).map { i ->
                val obj = stopsArr.getJSONObject(i)
                val rId = obj.getLong("routeId")
                val pId = obj.getLong("placeId")
                require(rId in routeIds) { "Orphaned stop references missing routeId $rId." }
                require(pId in placeIds) { "Orphaned stop references missing placeId $pId." }
                RouteStopEntity(
                    stopId = obj.getLong("stopId"),
                    routeId = rId,
                    placeId = pId,
                    stopSequence = obj.getInt("stopSequence"),
                    routeKmPosition = parsePositiveOrZeroDecimal(obj.getString("routeKmPosition"), "routeKmPosition")
                )
            }

            // Validate stop KM monotonicity per route
            routeStops.groupBy { it.routeId }.forEach { (rId, stops) ->
                val sorted = stops.sortedBy { it.stopSequence }
                require(sorted.size >= 2) { "Route $rId in backup has fewer than 2 stops." }
                for (idx in 1 until sorted.size) {
                    require(sorted[idx].routeKmPosition > sorted[idx - 1].routeKmPosition) {
                        "Route $rId has invalid kilometer sequence in backup."
                    }
                }
            }

            val groupsArr = dataObj.getJSONArray("routeGroups")
            val routeGroups = (0 until groupsArr.length()).map { i ->
                val obj = groupsArr.getJSONObject(i)
                RouteGroupEntity(
                    groupId = obj.getLong("groupId"),
                    groupName = obj.getString("groupName").trim(),
                    description = obj.optString("description", ""),
                    createdAt = obj.optLong("createdAt", exportedAt),
                    updatedAt = obj.optLong("updatedAt", exportedAt)
                )
            }
            val groupIds = routeGroups.map { it.groupId }.toSet()

            val assignArr = dataObj.getJSONArray("routeGroupAssignments")
            val assignments = (0 until assignArr.length()).map { i ->
                val obj = assignArr.getJSONObject(i)
                val gId = obj.getLong("groupId")
                val rId = obj.getLong("routeId")
                require(gId in groupIds) { "Orphaned group assignment references missing groupId $gId." }
                require(rId in routeIds) { "Orphaned group assignment references missing routeId $rId." }
                RouteGroupAssignmentEntity(groupId = gId, routeId = rId)
            }

            val tripsArr = dataObj.optJSONArray("trips")
            val trips = if (tripsArr != null) {
                (0 until tripsArr.length()).map { i ->
                    val obj = tripsArr.getJSONObject(i)
                    TripEntity(
                        tripId = obj.getLong("tripId"),
                        tripName = obj.getString("tripName").trim(),
                        notes = obj.optString("notes", ""),
                        isActive = obj.optBoolean("isActive", true),
                        createdAt = obj.optLong("createdAt", exportedAt),
                        updatedAt = obj.optLong("updatedAt", exportedAt)
                    )
                }
            } else {
                emptyList()
            }
            val tripIds = trips.map { it.tripId }.toSet()

            val ticketsArr = dataObj.getJSONArray("tickets")
            val tickets = (0 until ticketsArr.length()).map { i ->
                val obj = ticketsArr.getJSONObject(i)
                val rawRouteId = if (obj.isNull("routeId")) null else obj.getLong("routeId")
                val safeRouteId = if (rawRouteId != null && rawRouteId in routeIds) rawRouteId else null
                val rawTripId = if (!obj.has("tripId") || obj.isNull("tripId")) null else obj.getLong("tripId")
                val safeTripId = if (rawTripId != null && rawTripId in tripIds) rawTripId else null
                TicketEntity(
                    ticketId = obj.getLong("ticketId"),
                    ticketNumber = obj.getString("ticketNumber"),
                    routeId = safeRouteId,
                    routeNameSnapshot = obj.getString("routeNameSnapshot"),
                    originPlaceId = if (obj.isNull("originPlaceId")) null else obj.getLong("originPlaceId"),
                    originNameSnapshot = obj.getString("originNameSnapshot"),
                    originKmSnapshot = parsePositiveOrZeroDecimal(obj.getString("originKmSnapshot"), "originKmSnapshot"),
                    destinationPlaceId = if (obj.isNull("destinationPlaceId")) null else obj.getLong("destinationPlaceId"),
                    destinationNameSnapshot = obj.getString("destinationNameSnapshot"),
                    destinationKmSnapshot = parsePositiveOrZeroDecimal(obj.getString("destinationKmSnapshot"), "destinationKmSnapshot"),
                    distanceKm = parsePositiveOrZeroDecimal(obj.getString("distanceKm"), "distanceKm"),
                    ratePerKm = parsePositiveOrZeroDecimal(obj.getString("ratePerKm"), "ratePerKm"),
                    passengerCategoryName = obj.getString("passengerCategoryName"),
                    discountPercent = parsePositiveOrZeroDecimal(obj.getString("discountPercent"), "discountPercent"),
                    passengerCount = obj.getInt("passengerCount"),
                    baseFarePerPassenger = parsePositiveOrZeroDecimal(obj.getString("baseFarePerPassenger"), "baseFarePerPassenger"),
                    discountAmountPerPassenger = parsePositiveOrZeroDecimal(obj.getString("discountAmountPerPassenger"), "discountAmountPerPassenger"),
                    finalFarePerPassenger = parsePositiveOrZeroDecimal(obj.getString("finalFarePerPassenger"), "finalFarePerPassenger"),
                    totalAmount = parsePositiveOrZeroDecimal(obj.getString("totalAmount"), "totalAmount"),
                    minimumFareApplied = obj.optBoolean("minimumFareApplied", false),
                    roundingMethodSnapshot = obj.optString("roundingMethodSnapshot", RoundingMethod.EXACT_CENTAVO.name),
                    companyNameSnapshot = obj.optString("companyNameSnapshot", "ByaheFare Transit Lines"),
                    footerSnapshot = obj.optString("footerSnapshot", ""),
                    discountSummarySnapshot = obj.optString("discountSummarySnapshot", ""),
                    isExpress = obj.optBoolean("isExpress", false),
                    tripId = safeTripId,
                    tripNameSnapshot = obj.optString("tripNameSnapshot", ""),
                    issuedAt = obj.getLong("issuedAt")
                )
            }

            val payload = BackupPayload(
                backupVersion = version,
                exportedAt = exportedAt,
                fareConfig = fareConfig,
                passengerCategories = categories,
                places = places,
                routes = routes,
                routeStops = routeStops,
                routeGroups = routeGroups,
                routeGroupAssignments = assignments,
                trips = trips,
                tickets = tickets
            )

            BackupPreview(
                exportedAt = exportedAt,
                placesCount = places.size,
                routesCount = routes.size,
                stopsCount = routeStops.size,
                groupsCount = routeGroups.size,
                categoriesCount = categories.size,
                tripsCount = trips.size,
                ticketsCount = tickets.size,
                payload = payload
            )
        }
    }

    private fun parsePositiveOrZeroDecimal(raw: String, field: String): BigDecimal {
        val value = runCatching { BigDecimal(raw) }.getOrElse {
            throw IllegalArgumentException("Invalid decimal in $field: $raw")
        }
        require(value >= BigDecimal.ZERO) { "$field cannot be negative." }
        return value
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
