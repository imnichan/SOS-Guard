package com.example.sosguard.data.local.room

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [EmergencyAlertEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun emergencyDao(): EmergencyDao
}
