package com.example.ui.components

import com.example.data.model.NgoOrganization
import kotlin.math.roundToLong

/**
 * Five user-friendly giving structures displayed on the flagship Donate screen.
 * Each maps cleanly onto Firestore's validated donationType ('money' | 'goods')
 * and frequency ('one_time' | 'monthly' | 'weekly' | 'daily').
 */
enum class DonationStructureMode(
    val key: String,
    val title: String,
    val shortHint: String,
    val isGoods: Boolean = false
) {
    ONE_TIME("one_time", "One-Time", "Single gift"),
    MONTHLY("monthly", "Monthly", "Auto-give"),
    SPONSOR("sponsor", "Sponsor", "Full kit"),
    OCCASION("occasion", "Occasion", "Tribute card"),
    GOODS("goods", "Goods", "In-kind", isGoods = true)
}

data class ImpactTier(
    val amountInr: Long,
    val title: String,
    val detail: String,
    val badge: String = ""
)

data class SponsorshipPackage(
    val id: String,
    val title: String,
    val description: String,
    val monthlyInr: Long,
    val oneTimeInr: Long,
    val impactLine: String,
    val causeMatch: String
)

data class DonationOccasion(
    val key: String,
    val label: String,
    val cardHeadline: String
)

data class TransparencySplit(
    val directFieldInr: Long,
    val logisticsInr: Long,
    val auditComplianceInr: Long
)

data class TaxEstimate80G(
    val deductibleInr: Long,
    val estimatedSavingInr: Long,
    val slabPercent: Int = 30
)

object DonateStructureCatalog {

    val occasions = listOf(
        DonationOccasion("birthday", "Birthday", "In celebration of a Birthday"),
        DonationOccasion("anniversary", "Anniversary", "In honour of an Anniversary"),
        DonationOccasion("festival", "Festival / Diwali", "Sharing Festival Joy"),
        DonationOccasion("memory", "In Memory", "In loving memory of"),
        DonationOccasion("thank_you", "Thank You", "With gratitude for")
    )

    val sponsorshipPackages = listOf(
        SponsorshipPackage(
            id = "sponsor_meal",
            title = "Sponsor a Meal",
            description = "Warm nutritious community meals cooked fresh for families.",
            monthlyInr = 750L,
            oneTimeInr = 500L,
            impactLine = "Covers ~20–30 warm meals",
            causeMatch = "Food"
        ),
        SponsorshipPackage(
            id = "sponsor_child",
            title = "Sponsor a Child",
            description = "Tuition support, books, uniforms, and mentorship.",
            monthlyInr = 1000L,
            oneTimeInr = 2500L,
            impactLine = "Supports 1 child's learning essentials",
            causeMatch = "Education"
        ),
        SponsorshipPackage(
            id = "sponsor_education",
            title = "School & Book Kit",
            description = "Notebooks, backpack, stationery, and exam guides.",
            monthlyInr = 500L,
            oneTimeInr = 1200L,
            impactLine = "Equips 2 students for the term",
            causeMatch = "Education"
        ),
        SponsorshipPackage(
            id = "sponsor_medical",
            title = "Medical Aid Pack",
            description = "Essential medicines, health checkups, and first-aid care.",
            monthlyInr = 1000L,
            oneTimeInr = 1500L,
            impactLine = "Supports ~10 free patient checkups",
            causeMatch = "Health"
        ),
        SponsorshipPackage(
            id = "sponsor_shelter",
            title = "Emergency Relief Kit",
            description = "Dry rations, clean water, tarpaulin, and hygiene pack.",
            monthlyInr = 1500L,
            oneTimeInr = 2500L,
            impactLine = "Helps 1 displaced family for 2 weeks",
            causeMatch = "Disaster"
        ),
        SponsorshipPackage(
            id = "sponsor_animal",
            title = "Animal Care & Feed",
            description = "Daily feeding, first-aid, and vaccination for rescues.",
            monthlyInr = 600L,
            oneTimeInr = 800L,
            impactLine = "Cares for rescued animals for a month",
            causeMatch = "Animals"
        )
    )

    fun impactTiersForCause(cause: String): List<ImpactTier> {
        return when (cause.lowercase()) {
            "food" -> listOf(
                ImpactTier(100L, "4 Meals", "Feeds a family one meal"),
                ImpactTier(500L, "20 Meals", "Hot kitchen lunch drive", "Popular"),
                ImpactTier(1000L, "Ration Pack", "Dry grains for 10 days"),
                ImpactTier(2500L, "Monthly Kit", "Groceries for 1 household"),
                ImpactTier(5000L, "Community Feast", "Serves ~200 warm plates")
            )
            "education", "children" -> listOf(
                ImpactTier(100L, "Notebooks", "Pencils & writing pads"),
                ImpactTier(500L, "Study Kit", "Books & geometry set", "Popular"),
                ImpactTier(1000L, "School Bag", "Full term essentials"),
                ImpactTier(2500L, "Tuition Care", "1 child for a quarter"),
                ImpactTier(5000L, "Smart Class", "Shared digital learning aid")
            )
            "health", "disability" -> listOf(
                ImpactTier(100L, "First Aid", "Basic bandages & ORS"),
                ImpactTier(500L, "Medicines", "Essential clinic drugs", "Popular"),
                ImpactTier(1000L, "Health Camp", "Free checkups for ~6"),
                ImpactTier(2500L, "Assistive Aid", "Support mobility care"),
                ImpactTier(5000L, "Medical Fund", "Supports urgent treatment")
            )
            "environment" -> listOf(
                ImpactTier(100L, "2 Saplings", "Native tree planting"),
                ImpactTier(500L, "10 Trees", "With 1-year watering", "Popular"),
                ImpactTier(1000L, "Cleanup Kit", "Gloves, bags & tools"),
                ImpactTier(2500L, "Mini Grove", "50 urban saplings"),
                ImpactTier(5000L, "Water Care", "Supports rainwater upkeep")
            )
            "animals" -> listOf(
                ImpactTier(100L, "3 Meals", "Feeds stray dogs/cats"),
                ImpactTier(500L, "Vaccination", "Anti-rabies care", "Popular"),
                ImpactTier(1000L, "Rescue Feed", "Weekly shelter meals"),
                ImpactTier(2500L, "Vet Treatment", "Wound care & medicine"),
                ImpactTier(5000L, "Shelter Care", "Supports rescue recovery")
            )
            else -> listOf(
                ImpactTier(100L, "Quick Help", "Immediate local support"),
                ImpactTier(500L, "Relief Pack", "Hygiene & food items", "Popular"),
                ImpactTier(1000L, "Family Aid", "1 week essentials"),
                ImpactTier(2500L, "Shelter Kit", "Blankets & dry rations"),
                ImpactTier(5000L, "High Impact", "Funds full field drive")
            )
        }
    }

    fun splitTransparencyAmounts(amountInr: Long): TransparencySplit {
        val safeAmount = amountInr.coerceAtLeast(0L)
        val field = (safeAmount * 0.85).roundToLong()
        val logistics = (safeAmount * 0.10).roundToLong()
        val audit = (safeAmount - field - logistics).coerceAtLeast(0L)
        return TransparencySplit(
            directFieldInr = field,
            logisticsInr = logistics,
            auditComplianceInr = audit
        )
    }

    /**
     * Illustrative Section 80G tax benefit estimate (50% deduction at 30% bracket).
     * Returns null when the NGO is not confirmed 80G-eligible or for goods donations.
     */
    fun estimated80GTaxSaving(
        amountInr: Long,
        currency: String,
        has80G: Boolean,
        isMoney: Boolean
    ): TaxEstimate80G? {
        if (!isMoney || !has80G || currency != "INR" || amountInr <= 0L) return null
        val deductible = (amountInr * 0.5).roundToLong()
        val saving = (deductible * 0.3).roundToLong()
        return TaxEstimate80G(deductibleInr = deductible, estimatedSavingInr = saving, slabPercent = 30)
    }

    /**
     * Suggests whether a clicked NGO monthly need maps better to goods or money.
     */
    fun suggestedGoodsCategoryForNeed(needText: String): String? {
        val n = needText.lowercase()
        return when {
            "rice" in n || "grocery" in n || "ration" in n -> "Grocery Donation"
            "food" in n || "meal" in n -> "Food Donation"
            "book" in n || "stationery" in n || "notebook" in n -> "Book Donation"
            "cloth" in n || "uniform" in n -> "Clothes Donation"
            "blanket" in n -> "Blanket Donation"
            "water" in n -> "Drinking Water"
            "med" in n || "oxygen" in n || "kit" in n -> "Medical Equipment"
            "laptop" in n || "computer" in n || "tablet" in n -> "Computer Donation"
            else -> null
        }
    }

    fun initialModeForDraft(donationType: String, frequency: String, causeNote: String): DonationStructureMode {
        return when {
            donationType == "goods" -> DonationStructureMode.GOODS
            causeNote.startsWith("Sponsor:", ignoreCase = true) -> DonationStructureMode.SPONSOR
            causeNote.startsWith("Occasion:", ignoreCase = true) -> DonationStructureMode.OCCASION
            frequency == "monthly" || frequency == "weekly" || frequency == "daily" -> DonationStructureMode.MONTHLY
            else -> DonationStructureMode.ONE_TIME
        }
    }

    fun filterNgosForPicker(
        ngos: List<NgoOrganization>,
        query: String,
        filterKey: String,
        isDirectoryFn: (String) -> Boolean
    ): List<NgoOrganization> {
        val q = query.trim().lowercase()
        return ngos.filter { ngo ->
            val filterOk = when (filterKey) {
                "Verified 80G" -> ngo.verifiedBadge && ngo.has80G && !isDirectoryFn(ngo.id)
                "Karnataka" -> ngo.state.equals("Karnataka", ignoreCase = true)
                "Disaster" -> ngo.disasterRelief || ngo.primaryCause.equals("Disaster", ignoreCase = true)
                "KA Directory" -> isDirectoryFn(ngo.id)
                else -> true
            }
            val queryOk = q.isEmpty() ||
                ngo.name.lowercase().contains(q) ||
                ngo.city.lowercase().contains(q) ||
                ngo.district.lowercase().contains(q) ||
                ngo.state.lowercase().contains(q) ||
                ngo.primaryCause.lowercase().contains(q)
            filterOk && queryOk
        }
    }
}
