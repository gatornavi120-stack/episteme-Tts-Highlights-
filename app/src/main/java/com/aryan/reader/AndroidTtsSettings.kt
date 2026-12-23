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
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.media3.common.util.UnstableApi
import com.aryan.reader.shared.CloudTtsBackend
import com.aryan.reader.shared.ReaderCloudTtsVoices
import com.aryan.reader.shared.ReaderFishVoice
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
    highlightStyle: TtsHighlightStyleUiState = TtsHighlightStyleUiState(),
    onHighlightStyleChange: (TtsHighlightStyleUiState) -> Unit = {},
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

    var showHighlightSheet by remember { mutableStateOf(false) }
    var activeColorTarget by remember { mutableStateOf<TtsHighlightColorTarget?>(null) }

    CompositionLocalProvider(
        LocalSharedStringResolver provides androidSharedStringResolver(context)
    ) {
        if (!showHighlightSheet) {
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
        } else {
            TtsHighlightSettingsSheet(
                style = highlightStyle,
                onStyleChange = onHighlightStyleChange,
                onOpenColorPicker = { target -> activeColorTarget = target },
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
    }

    // Swapped (never nested) color picker so it never flashes or dismisses a parent dialog.
    val target = activeColorTarget
    if (target != null) {
        val initialColor = when (target) {
            TtsHighlightColorTarget.BACKGROUND -> highlightStyle.backgroundColor
            TtsHighlightColorTarget.TEXT -> highlightStyle.textColor
        }
        val titleRes = when (target) {
            TtsHighlightColorTarget.BACKGROUND -> R.string.tts_highlight_background
            TtsHighlightColorTarget.TEXT -> R.string.tts_highlight_text_color
        }
        ThemeColorPickerDialog(
            initialColor = initialColor,
            title = stringResource(titleRes),
            bgColor = highlightStyle.backgroundColor,
            textColor = highlightStyle.textColor,
            editingColorType = if (target == TtsHighlightColorTarget.BACKGROUND) "bg" else "text",
            onDismiss = { activeColorTarget = null },
            onColorChanged = { picked ->
                val updated = when (target) {
                    TtsHighlightColorTarget.BACKGROUND -> highlightStyle.copy(backgroundColor = picked)
                    TtsHighlightColorTarget.TEXT -> highlightStyle.copy(
                        customTextColorEnabled = true,
                        textColor = picked,
                    )
                }
                onHighlightStyleChange(updated)
                activeColorTarget = null
            },
        )
    }
}

data class TtsHighlightStyleUiState(
    val backgroundColor: Color = Color(0xFFFFEB3B),
    val backgroundOpacity: Float = 0.35f,
    val customTextColorEnabled: Boolean = false,
    val textColor: Color = Color(0xFF000000),
    val textOpacity: Float = 1.0f,
)

enum class TtsHighlightColorTarget {
    BACKGROUND,
    TEXT,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TtsHighlightSettingsSheet(
    style: TtsHighlightStyleUiState,
    onStyleChange: (TtsHighlightStyleUiState) -> Unit,
    onOpenColorPicker: (TtsHighlightColorTarget) -> Unit,
    onBackToTts: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(style) { mutableStateOf(style) }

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
            val previewBg = draft.backgroundColor.copy(alpha = draft.backgroundOpacity.coerceIn(0f, 1f))
            val previewFg = if (draft.customTextColorEnabled) {
                draft.textColor.copy(alpha = draft.textOpacity.coerceIn(0f, 1f))
            } else {
                if (draft.backgroundColor.luminance() > 0.5f) Color.Black else Color.White
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.tts_highlight_preview_label),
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
                            text = stringResource(R.string.tts_highlight_preview_text),
                            color = previewFg,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            // Background color row
            ColorSwatchRow(
                label = stringResource(R.string.tts_highlight_background),
                color = draft.backgroundColor,
                onClick = { onOpenColorPicker(TtsHighlightColorTarget.BACKGROUND) },
            )

            // Background opacity slider
            OpacitySliderRow(
                label = stringResource(R.string.tts_highlight_background_opacity),
                value = draft.backgroundOpacity,
                onValueChange = { draft = draft.copy(backgroundOpacity = it) },
            )

            HorizontalDivider()

            // Custom text color toggle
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
                    color = draft.textColor,
                    onClick = { onOpenColorPicker(TtsHighlightColorTarget.TEXT) },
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
                    onClick = { draft = TtsHighlightStyleUiState() },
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

private const val TTS_SETTINGS_TRACE_TAG = "TTS_DIAGNOSE"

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
