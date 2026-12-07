package com.ecosnap.app

import android.content.Context
import com.ecosnap.app.data.local.SeedFacilitiesProvider
import com.ecosnap.app.data.local.dao.FacilityDao
import com.ecosnap.app.data.repository.FacilityRepository
import com.ecosnap.app.domain.model.FacilityType
import com.ecosnap.app.domain.model.WasteCategory
import com.ecosnap.app.firebase.FirestoreRemoteDataSource
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class FacilityAndMapsLogicTest {

    @Test
    fun `searchNearby returns Bengaluru centers sorted nearest first and supports type filtering`() = runTest {
        val context = mockk<Context>(relaxed = true)
        val seedProvider = SeedFacilitiesProvider(context)
        val entities = seedProvider.getBuiltinFacilityEntities()

        val dao = mockk<FacilityDao>(relaxed = true)
        coEvery { dao.count() } returns entities.size
        coEvery { dao.getActive() } returns entities

        val remote = mockk<FirestoreRemoteDataSource>()
        coEvery { remote.listFacilities() } returns emptyList()

        val repo = FacilityRepository(dao, seedProvider, remote)

        // Brookfield coordinates
        val nearby = repo.searchNearby(12.9700, 77.7100, 50_000.0)
        assertTrue(nearby.isNotEmpty())
        assertEquals("Brookfield E-Waste & Clean Tech Hub", nearby.first().name)
        assertTrue((nearby.first().distanceMeters ?: 99999.0) < 2000.0)

        val ewasteOnly = repo.searchNearby(12.9700, 77.7100, 50_000.0, FacilityType.EWASTE_FACILITY)
        assertTrue(ewasteOnly.isNotEmpty())
        assertTrue(ewasteOnly.all { it.type == FacilityType.EWASTE_FACILITY })

        val recommended = repo.getRecommendedDropOffs(WasteCategory.E_WASTE, 12.9700, 77.7100)
        assertTrue(recommended.isNotEmpty())
        assertTrue(recommended.first().distanceKm < 5.0)
    }
}
