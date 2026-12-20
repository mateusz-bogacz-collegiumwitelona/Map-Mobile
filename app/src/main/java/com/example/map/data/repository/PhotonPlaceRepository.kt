package com.example.map.data.repository

import com.example.map.data.remote.dto.request.trip.ResolvePlaceRequestDto
import com.example.map.data.remote.dto.response.trip.PhotonPropertiesDto
import com.example.map.data.remote.dto.response.trip.PlaceSearchResponse
import com.example.map.data.remote.mapper.PhotonMapper
import com.example.map.data.remote.service.PhotonApi
import com.example.map.data.remote.service.PlaceApi
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.PlaceResolutionResult
import com.example.map.domain.model.trip.PlaceSearchError
import com.example.map.domain.model.trip.PlaceSearchResult
import com.example.map.domain.model.trip.TownNameResult
import com.example.map.domain.repository.PlaceSearchRepository
import com.example.map.domain.validation.PlaceValidation
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.io.InterruptedIOException
import javax.inject.Inject

class PhotonPlaceRepository
    @Inject
    constructor(
        private val photonApi: PhotonApi,
        private val placeApi: PlaceApi,
    ) : PlaceSearchRepository {
        override suspend fun search(query: String): PlaceSearchResult =
            try {
                val response = photonApi.search(query)

                when {
                    response.code() == HTTP_TOO_MANY_REQUESTS ->
                        PlaceSearchResult.Failure(PlaceSearchError.RATE_LIMITED)

                    !response.isSuccessful ->
                        PlaceSearchResult.Failure(PlaceSearchError.UNKNOWN)

                    else -> {
                        val places = PhotonMapper.toPlaceOptions(response.body())

                        if (places.isEmpty()) {
                            PlaceSearchResult.Empty
                        } else {
                            PlaceSearchResult.Success(places)
                        }
                    }
                }
            } catch (exception: Exception) {
                PlaceSearchResult.Failure(exception.toPlaceSearchErrorOrRethrow())
            }

        override suspend fun resolve(place: PlaceOption): PlaceResolutionResult =
            try {
                val response = placeApi.resolvePlace(place.toRequest())
                val body = response.body()

                when {
                    response.code() == HTTP_TOO_MANY_REQUESTS ->
                        PlaceResolutionResult.Failure(PlaceSearchError.RATE_LIMITED)

                    !response.isSuccessful || body?.isSuccess != true || body.data == null ->
                        PlaceResolutionResult.Failure(PlaceSearchError.UNKNOWN)

                    else -> {
                        val resolved = body.data.toDomain()
                        if (resolved == null) {
                            PlaceResolutionResult.Failure(PlaceSearchError.UNKNOWN)
                        } else {
                            PlaceResolutionResult.Success(resolved)
                        }
                    }
                }
            } catch (exception: Exception) {
                PlaceResolutionResult.Failure(exception.toPlaceSearchErrorOrRethrow())
            }

        override suspend fun findTownName(point: GeoPoint): TownNameResult =
            try {
                val response = photonApi.reverse(point.latitude, point.longitude)

                if (response.isSuccessful) {
                    response
                        .body()
                        ?.features
                        ?.firstNotNullOfOrNull { it.properties?.townName() }
                        ?.let { TownNameResult.Success(it) }
                        ?: TownNameResult.Empty
                } else {
                    TownNameResult.Failure
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                TownNameResult.Failure
            }

        private fun Exception.toPlaceSearchErrorOrRethrow(): PlaceSearchError =
            when (this) {
                is CancellationException -> throw this
                is InterruptedIOException -> PlaceSearchError.TIMEOUT
                is IOException -> PlaceSearchError.NETWORK
                else -> PlaceSearchError.UNKNOWN
            }

        private fun PhotonPropertiesDto.townName(): String? =
            (city ?: name.takeIf { type == PHOTON_TOWN_TYPE })
                ?.trim()
                ?.takeIf { it.isNotEmpty() }

        private fun PlaceOption.toRequest() =
            ResolvePlaceRequestDto(
                osmId = id,
                name = name,
                latitude = latitude,
                longitude = longitude,
                countryCode = countryCode,
            )

        private fun PlaceSearchResponse.toDomain(): PlaceOption? {
            val displayName = name.trim().takeIf { it.isNotEmpty() } ?: return null
            val normalizedCountryCode =
                PlaceValidation.normalizeCountryCode(countryCode) ?: return null

            if (
                !PlaceValidation.isValidLatitude(latitude) ||
                !PlaceValidation.isValidLongitude(longitude)
            ) {
                return null
            }

            return PlaceOption(
                id = id,
                name = displayName,
                countryName = countryName.trim(),
                countryCode = normalizedCountryCode,
                latitude = latitude,
                longitude = longitude,
            )
        }

        private companion object {
            const val HTTP_TOO_MANY_REQUESTS = 429
            const val PHOTON_TOWN_TYPE = "city"
        }
    }
