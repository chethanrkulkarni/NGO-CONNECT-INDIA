package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.TypeConverter
import com.example.data.model.NgoOrganization
import kotlinx.coroutines.flow.Flow

/**
 * Room TypeConverter storing List<String> fields (causes, monthlyNeeds) in SQLite.
 * Uses a non-printable unit-separator delimiter so commas inside descriptions remain intact.
 */
class NgoStringListConverter {
    private val delimiter = "\u001F"

    @TypeConverter
    fun fromStringList(items: List<String>?): String {
        if (items.isNullOrEmpty()) return ""
        return items.joinToString(separator = delimiter) { it.replace(delimiter, " ") }
    }

    @TypeConverter
    fun toStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(delimiter).filter { it.isNotBlank() }
    }
}

/**
 * Room Entity representing a verified NGO stored locally for fast offline access,
 * search, state/cause filtering, and slow-network resilience across India.
 */
@Entity(
    tableName = "verified_ngos",
    indices = [
        Index(value = ["state"]),
        Index(value = ["primaryCause"]),
        Index(value = ["verifiedBadge", "approvalStatus"]),
        Index(value = ["trustScore"])
    ]
)
data class VerifiedNgoEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val name: String,
    val tagline: String,
    val description: String,
    val primaryCause: String,
    val causes: List<String>,
    val city: String,
    val district: String,
    val state: String,
    val pincode: String,
    val latitude: Double,
    val longitude: Double,
    val registrationNumber: String,
    val darpanId: String,
    val panNumber: String,
    val has12A: Boolean,
    val has80G: Boolean,
    val hasFcra: Boolean,
    val yearStarted: Long,
    val teamSize: Long,
    val peopleHelped: Long,
    val trustScore: Long,
    val ratingAverage: Double,
    val ratingCount: Long,
    val approvalStatus: String,
    val verifiedBadge: Boolean,
    val disasterRelief: Boolean,
    val bankVerified: Boolean,
    val urgentNeedTitle: String,
    val urgentNeedGoalInr: Long,
    val urgentNeedRaisedInr: Long,
    val monthlyNeeds: List<String>,
    val phone: String,
    val syncedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface VerifiedNgoDao {

    @Query(
        """
        SELECT * FROM verified_ngos
        WHERE approvalStatus = 'approved' AND verifiedBadge = 1
        ORDER BY trustScore DESC, ratingAverage DESC
        """
    )
    fun observeAllVerifiedNgos(): Flow<List<VerifiedNgoEntity>>

    @Query(
        """
        SELECT * FROM verified_ngos
        WHERE approvalStatus = 'approved' AND verifiedBadge = 1 AND state = :state
        ORDER BY trustScore DESC, ratingAverage DESC
        """
    )
    fun observeVerifiedNgosByState(state: String): Flow<List<VerifiedNgoEntity>>

    @Query(
        """
        SELECT * FROM verified_ngos
        WHERE approvalStatus = 'approved' AND verifiedBadge = 1
          AND (primaryCause = :cause OR causes LIKE '%' || :cause || '%')
        ORDER BY trustScore DESC, ratingAverage DESC
        """
    )
    fun observeVerifiedNgosByCause(cause: String): Flow<List<VerifiedNgoEntity>>

    @Query(
        """
        SELECT * FROM verified_ngos
        WHERE approvalStatus = 'approved' AND verifiedBadge = 1
          AND (
            name LIKE '%' || :query || '%'
            OR city LIKE '%' || :query || '%'
            OR district LIKE '%' || :query || '%'
            OR state LIKE '%' || :query || '%'
            OR primaryCause LIKE '%' || :query || '%'
            OR pincode LIKE '%' || :query || '%'
          )
        ORDER BY trustScore DESC, ratingAverage DESC
        """
    )
    fun searchVerifiedNgos(query: String): Flow<List<VerifiedNgoEntity>>

    @Query("SELECT * FROM verified_ngos WHERE id = :ngoId LIMIT 1")
    fun observeVerifiedNgoById(ngoId: String): Flow<VerifiedNgoEntity?>

    @Query("SELECT COUNT(*) FROM verified_ngos WHERE approvalStatus = 'approved' AND verifiedBadge = 1")
    suspend fun getVerifiedNgoCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVerifiedNgo(ngo: VerifiedNgoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVerifiedNgos(ngos: List<VerifiedNgoEntity>)

    @Query("DELETE FROM verified_ngos WHERE id = :ngoId")
    suspend fun deleteVerifiedNgoById(ngoId: String)

    @Query("DELETE FROM verified_ngos")
    suspend fun clearAllVerifiedNgos()

    @Transaction
    suspend fun replaceAllVerifiedNgos(ngos: List<VerifiedNgoEntity>) {
        clearAllVerifiedNgos()
        if (ngos.isNotEmpty()) {
            upsertVerifiedNgos(ngos)
        }
    }
}

fun NgoOrganization.toVerifiedEntity(syncedAtMillis: Long = System.currentTimeMillis()): VerifiedNgoEntity =
    VerifiedNgoEntity(
        id = id,
        ownerUserId = ownerUserId,
        name = name,
        tagline = tagline,
        description = description,
        primaryCause = primaryCause,
        causes = causes.ifEmpty { listOf(primaryCause) },
        city = city,
        district = district,
        state = state,
        pincode = pincode,
        latitude = latitude,
        longitude = longitude,
        registrationNumber = registrationNumber,
        darpanId = darpanId,
        panNumber = panNumber,
        has12A = has12A,
        has80G = has80G,
        hasFcra = hasFcra,
        yearStarted = yearStarted,
        teamSize = teamSize,
        peopleHelped = peopleHelped,
        trustScore = trustScore,
        ratingAverage = ratingAverage,
        ratingCount = ratingCount,
        approvalStatus = approvalStatus,
        verifiedBadge = verifiedBadge,
        disasterRelief = disasterRelief,
        bankVerified = bankVerified,
        urgentNeedTitle = urgentNeedTitle,
        urgentNeedGoalInr = urgentNeedGoalInr,
        urgentNeedRaisedInr = urgentNeedRaisedInr,
        monthlyNeeds = monthlyNeeds,
        phone = phone,
        syncedAtMillis = syncedAtMillis
    )

fun VerifiedNgoEntity.toDomain(): NgoOrganization =
    NgoOrganization(
        id = id,
        ownerUserId = ownerUserId,
        name = name,
        tagline = tagline,
        description = description,
        primaryCause = primaryCause,
        causes = causes,
        city = city,
        district = district,
        state = state,
        pincode = pincode,
        latitude = latitude,
        longitude = longitude,
        registrationNumber = registrationNumber,
        darpanId = darpanId,
        panNumber = panNumber,
        has12A = has12A,
        has80G = has80G,
        hasFcra = hasFcra,
        yearStarted = yearStarted,
        teamSize = teamSize,
        peopleHelped = peopleHelped,
        trustScore = trustScore,
        ratingAverage = ratingAverage,
        ratingCount = ratingCount,
        approvalStatus = approvalStatus,
        verifiedBadge = verifiedBadge,
        disasterRelief = disasterRelief,
        bankVerified = bankVerified,
        urgentNeedTitle = urgentNeedTitle,
        urgentNeedGoalInr = urgentNeedGoalInr,
        urgentNeedRaisedInr = urgentNeedRaisedInr,
        monthlyNeeds = monthlyNeeds,
        phone = phone
    )
