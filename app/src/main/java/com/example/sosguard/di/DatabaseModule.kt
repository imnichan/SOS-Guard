package com.example.sosguard.di

import android.content.Context
import androidx.room.Room
import com.example.sosguard.data.local.room.AppDatabase
import com.example.sosguard.data.local.room.EmergencyDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "sos_guard_db"
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    @Singleton
    fun provideEmergencyDao(database: AppDatabase): EmergencyDao {
        return database.emergencyDao()
    }
}
