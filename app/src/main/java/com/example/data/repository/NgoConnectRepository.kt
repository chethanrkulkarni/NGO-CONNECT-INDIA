package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.CachedReceiptDao
import com.example.data.local.CachedReceiptEntity
import com.example.data.local.OfflineDatabase
import com.example.data.local.SavedNgoDao
import com.example.data.local.SavedNgoEntity
import com.example.data.local.VerifiedNgoDao
import com.example.data.model.Campaign
import com.example.data.model.DonationRecord
import com.example.data.model.GrievanceReport
import com.example.data.model.NgoOrganization
import com.example.data.model.SavedNgo
import com.example.data.model.UserProfile
import com.example.data.model.VolunteerApplication
import com.example.data.model.VolunteerOpportunity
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
 * Central data repository connecting Firestore cloud persistence with Room offline cache.
 * All Firestore instances strictly use R.string.firestore_database_id.
 */
class NgoConnectRepository(
    private val db: FirebaseFirestore,
    private val verifiedNgoDao: VerifiedNgoDao,
    private val savedNgoDao: SavedNgoDao,
    private val cachedReceiptDao: CachedReceiptDao,
    private val auth: FirebaseAuth = Firebase.auth
) {
    val verifiedNgoRepository: VerifiedNgoRepository =
        VerifiedNgoRepository(db = db, verifiedNgoDao = verifiedNgoDao, auth = auth)

    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        verifiedNgoDao = OfflineDatabase.getInstance(context.applicationContext).verifiedNgoDao(),
        savedNgoDao = OfflineDatabase.getInstance(context.applicationContext).savedNgoDao(),
        cachedReceiptDao = OfflineDatabase.getInstance(context.applicationContext).cachedReceiptDao()
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before saving data.")
    }

    // --- OFFLINE ROOM FLOWS ---

    fun observeOfflineSavedNgos(): Flow<List<SavedNgoEntity>> =
        savedNgoDao.observeAllSavedNgos()

    fun observeOfflineReceipts(): Flow<List<CachedReceiptEntity>> =
        cachedReceiptDao.observeAllReceipts()

    // --- USER PROFILE ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileExists(
        name: String,
        email: String,
        languageCode: String,
        textScaleLevel: String,
        role: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeRole = if (role in listOf("donor", "volunteer", "ngo")) role else "donor"
                val safeLang = if (languageCode in listOf("en", "hi", "kn", "ta", "te", "mr", "bn")) languageCode else "en"
                val safeScale = if (textScaleLevel in listOf("normal", "large", "extra_large")) textScaleLevel else "normal"
                val payload = mapOf(
                    "userId" to uid,
                    "name" to name.ifBlank { "Friend" }.take(80),
                    "email" to email.take(120),
                    "phone" to "",
                    "city" to "Bengaluru",
                    "state" to "Karnataka",
                    "role" to safeRole,
                    "interests" to listOf("Education", "Food"),
                    "languageCode" to safeLang,
                    "textScaleLevel" to safeScale,
                    "hideNameOnDonations" to false,
                    "totalDonatedInr" to 0L,
                    "volunteerHours" to 0L,
                    "givingStreakDays" to 0L,
                    "notifyUpdates" to true,
                    "notifyTaxReminder" to true,
                    "biometricLock" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(updates: Map<String, Any>): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val allowedKeys = setOf(
                "name", "email", "phone", "city", "state", "role", "interests",
                "languageCode", "textScaleLevel", "hideNameOnDonations", "panNumber",
                "totalDonatedInr", "volunteerHours", "givingStreakDays",
                "notifyUpdates", "notifyTaxReminder", "biometricLock"
            )
            val safeUpdates = updates.filterKeys { it in allowedKeys }.toMutableMap()
            safeUpdates["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(uid).update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SAVED NGOS (CLOUD + ROOM OFFLINE CACHE) ---

    fun observeSavedNgos(userId: String): Flow<List<SavedNgo>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "users/$uid/saved_ngos"
        emitAll(
            db.collection("users").document(uid).collection("saved_ngos")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedNgo::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleSaveNgo(ngo: NgoOrganization, currentlySaved: Boolean): Result<Boolean> {
        var path = "users/unknown/saved_ngos/${ngo.id}"
        return try {
            val uid = requireUserId()
            path = "users/$uid/saved_ngos/${ngo.id}"
            val docRef = db.collection("users").document(uid)
                .collection("saved_ngos").document(ngo.id)
            if (currentlySaved) {
                docRef.delete().await()
                savedNgoDao.deleteSavedNgo(ngo.id)
                Result.success(false)
            } else {
                val payload = mapOf(
                    "ngoId" to ngo.id,
                    "ngoName" to ngo.name.take(140),
                    "city" to ngo.city.take(80),
                    "state" to ngo.state.take(80),
                    "primaryCause" to ngo.primaryCause.take(60),
                    "trustScore" to ngo.trustScore.coerceIn(0L, 100L),
                    "verifiedBadge" to ngo.verifiedBadge,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                savedNgoDao.upsertSavedNgo(
                    SavedNgoEntity(
                        ngoId = ngo.id,
                        name = ngo.name,
                        city = ngo.city,
                        state = ngo.state,
                        primaryCause = ngo.primaryCause,
                        trustScore = ngo.trustScore,
                        verifiedBadge = ngo.verifiedBadge,
                        registrationNumber = ngo.registrationNumber,
                        phone = ngo.phone
                    )
                )
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- NGOS DIRECTORY, SUBMISSIONS & ADMIN APPROVAL ---

    fun observeApprovedCloudNgos(): Flow<List<NgoOrganization>> =
        verifiedNgoRepository.observeVerifiedNgosFromCloud()

    fun observeMyOwnedNgos(userId: String): Flow<List<NgoOrganization>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "ngos"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerUserId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NgoOrganization::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePendingNgosForAdmin(): Flow<List<NgoOrganization>> = flow {
        val uid = requireUserId()
        val path = "ngos"
        emitAll(
            db.collection(path)
                .whereEqualTo("approvalStatus", "pending")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NgoOrganization::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitNewNgo(
        name: String,
        tagline: String,
        description: String,
        primaryCause: String,
        city: String,
        district: String,
        state: String,
        pincode: String,
        registrationNumber: String,
        darpanId: String,
        has12A: Boolean,
        has80G: Boolean,
        phone: String,
        monthlyNeeds: List<String>
    ): Result<String> {
        var path = "ngos"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("ngos").document()
            path = docRef.path
            val payload = mapOf(
                "ownerUserId" to uid,
                "name" to name.trim().take(140),
                "tagline" to tagline.trim().take(200),
                "description" to description.trim().take(2000),
                "primaryCause" to primaryCause.trim().take(60),
                "causes" to listOf(primaryCause.trim().take(60)),
                "city" to city.trim().take(80),
                "district" to district.ifBlank { city }.trim().take(80),
                "state" to state.trim().take(80),
                "pincode" to pincode.trim().take(12),
                "registrationNumber" to registrationNumber.trim().take(80),
                "darpanId" to darpanId.trim().take(60),
                "has12A" to has12A,
                "has80G" to has80G,
                "hasFcra" to false,
                "yearStarted" to 2020L,
                "teamSize" to 10L,
                "peopleHelped" to 100L,
                "trustScore" to 78L,
                "ratingAverage" to 4.5,
                "ratingCount" to 0L,
                "approvalStatus" to "pending",
                "verifiedBadge" to false,
                "disasterRelief" to false,
                "bankVerified" to false,
                "monthlyNeeds" to monthlyNeeds.take(15),
                "phone" to phone.trim().take(24),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewNgo(ngoId: String, approve: Boolean): Result<Unit> {
        val path = "ngos/$ngoId"
        return try {
            requireUserId()
            val status = if (approve) "approved" else "rejected"
            db.collection("ngos").document(ngoId).update(
                mapOf(
                    "approvalStatus" to status,
                    "verifiedBadge" to approve,
                    "bankVerified" to approve,
                    "trustScore" to if (approve) 92L else 40L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DONATIONS & RECEIPTS ---

    fun observeUserDonations(userId: String): Flow<List<DonationRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "donations"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DonationRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createDonation(record: DonationRecord): Result<DonationRecord> {
        var path = "donations"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("donations").document()
            path = docRef.path
            val receiptNo = record.receiptNumber.ifBlank {
                "NGO-80G-${(100000..999999).random()}"
            }
            val payload = mapOf(
                "userId" to uid,
                "ngoId" to record.ngoId,
                "ngoName" to record.ngoName.take(140),
                "ngoCity" to record.ngoCity.take(80),
                "donorDisplayName" to (if (record.anonymous) "Anonymous Kind Donor" else record.donorDisplayName.ifBlank { "Kind Donor" }).take(80),
                "amountInr" to record.amountInr.coerceAtLeast(0L),
                "currency" to record.currency.take(8),
                "frequency" to record.frequency,
                "paymentMethod" to record.paymentMethod.take(60),
                "donationType" to record.donationType,
                "goodsDetails" to record.goodsDetails.take(400).takeIf { it.isNotBlank() },
                "anonymous" to record.anonymous,
                "dedicatedTo" to record.dedicatedTo.take(120).takeIf { it.isNotBlank() },
                "receiptNumber" to receiptNo.take(60),
                "tax80GEligible" to record.tax80GEligible,
                "status" to "completed",
                "whereMoneyWentSummary" to record.whereMoneyWentSummary.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()

            // Save offline receipt copy in Room immediately
            cachedReceiptDao.upsertReceipt(
                CachedReceiptEntity(
                    receiptNumber = receiptNo,
                    donationId = docRef.id,
                    ngoName = record.ngoName,
                    ngoCity = record.ngoCity,
                    donorDisplayName = if (record.anonymous) "Anonymous Kind Donor" else record.donorDisplayName,
                    amountInr = record.amountInr,
                    currency = record.currency,
                    frequency = record.frequency,
                    paymentMethod = record.paymentMethod,
                    donationType = record.donationType,
                    goodsDetails = record.goodsDetails,
                    tax80GEligible = record.tax80GEligible,
                    status = "completed",
                    whereMoneyWentSummary = record.whereMoneyWentSummary
                )
            )

            // Update user's total donated and streak if money donation
            if (record.donationType == "money" && record.amountInr > 0L) {
                runCatching {
                    db.collection("users").document(uid).update(
                        mapOf(
                            "totalDonatedInr" to FieldValue.increment(record.amountInr),
                            "givingStreakDays" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(record.copy(id = docRef.id, receiptNumber = receiptNo, userId = uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDonationStatus(donationId: String, newStatus: String): Result<Unit> {
        val path = "donations/$donationId"
        return try {
            requireUserId()
            db.collection("donations").document(donationId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- VOLUNTEERING ---

    fun observeCloudVolunteerOpportunities(): Flow<List<VolunteerOpportunity>> = flow {
        val uid = requireUserId()
        val path = "volunteer_opportunities"
        emitAll(
            db.collection(path)
                .whereEqualTo("approvalStatus", "approved")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VolunteerOpportunity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyVolunteerApplications(userId: String): Flow<List<VolunteerApplication>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "volunteer_applications"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VolunteerApplication::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun applyToVolunteer(
        opportunity: VolunteerOpportunity,
        volunteerName: String,
        skill: String,
        under18Consent: Boolean
    ): Result<Unit> {
        var path = "volunteer_applications"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("volunteer_applications").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "opportunityId" to opportunity.id,
                "ngoId" to opportunity.ngoId,
                "ngoName" to opportunity.ngoName.take(140),
                "opportunityTitle" to opportunity.title.take(140),
                "volunteerName" to volunteerName.ifBlank { "Volunteer" }.take(80),
                "skill" to skill.take(60),
                "hoursLogged" to 0L,
                "under18ParentConsent" to under18Consent,
                "status" to "applied",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun logVolunteerHours(applicationId: String, hours: Long): Result<Unit> {
        val path = "volunteer_applications/$applicationId"
        return try {
            val uid = requireUserId()
            db.collection("volunteer_applications").document(applicationId).update(
                mapOf(
                    "hoursLogged" to hours.coerceIn(1L, 100L),
                    "status" to "completed",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                db.collection("users").document(uid).update(
                    mapOf(
                        "volunteerHours" to FieldValue.increment(hours.coerceIn(1L, 100L)),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createVolunteerOpportunity(
        ngoId: String,
        ngoName: String,
        title: String,
        description: String,
        cause: String,
        skillNeeded: String,
        city: String,
        state: String,
        scheduleText: String,
        remoteOnline: Boolean
    ): Result<Unit> {
        var path = "volunteer_opportunities"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("volunteer_opportunities").document()
            path = docRef.path
            val payload = mapOf(
                "ngoId" to ngoId,
                "ngoName" to ngoName.take(140),
                "ownerUserId" to uid,
                "title" to title.trim().take(140),
                "description" to description.trim().take(1000),
                "cause" to cause.take(60),
                "skillNeeded" to skillNeeded.take(60),
                "city" to city.take(80),
                "state" to state.take(80),
                "scheduleText" to scheduleText.take(120),
                "durationHours" to 3L,
                "remoteOnline" to remoteOnline,
                "groupFriendly" to true,
                "spotsLeft" to 20L,
                "approvalStatus" to "approved",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- CAMPAIGNS ---

    fun observeCloudCampaigns(): Flow<List<Campaign>> = flow {
        val uid = requireUserId()
        val path = "campaigns"
        emitAll(
            db.collection(path)
                .whereEqualTo("approvalStatus", "approved")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Campaign::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createCampaign(
        ngoId: String,
        ngoName: String,
        title: String,
        story: String,
        cause: String,
        city: String,
        goalInr: Long,
        urgent: Boolean
    ): Result<Unit> {
        var path = "campaigns"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("campaigns").document()
            path = docRef.path
            val payload = mapOf(
                "ngoId" to ngoId,
                "ngoName" to ngoName.take(140),
                "ownerUserId" to uid,
                "title" to title.trim().take(140),
                "story" to story.trim().take(2000),
                "cause" to cause.take(60),
                "city" to city.take(80),
                "goalInr" to goalInr.coerceIn(100L, 100000000L),
                "raisedInr" to 0L,
                "urgent" to urgent,
                "disasterMode" to false,
                "endDateText" to "31 Mar 2027",
                "approvalStatus" to "approved",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- REPORTS / GRIEVANCES ---

    fun observeMyReports(userId: String): Flow<List<GrievanceReport>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "reports"
        emitAll(
            db.collection(path)
                .whereEqualTo("reporterUserId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GrievanceReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOpenReportsForAdmin(): Flow<List<GrievanceReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "open")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GrievanceReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitReport(
        targetNgoId: String,
        targetNgoName: String,
        reason: String,
        details: String
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("reports").document()
            path = docRef.path
            val payload = mapOf(
                "reporterUserId" to uid,
                "targetNgoId" to targetNgoId,
                "targetNgoName" to targetNgoName.take(140),
                "reason" to reason.trim().take(140),
                "details" to details.trim().take(1000),
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReportAsAdmin(reportId: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to "resolved",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DELETE ACCOUNT & DATA (DPDP ACT COMPLIANCE) ---

    suspend fun deleteAllMyUserData(): Result<Unit> {
        return try {
            val uid = requireUserId()
            // Delete saved NGOs
            val savedSnap = db.collection("users").document(uid).collection("saved_ngos").get().await()
            savedSnap.documents.forEach { it.reference.delete().await() }
            // Delete user donations
            val donationsSnap = db.collection("donations").whereEqualTo("userId", uid).get().await()
            donationsSnap.documents.forEach { it.reference.delete().await() }
            // Delete volunteer applications
            val appsSnap = db.collection("volunteer_applications").whereEqualTo("userId", uid).get().await()
            appsSnap.documents.forEach { it.reference.delete().await() }
            // Delete reports
            val reportsSnap = db.collection("reports").whereEqualTo("reporterUserId", uid).get().await()
            reportsSnap.documents.forEach { it.reference.delete().await() }
            // Delete user profile
            db.collection("users").document(uid).delete().await()
            // Clear local Room offline cache
            savedNgoDao.clearAll()
            cachedReceiptDao.clearAll()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }
}
