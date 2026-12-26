package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Complete 13-role RBAC permission system for NGO Connect India Super App.
 * Server-side enforcement in firestore.rules + UI capability gating.
 */
enum class PlatformRole(
    val key: String,
    val label: String,
    val scopeDescription: String,
    val requiresAdminGrant: Boolean
) {
    SUPER_ADMIN("super_admin", "Super Admin", "Full platform governance, verification, audit logs, and policy enforcement", true),
    NGO_ADMIN("ngo_admin", "NGO Admin", "Manage own verified NGO profile, branches, campaigns, and teams", true),
    BRANCH_MANAGER("branch_manager", "Branch Manager", "Manage local branch facilities, daily shifts, and volunteer attendance", true),
    VOLUNTEER_COORDINATOR("volunteer_coordinator", "Volunteer Coordinator", "Approve volunteer applications, assign tasks, and verify attendance", true),
    EMERGENCY_COORDINATOR("emergency_coordinator", "Emergency Coordinator", "Coordinate disaster response, shelters, and certified rescue deployments", true),
    MEDICAL_COORDINATOR("medical_coordinator", "Medical Coordinator", "Manage medical camps, verified blood requests, and restricted health logs", true),
    KITCHEN_MANAGER("kitchen_manager", "Kitchen Manager", "Manage community kitchen schedules, meal tokens, and grocery inventory", true),
    INVENTORY_MANAGER("inventory_manager", "Inventory Manager", "Track relief materials, groceries, expiry alerts, and medicine stock", true),
    FINANCE_MANAGER("finance_manager", "Finance Manager", "Audit donations, 80G receipts, expenses, and payment gateway reconciliation", true),
    VOLUNTEER("volunteer", "Volunteer", "Join NGO activities, check in via QR, log hours, and earn certificates", false),
    DONOR("donor", "Donor", "Donate funds, meals, goods, sponsor causes, and track 80G impact", false),
    BENEFICIARY("beneficiary", "Beneficiary", "Submit confidential help requests and track assistance workflow", false),
    PUBLIC_USER("public_user", "Public User", "Browse verified NGOs, emergency shelters, camps, and public events", false);

    val canAccessAdminDashboard: Boolean
        get() = this in setOf(
            SUPER_ADMIN, NGO_ADMIN, BRANCH_MANAGER, VOLUNTEER_COORDINATOR,
            EMERGENCY_COORDINATOR, MEDICAL_COORDINATOR, KITCHEN_MANAGER,
            INVENTORY_MANAGER, FINANCE_MANAGER
        )

    val canVerifyHazardousRescue: Boolean
        get() = this == SUPER_ADMIN || this == EMERGENCY_COORDINATOR

    val canManageConfidentialHelpRequests: Boolean
        get() = this in setOf(SUPER_ADMIN, NGO_ADMIN, VOLUNTEER_COORDINATOR, EMERGENCY_COORDINATOR)

    val canAccessRestrictedMedicalRecords: Boolean
        get() = this == SUPER_ADMIN || this == MEDICAL_COORDINATOR

    companion object {
        fun fromKey(key: String?): PlatformRole =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PUBLIC_USER
    }
}

val FACILITY_CATEGORIES = listOf(
    "Community Kitchen",
    "Cooking Activities",
    "Food Serving",
    "Food Packing",
    "Washing Clothes",
    "Drying & Folding Clothes",
    "Cleaning Rooms",
    "Cleaning Bathrooms",
    "Cleaning Public Areas",
    "Accommodation Management",
    "Bed & Room Allocation",
    "Grocery Storage",
    "Drinking Water Management",
    "Medical Room",
    "Clothing Distribution Centre",
    "Gardening",
    "Library Management",
    "Computer Centre",
    "Childcare Support",
    "Senior Citizen Care",
    "Maintenance Requests"
)

val EMERGENCY_CATEGORIES = listOf(
    "Floods",
    "Heavy Rainfall",
    "Landslides",
    "Earthquakes",
    "Cyclones",
    "Fire Accidents",
    "Road Accidents",
    "Medical Emergencies",
    "Missing Persons",
    "Stranded People",
    "Food Shortages",
    "Animal Rescue"
)

val EMERGENCY_VOLUNTEER_SKILLS = listOf(
    "Rescue-trained volunteer",
    "Food preparation",
    "Food distribution",
    "Medical assistance",
    "First aid",
    "Transportation",
    "Shelter management",
    "Clothes distribution",
    "Relief material collection",
    "Cleaning and rehabilitation"
)

val PUBLIC_HELP_CATEGORIES = listOf(
    "Food",
    "Drinking Water",
    "Clothes",
    "Shelter",
    "Medical Assistance",
    "Education",
    "School Fees",
    "Books",
    "Employment Assistance",
    "Transportation",
    "Elderly Care",
    "Disability Support",
    "Emergency Rescue",
    "Grocery Assistance",
    "Sanitation",
    "Other Social Assistance"
)

val HELP_REQUEST_WORKFLOW_STAGES = listOf(
    "submitted" to "Submitted",
    "under_review" to "Under Review",
    "approved" to "Approved",
    "volunteer_assigned" to "Volunteer Assigned",
    "in_progress" to "In Progress",
    "completed" to "Completed"
)

val EXTENDED_DONATION_TYPES = listOf(
    "Money Donation",
    "Food Donation",
    "Clothes Donation",
    "Book Donation",
    "Grocery Donation",
    "Medical Equipment",
    "Computer Donation",
    "Furniture Donation",
    "Blanket Donation",
    "Drinking Water",
    "Blood Donation Pledge",
    "Vehicle Donation",
    "Sponsor a Child",
    "Sponsor a Meal",
    "Sponsor Education",
    "Sponsor Medical Aid"
)

enum class SocialModuleType(val key: String, val label: String, val subCategories: List<String>) {
    HEALTHCARE(
        "healthcare", "Healthcare",
        listOf("Free Medical Camp", "Doctor Registration", "Nurse Registration", "Verified Blood Request", "Eye Camp", "Dental Camp", "Medicine Inventory", "First-Aid Training", "Hospital Assistance")
    ),
    EDUCATION(
        "education", "Education & Child Dev",
        listOf("Free Tuition", "Volunteer Teacher", "Computer Education", "Spoken English", "Kannada Classes", "Yoga Classes", "Sports Training", "Scholarship Assistance", "Book Distribution", "Career Mentorship")
    ),
    ENVIRONMENT(
        "environment", "Environment",
        listOf("Tree Plantation", "Adopt a Tree", "Lake Cleaning", "Road Cleaning", "Waste Collection", "Plastic-Free Campaign", "Recycling Drive", "E-Waste Collection", "Rainwater Harvesting", "Clean Village")
    ),
    EVENTS(
        "events", "Events & Programmes",
        listOf("Community Drive", "Awareness Workshop", "Fundraiser Event", "Volunteer Orientation", "Public Announcement")
    ),
    TRANSPORT(
        "transport", "Transport & Logistics",
        listOf("NGO Vehicle", "Volunteer Driver", "Food Delivery", "Medicine Delivery", "Relief Transport", "Vehicle Maintenance")
    ),
    ANIMAL_WELFARE(
        "animal_welfare", "Animal Welfare",
        listOf("Stray Animal Rescue", "Injured Animal Report", "Animal Feeding", "Animal Shelter", "Veterinary Registration", "Pet Adoption", "Vaccination Camp", "Lost & Found Pet")
    );

    companion object {
        fun fromKey(key: String): SocialModuleType =
            entries.firstOrNull { it.key == key } ?: EVENTS
    }
}

@Keep
@IgnoreExtraProperties
data class VolunteerProfileRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val volunteerCode: String = "",
    val city: String = "Bengaluru",
    val skills: List<String> = emptyList(),
    val experienceYears: Long = 0L,
    val availabilityDays: List<String> = listOf("Saturday", "Sunday"),
    val emergencyAvailable: Boolean = false,
    val rescueTrainedVerified: Boolean = false,
    val hoursLogged: Long = 0L,
    val completedTasksCount: Long = 0L,
    val badgeTier: String = "Bronze", // Bronze, Silver, Gold
    val badges: List<String> = listOf("Verified Member"),
    val activeCheckInTask: String = "",
    val orgId: String = "ngo_01",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FacilityActivityRecord(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val orgId: String = "ngo_01",
    val orgName: String = "NGO Connect India Partner",
    val facilityCategory: String = "Community Kitchen",
    val title: String = "",
    val description: String = "",
    val scheduleDateTime: String = "",
    val volunteersRequired: Long = 5L,
    val registeredUids: List<String> = emptyList(),
    val taskStatus: String = "scheduled", // scheduled, in_progress, completed
    val coordinatorApproved: Boolean = false,
    val completionNote: String = "",
    val photoAttachedName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmergencyIncidentRecord(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val category: String = "Floods",
    val title: String = "",
    val description: String = "",
    val city: String = "Bengaluru",
    val address: String = "",
    val locationConsentGranted: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val severity: String = "high", // medium, high, critical
    val sosTriggered: Boolean = false,
    val hazardousRescueRequired: Boolean = false,
    val reliefRequirements: String = "",
    val shelterLocation: String = "",
    val vehicleNeeded: Boolean = false,
    val status: String = "reported", // reported, verified, deployed, resolved
    val assignedResponderUids: List<String> = emptyList(),
    val photoRefName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmergencyVolunteerReg(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val city: String = "Bengaluru",
    val phone: String = "",
    val selectedSkills: List<String> = emptyList(),
    val rescueTrainingCertInfo: String = "",
    val availabilityActive: Boolean = true,
    val verificationStatus: String = "pending", // pending, verified_support, verified_rescue
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicHelpRequestRecord(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val contactPhone: String = "",
    val category: String = "Food",
    val city: String = "Bengaluru",
    val description: String = "",
    val confidentialNotes: String = "",
    val urgency: String = "normal", // normal, urgent, critical
    val workflowStatus: String = "submitted", // submitted, under_review, approved, volunteer_assigned, in_progress, completed
    val coordinatorNote: String = "",
    val assignedVolunteerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KitchenScheduleRecord(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val orgId: String = "ngo_01",
    val orgName: String = "Community Kitchen",
    val mealType: String = "Lunch", // Breakfast, Lunch, Dinner
    val scheduleDate: String = "",
    val menuSummary: String = "",
    val plannedServings: Long = 200L,
    val peopleServed: Long = 0L,
    val groceryStockNotes: String = "",
    val expiryAlertNote: String = "",
    val wastageKg: Double = 0.0,
    val expenseInr: Long = 0L,
    val cookVolunteerUids: List<String> = emptyList(),
    val mealTokenCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialProgramRecord(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val orgId: String = "ngo_01",
    val orgName: String = "NGO Connect Partner",
    val moduleType: String = "events", // healthcare, education, environment, events, transport, animal_welfare
    val subCategory: String = "",
    val title: String = "",
    val details: String = "",
    val city: String = "Bengaluru",
    val locationAddress: String = "",
    val scheduleText: String = "",
    val capacity: Long = 50L,
    val participantUids: List<String> = emptyList(),
    val restrictedPrivacy: Boolean = false, // True for personal medical/child protection records
    val guardianConsentVerified: Boolean = false,
    val expenseInr: Long = 0L,
    val status: String = "active", // active, in_progress, completed
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityMessageRecord(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val channel: String = "general", // general, announcements, emergency_broadcast, volunteer_teams, polls
    val messageText: String = "",
    val languageCode: String = "en",
    val pollOptionA: String = "",
    val pollOptionB: String = "",
    val pollVotesA: Long = 0L,
    val pollVotesB: Long = 0L,
    val voterUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogRecord(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val roleKey: String = "super_admin",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PaymentGatewaySecurityStatus(
    val gatewayName: String = "Razorpay / Cashfree / Stripe (Server-Side Verification)",
    val serverWebhookConfigured: Boolean = false,
    val verificationPolicy: String = "Payments are NEVER trusted from the Android client alone. Production charges must create an order on a Cloud Function / Cloud Run backend and verify the signed gateway webhook before issuing final 80G tax receipts.",
    val requiredBackendSecrets: List<String> = listOf(
        "RAZORPAY_KEY_ID & RAZORPAY_KEY_SECRET (in Cloud Functions Secret Manager)",
        "RAZORPAY_WEBHOOK_SECRET (for HMAC-SHA256 signature verification)",
        "HTTPS Cloud Function endpoint: /verifyDonationPayment"
    )
)
