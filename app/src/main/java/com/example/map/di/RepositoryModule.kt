package com.example.map.di

import com.example.map.data.repository.AccountRepositoryImpl
import com.example.map.data.repository.AuthRepositoryImpl
import com.example.map.data.repository.ProfileRepositoryImpl
import com.example.map.data.repository.TripRepositoryImpl
import com.example.map.data.repository.UserDiscoveryRepositoryImpl
import com.example.map.data.repository.UserReportRepositoryImpl
import com.example.map.domain.repository.AccountRepository
import com.example.map.domain.repository.AuthRepository
import com.example.map.domain.repository.ProfileRepository
import com.example.map.domain.repository.TripRepository
import com.example.map.domain.repository.UserDiscoveryRepository
import com.example.map.domain.repository.UserReportRepository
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
    abstract fun bindAuthRepository(implementation: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindAccountRepository(implementation: AccountRepositoryImpl): AccountRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(implementation: ProfileRepositoryImpl): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindTripRepository(implementation: TripRepositoryImpl): TripRepository

    @Binds
    @Singleton
    abstract fun bindUserDiscoveryRepository(implementation: UserDiscoveryRepositoryImpl): UserDiscoveryRepository

    @Binds
    @Singleton
    abstract fun bindUserReportRepository(implementation: UserReportRepositoryImpl): UserReportRepository
}
