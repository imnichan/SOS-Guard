package com.example.sosguard.di

import com.example.sosguard.data.repository.AuthRepositoryImpl
import com.example.sosguard.data.repository.EmergencyRepositoryImpl
import com.example.sosguard.data.repository.HardwareRepositoryImpl
import com.example.sosguard.domain.repository.AuthRepository
import com.example.sosguard.domain.repository.EmergencyRepository
import com.example.sosguard.domain.repository.HardwareRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindEmergencyRepository(
        impl: EmergencyRepositoryImpl
    ): EmergencyRepository

    @Binds
    @Singleton
    abstract fun bindHardwareRepository(
        impl: HardwareRepositoryImpl
    ): HardwareRepository
}
