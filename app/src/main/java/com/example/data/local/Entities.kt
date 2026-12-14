package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.domain.DiscountType
import com.example.domain.RoundingMethod
import java.math.BigDecimal

@Entity(
    tableName = "terminals",
    indices = [Index(value = ["terminalName"], unique = true)]
)
data class TerminalEntity(
    @PrimaryKey(autoGenerate = true) val terminalId: Long = 0L,
    val terminalName: String,
    val registeredKm: BigDecimal,
    val expressRegisteredKm: BigDecimal? = null,
    val description: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "places",
    indices = [Index(value = ["placeName"], unique = true)]
)
data class PlaceEntity(
    @PrimaryKey(autoGenerate = true) val placeId: Long = 0L,
    val placeName: String,
    val municipalityCity: String,
    val province: String,
    val registeredKm: BigDecimal,
    val expressRegisteredKm: BigDecimal? = null,
    val description: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "routes",
    indices = [
        Index(value = ["routeName"]),
        Index(value = ["startTerminalId"]),
        Index(value = ["endTerminalId"])
    ]
)
data class RouteEntity(
    @PrimaryKey(autoGenerate = true) val routeId: Long = 0L,
    val routeCode: String,
    val routeName: String,
    val startTerminalId: Long? = null,
    val endTerminalId: Long? = null,
    val originName: String,
    val destinationName: String,
    val totalDistanceKm: BigDecimal,
    val pesoPerKmRate: BigDecimal? = null, // null = inherits centralized default rate
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "route_stops",
    foreignKeys = [
        ForeignKey(
            entity = RouteEntity::class,
            parentColumns = ["routeId"],
            childColumns = ["routeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PlaceEntity::class,
            parentColumns = ["placeId"],
            childColumns = ["placeId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = TerminalEntity::class,
            parentColumns = ["terminalId"],
            childColumns = ["terminalId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["routeId"]),
        Index(value = ["placeId"]),
        Index(value = ["terminalId"]),
        Index(value = ["routeId", "stopSequence"], unique = true)
    ]
)
data class RouteStopEntity(
    @PrimaryKey(autoGenerate = true) val stopId: Long = 0L,
    val routeId: Long,
    val placeId: Long? = null,
    val terminalId: Long? = null,
    val stopSequence: Int,
    val routeKmPosition: BigDecimal
)

@Entity(
    tableName = "route_groups",
    indices = [Index(value = ["groupName"], unique = true)]
)
data class RouteGroupEntity(
    @PrimaryKey(autoGenerate = true) val groupId: Long = 0L,
    val groupName: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "route_group_assignments",
    primaryKeys = ["groupId", "routeId"],
    foreignKeys = [
        ForeignKey(
            entity = RouteGroupEntity::class,
            parentColumns = ["groupId"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RouteEntity::class,
            parentColumns = ["routeId"],
            childColumns = ["routeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["routeId"])
    ]
)
data class RouteGroupAssignmentEntity(
    val groupId: Long,
    val routeId: Long
)

@Entity(tableName = "fare_configurations")
data class FareConfigEntity(
    @PrimaryKey val configId: Int = 1,
    val defaultPesoPerKm: BigDecimal = BigDecimal("2.78"),
    val discountPerKm: BigDecimal = BigDecimal("0.56"),
    val minimumFare: BigDecimal = BigDecimal("60.00"),
    val minimumKm: BigDecimal = BigDecimal("21.00"),
    val roundingMethod: RoundingMethod = RoundingMethod.NEAREST_PESO,
    val currencyCode: String = "PHP",
    val currencySymbol: String = "₱",
    val companyName: String = "ByaheFare Transit Lines",
    val ticketPrefix: String = "BF",
    val ticketFooterMessage: String = "Please keep this ticket for inspection. Safe travels!",
    val showBreakdownOnTicket: Boolean = true,
    val githubRepoUrl: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "passenger_categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class PassengerCategoryEntity(
    @PrimaryKey(autoGenerate = true) val categoryId: Long = 0L,
    val name: String,
    val discountPercent: BigDecimal,
    val discountType: DiscountType = DiscountType.PERCENTAGE,
    val discountPerKm: BigDecimal = BigDecimal.ZERO,
    val isActive: Boolean = true,
    val isDefault: Boolean = false
)

@Entity(
    tableName = "trips",
    foreignKeys = [
        ForeignKey(
            entity = RouteEntity::class,
            parentColumns = ["routeId"],
            childColumns = ["routeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["routeId"])
    ]
)
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val tripId: Long = 0L,
    val tripName: String,
    val routeId: Long? = null,
    val routeNameSnapshot: String = "",
    val startTerminalNameSnapshot: String = "",
    val endTerminalNameSnapshot: String = "",
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tickets",
    foreignKeys = [
        ForeignKey(
            entity = RouteEntity::class,
            parentColumns = ["routeId"],
            childColumns = ["routeId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["tripId"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["ticketNumber"], unique = true),
        Index(value = ["routeId"]),
        Index(value = ["tripId"]),
        Index(value = ["issuedAt"])
    ]
)
data class TicketEntity(
    @PrimaryKey(autoGenerate = true) val ticketId: Long = 0L,
    val ticketNumber: String,
    val routeId: Long?,
    val routeNameSnapshot: String,
    val originPlaceId: Long?,
    val originNameSnapshot: String,
    val originKmSnapshot: BigDecimal,
    val destinationPlaceId: Long?,
    val destinationNameSnapshot: String,
    val destinationKmSnapshot: BigDecimal,
    val distanceKm: BigDecimal,
    val ratePerKm: BigDecimal,
    val passengerCategoryName: String,
    val discountPercent: BigDecimal,
    val passengerCount: Int,
    val baseFarePerPassenger: BigDecimal,
    val discountAmountPerPassenger: BigDecimal,
    val finalFarePerPassenger: BigDecimal,
    val totalAmount: BigDecimal,
    val minimumFareApplied: Boolean,
    val roundingMethodSnapshot: String,
    val companyNameSnapshot: String,
    val footerSnapshot: String,
    val discountSummarySnapshot: String = "",
    val isExpress: Boolean = false,
    val tripId: Long? = null,
    val tripNameSnapshot: String = "",
    val issuedAt: Long = System.currentTimeMillis()
)

data class TripWithTickets(
    @Embedded val trip: TripEntity,
    @Relation(
        parentColumn = "tripId",
        entityColumn = "tripId"
    )
    val tickets: List<TicketEntity>
) {
    val sortedTickets: List<TicketEntity>
        get() = tickets.sortedByDescending { it.issuedAt }
    val ticketCount: Int
        get() = tickets.size
    val totalPassengers: Int
        get() = tickets.sumOf { it.passengerCount }
    val totalGross: BigDecimal
        get() = tickets.fold(BigDecimal.ZERO) { acc, t -> acc.add(t.totalAmount) }
}

data class RouteStopWithPlace(
    @Embedded val stop: RouteStopEntity,
    @Relation(
        parentColumn = "placeId",
        entityColumn = "placeId"
    )
    val place: PlaceEntity?,
    @Relation(
        parentColumn = "terminalId",
        entityColumn = "terminalId"
    )
    val terminal: TerminalEntity? = null
) {
    val isTerminal: Boolean
        get() = terminal != null

    val stopName: String
        get() = terminal?.terminalName ?: place?.placeName ?: "Unknown Stop"

    val stopSubtitle: String
        get() = if (terminal != null) {
            "Terminal"
        } else {
            listOfNotNull(place?.municipalityCity, place?.province)
                .filter { it.isNotBlank() }
                .joinToString(", ")
        }

    val effectivePlaceOrTerminalRefId: Long
        get() = place?.placeId ?: terminal?.terminalId ?: stop.stopId

    val expressRegisteredKm: BigDecimal?
        get() = terminal?.expressRegisteredKm ?: place?.expressRegisteredKm
}

data class RouteWithStops(
    @Embedded val route: RouteEntity,
    @Relation(
        entity = RouteStopEntity::class,
        parentColumn = "routeId",
        entityColumn = "routeId"
    )
    val stops: List<RouteStopWithPlace>,
    @Relation(
        parentColumn = "routeId",
        entityColumn = "groupId",
        associateBy = Junction(RouteGroupAssignmentEntity::class)
    )
    val groups: List<RouteGroupEntity>,
    @Relation(
        parentColumn = "startTerminalId",
        entityColumn = "terminalId"
    )
    val startTerminal: TerminalEntity? = null,
    @Relation(
        parentColumn = "endTerminalId",
        entityColumn = "terminalId"
    )
    val endTerminal: TerminalEntity? = null
) {
    val orderedStops: List<RouteStopWithPlace>
        get() = stops.sortedBy { it.stop.stopSequence }

    val placeOnlyStops: List<RouteStopWithPlace>
        get() = orderedStops.filter { !it.isTerminal }

    val isDescendingOrder: Boolean
        get() {
            if (startTerminal != null && endTerminal != null &&
                startTerminal.registeredKm != endTerminal.registeredKm
            ) {
                return startTerminal.registeredKm > endTerminal.registeredKm
            }
            val firstKm = placeOnlyStops.firstOrNull()?.stop?.routeKmPosition
                ?: orderedStops.firstOrNull()?.stop?.routeKmPosition
            val lastKm = placeOnlyStops.lastOrNull()?.stop?.routeKmPosition
                ?: orderedStops.lastOrNull()?.stop?.routeKmPosition
            return if (firstKm != null && lastKm != null) firstKm > lastKm else false
        }
}

data class RouteGroupWithRoutes(
    @Embedded val group: RouteGroupEntity,
    @Relation(
        parentColumn = "groupId",
        entityColumn = "routeId",
        associateBy = Junction(RouteGroupAssignmentEntity::class)
    )
    val routes: List<RouteEntity>
)
