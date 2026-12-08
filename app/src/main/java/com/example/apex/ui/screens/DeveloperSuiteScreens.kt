package com.example.apex.ui.screens

import android.util.Base64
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInBrowser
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apex.core.database.ProjectEntity
import com.example.apex.core.model.ApiHttpMethod
import com.example.apex.core.security.ApexCryptoManager
import com.example.apex.engine.theme.LocalApexTheme
import com.example.apex.ui.components.ApexBadgeChip
import com.example.apex.ui.components.ApexPanelCard
import com.example.apex.ui.components.ApexScreenTopBar
import com.example.apex.ui.viewmodel.LauncherViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// 1. Developer Dashboard & Project Manager
@Composable
fun DeveloperDashboardScreen(
    viewModel: LauncherViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    var showAddProject by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .navigationBarsPadding()
    ) {
        ApexScreenTopBar(
            title = "Developer Dashboard",
            subtitle = "Projects, developer tools & rapid launchpad",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showAddProject = true }, modifier = Modifier.testTag("add_project_button")) {
                    Icon(Icons.Default.Add, contentDescription = "Add project", tint = theme.primary)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("ENGINEERING SUITE", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ApexBadgeChip("Dev Toolbox", theme.primary, onClick = { onNavigate("dev_toolbox") }, modifier = Modifier.weight(1f))
                        ApexBadgeChip("API Client", theme.secondary, onClick = { onNavigate("api_client") }, modifier = Modifier.weight(1f))
                        ApexBadgeChip("Net Diag", theme.accent, onClick = { onNavigate("network_utils") }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ApexBadgeChip("Sys Monitor", theme.success, onClick = { onNavigate("system_monitor") }, modifier = Modifier.weight(1f))
                        ApexBadgeChip("Productivity", theme.warning, onClick = { onNavigate("productivity_hub") }, modifier = Modifier.weight(1f))
                        ApexBadgeChip("Macros", theme.primary, onClick = { onNavigate("macros_editor") }, modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                Text("PROJECTS (${projects.size})", style = MaterialTheme.typography.labelLarge, color = theme.textMuted)
            }

            if (projects.isEmpty()) {
                item {
                    ApexPanelCard(modifier = Modifier.fillMaxWidth(), onClick = { showAddProject = true }) {
                        Text("No developer projects added yet.", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                        Text("Tap + to add repository, staging, production, and documentation cards. Never store SSH private keys or production passwords in project notes.", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                    }
                }
            } else {
                items(projects, key = { it.id }) { p ->
                    ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = theme.primary.copy(alpha = 0.55f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, color = theme.primary)
                                Text("${p.techStack} • ${p.status}${if (p.deadline.isNotBlank()) " • Due ${p.deadline}" else ""}", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                            }
                            IconButton(onClick = { viewModel.deleteProject(p.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete project", tint = theme.error)
                            }
                        }
                        if (p.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(p.description, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (p.repoUrl.isNotBlank()) ApexBadgeChip("Repo", theme.primary, onClick = { viewModel.openUrl(p.repoUrl) })
                            if (p.prodUrl.isNotBlank()) ApexBadgeChip("Prod", theme.success, onClick = { viewModel.openUrl(p.prodUrl) })
                            if (p.devUrl.isNotBlank()) ApexBadgeChip("Dev", theme.warning, onClick = { viewModel.openUrl(p.devUrl) })
                            if (p.docsUrl.isNotBlank()) ApexBadgeChip("Docs", theme.secondary, onClick = { viewModel.openUrl(p.docsUrl) })
                            if (p.hostingUrl.isNotBlank()) ApexBadgeChip("Hosting", theme.accent, onClick = { viewModel.openUrl(p.hostingUrl) })
                        }
                    }
                }
            }
        }
    }

    if (showAddProject) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var stack by remember { mutableStateOf("Kotlin / Compose") }
        var repo by remember { mutableStateOf("https://github.com/") }
        var prod by remember { mutableStateOf("") }
        var deadline by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddProject = false },
            containerColor = theme.surface,
            title = { Text("New Developer Project", color = theme.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project Name") }, singleLine = true)
                    OutlinedTextField(value = stack, onValueChange = { stack = it }, label = { Text("Tech Stack") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (no secrets)") }, singleLine = true)
                    OutlinedTextField(value = repo, onValueChange = { repo = it }, label = { Text("Repository URL") }, singleLine = true)
                    OutlinedTextField(value = prod, onValueChange = { prod = it }, label = { Text("Production URL") }, singleLine = true)
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Deadline (e.g. 2026-12-30)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveProject(
                            ProjectEntity(
                                name = name.trim(),
                                description = desc.trim(),
                                techStack = stack.trim(),
                                repoUrl = repo.trim(),
                                prodUrl = prod.trim(),
                                deadline = deadline.trim()
                            )
                        )
                    }
                    showAddProject = false
                }) { Text("Save", color = theme.primary) }
            },
            dismissButton = { TextButton(onClick = { showAddProject = false }) { Text("Cancel", color = theme.textMuted) } }
        )
    }
}

// 2. Offline Developer Toolbox
@Composable
fun DeveloperToolboxScreen(onBack: () -> Unit) {
    val theme = LocalApexTheme.current
    val clipboard = LocalClipboardManager.current
    var activeTab by remember { mutableStateOf("ENCODE") }
    var inputText by remember { mutableStateOf("") }
    var secondaryInput by remember { mutableStateOf("") }
    var outputText by remember { mutableStateOf("Result will appear here (100% offline).") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .navigationBarsPadding()
    ) {
        ApexScreenTopBar(
            title = "Offline Developer Toolbox",
            subtitle = "Encoders, Regex, Cryptography & Dev References",
            onBack = onBack
        )

        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ENCODE" to "Encode/Convert", "TEXT" to "Text/Regex", "SECURITY" to "Security/Crypto", "REFS" to "References").forEach { (id, label) ->
                ApexBadgeChip(label, theme.primary, selected = activeTab == id, onClick = { activeTab = id })
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeTab != "REFS") {
                item {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text(if (activeTab == "SECURITY") "Input / JWT / Hash Payload" else "Primary Input") },
                        modifier = Modifier.fillMaxWidth().height(110.dp).testTag("toolbox_input")
                    )
                }
                if (activeTab == "TEXT" || activeTab == "SECURITY") {
                    item {
                        OutlinedTextField(
                            value = secondaryInput,
                            onValueChange = { secondaryInput = it },
                            label = { Text(if (activeTab == "TEXT") "Regex Pattern or Compare Text" else "HMAC Secret Key (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            when (activeTab) {
                "ENCODE" -> {
                    item {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ApexBadgeChip("Base64 Enc", theme.primary, onClick = {
                                outputText = Base64.encodeToString(inputText.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
                            })
                            ApexBadgeChip("Base64 Dec", theme.primary, onClick = {
                                outputText = runCatching { String(Base64.decode(inputText, Base64.DEFAULT), StandardCharsets.UTF_8) }.getOrElse { "Invalid Base64" }
                            })
                            ApexBadgeChip("URL Enc", theme.accent, onClick = {
                                outputText = URLEncoder.encode(inputText, "UTF-8")
                            })
                            ApexBadgeChip("URL Dec", theme.accent, onClick = {
                                outputText = runCatching { URLDecoder.decode(inputText, "UTF-8") }.getOrElse { "Invalid URL encoding" }
                            })
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ApexBadgeChip("JSON Format", theme.success, onClick = {
                                outputText = runCatching {
                                    val t = inputText.trim()
                                    if (t.startsWith("[")) JSONArray(t).toString(2) else JSONObject(t).toString(2)
                                }.getOrElse { "Invalid JSON: ${it.message}" }
                            })
                            ApexBadgeChip("UUID v4", theme.secondary, onClick = {
                                outputText = UUID.randomUUID().toString()
                            })
                            ApexBadgeChip("Unix <-> Date", theme.warning, onClick = {
                                val num = inputText.trim().toLongOrNull()
                                outputText = if (num != null) {
                                    val ms = if (num < 10_000_000_000L) num * 1000L else num
                                    SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date(ms))
                                } else {
                                    val nowSec = System.currentTimeMillis() / 1000L
                                    "Current Unix Epoch: $nowSec\nISO: ${SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())}"
                                }
                            })
                            ApexBadgeChip("HEX -> RGB", theme.primary, onClick = {
                                val clean = inputText.trim().removePrefix("#")
                                outputText = if (clean.length == 6 && clean.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                                    val r = clean.substring(0, 2).toInt(16)
                                    val g = clean.substring(2, 4).toInt(16)
                                    val b = clean.substring(4, 6).toInt(16)
                                    "rgb($r, $g, $b)"
                                } else "Enter 6-char HEX like #00D9FF"
                            })
                            ApexBadgeChip("Dec <-> Bin", theme.accent, onClick = {
                                val t = inputText.trim()
                                outputText = if (t.all { it == '0' || it == '1' } && t.isNotEmpty()) {
                                    "Decimal: ${t.toLongOrNull(2) ?: "Overflow"}"
                                } else {
                                    val d = t.toLongOrNull()
                                    if (d != null) "Binary: ${d.toString(2)}\nHex: 0x${d.toString(16).uppercase()}" else "Enter decimal or binary digits"
                                }
                            })
                        }
                    }
                }
                "TEXT" -> {
                    item {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ApexBadgeChip("Regex Test", theme.primary, onClick = {
                                outputText = runCatching {
                                    val matches = Regex(secondaryInput).findAll(inputText).map { it.value }.toList()
                                    "Matches (${matches.size}): ${matches.joinToString(" | ")}"
                                }.getOrElse { "Invalid Regex: ${it.message}" }
                            })
                            ApexBadgeChip("Word/Char Stats", theme.accent, onClick = {
                                val words = inputText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
                                val lines = if (inputText.isEmpty()) 0 else inputText.lines().size
                                outputText = "Characters: ${inputText.length}\nWords: $words\nLines: $lines"
                            })
                            ApexBadgeChip("Sort & Dedupe", theme.success, onClick = {
                                outputText = inputText.lines().distinct().sorted().joinToString("\n")
                            })
                            ApexBadgeChip("Diff Lines", theme.warning, onClick = {
                                val a = inputText.lines().toSet()
                                val b = secondaryInput.lines().toSet()
                                outputText = "Only in Primary:\n${(a - b).joinToString("\n")}\n\nOnly in Compare:\n${(b - a).joinToString("\n")}"
                            })
                            ApexBadgeChip("UPPER / snake", theme.secondary, onClick = {
                                val snake = inputText.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_")
                                outputText = "UPPER: ${inputText.uppercase()}\nlower: ${inputText.lowercase()}\nsnake_case: $snake"
                            })
                        }
                    }
                }
                "SECURITY" -> {
                    item {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ApexBadgeChip("CSPRNG Pass (24)", theme.success, onClick = {
                                outputText = ApexCryptoManager.generateSecurePassword(24)
                            })
                            ApexBadgeChip("SHA-256", theme.primary, onClick = {
                                outputText = ApexCryptoManager.sha256(inputText)
                            })
                            ApexBadgeChip("SHA-512", theme.secondary, onClick = {
                                outputText = ApexCryptoManager.sha512(inputText)
                            })
                            ApexBadgeChip("HMAC-SHA256", theme.warning, onClick = {
                                outputText = ApexCryptoManager.hmacSha256(inputText, secondaryInput)
                            })
                            ApexBadgeChip("Decode JWT (Unverified)", theme.error, onClick = {
                                outputText = ApexCryptoManager.decodeJwtUnverified(inputText)
                            })
                        }
                    }
                }
                "REFS" -> {
                    val refs = listOf(
                        "HTTP Status Codes" to "200 OK • 201 Created • 204 No Content • 301 Moved • 400 Bad Request • 401 Unauthorized • 403 Forbidden • 404 Not Found • 429 Rate Limited • 500 Server Error • 502 Bad Gateway • 503 Unavailable",
                        "Git Essentials" to "git status | git switch -c <branch> | git add -p | git commit --amend | git rebase -i HEAD~3 | git stash pop | git log --oneline --graph",
                        "Linux Core Commands" to "ls -la | grep -rn \"pat\" . | find . -name \"*.kt\" | chmod 600 key | df -h | free -m | ss -tulpn | journalctl -xe",
                        "Kotlin Idioms" to "StateFlow + collectAsStateWithLifecycle() • sealed interface UiState • withContext(Dispatchers.IO) • runCatching { ... }.getOrElse { ... }",
                        "SQL Quick Reference" to "SELECT col FROM tbl WHERE cond GROUP BY col HAVING cnt > 1 ORDER BY col DESC LIMIT 20; CREATE INDEX idx_name ON tbl(col);",
                        "Common MIME Types" to "application/json • application/octet-stream • text/plain • text/html • multipart/form-data • image/webp • application/pdf",
                        "Regex Cheatsheet" to "^ start • $ end • \\d digit • \\w word • + 1+ • * 0+ • ? optional • (?:...) non-capturing • (?=...) lookahead"
                    )
                    items(refs) { (title, body) ->
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = theme.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(body, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                        }
                    }
                }
            }

            if (activeTab != "REFS") {
                item {
                    ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = theme.primary.copy(alpha = 0.6f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("OUTPUT", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                            TextButton(onClick = { clipboard.setText(AnnotatedString(outputText)) }) {
                                Text("Copy", color = theme.accent)
                            }
                        }
                        Text(outputText, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    }
                }
            }
        }
    }
}

// 3. OkHttp API Testing Client
@Composable
fun ApiClientScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val response by viewModel.apiResponse.collectAsStateWithLifecycle()
    val loading by viewModel.apiLoading.collectAsStateWithLifecycle()
    val history by viewModel.apiHistory.collectAsStateWithLifecycle()
    val envKeys by viewModel.apiEnvKeys.collectAsStateWithLifecycle()

    var method by remember { mutableStateOf(ApiHttpMethod.GET) }
    var url by remember { mutableStateOf("https://httpbin.org/get") }
    var bearerToken by remember { mutableStateOf("") }
    var headersText by remember { mutableStateOf("Accept: application/json") }
    var bodyText by remember { mutableStateOf("{\n  \"hello\": \"apex\"\n}") }
    var pendingMutationConfirm by remember { mutableStateOf(false) }
    var showEnvDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .navigationBarsPadding()
    ) {
        ApexScreenTopBar(
            title = "API Testing Client",
            subtitle = "TLS-verified OkHttp • Keystore Env Secrets",
            onBack = onBack,
            actions = {
                ApexBadgeChip("Env (${envKeys.size})", theme.accent, onClick = { showEnvDialog = true })
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ApiHttpMethod.entries.forEach { m ->
                        val color = when (m) {
                            ApiHttpMethod.GET, ApiHttpMethod.HEAD, ApiHttpMethod.OPTIONS -> theme.success
                            ApiHttpMethod.DELETE -> theme.error
                            else -> theme.warning
                        }
                        ApexBadgeChip(m.name, color, selected = method == m, onClick = { method = m })
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Request URL (supports {{ENV_KEY}})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("api_url_input")
                )
            }
            item {
                OutlinedTextField(
                    value = bearerToken,
                    onValueChange = { bearerToken = it },
                    label = { Text("Bearer Token (optional, or {{TOKEN}})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = headersText,
                    onValueChange = { headersText = it },
                    label = { Text("Headers (Key: Value per line)") },
                    modifier = Modifier.fillMaxWidth().height(84.dp)
                )
            }
            if (method in setOf(ApiHttpMethod.POST, ApiHttpMethod.PUT, ApiHttpMethod.PATCH, ApiHttpMethod.DELETE)) {
                item {
                    OutlinedTextField(
                        value = bodyText,
                        onValueChange = { bodyText = it },
                        label = { Text("JSON Body") },
                        modifier = Modifier.fillMaxWidth().height(110.dp)
                    )
                }
            }
            item {
                Button(
                    onClick = {
                        if (method in setOf(ApiHttpMethod.POST, ApiHttpMethod.PUT, ApiHttpMethod.PATCH, ApiHttpMethod.DELETE)) {
                            pendingMutationConfirm = true
                        } else {
                            viewModel.executeApiRequest(method, url, headersText, bodyText, bearerToken)
                        }
                    },
                    enabled = !loading && url.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("api_send_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
                ) {
                    Text(if (loading) "Sending Request..." else "Send ${method.name} Request", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }

            response?.let { resp ->
                item {
                    val ok = resp.statusCode in 200..299 && resp.error == null
                    ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = if (ok) theme.success else theme.error) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (resp.error != null) "ERROR" else "HTTP ${resp.statusCode} ${resp.statusMessage}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (ok) theme.success else theme.error
                            )
                            Text("${resp.latencyMs} ms • ${resp.tlsVersion ?: "HTTP"}", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                        }
                        Spacer(Modifier.height(6.dp))
                        val formattedBody = remember(resp.body, resp.error) {
                            if (resp.error != null) resp.error
                            else runCatching {
                                val t = resp.body.trim()
                                if (t.startsWith("{")) JSONObject(t).toString(2)
                                else if (t.startsWith("[")) JSONArray(t).toString(2)
                                else resp.body
                            }.getOrDefault(resp.body)
                        }
                        Text(formattedBody.take(3500), style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    }
                }
            }

            if (history.isNotEmpty()) {
                item { Text("RECENT REQUEST HISTORY", style = MaterialTheme.typography.labelSmall, color = theme.textMuted) }
                items(history.take(8), key = { it.id }) { h ->
                    ApexPanelCard(modifier = Modifier.fillMaxWidth(), onClick = {
                        method = ApiHttpMethod.entries.firstOrNull { it.name == h.method } ?: ApiHttpMethod.GET
                        url = h.url
                    }) {
                        Text("${h.method} ${h.url}", style = MaterialTheme.typography.bodySmall, color = theme.primary)
                        Text("Status ${h.statusCode} • ${h.latencyMs} ms", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                    }
                }
            }
        }
    }

    if (pendingMutationConfirm) {
        AlertDialog(
            onDismissRequest = { pendingMutationConfirm = false },
            containerColor = theme.surface,
            title = { Text("Confirm Remote Mutation", color = theme.warning) },
            text = { Text("Send ${method.name} request to $url? This may modify or delete remote server data.", color = theme.textPrimary) },
            confirmButton = {
                TextButton(onClick = {
                    pendingMutationConfirm = false
                    viewModel.executeApiRequest(method, url, headersText, bodyText, bearerToken)
                }) { Text("Confirm & Send", color = theme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingMutationConfirm = false }) { Text("Cancel", color = theme.textMuted) } }
        )
    }

    if (showEnvDialog) {
        var k by remember { mutableStateOf("") }
        var v by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEnvDialog = false },
            containerColor = theme.surface,
            title = { Text("Keystore Encrypted Env Variable", color = theme.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Values are encrypted with Android Keystore AES-256-GCM and expanded as {{KEY}}.", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                    OutlinedTextField(value = k, onValueChange = { k = it }, label = { Text("Key (e.g. API_TOKEN)") }, singleLine = true)
                    OutlinedTextField(value = v, onValueChange = { v = it }, label = { Text("Secret Value") }, singleLine = true)
                    if (envKeys.isNotEmpty()) {
                        Text("Stored keys: ${envKeys.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = theme.success)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setEncryptedApiEnvVar(k, v)
                    showEnvDialog = false
                }) { Text("Encrypt & Store", color = theme.primary) }
            },
            dismissButton = { TextButton(onClick = { showEnvDialog = false }) { Text("Close", color = theme.textMuted) } }
        )
    }
}

// 4. Network Utility Diagnostics
@Composable
fun NetworkUtilsScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val snapshot by viewModel.systemSnapshot.collectAsStateWithLifecycle()
    val results by viewModel.networkResults.collectAsStateWithLifecycle()
    val interfaces = remember { viewModel.container.systemMonitor.listNetworkInterfaces() }
    var targetHost by remember { mutableStateOf("developer.android.com") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .navigationBarsPadding()
    ) {
        ApexScreenTopBar(
            title = "Network Diagnostics",
            subtitle = "Authorized endpoint tests — no automatic scanning",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("LOCAL DEVICE TRANSPORT", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text("Active: ${snapshot.networkType} • VPN: ${if (snapshot.isVpnActive) "Yes" else "No"}", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                    Text("Local IPv4: ${snapshot.localIp}", style = MaterialTheme.typography.bodySmall, color = theme.accent)
                    if (interfaces.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        interfaces.take(5).forEach { iface ->
                            Text(iface, style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                        }
                    }
                }
            }

            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("USER-TRIGGERED ENDPOINT TESTS", style = MaterialTheme.typography.labelSmall, color = theme.warning)
                    Text("Connectivity tests send requests only to the host you specify below.", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = targetHost,
                        onValueChange = { targetHost = it },
                        label = { Text("Hostname or URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.runDnsLookup(targetHost) }, colors = ButtonDefaults.buttonColors(containerColor = theme.primary)) {
                            Text("DNS Lookup", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { viewModel.runHttpPing(targetHost) }) {
                            Text("HTTP Ping", color = theme.primary)
                        }
                        OutlinedButton(onClick = { viewModel.runTlsCheck(targetHost) }) {
                            Text("TLS Cert", color = theme.accent)
                        }
                        OutlinedButton(onClick = { viewModel.runPublicIpLookup() }) {
                            Text("Public IP (Consent)", color = theme.warning)
                        }
                    }
                }
            }

            items(results) { res ->
                ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = if (res.isSuccess) theme.success else theme.error) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(res.title, style = MaterialTheme.typography.titleMedium, color = if (res.isSuccess) theme.success else theme.error)
                        res.latencyMs?.let { Text("${it} ms", style = MaterialTheme.typography.labelSmall, color = theme.accent) }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(res.details, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                }
            }
        }
    }
}
