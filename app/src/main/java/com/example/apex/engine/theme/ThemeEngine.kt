package com.example.apex.engine.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.apex.core.model.AnimationType
import com.example.apex.core.model.ApexThemeConfig
import com.example.apex.core.model.FontChoice
import org.json.JSONObject

val JetBrainsMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
val FiraCodeFamily = FontFamily(Font(R.font.fira_code, FontWeight.Normal))
val SpaceGroteskFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val InterFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))

fun FontChoice.toFontFamily(): FontFamily = when (this) {
    FontChoice.JETBRAINS_MONO -> JetBrainsMonoFamily
    FontChoice.FIRA_CODE -> FiraCodeFamily
    FontChoice.SPACE_GROTESK -> SpaceGroteskFamily
    FontChoice.INTER -> InterFamily
}

object ThemeRegistry {
    val builtInThemes: List<ApexThemeConfig> = listOf(
        ApexThemeConfig(
            id = "developer_default", name = "Apex Developer",
            backgroundHex = 0xFF080C14, surfaceHex = 0xFF0F172A, elevatedSurfaceHex = 0xFF1E293B,
            primaryHex = 0xFF00D9FF, secondaryHex = 0xFF7C3AED, accentHex = 0xFF00FF88,
            textPrimaryHex = 0xFFE2E8F0, textMutedHex = 0xFF64748B,
            successHex = 0xFF00FF88, warningHex = 0xFFF59E0B, errorHex = 0xFFFF4757, borderHex = 0xFF243244,
            recommendedAnimation = AnimationType.FLOATING_PARTICLES
        ),
        ApexThemeConfig(
            id = "matrix", name = "Matrix Green",
            backgroundHex = 0xFF000000, surfaceHex = 0xFF061008, elevatedSurfaceHex = 0xFF0C1E10,
            primaryHex = 0xFF00FF41, secondaryHex = 0xFF008F11, accentHex = 0xFF39FF14,
            textPrimaryHex = 0xFF00FF41, textMutedHex = 0xFF006B0C,
            successHex = 0xFF00FF41, warningHex = 0xFFC8FF00, errorHex = 0xFFFF3B3B, borderHex = 0xFF123519,
            recommendedAnimation = AnimationType.MATRIX_RAIN
        ),
        ApexThemeConfig(
            id = "kali", name = "Kali Linux Blue",
            backgroundHex = 0xFF0A0E17, surfaceHex = 0xFF111827, elevatedSurfaceHex = 0xFF1A2438,
            primaryHex = 0xFF367BF0, secondaryHex = 0xFF00D4FF, accentHex = 0xFF2563EB,
            textPrimaryHex = 0xFFE5EDF9, textMutedHex = 0xFF7C8BA1,
            successHex = 0xFF10B981, warningHex = 0xFFF59E0B, errorHex = 0xFFEF4444, borderHex = 0xFF23324D,
            recommendedAnimation = AnimationType.RADAR_SWEEP
        ),
        ApexThemeConfig(
            id = "ubuntu", name = "Ubuntu Orange",
            backgroundHex = 0xFF1B1016, surfaceHex = 0xFF2B1823, elevatedSurfaceHex = 0xFF3A2230,
            primaryHex = 0xFFE95420, secondaryHex = 0xFF77216F, accentHex = 0xFFF2784B,
            textPrimaryHex = 0xFFF4ECEE, textMutedHex = 0xFFA68B97,
            successHex = 0xFF2ECC71, warningHex = 0xFFF39C12, errorHex = 0xFFE74C3C, borderHex = 0xFF4C2E3F,
            recommendedAnimation = AnimationType.FALLING_CODE
        ),
        ApexThemeConfig(
            id = "arch", name = "Arch Linux Blue",
            backgroundHex = 0xFF0C1016, surfaceHex = 0xFF141B24, elevatedSurfaceHex = 0xFF1D2733,
            primaryHex = 0xFF1793D1, secondaryHex = 0xFF4FC3F7, accentHex = 0xFF29B6F6,
            textPrimaryHex = 0xFFE4ECF2, textMutedHex = 0xFF7E92A4,
            successHex = 0xFF26A69A, warningHex = 0xFFFFCA28, errorHex = 0xFFEF5350, borderHex = 0xFF263547,
            recommendedAnimation = AnimationType.CIRCUIT_PATHS
        ),
        ApexThemeConfig(
            id = "vscode", name = "VS Code Dark",
            backgroundHex = 0xFF1E1E1E, surfaceHex = 0xFF252526, elevatedSurfaceHex = 0xFF2D2D30,
            primaryHex = 0xFF007ACC, secondaryHex = 0xFF4EC9B0, accentHex = 0xFF569CD6,
            textPrimaryHex = 0xFFD4D4D4, textMutedHex = 0xFF858585,
            successHex = 0xFF4EC9B0, warningHex = 0xFFDCDCAA, errorHex = 0xFFF44747, borderHex = 0xFF3E3E42,
            recommendedAnimation = AnimationType.NONE
        ),
        ApexThemeConfig(
            id = "github_dark", name = "GitHub Dark",
            backgroundHex = 0xFF0D1117, surfaceHex = 0xFF161B22, elevatedSurfaceHex = 0xFF21262D,
            primaryHex = 0xFF58A6FF, secondaryHex = 0xFFA371F7, accentHex = 0xFF3FB950,
            textPrimaryHex = 0xFFC9D1D9, textMutedHex = 0xFF8B949E,
            successHex = 0xFF3FB950, warningHex = 0xFFD29922, errorHex = 0xFFF85149, borderHex = 0xFF30363D,
            recommendedAnimation = AnimationType.FLOATING_PARTICLES
        ),
        ApexThemeConfig(
            id = "dracula", name = "Dracula",
            backgroundHex = 0xFF282A36, surfaceHex = 0xFF313442, elevatedSurfaceHex = 0xFF3B3F51,
            primaryHex = 0xFFBD93F9, secondaryHex = 0xFFFF79C6, accentHex = 0xFF50FA7B,
            textPrimaryHex = 0xFFF8F8F2, textMutedHex = 0xFF6272A4,
            successHex = 0xFF50FA7B, warningHex = 0xFFF1FA8C, errorHex = 0xFFFF5555, borderHex = 0xFF44475A,
            recommendedAnimation = AnimationType.NEON_WAVE
        ),
        ApexThemeConfig(
            id = "nord", name = "Nord",
            backgroundHex = 0xFF2E3440, surfaceHex = 0xFF3B4252, elevatedSurfaceHex = 0xFF434C5E,
            primaryHex = 0xFF88C0D0, secondaryHex = 0xFF81A1C1, accentHex = 0xFF8FBCBB,
            textPrimaryHex = 0xFFECEFF4, textMutedHex = 0xFF9AA5B8,
            successHex = 0xFFA3BE8C, warningHex = 0xFFEBCB8B, errorHex = 0xFFBF616A, borderHex = 0xFF4C566A,
            recommendedAnimation = AnimationType.STARFIELD
        ),
        ApexThemeConfig(
            id = "tokyo_night", name = "Tokyo Night",
            backgroundHex = 0xFF1A1B26, surfaceHex = 0xFF24283B, elevatedSurfaceHex = 0xFF2F3549,
            primaryHex = 0xFF7AA2F7, secondaryHex = 0xFFBB9AF7, accentHex = 0xFF7DCFFF,
            textPrimaryHex = 0xFFC0CAF5, textMutedHex = 0xFF565F89,
            successHex = 0xFF9ECE6A, warningHex = 0xFFE0AF68, errorHex = 0xFFF7768E, borderHex = 0xFF3B4261,
            recommendedAnimation = AnimationType.STARFIELD
        ),
        ApexThemeConfig(
            id = "catppuccin", name = "Catppuccin Mocha",
            backgroundHex = 0xFF1E1E2E, surfaceHex = 0xFF27273A, elevatedSurfaceHex = 0xFF313244,
            primaryHex = 0xFFCBA6F7, secondaryHex = 0xFF89B4FA, accentHex = 0xFF94E2D5,
            textPrimaryHex = 0xFFCDD6F4, textMutedHex = 0xFF7F849C,
            successHex = 0xFFA6E3A1, warningHex = 0xFFF9E2AF, errorHex = 0xFFF38BA8, borderHex = 0xFF45475A,
            recommendedAnimation = AnimationType.FLOATING_PARTICLES
        ),
        ApexThemeConfig(
            id = "gruvbox", name = "Gruvbox Dark",
            backgroundHex = 0xFF1D2021, surfaceHex = 0xFF282828, elevatedSurfaceHex = 0xFF3C3836,
            primaryHex = 0xFFFE8019, secondaryHex = 0xFFFABD2F, accentHex = 0xFFB8BB26,
            textPrimaryHex = 0xFFEBDBB2, textMutedHex = 0xFF928374,
            successHex = 0xFFB8BB26, warningHex = 0xFFFABD2F, errorHex = 0xFFFB4934, borderHex = 0xFF504945,
            recommendedAnimation = AnimationType.CRT_SCANLINES
        ),
        ApexThemeConfig(
            id = "cyberpunk", name = "Cyberpunk Yellow",
            backgroundHex = 0xFF0A090F, surfaceHex = 0xFF161321, elevatedSurfaceHex = 0xFF211C31,
            primaryHex = 0xFFFCEE09, secondaryHex = 0xFFFF003C, accentHex = 0xFF00F0FF,
            textPrimaryHex = 0xFFF8FAFC, textMutedHex = 0xFF8E8AA8,
            successHex = 0xFF00F0FF, warningHex = 0xFFFCEE09, errorHex = 0xFFFF003C, borderHex = 0xFF362E4E,
            recommendedAnimation = AnimationType.DIGITAL_GRID
        ),
        ApexThemeConfig(
            id = "neon_purple", name = "Neon Purple",
            backgroundHex = 0xFF0B0614, surfaceHex = 0xFF160D28, elevatedSurfaceHex = 0xFF23153F,
            primaryHex = 0xFFC026D3, secondaryHex = 0xFF8B5CF6, accentHex = 0xFF22D3EE,
            textPrimaryHex = 0xFFF5ECFF, textMutedHex = 0xFF947EB3,
            successHex = 0xFF34D399, warningHex = 0xFFFBBF24, errorHex = 0xFFFB7185, borderHex = 0xFF3A2363,
            recommendedAnimation = AnimationType.NEON_WAVE
        ),
        ApexThemeConfig(
            id = "retro_amber", name = "Retro Amber Terminal",
            backgroundHex = 0xFF0F0B04, surfaceHex = 0xFF1A1307, elevatedSurfaceHex = 0xFF281D0B,
            primaryHex = 0xFFFFB000, secondaryHex = 0xFFD97706, accentHex = 0xFFFFCC33,
            textPrimaryHex = 0xFFFFC247, textMutedHex = 0xFF8C6214,
            successHex = 0xFFFFB000, warningHex = 0xFFFF8800, errorHex = 0xFFFF4500, borderHex = 0xFF423010,
            recommendedAnimation = AnimationType.CRT_SCANLINES
        ),
        ApexThemeConfig(
            id = "retro_crt", name = "Retro CRT Phosphor",
            backgroundHex = 0xFF040D0C, surfaceHex = 0xFF0A1D1B, elevatedSurfaceHex = 0xFF112C29,
            primaryHex = 0xFF33FFD6, secondaryHex = 0xFF00B894, accentHex = 0xFF66FFE0,
            textPrimaryHex = 0xFFB8FFF0, textMutedHex = 0xFF4D8A7E,
            successHex = 0xFF33FFD6, warningHex = 0xFFFED330, errorHex = 0xFFFF6B6B, borderHex = 0xFF1C4641,
            recommendedAnimation = AnimationType.CRT_SCANLINES
        ),
        ApexThemeConfig(
            id = "amoled", name = "Midnight AMOLED",
            backgroundHex = 0xFF000000, surfaceHex = 0xFF08080A, elevatedSurfaceHex = 0xFF121216,
            primaryHex = 0xFF00E5FF, secondaryHex = 0xFF7C4DFF, accentHex = 0xFFFFFFFF,
            textPrimaryHex = 0xFFF1F5F9, textMutedHex = 0xFF6B7280,
            successHex = 0xFF00E676, warningHex = 0xFFFFAB00, errorHex = 0xFFFF5252, borderHex = 0xFF1E1E24,
            recommendedAnimation = AnimationType.NONE
        ),
        ApexThemeConfig(
            id = "red_alert", name = "Red Alert SOC",
            backgroundHex = 0xFF0F0607, surfaceHex = 0xFF1A0B0D, elevatedSurfaceHex = 0xFF281115,
            primaryHex = 0xFFFF2E4C, secondaryHex = 0xFFFF6B6B, accentHex = 0xFFFF9F1C,
            textPrimaryHex = 0xFFFFE5E8, textMutedHex = 0xFF99626A,
            successHex = 0xFF2EC4B6, warningHex = 0xFFFF9F1C, errorHex = 0xFFFF2E4C, borderHex = 0xFF421C22,
            recommendedAnimation = AnimationType.RADAR_SWEEP
        ),
        ApexThemeConfig(
            id = "solarized_dark", name = "Solarized Dark",
            backgroundHex = 0xFF002B36, surfaceHex = 0xFF073642, elevatedSurfaceHex = 0xFF0E4452,
            primaryHex = 0xFF2AA198, secondaryHex = 0xFF268BD2, accentHex = 0xFFB58900,
            textPrimaryHex = 0xFFEEE8D5, textMutedHex = 0xFF839496,
            successHex = 0xFF859900, warningHex = 0xFFCB4B16, errorHex = 0xFFDC322F, borderHex = 0xFF1B5361,
            recommendedAnimation = AnimationType.BINARY_RAIN
        ),
        ApexThemeConfig(
            id = "monochrome", name = "Monochrome Developer",
            backgroundHex = 0xFF0A0A0A, surfaceHex = 0xFF141414, elevatedSurfaceHex = 0xFF1F1F1F,
            primaryHex = 0xFFFFFFFF, secondaryHex = 0xFFA3A3A3, accentHex = 0xFFD4D4D4,
            textPrimaryHex = 0xFFFAFAFA, textMutedHex = 0xFF737373,
            successHex = 0xFFE5E5E5, warningHex = 0xFFA3A3A3, errorHex = 0xFFEF4444, borderHex = 0xFF2E2E2E,
            recommendedAnimation = AnimationType.NONE
        ),
        ApexThemeConfig(
            id = "futuristic_glass", name = "Futuristic Glass",
            backgroundHex = 0xFF06101D, surfaceHex = 0xCC112238, elevatedSurfaceHex = 0xD91B3452,
            primaryHex = 0xFF38BDF8, secondaryHex = 0xFF818CF8, accentHex = 0xFF2DD4BF,
            textPrimaryHex = 0xFFF0F9FF, textMutedHex = 0xFF7DD3FC,
            successHex = 0xFF2DD4BF, warningHex = 0xFFFBBF24, errorHex = 0xFFFB7185, borderHex = 0xFF284B70,
            panelOpacity = 0.72f,
            recommendedAnimation = AnimationType.CIRCUIT_PATHS
        )
    )

    fun findById(id: String, customThemes: List<ApexThemeConfig> = emptyList()): ApexThemeConfig {
        val normalized = id.trim().lowercase()
        return (customThemes + builtInThemes).firstOrNull {
            it.id.equals(normalized, ignoreCase = true) ||
                it.name.equals(normalized, ignoreCase = true) ||
                it.name.lowercase().contains(normalized)
        } ?: builtInThemes.first()
    }

    fun toJson(theme: ApexThemeConfig): String {
        return JSONObject().apply {
            put("schema", "apex-theme-v1")
            put("id", theme.id)
            put("name", theme.name)
            put("background", formatHex(theme.backgroundHex))
            put("surface", formatHex(theme.surfaceHex))
            put("elevatedSurface", formatHex(theme.elevatedSurfaceHex))
            put("primary", formatHex(theme.primaryHex))
            put("secondary", formatHex(theme.secondaryHex))
            put("accent", formatHex(theme.accentHex))
            put("textPrimary", formatHex(theme.textPrimaryHex))
            put("textMuted", formatHex(theme.textMutedHex))
            put("success", formatHex(theme.successHex))
            put("warning", formatHex(theme.warningHex))
            put("error", formatHex(theme.errorHex))
            put("border", formatHex(theme.borderHex))
            put("fontChoice", theme.fontChoice.id)
            put("cornerRadiusDp", theme.cornerRadiusDp)
            put("panelOpacity", theme.panelOpacity.toDouble())
            put("animation", theme.recommendedAnimation.id)
        }.toString(2)
    }

    fun parseAndValidateJson(json: String): Result<ApexThemeConfig> = runCatching {
        require(json.length <= 16_384) { "Theme file exceeds 16KB safety limit." }
        val obj = JSONObject(json)
        val name = obj.optString("name").trim()
        require(name.isNotBlank() && name.length <= 40) { "Theme name must be 1-40 characters." }
        val id = obj.optString("id").trim().ifBlank {
            "custom_${name.lowercase().replace(Regex("[^a-z0-9]"), "_")}_${System.currentTimeMillis() % 10000}"
        }
        ApexThemeConfig(
            id = id,
            name = name,
            isBuiltIn = false,
            backgroundHex = parseHexColor(obj.getString("background")),
            surfaceHex = parseHexColor(obj.getString("surface")),
            elevatedSurfaceHex = parseHexColor(obj.optString("elevatedSurface", obj.getString("surface"))),
            primaryHex = parseHexColor(obj.getString("primary")),
            secondaryHex = parseHexColor(obj.optString("secondary", obj.getString("primary"))),
            accentHex = parseHexColor(obj.optString("accent", obj.getString("primary"))),
            textPrimaryHex = parseHexColor(obj.optString("textPrimary", "#E2E8F0")),
            textMutedHex = parseHexColor(obj.optString("textMuted", "#64748B")),
            successHex = parseHexColor(obj.optString("success", "#00FF88")),
            warningHex = parseHexColor(obj.optString("warning", "#F59E0B")),
            errorHex = parseHexColor(obj.optString("error", "#FF4757")),
            borderHex = parseHexColor(obj.optString("border", "#243244")),
            fontChoice = FontChoice.fromId(obj.optString("fontChoice", FontChoice.JETBRAINS_MONO.id)),
            cornerRadiusDp = obj.optInt("cornerRadiusDp", 12).coerceIn(0, 28),
            panelOpacity = obj.optDouble("panelOpacity", 0.88).toFloat().coerceIn(0.35f, 1.0f),
            recommendedAnimation = AnimationType.fromId(obj.optString("animation", AnimationType.FLOATING_PARTICLES.id))
        )
    }

    fun formatHex(argb: Long): String = String.format("#%08X", argb and 0xFFFFFFFFL)

    fun parseHexColor(input: String): Long {
        val clean = input.trim().removePrefix("#")
        require(clean.matches(Regex("^[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$"))) { "Invalid HEX color: $input" }
        return if (clean.length == 6) {
            ("FF$clean").toLong(16)
        } else {
            clean.toLong(16)
        }
    }
}

val LocalApexTheme = staticCompositionLocalOf { ThemeRegistry.builtInThemes.first() }

@Composable
fun ApexLauncherTheme(
    theme: ApexThemeConfig,
    fontChoice: FontChoice = theme.fontChoice,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val family = fontChoice.toFontFamily()
    val displayFamily = if (fontChoice == FontChoice.INTER) SpaceGroteskFamily else family

    val colorScheme = darkColorScheme(
        primary = theme.primary,
        onPrimary = Color(0xFF04070D),
        secondary = theme.secondary,
        onSecondary = Color.White,
        tertiary = theme.accent,
        background = theme.background,
        onBackground = theme.textPrimary,
        surface = theme.surface,
        onSurface = theme.textPrimary,
        surfaceVariant = theme.elevatedSurface,
        onSurfaceVariant = theme.textMuted,
        outline = theme.border,
        error = theme.error,
        onError = Color.White
    )

    val typography = Typography(
        displayLarge = TextStyle(fontFamily = displayFamily, fontWeight = FontWeight.Bold, fontSize = (42 * fontScale).sp, lineHeight = (48 * fontScale).sp),
        displayMedium = TextStyle(fontFamily = displayFamily, fontWeight = FontWeight.Bold, fontSize = (32 * fontScale).sp, lineHeight = (38 * fontScale).sp),
        headlineMedium = TextStyle(fontFamily = displayFamily, fontWeight = FontWeight.SemiBold, fontSize = (22 * fontScale).sp, lineHeight = (28 * fontScale).sp),
        titleLarge = TextStyle(fontFamily = displayFamily, fontWeight = FontWeight.SemiBold, fontSize = (18 * fontScale).sp, lineHeight = (24 * fontScale).sp),
        titleMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = (15 * fontScale).sp, lineHeight = (20 * fontScale).sp),
        bodyLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = (14 * fontScale).sp, lineHeight = (20 * fontScale).sp),
        bodyMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = (13 * fontScale).sp, lineHeight = (18 * fontScale).sp),
        bodySmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = (11 * fontScale).sp, lineHeight = (16 * fontScale).sp),
        labelLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = (13 * fontScale).sp, lineHeight = (18 * fontScale).sp),
        labelSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = (10 * fontScale).sp, lineHeight = (14 * fontScale).sp)
    )

    CompositionLocalProvider(LocalApexTheme provides theme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
