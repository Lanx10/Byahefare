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
        PlaceEntity::class,
        RouteEntity::class,
        RouteStopEntity::class,
        RouteGroupEntity::class,
        RouteGroupAssignmentEntity::class,
        FareConfigEntity::class,
        PassengerCategoryEntity::class,
        TicketEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun placeDao(): PlaceDao
    abstract fun routeDao(): RouteDao
    abstract fun routeStopDao(): RouteStopDao
    abstract fun routeGroupDao(): RouteGroupDao
    abstract fun fareConfigDao(): FareConfigDao
    abstract fun passengerCategoryDao(): PassengerCategoryDao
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

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "byahefare_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
