package com.example.map.data.local

import android.content.Context
import android.util.Log
import com.example.map.domain.model.geo.CountryShape
import com.example.map.domain.repository.CountryShapesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.IOException
import javax.inject.Inject

class AssetCountryShapesRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : CountryShapesRepository {
        private val loadLock = Mutex()
        private var shapesByCode: Map<String, CountryShape>? = null

        override suspend fun getCountryShapes(isoCodes: Collection<String>): List<CountryShape> {
            if (isoCodes.isEmpty()) return emptyList()

            val shapes = loadShapes()
            return isoCodes.distinct().mapNotNull { shapes[it] }
        }

        private suspend fun loadShapes(): Map<String, CountryShape> =
            loadLock.withLock {
                shapesByCode ?: withContext(Dispatchers.IO) { readShapes() }
                    .also { shapes -> if (shapes.isNotEmpty()) shapesByCode = shapes }
            }

        private fun readShapes(): Map<String, CountryShape> =
            try {
                val geoJson =
                    context.assets
                        .open(COUNTRIES_ASSET)
                        .bufferedReader()
                        .use { it.readText() }
                parseCountryShapes(geoJson)
            } catch (exception: IOException) {
                Log.e(TAG, "Could not read the country shapes.", exception)
                emptyMap()
            } catch (exception: SerializationException) {
                Log.e(TAG, "Could not parse the country shapes.", exception)
                emptyMap()
            }

        private companion object {
            const val COUNTRIES_ASSET = "countries.geojson"
            const val TAG = "CountryShapes"
        }
    }
