package com.example.map.di

import com.example.map.domain.repository.AccountRepository
import com.example.map.domain.repository.AuthRepository
import com.example.map.domain.repository.PlaceSearchRepository
import com.example.map.domain.repository.ProfileRepository
import com.example.map.domain.repository.ProfileStorage
import com.example.map.domain.repository.PublicProfileRepository
import com.example.map.domain.repository.TokenStorage
import com.example.map.domain.repository.TripRepository
import com.example.map.domain.repository.UserDiscoveryRepository
import com.example.map.domain.session.AccountSession
import com.example.map.domain.session.AuthSession
import com.example.map.domain.session.PublicProfileSession
import com.example.map.domain.session.TripSession
import com.example.map.domain.session.UserDiscoverySession
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SessionModule {

    @Provides
    @Singleton
    fun provideAuthSession(
        tokenStorage: TokenStorage,
        authRepository: AuthRepository
    ): AuthSession = AuthSession(tokenStorage, authRepository)

    @Provides
    @Singleton
    fun provideAccountSession(
        accountRepository: AccountRepository,
        profileRepository: ProfileRepository,
        profileStorage: ProfileStorage
    ): AccountSession = AccountSession(
        accountRepository = accountRepository,
        profileRepository = profileRepository,
        profileStorage = profileStorage
    )

    @Provides
    @Singleton
    fun provideTripSession(
        repository: TripRepository,
        placeSearchRepository: PlaceSearchRepository
    ): TripSession = TripSession(repository, placeSearchRepository)

    @Provides
    @Singleton
    fun provideUserDiscoverySession(
        repository: UserDiscoveryRepository
    ): UserDiscoverySession = UserDiscoverySession(repository)

    @Provides
    @Singleton
    fun providePublicProfileSession(
        repository: PublicProfileRepository
    ): PublicProfileSession = PublicProfileSession(repository)
}
