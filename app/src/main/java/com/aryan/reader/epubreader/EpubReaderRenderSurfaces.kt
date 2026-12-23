// EpubReaderRenderSurfaces.kt
package com.aryan.reader.epubreader

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.view.Window
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsEndWidth
import androidx.compose.foundation.layout.windowInsetsStartWidth
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.util.UnstableApi
import com.aryan.reader.BookWordReplacementsSheet
import com.aryan.reader.BuildConfig
import com.aryan.reader.BuiltInThemes
import com.aryan.reader.MainViewModel
import com.aryan.reader.R
import com.aryan.reader.ReaderBrightnessEffect
import com.aryan.reader.ReaderBrightnessSheet
import com.aryan.reader.ReaderFileInfoDialogs
import com.aryan.reader.ReaderScreenOrientationEffect
import com.aryan.reader.ReaderScreenOrientationSheet
import com.aryan.reader.ReaderThemePanel
import com.aryan.reader.RenderMode
import com.aryan.reader.SummaryCacheManager
import com.aryan.reader.TtsSettingsSheet
import com.aryan.reader.TtsWordReplacementsSheet
import com.aryan.reader.areReaderAiFeaturesEnabled
import com.aryan.reader.copyPlainTextToClipboard
import com.aryan.reader.countWords
import com.aryan.reader.data.CustomFontEntity
import com.aryan.reader.epub.EpubBook
import com.aryan.reader.epub.EpubChapter
import com.aryan.reader.epub.EpubFragmentLookup
import com.aryan.reader.epub.hasReadableExtractedContent
import com.aryan.reader.epub.plainTextCharacterCount
import com.aryan.reader.fetchAiDefinition
import com.aryan.reader.isByokCloudTtsAvailable
import com.aryan.reader.isByokTtsReady
import com.aryan.reader.loadBookReplacementPreferences
import com.aryan.reader.loadCustomThemes
import com.aryan.reader.loadEpubRightToLeftPagination
import com.aryan.reader.loadGlobalTextureTransparency
import com.aryan.reader.loadReaderBrightnessSettings
import com.aryan.reader.loadReaderScreenOrientationMode
import com.aryan.reader.loadReaderSliderToggled
import com.aryan.reader.loadReaderTextureBitmap
import com.aryan.reader.loadReaderThemeId
import com.aryan.reader.loadTtsReplacementPreferences
import com.aryan.reader.paginatedreader.BookPaginator
import com.aryan.reader.paginatedreader.CssParser
import com.aryan.reader.paginatedreader.HeaderBlock
import com.aryan.reader.paginatedreader.IPaginator
import com.aryan.reader.paginatedreader.ListItemBlock
import com.aryan.reader.paginatedreader.Locator
import com.aryan.reader.paginatedreader.LocatorConverter
import com.aryan.reader.paginatedreader.NativeVerticalLocation
import com.aryan.reader.paginatedreader.NativeVerticalReaderScreen
import com.aryan.reader.paginatedreader.PaginatedReaderScreen
import com.aryan.reader.paginatedreader.rememberChapterHighlightIndexes
import com.aryan.reader.paginatedreader.resolveWebViewHighlightAnchor
import com.aryan.reader.paginatedreader.ParagraphBlock
import com.aryan.reader.paginatedreader.QuoteBlock
import com.aryan.reader.paginatedreader.TextContentBlock
import com.aryan.reader.paginatedreader.TtsChunk
import com.aryan.reader.paginatedreader.buildEpubFontFaceCss
import com.aryan.reader.paginatedreader.data.BookCacheDatabase
import com.aryan.reader.paginatedreader.locatorForPersistence
import com.aryan.reader.paginatedreader.nativeVerticalChapterPageInfo
import com.aryan.reader.paginatedreader.nativeVerticalProgressForCompatPage
import com.aryan.reader.paginatedreader.semanticBlockModule
import com.aryan.reader.readerSliderBookmarkPosition
import com.aryan.reader.readerSliderChromeColors
import com.aryan.reader.readerSliderToggleState
import com.aryan.reader.rememberSearchState
import com.aryan.reader.saveBookReplacementPreferences
import com.aryan.reader.saveCustomThemes
import com.aryan.reader.saveEpubRightToLeftPagination
import com.aryan.reader.saveGlobalTextureTransparency
import com.aryan.reader.saveReaderBrightnessSettings
import com.aryan.reader.saveReaderScreenOrientationMode
import com.aryan.reader.saveReaderSliderToggled
import com.aryan.reader.saveReaderThemeId
import com.aryan.reader.saveTtsReplacementPreferences
import com.aryan.reader.shared.AiDefinitionResult
import com.aryan.reader.shared.LocalEInkDisplay
import com.aryan.reader.shared.LocalEInkDisplayController
import com.aryan.reader.shared.shouldFullRefresh
import com.aryan.reader.shared.eInkHighlightCssColor
import com.aryan.reader.shared.reader.readerEInkDocumentCss
import com.aryan.reader.shared.EpubBlockPosition
import com.aryan.reader.shared.EpubVisibleTextRange
import com.aryan.reader.shared.ReaderAutoScrollBoundaryAction
import com.aryan.reader.shared.ReaderBookReplacementPreferences
import com.aryan.reader.shared.ReaderLocator as SharedReaderLocator
import com.aryan.reader.shared.readerAutoScrollBoundaryAction
import com.aryan.reader.shared.ReaderMotionPolicy
import com.aryan.reader.shared.hasSpendableBalance
import com.aryan.reader.shared.ReaderSearchState as SearchState
import com.aryan.reader.shared.ReaderTtsReplacementPreferences
import com.aryan.reader.shared.SearchResult
import com.aryan.reader.shared.SummarizationResult
import com.aryan.reader.shared.findEpubBookmarkForLocation
import com.aryan.reader.shared.reader.MobileEpubReaderBackAction
import com.aryan.reader.shared.reader.ReaderJumpHistory
import com.aryan.reader.shared.reader.SharedPlaybackFragment
import com.aryan.reader.shared.reader.mobileEpubChapterScrollFraction
import com.aryan.reader.shared.reader.mobileEpubCharacterDisplayProgress
import com.aryan.reader.shared.reader.mobileEpubCharacterProgress
import com.aryan.reader.shared.reader.selectMobileEpubReaderBackAction
import com.aryan.reader.shared.ui.SharedMobileReaderDrawer
import com.aryan.reader.shared.ui.SharedMobileReaderRecoveryGate
import com.aryan.reader.shared.ui.SharedMobileReaderScaffold
import com.aryan.reader.shared.ui.rememberReaderMotionPolicy
import com.aryan.reader.shared.ui.SharedMobileEpubChapterChangeIndicator
import com.aryan.reader.shouldRenderReaderSlider
import com.aryan.reader.tts.SpeakerSamplePlayer
import com.aryan.reader.tts.TtsController
import com.aryan.reader.tts.TtsPlaybackManager
import com.aryan.reader.tts.loadReaderTtsOverlaySize
import com.aryan.reader.tts.loadTtsMode
import com.aryan.reader.tts.readerTtsOverlayAlignmentBias
import com.aryan.reader.tts.saveReaderTtsOverlaySize
import com.aryan.reader.tts.splitTextIntoChunksWithSourceOffsets
import com.aryan.reader.withTtsReplacements
import java.io.File
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import timber.log.Timber

private const val TAG_LINK_NAV = "LINK_NAV"
private const val TAG_VERTICAL_JITTER = "EpubVerticalJitter"
private const val TAG_STABLE_PAGE_NAV = "StablePageNav"
private const val TAG_PAGINATED_HIGHLIGHT_DIAG = "PaginatedHighlightDiag"
private val IMAGE_TAG_COUNT_REGEX = Regex("""(?i)<img\b""")

@Suppress("UNUSED_PARAMETER", "LargeClass", "UnusedVariable")
@Composable
internal fun EpubReaderRenderSurfaces(
    addBookmarkRequestState: MutableState<Boolean>,
    bookReplacementPreferencesState: MutableState<ReaderBookReplacementPreferences>,
    bookmarksState: MutableState<Set<Bookmark>>,
    cfiToLoadState: MutableState<String?>,
    chapterChunkElementCountsState: MutableState<List<Int>>,
    chapterChunkElementStartIndicesState: MutableState<List<Int>>,
    chapterChunksState: MutableState<List<String>>,
    chapterHeadState: MutableState<String>,
    currentChapterIndexState: MutableState<Int>,
    currentClientHeightValueState: MutableState<Int>,
    currentHighlightPaletteState: MutableState<List<Int>>,
    currentRenderModeState: MutableState<RenderMode>,
    currentScrollHeightValueState: MutableState<Int>,
    currentScrollYPositionState: MutableState<Int>,
    fragmentToLoadState: MutableState<String?>,
    imageToLoadState: MutableState<EpubReaderImageReference?>,
    initialScrollTargetForChapterState: MutableState<ChapterScrollPosition?>,
    isAutoScrollModeActiveState: MutableState<Boolean>,
    isAutoScrollPlayingState: MutableState<Boolean>,
    autoScrollAdvanceChaptersState: State<Boolean>,
    isChapterParsingState: MutableState<Boolean>,
    isChapterReadyForBookmarkCheckState: MutableState<Boolean>,
    webViewContentRevisionState: MutableIntState,
    isMusicianModeState: MutableState<Boolean>,
    isPagerInitializedState: MutableState<Boolean>,
    isRecapLoadingState: MutableState<Boolean>,
    isRequestingRecapCfiState: MutableState<Boolean>,
    isSavingAndExitingState: MutableState<Boolean>,
    isSummarizationLoadingState: MutableState<Boolean>,
    isSwitchingToPaginatedState: MutableState<Boolean>,
    isVerticalRestoreSettledState: MutableState<Boolean>,
    lastHighlightClickTimeState: MutableState<Long>,
    lastKnownLocatorState: MutableState<Locator?>,
    lastScrollHideTimeState: MutableState<Long>,
    loadUpToChunkIndexState: MutableState<Int>,
    loadedChunkCountState: MutableState<Int>,
    nativeVerticalCurrentPageState: MutableState<Int>,
    nativeVerticalLocationState: MutableState<NativeVerticalLocation?>,
    nativeVerticalProgressState: MutableState<Float>,
    nativeVerticalTotalPagesState: MutableState<Int>,
    paginatedExplicitNavigationAnchorState: MutableState<Locator?>,
    paginatedExplicitNavigationEpochState: MutableState<Long>,
    paginatorState: MutableState<IPaginator?>,
    pullToNextProgressState: MutableState<Float>,
    pullToPrevProgressState: MutableState<Float>,
    recapResultState: MutableState<SummarizationResult?>,
    searchHighlightTargetState: MutableState<SearchResult?>,
    showAiHubSheetState: MutableState<Boolean>,
    showBarsState: MutableState<Boolean>,
    showDictionaryUpsellDialogState: MutableState<Boolean>,
    summarizationResultState: MutableState<SummarizationResult?>,
    topVisibleChunkIndexState: MutableState<Int>,
    ttsChapterIndexState: MutableState<Int?>,
    ttsShouldStartOnChapterLoadState: MutableState<Boolean>,
    userStoppedTtsState: MutableState<Boolean>,
    webViewRefForTtsState: MutableState<WebView?>,
    activeTextureAlpha: Float,
    activeTextureId: String?,
    bookId: String,
    bookReplacementSignature: String,
    chapters: List<EpubChapter>,
    containerFocusRequester: FocusRequester,
    context: Context,
    currentPageInChapter: Int,
    dragThresholdPx: Float,
    effectiveBg: Color,
    effectiveText: Color,
    epubFontFaceCss: String,
    focusManager: FocusManager,
    format: EpubReaderFormatState,
    pageInfoBarHeight: Dp,
    prefs: EpubReaderReadingPrefsState,
    readerCacheBookId: String,
    scope: CoroutineScope,
    summaryCacheManager: SummaryCacheManager,
    totalBookLengthChars: Long,
    verticalScrollRequests: EpubReaderVerticalScrollRequests,
    window: Window?,
    motionPolicy: ReaderMotionPolicy,
    navigation: EpubReaderNavigationState,
    searchState: SearchState,
    locatorConverter: LocatorConverter,
    paginatedPagerState: PagerState,
    userHighlights: SnapshotStateList<UserHighlight>,
    epubBook: EpubBook,
    viewModel: MainViewModel,
    isNativeVerticalMode: Boolean,
    isDarkTheme: Boolean,
    isProUser: Boolean,
    credits: Int,
    walletMicros: Long = 0L,
    walletMigrated: Boolean = false,
    coverImagePath: String?,
    onSavePosition: (Locator, String?, Float) -> Unit,
    onRenderModeChange: (RenderMode) -> Unit,
    onNavigateBack: () -> Unit,
    currentChapterInPaginatedMode: Int?,
    latestChapterIndex: Int,
    ttsState: TtsPlaybackManager.TtsState,
    mediaOverlayFragment: SharedPlaybackFragment? = null,
    ttsController: TtsController,
    ttsReplacementPreferences: ReaderTtsReplacementPreferences,
    totalPagesInCurrentChapter: Int,
    clearPendingTtsRelocationStateFn: (String) -> Unit,
    detachVerticalReaderFromTtsFn: (String) -> Unit,
    logTtsChapterDiagFn: (String) -> Unit,
    isActiveReaderTtsForCurrentBookFn: () -> Boolean,
    currentEpubJumpLocatorFn: () -> SharedReaderLocator?,
    currentNativeVerticalLocatorFn: () -> Locator?,
    requestNativeVerticalLocatorScrollFn: (Locator?, Int?, Int?, Boolean) -> Unit,
    triggerAutoScrollTempPauseFn: (Long) -> Unit,
    fragmentJumpLocatorFn: (Int, String?, String?) -> SharedReaderLocator,
    paginatedJumpLocatorForPageFn: (Int, Locator?, Int?, Boolean) -> SharedReaderLocator?,
    recordEpubJumpFn: (SharedReaderLocator?, SharedReaderLocator?) -> Unit,
    startTtsFromSelectionPaginatedFn: (String, Int, Int?) -> Unit,
    onSearchLookupFn: (String) -> Unit,
    onTranslateLookupFn: (String) -> Unit,
    onDictionaryLookupFn: (String) -> Unit,
    onUpdateHighlightPaletteFn: (Int, Int) -> Unit,
    onHighlightColorChangeFn: (UserHighlight, Int) -> Unit,
    onHighlightStyleChangeFn: (UserHighlight, HighlightStyle) -> Unit,
    runRecapFn: (Int, Int) -> Unit,
    onBookmarksUserEdited: () -> Unit = {},
    ttsHighlightColorOverride: Color? = null,
) {
    var addBookmarkRequest by addBookmarkRequestState
    var bookReplacementPreferences by bookReplacementPreferencesState
    var bookmarks by bookmarksState
    var cfiToLoad by cfiToLoadState
    var chapterChunkElementCounts by chapterChunkElementCountsState
    var chapterChunkElementStartIndices by chapterChunkElementStartIndicesState
    var chapterChunks by chapterChunksState
    var chapterHead by chapterHeadState
    var currentChapterIndex by currentChapterIndexState
    var currentClientHeightValue by currentClientHeightValueState
    var currentHighlightPalette by currentHighlightPaletteState
    var currentRenderMode by currentRenderModeState
    var currentScrollHeightValue by currentScrollHeightValueState
    var currentScrollYPosition by currentScrollYPositionState
    var fragmentToLoad by fragmentToLoadState
    var imageToLoad by imageToLoadState
    var initialScrollTargetForChapter by initialScrollTargetForChapterState
    var isAutoScrollModeActive by isAutoScrollModeActiveState
    var isAutoScrollPlaying by isAutoScrollPlayingState
    var isChapterParsing by isChapterParsingState
    var isChapterReadyForBookmarkCheck by isChapterReadyForBookmarkCheckState
    var isMusicianMode by isMusicianModeState
    var isPagerInitialized by isPagerInitializedState
    val webViewProviderAvailable = remember { isWebViewProviderAvailable() }
    val eInkProfile = LocalEInkDisplay.current
    val eInk = eInkProfile.monochromeContent
    val eInkCss = remember(eInk) { if (eInk) readerEInkDocumentCss() else "" }
    val eInkController = LocalEInkDisplayController.current
    val eInkRefreshInterval =
        if (eInkProfile.enabled && eInkController.fullRefreshAvailable) eInkProfile.ghostRefreshIntervalPages else 0
    val eInkTurns = remember { mutableIntStateOf(0) }
    var eInkTurnsAtLastRefresh by remember { mutableIntStateOf(0) }
    var eInkScrollBucket by remember(eInkProfile.enabled) { mutableIntStateOf(0) }
    var isRecapLoading by isRecapLoadingState
    var isRequestingRecapCfi by isRequestingRecapCfiState
    var isSavingAndExiting by isSavingAndExitingState
    var isSummarizationLoading by isSummarizationLoadingState
    var isSwitchingToPaginated by isSwitchingToPaginatedState
    var isVerticalRestoreSettled by isVerticalRestoreSettledState
    var lastHighlightClickTime by lastHighlightClickTimeState
    var lastKnownLocator by lastKnownLocatorState
    var lastScrollHideTime by lastScrollHideTimeState
    var loadUpToChunkIndex by loadUpToChunkIndexState
    var loadedChunkCount by loadedChunkCountState
    var nativeVerticalCurrentPage by nativeVerticalCurrentPageState
    var nativeVerticalLocation by nativeVerticalLocationState
    var nativeVerticalProgress by nativeVerticalProgressState
    var nativeVerticalTotalPages by nativeVerticalTotalPagesState
    var paginatedExplicitNavigationAnchor by paginatedExplicitNavigationAnchorState
    var paginatedExplicitNavigationEpoch by paginatedExplicitNavigationEpochState
    var paginator by paginatorState
    var pullToNextProgress by pullToNextProgressState
    var pullToPrevProgress by pullToPrevProgressState
    var recapResult by recapResultState
    var searchHighlightTarget by searchHighlightTargetState
    var showAiHubSheet by showAiHubSheetState
    var showBars by showBarsState
    var showDictionaryUpsellDialog by showDictionaryUpsellDialogState
    var summarizationResult by summarizationResultState
    var topVisibleChunkIndex by topVisibleChunkIndexState
    var ttsChapterIndex by ttsChapterIndexState
    var ttsShouldStartOnChapterLoad by ttsShouldStartOnChapterLoadState
    var userStoppedTts by userStoppedTtsState
    var webViewRefForTts by webViewRefForTtsState
    fun clearPendingTtsRelocationState(reason: String) = clearPendingTtsRelocationStateFn(reason)
    fun detachVerticalReaderFromTts(reason: String) = detachVerticalReaderFromTtsFn(reason)
    fun logTtsChapterDiag(message: String) = logTtsChapterDiagFn(message)
    fun isActiveReaderTtsForCurrentBook() = isActiveReaderTtsForCurrentBookFn()
    fun currentEpubJumpLocator() = currentEpubJumpLocatorFn()
    fun currentNativeVerticalLocator() = currentNativeVerticalLocatorFn()
    fun requestNativeVerticalLocatorScroll(locator: Locator?, fallbackPage: Int? = null, fallbackChapterIndex: Int? = locator?.chapterIndex, keepVisible: Boolean = false) = requestNativeVerticalLocatorScrollFn(locator, fallbackPage, fallbackChapterIndex, keepVisible)
    fun triggerAutoScrollTempPause(durationMs: Long) = triggerAutoScrollTempPauseFn(durationMs)
    fun fragmentJumpLocator(chapterIndex: Int, fragment: String?, href: String? = null) = fragmentJumpLocatorFn(chapterIndex, fragment, href)
    fun paginatedJumpLocatorForPage(pageIndex: Int, targetLocator: Locator? = null, fallbackChapterIndex: Int? = null, allowPageFallback: Boolean = false) = paginatedJumpLocatorForPageFn(pageIndex, targetLocator, fallbackChapterIndex, allowPageFallback)
    fun recordEpubJump(target: SharedReaderLocator?, currentLocator: SharedReaderLocator? = currentEpubJumpLocator()) = recordEpubJumpFn(target, currentLocator)
    fun startTtsFromSelectionPaginated(baseCfi: String, startOffset: Int, chapterIndexOverride: Int? = null) = startTtsFromSelectionPaginatedFn(baseCfi, startOffset, chapterIndexOverride)
    val onSearchLookup: (String) -> Unit = { p0 -> onSearchLookupFn(p0) }
    val onTranslateLookup: (String) -> Unit = { p0 -> onTranslateLookupFn(p0) }
    val onDictionaryLookup: (String) -> Unit = { p0 -> onDictionaryLookupFn(p0) }
    val onUpdateHighlightPalette: (Int, Int) -> Unit = { p0, p1 -> onUpdateHighlightPaletteFn(p0, p1) }
    val runRecap: (Int, Int) -> Unit = { p0, p1 -> runRecapFn(p0, p1) }

    val onHighlightsRepaired: (List<UserHighlight>) -> Unit = { repaired ->
        var changed = false
        repaired.forEach { updated ->
            val index = userHighlights.indexOfFirst { it.id == updated.id }
            if (index >= 0 && userHighlights[index] != updated) {
                userHighlights[index] = updated
                changed = true
            }
        }
        if (changed) Timber.tag("HighlightDiag").d("repair_applied highlights=${userHighlights.size}")
    }

    val onHighlightRecolored: (String, Int, HighlightStyle) -> Unit = { highlightId, colorArgb, style ->
        val existing = userHighlights.firstOrNull { it.id == highlightId }
        if (existing != null) {
            onHighlightColorChangeFn(existing, colorArgb)
            if (existing.style != style) onHighlightStyleChangeFn(existing, style)
        }
    }

    val chapterHighlightIndexes = rememberChapterHighlightIndexes(
        highlights = userHighlights,
        chapterBlocks = { chapterIndex -> paginator?.getChapterTextBlocks(chapterIndex) },
        onHighlightsRepaired = onHighlightsRepaired
    )

    val activePlaybackFragment = mediaOverlayFragment ?: SharedPlaybackFragment.ofLength(
        blockCfi = ttsState.sourceCfi,
        startAbs = ttsState.startOffsetInSource,
        length = ttsState.currentText?.length ?: 0
    ).takeIf { ttsState.currentText != null && ttsState.sourceCfi != null && ttsState.startOffsetInSource != -1 }

    when (currentRenderMode) {
        RenderMode.VERTICAL_SCROLL -> {
            val pageInfoReserve = if (shouldReserveEpubPageInfoBarSpace(prefs.pageInfoMode, showBars, isNativeVerticalMode)) pageInfoBarHeight else 0.dp
            val contentTopPadding = if (prefs.pageInfoPosition == PageInfoPosition.TOP) pageInfoReserve else 0.dp
            val contentBottomPadding = if (prefs.pageInfoPosition == PageInfoPosition.BOTTOM) pageInfoReserve else 0.dp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = contentTopPadding)
                    .padding(bottom = contentBottomPadding)
                    .testTag("ReaderContainer")
            ) {
                if (chapters.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.no_chapters_available))
                    }
                } else if (isNativeVerticalMode) {
                    LaunchedEffect(currentChapterIndex, isNativeVerticalMode) {
                        webViewRefForTts = null
                        isChapterParsing = false
                        isChapterReadyForBookmarkCheck = true
                    }
                    NativeVerticalReaderScreen(
                        book = epubBook,
                        bookId = readerCacheBookId,
                        isDarkTheme = isDarkTheme,
                        effectiveBg = effectiveBg,
                        effectiveText = effectiveText,
                        searchQuery = searchState.searchQuery,
                        fontSizeMultiplier = format.currentFontSizeEm,
                        lineHeightMultiplier = format.currentLineHeight,
                        paragraphGapMultiplier = format.currentParagraphGap,
                        imageSizeMultiplier = format.currentImageSize,
                        hideImages = prefs.hideImages,
                        horizontalMarginMultiplier = format.currentHorizontalMargin,
                        verticalMarginMultiplier = format.currentVerticalMargin,
                        fontFamily = format.activeFontFamily,
                        fontWeight = format.currentFontWeight,
                        letterSpacing = format.currentLetterSpacing,
                        textAlign = format.currentTextAlign,
                        bookReplacementPreferences = bookReplacementPreferences,
                        bookReplacementFileId = bookId,
                        activeHighlightPalette = currentHighlightPalette,
                        onUpdatePalette = onUpdateHighlightPalette,
                        chapterHighlightIndexes = chapterHighlightIndexes,
                        ttsHighlightInfo = activePlaybackFragment,
                        activeTextureId = activeTextureId,
                        activeTextureAlpha = activeTextureAlpha,
                        initialLocator = lastKnownLocator,
                        initialPageIndexInBook = nativeVerticalCurrentPage,
                        scrollRequestPage = verticalScrollRequests.nativeVerticalScrollRequest,
                        scrollRequestPageAnimated = motionPolicy.animationsEnabled,
                        scrollRequestLocator = verticalScrollRequests.nativeVerticalLocatorScrollRequest,
                        scrollRequestLocatorId = verticalScrollRequests.nativeVerticalLocatorScrollRequestId,
                        scrollRequestLocatorKeepVisible = verticalScrollRequests.nativeVerticalLocatorScrollKeepVisible,
                        scrollRequestLocatorAnimated = motionPolicy.animationsEnabled,
                        scrollRequestProgressPercent = verticalScrollRequests.nativeVerticalProgressScrollRequest,
                        scrollRequestProgressId = verticalScrollRequests.nativeVerticalProgressScrollRequestId,
                        scrollDeltaRequest = verticalScrollRequests.nativeVerticalScrollDeltaRequest,
                        scrollDeltaRequestId = verticalScrollRequests.nativeVerticalScrollDeltaRequestId,
                        scrollDeltaRequestAnimated = verticalScrollRequests.nativeVerticalScrollDeltaAnimated,
                        onScrollRequestConsumed = { verticalScrollRequests.nativeVerticalScrollRequest = null },
                        onScrollLocatorRequestConsumed = {
                            verticalScrollRequests.nativeVerticalLocatorScrollRequest = null
                            verticalScrollRequests.nativeVerticalLocatorScrollKeepVisible = false
                        },
                        onScrollProgressRequestConsumed = { verticalScrollRequests.nativeVerticalProgressScrollRequest = null },
                        onScrollDeltaConsumed = { verticalScrollRequests.nativeVerticalScrollDeltaRequest = null },
                        modifier = Modifier.fillMaxSize(),
                        onPaginatorReady = { newPaginator -> paginator = newPaginator },
                        onVisiblePageChanged = { pageIndex, chapterIndex, locator ->
                            nativeVerticalCurrentPage = pageIndex
                            if (chapterIndex != null) currentChapterIndex = chapterIndex
                            if (locator != null) lastKnownLocator = locator
                            currentScrollYPosition = pageIndex
                            currentClientHeightValue = 1
                            currentScrollHeightValue = nativeVerticalTotalPages.coerceAtLeast(1)
                        },
                        onProgressChanged = { pageIndex, totalPages, progressPercent ->
                            nativeVerticalCurrentPage = pageIndex
                            nativeVerticalTotalPages = totalPages
                            nativeVerticalProgress = progressPercent.coerceIn(0f, 100f)
                            currentScrollYPosition = pageIndex
                            currentClientHeightValue = 1
                            currentScrollHeightValue = totalPages.coerceAtLeast(1)
                        },
                        onLocationChanged = { location ->
                            nativeVerticalLocation = location
                            location.locatorForPersistence()?.let { lastKnownLocator = it }
                        },
                        onTap = {
                            focusManager.clearFocus()
                            if (prefs.volumeScrollEnabled && !searchState.isSearchActive) containerFocusRequester.requestFocus()
                            if (showBars || navigation.showFormatAdjustmentBars) {
                                showBars = false
                                navigation.showFormatAdjustmentBars = false
                            } else {
                                showBars = true
                            }
                        },
                        isProUser = isProUser,
                        isOss = BuildConfig.FLAVOR == "oss",
                        onShowDictionaryUpsellDialog = { showDictionaryUpsellDialog = true },
                        onWordSelectedForAiDefinition = { text -> onDictionaryLookup(text) },
                        onTranslate = { text -> onTranslateLookup(text) },
                        onSearch = { text -> onSearchLookup(text) },
                        onStartTtsFromSelection = { cfi, offset, chapterIndex ->
                            startTtsFromSelectionPaginated(cfi, offset, chapterIndex)
                        },
                        userHighlights = userHighlights.filter { it.chapterIndex in (currentChapterIndex - 1)..(currentChapterIndex + 1) },
                        onHighlightCreated = { cfi, text, colorId, locator, style ->
                            val chapterIndex = locator.chapterIndex ?: currentChapterIndex
                            val (color, colorArgb) = highlightColorFromToken(colorId)
                            val finalCfi = processAndAddHighlight(
                                newCfi = cfi,
                                newText = text,
                                newColor = color,
                                chapterIndex = chapterIndex,
                                currentList = userHighlights,
                                locator = locator.withFallbacks(chapterIndex = chapterIndex, cfi = cfi, textQuote = text),
                                newColorArgb = colorArgb,
                                newStyle = style
                            )
                            if (navigation.pendingNoteForNewHighlight) {
                                navigation.pendingNoteForNewHighlight = false
                                navigation.highlightToNoteCfi = finalCfi
                            }
                        },
                        onHighlightRecolored = onHighlightRecolored,
                        onNoteRequested = { cfi ->
                            if (cfi != null) navigation.highlightToNoteCfi = cfi
                            else navigation.pendingNoteForNewHighlight = true
                        },
                        onFootnoteRequested = { html -> navigation.activeFootnoteHtml = html },
                        onInternalLinkNavigated = { targetPageIndex, targetLocatorFromLink ->
                            val currentLocator = currentEpubJumpLocator()
                            val bookPaginator = paginator as? BookPaginator
                            val targetChapter = targetLocatorFromLink?.chapterIndex
                                ?: bookPaginator?.findChapterIndexForPage(targetPageIndex)
                            val targetLocator = targetLocatorFromLink ?: bookPaginator?.getLocatorForPage(targetPageIndex)
                            if (targetChapter != null) currentChapterIndex = targetChapter
                            if (targetLocator != null) lastKnownLocator = targetLocator
                            paginatedJumpLocatorForPage(
                                pageIndex = targetPageIndex,
                                targetLocator = targetLocator,
                                fallbackChapterIndex = targetChapter
                            )?.let { recordEpubJump(it, currentLocator) }
                        },
                        onHighlightDeleted = { cfi ->
                            userHighlights.find { it.cfi == cfi }?.let { userHighlights.remove(it) }
                        }
                    )
                } else if (!webViewProviderAvailable) {
                    SharedMobileReaderRecoveryGate(
                        message = stringResource(R.string.error_webview_unavailable),
                        recovering = false,
                        isError = true,
                        actionLabel = stringResource(R.string.action_use_paginated_mode),
                        onAction = {
                            navigation.chapterToLoadOnSwitch = currentChapterIndex
                            isPagerInitialized = false
                            currentRenderMode = RenderMode.PAGINATED
                            onRenderModeChange(RenderMode.PAGINATED)
                        }
                    )
                } else {
                                        AnimatedContent(
                        targetState = currentChapterIndex,
                        transitionSpec = {
                            if (motionPolicy.reduceMotion || !prefs.pullToTurnEnabled) {
                                androidx.compose.animation.EnterTransition.None togetherWith
                                    androidx.compose.animation.ExitTransition.None
                            } else if (targetState > initialState) {
                                slideInVertically { height -> height }
                                    .togetherWith(slideOutVertically { height -> -height })
                            } else {
                                slideInVertically { height -> -height }
                                    .togetherWith(slideOutVertically { height -> height })
                            }
                        },
                        label = "ChapterChangeAnimation",
                        modifier = Modifier.fillMaxSize()
                    ) { targetChapterIndex ->
                        val chapterToRender = chapters.getOrNull(targetChapterIndex) ?: return@AnimatedContent
                        if (isChapterParsing) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else if (chapterChunks.isNotEmpty()) {
                            var hasRequestedExtractionForThisChapter by remember(targetChapterIndex) { mutableStateOf(false) }
                            val chapterChunkImageCounts = remember(chapterChunks) {
                                chapterChunks.map { chunk -> IMAGE_TAG_COUNT_REGEX.findAll(chunk).count() }
                            }
                            val initialContentToLoad = remember(
                                loadUpToChunkIndex,
                                chapterChunks,
                                chapterChunkElementStartIndices,
                                chapterChunkElementCounts,
                                chapterChunkImageCounts
                            ) {
                                val targetIdx = loadUpToChunkIndex
                                chapterChunks.indices.joinToString(separator = "\n") { index ->
                                    val attributes = readerChunkContainerAttributes(
                                        index,
                                        chapterChunkElementStartIndices,
                                        chapterChunkElementCounts
                                    )
                                    if (shouldInlineInitialReaderChunk(index, chapterChunks.size, targetIdx)) {
                                        "<div class='chunk-container' $attributes>${chapterChunks[index]}</div>"
                                    } else {
                                        val placeholderHeightPx = readerChunkPlaceholderHeightPx(
                                            index,
                                            chapterChunkElementCounts,
                                            chapterChunkImageCounts
                                        )
                                        "<div class='chunk-container' $attributes style='height: ${placeholderHeightPx}px'></div>"
                                    }
                                }
                            }
                            val initialHtml = remember(
                                initialContentToLoad,
                                chapterHead,
                                isDarkTheme,
                                effectiveBg,
                                effectiveText,
                                eInkCss
                            ) {
                                val initialThemeClass = if (isDarkTheme) "dark-theme" else "light-theme"
                                val initialBgHex = String.format("#%06X", 0xFFFFFF and effectiveBg.toArgb())
                                val initialTextHex = String.format("#%06X", 0xFFFFFF and effectiveText.toArgb())
                                """
                                <!DOCTYPE html>
                                <html class="$initialThemeClass${if (eInk) " reader-eink" else ""}">
                                <head>
                                    $chapterHead
                                    <style id="readerThemeStyle">
                                        :root{--reader-bg:$initialBgHex;--reader-text:$initialTextHex;--reader-fg:$initialTextHex;--reader-highlight:${eInkHighlightCssColor(isDarkTheme)};}
                                        html.$initialThemeClass,html.$initialThemeClass body{background-color:$initialBgHex!important;color:$initialTextHex!important;}
                                    </style>
                                    <style id="readerEInkStyle">$eInkCss</style>
                                </head>
                                <body>
                                    <div id="content-top-sentinel" style="height: 1px; width: 100%;"></div>
                                    <div id="content-container">$initialContentToLoad</div>
                                    <div id="content-bottom-sentinel" style="height: 1px; width: 100%;"></div>
                                </body>
                                </html>
                                """.trimIndent()
                            }
                            val chapterFontFaceCss by produceState(
                                "",
                                chapterHead,
                                chapterToRender.absPath,
                                epubBook.extractionBasePath
                            ) {
                                value = withContext(Dispatchers.IO) {
                                    val fontFaces = Jsoup.parse("<head>$chapterHead</head>")
                                        .head()
                                        .getElementsByTag("style")
                                        .flatMap { styleElement ->
                                            CssParser.parseFontFaces(
                                                cssContent = styleElement.data(),
                                                cssPath = chapterToRender.absPath,
                                                constraints = Constraints(maxWidth = 1, maxHeight = 1),
                                                isDarkTheme = false,
                                                adaptThemeColors = false
                                            )
                                        }
                                    buildEpubFontFaceCss(fontFaces, epubBook.extractionBasePath)
                                }
                            }
                            fun isCurrentRenderedChapter(): Boolean = targetChapterIndex == currentChapterIndex
                            val chapterKeyForWebView = remember(
                                chapterToRender.htmlFilePath,
                                epubBook.extractionBasePath,
                                bookReplacementSignature
                            ) {
                                "${epubBook.extractionBasePath}/${chapterToRender.htmlFilePath}?bookReplacements=${bookReplacementSignature.hashCode()}"
                            }
                            val chapterDirectoryPath = chapterToRender.htmlFilePath.substringBeforeLast('/', "")
                            val baseUrl = "file://${epubBook.extractionBasePath}/$chapterDirectoryPath/"
                            val topPaddingCssPx = 16.dp.value
                            var isWebViewReady by remember(chapterKeyForWebView) { mutableStateOf(false) }

                            LaunchedEffect(isWebViewReady, searchHighlightTarget) {
                                val target = searchHighlightTarget
                                if (isWebViewReady && target != null && target.locationInSource == targetChapterIndex) {
                                    delay(200)
                                    val webView = webViewRefForTts
                                    if (webView != null) {
                                        val js = epubSearchHighlightAndScrollScript(searchState.searchResults, target)
                                        webView.evaluateJavascript(js, null)
                                    }
                                    searchHighlightTarget = null
                                }
                            }

                            LaunchedEffect(isWebViewReady, webViewContentRevisionState.intValue, ttsHighlightColorOverride) {
                                if (!isWebViewReady || ttsHighlightColorOverride == null) return@LaunchedEffect
                                val webView = webViewRefForTts ?: return@LaunchedEffect
                                val bgHex = String.format("#%06X", 0xFFFFFF and ttsHighlightColorOverride.toArgb())
                                val alpha = ttsHighlightColorOverride.alpha.coerceIn(0f, 1f)
                                webView.evaluateJavascript(
                                    "javascript:window.setTtsHighlightStyle?.('$bgHex', $alpha, null);",
                                    null
                                )
                            }

                            val currentChapterTocFragments = remember(epubBook.tableOfContents, targetChapterIndex) {
                                val chapterPath = chapters.getOrNull(targetChapterIndex)?.absPath
                                epubBook.tableOfContents
                                    .filter { it.absolutePath == chapterPath && it.fragmentId != null }
                                    .mapNotNull { it.fragmentId }
                            }

                            @Suppress("ControlFlowWithEmptyBody")
                            ChapterWebView(
                                key = chapterKeyForWebView,
                                chapterTitle = chapterToRender.title,
                                isDarkTheme = isDarkTheme,
                                effectiveBg = effectiveBg,
                                effectiveText = effectiveText,
                                initialScrollTarget = initialScrollTargetForChapter,
                                initialPageScrollY = currentScrollYPosition,
                                initialCfi = cfiToLoad,
                                initialFragmentId = fragmentToLoad.also { },
                                initialImageSource = imageToLoad?.sourcePath,
                                initialImageOriginalSource = imageToLoad?.originalSource,
                                initialImageOrdinal = imageToLoad?.ordinalInChapter ?: 0,
                                userHighlights = userHighlights.filter { it.chapterIndex == targetChapterIndex },
                                activeHighlightPalette = currentHighlightPalette,
                                onUpdatePalette = onUpdateHighlightPalette,
                                onHighlightCreated = { cfi, text, colorId, style ->
                                    val (color, colorArgb) = highlightColorFromToken(colorId)
                                    val finalCfi = processAndAddHighlight(
                                        newCfi = cfi,
                                        newText = text,
                                        newColor = color,
                                        chapterIndex = currentChapterIndex,
                                        currentList = userHighlights,
                                        newColorArgb = colorArgb,
                                        newStyle = style
                                    )
                                    if (navigation.pendingNoteForNewHighlight) {
                                        navigation.pendingNoteForNewHighlight = false
                                        navigation.highlightToNoteCfi = finalCfi
                                    }
                                    scope.launch {
                                        val created = userHighlights.lastOrNull { it.cfi == finalCfi }
                                        val chapterBlocks = paginator?.getChapterTextBlocks(currentChapterIndex)
                                        resolveWebViewHighlightAnchor(created, chapterBlocks)?.let { resolved ->
                                            val index = userHighlights.indexOfFirst { it.id == resolved.id }
                                            if (index >= 0) userHighlights[index] = resolved
                                        }
                                    }
                                },
                                onNoteRequested = { cfi ->
                                    if (cfi != null) navigation.highlightToNoteCfi = cfi
                                    else navigation.pendingNoteForNewHighlight = true
                                },
                                onHighlightDeleted = { cfi ->
                                    userHighlights.find { it.cfi == cfi }?.let { userHighlights.remove(it) }
                                },
                                onChapterInitiallyScrolled = {
                                    if (isCurrentRenderedChapter()) {
                                        val wasCfiScroll = cfiToLoad != null
                                        initialScrollTargetForChapter = null
                                        cfiToLoad = null
                                        fragmentToLoad = null
                                        imageToLoad = null
                                        isWebViewReady = true
                                        webViewContentRevisionState.intValue += 1
                                        if (wasCfiScroll) {
                                            scope.launch {
                                                delay(1000L)
                                                isChapterReadyForBookmarkCheck = true
                                            }
                                        } else {
                                            isChapterReadyForBookmarkCheck = true
                                        }
                                        if (ttsShouldStartOnChapterLoad && !hasRequestedExtractionForThisChapter) {
                                            hasRequestedExtractionForThisChapter = true
                                            scope.launch {
                                                delay(200)
                                                webViewRefForTts?.evaluateJavascript(
                                                    "javascript:TtsBridgeHelper.extractAndRelayText();",
                                                    null
                                                )
                                            }
                                        }
                                        if (isAutoScrollModeActive && isAutoScrollPlaying) {
                                            triggerAutoScrollTempPause(1000L)
                                        }
                                    }
                                },
                                onTap = {
                                    if (isAutoScrollModeActive) isAutoScrollPlaying = !isAutoScrollPlaying
                                    if (!(isMusicianMode && isAutoScrollModeActive) && System.currentTimeMillis() - lastHighlightClickTime > 500) {
                                        focusManager.clearFocus()
                                        if (prefs.volumeScrollEnabled && !searchState.isSearchActive) containerFocusRequester.requestFocus()
                                        if (System.currentTimeMillis() - lastScrollHideTime >= 400) {
                                            if (showBars || navigation.showFormatAdjustmentBars) {
                                                showBars = false
                                                navigation.showFormatAdjustmentBars = false
                                            } else {
                                                showBars = true
                                            }
                                        }
                                    }
                                },
                                onPotentialScroll = {
                                    if (showBars || navigation.showFormatAdjustmentBars) {
                                        showBars = false
                                        navigation.showFormatAdjustmentBars = false
                                        lastScrollHideTime = System.currentTimeMillis()
                                    }
                                    if (isAutoScrollModeActive && isAutoScrollPlaying) triggerAutoScrollTempPause(300L)
                                },
                                onAutoScrollChapterEnd = {
                                    scope.launch {
                                        val shouldAdvance = readerAutoScrollBoundaryAction(
                                            currentChapterIndex = currentChapterIndex,
                                            chapterCount = chapters.size,
                                            autoAdvanceChapters = autoScrollAdvanceChaptersState.value
                                        ) == ReaderAutoScrollBoundaryAction.NEXT_CHAPTER
                                        if (shouldAdvance) {
                                            clearPendingTtsRelocationState("auto_scroll_chapter_end")
                                            initialScrollTargetForChapter = ChapterScrollPosition.START
                                            currentScrollYPosition = 0
                                            currentScrollHeightValue = 0
                                            currentChapterIndex++
                                            isAutoScrollPlaying = true
                                        } else {
                                            isAutoScrollPlaying = false
                                        }
                                    }
                                },
                                onOverScrollTop = { dragAmount ->
                                    if (prefs.pullToTurnEnabled && targetChapterIndex > 0) pullToPrevProgress = dragAmount / dragThresholdPx
                                },
                                onOverScrollBottom = { dragAmount ->
                                    if (prefs.pullToTurnEnabled && targetChapterIndex < chapters.size - 1) pullToNextProgress = dragAmount / dragThresholdPx
                                },
                                onReleaseOverScrollTop = {
                                    if (prefs.pullToTurnEnabled && targetChapterIndex > 0 && pullToPrevProgress >= 1.0f) {
                                        scope.launch {
                                            clearPendingTtsRelocationState("pull_to_turn_prev")
                                            if (isActiveReaderTtsForCurrentBook()) detachVerticalReaderFromTts("pull_to_turn_prev")
                                            delay(50)
                                            initialScrollTargetForChapter = ChapterScrollPosition.END
                                            currentScrollYPosition = 0
                                            currentScrollHeightValue = 0
                                            currentChapterIndex--
                                            if (showBars) showBars = false
                                        }
                                    }
                                    pullToPrevProgress = 0f
                                },
                                onReleaseOverScrollBottom = {
                                    if (prefs.pullToTurnEnabled && targetChapterIndex < chapters.size - 1 && pullToNextProgress >= 1.0f) {
                                        scope.launch {
                                            clearPendingTtsRelocationState("pull_to_turn_next")
                                            if (isActiveReaderTtsForCurrentBook()) detachVerticalReaderFromTts("pull_to_turn_next")
                                            delay(50)
                                            initialScrollTargetForChapter = ChapterScrollPosition.START
                                            currentScrollYPosition = 0
                                            currentScrollHeightValue = 0
                                            currentChapterIndex++
                                            if (showBars) showBars = false
                                        }
                                    }
                                    pullToNextProgress = 0f
                                },
                                tocFragments = currentChapterTocFragments,
                                onScrollStateUpdate = { scrollY, scrollHeight, clientHeight, fragId ->
                                    if (isCurrentRenderedChapter()) {
                                        currentScrollYPosition = scrollY
                                        currentScrollHeightValue = scrollHeight
                                        currentClientHeightValue = clientHeight
                                        if (eInkProfile.enabled && eInkRefreshInterval > 0 && clientHeight > 0) {
                                            val bucket = scrollY / clientHeight
                                            if (bucket != eInkScrollBucket) {
                                                eInkScrollBucket = bucket
                                                eInkTurns.intValue += 1
                                                if (shouldFullRefresh(eInkTurns.intValue - eInkTurnsAtLastRefresh, eInkRefreshInterval)) {
                                                    eInkTurnsAtLastRefresh = eInkTurns.intValue
                                                    eInkController.requestFullRefresh()
                                                }
                                            }
                                        }
                                        if (navigation.activeFragmentId != fragId) navigation.activeFragmentId = fragId
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                                currentFontSize = format.currentFontSizeEm,
                                currentLineHeight = format.currentLineHeight,
                                currentParagraphGap = format.currentParagraphGap,
                                currentImageSize = format.currentImageSize,
                                currentHorizontalMargin = format.currentHorizontalMargin,
                                currentVerticalMargin = format.currentVerticalMargin,
                                currentFontFamily = format.currentFontFamily,
                                currentFontWeight = format.currentFontWeight,
                                currentLetterSpacing = format.currentLetterSpacing,
                                hideImages = prefs.hideImages,
                                customFontPath = format.currentCustomFontPath,
                                epubFontFaceCss = listOf(epubFontFaceCss, chapterFontFaceCss).filter { it.isNotBlank() }.joinToString(" "),
                                currentTextAlign = format.currentTextAlign,
                                activeTextureId = activeTextureId,
                                activeTextureAlpha = activeTextureAlpha,
                                onHighlightClicked = {
                                    lastHighlightClickTime = System.currentTimeMillis()
                                    showBars = false
                                    navigation.showFormatAdjustmentBars = false
                                },
                                onInternalLinkClick = { _ -> },
                                onWebViewInstanceCreated = { webView ->
                                    if (isCurrentRenderedChapter()) webViewRefForTts = webView
                                    webView.evaluateJavascript("javascript:window.setViewportPadding(${topPaddingCssPx}, 0);", null)
                                },
                                onWebViewDisposed = { webView ->
                                    if (webViewRefForTts === webView) webViewRefForTts = null
                                },
                                onScrollFinished = { success ->
                                    navigation.isNavigatingToPosition = false
                                    if (!isVerticalRestoreSettled) isVerticalRestoreSettled = true
                                },
                                ttsScope = scope,
                                onTtsTextReady = { jsonString ->
                                    scope.launch {
                                        val token = viewModel.getAuthToken()
                                        val ttsChunks = mutableListOf<TtsChunk>()
                                        try {
                                            val jsonArray = JSONArray(jsonString)
                                            for (i in 0 until jsonArray.length()) {
                                                val jsonObject = jsonArray.getJSONObject(i)
                                                val text = jsonObject.getString("text")
                                                val cfi = JSONObject(jsonObject.getString("cfi")).getString("cfi")
                                                val baseOffset = jsonObject.optInt("startOffset", 0)
                                                splitTextIntoChunksWithSourceOffsets(text).forEach { subChunk ->
                                                    ttsChunks.add(
                                                        TtsChunk(
                                                            text = subChunk.text,
                                                            sourceCfi = cfi,
                                                            startOffsetInSource = baseOffset + subChunk.startOffsetInSource
                                                        )
                                                    )
                                                }
                                            }
                                        } catch (e: Exception) {
                                            Timber.e(e, "Vertical: JSON parsing failed")
                                        }
                                        if (ttsChunks.isNotEmpty()) {
                                            ttsShouldStartOnChapterLoad = false
                                            userStoppedTts = false
                                            ttsChapterIndex = targetChapterIndex
                                            val nativeChapterChunks = locatorConverter
                                                .getTtsChunksForChapter(epubBook, targetChapterIndex, bookId)
                                                .orEmpty()
                                            val extractedStartChunk = ttsChunks.firstOrNull()
                                            val nativeStartChunkIndex = findTtsChunkStartIndex(nativeChapterChunks, extractedStartChunk)
                                            val sessionChunks = if (nativeChapterChunks.isNotEmpty() && nativeStartChunkIndex != null) {
                                                nativeChapterChunks.withInitialChunkOverride(nativeStartChunkIndex, extractedStartChunk)
                                            } else {
                                                ttsChunks
                                            }
                                            ttsController.start(
                                                chunks = sessionChunks.withTtsReplacements(ttsReplacementPreferences, bookId),
                                                bookTitle = epubBook.title,
                                                chapterTitle = chapters.getOrNull(targetChapterIndex)?.title,
                                                coverImageUri = coverImagePath?.let { Uri.fromFile(File(it)).toString() },
                                                bookId = bookId,
                                                chapterIndex = targetChapterIndex,
                                                totalChapters = chapters.size,
                                                startChunkIndex = nativeStartChunkIndex ?: 0,
                                                ttsMode = prefs.currentTtsMode,
                                                playbackSource = "READER",
                                                authToken = token
                                            )
                                        }
                                    }
                                },
                                onWordSelectedForAiDefinition = { text -> onDictionaryLookup(text) },
                                onTranslate = { text -> onTranslateLookup(text) },
                                onSearch = { text -> onSearchLookup(text) },
                                onContentReadyForSummarization = { _ -> },
                                onFootnoteRequested = { html -> navigation.activeFootnoteHtml = html },
                                isProUser = isProUser,
                                isOss = BuildConfig.FLAVOR == "oss",
                                onShowDictionaryUpsellDialog = { showDictionaryUpsellDialog = true },
                                onCfiGenerated = { cfi ->
                                    if (cfi.isBlank() || !cfi.startsWith('/')) {
                                        if (isSavingAndExiting) {
                                            isSavingAndExiting = false
                                            onNavigateBack()
                                        }
                                        return@ChapterWebView
                                    }
                                    scope.launch {
                                        val locator = locatorConverter.getLocatorFromCfi(epubBook, latestChapterIndex, cfi)
                                        if (locator != null) lastKnownLocator = locator
                                        if (isSavingAndExiting) {
                                            isSavingAndExiting = false
                                            onNavigateBack()
                                        }
                                    }
                                },
                                onBookmarkCfiGenerated = { _ -> },
                                onSnippetForBookmarkReady = { _, _ -> },
                                onTopChunkUpdated = { chunkIndex ->
                                    if (isCurrentRenderedChapter()) topVisibleChunkIndex = chunkIndex
                                },
                                initialHtmlContent = initialHtml,
                                baseUrl = baseUrl,
                                totalChunks = chapterChunks.size,
                                initialChunkIndex = loadUpToChunkIndex,
                                onChunkRequested = { index ->
                                    if (isCurrentRenderedChapter()) {
                                        chapterChunks.getOrNull(index)?.let { chunkContent ->
                                            loadedChunkCount = max(loadedChunkCount, index + 1)
                                            val escapedContent = escapeJsString(chunkContent)
                                            webViewRefForTts?.evaluateJavascript(
                                                "javascript:window.virtualization.appendChunk($index, '$escapedContent');",
                                                null
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                    if (prefs.pullToTurnEnabled && currentChapterIndex > 0) {
                        SharedMobileEpubChapterChangeIndicator(
                            direction = "previous",
                            progress = pullToPrevProgress,
                            releaseLabel = stringResource(R.string.release_for_previous_chapter),
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                        )
                    }
                    if (prefs.pullToTurnEnabled && currentChapterIndex < chapters.size - 1) {
                        SharedMobileEpubChapterChangeIndicator(
                            direction = "next",
                            progress = pullToNextProgress,
                            releaseLabel = stringResource(R.string.release_for_next_chapter),
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                        )
                    }
                }
            }
        }

        RenderMode.PAGINATED -> {
            val pageInfoReserve = if (shouldReserveEpubPageInfoBarSpace(prefs.pageInfoMode, showBars, isNativeVerticalMode)) pageInfoBarHeight else 0.dp
            val contentTopPadding = if (prefs.pageInfoPosition == PageInfoPosition.TOP) pageInfoReserve else 0.dp
            val contentBottomPadding = if (prefs.pageInfoPosition == PageInfoPosition.BOTTOM) pageInfoReserve else 0.dp
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = contentTopPadding)
                    .padding(bottom = contentBottomPadding)
                    .testTag("ReaderContainer")
            ) {
                PaginatedReaderScreen(
                    book = epubBook,
                    bookId = readerCacheBookId,
                    isDarkTheme = isDarkTheme,
                    effectiveBg = effectiveBg,
                    effectiveText = effectiveText,
                    pagerState = paginatedPagerState,
                    isRightToLeftPagination = prefs.rightToLeftPagination,
                    isTwoPageSpread = prefs.pageSpreadMode == ReaderPageSpreadMode.TWO_PAGE,
                    pageSpreadGutterDp = format.currentSpreadGapDp,
                    searchQuery = searchState.searchQuery,
                    fontSizeMultiplier = format.currentFontSizeEm,
                    lineHeightMultiplier = format.currentLineHeight,
                    paragraphGapMultiplier = format.currentParagraphGap,
                    imageSizeMultiplier = format.currentImageSize,
                    hideImages = prefs.hideImages,
                    horizontalMarginMultiplier = format.currentHorizontalMargin,
                    verticalMarginMultiplier = format.currentVerticalMargin,
                    fontFamily = format.activeFontFamily,
                    fontWeight = format.currentFontWeight,
                    letterSpacing = format.currentLetterSpacing,
                    textAlign = format.currentTextAlign,
                    bookReplacementPreferences = bookReplacementPreferences,
                    bookReplacementFileId = bookId,
                    activeHighlightPalette = currentHighlightPalette,
                    onUpdatePalette = onUpdateHighlightPalette,
                    isPageTurnAnimationEnabled = prefs.isPageTurnAnimationEnabled && !motionPolicy.eInk,
                    ttsHighlightInfo = activePlaybackFragment,
                    activeTextureId = activeTextureId,
                    activeTextureAlpha = activeTextureAlpha,
                    initialChapterIndexInBook = lastKnownLocator?.chapterIndex,
                    fallbackLocatorForReconfiguration = navigation.paginatedReconfigurationAnchor ?: lastKnownLocator,
                    explicitNavigationAnchor = paginatedExplicitNavigationAnchor,
                    explicitNavigationEpoch = paginatedExplicitNavigationEpoch,
                    isExternalNavigationInProgress = navigation.isNavigatingToPosition || navigation.isNavigatingByToc,
                    onReconfigurationAnchorCaptured = { locator ->
                        navigation.paginatedReconfigurationAnchor = locator
                        lastKnownLocator = locator
                    },
                    onReconfigurationRestoreActiveChanged = { isActive ->
                        navigation.isPaginatedReconfigurationRestoring = isActive
                        if (!isActive) navigation.paginatedReconfigurationAnchor = null
                    },
                    modifier = Modifier.alpha(if (isPagerInitialized && !navigation.isPaginatedReconfigurationRestoring) 1f else 0f),
                    onPaginatorReady = { newPaginator -> paginator = newPaginator },
                    onTap = { tapOffset ->
                        if (prefs.volumeScrollEnabled) containerFocusRequester.requestFocus()
                        if (tapOffset == null || !prefs.tapToNavigateEnabled) {
                            focusManager.clearFocus()
                            if (showBars || navigation.showFormatAdjustmentBars) {
                                showBars = false
                                navigation.showFormatAdjustmentBars = false
                            } else {
                                showBars = true
                            }
                        } else {
                            val oneQuarterWidthPx = constraints.maxWidth / 4f
                            when {
                                tapOffset.x < oneQuarterWidthPx -> {
                                    scope.launch {
                                        val targetPage = if (prefs.rightToLeftPagination) {
                                            (paginatedPagerState.currentPage + 1).coerceAtMost(paginatedPagerState.pageCount - 1)
                                        } else {
                                            (paginatedPagerState.currentPage - 1).coerceAtLeast(0)
                                        }
                                        if (targetPage != paginatedPagerState.currentPage) {
                                            if (motionPolicy.shouldAnimate(prefs.isPageTurnAnimationEnabled)) {
                                                paginatedPagerState.animateScrollToPage(targetPage, animationSpec = tween(700))
                                            } else paginatedPagerState.scrollToPage(targetPage)
                                        }
                                    }
                                }
                                tapOffset.x > (constraints.maxWidth - oneQuarterWidthPx) -> {
                                    scope.launch {
                                        val pageCount = paginatedPagerState.pageCount
                                        if (pageCount > 0) {
                                            val targetPage = if (prefs.rightToLeftPagination) {
                                                (paginatedPagerState.currentPage - 1).coerceAtLeast(0)
                                            } else {
                                                (paginatedPagerState.currentPage + 1).coerceAtMost(pageCount - 1)
                                            }
                                            if (targetPage != paginatedPagerState.currentPage) {
                                                if (motionPolicy.shouldAnimate(prefs.isPageTurnAnimationEnabled)) {
                                                    paginatedPagerState.animateScrollToPage(targetPage, animationSpec = tween(700))
                                                } else paginatedPagerState.scrollToPage(targetPage)
                                            }
                                        }
                                    }
                                }
                                else -> {
                                    focusManager.clearFocus()
                                    if (showBars || navigation.showFormatAdjustmentBars) {
                                        showBars = false
                                        navigation.showFormatAdjustmentBars = false
                                    } else {
                                        showBars = true
                                    }
                                }
                            }
                        }
                    },
                    isProUser = isProUser,
                    isOss = BuildConfig.FLAVOR == "oss",
                    onShowDictionaryUpsellDialog = { showDictionaryUpsellDialog = true },
                    onWordSelectedForAiDefinition = { text -> onDictionaryLookup(text) },
                    onTranslate = { text -> onTranslateLookup(text) },
                    onSearch = { text -> onSearchLookup(text) },
                    onStartTtsFromSelection = { cfi, offset -> startTtsFromSelectionPaginated(cfi, offset) },
                    userHighlights = userHighlights.filter { highlight ->
                        val currentChapter = currentChapterInPaginatedMode ?: return@filter false
                        highlight.chapterIndex in (currentChapter - 1)..(currentChapter + 1)
                    },
                    onHighlightCreated = { cfi, text, colorId, locator, style ->
                        val chapterIndex = locator.chapterIndex ?: currentChapterInPaginatedMode ?: 0
                        val (color, colorArgb) = highlightColorFromToken(colorId)
                        val finalCfi = processAndAddHighlight(
                            newCfi = cfi,
                            newText = text,
                            newColor = color,
                            chapterIndex = chapterIndex,
                            currentList = userHighlights,
                            locator = locator.withFallbacks(chapterIndex = chapterIndex, cfi = cfi, textQuote = text),
                            newColorArgb = colorArgb,
                            newStyle = style
                        )
                        if (navigation.pendingNoteForNewHighlight) {
                            navigation.pendingNoteForNewHighlight = false
                            navigation.highlightToNoteCfi = finalCfi
                        }
                    },
                    onHighlightRecolored = onHighlightRecolored,
                    onNoteRequested = { cfi ->
                        if (cfi != null) navigation.highlightToNoteCfi = cfi
                        else navigation.pendingNoteForNewHighlight = true
                    },
                    onFootnoteRequested = { html -> navigation.activeFootnoteHtml = html },
                    onInternalLinkNavigated = { targetPageIndex, targetLocatorFromLink ->
                        val currentLocator = currentEpubJumpLocator()
                        val bookPaginator = paginator as? BookPaginator
                        val targetChapter = targetLocatorFromLink?.chapterIndex
                            ?: bookPaginator?.findChapterIndexForPage(targetPageIndex)
                        val targetLocator = targetLocatorFromLink ?: bookPaginator?.getLocatorForPage(targetPageIndex)
                        val navigationEpoch = System.currentTimeMillis()
                        paginatedExplicitNavigationEpoch = navigationEpoch
                        paginatedExplicitNavigationAnchor = targetLocator
                        if (targetLocator != null) lastKnownLocator = targetLocator
                        bookPaginator?.onUserScrolledTo(targetPageIndex)
                        paginatedJumpLocatorForPage(
                            pageIndex = targetPageIndex,
                            targetLocator = targetLocator,
                            fallbackChapterIndex = targetChapter
                        )?.let { recordEpubJump(it, currentLocator) }
                    },
                    onHighlightDeleted = { cfi ->
                        userHighlights.find { it.cfi == cfi }?.let { userHighlights.remove(it) }
                    },
                    chapterHighlightIndexes = chapterHighlightIndexes
                )
                if (!isPagerInitialized) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}
