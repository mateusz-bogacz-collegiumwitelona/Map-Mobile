package com.example.map.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.map.data.local.AssetCountryShapesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AssetCountryShapesRepositoryTest {
    private val repository =
        AssetCountryShapesRepository(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test
    fun returnsTheShapesOfTheRequestedCountriesFromTheBundledFile() =
        runBlocking {
            val shapes = repository.getCountryShapes(listOf("PL", "DE"))

            assertEquals(listOf("PL", "DE"), shapes.map { it.isoCode })
            assertTrue(shapes.all { it.polygons.isNotEmpty() })
        }

    @Test
    fun ignoresUnknownAndRepeatedCodes() =
        runBlocking {
            val shapes = repository.getCountryShapes(listOf("PL", "XX", "PL"))

            assertEquals(listOf("PL"), shapes.map { it.isoCode })
        }

    @Test
    fun returnsNothingWhenNoCountryIsRequested() =
        runBlocking {
            assertEquals(emptyList<String>(), repository.getCountryShapes(emptyList()).map { it.isoCode })
        }
}
