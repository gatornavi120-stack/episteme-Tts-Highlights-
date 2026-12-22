@file:OptIn(ExperimentalMaterial3Api::class) @file:Suppress("KotlinConstantConditions")

package com.aryan.reader

import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import com.aryan.reader.epubreader.PREF_CUSTOM_THEMES
import com.aryan.reader.epubreader.PREF_READER_THEME
import com.aryan.reader.shared.ReaderTextureFilePrefix
import com.aryan.reader.shared.ReaderTheme
import com.aryan.reader.shared.pdf.PdfReverseColorMode
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber
import java.io.File

fun saveReaderThemeId(context: Context, themeId: String) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    prefs.edit { putString(PREF_READER_THEME, themeId) }
}

fun loadReaderThemeId(context: Context): String {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    return prefs.getString(PREF_READER_THEME, "system") ?: "system"
}

const val PREF_GLOBAL_TEXTURE_TRANSPARENCY = "global_texture_transparency"

fun saveGlobalTextureTransparency(context: Context, transparency: Float) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    prefs.edit { putFloat(PREF_GLOBAL_TEXTURE_TRANSPARENCY, transparency) }
}

fun loadGlobalTextureTransparency(context: Context): Float {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    return prefs.getFloat(PREF_GLOBAL_TEXTURE_TRANSPARENCY, 0f)
}

fun getImportedTextures(context: Context): List<String> {
    return try {
        val dir = File(context.filesDir, READER_TEXTURE_DIR)
        if (!dir.exists()) emptyList()
        else dir.listFiles()
            ?.filter { it.isFile }
            ?.map { ReaderTextureFilePrefix + it.absolutePath }
            ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
}

const val PREF_EXCLUDE_IMAGES = "exclude_images"
const val PREF_PDF_REVERSE_COLOR_MODE = "pdf_reverse_color_mode"

fun saveExcludeImages(context: Context, excludeImages: Boolean) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    prefs.edit { putBoolean(PREF_EXCLUDE_IMAGES, excludeImages) }
}

fun loadExcludeImages(context: Context): Boolean {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    return prefs.getBoolean(PREF_EXCLUDE_IMAGES, false)
}

fun savePdfReverseColorMode(context: Context, mode: PdfReverseColorMode) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    prefs.edit { putString(PREF_PDF_REVERSE_COLOR_MODE, mode.id) }
}

fun loadPdfReverseColorMode(context: Context): PdfReverseColorMode {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    return PdfReverseColorMode.fromId(prefs.getString(PREF_PDF_REVERSE_COLOR_MODE, null))
}

const val PREF_TTS_HIGHLIGHT_BG_COLOR = "tts_highlight_bg_color"
const val PREF_TTS_HIGHLIGHT_BG_ALPHA = "tts_highlight_bg_alpha"
const val PREF_TTS_HIGHLIGHT_TEXT_ENABLED = "tts_highlight_text_enabled"
const val PREF_TTS_HIGHLIGHT_TEXT_COLOR = "tts_highlight_text_color"
const val PREF_TTS_HIGHLIGHT_TEXT_ALPHA = "tts_highlight_text_alpha"

data class TtsHighlightStylePrefs(
    val backgroundColor: Color = Color(0xFFFFEB3B),
    val backgroundAlpha: Float = 0.35f,
    val customTextColorEnabled: Boolean = false,
    val textColor: Color = Color.Unspecified,
    val textAlpha: Float = 1f
) {
    val effectiveBackgroundColor: Color
        get() = backgroundColor.copy(alpha = backgroundAlpha.coerceIn(0f, 1f))

    fun effectiveTextColor(fallbackTextColor: Color): Color? {
        if (!customTextColorEnabled) return null
        val base = if (textColor.isSpecified) textColor else fallbackTextColor
        return base.copy(alpha = textAlpha.coerceIn(0f, 1f))
    }
}

fun saveTtsHighlightBgColor(context: Context, color: Color) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    prefs.edit { putInt(PREF_TTS_HIGHLIGHT_BG_COLOR, color.toArgb()) }
}

fun loadTtsHighlightBgColor(context: Context, default: Color = Color(0xFFFFEB3B)): Color {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    return if (prefs.contains(PREF_TTS_HIGHLIGHT_BG_COLOR)) {
        Color(prefs.getInt(PREF_TTS_HIGHLIGHT_BG_COLOR, default.toArgb()))
    } else {
        default
    }
}

fun saveTtsHighlightBgAlpha(context: Context, alpha: Float) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    prefs.edit { putFloat(PREF_TTS_HIGHLIGHT_BG_ALPHA, alpha.coerceIn(0f, 1f)) }
}

fun loadTtsHighlightBgAlpha(context: Context, default: Float = 0.35f): Float {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    return prefs.getFloat(PREF_TTS_HIGHLIGHT_BG_ALPHA, default).coerceIn(0f, 1f)
}

fun saveTtsHighlightTextEnabled(context: Context, enabled: Boolean) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    prefs.edit { putBoolean(PREF_TTS_HIGHLIGHT_TEXT_ENABLED, enabled) }
}

fun loadTtsHighlightTextEnabled(context: Context, default: Boolean = false): Boolean {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    return prefs.getBoolean(PREF_TTS_HIGHLIGHT_TEXT_ENABLED, default)
}

fun saveTtsHighlightTextColor(context: Context, color: Color) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    prefs.edit { putInt(PREF_TTS_HIGHLIGHT_TEXT_COLOR, color.toArgb()) }
}

fun loadTtsHighlightTextColor(context: Context, default: Color = Color.Unspecified): Color {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    return if (prefs.contains(PREF_TTS_HIGHLIGHT_TEXT_COLOR)) {
        Color(prefs.getInt(PREF_TTS_HIGHLIGHT_TEXT_COLOR, Color.Black.toArgb()))
    } else {
        default
    }
}

fun saveTtsHighlightTextAlpha(context: Context, alpha: Float) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    prefs.edit { putFloat(PREF_TTS_HIGHLIGHT_TEXT_ALPHA, alpha.coerceIn(0f, 1f)) }
}

fun loadTtsHighlightTextAlpha(context: Context, default: Float = 1f): Float {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    return prefs.getFloat(PREF_TTS_HIGHLIGHT_TEXT_ALPHA, default).coerceIn(0f, 1f)
}

fun loadTtsHighlightStylePrefs(context: Context): TtsHighlightStylePrefs {
    return TtsHighlightStylePrefs(
        backgroundColor = loadTtsHighlightBgColor(context),
        backgroundAlpha = loadTtsHighlightBgAlpha(context),
        customTextColorEnabled = loadTtsHighlightTextEnabled(context),
        textColor = loadTtsHighlightTextColor(context),
        textAlpha = loadTtsHighlightTextAlpha(context)
    )
}

fun saveTtsHighlightStylePrefs(context: Context, style: TtsHighlightStylePrefs) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    prefs.edit {
        putInt(PREF_TTS_HIGHLIGHT_BG_COLOR, style.backgroundColor.toArgb())
        putFloat(PREF_TTS_HIGHLIGHT_BG_ALPHA, style.backgroundAlpha.coerceIn(0f, 1f))
        putBoolean(PREF_TTS_HIGHLIGHT_TEXT_ENABLED, style.customTextColorEnabled)
        if (style.textColor.isSpecified) {
            putInt(PREF_TTS_HIGHLIGHT_TEXT_COLOR, style.textColor.toArgb())
        } else {
            remove(PREF_TTS_HIGHLIGHT_TEXT_COLOR)
        }
        putFloat(PREF_TTS_HIGHLIGHT_TEXT_ALPHA, style.textAlpha.coerceIn(0f, 1f))
    }
}

fun saveCustomThemes(context: Context, themes: List<ReaderTheme>) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    val jsonArray = JSONArray()
    themes.filter { it.isCustom }.forEach { theme ->
        val obj = JSONObject().apply {
            put("id", theme.id)
            put("name", theme.name)
            put("bgColor", theme.backgroundColor.toArgb())
            put("textColor", theme.textColor.toArgb())
            put("isDark", theme.isDark)
            theme.textureId?.let { put("textureId", it) }
        }
        jsonArray.put(obj)
    }
    prefs.edit { putString(PREF_CUSTOM_THEMES, jsonArray.toString()) }
}

fun loadCustomThemes(context: Context): List<ReaderTheme> {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    val jsonString = prefs.getString(PREF_CUSTOM_THEMES, "[]") ?: "[]"
    val themes = mutableListOf<ReaderTheme>()
    try {
        val jsonArray = JSONArray(jsonString)
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            themes.add(
                ReaderTheme(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    backgroundColor = Color(obj.getInt("bgColor")),
                    textColor = Color(obj.getInt("textColor")),
                    isDark = obj.getBoolean("isDark"),
                    textureId = if (obj.has("textureId")) obj.getString("textureId") else null,
                    isCustom = true
                )
            )
        }
    } catch (e: Exception) {
        Timber.e(e, "Failed to parse custom themes")
    }
    return themes
}
