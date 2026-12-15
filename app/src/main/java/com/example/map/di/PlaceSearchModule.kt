package com.example.map.di

import com.example.map.data.repository.PhotonPlaceRepository
import com.example.map.domain.repository.PlaceSearchRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PlaceSearchModule {

    @Binds
    @Singleton
    abstract fun bindPlaceSearchRepository(
        repository: PhotonPlaceRepository
    ): PlaceSearchRepository
}
