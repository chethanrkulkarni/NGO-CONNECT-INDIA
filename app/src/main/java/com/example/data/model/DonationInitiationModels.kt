package com.example.data.model

/**
 * Supported donation frequencies for initiating a contribution to a selected NGO.
 */
enum class DonationFrequency(
    val key: String,
    val label: String,
    val shortHint: String
) {
    ONE_TIME("one_time", "One-time", "Single gift today"),
    MONTHLY("monthly", "Monthly", "Auto-give every month"),
    WEEKLY("weekly", "Weekly", "Small gift every week"),
    DAILY("daily", "Daily", "Micro-giving (₹1–₹10)");

    companion object {
        fun fromKey(key: String): DonationFrequency =
            entries.firstOrNull { it.key == key } ?: ONE_TIME
    }
}

/**
 * Supported currencies for initiating a donation (Indian Rupees or NRI USD).
 */
enum class DonationCurrency(
    val code: String,
    val symbol: String,
    val minAmount: Long,
    val maxAmount: Long,
    val quickPresets: List<Long>
) {
    INR(
        code = "INR",
        symbol = "₹",
        minAmount = 1L,
        maxAmount = 10_000_000L,
        quickPresets = listOf(50L, 100L, 500L, 1000L, 2500L)
    ),
    USD(
        code = "USD",
        symbol = "$",
        minAmount = 1L,
        maxAmount = 100_000L,
        quickPresets = listOf(5L, 10L, 25L, 50L, 100L)
    );

    fun format(amount: Long): String = "$symbol$amount"

    companion object {
        fun fromCode(code: String): DonationCurrency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INR
    }
}

/**
 * Validation result for user-entered donation amounts.
 */
sealed interface DonationAmountValidation {
    data class Valid(val amount: Long) : DonationAmountValidation
    data class Invalid(val message: String) : DonationAmountValidation
}

/**
 * Pure validator for donation initiation inputs using plain, friendly English messages.
 */
object DonationInitiationValidator {
    fun validateAmount(
        rawInput: String,
        currency: DonationCurrency = DonationCurrency.INR
    ): DonationAmountValidation {
        val cleaned = rawInput.trim()
        if (cleaned.isEmpty()) {
            return DonationAmountValidation.Invalid("Please enter a donation amount.")
        }
        val parsed = cleaned.toLongOrNull()
            ?: return DonationAmountValidation.Invalid("Please enter numbers only.")
        if (parsed < currency.minAmount) {
            return DonationAmountValidation.Invalid(
                "Minimum donation is ${currency.format(currency.minAmount)}."
            )
        }
        if (parsed > currency.maxAmount) {
            return DonationAmountValidation.Invalid(
                "Maximum single online donation is ${currency.format(currency.maxAmount)}."
            )
        }
        return DonationAmountValidation.Valid(parsed)
    }

    fun impactMessageFor(
        amount: Long,
        currency: DonationCurrency,
        cause: String
    ): String {
        val approxInr = if (currency == DonationCurrency.USD) amount * 84L else amount
        if (approxInr <= 0L) return "Every small gift helps people directly."
        return when (cause.lowercase()) {
            "food" -> {
                val meals = (approxInr / 25L).coerceAtLeast(1L)
                "Can help provide about $meals warm meal${if (meals > 1) "s" else ""}."
            }
            "education", "children" -> {
                val kits = (approxInr / 100L).coerceAtLeast(1L)
                if (approxInr < 100L) "Helps buy notebooks and pencils for a child."
                else "Can support $kits school book kit${if (kits > 1) "s" else ""} for children."
            }
            "health", "disability" -> {
                if (approxInr < 150L) "Helps cover basic medicines for a patient."
                else "Can support ${(approxInr / 150L).coerceAtLeast(1L)} free health checkup(s)."
            }
            "environment" -> {
                val trees = (approxInr / 50L).coerceAtLeast(1L)
                "Can help plant and care for $trees native tree${if (trees > 1) "s" else ""}."
            }
            "animals" -> {
                val feeds = (approxInr / 40L).coerceAtLeast(1L)
                "Can help feed and care for $feeds rescued animal${if (feeds > 1) "s" else ""}."
            }
            else -> "100% of your gift goes straight to verified field work."
        }
    }
}

/**
 * Immutable data model representing a user-initiated donation to a selected NGO.
 */
data class DonationInitiationRequest(
    val ngoId: String,
    val ngoName: String,
    val ngoCity: String,
    val ngoState: String,
    val ngoPrimaryCause: String,
    val ngoVerified: Boolean,
    val tax80GEligible: Boolean,
    val amount: Long,
    val currency: DonationCurrency = DonationCurrency.INR,
    val frequency: DonationFrequency = DonationFrequency.ONE_TIME,
    val anonymous: Boolean = false,
    val dedicatedTo: String = "",
    val noteToNgo: String = "",
    val zeroPlatformFee: Boolean = true,
    val initiatedAtMillis: Long = System.currentTimeMillis()
) {
    /**
     * Converts this donation initiation payload into a PendingDonationDraft for payment checkout.
     */
    fun toPendingDonationDraft(ngo: NgoOrganization): PendingDonationDraft =
        PendingDonationDraft(
            items = listOf(DonationCartItem(ngo = ngo, amountInr = amount)),
            frequency = frequency.key,
            currency = currency.code,
            donationType = "money",
            anonymous = anonymous,
            dedicatedTo = dedicatedTo.trim(),
            zeroPlatformFee = zeroPlatformFee,
            causeNote = noteToNgo.trim()
        )
}

/**
 * UI state holder for the donation initiation form component.
 */
data class DonationInitiationUiState(
    val selectedNgo: NgoOrganization,
    val amountInput: String = "500",
    val currency: DonationCurrency = DonationCurrency.INR,
    val frequency: DonationFrequency = DonationFrequency.ONE_TIME,
    val anonymous: Boolean = false,
    val dedicatedTo: String = "",
    val noteToNgo: String = "",
    val zeroPlatformFee: Boolean = true,
    val isSubmitting: Boolean = false
) {
    val validation: DonationAmountValidation
        get() = DonationInitiationValidator.validateAmount(amountInput, currency)

    val parsedAmount: Long?
        get() = (validation as? DonationAmountValidation.Valid)?.amount

    val amountError: String?
        get() = (validation as? DonationAmountValidation.Invalid)?.message

    val canSubmit: Boolean
        get() = !isSubmitting && parsedAmount != null

    val impactSummary: String
        get() = DonationInitiationValidator.impactMessageFor(
            amount = parsedAmount ?: 0L,
            currency = currency,
            cause = selectedNgo.primaryCause
        )

    fun toRequestOrNull(): DonationInitiationRequest? {
        val validAmount = parsedAmount ?: return null
        return DonationInitiationRequest(
            ngoId = selectedNgo.id,
            ngoName = selectedNgo.name,
            ngoCity = selectedNgo.city,
            ngoState = selectedNgo.state,
            ngoPrimaryCause = selectedNgo.primaryCause,
            ngoVerified = selectedNgo.verifiedBadge,
            tax80GEligible = selectedNgo.has80G,
            amount = validAmount,
            currency = currency,
            frequency = frequency,
            anonymous = anonymous,
            dedicatedTo = dedicatedTo.trim(),
            noteToNgo = noteToNgo.trim(),
            zeroPlatformFee = zeroPlatformFee
        )
    }
}
