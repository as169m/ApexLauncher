package com.example.apex.core.backup

import com.example.apex.core.database.AliasEntity
import com.example.apex.core.database.ApexDatabase
import com.example.apex.core.database.BookmarkEntity
import com.example.apex.core.database.CustomThemeEntity
import com.example.apex.core.database.MacroEntity
import com.example.apex.core.database.NoteEntity
import com.example.apex.core.database.ProjectEntity
import com.example.apex.core.database.TaskEntity
import com.example.apex.core.security.ApexCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class BackupSummary(
    val version: Int,
    val exportedAt: Long,
    val notesCount: Int,
    val tasksCount: Int,
    val projectsCount: Int,
    val bookmarksCount: Int,
    val themesCount: Int,
    val macrosCount: Int,
    val aliasesCount: Int,
    val integrityValid: Boolean
)

class BackupRestoreManager(private val database: ApexDatabase) {

    suspend fun exportBackupJson(password: String? = null): String = withContext(Dispatchers.IO) {
        val prodDao = database.productivityDao()
        val termDao = database.terminalAndMacroDao()
        val themeDao = database.customThemeDao()

        val payload = JSONObject().apply {
            put("schemaVersion", 1)
            put("exportedAt", System.currentTimeMillis())
            put("notes", JSONArray().apply {
                prodDao.getNotesOnce().filter { !it.isPrivate }.forEach { n ->
                    put(JSONObject().apply {
                        put("title", n.title)
                        put("content", n.content)
                        put("isMarkdown", n.isMarkdown)
                        put("isCodeSnippet", n.isCodeSnippet)
                        put("language", n.language)
                        put("isPinned", n.isPinned)
                        put("tagsCsv", n.tagsCsv)
                    })
                }
            })
            put("tasks", JSONArray().apply {
                prodDao.getTasksOnce().forEach { t ->
                    put(JSONObject().apply {
                        put("title", t.title)
                        put("description", t.description)
                        put("priority", t.priority)
                        put("dueDateText", t.dueDateText)
                        put("isCompleted", t.isCompleted)
                    })
                }
            })
            put("projects", JSONArray().apply {
                prodDao.getProjectsOnce().forEach { p ->
                    put(JSONObject().apply {
                        put("name", p.name)
                        put("description", p.description)
                        put("techStack", p.techStack)
                        put("repoUrl", p.repoUrl)
                        put("prodUrl", p.prodUrl)
                        put("devUrl", p.devUrl)
                        put("docsUrl", p.docsUrl)
                        put("hostingUrl", p.hostingUrl)
                        put("status", p.status)
                        put("deadline", p.deadline)
                    })
                }
            })
            put("bookmarks", JSONArray().apply {
                prodDao.getBookmarksOnce().forEach { b ->
                    put(JSONObject().apply {
                        put("title", b.title)
                        put("url", b.url)
                        put("category", b.category)
                    })
                }
            })
            put("themes", JSONArray().apply {
                themeDao.getAllOnce().forEach { th ->
                    put(JSONObject().apply {
                        put("id", th.id)
                        put("name", th.name)
                        put("jsonPayload", th.jsonPayload)
                    })
                }
            })
            put("aliases", JSONArray().apply {
                termDao.getAliasesOnce().forEach { a ->
                    put(JSONObject().apply {
                        put("alias", a.alias)
                        put("targetCommand", a.targetCommand)
                    })
                }
            })
            put("macros", JSONArray().apply {
                termDao.getMacrosOnce().forEach { m ->
                    put(JSONObject().apply {
                        put("name", m.name)
                        put("commandTrigger", m.commandTrigger)
                        put("actionsJson", m.actionsJson)
                        put("enabled", m.enabled)
                    })
                }
            })
        }

        val canonical = payload.toString()
        val envelope = JSONObject().apply {
            put("app", "ApexLauncher")
            put("sha256", ApexCryptoManager.sha256(canonical))
            put("payload", payload)
        }.toString(2)

        if (!password.isNullOrBlank()) {
            ApexCryptoManager.encryptWithPassword(envelope, password)
        } else {
            envelope
        }
    }

    suspend fun exportBackupZipBytes(password: String? = null): ByteArray = withContext(Dispatchers.IO) {
        val json = exportBackupJson(password)
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("apex_backup.json"))
            zos.write(json.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("README.txt"))
            zos.write("Apex Launcher Local Backup Archive (No plaintext credentials exported).".toByteArray())
            zos.closeEntry()
        }
        baos.toByteArray()
    }

    suspend fun restoreFromJson(rawContent: String, password: String? = null): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val rootObj = JSONObject(rawContent)
            val resolvedJson = if (rootObj.optBoolean("encrypted", false)) {
                require(!password.isNullOrBlank()) { "Backup is encrypted. Provide password to decrypt." }
                ApexCryptoManager.decryptWithPassword(rawContent, password)
                    ?: error("Decryption failed. Check password.")
            } else {
                rawContent
            }

            val envelope = JSONObject(resolvedJson)
            require(envelope.optString("app") == "ApexLauncher") { "Not a valid Apex Launcher backup file." }
            val payload = envelope.getJSONObject("payload")
            val expectedHash = envelope.optString("sha256")
            val actualHash = ApexCryptoManager.sha256(payload.toString())
            val integrityValid = expectedHash.isEmpty() || expectedHash == actualHash

            val prodDao = database.productivityDao()
            val termDao = database.terminalAndMacroDao()
            val themeDao = database.customThemeDao()

            val notesArr = payload.optJSONArray("notes") ?: JSONArray()
            for (i in 0 until notesArr.length()) {
                val n = notesArr.getJSONObject(i)
                prodDao.upsertNote(
                    NoteEntity(
                        title = n.optString("title"),
                        content = n.optString("content"),
                        isMarkdown = n.optBoolean("isMarkdown", true),
                        isCodeSnippet = n.optBoolean("isCodeSnippet", false),
                        language = n.optString("language", "kotlin"),
                        isPinned = n.optBoolean("isPinned", false),
                        tagsCsv = n.optString("tagsCsv", "")
                    )
                )
            }

            val tasksArr = payload.optJSONArray("tasks") ?: JSONArray()
            for (i in 0 until tasksArr.length()) {
                val t = tasksArr.getJSONObject(i)
                prodDao.upsertTask(
                    TaskEntity(
                        title = t.optString("title"),
                        description = t.optString("description"),
                        priority = t.optString("priority", "MEDIUM"),
                        dueDateText = t.optString("dueDateText"),
                        isCompleted = t.optBoolean("isCompleted", false)
                    )
                )
            }

            val projectsArr = payload.optJSONArray("projects") ?: JSONArray()
            for (i in 0 until projectsArr.length()) {
                val p = projectsArr.getJSONObject(i)
                prodDao.upsertProject(
                    ProjectEntity(
                        name = p.optString("name"),
                        description = p.optString("description"),
                        techStack = p.optString("techStack"),
                        repoUrl = p.optString("repoUrl"),
                        prodUrl = p.optString("prodUrl"),
                        devUrl = p.optString("devUrl"),
                        docsUrl = p.optString("docsUrl"),
                        hostingUrl = p.optString("hostingUrl"),
                        status = p.optString("status", "ACTIVE"),
                        deadline = p.optString("deadline")
                    )
                )
            }

            val bookmarksArr = payload.optJSONArray("bookmarks") ?: JSONArray()
            for (i in 0 until bookmarksArr.length()) {
                val b = bookmarksArr.getJSONObject(i)
                prodDao.upsertBookmark(
                    BookmarkEntity(
                        title = b.optString("title"),
                        url = b.optString("url"),
                        category = b.optString("category", "Documentation")
                    )
                )
            }

            val themesArr = payload.optJSONArray("themes") ?: JSONArray()
            for (i in 0 until themesArr.length()) {
                val th = themesArr.getJSONObject(i)
                themeDao.upsert(
                    CustomThemeEntity(
                        id = th.optString("id"),
                        name = th.optString("name"),
                        jsonPayload = th.optString("jsonPayload")
                    )
                )
            }

            val aliasesArr = payload.optJSONArray("aliases") ?: JSONArray()
            for (i in 0 until aliasesArr.length()) {
                val a = aliasesArr.getJSONObject(i)
                termDao.upsertAlias(AliasEntity(a.optString("alias"), a.optString("targetCommand")))
            }

            val macrosArr = payload.optJSONArray("macros") ?: JSONArray()
            for (i in 0 until macrosArr.length()) {
                val m = macrosArr.getJSONObject(i)
                termDao.upsertMacro(
                    MacroEntity(
                        name = m.optString("name"),
                        commandTrigger = m.optString("commandTrigger"),
                        actionsJson = m.optString("actionsJson"),
                        enabled = m.optBoolean("enabled", true)
                    )
                )
            }

            BackupSummary(
                version = payload.optInt("schemaVersion", 1),
                exportedAt = payload.optLong("exportedAt", 0L),
                notesCount = notesArr.length(),
                tasksCount = tasksArr.length(),
                projectsCount = projectsArr.length(),
                bookmarksCount = bookmarksArr.length(),
                themesCount = themesArr.length(),
                macrosCount = macrosArr.length(),
                aliasesCount = aliasesArr.length(),
                integrityValid = integrityValid
            )
        }
    }
}
