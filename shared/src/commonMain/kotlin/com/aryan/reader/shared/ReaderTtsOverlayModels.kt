package com.aryan.reader.shared

/**
 * Shared layout states for the reader TTS overlay.
 *
 * Android exposes these as an explicit three-state control and persists the
 * selected state across reader sessions. Keeping the state in common code
 * lets the mobile readers use the same semantics without sharing platform
 * preference APIs or Compose details.
 */
enum class ReaderTtsOverlaySize {
    LARGE,
    MEDIUM,
    SMALL,
}

/**
 * Compose's horizontal bias equivalent for the Android reader overlay.
 * Large and medium remain on the leading side; the compact overlay moves to
 * the trailing side so it leaves more reading area unobstructed.
 */
fun readerTtsOverlayAlignmentBias(size: ReaderTtsOverlaySize): Float =
    if (size == ReaderTtsOverlaySize.SMALL) 1f else 0f

fun readerTtsOverlayAlternativeSizes(size: ReaderTtsOverlaySize): List<ReaderTtsOverlaySize> =
    ReaderTtsOverlaySize.entries.filter { it != size }

fun resolveReaderTtsOverlaySize(savedName: String?): ReaderTtsOverlaySize =
    ReaderTtsOverlaySize.entries.firstOrNull { it.name == savedName }
        ?: ReaderTtsOverlaySize.LARGE

const val DEFAULT_TTS_HIGHLIGHT_BACKGROUND_HEX = "#FFEB3B"
const val DEFAULT_TTS_HIGHLIGHT_BACKGROUND_OPACITY = 0.35f
const val DEFAULT_TTS_HIGHLIGHT_TEXT_HEX = "#000000"
const val DEFAULT_TTS_HIGHLIGHT_TEXT_OPACITY = 1.0f

val TTS_HIGHLIGHT_PRESET_COLORS: List<String> = listOf(
    "#FFEB3B", // Yellow
    "#80DEEA", // Cyan
    "#A5D6A7", // Mint
    "#F48FB1", // Rose
    "#CE93D8", // Lavender
    "#FFCC80", // Amber
)

/**
 * Platform-agnostic TTS highlight style shared across Android, iOS, and Desktop.
 */
data class ReaderTtsHighlightStyle(
    val backgroundColorHex: String = DEFAULT_TTS_HIGHLIGHT_BACKGROUND_HEX,
    val backgroundOpacity: Float = DEFAULT_TTS_HIGHLIGHT_BACKGROUND_OPACITY,
    val customTextColorEnabled: Boolean = false,
    val textColorHex: String = DEFAULT_TTS_HIGHLIGHT_TEXT_HEX,
    val textOpacity: Float = DEFAULT_TTS_HIGHLIGHT_TEXT_OPACITY,
)

enum class ReaderTtsHighlightColorTarget {
    BACKGROUND,
    TEXT,
}

fun normalizeTtsHighlightColorHex(
    raw: String?,
    fallback: String = DEFAULT_TTS_HIGHLIGHT_BACKGROUND_HEX,
): String {
    val cleaned = raw?.trim()?.uppercase().orEmpty()
    val withHash = if (cleaned.startsWith("#")) cleaned else "#$cleaned"
    val hexRegex = Regex("^#[0-9A-F]{6}$")
    return if (hexRegex.matches(withHash)) withHash else fallback
}

fun normalizeTtsHighlightOpacity(
    value: Float?,
    fallback: Float = DEFAULT_TTS_HIGHLIGHT_BACKGROUND_OPACITY,
): Float {
    val v = value ?: fallback
    return if (v.isNaN()) fallback else v.coerceIn(0f, 1f)
}
