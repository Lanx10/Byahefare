package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TerminalDao {
    @Query("SELECT * FROM terminals ORDER BY terminalName ASC")
    fun observeAllTerminals(): Flow<List<TerminalEntity>>

    @Query("SELECT * FROM terminals WHERE isActive = 1 ORDER BY terminalName ASC")
    fun observeActiveTerminals(): Flow<List<TerminalEntity>>

    @Query("SELECT * FROM terminals ORDER BY terminalId ASC")
    suspend fun getAllTerminalsSync(): List<TerminalEntity>

    @Query("SELECT * FROM terminals WHERE terminalId = :id LIMIT 1")
    suspend fun getTerminalById(id: Long): TerminalEntity?

    @Query("SELECT * FROM terminals WHERE LOWER(TRIM(terminalName)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): TerminalEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTerminal(terminal: TerminalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(terminals: List<TerminalEntity>)

    @Update
    suspend fun updateTerminal(terminal: TerminalEntity)

    @Query("DELETE FROM terminals WHERE terminalId = :terminalId")
    suspend fun deleteTerminalById(terminalId: Long)

    @Query("DELETE FROM terminals")
    suspend fun deleteAll()
}

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places ORDER BY placeName ASC")
    fun observeAllPlaces(): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecentPlaces(limit: Int = 5): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places WHERE isActive = 1 ORDER BY placeName ASC")
    fun observeActivePlaces(): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places ORDER BY placeId ASC")
    suspend fun getAllPlacesSync(): List<PlaceEntity>

    @Query("SELECT * FROM places WHERE placeId = :id LIMIT 1")
    suspend fun getPlaceById(id: Long): PlaceEntity?

    @Query("SELECT * FROM places WHERE LOWER(TRIM(placeName)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): PlaceEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlace(place: PlaceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(places: List<PlaceEntity>)

    @Update
    suspend fun updatePlace(place: PlaceEntity)

    @Query("DELETE FROM places WHERE placeId = :placeId")
    suspend fun deletePlaceById(placeId: Long)

    @Query("DELETE FROM places")
    suspend fun deleteAll()
}

@Dao
interface RouteDao {
    @Transaction
    @Query("SELECT * FROM routes ORDER BY routeName ASC")
    fun observeAllRoutesWithStops(): Flow<List<RouteWithStops>>

    @Transaction
    @Query("SELECT * FROM routes ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecentRoutesWithStops(limit: Int = 5): Flow<List<RouteWithStops>>

    @Transaction
    @Query("SELECT * FROM routes WHERE isActive = 1 ORDER BY routeName ASC")
    fun observeActiveRoutesWithStops(): Flow<List<RouteWithStops>>

    @Transaction
    @Query("SELECT * FROM routes WHERE routeId = :routeId LIMIT 1")
    fun observeRouteWithStops(routeId: Long): Flow<RouteWithStops?>

    @Query("SELECT * FROM routes ORDER BY routeId ASC")
    suspend fun getAllRoutesSync(): List<RouteEntity>

    @Query("SELECT * FROM routes WHERE routeId = :routeId LIMIT 1")
    suspend fun getRouteById(routeId: Long): RouteEntity?

    @Query("SELECT * FROM routes WHERE LOWER(TRIM(routeName)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): RouteEntity?

    @Query("SELECT routeName FROM routes WHERE startTerminalId = :terminalId OR endTerminalId = :terminalId")
    suspend fun getRouteNamesUsingTerminal(terminalId: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRoute(route: RouteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(routes: List<RouteEntity>)

    @Update
    suspend fun updateRoute(route: RouteEntity)

    @Query("DELETE FROM routes WHERE routeId = :routeId")
    suspend fun deleteRouteById(routeId: Long)

    @Query("DELETE FROM routes")
    suspend fun deleteAll()
}

@Dao
interface RouteStopDao {
    @Query("SELECT * FROM route_stops ORDER BY routeId ASC, stopSequence ASC")
    suspend fun getAllStopsSync(): List<RouteStopEntity>

    @Query("SELECT * FROM route_stops WHERE routeId = :routeId ORDER BY stopSequence ASC")
    suspend fun getStopsForRouteSync(routeId: Long): List<RouteStopEntity>

    @Query("SELECT COUNT(DISTINCT routeId) FROM route_stops WHERE placeId = :placeId")
    suspend fun countRoutesUsingPlace(placeId: Long): Int

    @Query("SELECT r.routeName FROM routes r INNER JOIN route_stops s ON r.routeId = s.routeId WHERE s.placeId = :placeId")
    suspend fun getRouteNamesUsingPlace(placeId: Long): List<String>

    @Query("SELECT r.routeName FROM routes r INNER JOIN route_stops s ON r.routeId = s.routeId WHERE s.terminalId = :terminalId")
    suspend fun getRouteNamesUsingTerminal(terminalId: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStops(stops: List<RouteStopEntity>)

    @Query("DELETE FROM route_stops WHERE routeId = :routeId")
    suspend fun deleteStopsForRoute(routeId: Long)

    @Query("DELETE FROM route_stops")
    suspend fun deleteAll()
}

@Dao
interface RouteGroupDao {
    @Transaction
    @Query("SELECT * FROM route_groups ORDER BY groupName ASC")
    fun observeAllGroupsWithRoutes(): Flow<List<RouteGroupWithRoutes>>

    @Query("SELECT * FROM route_groups ORDER BY groupId ASC")
    suspend fun getAllGroupsSync(): List<RouteGroupEntity>

    @Query("SELECT * FROM route_group_assignments ORDER BY groupId ASC, routeId ASC")
    suspend fun getAllAssignmentsSync(): List<RouteGroupAssignmentEntity>

    @Query("SELECT * FROM route_groups WHERE LOWER(TRIM(groupName)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): RouteGroupEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGroup(group: RouteGroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllGroups(groups: List<RouteGroupEntity>)

    @Update
    suspend fun updateGroup(group: RouteGroupEntity)

    @Query("DELETE FROM route_groups WHERE groupId = :groupId")
    suspend fun deleteGroupById(groupId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAssignments(assignments: List<RouteGroupAssignmentEntity>)

    @Query("DELETE FROM route_group_assignments WHERE groupId = :groupId")
    suspend fun clearAssignmentsForGroup(groupId: Long)

    @Query("DELETE FROM route_group_assignments WHERE groupId = :groupId AND routeId = :routeId")
    suspend fun removeRouteFromGroup(groupId: Long, routeId: Long)

    @Query("DELETE FROM route_group_assignments")
    suspend fun deleteAllAssignments()

    @Query("DELETE FROM route_groups")
    suspend fun deleteAllGroups()
}

@Dao
interface FareConfigDao {
    @Query("SELECT * FROM fare_configurations WHERE configId = 1 LIMIT 1")
    fun observeConfig(): Flow<FareConfigEntity?>

    @Query("SELECT * FROM fare_configurations WHERE configId = 1 LIMIT 1")
    suspend fun getConfigSync(): FareConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: FareConfigEntity)

    @Query("DELETE FROM fare_configurations")
    suspend fun deleteAll()
}

@Dao
interface PassengerCategoryDao {
    @Query("SELECT * FROM passenger_categories ORDER BY categoryId ASC")
    fun observeAllCategories(): Flow<List<PassengerCategoryEntity>>

    @Query("SELECT * FROM passenger_categories WHERE isActive = 1 ORDER BY categoryId ASC")
    fun observeActiveCategories(): Flow<List<PassengerCategoryEntity>>

    @Query("SELECT * FROM passenger_categories ORDER BY categoryId ASC")
    suspend fun getAllCategoriesSync(): List<PassengerCategoryEntity>

    @Query("SELECT * FROM passenger_categories WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): PassengerCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: PassengerCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<PassengerCategoryEntity>)

    @Update
    suspend fun updateCategory(category: PassengerCategoryEntity)

    @Query("DELETE FROM passenger_categories WHERE categoryId = :categoryId")
    suspend fun deleteCategoryById(categoryId: Long)

    @Query("DELETE FROM passenger_categories")
    suspend fun deleteAll()
}

@Dao
interface TripDao {
    @Transaction
    @Query("SELECT * FROM trips ORDER BY createdAt DESC, tripId DESC")
    fun observeAllTripsWithTickets(): Flow<List<TripWithTickets>>

    @Query("SELECT * FROM trips ORDER BY createdAt DESC, tripId DESC")
    fun observeAllTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips ORDER BY tripId ASC")
    suspend fun getAllTripsSync(): List<TripEntity>

    @Query("SELECT * FROM trips WHERE tripId = :tripId LIMIT 1")
    suspend fun getTripById(tripId: Long): TripEntity?

    @Query("SELECT * FROM trips ORDER BY createdAt DESC, tripId DESC LIMIT 1")
    suspend fun getLatestTripSync(): TripEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTrip(trip: TripEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(trips: List<TripEntity>)

    @Update
    suspend fun updateTrip(trip: TripEntity)

    @Query("DELETE FROM trips WHERE tripId = :tripId")
    suspend fun deleteTripById(tripId: Long)

    @Query("DELETE FROM trips")
    suspend fun deleteAll()
}

@Dao
interface TicketDao {
    @Query("SELECT * FROM tickets ORDER BY issuedAt DESC")
    fun observeAllTickets(): Flow<List<TicketEntity>>

    @Query("SELECT * FROM tickets ORDER BY issuedAt DESC LIMIT :limit")
    fun observeRecentTickets(limit: Int = 5): Flow<List<TicketEntity>>

    @Query("SELECT * FROM tickets ORDER BY ticketId ASC")
    suspend fun getAllTicketsSync(): List<TicketEntity>

    @Query("SELECT COUNT(*) FROM tickets WHERE ticketNumber LIKE :prefixPattern")
    suspend fun countTicketsWithPrefix(prefixPattern: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTicket(ticket: TicketEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tickets: List<TicketEntity>)

    @Query("DELETE FROM tickets WHERE ticketId = :ticketId")
    suspend fun deleteTicketById(ticketId: Long)

    @Query("DELETE FROM tickets WHERE tripId = :tripId")
    suspend fun deleteTicketsForTrip(tripId: Long)

    @Query("DELETE FROM tickets")
    suspend fun deleteAll()
}
