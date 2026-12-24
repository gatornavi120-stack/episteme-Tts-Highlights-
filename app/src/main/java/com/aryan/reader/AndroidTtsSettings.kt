package com.aryan.reader

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.media3.common.util.UnstableApi
import com.aryan.reader.shared.CloudTtsBackend
import com.aryan.reader.shared.DEFAULT_TTS_HIGHLIGHT_BACKGROUND_HEX
import com.aryan.reader.shared.DEFAULT_TTS_HIGHLIGHT_BACKGROUND_OPACITY
import com.aryan.reader.shared.DEFAULT_TTS_HIGHLIGHT_TEXT_HEX
import com.aryan.reader.shared.DEFAULT_TTS_HIGHLIGHT_TEXT_OPACITY
import com.aryan.reader.shared.ReaderCloudTtsVoices
import com.aryan.reader.shared.ReaderFishVoice
import com.aryan.reader.shared.ReaderTtsHighlightColorTarget
import com.aryan.reader.shared.ReaderTtsHighlightStyle
import com.aryan.reader.shared.normalizeTtsHighlightColorHex
import com.aryan.reader.shared.normalizeTtsHighlightOpacity
import com.aryan.reader.shared.resolveCloudTtsBackend
import com.aryan.reader.shared.ui.LocalSharedStringResolver
import com.aryan.reader.shared.ui.SharedMobileReaderTtsSettingsSheet
import com.aryan.reader.shared.ui.toggleSharedMobileTtsVoiceFavorite
import com.aryan.reader.tts.AndroidSharedMobileEpubCloudTts
import com.aryan.reader.tts.SharedMobileEpubTtsAdapter
import com.aryan.reader.tts.TtsPlaybackManager
import com.aryan.reader.tts.googleCloudWorkerTtsUrl
import com.aryan.reader.tts.loadCloudVoiceLanguage
import com.aryan.reader.tts.loadTtsFavoriteVoices
import com.aryan.reader.tts.saveCloudVoiceLanguage
import com.aryan.reader.tts.saveTtsFavoriteVoices
import com.aryan.reader.tts.saveTtsSpeakerName
import timber.log.Timber
import kotlin.math.roundToInt

/**
 * Android's TTS voice/engine settings, hosted on the shared sheet, plus a dedicated
 * non-nested highlight color/opacity editor sheet so TTS highlighting stays decoupled from
 * `ReaderThemePanel` without nested `Dialog` flashing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@UnstableApi
@Composable
fun TtsSettingsSheet(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    currentMode: TtsPlaybackManager.TtsMode,
    onModeChange: (TtsPlaybackManager.TtsMode) -> Unit,
    currentSpeakerId: String,
    onSpeakerChange: (String) -> Unit,
    isTtsActive: Boolean,
    isVoiceChangeLocked: Boolean = isTtsActive,
    getAuthToken: suspend () -> String?,
    bookTitle: String,
    loadDeviceVoiceName: (Context) -> String? = ::loadNativeVoice,
    saveDeviceVoiceName: (Context, String?) -> Unit = ::saveNativeVoice,
    saveCloudVoiceName: (Context, String) -> Unit = ::saveTtsSpeakerName,
    highlightStyle: ReaderTtsHighlightStyle = ReaderTtsHighlightStyle(),
    onHighlightStyleChange: (ReaderTtsHighlightStyle) -> Unit = {},
    showHighlightSheetInitially: Boolean = false,
) {
    if (!isVisible) return
    val context = LocalContext.current
    val cloudAvailable = !androidTtsSettingsDeviceOnly(
        isOssFlavor = BuildConfig.FLAVOR == "oss",
        byokCloudTtsAvailable = isByokCloudTtsAvailable(context),
    )
    val localTts = remember(context) { SharedMobileEpubTtsAdapter(context) }
    DisposableEffect(localTts) {
        onDispose { localTts.release() }
    }
    var deviceVoice by remember(context, loadDeviceVoiceName) {
        mutableStateOf(loadDeviceVoiceName(context))
    }
    LaunchedEffect(localTts) {
        localTts.loadAvailableVoices { clearedVoice ->
            if (deviceVoice != clearedVoice) {
                deviceVoice = clearedVoice
                saveDeviceVoiceName(context, clearedVoice)
            }
        }
    }
    val byok = remember(context) { loadAiByokSettings(context).sanitized() }
    val backend = remember(byok) { resolveCloudTtsBackend(byok) }
    val expectFishVoices = !androidTtsCloudCatalogIsStaticGemini(backend)
    var fishVoicesLoading by remember(backend) { mutableStateOf(expectFishVoices) }
    var fishVoices by remember(backend) { mutableStateOf<List<ReaderFishVoice>>(emptyList()) }
    LaunchedEffect(backend, cloudAvailable) {
        if (!cloudAvailable || !expectFishVoices) {
            fishVoices = emptyList()
            fishVoicesLoading = false
            return@LaunchedEffect
        }
        fishVoicesLoading = true
        fishVoices = if (backend == CloudTtsBackend.FISH_BYOK) {
            fetchFishVoices(byok.fishKey)
        } else {
            fetchCloudFishVoices(googleCloudWorkerTtsUrl, getAuthToken())
        }
        fishVoicesLoading = false
    }
    var favoriteVoiceIds by remember(context) { mutableStateOf(loadTtsFavoriteVoices(context)) }
    var cloudVoiceLanguage by remember(context) { mutableStateOf(loadCloudVoiceLanguage(context)) }
    val currentVoiceId = rememberUpdatedState(currentSpeakerId)
    val cloudTts = remember(context, cloudAvailable, bookTitle) {
        if (!cloudAvailable) {
            null
        } else {
            AndroidSharedMobileEpubCloudTts(
                context = context,
                getAuthToken = getAuthToken,
                onVoiceSelected = { voiceId ->
                    androidTtsCloudVoiceName(voiceId, backend, fishVoices)
                        ?.let { name -> saveCloudVoiceName(context, name) }
                },
                cacheBookTitle = { bookTitle },
                currentVoiceId = { currentVoiceId.value },
            )
        }
    }
    DisposableEffect(cloudTts) {
        onDispose { cloudTts?.release() }
    }

    var showHighlightSheet by remember { mutableStateOf(showHighlightSheetInitially) }
    LaunchedEffect(showHighlightSheetInitially) {
        if (showHighlightSheetInitially) {
            showHighlightSheet = true
        }
    }
    var activeColorTarget by remember { mutableStateOf<ReaderTtsHighlightColorTarget?>(null) }

    CompositionLocalProvider(
        LocalSharedStringResolver provides androidSharedStringResolver(context)
    ) {
        val target = activeColorTarget
        when {
            target != null -> {
                val bgColor = parseHexColor(highlightStyle.backgroundColorHex, Color(0xFFFFEB3B))
                val textColor = parseHexColor(highlightStyle.textColorHex, Color(0xFF000000))
                val initialColor = when (target) {
                    ReaderTtsHighlightColorTarget.BACKGROUND -> bgColor
                    ReaderTtsHighlightColorTarget.TEXT -> textColor
                }
                val titleRes = when (target) {
                    ReaderTtsHighlightColorTarget.BACKGROUND -> R.string.tts_highlight_background
                    ReaderTtsHighlightColorTarget.TEXT -> R.string.tts_highlight_text_color
                }
                ThemeColorPickerDialog(
                    initialColor = initialColor,
                    title = stringResource(titleRes),
                    bgColor = bgColor,
                    textColor = textColor,
                    editingColorType = if (target == ReaderTtsHighlightColorTarget.BACKGROUND) "bg" else "text",
                    onDismiss = { activeColorTarget = null },
                    onColorChanged = { picked ->
                        val pickedHex = colorToHex(picked)
                        val updated = when (target) {
                            ReaderTtsHighlightColorTarget.BACKGROUND -> highlightStyle.copy(backgroundColorHex = pickedHex)
                            ReaderTtsHighlightColorTarget.TEXT -> highlightStyle.copy(
                                customTextColorEnabled = true,
                                textColorHex = pickedHex,
                            )
                        }
                        saveTtsHighlightStyle(context, updated)
                        onHighlightStyleChange(updated)
                        activeColorTarget = null
                    },
                )
            }
            showHighlightSheet -> {
                AndroidTtsHighlightSettingsSheet(
                    style = highlightStyle,
                    onStyleChange = { updated ->
                        saveTtsHighlightStyle(context, updated)
                        onHighlightStyleChange(updated)
                    },
                    onOpenColorPicker = { pickerTarget -> activeColorTarget = pickerTarget },
                    onBackToTts = {
                        activeColorTarget = null
                        showHighlightSheet = false
                    },
                    onDismiss = {
                        activeColorTarget = null
                        showHighlightSheet = false
                        onDismiss()
                    },
                )
            }
            else -> {
                SharedMobileReaderTtsSettingsSheet(
                    tts = localTts,
                    onDismiss = onDismiss,
                    cloudTts = cloudTts,
                    cloudTtsModeEnabled = currentMode == TtsPlaybackManager.TtsMode.CLOUD,
                    onCloudTtsModeChange = { isCloud ->
                        onModeChange(
                            if (isCloud) TtsPlaybackManager.TtsMode.CLOUD
                            else TtsPlaybackManager.TtsMode.BASE
                        )
                    },
                    cloudTtsVoiceId = currentSpeakerId,
                    onCloudTtsVoiceChange = onSpeakerChange,
                    onClearCloudTtsCache = { cloudTts?.clearCache() },
                    fishVoices = fishVoices,
                    expectFishVoices = expectFishVoices,
                    fishVoicesLoading = fishVoicesLoading,
                    favoriteCloudVoiceIds = favoriteVoiceIds,
                    onToggleFavoriteCloudVoice = { voiceId ->
                        favoriteVoiceIds = toggleSharedMobileTtsVoiceFavorite(favoriteVoiceIds, voiceId)
                        saveTtsFavoriteVoices(context, favoriteVoiceIds)
                    },
                    cloudVoiceLanguage = cloudVoiceLanguage,
                    onCloudVoiceLanguageChange = { language ->
                        cloudVoiceLanguage = language
                        saveCloudVoiceLanguage(context, language)
                    },
                    onClearCloudVoiceSamples = { cloudTts?.clearVoiceSamples() },
                    deviceVoiceIdentifier = deviceVoice,
                    onDeviceVoiceChange = { voice ->
                        deviceVoice = voice
                        saveDeviceVoiceName(context, voice)
                    },
                    voiceChangeLocked = isVoiceChangeLocked,
                    trace = { line -> Timber.tag(TTS_SETTINGS_TRACE_TAG).d(line) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AndroidTtsHighlightSettingsSheet(
    style: ReaderTtsHighlightStyle,
    onStyleChange: (ReaderTtsHighlightStyle) -> Unit,
    onOpenColorPicker: (ReaderTtsHighlightColorTarget) -> Unit,
    onBackToTts: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf(style) }
    LaunchedEffect(style) {
        draft = style
    }

    val draftBgColor = remember(draft.backgroundColorHex) {
        parseHexColor(draft.backgroundColorHex, Color(0xFFFFEB3B))
    }
    val draftTextColor = remember(draft.textColorHex) {
        parseHexColor(draft.textColorHex, Color(0xFF000000))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.tts_highlight_colors_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = onBackToTts) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                    )
                }
            }

            // Live preview
            val previewBg = draftBgColor.copy(alpha = draft.backgroundOpacity.coerceIn(0f, 1f))
            val previewFg = if (draft.customTextColorEnabled) {
                draftTextColor.copy(alpha = draft.textOpacity.coerceIn(0f, 1f))
            } else {
                if (draftBgColor.luminance() > 0.5f) Color.Black else Color.White
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(previewBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Sample highlighted sentence during read-aloud.",
                            color = previewFg,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            ColorSwatchRow(
                label = stringResource(R.string.tts_highlight_background),
                color = draftBgColor,
                onClick = { onOpenColorPicker(ReaderTtsHighlightColorTarget.BACKGROUND) },
            )

            OpacitySliderRow(
                label = stringResource(R.string.tts_highlight_background_opacity),
                value = draft.backgroundOpacity,
                onValueChange = { draft = draft.copy(backgroundOpacity = it) },
            )

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.tts_highlight_custom_text_color),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = draft.customTextColorEnabled,
                    onCheckedChange = { draft = draft.copy(customTextColorEnabled = it) },
                )
            }

            if (draft.customTextColorEnabled) {
                ColorSwatchRow(
                    label = stringResource(R.string.tts_highlight_text_color),
                    color = draftTextColor,
                    onClick = { onOpenColorPicker(ReaderTtsHighlightColorTarget.TEXT) },
                )
                OpacitySliderRow(
                    label = stringResource(R.string.tts_highlight_text_opacity),
                    value = draft.textOpacity,
                    onValueChange = { draft = draft.copy(textOpacity = it) },
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { draft = ReaderTtsHighlightStyle() },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.tts_highlight_reset))
                }
                TextButton(onClick = onBackToTts) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        onStyleChange(draft)
                        onBackToTts()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), CircleShape),
            )
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun OpacitySliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    val pct = (value.coerceIn(0f, 1f) * 100f).roundToInt()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            valueRange = 0f..1f,
        )
    }
}

private fun parseHexColor(hex: String, fallback: Color): Color {
    val cleaned = hex.removePrefix("#").trim()
    val rgb = cleaned.toLongOrNull(16) ?: return fallback
    return Color(0xFF000000 or (rgb and 0xFFFFFF))
}

private fun colorToHex(color: Color): String {
    val rgb = color.toArgb() and 0xFFFFFF
    return "#%06X".format(rgb)
}

private const val TTS_SETTINGS_TRACE_TAG = "TTS_DIAGNOSE"
private const val PREF_TTS_HIGHLIGHT_BG_HEX = "tts_highlight_bg_hex"
private const val PREF_TTS_HIGHLIGHT_BG_OPACITY = "tts_highlight_bg_opacity"
private const val PREF_TTS_HIGHLIGHT_CUSTOM_TEXT = "tts_highlight_custom_text_enabled"
private const val PREF_TTS_HIGHLIGHT_TEXT_HEX = "tts_highlight_text_hex"
private const val PREF_TTS_HIGHLIGHT_TEXT_OPACITY = "tts_highlight_text_opacity"

fun loadTtsHighlightStyle(context: Context): ReaderTtsHighlightStyle {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    return ReaderTtsHighlightStyle(
        backgroundColorHex = normalizeTtsHighlightColorHex(
            prefs.getString(PREF_TTS_HIGHLIGHT_BG_HEX, DEFAULT_TTS_HIGHLIGHT_BACKGROUND_HEX),
            DEFAULT_TTS_HIGHLIGHT_BACKGROUND_HEX,
        ),
        backgroundOpacity = normalizeTtsHighlightOpacity(
            prefs.getFloat(PREF_TTS_HIGHLIGHT_BG_OPACITY, DEFAULT_TTS_HIGHLIGHT_BACKGROUND_OPACITY),
            DEFAULT_TTS_HIGHLIGHT_BACKGROUND_OPACITY,
        ),
        customTextColorEnabled = prefs.getBoolean(PREF_TTS_HIGHLIGHT_CUSTOM_TEXT, false),
        textColorHex = normalizeTtsHighlightColorHex(
            prefs.getString(PREF_TTS_HIGHLIGHT_TEXT_HEX, DEFAULT_TTS_HIGHLIGHT_TEXT_HEX),
            DEFAULT_TTS_HIGHLIGHT_TEXT_HEX,
        ),
        textOpacity = normalizeTtsHighlightOpacity(
            prefs.getFloat(PREF_TTS_HIGHLIGHT_TEXT_OPACITY, DEFAULT_TTS_HIGHLIGHT_TEXT_OPACITY),
            DEFAULT_TTS_HIGHLIGHT_TEXT_OPACITY,
        ),
    )
}

fun saveTtsHighlightStyle(context: Context, style: ReaderTtsHighlightStyle) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    prefs.edit {
        putString(
            PREF_TTS_HIGHLIGHT_BG_HEX,
            normalizeTtsHighlightColorHex(style.backgroundColorHex, DEFAULT_TTS_HIGHLIGHT_BACKGROUND_HEX),
        )
        putFloat(
            PREF_TTS_HIGHLIGHT_BG_OPACITY,
            normalizeTtsHighlightOpacity(style.backgroundOpacity, DEFAULT_TTS_HIGHLIGHT_BACKGROUND_OPACITY),
        )
        putBoolean(PREF_TTS_HIGHLIGHT_CUSTOM_TEXT, style.customTextColorEnabled)
        putString(
            PREF_TTS_HIGHLIGHT_TEXT_HEX,
            normalizeTtsHighlightColorHex(style.textColorHex, DEFAULT_TTS_HIGHLIGHT_TEXT_HEX),
        )
        putFloat(
            PREF_TTS_HIGHLIGHT_TEXT_OPACITY,
            normalizeTtsHighlightOpacity(style.textOpacity, DEFAULT_TTS_HIGHLIGHT_TEXT_OPACITY),
        )
    }
}

internal fun androidTtsSettingsDeviceOnly(
    isOssFlavor: Boolean,
    byokCloudTtsAvailable: Boolean,
): Boolean = isOssFlavor && !byokCloudTtsAvailable

internal fun androidTtsCloudCatalogIsStaticGemini(backend: CloudTtsBackend): Boolean =
    backend == CloudTtsBackend.GEMINI_BYOK

internal fun androidTtsCloudVoiceName(
    voiceId: String,
    backend: CloudTtsBackend,
    fishVoices: List<ReaderFishVoice>,
): String? = if (androidTtsCloudCatalogIsStaticGemini(backend)) {
    ReaderCloudTtsVoices.firstOrNull { it.id == voiceId }?.name?.takeIf { it.isNotBlank() }
} else {
    fishVoices.firstOrNull { voice -> voice.referenceId == voiceId || voice.id == voiceId }
        ?.title
        ?.takeIf { it.isNotBlank() }
}

fun loadNativeVoice(context: Context): String? {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    return prefs.getString(PREF_NATIVE_TTS_VOICE, null)
}

internal fun saveNativeVoice(context: Context, @Suppress("SameParameterValue") voiceName: String?) {
    val prefs = context.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    if (voiceName == null) {
        prefs.edit { remove(PREF_NATIVE_TTS_VOICE) }
    } else {
        prefs.edit { putString(PREF_NATIVE_TTS_VOICE, voiceName) }
    }
}
