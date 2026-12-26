package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DonationCartItem
import com.example.data.model.DonationRecord
import com.example.data.model.EXTENDED_DONATION_TYPES
import com.example.data.model.NgoOrganization
import com.example.data.model.PendingDonationDraft
import com.example.data.seed.AppStrings
import com.example.data.seed.KarnatakaNgoDirectoryData
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.DonateHeroBanner
import com.example.ui.components.DonateStructureCatalog
import com.example.ui.components.DonationNgoPickerDialog
import com.example.ui.components.DonationStructureMode
import com.example.ui.components.DonationStructureSelector
import com.example.ui.components.ImpactBreakdownCard
import com.example.ui.components.ScreenHelpButton
import com.example.ui.components.TributeCardPreview
import com.example.ui.components.VerifiedBadgePill
import com.example.ui.components.VerifiedNgoSelectorCard
import com.example.ui.components.formatIndianNumber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DonateScreen(
    strings: AppStrings,
    allNgos: List<NgoOrganization>,
    cartItems: List<DonationCartItem>,
    initialDraft: PendingDonationDraft,
    onAddToCart: (NgoOrganization, Long) -> Unit,
    onRemoveFromCart: (String) -> Unit,
    onProceedToPayment: (PendingDonationDraft) -> Unit
) {
    var selectedNgo by remember(initialDraft, allNgos) {
        mutableStateOf(initialDraft.items.firstOrNull()?.ngo ?: allNgos.first())
    }
    var showNgoPicker by remember { mutableStateOf(false) }

    var activeMode by remember(initialDraft) {
        mutableStateOf(
            DonateStructureCatalog.initialModeForDraft(
                donationType = initialDraft.donationType,
                frequency = initialDraft.frequency,
                causeNote = initialDraft.causeNote
            )
        )
    }
    var amountText by remember(initialDraft) {
        mutableStateOf((initialDraft.items.firstOrNull()?.amountInr ?: 500L).toString())
    }
    var recurringFrequency by remember(initialDraft) {
        mutableStateOf(
            if (initialDraft.frequency in listOf("monthly", "weekly", "daily")) initialDraft.frequency
            else "monthly"
        )
    }
    var sponsorRecurring by remember { mutableStateOf(true) }
    var selectedPackageId by remember { mutableStateOf(DonateStructureCatalog.sponsorshipPackages.first().id) }
    var selectedOccasionKey by remember { mutableStateOf(DonateStructureCatalog.occasions.first().key) }
    var currency by remember { mutableStateOf(initialDraft.currency) }

    // Goods / In-kind options
    var goodsCategory by remember { mutableStateOf(initialDraft.goodsCategory) }
    var goodsQuantity by remember { mutableIntStateOf(1) }
    var goodsDetails by remember { mutableStateOf(initialDraft.goodsDetails) }
    var deliveryMode by remember { mutableStateOf("pickup") } // "pickup" or "dropoff"
    var preferredSlot by remember { mutableStateOf("Tomorrow Morning") }
    var pickupAddress by remember { mutableStateOf(initialDraft.pickupAddress) }

    // Personalization & donor comfort
    var dedicatedTo by remember { mutableStateOf(initialDraft.dedicatedTo) }
    var donorNote by remember { mutableStateOf(initialDraft.causeNote) }
    var anonymous by remember { mutableStateOf(initialDraft.anonymous) }
    var zeroFee by remember { mutableStateOf(initialDraft.zeroPlatformFee) }
    var csrMatch by remember { mutableStateOf(initialDraft.matchingSponsorApplied) }
    var showMoreOptions by remember { mutableStateOf(false) }
    var splitBetweenCart by remember { mutableStateOf(cartItems.size > 1) }

    val isGoods = activeMode.isGoods
    val isKaDirectory = remember(selectedNgo.id) {
        KarnatakaNgoDirectoryData.isDirectoryListing(selectedNgo.id)
    }
    val effectiveFrequency = when (activeMode) {
        DonationStructureMode.ONE_TIME, DonationStructureMode.OCCASION, DonationStructureMode.GOODS -> "one_time"
        DonationStructureMode.MONTHLY -> recurringFrequency
        DonationStructureMode.SPONSOR -> if (sponsorRecurring) "monthly" else "one_time"
    }
    val frequencyLabel = when (effectiveFrequency) {
        "monthly" -> "Monthly Auto"
        "weekly" -> "Weekly Auto"
        "daily" -> "Daily Micro-Gift"
        else -> "One-Time Gift"
    }
    val parsedAmount = amountText.toLongOrNull()?.coerceAtLeast(1L) ?: 100L
    val symbol = if (currency == "USD") "$" else "₹"
    val cartTotal = remember(cartItems) { cartItems.sumOf { it.amountInr } }
    val selectedPackage = remember(selectedPackageId) {
        DonateStructureCatalog.sponsorshipPackages.firstOrNull { it.id == selectedPackageId }
            ?: DonateStructureCatalog.sponsorshipPackages.first()
    }
    val selectedOccasion = remember(selectedOccasionKey) {
        DonateStructureCatalog.occasions.firstOrNull { it.key == selectedOccasionKey }
            ?: DonateStructureCatalog.occasions.first()
    }
    val impactTiers = remember(selectedNgo.primaryCause) {
        DonateStructureCatalog.impactTiersForCause(selectedNgo.primaryCause)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1) Flagship Hero Banner
        DonateHeroBanner(
            activeMode = activeMode,
            totalNgoCount = allNgos.size,
            helpContent = {
                ScreenHelpButton(
                    screenTitle = strings.tabDonate,
                    plainExplanation = "Choose a verified NGO, pick how you want to give — One-Time, Monthly, Sponsor a Kit, Occasion Tribute, or Goods — check the live 85/10/5 impact split and 80G estimate, then continue safely.",
                    dialogTitle = strings.helpDialogTitle,
                    closeLabel = strings.closeBtn
                )
            }
        )

        // 2) Prominent Selected Verified NGO Card (with urgent needs + filterable picker)
        VerifiedNgoSelectorCard(
            ngo = selectedNgo,
            isKaDirectory = isKaDirectory,
            allNgoCount = allNgos.size,
            onChangeClick = { showNgoPicker = true },
            onNeedClick = { need ->
                val goodsMatch = DonateStructureCatalog.suggestedGoodsCategoryForNeed(need)
                if (goodsMatch != null) {
                    activeMode = DonationStructureMode.GOODS
                    goodsCategory = goodsMatch
                    goodsDetails = need
                } else {
                    if (activeMode.isGoods) activeMode = DonationStructureMode.ONE_TIME
                    donorNote = "Towards: $need"
                }
            }
        )

        // 3) 5-Mode Giving Structure Selector
        DonationStructureSelector(
            selectedMode = activeMode,
            onSelectMode = { mode ->
                activeMode = mode
                if (mode == DonationStructureMode.SPONSOR) {
                    amountText = (if (sponsorRecurring) selectedPackage.monthlyInr else selectedPackage.oneTimeInr).toString()
                }
            }
        )

        // 5) Structure-Specific Controls
        if (!isGoods) {
            // Monthly / Weekly / Daily options
            AnimatedVisibility(visible = activeMode == DonationStructureMode.MONTHLY) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Recurring Schedule", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "monthly" to "Monthly Auto",
                                "weekly" to "Weekly",
                                "daily" to "Daily (₹1–₹10)"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = recurringFrequency == key,
                                    onClick = {
                                        recurringFrequency = key
                                        if (key == "daily" && parsedAmount > 10L) amountText = "10"
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("donate_freq_$key")
                                )
                            }
                        }
                        Text(
                            text = "Flexible giving: pause, skip, or cancel anytime in your Activity tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Sponsorship Packages
            AnimatedVisibility(visible = activeMode == DonationStructureMode.SPONSOR) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pick a Sponsorship Kit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = sponsorRecurring,
                                onClick = {
                                    sponsorRecurring = true
                                    amountText = selectedPackage.monthlyInr.toString()
                                },
                                label = { Text("Monthly") }
                            )
                            FilterChip(
                                selected = !sponsorRecurring,
                                onClick = {
                                    sponsorRecurring = false
                                    amountText = selectedPackage.oneTimeInr.toString()
                                },
                                label = { Text("Once") }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(DonateStructureCatalog.sponsorshipPackages, key = { it.id }) { pkg ->
                            val isSelected = pkg.id == selectedPackageId
                            val pkgAmt = if (sponsorRecurring) pkg.monthlyInr else pkg.oneTimeInr
                            Card(
                                onClick = {
                                    selectedPackageId = pkg.id
                                    amountText = pkgAmt.toString()
                                    donorNote = "Sponsor: ${pkg.title}"
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .width(210.dp)
                                    .testTag("sponsor_pkg_${pkg.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = pkg.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "₹${formatIndianNumber(pkgAmt)}${if (sponsorRecurring) "/mo" else " once"}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = pkg.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = pkg.impactLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Occasion Tribute Picker + Live Card Preview
            AnimatedVisibility(visible = activeMode == DonationStructureMode.OCCASION) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose Occasion", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DonateStructureCatalog.occasions, key = { it.key }) { occ ->
                            FilterChip(
                                selected = selectedOccasionKey == occ.key,
                                onClick = { selectedOccasionKey = occ.key },
                                label = { Text(occ.label) },
                                modifier = Modifier.testTag("occasion_chip_${occ.key}")
                            )
                        }
                    }
                }
            }

            // Cause-Aware Impact Amount Tiers
            Text(
                text = "What Your Gift Can Fund (${selectedNgo.primaryCause})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(impactTiers, key = { it.amountInr }) { tier ->
                    val selected = parsedAmount == tier.amountInr && currency == "INR"
                    Surface(
                        onClick = {
                            currency = "INR"
                            amountText = tier.amountInr.toString()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .width(126.dp)
                            .testTag("amount_chip_${tier.amountInr}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "₹${formatIndianNumber(tier.amountInr)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tier.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tier.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Custom Amount & Currency Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Custom Amount ($currency)") },
                    prefix = { Text("$symbol ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("custom_amount_input")
                )
                Column(modifier = Modifier.width(126.dp)) {
                    Text("Currency", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("INR", "USD").forEach { cur ->
                            FilterChip(
                                selected = currency == cur,
                                onClick = { currency = cur },
                                label = { Text(cur) }
                            )
                        }
                    }
                }
            }

            // Add to Multi-NGO Giving Basket
            OutlinedButton(
                onClick = { onAddToCart(selectedNgo, parsedAmount) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("donate_add_to_cart_btn")
            ) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add to Multi-NGO Giving Cart (${cartItems.size})")
            }

            // Multi-NGO Cart Summary
            if (cartItems.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Giving Cart (${cartItems.size} • $symbol${formatIndianNumber(cartTotal)})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = splitBetweenCart, onCheckedChange = { splitBetweenCart = it })
                                Text("Pay All", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        cartItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "• ${item.ngo.name}: $symbol${formatIndianNumber(item.amountInr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(onClick = { onRemoveFromCart(item.ngo.id) }) {
                                    Text("Remove", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Live Transparency Split & 80G Tax Savings Card
            ImpactBreakdownCard(
                amount = if (splitBetweenCart && cartItems.isNotEmpty()) cartTotal else parsedAmount,
                currency = currency,
                has80G = selectedNgo.has80G,
                isKaDirectory = isKaDirectory,
                csrMatch = csrMatch,
                zeroFee = zeroFee,
                frequencyLabel = frequencyLabel
            )
        } else {
            // In-Kind Goods Donation Form
            Text("Choose What to Donate", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EXTENDED_DONATION_TYPES.filter { it != "Money Donation" }.forEach { cat ->
                    FilterChip(
                        selected = goodsCategory == cat,
                        onClick = { goodsCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            // Quantity Stepper
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Approx. Quantity / Packs", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Boxes, bags, kits or units", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { goodsQuantity = (goodsQuantity - 1).coerceAtLeast(1) },
                            modifier = Modifier.testTag("goods_qty_minus_btn")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(
                            text = "$goodsQuantity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = { goodsQuantity = (goodsQuantity + 1).coerceAtMost(99) },
                            modifier = Modifier.testTag("goods_qty_plus_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase quantity")
                        }
                    }
                }
            }

            // Pickup vs Drop-off toggle
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = deliveryMode == "pickup",
                    onClick = { deliveryMode = "pickup" },
                    leadingIcon = { Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Free Home Pickup") },
                    modifier = Modifier.weight(1f).testTag("goods_mode_pickup")
                )
                FilterChip(
                    selected = deliveryMode == "dropoff",
                    onClick = { deliveryMode = "dropoff" },
                    leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Drop at NGO Centre") },
                    modifier = Modifier.weight(1f).testTag("goods_mode_dropoff")
                )
            }

            Text("Preferred Time Slot", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Today Evening", "Tomorrow Morning", "This Weekend", "Call to Coordinate")) { slot ->
                    FilterChip(
                        selected = preferredSlot == slot,
                        onClick = { preferredSlot = slot },
                        label = { Text(slot) }
                    )
                }
            }

            OutlinedTextField(
                value = goodsDetails,
                onValueChange = { goodsDetails = it },
                label = { Text("Describe items (e.g., 10 school books, 5 kg rice)") },
                modifier = Modifier.fillMaxWidth().testTag("goods_details_input")
            )
            OutlinedTextField(
                value = pickupAddress,
                onValueChange = { pickupAddress = it },
                label = {
                    Text(
                        if (deliveryMode == "pickup") "Home pickup address & landmark"
                        else "Your area / drop-off note"
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("pickup_address_input")
            )
        }

        // 6) Dedication Input + Live Tribute Card Preview
        OutlinedTextField(
            value = dedicatedTo,
            onValueChange = { dedicatedTo = it },
            label = {
                Text(
                    if (activeMode == DonationStructureMode.OCCASION) "Honouree's name (Birthday / Memory / Tribute)"
                    else "Dedicate in someone's name (Optional)"
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("donate_dedication_input")
        )

        AnimatedVisibility(visible = activeMode == DonationStructureMode.OCCASION || dedicatedTo.isNotBlank()) {
            TributeCardPreview(
                occasion = selectedOccasion,
                dedicatedTo = dedicatedTo,
                ngoName = selectedNgo.name,
                amountLabel = if (isGoods) "$goodsQuantity× $goodsCategory" else "$symbol${formatIndianNumber(parsedAmount)}"
            )
        }

        // 7) Minimal Collapsible Preferences
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showMoreOptions = !showMoreOptions }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showMoreOptions) "Hide options" else "More options (Anonymous, ₹0 fee, 2× match)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (showMoreOptions) "▲" else "▼",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                AnimatedVisibility(visible = showMoreOptions) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreferenceToggleRow(
                            title = "Anonymous gift",
                            subtitle = "Hide name from donor wall",
                            checked = anonymous,
                            onCheckedChange = { anonymous = it }
                        )
                        if (!isGoods) {
                            PreferenceToggleRow(
                                title = "Zero fee (₹0)",
                                subtitle = "100% reaches the NGO",
                                checked = zeroFee,
                                onCheckedChange = { zeroFee = it }
                            )
                            PreferenceToggleRow(
                                title = "CSR match (2×)",
                                subtitle = "Partner doubles your gift",
                                checked = csrMatch,
                                onCheckedChange = { csrMatch = it }
                            )
                        }
                    }
                }
            }
        }

        // 8) Smart Action Button showing exact amount & structure
        val effectiveTotal = if (splitBetweenCart && cartItems.isNotEmpty()) cartTotal else parsedAmount
        val ctaText = when {
            isGoods && deliveryMode == "pickup" -> "Confirm Home Pickup ($goodsQuantity×)"
            isGoods -> "Confirm NGO Drop-Off ($goodsQuantity×)"
            activeMode == DonationStructureMode.MONTHLY -> "Start $symbol${formatIndianNumber(effectiveTotal)} ${recurringFrequency.replaceFirstChar { it.uppercase() }}"
            activeMode == DonationStructureMode.SPONSOR -> "Sponsor Kit • $symbol${formatIndianNumber(effectiveTotal)}"
            activeMode == DonationStructureMode.OCCASION -> "Send Tribute Gift • $symbol${formatIndianNumber(effectiveTotal)}"
            else -> "Give $symbol${formatIndianNumber(effectiveTotal)} Securely"
        }

        BigPrimaryButton(
            text = ctaText,
            onClick = {
                val itemsToPay = if (!isGoods && splitBetweenCart && cartItems.isNotEmpty()) {
                    cartItems
                } else {
                    listOf(DonationCartItem(selectedNgo, if (!isGoods) parsedAmount else 0L))
                }
                val finalDedicatedTo = when {
                    dedicatedTo.isBlank() && activeMode == DonationStructureMode.OCCASION -> selectedOccasion.label
                    activeMode == DonationStructureMode.OCCASION && dedicatedTo.isNotBlank() ->
                        "${selectedOccasion.label}: ${dedicatedTo.trim()}"
                    else -> dedicatedTo.trim()
                }
                val finalCauseNote = when (activeMode) {
                    DonationStructureMode.SPONSOR -> "Sponsor: ${selectedPackage.title}"
                    DonationStructureMode.OCCASION -> "Occasion: ${selectedOccasion.label}"
                    else -> donorNote.trim()
                }
                val finalGoodsDetails = if (isGoods) {
                    "${goodsQuantity}× ${goodsDetails.ifBlank { "Community support pack" }} • $preferredSlot • ${
                        if (deliveryMode == "pickup") "Home Pickup" else "Drop at NGO Centre"
                    }"
                } else {
                    ""
                }
                onProceedToPayment(
                    PendingDonationDraft(
                        items = itemsToPay,
                        frequency = effectiveFrequency,
                        currency = currency,
                        donationType = if (isGoods) "goods" else "money",
                        goodsCategory = goodsCategory,
                        goodsDetails = finalGoodsDetails,
                        pickupAddress = pickupAddress.ifBlank {
                            if (deliveryMode == "pickup") "Home pickup requested" else "NGO centre drop-off"
                        },
                        anonymous = anonymous,
                        dedicatedTo = finalDedicatedTo,
                        zeroPlatformFee = zeroFee,
                        matchingSponsorApplied = csrMatch,
                        causeNote = finalCauseNote
                    )
                )
            },
            icon = if (isGoods) Icons.Default.LocalShipping else Icons.Default.Lock,
            testTag = "proceed_to_payment_button"
        )
    }

    if (showNgoPicker) {
        DonationNgoPickerDialog(
            allNgos = allNgos,
            selectedNgoId = selectedNgo.id,
            onSelect = { ngo ->
                selectedNgo = ngo
                showNgoPicker = false
            },
            onDismiss = { showNgoPicker = false }
        )
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun PaymentScreen(
    strings: AppStrings,
    draft: PendingDonationDraft,
    isBusy: Boolean,
    onBack: () -> Unit,
    onConfirmPayment: (String) -> Unit
) {
    val totalInr = draft.items.sumOf { it.amountInr }
    var selectedMethod by remember {
        mutableStateOf(
            if (draft.donationType == "goods") "Free Home Pickup (Volunteer Van)"
            else "UPI (GPay / PhonePe / Paytm)"
        )
    }
    var autoRetryOnSlowNet by remember { mutableStateOf(true) }

    val methods = if (draft.donationType == "goods") {
        listOf("Free Home Pickup (Volunteer Van)", "Drop at NGO Collection Point")
    } else {
        listOf(
            "UPI (GPay / PhonePe / Paytm)",
            "Razorpay / Cashfree Card",
            "Net Banking (All Indian Banks)",
            "Wallets / Corporate CSR"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Safe Payment", style = MaterialTheme.typography.headlineSmall)
            }
            ScreenHelpButton(
                screenTitle = "Safe Payment",
                plainExplanation = "Your money goes directly to the verified NGO's bank account through trusted Indian gateways like UPI, Razorpay, or Cashfree. You will get your digital 80G receipt immediately.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        // Safe payment trust pill
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Direct verified NGO gateway • Instant receipt",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Summary Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Order Summary", style = MaterialTheme.typography.titleMedium)
                draft.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.ngo.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (draft.donationType == "goods") draft.goodsCategory else "${draft.currency} ${item.amountInr}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (draft.donationType == "money") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Platform Fee", style = MaterialTheme.typography.bodySmall)
                        Text(if (draft.zeroPlatformFee) "₹0 (Free)" else "₹10", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Frequency", style = MaterialTheme.typography.bodySmall)
                        Text(draft.frequency.replace("_", " ").replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall)
                    }
                    if (draft.causeNote.isNotBlank()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Structure", style = MaterialTheme.typography.bodySmall)
                            Text(draft.causeNote, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total to Pay", style = MaterialTheme.typography.titleMedium)
                        Text("${draft.currency} $totalInr", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Text("Choose Payment Method", style = MaterialTheme.typography.titleMedium)
        methods.forEach { method ->
            val selected = method == selectedMethod
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedMethod = method }
                    .testTag("payment_method_$method"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    if (selected) 2.dp else 1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            if (method.contains("UPI")) Icons.Default.QrCode2
                            else if (method.contains("Bank")) Icons.Default.AccountBalance
                            else Icons.Default.CreditCard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(method, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    }
                    if (selected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Auto-retry if internet is slow", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = autoRetryOnSlowNet, onCheckedChange = { autoRetryOnSlowNet = it })
        }

        Button(
            onClick = { onConfirmPayment(selectedMethod) },
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("confirm_pay_now_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Text(
                    text = if (draft.donationType == "goods") "Schedule Free Pickup" else "${strings.payNowBtn} (${draft.currency} $totalInr)",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun ReceiptScreen(
    strings: AppStrings,
    receipt: DonationRecord,
    onSaveToDrive: () -> Unit = {},
    onSyncToSheets: () -> Unit = {},
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val dateStr = remember(receipt) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(
            receipt.createdAt?.toDate() ?: Date()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            ScreenHelpButton(
                screenTitle = "Receipt",
                plainExplanation = "Your donation receipt and 80G tax detail are saved safely on your phone so you can view them anytime, even without internet.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        Icon(
            Icons.Default.CheckCircle,
            contentDescription = "Success",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(72.dp)
        )
        Text(strings.receiptTitle, style = MaterialTheme.typography.headlineSmall)

        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(50)
        ) {
            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.OfflinePin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.offlineSavedNote, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Receipt No.", style = MaterialTheme.typography.bodySmall)
                    Text(receipt.receiptNumber, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("NGO", style = MaterialTheme.typography.bodySmall)
                    Text("${receipt.ngoName} (${receipt.ngoCity})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Donor Name", style = MaterialTheme.typography.bodySmall)
                    Text(receipt.donorDisplayName, style = MaterialTheme.typography.bodyMedium)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Amount / Item", style = MaterialTheme.typography.bodySmall)
                    Text(
                        if (receipt.donationType == "goods") receipt.goodsDetails else "${receipt.currency} ${receipt.amountInr}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Payment Method", style = MaterialTheme.typography.bodySmall)
                    Text(receipt.paymentMethod, style = MaterialTheme.typography.bodySmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Date & Time", style = MaterialTheme.typography.bodySmall)
                    Text(dateStr, style = MaterialTheme.typography.bodySmall)
                }
                if (receipt.dedicatedTo.isNotBlank()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Dedicated To", style = MaterialTheme.typography.bodySmall)
                        Text(receipt.dedicatedTo, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }
                VerifiedBadgePill(
                    verified = receipt.tax80GEligible,
                    text = if (receipt.tax80GEligible) "80G Tax Certificate Included ✓" else "Standard Donation Receipt"
                )
                Spacer(Modifier.height(4.dp))
                Text("Where did my money go?", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(receipt.whereMoneyWentSummary, style = MaterialTheme.typography.bodySmall)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSaveToDrive,
                modifier = Modifier.weight(1f).height(48.dp).testTag("receipt_save_drive_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save to Drive", maxLines = 1)
            }
            OutlinedButton(
                onClick = onSyncToSheets,
                modifier = Modifier.weight(1f).height(48.dp).testTag("receipt_sync_sheets_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Log in Sheets", maxLines = 1)
            }
        }

        OutlinedButton(
            onClick = {
                val shareText = "NGO Connect India Receipt ${receipt.receiptNumber}\nNGO: ${receipt.ngoName}\nAmount: ${receipt.currency} ${receipt.amountInr}\n80G Eligible: ${receipt.tax80GEligible}"
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, "Share Receipt"))
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Share / Save Tax Receipt")
        }

        BigPrimaryButton(
            text = "Back to Home",
            onClick = onDone,
            testTag = "receipt_done_button"
        )
    }
}
