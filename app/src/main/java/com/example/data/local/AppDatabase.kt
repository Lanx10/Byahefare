package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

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
    version = 1,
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

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "byahefare_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
