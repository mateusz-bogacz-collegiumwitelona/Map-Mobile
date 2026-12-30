package com.example.map.di

import com.example.map.BuildConfig
import com.example.map.data.remote.AuthInterceptor
import com.example.map.data.remote.service.AnalyticsApiService
import com.example.map.data.remote.service.AuthApiService
import com.example.map.data.remote.service.BanApiService
import com.example.map.data.remote.service.PhotonApi
import com.example.map.data.remote.service.PlaceApi
import com.example.map.data.remote.service.TravelMapApiService
import com.example.map.data.remote.service.TripApiService
import com.example.map.data.remote.service.UserApiService
import com.example.map.data.remote.service.UserDiscoveryApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideJson(): Json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    @Provides
    @Singleton
    fun provideOkHttpClient(authInterceptor: AuthInterceptor): OkHttpClient {
        val builder =
            OkHttpClient
                .Builder()
                .addInterceptor(authInterceptor)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .callTimeout(45, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)

        if (BuildConfig.DEBUG) {
            val loggingInterceptor =
                HttpLoggingInterceptor().apply {
                    redactHeader("Authorization")
                    level = HttpLoggingInterceptor.Level.BASIC
                }

            builder.addInterceptor(loggingInterceptor)
        }

        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        json: Json,
        okHttpClient: OkHttpClient,
    ): Retrofit {
        val contentType = "application/json; charset=utf-8".toMediaType()

        return Retrofit
            .Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    @Provides
    @Singleton
    fun provideAuthApiService(retrofit: Retrofit): AuthApiService = retrofit.create(AuthApiService::class.java)

    @Provides
    @Singleton
    fun provideUserApiService(retrofit: Retrofit): UserApiService = retrofit.create(UserApiService::class.java)

    @Provides
    @Singleton
    fun provideTripApi(retrofit: Retrofit): TripApiService = retrofit.create(TripApiService::class.java)

    @Provides
    @Singleton
    fun provideAnalyticsApiService(retrofit: Retrofit): AnalyticsApiService = retrofit.create(AnalyticsApiService::class.java)

    @Provides
    @Singleton
    fun provideTravelMapApiService(retrofit: Retrofit): TravelMapApiService = retrofit.create(TravelMapApiService::class.java)

    @Provides
    @Singleton
    fun provideUserDiscoveryApiService(retrofit: Retrofit): UserDiscoveryApiService = retrofit.create(UserDiscoveryApiService::class.java)

    @Provides
    @Singleton
    fun providePlaceApi(retrofit: Retrofit): PlaceApi = retrofit.create(PlaceApi::class.java)

    @Provides
    @Singleton
    @PhotonClient
    fun providePhotonOkHttpClient(): OkHttpClient =
        OkHttpClient
            .Builder()
            .addInterceptor { chain ->
                chain.proceed(
                    chain
                        .request()
                        .newBuilder()
                        .header("User-Agent", PHOTON_USER_AGENT)
                        .header("Accept", "application/json")
                        .build(),
                )
            }.connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

    @Provides
    @Singleton
    @PhotonClient
    fun providePhotonRetrofit(
        json: Json,
        @PhotonClient okHttpClient: OkHttpClient,
    ): Retrofit {
        val contentType = "application/json; charset=utf-8".toMediaType()

        return Retrofit
            .Builder()
            .baseUrl(BuildConfig.PHOTON_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    @Provides
    @Singleton
    fun providePhotonApi(
        @PhotonClient retrofit: Retrofit,
    ): PhotonApi = retrofit.create(PhotonApi::class.java)

    @Provides
    @Singleton
    fun provideBanApiService(retrofit: Retrofit): BanApiService = retrofit.create(BanApiService::class.java)

    private const val PHOTON_USER_AGENT = "MapMobile/1.0 (Android)"
}
