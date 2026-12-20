package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.BackgroundMusicController
import com.example.audio.BackgroundMusicUiState
import com.example.audio.BatchDownloadUiState
import com.example.audio.GhazalAudioController
import com.example.audio.GhazalAudioRepository
import com.example.audio.GhazalAudioUiState
import com.example.audio.GhazalBatchDownloader
import com.example.data.AppThemeMode
import com.example.data.HafezLocalRepository
import com.example.data.NetworkChecker
import com.example.data.OfflineIntentionRuleEngine
import com.example.data.OptionalAiResult
import com.example.data.OptionalGeminiService
import com.example.data.UserPreferencesRepository
import com.example.model.Ghazal
import com.example.model.IntentionTopic
import com.example.util.PersianNumbers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val LARGE_FONT_SCALE = 1.20f

enum class AppTab {
    FAL,
    BROWSE,
    FAVORITES,
}

sealed interface OptionalAiUiState {
    data object Idle : OptionalAiUiState
    data object Loading : OptionalAiUiState
    data class Success(val text: String) : OptionalAiUiState
    data class Error(val message: String) : OptionalAiUiState
}

enum class BackupOperationType {
    NONE,
    BACKING_UP,
    RESTORING,
}

data class BackupTransferUiState(
    val operation: BackupOperationType = BackupOperationType.NONE,
    val processedFiles: Int = 0,
    val totalFiles: Int = 0,
    val includeAudioFiles: Boolean = true,
    val includeAppSettings: Boolean = true,
    val lastStatusMessage: String? = null,
    val isLastStatusError: Boolean = false,
) {
    val isInProgress: Boolean
        get() = operation != BackupOperationType.NONE

    val progressFraction: Float?
        get() = if (isInProgress && totalFiles > 0) {
            (processedFiles.toFloat() / totalFiles.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
}

data class FalHafezUiState(
    val isLoadingDivan: Boolean = true,
    val activeTab: AppTab = AppTab.FAL,
    val allGhazals: List<Ghazal> = emptyList(),
    val currentGhazal: Ghazal? = null,
    val recentDrawnIds: List<Int> = emptyList(),
    val selectedIntention: IntentionTopic? = null,
    val selectedIntentionNote: String? = null,
    val favoriteIds: Set<Int> = emptySet(),
    val searchQuery: String = "",
    val activeHighlightQuery: String = "",
    val selectedMoodFilter: String? = null,
    val fontScaleMultiplier: Float = LARGE_FONT_SCALE,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val isBackgroundMusicEnabled: Boolean = true,
    val optionalApiKey: String = "",
    val isOnline: Boolean = false,
    val customIntentionInput: String = "",
    val aiUiState: OptionalAiUiState = OptionalAiUiState.Idle,
    val isSettingsDialogOpen: Boolean = false,
    val falDrawCounter: Int = 0,
    val expandedBeytIndices: Set<Int> = emptySet(),
    val backupState: BackupTransferUiState = BackupTransferUiState(),
) {
    val isAudioTransferInProgress: Boolean
        get() = backupState.isInProgress

    val isCurrentFavorite: Boolean
        get() = currentGhazal != null && favoriteIds.contains(currentGhazal.id)

    val hasApiKey: Boolean
        get() = optionalApiKey.isNotBlank()

    val favoriteGhazals: List<Ghazal>
        get() = allGhazals.filter { favoriteIds.contains(it.id) }

    val availableMoods: List<String>
        get() = allGhazals.map { it.moodCategory }.distinct()

    val areAllBeytsExpanded: Boolean
        get() {
            val total = currentGhazal?.beyts?.size ?: 0
            return total > 0 && expandedBeytIndices.size >= total
        }
}

class FalHafezViewModel(application: Application) : AndroidViewModel(application) {

    private val localRepository = HafezLocalRepository(application.applicationContext)
    private val prefsRepository = UserPreferencesRepository(application.applicationContext)
    private val networkChecker = NetworkChecker(application.applicationContext)
    private val geminiService = OptionalGeminiService()
    private val audioRepository = GhazalAudioRepository(
        context = application.applicationContext,
        networkChecker = networkChecker,
    )
    private val backgroundMusicController = BackgroundMusicController(
        context = application.applicationContext,
    )
    private val audioController = GhazalAudioController(
        context = application.applicationContext,
        repository = audioRepository,
        scope = viewModelScope,
        onOfflineCacheChanged = ::onSingleAudioCacheChanged,
        onRecitationPlaybackActiveChanged = backgroundMusicController::setRecitationActive,
    )
    private val batchDownloader = GhazalBatchDownloader(
        repository = audioRepository,
        networkChecker = networkChecker,
        scope = viewModelScope,
        onGhazalCached = ::onBatchGhazalCached,
    )

    private val _uiState = MutableStateFlow(FalHafezUiState())
    val uiState: StateFlow<FalHafezUiState> = _uiState.asStateFlow()

    val audioState: StateFlow<GhazalAudioUiState> = audioController.audioState
    val backgroundMusicState: StateFlow<BackgroundMusicUiState> = backgroundMusicController.state
    val batchDownloadState: StateFlow<BatchDownloadUiState> = batchDownloader.state

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        observeLocalPreferences()
        loadOfflineDivan()
    }

    private fun observeLocalPreferences() {
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                backgroundMusicController.setUserEnabled(
                    enabled = prefs.isBackgroundMusicEnabled,
                    clearRecitationSuppression = false,
                )
                _uiState.update { state ->
                    val mergedHistory = if (state.recentDrawnIds.isEmpty()) {
                        prefs.recentDrawnIds
                    } else {
                        state.recentDrawnIds
                    }
                    state.copy(
                        favoriteIds = prefs.favoriteGhazalIds,
                        optionalApiKey = prefs.optionalGeminiApiKey,
                        fontScaleMultiplier = prefs.fontScaleMultiplier,
                        themeMode = prefs.themeMode,
                        isBackgroundMusicEnabled = prefs.isBackgroundMusicEnabled,
                        recentDrawnIds = mergedHistory,
                        isOnline = networkChecker.isOnline(),
                    )
                }
            }
        }
    }

    private fun loadOfflineDivan() {
        viewModelScope.launch {
            val ghazals = localRepository.getAllGhazals()
            _uiState.update { state ->
                state.copy(
                    isLoadingDivan = false,
                    allGhazals = ghazals,
                    isOnline = networkChecker.isOnline(),
                )
            }
            audioController.syncToGhazal(_uiState.value.currentGhazal)
            batchDownloader.refreshStats(ghazals.size)
        }
    }

    fun selectTab(tab: AppTab) {
        if (tab != AppTab.FAL) {
            audioController.pauseForBackground()
        }
        _uiState.update { it.copy(activeTab = tab, isOnline = networkChecker.isOnline()) }
    }

    fun drawNewRandomFal() {
        val currentState = _uiState.value
        if (currentState.allGhazals.isEmpty()) return
        val activeHistory = buildList {
            addAll(currentState.recentDrawnIds)
            currentState.currentGhazal?.id?.let { currentId ->
                if (lastOrNull() != currentId) add(currentId)
            }
        }
        val next = localRepository.pickRandomGhazal(
            allGhazals = currentState.allGhazals,
            recentIds = activeHistory,
        )
        val maxWindow = maxRecentHistorySize(currentState.allGhazals.size)
        val updatedHistory = appendRecentHistory(activeHistory, next.id, currentState.allGhazals.size)
        _uiState.update { state ->
            state.copy(
                activeTab = AppTab.FAL,
                currentGhazal = next,
                recentDrawnIds = updatedHistory,
                activeHighlightQuery = "",
                selectedIntention = null,
                selectedIntentionNote = null,
                aiUiState = OptionalAiUiState.Idle,
                fontScaleMultiplier = LARGE_FONT_SCALE,
                falDrawCounter = state.falDrawCounter + 1,
                expandedBeytIndices = emptySet(),
                isOnline = networkChecker.isOnline(),
            )
        }
        audioController.syncToGhazal(next)
        viewModelScope.launch {
            prefsRepository.recordDrawnGhazal(next.id, maxWindow)
            prefsRepository.setFontScale(LARGE_FONT_SCALE)
        }
    }

    fun resetToIntentionState() {
        audioController.stopAllAudio(null)
        backgroundMusicController.onEnteredIntentionScreen()
        _uiState.update { state ->
            state.copy(
                activeTab = AppTab.FAL,
                currentGhazal = null,
                activeHighlightQuery = "",
                selectedIntention = null,
                selectedIntentionNote = null,
                aiUiState = OptionalAiUiState.Idle,
                expandedBeytIndices = emptySet(),
                isOnline = networkChecker.isOnline(),
            )
        }
    }

    fun openGhazal(ghazal: Ghazal, highlightQuery: String = "") {
        val currentState = _uiState.value
        val maxWindow = maxRecentHistorySize(currentState.allGhazals.size)
        val updatedHistory = appendRecentHistory(currentState.recentDrawnIds, ghazal.id, currentState.allGhazals.size)
        _uiState.update { state ->
            state.copy(
                activeTab = AppTab.FAL,
                currentGhazal = ghazal,
                recentDrawnIds = updatedHistory,
                activeHighlightQuery = highlightQuery.trim(),
                selectedIntention = null,
                selectedIntentionNote = null,
                aiUiState = OptionalAiUiState.Idle,
                fontScaleMultiplier = LARGE_FONT_SCALE,
                falDrawCounter = state.falDrawCounter + 1,
                expandedBeytIndices = emptySet(),
                isOnline = networkChecker.isOnline(),
            )
        }
        audioController.syncToGhazal(ghazal)
        viewModelScope.launch {
            prefsRepository.recordDrawnGhazal(ghazal.id, maxWindow)
            prefsRepository.setFontScale(LARGE_FONT_SCALE)
        }
    }

    fun toggleBeytMeaning(index: Int) {
        _uiState.update { state ->
            val total = state.currentGhazal?.beyts?.size ?: 0
            if (index !in 0 until total) return@update state
            val updated = if (index in state.expandedBeytIndices) {
                state.expandedBeytIndices - index
            } else {
                state.expandedBeytIndices + index
            }
            state.copy(expandedBeytIndices = updated)
        }
    }

    fun toggleAllBeytMeanings() {
        _uiState.update { state ->
            val total = state.currentGhazal?.beyts?.size ?: 0
            if (total == 0) return@update state
            val updated = if (state.expandedBeytIndices.size >= total) {
                emptySet()
            } else {
                (0 until total).toSet()
            }
            state.copy(expandedBeytIndices = updated)
        }
    }

    fun clearHighlight() {
        _uiState.update { it.copy(activeHighlightQuery = "") }
    }

    private fun maxRecentHistorySize(totalCount: Int): Int {
        if (totalCount <= 2) return 1
        return (totalCount / 5).coerceIn(6, 25)
    }

    private fun appendRecentHistory(history: List<Int>, newId: Int, totalCount: Int): List<Int> {
        val maxWindow = maxRecentHistorySize(totalCount)
        return (history.filter { it != newId } + newId).takeLast(maxWindow)
    }

    fun selectIntention(topic: IntentionTopic) {
        val ghazal = _uiState.value.currentGhazal ?: return
        val note = OfflineIntentionRuleEngine.buildIntentionNote(ghazal, topic)
        _uiState.update { state ->
            state.copy(
                selectedIntention = topic,
                selectedIntentionNote = note,
            )
        }
    }

    fun toggleCurrentFavorite() {
        val ghazal = _uiState.value.currentGhazal ?: return
        toggleFavoriteById(ghazal.id)
    }

    fun toggleFavoriteById(ghazalId: Int) {
        viewModelScope.launch {
            val added = prefsRepository.toggleFavorite(ghazalId)
            val msg = if (added) {
                "غزل به علاقه‌مندی‌ها اضافه شد."
            } else {
                "غزل از علاقه‌مندی‌ها حذف شد."
            }
            _snackbarEvents.tryEmit(msg)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectMoodFilter(mood: String?) {
        _uiState.update { state ->
            val toggled = if (state.selectedMoodFilter == mood) null else mood
            state.copy(selectedMoodFilter = toggled)
        }
    }

    fun getFilteredGhazals(state: FalHafezUiState): List<Ghazal> {
        val byQuery = localRepository.searchGhazals(state.allGhazals, state.searchQuery)
        val mood = state.selectedMoodFilter
        return if (mood.isNullOrBlank()) {
            byQuery
        } else {
            byQuery.filter { it.moodCategory == mood }
        }
    }

    fun cycleFontScale() {
        val current = _uiState.value.fontScaleMultiplier
        val next = when {
            current < 1.10f -> 1.20f
            current < 1.30f -> 1.38f
            else -> 1.0f
        }
        _uiState.update { it.copy(fontScaleMultiplier = next) }
        val label = when {
            next < 1.10f -> "اندازهٔ قلم: عادی"
            next < 1.30f -> "اندازهٔ قلم: درشت"
            else -> "اندازهٔ قلم: بسیار خوانا"
        }
        _snackbarEvents.tryEmit(label)
        viewModelScope.launch {
            prefsRepository.setFontScale(next)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            prefsRepository.setThemeMode(mode)
        }
    }

    fun setFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.9f, 1.45f)
        _uiState.update { it.copy(fontScaleMultiplier = clamped) }
        viewModelScope.launch {
            prefsRepository.setFontScale(clamped)
        }
    }

    fun openSettingsDialog() {
        audioController.refreshOfflineCacheStats()
        batchDownloader.refreshStats(_uiState.value.allGhazals.size)
        _uiState.update { it.copy(isSettingsDialogOpen = true, isOnline = networkChecker.isOnline()) }
    }

    fun dismissSettingsDialog() {
        _uiState.update { it.copy(isSettingsDialogOpen = false) }
    }

    fun saveOptionalApiKey(key: String) {
        viewModelScope.launch {
            prefsRepository.saveOptionalGeminiApiKey(key)
            val trimmed = key.trim()
            _uiState.update { it.copy(isOnline = networkChecker.isOnline()) }
            _snackbarEvents.tryEmit(
                if (trimmed.isEmpty()) {
                    "تنظیمات کلید پاک شد."
                } else {
                    "کلید در حافظهٔ دستگاه ذخیره شد."
                },
            )
        }
    }

    fun updateCustomIntentionInput(text: String) {
        _uiState.update { it.copy(customIntentionInput = text) }
    }

    fun requestOptionalGeminiInterpretation() {
        val state = _uiState.value
        val ghazal = state.currentGhazal ?: return
        val online = networkChecker.isOnline()
        _uiState.update { it.copy(isOnline = online) }

        if (state.optionalApiKey.isBlank()) {
            _uiState.update { it.copy(isSettingsDialogOpen = true) }
            return
        }
        if (!online) {
            _uiState.update {
                it.copy(
                    aiUiState = OptionalAiUiState.Error(
                        "اتصال اینترنت در دسترس نیست. تعبیر کامل غزل در بالا قابل مطالعه است.",
                    ),
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(aiUiState = OptionalAiUiState.Loading) }
            try {
                val result = geminiService.generateFreshInterpretation(
                    apiKey = state.optionalApiKey,
                    ghazal = ghazal,
                    selectedTopic = state.selectedIntention,
                    customIntention = state.customIntentionInput,
                )
                when (result) {
                    is OptionalAiResult.Success -> {
                        _uiState.update { it.copy(aiUiState = OptionalAiUiState.Success(result.text)) }
                    }

                    is OptionalAiResult.Error -> {
                        _uiState.update { it.copy(aiUiState = OptionalAiUiState.Error(result.persianMessage)) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        aiUiState = OptionalAiUiState.Error(
                            "دریافت تعبیر آنلاین ناموفق بود؛ تعبیر کامل غزل همچنان در دسترس است.",
                        ),
                    )
                }
            }
        }
    }

    fun buildCopyablePoemOnlyText(): String {
        val ghazal = _uiState.value.currentGhazal ?: return ""
        return ghazal.beyts.joinToString("\n") { beyt ->
            "${beyt.first.trim()}  /  ${beyt.second.trim()}"
        }.trim()
    }

    fun buildCopyableBeytText(beytIndex: Int): String {
        val ghazal = _uiState.value.currentGhazal ?: return ""
        val beyt = ghazal.beyts.getOrNull(beytIndex) ?: return ""
        return "${beyt.first.trim()}\n${beyt.second.trim()}"
    }

    fun buildShareableBeytText(beytIndex: Int): String {
        val ghazal = _uiState.value.currentGhazal ?: return ""
        val beyt = ghazal.beyts.getOrNull(beytIndex) ?: return ""
        return buildString {
            appendLine(beyt.first.trim())
            appendLine(beyt.second.trim())
            appendLine()
            append("— حافظ شیرازی (غزل شماره ${PersianNumbers.toPersian(ghazal.number)})")
        }
    }

    fun buildShareableFullText(): String {
        val state = _uiState.value
        val ghazal = state.currentGhazal ?: return ""
        val interp = ghazal.interpretation
        return buildString {
            appendLine("فال حافظ — غزل شماره ${PersianNumbers.toPersian(ghazal.number)}")
            appendLine("«${ghazal.title}»")
            appendLine()
            ghazal.beyts.forEach { beyt ->
                appendLine("${beyt.first}  /  ${beyt.second}")
            }
            appendLine()
            appendLine("——— تعبیر و پیام غزل ———")
            appendLine(interp.openingMeaning)
            appendLine()
            interp.verseSections.forEach { sec ->
                appendLine("${PersianNumbers.toPersian(sec.number)}. ${sec.title}")
                val quotes = sec.allQuotedBeyts
                if (quotes.size == 1) {
                    appendLine("«${quotes[0].first} / ${quotes[0].second}»")
                } else if (quotes.size > 1) {
                    quotes.forEachIndexed { idx, qb ->
                        val open = if (idx == 0) "«" else ""
                        val close = if (idx == quotes.lastIndex) "»" else ""
                        appendLine("$open${qb.first} / ${qb.second}$close")
                    }
                }
                appendLine(sec.explanation)
                appendLine()
            }
            appendLine("جمع‌بندی فال:")
            appendLine(interp.summaryHeadline)
            interp.summaryBullets.forEach { bullet ->
                appendLine("• $bullet")
            }
            appendLine()
            appendLine("برداشت شخصی از این غزل:")
            appendLine(interp.personalReflection)

            val topic = state.selectedIntention
            val note = state.selectedIntentionNote
            if (topic != null && !note.isNullOrBlank()) {
                appendLine()
                appendLine("یادداشت ویژهٔ نیت (${topic.persianTitle}):")
                appendLine(note)
            }

            val aiState = state.aiUiState
            if (aiState is OptionalAiUiState.Success) {
                appendLine()
                appendLine("——— تعبیر تازه بر اساس نیت (Gemini) ———")
                appendLine(aiState.text)
            }
        }.trim()
    }

    fun toggleAudioPlayPause() {
        _uiState.update { it.copy(isOnline = networkChecker.isOnline()) }
        audioController.togglePlayPause(_uiState.value.currentGhazal)
    }

    fun retryAudioRecitation() {
        _uiState.update { it.copy(isOnline = networkChecker.isOnline()) }
        audioController.retryRecitation(_uiState.value.currentGhazal)
    }

    fun stopAllAudio() {
        audioController.stopAllAudio(_uiState.value.currentGhazal)
    }

    fun downloadCurrentGhazalAudio() {
        _uiState.update { it.copy(isOnline = networkChecker.isOnline()) }
        audioController.downloadForOffline(_uiState.value.currentGhazal)
    }

    fun deleteCurrentGhazalOfflineAudio() {
        val ghazal = _uiState.value.currentGhazal ?: return
        viewModelScope.launch {
            val deleted = audioController.deleteOfflineAudioForGhazal(ghazal)
            if (deleted) {
                _snackbarEvents.tryEmit("فایل صوتی غزل ${PersianNumbers.toPersian(ghazal.number)} حذف شد.")
            }
        }
    }

    fun clearAllOfflineAudioCache() {
        batchDownloader.cancel()
        viewModelScope.launch {
            val removedCount = audioController.clearAllOfflineAudio()
            batchDownloader.refreshStats(_uiState.value.allGhazals.size)
            val message = if (removedCount > 0) {
                "حافظهٔ صوتی (${PersianNumbers.toPersian(removedCount)} غزل) پاکسازی شد."
            } else {
                "فایل صوتی‌ای برای حذف وجود نداشت."
            }
            _snackbarEvents.tryEmit(message)
        }
    }

    fun startOrResumeBatchAudioDownload() {
        val ghazals = _uiState.value.allGhazals
        if (ghazals.isEmpty()) return
        _uiState.update { it.copy(isOnline = networkChecker.isOnline()) }
        batchDownloader.startOrResume(ghazals)
    }

    fun pauseBatchAudioDownload() {
        batchDownloader.pause()
    }

    fun cancelBatchAudioDownload() {
        batchDownloader.cancel()
    }

    fun setBackupIncludeAudio(include: Boolean) {
        _uiState.update { state ->
            state.copy(
                backupState = state.backupState.copy(
                    includeAudioFiles = include,
                    lastStatusMessage = null,
                    isLastStatusError = false,
                ),
            )
        }
    }

    fun setBackupIncludeSettings(include: Boolean) {
        _uiState.update { state ->
            state.copy(
                backupState = state.backupState.copy(
                    includeAppSettings = include,
                    lastStatusMessage = null,
                    isLastStatusError = false,
                ),
            )
        }
    }

    fun exportOfflineAudioToFolder(treeUri: Uri) {
        backupAppToFolder(treeUri)
    }

    fun importOfflineAudioFromFolder(treeUri: Uri) {
        restoreAppFromFolder(treeUri)
    }

    fun backupAppToFolder(treeUri: Uri) {
        val currentBackup = _uiState.value.backupState
        if (currentBackup.isInProgress) return
        val includeAudio = currentBackup.includeAudioFiles
        val includeSettings = currentBackup.includeAppSettings
        if (!includeAudio && !includeSettings) {
            val msg = "لطفاً حداقل یکی از گزینه‌های فایل‌های صوتی یا تنظیمات برنامه را انتخاب کنید."
            _uiState.update {
                it.copy(
                    backupState = it.backupState.copy(
                        lastStatusMessage = msg,
                        isLastStatusError = true,
                    ),
                )
            }
            _snackbarEvents.tryEmit(msg)
            return
        }

        viewModelScope.launch {
            val stats = audioRepository.getOfflineCacheStats()
            _uiState.update { state ->
                state.copy(
                    backupState = state.backupState.copy(
                        operation = BackupOperationType.BACKING_UP,
                        processedFiles = 0,
                        totalFiles = if (includeAudio) stats.downloadedCount else 0,
                        lastStatusMessage = null,
                        isLastStatusError = false,
                    ),
                )
            }
            try {
                val audioSummary = if (includeAudio) {
                    audioRepository.exportOfflineAudioToTree(treeUri) { processed, total ->
                        _uiState.update { state ->
                            state.copy(
                                backupState = state.backupState.copy(
                                    processedFiles = processed,
                                    totalFiles = total,
                                ),
                            )
                        }
                    }
                } else {
                    null
                }

                val settingsWritten = if (includeSettings) {
                    val prefsSnapshot = prefsRepository.readCurrentPreferences()
                    val manifestJson = UserPreferencesRepository.serializeBackupManifestJson(
                        prefs = prefsSnapshot,
                        audioCount = stats.downloadedCount,
                        audioTotalBytes = stats.totalBytes,
                    )
                    audioRepository.writeAppBackupManifestToTree(
                        treeUri = treeUri,
                        fileName = UserPreferencesRepository.BACKUP_MANIFEST_FILE_NAME,
                        manifestJson = manifestJson,
                    )
                } else {
                    false
                }

                val msg = buildBackupResultMessage(
                    includeAudio = includeAudio,
                    audioSummary = audioSummary,
                    includeSettings = includeSettings,
                    settingsWritten = settingsWritten,
                    favoritesCount = _uiState.value.favoriteIds.size,
                )
                val hasError = (includeSettings && !settingsWritten) ||
                    (audioSummary != null && audioSummary.failedCount > 0 && audioSummary.copiedCount == 0 && !settingsWritten)
                _uiState.update { state ->
                    state.copy(
                        backupState = state.backupState.copy(
                            operation = BackupOperationType.NONE,
                            lastStatusMessage = msg,
                            isLastStatusError = hasError,
                        ),
                    )
                }
                _snackbarEvents.tryEmit(msg)
            } catch (ce: CancellationException) {
                _uiState.update { state ->
                    state.copy(backupState = state.backupState.copy(operation = BackupOperationType.NONE))
                }
                throw ce
            } catch (_: Exception) {
                val msg = "پشتیبان‌گیری در پوشهٔ انتخاب‌شده ناموفق بود."
                _uiState.update { state ->
                    state.copy(
                        backupState = state.backupState.copy(
                            operation = BackupOperationType.NONE,
                            lastStatusMessage = msg,
                            isLastStatusError = true,
                        ),
                    )
                }
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun restoreAppFromFolder(treeUri: Uri) {
        val currentBackup = _uiState.value.backupState
        if (currentBackup.isInProgress) return
        val ghazals = _uiState.value.allGhazals
        if (ghazals.isEmpty()) return

        val includeAudio = currentBackup.includeAudioFiles
        val includeSettings = currentBackup.includeAppSettings
        if (!includeAudio && !includeSettings) {
            val msg = "لطفاً حداقل یکی از گزینه‌های فایل‌های صوتی یا تنظیمات برنامه را انتخاب کنید."
            _uiState.update {
                it.copy(
                    backupState = it.backupState.copy(
                        lastStatusMessage = msg,
                        isLastStatusError = true,
                    ),
                )
            }
            _snackbarEvents.tryEmit(msg)
            return
        }

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    backupState = state.backupState.copy(
                        operation = BackupOperationType.RESTORING,
                        processedFiles = 0,
                        totalFiles = 0,
                        lastStatusMessage = null,
                        isLastStatusError = false,
                    ),
                )
            }
            try {
                var restoredSettingsCount = 0
                var settingsFound = false
                if (includeSettings) {
                    val manifestRaw = audioRepository.readAppBackupManifestFromTree(
                        treeUri = treeUri,
                        fileName = UserPreferencesRepository.BACKUP_MANIFEST_FILE_NAME,
                    )
                    val parsed = manifestRaw?.let { UserPreferencesRepository.parseBackupManifestJson(it) }
                    if (parsed != null) {
                        settingsFound = true
                        restoredSettingsCount = parsed.preferences.favoriteGhazalIds.size
                        prefsRepository.restorePreferences(parsed.preferences, mergeFavorites = true)
                    }
                }

                val audioSummary = if (includeAudio) {
                    audioRepository.importOfflineAudioFromTree(treeUri, ghazals) { processed, total ->
                        _uiState.update { state ->
                            state.copy(
                                backupState = state.backupState.copy(
                                    processedFiles = processed,
                                    totalFiles = total,
                                ),
                            )
                        }
                    }
                } else {
                    null
                }

                audioController.refreshOfflineStatus(_uiState.value.currentGhazal)
                batchDownloader.refreshStats(ghazals.size)

                val msg = buildRestoreResultMessage(
                    includeAudio = includeAudio,
                    audioSummary = audioSummary,
                    includeSettings = includeSettings,
                    settingsFound = settingsFound,
                    restoredFavoritesCount = restoredSettingsCount,
                )
                val nothingFound = !settingsFound &&
                    (audioSummary == null || (audioSummary.copiedCount == 0 && audioSummary.skippedCount == 0 && audioSummary.failedCount == 0))
                _uiState.update { state ->
                    state.copy(
                        backupState = state.backupState.copy(
                            operation = BackupOperationType.NONE,
                            lastStatusMessage = msg,
                            isLastStatusError = nothingFound,
                        ),
                    )
                }
                _snackbarEvents.tryEmit(msg)
            } catch (ce: CancellationException) {
                _uiState.update { state ->
                    state.copy(backupState = state.backupState.copy(operation = BackupOperationType.NONE))
                }
                throw ce
            } catch (_: Exception) {
                val msg = "بازیابی نسخهٔ پشتیبان از پوشهٔ انتخاب‌شده ناموفق بود."
                _uiState.update { state ->
                    state.copy(
                        backupState = state.backupState.copy(
                            operation = BackupOperationType.NONE,
                            lastStatusMessage = msg,
                            isLastStatusError = true,
                        ),
                    )
                }
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    private fun buildBackupResultMessage(
        includeAudio: Boolean,
        audioSummary: com.example.audio.AudioTransferSummary?,
        includeSettings: Boolean,
        settingsWritten: Boolean,
        favoritesCount: Int,
    ): String {
        val parts = mutableListOf<String>()
        if (includeSettings) {
            if (settingsWritten) {
                val favNote = if (favoritesCount > 0) {
                    " و ${PersianNumbers.toPersian(favoritesCount)} غزل علاقه‌مندی"
                } else {
                    ""
                }
                parts.add("تنظیمات برنامه$favNote ذخیره شد")
            } else {
                parts.add("ذخیرهٔ تنظیمات برنامه ناموفق بود")
            }
        }
        if (includeAudio && audioSummary != null) {
            when {
                audioSummary.copiedCount == 0 && audioSummary.skippedCount == 0 && audioSummary.failedCount == 0 ->
                    parts.add("فایل صوتی دانلودشده‌ای برای کپی وجود نداشت")
                audioSummary.copiedCount == 0 && audioSummary.failedCount == 0 ->
                    parts.add("همهٔ ${PersianNumbers.toPersian(audioSummary.skippedCount)} فایل صوتی از قبل در این پوشه موجود بودند")
                else -> buildString {
                    append(PersianNumbers.toPersian(audioSummary.copiedCount))
                    append(" فایل صوتی کپی شد")
                    if (audioSummary.skippedCount > 0) {
                        append(" (")
                        append(PersianNumbers.toPersian(audioSummary.skippedCount))
                        append(" مورد از قبل موجود)")
                    }
                    if (audioSummary.failedCount > 0) {
                        append("، ")
                        append(PersianNumbers.toPersian(audioSummary.failedCount))
                        append(" مورد ناموفق")
                    }
                }.let { parts.add(it) }
            }
        }
        return "پشتیبان‌گیری: ${parts.joinToString("؛ ")}."
    }

    private fun buildRestoreResultMessage(
        includeAudio: Boolean,
        audioSummary: com.example.audio.AudioTransferSummary?,
        includeSettings: Boolean,
        settingsFound: Boolean,
        restoredFavoritesCount: Int,
    ): String {
        val parts = mutableListOf<String>()
        if (includeSettings) {
            if (settingsFound) {
                val favNote = if (restoredFavoritesCount > 0) {
                    " و ${PersianNumbers.toPersian(restoredFavoritesCount)} علاقه‌مندی"
                } else {
                    ""
                }
                parts.add("تنظیمات$favNote بازیابی شد")
            } else if (!includeAudio) {
                parts.add("فایل پشتیبان تنظیمات در این پوشه یافت نشد")
            }
        }
        if (includeAudio && audioSummary != null) {
            when {
                audioSummary.copiedCount == 0 && audioSummary.skippedCount == 0 && audioSummary.failedCount == 0 ->
                    if (!settingsFound) {
                        parts.add("نسخهٔ پشتیبان یا فایل صوتی معتبری در این پوشه یافت نشد")
                    } else {
                        parts.add("فایل صوتی‌ای در پوشه نبود")
                    }
                audioSummary.copiedCount == 0 && audioSummary.failedCount == 0 ->
                    parts.add("همهٔ ${PersianNumbers.toPersian(audioSummary.skippedCount)} فایل صوتی پوشه از قبل در برنامه آماده‌اند")
                else -> buildString {
                    append(PersianNumbers.toPersian(audioSummary.copiedCount))
                    append(" فایل صوتی بازیابی شد")
                    if (audioSummary.skippedCount > 0) {
                        append(" (")
                        append(PersianNumbers.toPersian(audioSummary.skippedCount))
                        append(" مورد از قبل موجود)")
                    }
                    if (audioSummary.failedCount > 0) {
                        append("، ")
                        append(PersianNumbers.toPersian(audioSummary.failedCount))
                        append(" مورد نامعتبر")
                    }
                }.let { parts.add(it) }
            }
        }
        return "بازیابی: ${parts.joinToString("؛ ")}."
    }

    private fun onSingleAudioCacheChanged() {
        val total = _uiState.value.allGhazals.size
        if (total > 0) {
            batchDownloader.refreshStats(total)
        }
    }

    private fun onBatchGhazalCached(ghazal: Ghazal) {
        val current = _uiState.value.currentGhazal
        if (current != null && current.number == ghazal.number) {
            audioController.refreshOfflineStatus(current)
        } else {
            audioController.refreshOfflineCacheStats()
        }
    }

    fun toggleAudioMute() {
        audioController.toggleMute()
    }

    fun seekAudioTo(positionMs: Long) {
        audioController.seekTo(positionMs)
    }

    fun toggleBackgroundMusic() {
        val currentlyActive = backgroundMusicState.value.isActiveForUi
        setBackgroundMusicEnabled(!currentlyActive, showSnackbar = true)
    }

    fun setBackgroundMusicEnabled(enabled: Boolean, showSnackbar: Boolean = false) {
        backgroundMusicController.setUserEnabled(enabled = enabled, clearRecitationSuppression = true)
        _uiState.update { it.copy(isBackgroundMusicEnabled = enabled) }
        if (showSnackbar) {
            _snackbarEvents.tryEmit(
                if (enabled) "موسیقی سنتی پس‌زمینه فعال شد." else "موسیقی سنتی پس‌زمینه بی‌صدا شد.",
            )
        }
        viewModelScope.launch {
            prefsRepository.setBackgroundMusicEnabled(enabled)
        }
    }

    fun onAppForegrounded() {
        backgroundMusicController.setAppInForeground(true)
    }

    fun onAppBackgrounded() {
        audioController.pauseForBackground()
        backgroundMusicController.setAppInForeground(false)
    }

    override fun onCleared() {
        batchDownloader.cancel()
        audioController.release()
        backgroundMusicController.release()
        super.onCleared()
    }

    fun notifyPoemOnlyCopied() {
        _snackbarEvents.tryEmit("متن شعر غزل در حافظه کپی شد.")
    }

    fun notifyCopied() {
        _snackbarEvents.tryEmit("متن کامل غزل و تعبیر در حافظه کپی شد.")
    }

    fun notifyShareFallbackCopied() {
        _snackbarEvents.tryEmit("پنجرهٔ اشتراک‌گذاری در دسترس نبود؛ متن کامل غزل و تعبیر کپی شد.")
    }

    fun notifyBeytCopied() {
        _snackbarEvents.tryEmit("بیت در حافظه کپی شد.")
    }

    fun notifyBeytShareFallbackCopied() {
        _snackbarEvents.tryEmit("پنجرهٔ اشتراک‌گذاری در دسترس نبود؛ بیت در حافظه کپی شد.")
    }
}
