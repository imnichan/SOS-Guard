package com.example.sosguard.di

import android.content.Context
import com.example.sosguard.data.hardware.FallDetectorSensor
import com.example.sosguard.data.hardware.FlashlightController
import com.example.sosguard.data.hardware.LocationDataSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object HardwareModule {

    @Provides
    @Singleton
    fun provideLocationDataSource(@ApplicationContext context: Context): LocationDataSource {
        return LocationDataSource(context)
    }

    @Provides
    @Singleton
    fun provideFallDetectorSensor(@ApplicationContext context: Context): FallDetectorSensor {
        return FallDetectorSensor(context)
    }

    @Provides
    @Singleton
    fun provideFlashlightController(@ApplicationContext context: Context): FlashlightController {
        return FlashlightController(context)
    }
}
