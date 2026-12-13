package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TerminalEntity::class,
        PlaceEntity::class,
        RouteEntity::class,
        RouteStopEntity::class,
        RouteGroupEntity::class,
        RouteGroupAssignmentEntity::class,
        FareConfigEntity::class,
        PassengerCategoryEntity::class,
        TripEntity::class,
        TicketEntity::class
    ],
    version = 7,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun terminalDao(): TerminalDao
    abstract fun placeDao(): PlaceDao
    abstract fun routeDao(): RouteDao
    abstract fun routeStopDao(): RouteStopDao
    abstract fun routeGroupDao(): RouteGroupDao
    abstract fun fareConfigDao(): FareConfigDao
    abstract fun passengerCategoryDao(): PassengerCategoryDao
    abstract fun tripDao(): TripDao
    abstract fun ticketDao(): TicketDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE fare_configurations ADD COLUMN githubRepoUrl TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "UPDATE fare_configurations SET roundingMethod = 'NEAREST_PESO' WHERE roundingMethod = 'EXACT_CENTAVO'"
                )
                db.execSQL(
                    "ALTER TABLE passenger_categories ADD COLUMN discountType TEXT NOT NULL DEFAULT 'PERCENTAGE'"
                )
                db.execSQL(
                    "ALTER TABLE passenger_categories ADD COLUMN discountPerKm TEXT NOT NULL DEFAULT '0'"
                )
                db.execSQL(
                    "ALTER TABLE tickets ADD COLUMN discountSummarySnapshot TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE fare_configurations ADD COLUMN discountPerKm TEXT NOT NULL DEFAULT '0.30'"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS trips (
                        tripId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        tripName TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_trips_createdAt ON trips(createdAt)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tickets_new (
                        ticketId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ticketNumber TEXT NOT NULL,
                        routeId INTEGER,
                        routeNameSnapshot TEXT NOT NULL,
                        originPlaceId INTEGER,
                        originNameSnapshot TEXT NOT NULL,
                        originKmSnapshot TEXT NOT NULL,
                        destinationPlaceId INTEGER,
                        destinationNameSnapshot TEXT NOT NULL,
                        destinationKmSnapshot TEXT NOT NULL,
                        distanceKm TEXT NOT NULL,
                        ratePerKm TEXT NOT NULL,
                        passengerCategoryName TEXT NOT NULL,
                        discountPercent TEXT NOT NULL,
                        passengerCount INTEGER NOT NULL,
                        baseFarePerPassenger TEXT NOT NULL,
                        discountAmountPerPassenger TEXT NOT NULL,
                        finalFarePerPassenger TEXT NOT NULL,
                        totalAmount TEXT NOT NULL,
                        minimumFareApplied INTEGER NOT NULL,
                        roundingMethodSnapshot TEXT NOT NULL,
                        companyNameSnapshot TEXT NOT NULL,
                        footerSnapshot TEXT NOT NULL,
                        discountSummarySnapshot TEXT NOT NULL,
                        tripId INTEGER,
                        tripNameSnapshot TEXT NOT NULL,
                        issuedAt INTEGER NOT NULL,
                        FOREIGN KEY(routeId) REFERENCES routes(routeId) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(tripId) REFERENCES trips(tripId) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO tickets_new (
                        ticketId, ticketNumber, routeId, routeNameSnapshot,
                        originPlaceId, originNameSnapshot, originKmSnapshot,
                        destinationPlaceId, destinationNameSnapshot, destinationKmSnapshot,
                        distanceKm, ratePerKm, passengerCategoryName, discountPercent,
                        passengerCount, baseFarePerPassenger, discountAmountPerPassenger,
                        finalFarePerPassenger, totalAmount, minimumFareApplied,
                        roundingMethodSnapshot, companyNameSnapshot, footerSnapshot,
                        discountSummarySnapshot, tripId, tripNameSnapshot, issuedAt
                    )
                    SELECT
                        ticketId, ticketNumber, routeId, routeNameSnapshot,
                        originPlaceId, originNameSnapshot, originKmSnapshot,
                        destinationPlaceId, destinationNameSnapshot, destinationKmSnapshot,
                        distanceKm, ratePerKm, passengerCategoryName, discountPercent,
                        passengerCount, baseFarePerPassenger, discountAmountPerPassenger,
                        finalFarePerPassenger, totalAmount, minimumFareApplied,
                        roundingMethodSnapshot, companyNameSnapshot, footerSnapshot,
                        discountSummarySnapshot, NULL, '', issuedAt
                    FROM tickets
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE tickets")
                db.execSQL("ALTER TABLE tickets_new RENAME TO tickets")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_tickets_ticketNumber ON tickets(ticketNumber)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tickets_routeId ON tickets(routeId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tickets_tripId ON tickets(tripId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tickets_issuedAt ON tickets(issuedAt)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE fare_configurations ADD COLUMN minimumKm TEXT NOT NULL DEFAULT '21.00'"
                )
                db.execSQL(
                    """
                    UPDATE fare_configurations
                    SET defaultPesoPerKm = '2.78',
                        discountPerKm = '0.56',
                        minimumFare = '60.00',
                        minimumKm = '21.00'
                    WHERE defaultPesoPerKm = '1.50' AND minimumFare = '15.00'
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE places ADD COLUMN expressRegisteredKm TEXT")
                db.execSQL("ALTER TABLE tickets ADD COLUMN isExpress INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS terminals (
                        terminalId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        terminalName TEXT NOT NULL,
                        registeredKm TEXT NOT NULL,
                        expressRegisteredKm TEXT,
                        description TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_terminals_terminalName ON terminals(terminalName)")

                db.execSQL("ALTER TABLE routes ADD COLUMN startTerminalId INTEGER")
                db.execSQL("ALTER TABLE routes ADD COLUMN endTerminalId INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_routes_startTerminalId ON routes(startTerminalId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_routes_endTerminalId ON routes(endTerminalId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS route_stops_new (
                        stopId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        routeId INTEGER NOT NULL,
                        placeId INTEGER,
                        terminalId INTEGER,
                        stopSequence INTEGER NOT NULL,
                        routeKmPosition TEXT NOT NULL,
                        FOREIGN KEY(routeId) REFERENCES routes(routeId) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(placeId) REFERENCES places(placeId) ON UPDATE NO ACTION ON DELETE RESTRICT,
                        FOREIGN KEY(terminalId) REFERENCES terminals(terminalId) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO route_stops_new (stopId, routeId, placeId, terminalId, stopSequence, routeKmPosition)
                    SELECT stopId, routeId, placeId, NULL, stopSequence, routeKmPosition FROM route_stops
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE route_stops")
                db.execSQL("ALTER TABLE route_stops_new RENAME TO route_stops")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_route_stops_routeId ON route_stops(routeId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_route_stops_placeId ON route_stops(placeId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_route_stops_terminalId ON route_stops(terminalId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_route_stops_routeId_stopSequence ON route_stops(routeId, stopSequence)")

                db.execSQL(
                    "ALTER TABLE trips ADD COLUMN routeId INTEGER REFERENCES routes(routeId) ON UPDATE NO ACTION ON DELETE SET NULL"
                )
                db.execSQL("ALTER TABLE trips ADD COLUMN routeNameSnapshot TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE trips ADD COLUMN startTerminalNameSnapshot TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE trips ADD COLUMN endTerminalNameSnapshot TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_trips_routeId ON trips(routeId)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "byahefare_offline.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
