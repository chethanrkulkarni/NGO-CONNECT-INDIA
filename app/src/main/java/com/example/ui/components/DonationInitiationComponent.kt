package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DonationCurrency
import com.example.data.model.DonationFrequency
import com.example.data.model.DonationInitiationRequest
import com.example.data.model.DonationInitiationUiState
import com.example.data.model.NgoOrganization

/**
 * Reusable, accessible Material 3 UI component for initiating a donation to a selected NGO.
 *
 * Includes:
 * - Selected NGO summary with verified & 80G tax badges
 * - Dedicated donation amount input field with live validation
 * - Quick amount preset chips & giving frequency selector
 * - Plain-English impact preview & optional gift/anonymity controls
 * - Large, clear primary button emitting a validated [DonationInitiationRequest]
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InitiateDonationCard(
    selectedNgo: NgoOrganization,
    modifier: Modifier = Modifier,
    initialAmount: Long = 500L,
    isSubmitting: Boolean = false,
    onChangeNgoClick: (() -> Unit)? = null,
    onDonateGoodsOrCartClick: (() -> Unit)? = null,
    onInitiateDonation: (DonationInitiationRequest) -> Unit
) {
    var uiState by remember(selectedNgo.id) {
        mutableStateOf(
            DonationInitiationUiState(
                selectedNgo = selectedNgo,
                amountInput = initialAmount.coerceAtLeast(1L).toString(),
                isSubmitting = isSubmitting
            )
        )
    }
    var showOptionalDetails by remember { mutableStateOf(false) }

    val effectiveState = uiState.copy(
        selectedNgo = selectedNgo,
        isSubmitting = isSubmitting
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("initiate_donation_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Selected NGO Header Banner with soft green tonal gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerifiedBadgePill(
                                verified = selectedNgo.verifiedBadge,
                                text = if (selectedNgo.verifiedBadge) "Verified NGO" else "Pending Check"
                            )
                            if (selectedNgo.has80G) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Receipt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "80G Tax Save",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (onChangeNgoClick != null) {
                            OutlinedButton(
                                onClick = onChangeNgoClick,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("change_selected_ngo_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Change")
                            }
                        }
                    }

                    Text(
                        text = selectedNgo.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("selected_ngo_name")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${selectedNgo.city}, ${selectedNgo.state} • ${selectedNgo.primaryCause}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Donation Amount Section
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Enter Donation Amount",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        // Currency selector (INR / USD for NRIs)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DonationCurrency.entries.forEach { currencyOption ->
                                val selected = effectiveState.currency == currencyOption
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val defaultPreset = currencyOption.quickPresets.getOrElse(1) { 100L }
                                        uiState = uiState.copy(
                                            currency = currencyOption,
                                            amountInput = defaultPreset.toString()
                                        )
                                    },
                                    label = { Text("${currencyOption.symbol} ${currencyOption.code}") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("currency_chip_${currencyOption.code}")
                                )
                            }
                        }
                    }

                    // Primary Donation Amount Text Field
                    OutlinedTextField(
                        value = effectiveState.amountInput,
                        onValueChange = { raw ->
                            val digitsOnly = raw.filter { it.isDigit() }.take(8)
                            uiState = uiState.copy(amountInput = digitsOnly)
                        },
                        label = { Text("Donation Amount (${effectiveState.currency.code})") },
                        placeholder = { Text("e.g. 500") },
                        prefix = {
                            Text(
                                text = "${effectiveState.currency.symbol} ",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        isError = effectiveState.amountError != null,
                        supportingText = {
                            val err = effectiveState.amountError
                            if (err != null) {
                                Text(
                                    text = err,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("donation_amount_error")
                                )
                            } else {
                                Text(
                                    text = "Direct to verified NGO bank account • ₹0 platform fee",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Donation amount input field" }
                            .testTag("donation_amount_input")
                    )

                    // Quick Amount Preset Chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        effectiveState.currency.quickPresets.forEach { preset ->
                            val isSelected = effectiveState.parsedAmount == preset
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    uiState = uiState.copy(amountInput = preset.toString())
                                },
                                label = {
                                    Text(
                                        text = effectiveState.currency.format(preset),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("quick_amount_chip_$preset")
                            )
                        }
                    }
                }

                // Live Plain-English Impact Preview
                AnimatedVisibility(
                    visible = effectiveState.parsedAmount != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("donation_impact_preview")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolunteerActivism,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = effectiveState.impactSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Frequency Selection
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "How often would you like to give?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DonationFrequency.entries.forEach { freq ->
                            val isSelected = effectiveState.frequency == freq
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    val adjustedAmount = if (
                                        freq == DonationFrequency.DAILY &&
                                        effectiveState.currency == DonationCurrency.INR &&
                                        (effectiveState.parsedAmount ?: 0L) > 10L
                                    ) "5" else effectiveState.amountInput
                                    uiState = uiState.copy(
                                        frequency = freq,
                                        amountInput = adjustedAmount
                                    )
                                },
                                label = { Text(freq.label) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("frequency_chip_${freq.key}")
                            )
                        }
                    }
                }

                // Collapsible Optional Details (keeps screen simple & uncluttered)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showOptionalDetails = !showOptionalDetails }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("toggle_optional_donation_details"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Optional: Anonymous gift or dedication",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(
                                imageVector = if (showOptionalDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showOptionalDetails) "Hide options" else "Show options"
                            )
                        }

                        AnimatedVisibility(visible = showOptionalDetails) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Donate Anonymously",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Hide your name from public donor wall",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = effectiveState.anonymous,
                                        onCheckedChange = { uiState = uiState.copy(anonymous = it) },
                                        modifier = Modifier.testTag("anonymous_donation_switch")
                                    )
                                }

                                OutlinedTextField(
                                    value = effectiveState.dedicatedTo,
                                    onValueChange = { uiState = uiState.copy(dedicatedTo = it.take(120)) },
                                    label = { Text("In someone's name (Birthday / Memory)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dedicated_to_input")
                                )

                                OutlinedTextField(
                                    value = effectiveState.noteToNgo,
                                    onValueChange = { uiState = uiState.copy(noteToNgo = it.take(200)) },
                                    label = { Text("Short note to NGO (Optional)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("note_to_ngo_input")
                                )
                            }
                        }
                    }
                }

                // Primary Action Button: Initiate Donation
                val validAmt = effectiveState.parsedAmount
                val buttonLabel = if (validAmt != null) {
                    "Continue to Pay ${effectiveState.currency.format(validAmt)}"
                } else {
                    "Enter Valid Amount to Continue"
                }

                Button(
                    onClick = {
                        effectiveState.toRequestOrNull()?.let(onInitiateDonation)
                    },
                    enabled = effectiveState.canSubmit,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("initiate_donation_submit_button")
                ) {
                    if (effectiveState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = buttonLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (onDonateGoodsOrCartClick != null) {
                    OutlinedButton(
                        onClick = onDonateGoodsOrCartClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_full_donate_options_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Donate Goods or Split Across NGOs")
                    }
                }
            }
        }
    }
}

/**
 * ModalBottomSheet wrapper that lets users initiate a donation directly from an NGO's detail page
 * without leaving context. Respects system navigation bar insets safely.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InitiateDonationBottomSheet(
    selectedNgo: NgoOrganization,
    onDismiss: () -> Unit,
    onInitiateDonation: (DonationInitiationRequest) -> Unit,
    onDonateGoodsOrCartClick: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Start Your Donation",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )
            InitiateDonationCard(
                selectedNgo = selectedNgo,
                onDonateGoodsOrCartClick = onDonateGoodsOrCartClick,
                onInitiateDonation = onInitiateDonation
            )
        }
    }
}
