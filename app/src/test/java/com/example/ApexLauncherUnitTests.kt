package com.example

import com.example.apex.core.launcher.AppDiscoveryRepository
import com.example.apex.core.model.AppCategory
import com.example.apex.core.security.ApexCryptoManager
import com.example.apex.engine.search.CommandPaletteSearchEngine
import com.example.apex.engine.terminal.TerminalCommandEngine
import com.example.apex.engine.theme.ThemeRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ApexLauncherUnitTests {

    @Test
    fun terminalTokenizer_handlesQuotedArguments() {
        val engine = TerminalCommandEngine()
        val tokens = engine.tokenize("""note add "Complete API integration" 'tag1'""")
        assertEquals(listOf("note", "add", "Complete API integration", "tag1"), tokens)
    }

    @Test
    fun themeRegistry_containsAtLeast20ThemesAndValidatesJson() {
        assertTrue(ThemeRegistry.builtInThemes.size >= 20)
        val matrix = ThemeRegistry.findById("matrix")
        assertEquals("Matrix Green", matrix.name)
        val json = ThemeRegistry.toJson(matrix)
        val parsed = ThemeRegistry.parseAndValidateJson(json)
        assertTrue(parsed.isSuccess)
        assertEquals(matrix.primaryHex, parsed.getOrThrow().primaryHex)

        val invalid = ThemeRegistry.parseAndValidateJson("""{"name":"Bad","background":"not-a-hex","surface":"#000000","primary":"#FFFFFF"}""")
        assertFalse(invalid.isSuccess)
    }

    @Test
    fun appClassifier_assignsExpectedDeveloperAndSecurityCategories() {
        assertEquals(AppCategory.DEVELOPMENT, AppDiscoveryRepository.classifyApp("com.github.android", "GitHub", null))
        assertEquals(AppCategory.CYBERSECURITY, AppDiscoveryRepository.classifyApp("com.wireguard.android", "WireGuard VPN", null))
        assertEquals(AppCategory.COMMUNICATION, AppDiscoveryRepository.classifyApp("com.whatsapp", "WhatsApp", null))
    }

    @Test
    fun commandPalette_fuzzyMatchesPrefixAndSubsequence() {
        assertTrue(CommandPaletteSearchEngine.fuzzyScore("git", "GitHub") > 60)
        assertTrue(CommandPaletteSearchEngine.fuzzyScore("ghb", "GitHub") > 0)
        assertEquals(0, CommandPaletteSearchEngine.fuzzyScore("zzz", "GitHub"))
    }

    @Test
    fun cryptoManager_passwordEncryptionAndHashesWork() {
        val hash = ApexCryptoManager.sha256("apex")
        assertEquals(64, hash.length)
        val pw = ApexCryptoManager.generateSecurePassword(24)
        assertEquals(24, pw.length)
        val encrypted = ApexCryptoManager.encryptWithPassword("{\"hello\":\"world\"}", "s3cr3t!")
        val decrypted = ApexCryptoManager.decryptWithPassword(encrypted, "s3cr3t!")
        assertEquals("{\"hello\":\"world\"}", decrypted)
        val wrongPw = ApexCryptoManager.decryptWithPassword(encrypted, "wrong")
        assertTrue(wrongPw == null)
        assertNotNull(ApexCryptoManager.hmacSha256("payload", "key"))
    }
}
