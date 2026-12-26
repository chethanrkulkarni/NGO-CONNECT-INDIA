package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.OfflineDatabase
import com.example.data.local.VerifiedNgoDao
import com.example.data.local.toDomain
import com.example.data.local.toVerifiedEntity
import com.example.data.model.NgoOrganization
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Dedicated Firestore + Room repository for storing and fetching lists of verified NGOs.
 *
 * - Cloud reads/writes target the provisioned Firestore database via R.string.firestore_database_id.
 * - Verified NGO lists fetched from Firestore are cached in Room (`verified_ngos` table) so users
 *   on slow or offline connections across India can still browse and search verified NGOs.
 */
class VerifiedNgoRepository(
    private val db: FirebaseFirestore,
    private val verifiedNgoDao: VerifiedNgoDao,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        verifiedNgoDao = OfflineDatabase.getInstance(context.applicationContext).verifiedNgoDao()
    )

    companion object {
        private const val COLLECTION_NGOS = "ngos"
        private const val ADMIN_EMAIL = "chethan.r.kulkarni@gmail.com"
        private const val FIRESTORE_BATCH_LIMIT = 450
        private val VALID_DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

        internal fun buildFirestorePayload(
            ngo: NgoOrganization,
            ownerUid: String,
            asVerifiedApproved: Boolean
        ): Map<String, Any> {
            val safeName = ngo.name.trim().ifBlank { "Verified NGO" }.padEnd(2, ' ').take(140)
            val safeCause = ngo.primaryCause.trim().ifBlank { "Education" }.padEnd(2, ' ').take(60)
            val safeCity = ngo.city.trim().ifBlank { "Bengaluru" }.padEnd(2, ' ').take(80)
            val safeState = ngo.state.trim().ifBlank { "Karnataka" }.padEnd(2, ' ').take(80)
            val safeCauses = (ngo.causes.ifEmpty { listOf(safeCause) }).take(12)

            val map = linkedMapOf<String, Any>(
                "ownerUserId" to ownerUid,
                "name" to safeName,
                "tagline" to ngo.tagline.trim().take(200),
                "description" to ngo.description.trim().take(2000),
                "primaryCause" to safeCause,
                "causes" to safeCauses,
                "city" to safeCity,
                "district" to ngo.district.ifBlank { safeCity }.trim().take(80),
                "state" to safeState,
                "pincode" to ngo.pincode.trim().take(12),
                "latitude" to ngo.latitude,
                "longitude" to ngo.longitude,
                "registrationNumber" to ngo.registrationNumber.trim().take(80),
                "has12A" to ngo.has12A,
                "has80G" to ngo.has80G,
                "hasFcra" to ngo.hasFcra,
                "yearStarted" to ngo.yearStarted.coerceIn(1900L, 2030L),
                "teamSize" to ngo.teamSize.coerceIn(1L, 100000L),
                "peopleHelped" to ngo.peopleHelped.coerceIn(0L, 100000000L),
                "trustScore" to ngo.trustScore.coerceIn(0L, 100L),
                "ratingAverage" to ngo.ratingAverage.coerceIn(0.0, 5.0),
                "ratingCount" to ngo.ratingCount.coerceAtLeast(0L),
                "approvalStatus" to if (asVerifiedApproved) "approved" else "pending",
                "verifiedBadge" to asVerifiedApproved,
                "disasterRelief" to ngo.disasterRelief,
                "bankVerified" to (asVerifiedApproved && ngo.bankVerified),
                "urgentNeedGoalInr" to ngo.urgentNeedGoalInr.coerceAtLeast(0L),
                "urgentNeedRaisedInr" to ngo.urgentNeedRaisedInr.coerceAtLeast(0L),
                "monthlyNeeds" to ngo.monthlyNeeds.take(15),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (ngo.darpanId.isNotBlank()) map["darpanId"] = ngo.darpanId.trim().take(60)
            if (ngo.panNumber.isNotBlank()) map["panNumber"] = ngo.panNumber.trim().take(16)
            if (ngo.urgentNeedTitle.isNotBlank()) map["urgentNeedTitle"] = ngo.urgentNeedTitle.trim().take(140)
            if (ngo.phone.isNotBlank()) map["phone"] = ngo.phone.trim().take(24)
            return map
        }
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing verified NGOs.")
    }

    private fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    // --- ROOM LOCAL CACHE QUERIES (OFFLINE-READY) ---

    fun observeCachedVerifiedNgos(): Flow<List<NgoOrganization>> =
        verifiedNgoDao.observeAllVerifiedNgos().map { entities ->
            entities.map { it.toDomain() }
        }

    fun observeCachedVerifiedNgosByState(state: String): Flow<List<NgoOrganization>> =
        verifiedNgoDao.observeVerifiedNgosByState(state).map { entities ->
            entities.map { it.toDomain() }
        }

    fun observeCachedVerifiedNgosByCause(cause: String): Flow<List<NgoOrganization>> =
        verifiedNgoDao.observeVerifiedNgosByCause(cause).map { entities ->
            entities.map { it.toDomain() }
        }

    fun searchCachedVerifiedNgos(query: String): Flow<List<NgoOrganization>> =
        verifiedNgoDao.searchVerifiedNgos(query.trim()).map { entities ->
            entities.map { it.toDomain() }
        }

    fun observeCachedVerifiedNgoById(ngoId: String): Flow<NgoOrganization?> =
        verifiedNgoDao.observeVerifiedNgoById(ngoId).map { entity ->
            entity?.toDomain()
        }

    suspend fun seedLocalVerifiedNgosIfEmpty(seedNgos: List<NgoOrganization>) {
        if (seedNgos.isEmpty()) return
        val verifiedEntities = seedNgos
            .filter { it.verifiedBadge && it.approvalStatus == "approved" }
            .map { it.toVerifiedEntity() }
        if (verifiedEntities.isNotEmpty()) {
            verifiedNgoDao.upsertVerifiedNgos(verifiedEntities)
        }
    }

    suspend fun cacheVerifiedNgosLocally(
        ngos: List<NgoOrganization>,
        replaceExisting: Boolean = false
    ) {
        val entities = ngos
            .filter { it.verifiedBadge && it.approvalStatus == "approved" }
            .map { it.toVerifiedEntity() }
        if (replaceExisting) {
            verifiedNgoDao.replaceAllVerifiedNgos(entities)
        } else if (entities.isNotEmpty()) {
            verifiedNgoDao.upsertVerifiedNgos(entities)
        }
    }

    // --- FIRESTORE REAL-TIME & ONE-SHOT FETCH ---

    /**
     * Streams all approved & verified NGOs from Firestore in real time and mirrors them into Room.
     */
    fun observeVerifiedNgosFromCloud(): Flow<List<NgoOrganization>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_NGOS)
                .whereEqualTo("approvalStatus", "approved")
                .snapshots()
                .map { snapshot ->
                    val verifiedList = snapshot.toObjects(
                        NgoOrganization::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.verifiedBadge }

                    if (verifiedList.isNotEmpty()) {
                        verifiedNgoDao.upsertVerifiedNgos(
                            verifiedList.map { it.toVerifiedEntity() }
                        )
                    }
                    verifiedList
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, COLLECTION_NGOS)
                    }
                    throw error
                }
        )
    }

    /**
     * Fetches the list of verified NGOs once from Firestore, updates the Room local cache,
     * and returns optionally filtered results by state or primary cause.
     */
    suspend fun fetchVerifiedNgosOnce(
        stateFilter: String? = null,
        causeFilter: String? = null
    ): Result<List<NgoOrganization>> {
        return try {
            requireUserId()
            val snapshot = db.collection(COLLECTION_NGOS)
                .whereEqualTo("approvalStatus", "approved")
                .get()
                .await()

            val verifiedList = snapshot.toObjects(
                NgoOrganization::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { it.verifiedBadge }

            if (verifiedList.isNotEmpty()) {
                verifiedNgoDao.upsertVerifiedNgos(
                    verifiedList.map { it.toVerifiedEntity() }
                )
            }

            val filtered = verifiedList.filter { ngo ->
                val matchesState = stateFilter.isNullOrBlank() ||
                    stateFilter.equals("All States", ignoreCase = true) ||
                    ngo.state.equals(stateFilter, ignoreCase = true)
                val matchesCause = causeFilter.isNullOrBlank() ||
                    causeFilter.equals("All", ignoreCase = true) ||
                    ngo.primaryCause.equals(causeFilter, ignoreCase = true) ||
                    ngo.causes.any { it.equals(causeFilter, ignoreCase = true) }
                matchesState && matchesCause
            }

            Result.success(filtered)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, COLLECTION_NGOS)
            Result.failure(e)
        }
    }

    // --- FIRESTORE STORAGE (SINGLE & BATCH LIST) ---

    /**
     * Stores a single NGO in Firestore and caches it in Room if verified & approved.
     * Enforces zero-trust rules: only verified admins can write `approvalStatus = "approved"`
     * and `verifiedBadge = true`; standard users write `pending` submissions for admin review.
     */
    suspend fun storeVerifiedNgo(ngo: NgoOrganization): Result<String> {
        var path = COLLECTION_NGOS
        return try {
            val uid = requireUserId()
            val adminCaller = isCurrentUserAdmin()
            val docRef = if (ngo.id.isNotBlank() && VALID_DOC_ID_REGEX.matches(ngo.id)) {
                db.collection(COLLECTION_NGOS).document(ngo.id)
            } else {
                db.collection(COLLECTION_NGOS).document()
            }
            path = docRef.path

            val payload = buildFirestorePayload(
                ngo = ngo,
                ownerUid = uid,
                asVerifiedApproved = adminCaller && ngo.verifiedBadge
            )
            docRef.set(payload).await()

            if (adminCaller && ngo.verifiedBadge) {
                verifiedNgoDao.upsertVerifiedNgo(
                    ngo.copy(
                        id = docRef.id,
                        ownerUserId = uid,
                        approvalStatus = "approved",
                        verifiedBadge = true
                    ).toVerifiedEntity()
                )
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Stores a list of verified NGOs in Firestore using chunked WriteBatches
     * and mirrors verified items into Room.
     *
     * Returns the number of documents written to Firestore.
     */
    suspend fun storeVerifiedNgos(ngos: List<NgoOrganization>): Result<Int> {
        if (ngos.isEmpty()) return Result.success(0)
        return try {
            val uid = requireUserId()
            val adminCaller = isCurrentUserAdmin()
            val roomEntities = mutableListOf<com.example.data.local.VerifiedNgoEntity>()
            var writtenCount = 0

            ngos.chunked(FIRESTORE_BATCH_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ngo ->
                    val docRef = if (ngo.id.isNotBlank() && VALID_DOC_ID_REGEX.matches(ngo.id)) {
                        db.collection(COLLECTION_NGOS).document(ngo.id)
                    } else {
                        db.collection(COLLECTION_NGOS).document()
                    }
                    val markApproved = adminCaller && ngo.verifiedBadge
                    val payload = buildFirestorePayload(
                        ngo = ngo,
                        ownerUid = uid,
                        asVerifiedApproved = markApproved
                    )
                    batch.set(docRef, payload)
                    writtenCount++

                    if (markApproved) {
                        roomEntities.add(
                            ngo.copy(
                                id = docRef.id,
                                ownerUserId = uid,
                                approvalStatus = "approved",
                                verifiedBadge = true
                            ).toVerifiedEntity()
                        )
                    }
                }
                batch.commit().await()
            }

            if (roomEntities.isNotEmpty()) {
                verifiedNgoDao.upsertVerifiedNgos(roomEntities)
            }

            Result.success(writtenCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COLLECTION_NGOS)
            Result.failure(e)
        }
    }

}
