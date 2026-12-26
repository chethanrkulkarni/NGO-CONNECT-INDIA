package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.OfflineDatabase
import com.example.data.local.VerifiedNgoDao
import com.example.data.local.toDomain
import com.example.data.local.toVerifiedEntity
import com.example.data.model.NgoOrganization
import com.example.data.seed.SampleNgoData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VerifiedNgoSchemaAndRepoTest {

    private lateinit var database: OfflineDatabase
    private lateinit var verifiedNgoDao: VerifiedNgoDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, OfflineDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        verifiedNgoDao = database.verifiedNgoDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `store and fetch verified NGOs in Room preserves lists and filters unverified`() = runTest {
        val sample = SampleNgoData.ngos.take(5)
        val pendingNgo = NgoOrganization(
            id = "ngo_pending_test",
            name = "Pending Review Trust",
            primaryCause = "Education",
            city = "Pune",
            state = "Maharashtra",
            approvalStatus = "pending",
            verifiedBadge = false
        )

        verifiedNgoDao.upsertVerifiedNgos((sample + pendingNgo).map { it.toVerifiedEntity() })

        val fetched = verifiedNgoDao.observeAllVerifiedNgos().first().map { it.toDomain() }
        assertEquals(5, fetched.size)
        assertFalse(fetched.any { it.id == "ngo_pending_test" })

        val firstSample = sample.first()
        val matched = fetched.first { it.id == firstSample.id }
        assertEquals(firstSample.name, matched.name)
        assertEquals(firstSample.causes, matched.causes)
        assertEquals(firstSample.monthlyNeeds, matched.monthlyNeeds)
        assertEquals(firstSample.registrationNumber, matched.registrationNumber)
    }

    @Test
    fun `Room queries filter verified NGOs by state, cause, and search query`() = runTest {
        val ngos = listOf(
            NgoOrganization(
                id = "ngo_ka_edu",
                name = "Vidya Deepa Bengaluru",
                primaryCause = "Education",
                causes = listOf("Education", "Children"),
                city = "Bengaluru",
                district = "Bengaluru Urban",
                state = "Karnataka",
                pincode = "560001",
                trustScore = 95L,
                approvalStatus = "approved",
                verifiedBadge = true
            ),
            NgoOrganization(
                id = "ngo_mh_health",
                name = "Arogya Seva Mumbai",
                primaryCause = "Health",
                causes = listOf("Health", "Women"),
                city = "Mumbai",
                district = "Mumbai Suburban",
                state = "Maharashtra",
                pincode = "400001",
                trustScore = 91L,
                approvalStatus = "approved",
                verifiedBadge = true
            )
        )
        verifiedNgoDao.replaceAllVerifiedNgos(ngos.map { it.toVerifiedEntity() })

        val karnatakaNgos = verifiedNgoDao.observeVerifiedNgosByState("Karnataka").first()
        assertEquals(1, karnatakaNgos.size)
        assertEquals("ngo_ka_edu", karnatakaNgos.first().id)

        val healthNgos = verifiedNgoDao.observeVerifiedNgosByCause("Health").first()
        assertEquals(1, healthNgos.size)
        assertEquals("ngo_mh_health", healthNgos.first().id)

        val searchResults = verifiedNgoDao.searchVerifiedNgos("560001").first()
        assertEquals(1, searchResults.size)
        assertTrue(searchResults.first().name.contains("Bengaluru"))
    }

    @Test
    fun `Firestore payload enforces all required schema keys and zero-trust flags`() {
        val sample = SampleNgoData.ngos.first()
        val requiredKeys = setOf(
            "ownerUserId", "name", "tagline", "description", "primaryCause",
            "city", "district", "state", "pincode", "registrationNumber",
            "yearStarted", "teamSize", "peopleHelped", "trustScore",
            "ratingAverage", "ratingCount", "approvalStatus", "verifiedBadge",
            "disasterRelief", "has12A", "has80G", "hasFcra", "bankVerified",
            "createdAt", "updatedAt"
        )

        val adminPayload = com.example.data.repository.VerifiedNgoRepository.buildFirestorePayload(
            ngo = sample,
            ownerUid = "admin_uid_1",
            asVerifiedApproved = true
        )
        assertTrue(adminPayload.keys.containsAll(requiredKeys))
        assertEquals("approved", adminPayload["approvalStatus"])
        assertEquals(true, adminPayload["verifiedBadge"])

        val userPayload = com.example.data.repository.VerifiedNgoRepository.buildFirestorePayload(
            ngo = sample,
            ownerUid = "user_uid_1",
            asVerifiedApproved = false
        )
        assertTrue(userPayload.keys.containsAll(requiredKeys))
        assertEquals("pending", userPayload["approvalStatus"])
        assertEquals(false, userPayload["verifiedBadge"])
        assertEquals(false, userPayload["bankVerified"])
    }
}
