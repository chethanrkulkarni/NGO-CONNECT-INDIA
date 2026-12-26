package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String
) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी"),
    KANNADA("kn", "Kannada", "ಕನ್ನಡ"),
    TAMIL("ta", "Tamil", "தமிழ்"),
    TELUGU("te", "Telugu", "తెలుగు"),
    MARATHI("mr", "Marathi", "मराठी"),
    BENGALI("bn", "Bengali", "বাংলা");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class TextSizeOption(
    val key: String,
    val label: String,
    val scaleFactor: Float
) {
    NORMAL("normal", "Normal", 1.0f),
    LARGE("large", "Large", 1.15f),
    EXTRA_LARGE("extra_large", "Very Large", 1.28f);

    companion object {
        fun fromKey(key: String): TextSizeOption =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class UserRole(val key: String, val label: String, val simpleDescription: String) {
    DONOR("donor", "Donor", "Give money or things like food, clothes, and books"),
    VOLUNTEER("volunteer", "Volunteer", "Give your time or skills near your home or online"),
    NGO("ngo", "NGO", "Manage your NGO page, needs, volunteers, and reports");

    companion object {
        fun fromKey(key: String): UserRole =
            entries.firstOrNull { it.key == key } ?: DONOR
    }
}

val ALL_CAUSES = listOf(
    "All",
    "Education",
    "Health",
    "Food",
    "Children",
    "Women",
    "Elders",
    "Animals",
    "Environment",
    "Disability",
    "Disaster",
    "Rural",
    "Farmers"
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Friend",
    val email: String = "",
    val phone: String = "",
    val city: String = "Bengaluru",
    val state: String = "Karnataka",
    val role: String = "donor",
    val interests: List<String> = listOf("Education", "Food"),
    val languageCode: String = "en",
    val textScaleLevel: String = "normal",
    val hideNameOnDonations: Boolean = false,
    val panNumber: String = "",
    val totalDonatedInr: Long = 0L,
    val volunteerHours: Long = 0L,
    val givingStreakDays: Long = 0L,
    val notifyUpdates: Boolean = true,
    val notifyTaxReminder: Boolean = true,
    val biometricLock: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedNgo(
    @DocumentId val id: String = "",
    val ngoId: String = "",
    val ngoName: String = "",
    val city: String = "",
    val state: String = "",
    val primaryCause: String = "",
    val trustScore: Long = 90L,
    val verifiedBadge: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NgoOrganization(
    @DocumentId val id: String = "",
    val ownerUserId: String = "",
    val name: String = "",
    val tagline: String = "",
    val description: String = "",
    val primaryCause: String = "Education",
    val causes: List<String> = emptyList(),
    val city: String = "",
    val district: String = "",
    val state: String = "",
    val pincode: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val registrationNumber: String = "",
    val darpanId: String = "",
    val panNumber: String = "",
    val has12A: Boolean = true,
    val has80G: Boolean = true,
    val hasFcra: Boolean = false,
    val yearStarted: Long = 2015L,
    val teamSize: Long = 15L,
    val peopleHelped: Long = 1000L,
    val trustScore: Long = 90L,
    val ratingAverage: Double = 4.6,
    val ratingCount: Long = 24L,
    val approvalStatus: String = "approved",
    val verifiedBadge: Boolean = true,
    val disasterRelief: Boolean = false,
    val bankVerified: Boolean = true,
    val urgentNeedTitle: String = "",
    val urgentNeedGoalInr: Long = 0L,
    val urgentNeedRaisedInr: Long = 0L,
    val monthlyNeeds: List<String> = emptyList(),
    val phone: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DonationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ngoId: String = "",
    val ngoName: String = "",
    val ngoCity: String = "",
    val donorDisplayName: String = "",
    val amountInr: Long = 0L,
    val currency: String = "INR",
    val frequency: String = "one_time",
    val paymentMethod: String = "UPI (GPay)",
    val donationType: String = "money",
    val goodsDetails: String = "",
    val anonymous: Boolean = false,
    val dedicatedTo: String = "",
    val receiptNumber: String = "",
    val tax80GEligible: Boolean = true,
    val status: String = "completed",
    val whereMoneyWentSummary: String = "85% direct field work, 10% supplies, 5% transport",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VolunteerOpportunity(
    @DocumentId val id: String = "",
    val ngoId: String = "",
    val ngoName: String = "",
    val ownerUserId: String = "",
    val title: String = "",
    val description: String = "",
    val cause: String = "Education",
    val skillNeeded: String = "Any",
    val city: String = "",
    val state: String = "",
    val scheduleText: String = "Saturday, 9 AM - 12 PM",
    val durationHours: Long = 3L,
    val remoteOnline: Boolean = false,
    val groupFriendly: Boolean = true,
    val spotsLeft: Long = 12L,
    val approvalStatus: String = "approved",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VolunteerApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val opportunityId: String = "",
    val ngoId: String = "",
    val ngoName: String = "",
    val opportunityTitle: String = "",
    val volunteerName: String = "",
    val skill: String = "Field Help",
    val hoursLogged: Long = 0L,
    val under18ParentConsent: Boolean = false,
    val status: String = "applied",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Campaign(
    @DocumentId val id: String = "",
    val ngoId: String = "",
    val ngoName: String = "",
    val ownerUserId: String = "",
    val title: String = "",
    val story: String = "",
    val cause: String = "Disaster",
    val city: String = "",
    val goalInr: Long = 100000L,
    val raisedInr: Long = 45000L,
    val urgent: Boolean = false,
    val disasterMode: Boolean = false,
    val endDateText: String = "31 Dec 2026",
    val approvalStatus: String = "approved",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GrievanceReport(
    @DocumentId val id: String = "",
    val reporterUserId: String = "",
    val targetNgoId: String = "",
    val targetNgoName: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class NgoReview(
    val id: String,
    val ngoId: String,
    val donorName: String,
    val verifiedDonor: Boolean,
    val stars: Int,
    val comment: String,
    val dateText: String
)

data class BloodDonorNeed(
    val id: String,
    val bloodGroup: String,
    val city: String,
    val hospitalOrNgo: String,
    val contactPhone: String,
    val urgentNote: String
)

data class HelplineItem(
    val name: String,
    val number: String,
    val description: String
)

data class CommunityNeedPoint(
    val id: String,
    val title: String,
    val type: String, // "Food Rescue", "Medical Camp", "Collection Point", "Legal Aid"
    val city: String,
    val address: String,
    val timing: String,
    val partnerNgo: String
)

data class DonationCartItem(
    val ngo: NgoOrganization,
    val amountInr: Long
)

data class PendingDonationDraft(
    val items: List<DonationCartItem> = emptyList(),
    val frequency: String = "one_time",
    val currency: String = "INR",
    val donationType: String = "money",
    val goodsCategory: String = "Food",
    val goodsDetails: String = "",
    val pickupAddress: String = "",
    val anonymous: Boolean = false,
    val dedicatedTo: String = "",
    val zeroPlatformFee: Boolean = true,
    val matchingSponsorApplied: Boolean = false,
    val causeNote: String = ""
)
