package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.model.CommunityMessageRecord
import com.example.data.model.SocialModuleType
import com.example.data.model.SocialProgramRecord
import com.example.data.seed.AppStrings
import com.example.google.GoogleEcosystemIntents
import com.example.ui.components.ScreenHelpButton
import com.example.ui.components.SimpleQrPatternBox

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialModulesScreen(
    strings: AppStrings,
    currentUserId: String,
    languageCode: String,
    publicPrograms: List<SocialProgramRecord>,
    myRestrictedPrograms: List<SocialProgramRecord>,
    communityMessages: List<CommunityMessageRecord>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreateProgram: (String, String, String, String, String, String, String, Long, Boolean, Boolean, Long) -> Unit,
    onJoinProgram: (String) -> Unit,
    onAddEventToGoogleCalendar: (String, String, String) -> Unit,
    onPostMessage: (String, String, String, String, String) -> Unit,
    onVotePoll: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val tabs = SocialModuleType.entries.map { it.label } + "Community Chat & Polls"
    var activeTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("social_modules_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Social Services & Community", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "6 public service modules + Community Chat & Polls",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            ScreenHelpButton(
                screenTitle = "Social Services & Community",
                plainExplanation = "Browse or create Healthcare camps, Education & Child Development classes, Environment drives, Public Events, Transport logistics, Animal Welfare rescue, and join NGO Community Chat & Polls. Medical and child records enforce privacy & guardian consent.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        ScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = { Text(label) },
                    modifier = Modifier.testTag("social_tab_$idx")
                )
            }
        }

        if (activeTab < SocialModuleType.entries.size) {
            val module = SocialModuleType.entries[activeTab]
            SocialModuleTabContent(
                module = module,
                currentUserId = currentUserId,
                programs = (publicPrograms + myRestrictedPrograms)
                    .distinctBy { it.id }
                    .filter { it.moduleType == module.key },
                isBusy = isBusy,
                onCreateProgram = onCreateProgram,
                onJoinProgram = onJoinProgram,
                onOpenMaps = { query -> GoogleEcosystemIntents.openMapsNearbySearch(context, query) },
                onAddToCalendar = onAddEventToGoogleCalendar
            )
        } else {
            CommunityChatAndPollsTab(
                currentUserId = currentUserId,
                defaultLanguage = languageCode,
                messages = communityMessages,
                onPostMessage = onPostMessage,
                onVotePoll = onVotePoll
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SocialModuleTabContent(
    module: SocialModuleType,
    currentUserId: String,
    programs: List<SocialProgramRecord>,
    isBusy: Boolean,
    onCreateProgram: (String, String, String, String, String, String, String, Long, Boolean, Boolean, Long) -> Unit,
    onJoinProgram: (String) -> Unit,
    onOpenMaps: (String) -> Unit,
    onAddToCalendar: (String, String, String) -> Unit
) {
    var selectedSub by remember(module) { mutableStateOf(module.subCategories.first()) }
    var title by remember(module) { mutableStateOf("") }
    var details by remember(module) { mutableStateOf("") }
    var city by remember(module) { mutableStateOf("Bengaluru") }
    var locationAddress by remember(module) { mutableStateOf("") }
    var scheduleText by remember(module) { mutableStateOf("This Sunday, 9:00 AM") }
    var capacityText by remember(module) { mutableStateOf("40") }
    var restrictedPrivacy by remember(module) { mutableStateOf(module == SocialModuleType.HEALTHCARE) }
    var guardianConsent by remember(module) { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Create ${module.label} Activity / Record", style = MaterialTheme.typography.titleMedium)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        module.subCategories.forEach { sub ->
                            FilterChip(
                                selected = selectedSub == sub,
                                onClick = { selectedSub = sub },
                                label = { Text(sub) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title (e.g., Free Eye Camp / Lake Clean-up)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("social_title_input")
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Details, requirements, or volunteer instructions") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = capacityText,
                            onValueChange = { capacityText = it.filter { c -> c.isDigit() } },
                            label = { Text("Capacity") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    OutlinedTextField(
                        value = locationAddress,
                        onValueChange = { locationAddress = it },
                        label = { Text("Venue / Location Address (Google Maps ready)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = scheduleText,
                        onValueChange = { scheduleText = it },
                        label = { Text("Date & Time Schedule") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (module == SocialModuleType.HEALTHCARE || module == SocialModuleType.EDUCATION) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Restricted Privacy (Medical / Child Protection: visible only to owner & admin)",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Switch(checked = restrictedPrivacy, onCheckedChange = { restrictedPrivacy = it })
                                }
                                if (module == SocialModuleType.EDUCATION) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = guardianConsent, onCheckedChange = { guardianConsent = it })
                                        Text(
                                            "Parent / Guardian consent verified for any minor participant",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onCreateProgram(
                                    module.key,
                                    selectedSub,
                                    title,
                                    details.ifBlank { "$selectedSub organised via NGO Connect India." },
                                    city.ifBlank { "Bengaluru" },
                                    locationAddress.ifBlank { city },
                                    scheduleText,
                                    capacityText.toLongOrNull()?.coerceAtLeast(1L) ?: 40L,
                                    restrictedPrivacy,
                                    guardianConsent,
                                    0L
                                )
                                title = ""
                                details = ""
                            }
                        },
                        enabled = !isBusy && title.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("social_publish_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Publish ${module.label} Entry")
                    }
                }
            }
        }

        item {
            Text("Active ${module.label} Programmes (${programs.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (programs.isEmpty()) {
            item {
                Text(
                    "No ${module.label.lowercase()} entries listed yet. Publish the first programme above!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(programs, key = { it.id }) { prog ->
            val joined = currentUserId in prog.participantUids
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(prog.subCategory, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        if (prog.restrictedPrivacy) {
                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(50)) {
                                Text(
                                    "RESTRICTED",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(prog.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(prog.details, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "${prog.scheduleText} • ${prog.locationAddress}, ${prog.city}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Registered: ${prog.participantUids.size} / ${prog.capacity}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (module == SocialModuleType.EVENTS && prog.id.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SimpleQrPatternBox(seedText = "EVENT-${prog.id}")
                            Text("Event Check-in QR ready for attendees & volunteers", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onJoinProgram(prog.id) },
                            enabled = !joined && !prog.restrictedPrivacy,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (joined) "Registered ✓" else "Register / Join")
                        }
                        OutlinedButton(
                            onClick = { onOpenMaps("${prog.locationAddress}, ${prog.city}") },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Map, contentDescription = "Open Maps", modifier = Modifier.size(18.dp))
                        }
                        OutlinedButton(
                            onClick = { onAddToCalendar(prog.title, prog.details, "${prog.locationAddress}, ${prog.city}") },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Add to Calendar", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommunityChatAndPollsTab(
    currentUserId: String,
    defaultLanguage: String,
    messages: List<CommunityMessageRecord>,
    onPostMessage: (String, String, String, String, String) -> Unit,
    onVotePoll: (String, Boolean) -> Unit
) {
    var selectedChannel by remember { mutableStateOf("general") }
    var selectedLang by remember { mutableStateOf(defaultLanguage.ifBlank { "en" }) }
    var messageText by remember { mutableStateOf("") }
    var includePoll by remember { mutableStateOf(false) }
    var optionA by remember { mutableStateOf("Saturday 7 AM") }
    var optionB by remember { mutableStateOf("Sunday 7 AM") }

    val channels = listOf(
        "general" to "Community Chat",
        "announcements" to "Announcements",
        "emergency_broadcast" to "Emergency Alerts",
        "volunteer_teams" to "Volunteer Teams",
        "polls" to "Community Polls"
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Forum, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Post to NGO Community (EN / ಕನ್ನಡ / हिन्दी)", style = MaterialTheme.typography.titleMedium)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        channels.forEach { (key, label) ->
                            FilterChip(
                                selected = selectedChannel == key,
                                onClick = { selectedChannel = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("en" to "English", "kn" to "ಕನ್ನಡ", "hi" to "हिन्दी").forEach { (code, label) ->
                            FilterChip(
                                selected = selectedLang == code,
                                onClick = { selectedLang = code },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        label = { Text("Message, announcement, or poll question") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("community_message_input")
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includePoll, onCheckedChange = { includePoll = it })
                        Text("Attach 2-option Community Poll", style = MaterialTheme.typography.bodySmall)
                    }
                    if (includePoll) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = optionA,
                                onValueChange = { optionA = it },
                                label = { Text("Option A") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = optionB,
                                onValueChange = { optionB = it },
                                label = { Text("Option B") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                onPostMessage(
                                    if (includePoll) "polls" else selectedChannel,
                                    messageText,
                                    selectedLang,
                                    if (includePoll) optionA else "",
                                    if (includePoll) optionB else ""
                                )
                                messageText = ""
                                includePoll = false
                            }
                        },
                        enabled = messageText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("community_post_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Send Community Update")
                    }
                }
            }
        }

        items(messages, key = { it.id }) { msg ->
            val hasVoted = currentUserId in msg.voterUids
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(msg.senderName.ifBlank { "Community Member" }, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${msg.channel.replace("_", " ").uppercase()} • ${msg.languageCode.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(msg.messageText, style = MaterialTheme.typography.bodyMedium)
                    if (msg.pollOptionA.isNotBlank() && msg.pollOptionB.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Poll, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(4.dp))
                            Text("Community Poll", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onVotePoll(msg.id, true) },
                                enabled = !hasVoted,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("${msg.pollOptionA} (${msg.pollVotesA})")
                            }
                            OutlinedButton(
                                onClick = { onVotePoll(msg.id, false) },
                                enabled = !hasVoted,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("${msg.pollOptionB} (${msg.pollVotesB})")
                            }
                        }
                    }
                }
            }
        }
    }
}
