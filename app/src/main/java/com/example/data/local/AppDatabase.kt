package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BookingEntity::class,
        BookingWorkEntity::class,
        BookingPartEntity::class,
        ClientEntity::class,
        MasterEntity::class,
        PartEntity::class,
        WorkCatalogEntity::class,
        ServiceBlockEntity::class,
        PaymentEntity::class,
        FeedbackEntity::class,
        AuditEventEntity::class,
        NotificationEntity::class,
        StaffUserEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookingDao(): BookingDao
    abstract fun clientDao(): ClientDao
    abstract fun masterDao(): MasterDao
    abstract fun catalogDao(): CatalogDao
    abstract fun operationsDao(): OperationsDao
    abstract fun staffDao(): StaffDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "service_moto.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
