package com.example.apex.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apex.core.database.BookmarkEntity
import com.example.apex.core.database.MacroEntity
import com.example.apex.core.database.NoteEntity
import com.example.apex.core.database.TaskEntity
import com.example.apex.core.model.LauncherMode
import com.example.apex.engine.theme.LocalApexTheme
import com.example.apex.ui.components.ApexBadgeChip
import com.example.apex.ui.components.ApexPanelCard
import com.example.apex.ui.components.ApexScreenTopBar
import com.example.apex.ui.viewmodel.LauncherViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ProductivityHubScreen(
    viewModel: LauncherViewModel,
    initialTab: String = "NOTES",
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val timer by viewModel.timerState.collectAsStateWithLifecycle()
    val stopwatchMs by viewModel.stopwatchMs.collectAsStateWithLifecycle()
    val stopwatchRunning by viewModel.stopwatchRunning.collectAsStateWithLifecycle()

    var tab by remember { mutableStateOf(initialTab) }
    var showAddDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(theme.background).navigationBarsPadding()) {
        ApexScreenTopBar(
            title = "Productivity Suite",
            subtitle = "Offline Notes, Tasks, Calendar, Timers & Bookmarks",
            onBack = onBack,
            actions = {
                if (tab in setOf("NOTES", "TASKS", "BOOKMARKS")) {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add item", tint = theme.primary)
                    }
                }
            }
        )

        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "NOTES" to "Notes (${notes.size})",
                "TASKS" to "Tasks (${tasks.count { !it.isCompleted }})",
                "CALENDAR" to "Agenda",
                "TIMERS" to "Timers",
                "BOOKMARKS" to "Bookmarks (${bookmarks.size})"
            ).forEach { (id, label) ->
                ApexBadgeChip(label, theme.primary, selected = tab == id, onClick = { tab = id })
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                "NOTES" -> {
                    if (notes.isEmpty()) {
                        item {
                            ApexPanelCard(modifier = Modifier.fillMaxWidth(), onClick = { showAddDialog = true }) {
                                Text("No notes or code snippets yet.", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                Text("Tap + or run: note add \"Fix build pipeline\"", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                            }
                        }
                    } else {
                        items(notes, key = { it.id }) { n ->
                            ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = if (n.isPinned) theme.primary else theme.border) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        if (n.isPinned) {
                                            Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = theme.warning, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(n.title, style = MaterialTheme.typography.titleMedium, color = theme.primary)
                                    }
                                    IconButton(onClick = { viewModel.deleteNote(n.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = theme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (n.isCodeSnippet) {
                                    Text("[CODE: ${n.language}]", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                                }
                                Text(n.content, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            }
                        }
                    }
                }
                "TASKS" -> {
                    if (tasks.isEmpty()) {
                        item {
                            ApexPanelCard(modifier = Modifier.fillMaxWidth(), onClick = { showAddDialog = true }) {
                                Text("No tasks yet.", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                Text("Tap + or run: task add \"Ship release\"", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                            }
                        }
                    } else {
                        items(tasks, key = { it.id }) { t ->
                            val prioColor = when (t.priority) {
                                "CRITICAL", "HIGH" -> theme.error
                                "MEDIUM" -> theme.warning
                                else -> theme.success
                            }
                            ApexPanelCard(modifier = Modifier.fillMaxWidth(), onClick = { viewModel.toggleTaskCompleted(t) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (t.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = "Toggle completion",
                                        tint = if (t.isCompleted) theme.success else theme.primary
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.title, style = MaterialTheme.typography.titleMedium, color = if (t.isCompleted) theme.textMuted else theme.textPrimary)
                                        Text("${t.priority}${if (t.dueDateText.isNotBlank()) " • Due ${t.dueDateText}" else ""}", style = MaterialTheme.typography.labelSmall, color = prioColor)
                                    }
                                    IconButton(onClick = { viewModel.deleteTask(t.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = theme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                "CALENDAR" -> {
                    item {
                        val todayStr = SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault()).format(Date())
                        ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = theme.primary) {
                            Text("TODAY'S AGENDA", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                            Text(todayStr, style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
                            Spacer(Modifier.height(6.dp))
                            val upcoming = tasks.filter { !it.isCompleted }
                            if (upcoming.isEmpty()) {
                                Text("No scheduled tasks due.", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                            } else {
                                upcoming.take(6).forEach { t ->
                                    Text("▸ ${t.title} ${if (t.dueDateText.isNotBlank()) "(${t.dueDateText})" else ""}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                                }
                            }
                        }
                    }
                    item {
                        val cal = Calendar.getInstance()
                        val monthName = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
                        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                        val todayDay = cal.get(Calendar.DAY_OF_MONTH)
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text(monthName.uppercase(), style = MaterialTheme.typography.labelLarge, color = theme.accent)
                            Spacer(Modifier.height(8.dp))
                            (1..daysInMonth).chunked(7).forEach { week ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    week.forEach { d ->
                                        Text(
                                            text = d.toString().padStart(2, '0'),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (d == todayDay) theme.primary else theme.textPrimary,
                                            fontWeight = if (d == todayDay) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                "TIMERS" -> {
                    item {
                        val m = timer.remainingSeconds / 60
                        val s = timer.remainingSeconds % 60
                        ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = theme.warning) {
                            Text("COUNTDOWN & POMODORO (${timer.label})", style = MaterialTheme.typography.labelSmall, color = theme.warning)
                            Text(String.format("%02d:%02d", m, s), style = MaterialTheme.typography.displayLarge, color = theme.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { viewModel.startTimer("Pomodoro", 25) }, colors = ButtonDefaults.buttonColors(containerColor = theme.primary)) {
                                    Text("25m", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { viewModel.startTimer("Sprint", 10) }) { Text("10m", color = theme.primary) }
                                OutlinedButton(onClick = { viewModel.toggleTimerPause() }) { Text(if (timer.isRunning) "Pause" else "Start", color = theme.accent) }
                                OutlinedButton(onClick = { viewModel.resetTimer() }) { Text("Reset", color = theme.textMuted) }
                            }
                        }
                    }
                    item {
                        val secs = (stopwatchMs / 1000) % 60
                        val mins = (stopwatchMs / 60000) % 60
                        val tenths = (stopwatchMs % 1000) / 100
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("STOPWATCH", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                            Text(String.format("%02d:%02d.%d", mins, secs, tenths), style = MaterialTheme.typography.displayMedium, color = theme.accent)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { viewModel.toggleStopwatch() }, colors = ButtonDefaults.buttonColors(containerColor = theme.accent)) {
                                    Text(if (stopwatchRunning) "Stop" else "Start", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { viewModel.resetStopwatch() }) { Text("Reset", color = theme.textPrimary) }
                            }
                        }
                    }
                }
                "BOOKMARKS" -> {
                    items(bookmarks, key = { it.id }) { b ->
                        ApexPanelCard(modifier = Modifier.fillMaxWidth(), onClick = { viewModel.openUrl(b.url) }) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.title, style = MaterialTheme.typography.titleMedium, color = theme.primary)
                                    Text("${b.category} • ${b.url}", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                                }
                                IconButton(onClick = { viewModel.deleteBookmark(b.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete bookmark", tint = theme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var extra by remember { mutableStateOf(if (tab == "TASKS") "HIGH" else if (tab == "BOOKMARKS") "Documentation" else "kotlin") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = theme.surface,
            title = { Text("Add to $tab", color = theme.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text(if (tab == "BOOKMARKS") "URL (https://...)" else if (tab == "TASKS") "Due Date (optional)" else "Content / Code") }
                    )
                    OutlinedTextField(
                        value = extra,
                        onValueChange = { extra = it },
                        label = { Text(if (tab == "TASKS") "Priority (LOW/MEDIUM/HIGH/CRITICAL)" else if (tab == "BOOKMARKS") "Category" else "Language / Tag") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        when (tab) {
                            "NOTES" -> viewModel.saveNote(NoteEntity(title = title.trim(), content = body.trim(), isCodeSnippet = extra.isNotBlank(), language = extra.trim()))
                            "TASKS" -> viewModel.saveTask(TaskEntity(title = title.trim(), dueDateText = body.trim(), priority = extra.trim().uppercase()))
                            "BOOKMARKS" -> viewModel.saveBookmark(BookmarkEntity(title = title.trim(), url = body.trim(), category = extra.trim()))
                        }
                    }
                    showAddDialog = false
                }) { Text("Save", color = theme.primary) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel", color = theme.textMuted) } }
        )
    }
}

@Composable
fun MacrosAndCommandsScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val macros by viewModel.macros.collectAsStateWithLifecycle()
    val aliases by viewModel.aliases.collectAsStateWithLifecycle()
    val history by viewModel.terminalHistory.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf("MACROS") }
    var showNewMacro by remember { mutableStateOf(false) }
    var aliasKey by remember { mutableStateOf("") }
    var aliasTarget by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(theme.background).navigationBarsPadding()) {
        ApexScreenTopBar(
            title = "Macros & Terminal Engine",
            subtitle = "Safe action workflows, aliases & command reference",
            onBack = onBack,
            actions = {
                if (tab == "MACROS") {
                    IconButton(onClick = { showNewMacro = true }) {
                        Icon(Icons.Default.Add, contentDescription = "New macro", tint = theme.primary)
                    }
                }
            }
        )

        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("MACROS" to "Macros (${macros.size})", "ALIASES" to "Aliases (${aliases.size})", "REF" to "Command Ref", "HISTORY" to "History").forEach { (id, label) ->
                ApexBadgeChip(label, theme.primary, selected = tab == id, onClick = { tab = id })
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                "MACROS" -> {
                    items(macros, key = { it.id }) { m ->
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.name, style = MaterialTheme.typography.titleMedium, color = theme.primary)
                                    Text("Command trigger: ${m.commandTrigger}", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                                    Text(m.actionsJson, style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                                }
                                Row {
                                    IconButton(onClick = { viewModel.runMacro(m) }) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Run macro", tint = theme.success)
                                    }
                                    IconButton(onClick = { viewModel.deleteMacro(m.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete macro", tint = theme.error)
                                    }
                                }
                            }
                        }
                    }
                }
                "ALIASES" -> {
                    item {
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("NEW TERMINAL ALIAS", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = aliasKey, onValueChange = { aliasKey = it }, label = { Text("Alias") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = aliasTarget, onValueChange = { aliasTarget = it }, label = { Text("Command") }, singleLine = true, modifier = Modifier.weight(2f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (aliasKey.isNotBlank() && aliasTarget.isNotBlank()) {
                                        viewModel.saveAlias(aliasKey, aliasTarget)
                                        aliasKey = ""; aliasTarget = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
                            ) {
                                Text("Save Alias", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    items(aliases, key = { it.alias }) { a ->
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("alias ${a.alias} = '${a.targetCommand}'", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                IconButton(onClick = { viewModel.deleteAlias(a.alias) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete alias", tint = theme.error)
                                }
                            }
                        }
                    }
                }
                "REF" -> {
                    items(viewModel.container.terminalEngine.allowlistedCommands, key = { it.name }) { spec ->
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${spec.usage}  [${spec.category}]", style = MaterialTheme.typography.titleMedium, color = theme.primary)
                            Text(spec.description, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                        }
                    }
                }
                "HISTORY" -> {
                    items(history, key = { it.id }) { h ->
                        ApexPanelCard(modifier = Modifier.fillMaxWidth(), onClick = { viewModel.executeTerminalCommand(h.command) }) {
                            Text("$ ${h.command}", style = MaterialTheme.typography.bodyMedium, color = theme.primary)
                            if (h.summary.isNotBlank()) Text(h.summary, style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                        }
                    }
                }
            }
        }
    }

    if (showNewMacro) {
        var name by remember { mutableStateOf("") }
        var trigger by remember { mutableStateOf("") }
        var chosenMode by remember { mutableStateOf(LauncherMode.VSCODE_WORKSPACE) }
        var themeId by remember { mutableStateOf("vscode") }
        var timerMins by remember { mutableStateOf("25") }

        AlertDialog(
            onDismissRequest = { showNewMacro = false },
            containerColor = theme.surface,
            title = { Text("Create Safe Action Macro", color = theme.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Macro Name (e.g. Night Coding)") }, singleLine = true)
                    OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Terminal Trigger (e.g. night)") }, singleLine = true)
                    OutlinedTextField(value = themeId, onValueChange = { themeId = it }, label = { Text("Apply Theme ID (e.g. matrix, vscode)") }, singleLine = true)
                    OutlinedTextField(value = timerMins, onValueChange = { timerMins = it }, label = { Text("Focus Timer Minutes (optional)") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LauncherMode.entries.forEach { m ->
                            ApexBadgeChip(m.shortLabel, theme.accent, selected = chosenMode == m, onClick = { chosenMode = m })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank() && trigger.isNotBlank()) {
                        val arr = JSONArray().apply {
                            put(JSONObject().put("type", "MODE").put("value", chosenMode.id))
                            if (themeId.isNotBlank()) put(JSONObject().put("type", "THEME").put("value", themeId.trim()))
                            timerMins.toIntOrNull()?.let { put(JSONObject().put("type", "TIMER").put("value", it.toString())) }
                        }
                        viewModel.saveMacro(MacroEntity(name = name.trim(), commandTrigger = trigger.trim().lowercase(), actionsJson = arr.toString()))
                    }
                    showNewMacro = false
                }) { Text("Save Macro", color = theme.primary) }
            },
            dismissButton = { TextButton(onClick = { showNewMacro = false }) { Text("Cancel", color = theme.textMuted) } }
        )
    }
}
