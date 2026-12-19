package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PhilippineHoliday
import com.example.data.SeasonalEvent
import com.example.data.SeasonalThemeKey
import com.example.data.dateRangeLabel
import com.example.data.getPhilippineHolidaysForYear
import com.example.data.maxDaysInMonth
import com.example.data.monthShortName
import com.example.data.nowInManila
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.RosePoetry

fun LazyListScope.founderCalendarSection(
    seasonalEvents: List<SeasonalEvent>,
    onAddClick: () -> Unit,
    onEditEvent: (SeasonalEvent) -> Unit,
    onToggleEventActive: (SeasonalEvent) -> Unit,
    onDeleteEvent: (SeasonalEvent) -> Unit,
    onOverrideHoliday: (PhilippineHoliday) -> Unit
) {
    val today = nowInManila()
    val phHolidays = getPhilippineHolidaysForYear(today.year)

    item {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.CalendarMonth, null, tint = LiteraryGold)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Holiday & Celebration Calendar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Today (Asia/Manila): ${today.displayLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Button(
                        onClick = onAddClick,
                        modifier = Modifier.testTag("admin_add_calendar_event")
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
                Text(
                    "Schedule custom celebrations, publish official greetings, enable/disable seasonal animations, or override any Philippine holiday date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    item {
        Text(
            text = "Founder Scheduled Events (${seasonalEvents.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }

    if (seasonalEvents.isEmpty()) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "No custom events or overrides yet. Automatic Philippine holidays & seasonal animations run automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    } else {
        items(seasonalEvents, key = { "ev_${it.id}" }) { ev ->
            val theme = SeasonalThemeKey.fromRaw(ev.animationKey)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (ev.active) EmeraldSuccess.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${theme.emoji} ${ev.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${ev.dateRangeLabel()} • ${ev.eventType} • ${theme.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = ev.active,
                            onCheckedChange = { onToggleEventActive(ev) }
                        )
                    }
                    if (ev.greetingMessage.isNotBlank()) {
                        Text(
                            text = ev.greetingMessage,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { onEditEvent(ev) }) {
                            Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit")
                        }
                        IconButton(onClick = { onDeleteEvent(ev) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete event", tint = RosePoetry)
                        }
                    }
                }
            }
        }
    }

    item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(
            text = "Automatic Philippine Holidays (${today.year})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }

    items(phHolidays, key = { it.id }) { holiday ->
        val isToday = holiday.matches(today)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isToday) LiteraryGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(
                width = if (isToday) 1.5.dp else 1.dp,
                color = if (isToday) LiteraryGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Celebration,
                    contentDescription = null,
                    tint = if (isToday) LiteraryGold else LavenderAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${holiday.themeKey.emoji} ${holiday.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isToday) {
                            Spacer(Modifier.width(6.dp))
                            Surface(shape = RoundedCornerShape(8.dp), color = LiteraryGold) {
                                Text(
                                    text = "TODAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${holiday.dateLabel} • ${holiday.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { onOverrideHoliday(holiday) },
                    modifier = Modifier.testTag("override_${holiday.id}")
                ) {
                    Text("Edit")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FounderSeasonalEventDialog(
    initialEvent: SeasonalEvent?,
    onDismiss: () -> Unit,
    onSave: (SeasonalEvent) -> Unit
) {
    val today = remember { nowInManila() }
    var title by remember(initialEvent) { mutableStateOf(initialEvent?.title.orEmpty()) }
    var eventType by remember(initialEvent) { mutableStateOf(initialEvent?.eventType ?: "CELEBRATION") }
    var animKey by remember(initialEvent) { mutableStateOf(initialEvent?.animationKey ?: SeasonalThemeKey.FESTIVE.name) }
    var month by remember(initialEvent) { mutableStateOf((initialEvent?.dateMonth ?: today.month.toLong()).toInt()) }
    var dayText by remember(initialEvent) { mutableStateOf((initialEvent?.dateDay ?: today.day.toLong()).toString()) }
    var endDayText by remember(initialEvent) { mutableStateOf(if ((initialEvent?.endDay ?: 0L) > 0L) initialEvent!!.endDay.toString() else "") }
    var yearText by remember(initialEvent) { mutableStateOf(if ((initialEvent?.dateYear ?: 0L) > 0L) initialEvent!!.dateYear.toString() else "") }
    var greeting by remember(initialEvent) { mutableStateOf(initialEvent?.greetingMessage.orEmpty()) }
    var active by remember(initialEvent) { mutableStateOf(initialEvent?.active ?: true) }
    var showBanner by remember(initialEvent) { mutableStateOf(initialEvent?.showBanner ?: true) }

    val parsedYear = yearText.trim().toIntOrNull()?.takeIf { it in 2020..2100 } ?: 0
    val maxDay = maxDaysInMonth(month, if (parsedYear > 0) parsedYear else 2024)
    val parsedDay = dayText.trim().toIntOrNull()?.coerceIn(1, maxDay) ?: 1
    val parsedEnd = endDayText.trim().toIntOrNull()?.takeIf { it > parsedDay }?.coerceIn(parsedDay, maxDay) ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialEvent?.id.isNullOrBlank()) "Schedule Celebration" else "Edit Calendar Event") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Celebration / Holiday Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("calendar_event_title_input")
                )
                Text("Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CELEBRATION", "HOLIDAY", "OVERRIDE").forEach { t ->
                        FilterChip(
                            selected = eventType == t,
                            onClick = { eventType = t },
                            label = { Text(t.lowercase().replaceFirstChar(Char::uppercase)) }
                        )
                    }
                }
                Text("Month", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (m in 1..12) {
                        FilterChip(
                            selected = month == m,
                            onClick = { month = m },
                            label = { Text(monthShortName(m)) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = dayText,
                        onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) dayText = it },
                        label = { Text("Day") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDayText,
                        onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) endDayText = it },
                        label = { Text("End Day") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) yearText = it },
                        label = { Text("Year (0=All)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }
                Text("Animation Theme", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SeasonalThemeKey.entries.forEach { key ->
                        FilterChip(
                            selected = animKey == key.name,
                            onClick = { animKey = key.name },
                            label = { Text("${key.emoji} ${key.name.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase)}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = greeting,
                    onValueChange = { if (it.length <= 320) greeting = it },
                    label = { Text("Official Greeting Message") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("calendar_event_greeting_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Event & Animation Active", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show Greeting Banner in Feed", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = showBanner, onCheckedChange = { showBanner = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.trim().length >= 2,
                onClick = {
                    onSave(
                        SeasonalEvent(
                            id = initialEvent?.id.orEmpty(),
                            title = title.trim(),
                            eventType = eventType,
                            animationKey = animKey,
                            dateMonth = month.toLong(),
                            dateDay = parsedDay.toLong(),
                            dateYear = parsedYear.toLong(),
                            endDay = parsedEnd.toLong(),
                            greetingMessage = greeting.trim(),
                            active = active,
                            showBanner = showBanner
                        )
                    )
                },
                modifier = Modifier.testTag("save_calendar_event_button")
            ) { Text("Save Event") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

fun androidx.compose.foundation.lazy.LazyListScope.founderWeeklyAwardsSection(
    awards: List<com.example.data.WeeklyAward>,
    onAddClick: () -> Unit,
    onDeleteAward: (com.example.data.WeeklyAward) -> Unit
) {
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Writer of the Week", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Spotlight outstanding writers on Discover.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onAddClick) { Text("Nominate") }
        }
    }
    if (awards.isEmpty()) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Text("No weekly winners published yet. Tap Nominate to spotlight a writer.", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
    } else {
        items(awards.size, key = { "wa_${awards[it].id}" }) { idx ->
            val aw = awards[idx]
            Card(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(aw.category, style = MaterialTheme.typography.labelSmall, color = LiteraryGold, fontWeight = FontWeight.Bold)
                        Text(aw.winnerName, fontWeight = FontWeight.SemiBold)
                        if (aw.workTitle.isNotBlank()) Text("“${aw.workTitle}”", style = MaterialTheme.typography.bodySmall)
                        Text(aw.weekLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteAward(aw) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove award", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FounderWeeklyAwardDialog(
    writers: List<com.example.data.UserProfile>,
    onDismiss: () -> Unit,
    onSave: (com.example.data.WeeklyAward) -> Unit
) {
    var category by remember { mutableStateOf(com.example.data.WEEKLY_AWARD_CATEGORIES.first()) }
    var selectedWriter by remember { mutableStateOf(writers.firstOrNull()) }
    var weekLabel by remember { mutableStateOf(nowInManila().displayLabel) }
    var workTitle by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Writer of the Week") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    com.example.data.WEEKLY_AWARD_CATEGORIES.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Text("Select Writer", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    writers.take(20).forEach { w ->
                        FilterChip(
                            selected = selectedWriter?.userId == w.userId,
                            onClick = { selectedWriter = w },
                            label = { Text(w.displayName) }
                        )
                    }
                }
                OutlinedTextField(value = weekLabel, onValueChange = { weekLabel = it.take(40) }, label = { Text("Week label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = workTitle, onValueChange = { workTitle = it.take(120) }, label = { Text("Featured work title (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it.take(240) }, label = { Text("Founder citation note") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = selectedWriter != null,
                onClick = {
                    selectedWriter?.let { w ->
                        onSave(
                            com.example.data.WeeklyAward(
                                category = category,
                                winnerUserId = w.userId,
                                winnerName = w.displayName,
                                winnerUsername = w.username,
                                winnerAvatarKey = w.avatarKey,
                                winnerAvatarData = w.avatarData,
                                weekLabel = weekLabel,
                                workTitle = workTitle,
                                note = note
                            )
                        )
                    }
                }
            ) { Text("Publish Award") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

