package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AuditLogRecord
import com.example.data.model.CommunityMessageRecord
import com.example.data.model.EmergencyIncidentRecord
import com.example.data.model.EmergencyVolunteerReg
import com.example.data.model.FacilityActivityRecord
import com.example.data.model.KitchenScheduleRecord
import com.example.data.model.PublicHelpRequestRecord
import com.example.data.model.SocialProgramRecord
import com.example.data.model.VolunteerProfileRecord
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
 * Firestore repository for all NGO Super-App modules:
 * Volunteer Management, NGO Facilities, Emergency Response Centre,
 * Confidential Public Help Requests, Community Kitchen, Social Services
 * (Healthcare, Education, Environment, Events, Transport, Animal Welfare),
 * Community Chat/Polls, and Admin Audit Logs.
 *
 * Strictly initializes Firestore with R.string.firestore_database_id.
 */
class SuperAppRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first.")

    private fun <T> observeQuery(
        path: String,
        op: OperationType,
        flowFactory: (String) -> Flow<T>
    ): Flow<T> = flow {
        val uid = requireUserId()
        emitAll(
            flowFactory(uid).catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val toLog = fsErr ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(toLog, op, path)
                }
                throw error
            }
        )
    }

    // --- 1. VOLUNTEER PROFILES & DIGITAL ID ---

    fun observeMyVolunteerProfile(userId: String): Flow<VolunteerProfileRecord?> =
        observeQuery("volunteerProfiles/$userId", OperationType.GET) { uid ->
            check(uid == userId) { "User ID mismatch" }
            db.collection("volunteerProfiles").document(userId).snapshots().map { snap ->
                if (snap.exists()) {
                    snap.toObject(
                        VolunteerProfileRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else null
            }
        }

    fun observeVolunteerLeaderboard(): Flow<List<VolunteerProfileRecord>> =
        observeQuery("volunteerProfiles", OperationType.LIST) {
            db.collection("volunteerProfiles").snapshots().map { snap ->
                snap.toObjects(
                    VolunteerProfileRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.hoursLogged }
            }
        }

    suspend fun upsertVolunteerProfile(
        fullName: String,
        city: String,
        skills: List<String>,
        experienceYears: Long,
        availabilityDays: List<String>,
        emergencyAvailable: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "volunteerProfiles/$uid"
        return try {
            val docRef = db.collection("volunteerProfiles").document(uid)
            val existing = docRef.get().await()
            val cleanSkills = skills.filter { it.isNotBlank() }.take(15)
            val cleanDays = availabilityDays.filter { it.isNotBlank() }.take(7)
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "fullName" to fullName.trim().ifBlank { "Volunteer" }.take(80),
                        "city" to city.trim().ifBlank { "Bengaluru" }.take(80),
                        "skills" to cleanSkills,
                        "experienceYears" to experienceYears.coerceIn(0L, 60L),
                        "availabilityDays" to cleanDays,
                        "emergencyAvailable" to emergencyAvailable,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val code = "NCI-VOL-${uid.take(6).uppercase()}"
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to fullName.trim().ifBlank { "Volunteer" }.take(80),
                        "volunteerCode" to code,
                        "city" to city.trim().ifBlank { "Bengaluru" }.take(80),
                        "skills" to cleanSkills,
                        "experienceYears" to experienceYears.coerceIn(0L, 60L),
                        "availabilityDays" to cleanDays,
                        "emergencyAvailable" to emergencyAvailable,
                        "rescueTrainedVerified" to false,
                        "hoursLogged" to 0L,
                        "completedTasksCount" to 0L,
                        "badgeTier" to "Bronze",
                        "badges" to listOf("Verified Member"),
                        "activeCheckInTask" to "",
                        "orgId" to "ngo_01",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun checkInOrOutVolunteer(taskTitle: String, checkOutHoursToAdd: Long = 0L): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "volunteerProfiles/$uid"
        return try {
            val docRef = db.collection("volunteerProfiles").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                upsertVolunteerProfile(
                    fullName = auth.currentUser?.displayName ?: "Volunteer",
                    city = "Bengaluru",
                    skills = listOf("Community Support"),
                    experienceYears = 0L,
                    availabilityDays = listOf("Saturday", "Sunday"),
                    emergencyAvailable = false
                ).getOrThrow()
            }
            val currentHours = (snap.get("hoursLogged") as? Number)?.toLong() ?: 0L
            val newHours = (currentHours + checkOutHoursToAdd.coerceIn(0L, 24L)).coerceAtMost(100000L)
            val newTier = when {
                newHours >= 50L -> "Gold"
                newHours >= 15L -> "Silver"
                else -> "Bronze"
            }
            val badges = mutableListOf("Verified Member")
            if (newHours >= 5L) badges.add("Active Helper")
            if (newHours >= 15L) badges.add("Silver Responder")
            if (newHours >= 50L) badges.add("Gold Community Champion")

            val updates = mutableMapOf<String, Any>(
                "activeCheckInTask" to taskTitle.take(120),
                "hoursLogged" to newHours,
                "badgeTier" to newTier,
                "badges" to badges,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (checkOutHoursToAdd > 0L) {
                updates["completedTasksCount"] = FieldValue.increment(1L)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminVerifyVolunteerRescue(targetUid: String, verified: Boolean): Result<Unit> {
        val path = "volunteerProfiles/$targetUid"
        return try {
            requireUserId()
            db.collection("volunteerProfiles").document(targetUid).update(
                mapOf(
                    "rescueTrainedVerified" to verified,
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

    // --- 2. NGO FACILITIES & DAILY ACTIVITIES ---

    fun observeFacilityActivities(): Flow<List<FacilityActivityRecord>> =
        observeQuery("facilities", OperationType.LIST) {
            db.collection("facilities").snapshots().map { snap ->
                snap.toObjects(
                    FacilityActivityRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        }

    suspend fun createFacilityActivity(
        category: String,
        title: String,
        description: String,
        scheduleDateTime: String,
        volunteersRequired: Long,
        orgName: String,
        photoAttachedName: String = ""
    ): Result<String> {
        var path = "facilities"
        return try {
            val uid = requireUserId()
            val ref = db.collection("facilities").document()
            path = ref.path
            ref.set(
                mapOf(
                    "creatorUid" to uid,
                    "orgId" to "ngo_01",
                    "orgName" to orgName.trim().ifBlank { "NGO Connect Partner" }.take(120),
                    "facilityCategory" to category.take(80),
                    "title" to title.trim().take(140),
                    "description" to description.trim().take(1000),
                    "scheduleDateTime" to scheduleDateTime.trim().take(100),
                    "volunteersRequired" to volunteersRequired.coerceIn(1L, 500L),
                    "registeredUids" to listOf(uid),
                    "taskStatus" to "scheduled",
                    "coordinatorApproved" to false,
                    "completionNote" to "",
                    "photoAttachedName" to photoAttachedName.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinFacilityActivity(facilityId: String): Result<Unit> {
        val path = "facilities/$facilityId"
        return try {
            val uid = requireUserId()
            db.collection("facilities").document(facilityId).update(
                mapOf(
                    "registeredUids" to FieldValue.arrayUnion(uid),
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

    suspend fun updateFacilityStatus(
        facilityId: String,
        status: String,
        coordinatorApproved: Boolean,
        completionNote: String = ""
    ): Result<Unit> {
        val path = "facilities/$facilityId"
        return try {
            requireUserId()
            db.collection("facilities").document(facilityId).update(
                mapOf(
                    "taskStatus" to status,
                    "coordinatorApproved" to coordinatorApproved,
                    "completionNote" to completionNote.take(400),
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

    // --- 3. EMERGENCY & DISASTER RESPONSE CENTRE ---

    fun observeEmergencies(): Flow<List<EmergencyIncidentRecord>> =
        observeQuery("emergencies", OperationType.LIST) {
            db.collection("emergencies").snapshots().map { snap ->
                snap.toObjects(
                    EmergencyIncidentRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        }

    fun observeMyEmergencyVolunteerReg(userId: String): Flow<EmergencyVolunteerReg?> =
        observeQuery("emergencyDeployments/$userId", OperationType.GET) { uid ->
            check(uid == userId) { "User ID mismatch" }
            db.collection("emergencyDeployments").document(userId).snapshots().map { snap ->
                if (snap.exists()) {
                    snap.toObject(
                        EmergencyVolunteerReg::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else null
            }
        }

    fun observeAllEmergencyVolunteersForAdmin(): Flow<List<EmergencyVolunteerReg>> =
        observeQuery("emergencyDeployments", OperationType.LIST) {
            db.collection("emergencyDeployments").snapshots().map { snap ->
                snap.toObjects(
                    EmergencyVolunteerReg::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
        }

    suspend fun createEmergencyIncident(
        reporterName: String,
        category: String,
        title: String,
        description: String,
        city: String,
        address: String,
        locationConsentGranted: Boolean,
        latitude: Double,
        longitude: Double,
        severity: String,
        sosTriggered: Boolean,
        hazardousRescueRequired: Boolean,
        reliefRequirements: String,
        shelterLocation: String,
        vehicleNeeded: Boolean,
        photoRefName: String = ""
    ): Result<String> {
        var path = "emergencies"
        return try {
            val uid = requireUserId()
            val ref = db.collection("emergencies").document()
            path = ref.path
            ref.set(
                mapOf(
                    "reporterUid" to uid,
                    "reporterName" to reporterName.ifBlank { "Citizen" }.take(80),
                    "category" to category.take(60),
                    "title" to title.trim().take(140),
                    "description" to description.trim().take(1500),
                    "city" to city.trim().ifBlank { "Bengaluru" }.take(80),
                    "address" to address.trim().take(240),
                    "locationConsentGranted" to locationConsentGranted,
                    "latitude" to if (locationConsentGranted) latitude else 0.0,
                    "longitude" to if (locationConsentGranted) longitude else 0.0,
                    "severity" to if (severity in listOf("medium", "high", "critical")) severity else "high",
                    "sosTriggered" to sosTriggered,
                    "hazardousRescueRequired" to hazardousRescueRequired,
                    "reliefRequirements" to reliefRequirements.trim().take(500),
                    "shelterLocation" to shelterLocation.trim().take(200),
                    "vehicleNeeded" to vehicleNeeded,
                    "status" to "reported",
                    "assignedResponderUids" to emptyList<String>(),
                    "photoRefName" to photoRefName.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEmergencyStatus(emergencyId: String, newStatus: String, shelterLocation: String): Result<Unit> {
        val path = "emergencies/$emergencyId"
        return try {
            requireUserId()
            db.collection("emergencies").document(emergencyId).update(
                mapOf(
                    "status" to newStatus,
                    "shelterLocation" to shelterLocation.take(200),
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

    suspend fun registerEmergencyVolunteer(
        fullName: String,
        city: String,
        phone: String,
        skills: List<String>,
        trainingCertInfo: String,
        availabilityActive: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "emergencyDeployments/$uid"
        return try {
            val ref = db.collection("emergencyDeployments").document(uid)
            val snap = ref.get().await()
            val cleanSkills = skills.filter { it.isNotBlank() }.take(10)
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "fullName" to fullName.trim().ifBlank { "Volunteer" }.take(80),
                        "city" to city.trim().ifBlank { "Bengaluru" }.take(80),
                        "phone" to phone.trim().take(24),
                        "selectedSkills" to cleanSkills,
                        "rescueTrainingCertInfo" to trainingCertInfo.trim().take(300),
                        "availabilityActive" to availabilityActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                // Non-admins always start as 'pending' — only verified admins can grant 'verified_rescue'
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to fullName.trim().ifBlank { "Volunteer" }.take(80),
                        "city" to city.trim().ifBlank { "Bengaluru" }.take(80),
                        "phone" to phone.trim().take(24),
                        "selectedSkills" to cleanSkills,
                        "rescueTrainingCertInfo" to trainingCertInfo.trim().take(300),
                        "availabilityActive" to availabilityActive,
                        "verificationStatus" to "pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminVerifyEmergencyVolunteer(targetUid: String, status: String): Result<Unit> {
        val path = "emergencyDeployments/$targetUid"
        return try {
            requireUserId()
            db.collection("emergencyDeployments").document(targetUid).update(
                mapOf(
                    "verificationStatus" to status,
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

    // --- 4. CONFIDENTIAL PUBLIC REQUESTS FOR HELP ---

    fun observeMyHelpRequests(userId: String): Flow<List<PublicHelpRequestRecord>> =
        observeQuery("serviceRequests", OperationType.LIST) { uid ->
            check(uid == userId) { "User ID mismatch" }
            db.collection("serviceRequests")
                .whereEqualTo("requesterUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PublicHelpRequestRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }

    fun observeAllHelpRequestsForAdmin(): Flow<List<PublicHelpRequestRecord>> =
        observeQuery("serviceRequests", OperationType.LIST) {
            db.collection("serviceRequests").snapshots().map { snap ->
                snap.toObjects(
                    PublicHelpRequestRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        }

    suspend fun submitPublicHelpRequest(
        requesterName: String,
        contactPhone: String,
        category: String,
        city: String,
        description: String,
        confidentialNotes: String,
        urgency: String
    ): Result<String> {
        var path = "serviceRequests"
        return try {
            val uid = requireUserId()
            val ref = db.collection("serviceRequests").document()
            path = ref.path
            ref.set(
                mapOf(
                    "requesterUid" to uid,
                    "requesterName" to requesterName.trim().ifBlank { "Applicant" }.take(80),
                    "contactPhone" to contactPhone.trim().take(24),
                    "category" to category.take(60),
                    "city" to city.trim().ifBlank { "Bengaluru" }.take(80),
                    "description" to description.trim().take(1500),
                    "confidentialNotes" to confidentialNotes.trim().take(800),
                    "urgency" to if (urgency in listOf("normal", "urgent", "critical")) urgency else "normal",
                    "workflowStatus" to "submitted",
                    "coordinatorNote" to "",
                    "assignedVolunteerName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAdvanceHelpRequest(
        requestId: String,
        nextStatus: String,
        coordinatorNote: String,
        assignedVolunteerName: String
    ): Result<Unit> {
        val path = "serviceRequests/$requestId"
        return try {
            requireUserId()
            db.collection("serviceRequests").document(requestId).update(
                mapOf(
                    "workflowStatus" to nextStatus,
                    "coordinatorNote" to coordinatorNote.take(400),
                    "assignedVolunteerName" to assignedVolunteerName.take(80),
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

    // --- 5. COMMUNITY KITCHEN & FOOD MANAGEMENT ---

    fun observeKitchenSchedules(): Flow<List<KitchenScheduleRecord>> =
        observeQuery("kitchenSchedules", OperationType.LIST) {
            db.collection("kitchenSchedules").snapshots().map { snap ->
                snap.toObjects(
                    KitchenScheduleRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        }

    suspend fun createKitchenSchedule(
        mealType: String,
        scheduleDate: String,
        menuSummary: String,
        plannedServings: Long,
        groceryStockNotes: String,
        expiryAlertNote: String,
        expenseInr: Long
    ): Result<String> {
        var path = "kitchenSchedules"
        return try {
            val uid = requireUserId()
            val ref = db.collection("kitchenSchedules").document()
            path = ref.path
            val tokenCode = "MEAL-${mealType.take(3).uppercase()}-${(1000..9999).random()}"
            ref.set(
                mapOf(
                    "creatorUid" to uid,
                    "orgId" to "ngo_01",
                    "orgName" to "NGO Connect Community Kitchen",
                    "mealType" to mealType.take(20),
                    "scheduleDate" to scheduleDate.trim().take(60),
                    "menuSummary" to menuSummary.trim().take(300),
                    "plannedServings" to plannedServings.coerceIn(10L, 50000L),
                    "peopleServed" to 0L,
                    "groceryStockNotes" to groceryStockNotes.trim().take(400),
                    "expiryAlertNote" to expiryAlertNote.trim().take(240),
                    "wastageKg" to 0.0,
                    "expenseInr" to expenseInr.coerceIn(0L, 10000000L),
                    "cookVolunteerUids" to listOf(uid),
                    "mealTokenCode" to tokenCode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinKitchenCookShift(scheduleId: String): Result<Unit> {
        val path = "kitchenSchedules/$scheduleId"
        return try {
            val uid = requireUserId()
            db.collection("kitchenSchedules").document(scheduleId).update(
                mapOf(
                    "cookVolunteerUids" to FieldValue.arrayUnion(uid),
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

    suspend fun updateKitchenMealReport(scheduleId: String, peopleServed: Long, wastageKg: Double): Result<Unit> {
        val path = "kitchenSchedules/$scheduleId"
        return try {
            requireUserId()
            db.collection("kitchenSchedules").document(scheduleId).update(
                mapOf(
                    "peopleServed" to peopleServed.coerceIn(0L, 100000L),
                    "wastageKg" to wastageKg.coerceIn(0.0, 5000.0),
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

    // --- 6. SOCIAL MODULES (HEALTHCARE, EDUCATION, ENVIRONMENT, EVENTS, TRANSPORT, ANIMAL WELFARE) ---

    fun observePublicSocialPrograms(): Flow<List<SocialProgramRecord>> =
        observeQuery("socialPrograms", OperationType.LIST) {
            db.collection("socialPrograms")
                .whereEqualTo("restrictedPrivacy", false)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SocialProgramRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }

    fun observeMyRestrictedPrograms(userId: String): Flow<List<SocialProgramRecord>> =
        observeQuery("socialPrograms", OperationType.LIST) { uid ->
            check(uid == userId) { "User ID mismatch" }
            db.collection("socialPrograms")
                .whereEqualTo("creatorUid", uid)
                .whereEqualTo("restrictedPrivacy", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SocialProgramRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }

    suspend fun createSocialProgram(
        moduleType: String,
        subCategory: String,
        title: String,
        details: String,
        city: String,
        locationAddress: String,
        scheduleText: String,
        capacity: Long,
        restrictedPrivacy: Boolean,
        guardianConsentVerified: Boolean,
        expenseInr: Long
    ): Result<String> {
        var path = "socialPrograms"
        return try {
            val uid = requireUserId()
            val ref = db.collection("socialPrograms").document()
            path = ref.path
            ref.set(
                mapOf(
                    "creatorUid" to uid,
                    "orgId" to "ngo_01",
                    "orgName" to "NGO Connect India Partner",
                    "moduleType" to moduleType,
                    "subCategory" to subCategory.take(80),
                    "title" to title.trim().take(140),
                    "details" to details.trim().take(1200),
                    "city" to city.trim().ifBlank { "Bengaluru" }.take(80),
                    "locationAddress" to locationAddress.trim().take(200),
                    "scheduleText" to scheduleText.trim().take(120),
                    "capacity" to capacity.coerceIn(1L, 10000L),
                    "participantUids" to listOf(uid),
                    "restrictedPrivacy" to restrictedPrivacy,
                    "guardianConsentVerified" to guardianConsentVerified,
                    "expenseInr" to expenseInr.coerceIn(0L, 10000000L),
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun registerForSocialProgram(programId: String): Result<Unit> {
        val path = "socialPrograms/$programId"
        return try {
            val uid = requireUserId()
            db.collection("socialPrograms").document(programId).update(
                mapOf(
                    "participantUids" to FieldValue.arrayUnion(uid),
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

    // --- 7. COMMUNITY CHAT, ANNOUNCEMENTS & POLLS ---

    fun observeCommunityMessages(): Flow<List<CommunityMessageRecord>> =
        observeQuery("conversations", OperationType.LIST) {
            db.collection("conversations").snapshots().map { snap ->
                snap.toObjects(
                    CommunityMessageRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        }

    suspend fun postCommunityMessage(
        senderName: String,
        channel: String,
        messageText: String,
        languageCode: String,
        pollOptionA: String = "",
        pollOptionB: String = ""
    ): Result<String> {
        var path = "conversations"
        return try {
            val uid = requireUserId()
            val ref = db.collection("conversations").document()
            path = ref.path
            ref.set(
                mapOf(
                    "senderUid" to uid,
                    "senderName" to senderName.ifBlank { "Community Member" }.take(80),
                    "channel" to channel,
                    "messageText" to messageText.trim().take(1000),
                    "languageCode" to languageCode.take(8),
                    "pollOptionA" to pollOptionA.trim().take(120),
                    "pollOptionB" to pollOptionB.trim().take(120),
                    "pollVotesA" to 0L,
                    "pollVotesB" to 0L,
                    "voterUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun voteOnPoll(messageId: String, voteA: Boolean): Result<Unit> {
        val path = "conversations/$messageId"
        return try {
            val uid = requireUserId()
            val voteField = if (voteA) "pollVotesA" else "pollVotesB"
            db.collection("conversations").document(messageId).update(
                mapOf(
                    voteField to FieldValue.increment(1L),
                    "voterUids" to FieldValue.arrayUnion(uid),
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

    // --- 8. IMMUTABLE ADMIN AUDIT LOGS ---

    fun observeAuditLogsForAdmin(): Flow<List<AuditLogRecord>> =
        observeQuery("auditLogs", OperationType.LIST) {
            db.collection("auditLogs").snapshots().map { snap ->
                snap.toObjects(
                    AuditLogRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        }

    suspend fun appendAuditLog(
        actorEmail: String,
        roleKey: String,
        action: String,
        targetCollection: String,
        targetId: String,
        summary: String
    ): Result<Unit> {
        var path = "auditLogs"
        return try {
            val uid = requireUserId()
            val ref = db.collection("auditLogs").document()
            path = ref.path
            ref.set(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.take(120),
                    "roleKey" to roleKey.take(40),
                    "action" to action.take(80),
                    "targetCollection" to targetCollection.take(60),
                    "targetId" to targetId.take(128),
                    "summary" to summary.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
