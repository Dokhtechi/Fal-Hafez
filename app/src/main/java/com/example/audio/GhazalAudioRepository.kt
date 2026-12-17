package com.example.audio

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import com.example.data.NetworkChecker
import com.example.model.Ghazal
import com.example.util.PersianNumbers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

private const val TAG = "GhazalAudioRepository"
private const val CATALOG_ASSET_FILE = "hafez_audio_catalog.json"
private const val OFFLINE_AUDIO_DIR = "hafez_audio_offline"
private const val MIN_VALID_AUDIO_BYTES = 8_192L
private const val GANJOOR_HAFEZ_POET_ID = 2
private const val GANJOOR_HAFEZ_GHAZAL_CAT_ID = 24

internal data class AudioCatalogConfig(
    val narrator: String = GhazalAudioUiState.DEFAULT_NARRATOR_NAME,
    val ganjoorApiEnabled: Boolean = true,
    val customUrlTemplate: String = "",
    val localAssetDir: String = "audio/garmaroudi",
    val ghazalUrls: Map<Int, String> = emptyMap(),
)

sealed interface AudioResolutionResult {
    data class Found(val source: ResolvedGhazalAudio) : AudioResolutionResult
    data class Unavailable(val persianMessage: String, val isOffline: Boolean) : AudioResolutionResult
}

sealed interface AudioDownloadResult {
    data class Ready(val localSource: ResolvedGhazalAudio) : AudioDownloadResult
    data class Failed(
        val persianMessage: String,
        val isStorageError: Boolean = false,
    ) : AudioDownloadResult
}

data class AudioTransferSummary(
    val copiedCount: Int = 0,
    val skippedCount: Int = 0,
    val failedCount: Int = 0,
)

/**
 * Verse-verified audio repository for Hafez ghazals (1..495) with isolated
 * per-ghazal offline download & storage (`filesDir/hafez_audio_offline/ghazal_{number}.mp3`).
 *
 * Strictly verifies that every Ganjoor poem matches the displayed ghazal's opening couplet
 * (matla) before accepting or downloading any recitation — preventing numbering mismatches
 * between local Divan numbering and Ganjoor Qazvini-Ghani numbering.
 */
class GhazalAudioRepository(
    private val context: Context,
    private val networkChecker: NetworkChecker,
) {
    private val metadataHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .callTimeout(PER_ATTEMPT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .build()

    private val downloadHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .writeTimeout(6, TimeUnit.SECONDS)
        .callTimeout(DOWNLOAD_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .build()

    // Keyed strictly by unique "id:number" so ghazals can never cross-contaminate
    private val resolvedRemoteCache = ConcurrentHashMap<String, ResolvedGhazalAudio>()

    @Volatile
    private var cachedCatalog: AudioCatalogConfig? = null

    private fun offlineDir(): File = File(context.filesDir, OFFLINE_AUDIO_DIR)

    private fun audioFileFor(ghazalNumber: Int): File =
        File(offlineDir(), "ghazal_$ghazalNumber.mp3")

    private fun metaFileFor(ghazalNumber: Int): File =
        File(offlineDir(), "ghazal_$ghazalNumber.meta.json")

    private fun partFileFor(ghazalNumber: Int): File =
        File(offlineDir(), "ghazal_$ghazalNumber.mp3.part")

    private fun cacheKey(ghazal: Ghazal): String = "${ghazal.id}:${ghazal.number}"

    private fun loadCatalogConfig(): AudioCatalogConfig {
        cachedCatalog?.let { return it }
        val parsed = runCatching {
            val raw = context.assets.open(CATALOG_ASSET_FILE)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            parseCatalogJson(raw)
        }.onFailure { err ->
            Log.w(TAG, "Using default audio catalog config", err)
        }.getOrDefault(AudioCatalogConfig())
        cachedCatalog = parsed
        return parsed
    }

    /**
     * Checks if a verified, intact offline audio file already exists on disk for this exact ghazal.
     */
    fun findVerifiedOfflineAudio(ghazal: Ghazal): ResolvedGhazalAudio? {
        val file = audioFileFor(ghazal.number)
        if (!file.isFile || file.length() < MIN_VALID_AUDIO_BYTES) return null

        val metaFile = metaFileFor(ghazal.number)
        if (!metaFile.isFile) {
            // Unverified leftover file without matching metadata — do not trust it
            return null
        }

        val expectedMatlaKey = computeMatlaKey(ghazal)
        return runCatching {
            val meta = JSONObject(metaFile.readText(Charsets.UTF_8))
            val storedId = meta.optInt("ghazalId", -1)
            val storedNumber = meta.optInt("ghazalNumber", -1)
            val storedMatlaKey = meta.optString("matlaKey", "")
            if (storedId != ghazal.id || storedNumber != ghazal.number || storedMatlaKey != expectedMatlaKey) {
                Log.w(TAG, "Offline audio metadata mismatch for ghazal ${ghazal.number}; ignoring stale file")
                return null
            }
            val narrator = meta.optString("narratorName", GhazalAudioUiState.DEFAULT_NARRATOR_NAME)
                .ifBlank { GhazalAudioUiState.DEFAULT_NARRATOR_NAME }
            val sourceLabel = meta.optString("sourceLabel", "ذخیره‌شده در دستگاه")
                .ifBlank { "ذخیره‌شده در دستگاه" }
            ResolvedGhazalAudio(
                ghazalId = ghazal.id,
                ghazalNumber = ghazal.number,
                sourceType = AudioSourceType.OFFLINE_DOWNLOADED,
                uriOrPath = file.absolutePath,
                narratorName = narrator,
                sourceLabel = sourceLabel,
                isGarmaroudiVoice = meta.optBoolean("isGarmaroudiVoice", false),
                isLocalOfflineFile = true,
                fileSizeBytes = file.length(),
                ganjoorPoemId = meta.optInt("ganjoorPoemId", 0),
                ganjoorUrl = meta.optString("ganjoorUrl", ""),
            )
        }.getOrNull()
    }

    fun hasSufficientFreeStorage(minRequiredBytes: Long = MIN_FREE_STORAGE_BYTES): Boolean {
        val dir = offlineDir()
        var probe: File? = if (dir.exists()) dir else context.filesDir
        if (probe != null && !probe.exists()) {
            runCatching { probe.mkdirs() }
        }
        while (probe != null && !probe.exists()) {
            probe = probe.parentFile
        }
        val usable = runCatching { probe?.usableSpace ?: 0L }.getOrDefault(0L)
        return usable >= minRequiredBytes
    }

    fun getOfflineCacheStats(): OfflineAudioCacheStats {
        val dir = offlineDir()
        if (!dir.isDirectory) return OfflineAudioCacheStats()
        val mp3Files = dir.listFiles { f ->
            f.isFile && f.name.endsWith(".mp3") && f.length() >= MIN_VALID_AUDIO_BYTES
        }.orEmpty()
        var totalBytes = 0L
        for (f in mp3Files) {
            totalBytes += f.length()
        }
        return OfflineAudioCacheStats(
            downloadedCount = mp3Files.size,
            totalBytes = totalBytes,
        )
    }

    fun deleteOfflineAudio(ghazal: Ghazal): Boolean {
        resolvedRemoteCache.remove(cacheKey(ghazal))
        val removedAudio = audioFileFor(ghazal.number).let { it.exists() && it.delete() }
        metaFileFor(ghazal.number).delete()
        partFileFor(ghazal.number).delete()
        return removedAudio
    }

    fun clearAllOfflineAudio(): Int {
        resolvedRemoteCache.clear()
        val dir = offlineDir()
        if (!dir.isDirectory) return 0
        var deletedMp3Count = 0
        dir.listFiles().orEmpty().forEach { file ->
            if (file.isFile) {
                val isMp3 = file.name.endsWith(".mp3")
                if (file.delete() && isMp3) {
                    deletedMp3Count++
                }
            }
        }
        return deletedMp3Count
    }

    suspend fun exportOfflineAudioToTree(
        treeUri: Uri,
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> },
    ): AudioTransferSummary = withContext(Dispatchers.IO) {
        val dir = offlineDir()
        if (!dir.isDirectory) return@withContext AudioTransferSummary()
        val mp3Files = dir.listFiles { f ->
            f.isFile && f.name.endsWith(".mp3") && f.length() >= MIN_VALID_AUDIO_BYTES
        }.orEmpty().sortedBy { it.name }
        if (mp3Files.isEmpty()) return@withContext AudioTransferSummary()

        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        val existingChildren = queryTreeChildren(treeUri).toMutableMap()

        var copied = 0
        var skipped = 0
        var failed = 0
        val total = mp3Files.size

        mp3Files.forEachIndexed { index, mp3File ->
            currentCoroutineContext().ensureActive()
            val number = extractGhazalNumberFromAudioName(mp3File.name)
            val metaFile = number?.let { metaFileFor(it) }?.takeIf { it.isFile }

            val existingMp3 = existingChildren[mp3File.name]
            val mp3AlreadyIdentical = existingMp3 != null && existingMp3.sizeBytes == mp3File.length()
            val mp3Ok = if (mp3AlreadyIdentical) {
                true
            } else {
                copyLocalFileToTree(
                    resolver = resolver,
                    treeUri = treeUri,
                    parentDocUri = parentDocUri,
                    localFile = mp3File,
                    mimeType = "audio/mpeg",
                    existing = existingMp3,
                )?.also { newChild ->
                    existingChildren[mp3File.name] = newChild
                } != null
            }

            if (metaFile != null) {
                val existingMeta = existingChildren[metaFile.name]
                val metaIdentical = existingMeta != null && existingMeta.sizeBytes == metaFile.length()
                if (!metaIdentical) {
                    copyLocalFileToTree(
                        resolver = resolver,
                        treeUri = treeUri,
                        parentDocUri = parentDocUri,
                        localFile = metaFile,
                        mimeType = "application/octet-stream",
                        existing = existingMeta,
                    )?.also { newChild ->
                        existingChildren[metaFile.name] = newChild
                    }
                }
            }

            when {
                !mp3Ok -> failed++
                mp3AlreadyIdentical -> skipped++
                else -> copied++
            }
            onProgress(index + 1, total)
        }

        AudioTransferSummary(copiedCount = copied, skippedCount = skipped, failedCount = failed)
    }

    suspend fun writeAppBackupManifestToTree(
        treeUri: Uri,
        fileName: String,
        manifestJson: String,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val existingChildren = queryTreeChildren(treeUri)
            listOf(fileName, "$fileName.json").distinct().forEach { candidateName ->
                existingChildren[candidateName]?.let { existing ->
                    runCatching { DocumentsContract.deleteDocument(resolver, existing.uri) }
                }
            }
            val createdUri = DocumentsContract.createDocument(
                resolver,
                parentDocUri,
                "application/octet-stream",
                fileName,
            ) ?: return@withContext false
            resolver.openOutputStream(createdUri, "w")?.use { output ->
                output.write(manifestJson.toByteArray(Charsets.UTF_8))
                output.flush()
            } ?: return@withContext false
            true
        }.onFailure { err ->
            Log.w(TAG, "Failed writing backup manifest $fileName", err)
        }.getOrDefault(false)
    }

    suspend fun readAppBackupManifestFromTree(
        treeUri: Uri,
        fileName: String,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val existingChildren = queryTreeChildren(treeUri)
            val entry = existingChildren[fileName] ?: existingChildren["$fileName.json"] ?: return@withContext null
            context.contentResolver.openInputStream(entry.uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
        }.onFailure { err ->
            Log.w(TAG, "Failed reading backup manifest $fileName", err)
        }.getOrNull()
    }

    suspend fun importOfflineAudioFromTree(
        treeUri: Uri,
        allGhazals: List<Ghazal>,
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> },
    ): AudioTransferSummary = withContext(Dispatchers.IO) {
        val dir = offlineDir()
        if (!dir.exists() && !dir.mkdirs()) {
            return@withContext AudioTransferSummary(failedCount = 1)
        }
        val ghazalByNumber = allGhazals.associateBy { it.number }
        val children = queryTreeChildren(treeUri)
        if (children.isEmpty()) return@withContext AudioTransferSummary()

        val resolver = context.contentResolver
        var copied = 0
        var skipped = 0
        var failed = 0

        val audioEntries = children.values
            .mapNotNull { child ->
                val num = extractGhazalNumberFromAudioName(child.displayName) ?: return@mapNotNull null
                num to child
            }
            .sortedBy { it.first }
        val total = audioEntries.size

        audioEntries.forEachIndexed { index, (number, audioChild) ->
            currentCoroutineContext().ensureActive()
            val ghazal = ghazalByNumber[number]
            if (ghazal == null) {
                onProgress(index + 1, total)
                return@forEachIndexed
            }
            if (findVerifiedOfflineAudio(ghazal) != null) {
                skipped++
                onProgress(index + 1, total)
                return@forEachIndexed
            }

            val metaChild = children["ghazal_$number.meta.json"]
                ?: children["ghazal_$number.meta.json.json"]

            val expectedMatlaKey = computeMatlaKey(ghazal)
            val parsedMetaText = if (metaChild != null) {
                runCatching {
                    resolver.openInputStream(metaChild.uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            } else {
                null
            }

            if (!parsedMetaText.isNullOrBlank()) {
                val metaValid = runCatching {
                    val obj = JSONObject(parsedMetaText)
                    obj.optInt("ghazalNumber", -1) == number &&
                        obj.optString("matlaKey", "") == expectedMatlaKey
                }.getOrDefault(false)
                if (!metaValid) {
                    failed++
                    onProgress(index + 1, total)
                    return@forEachIndexed
                }
            }

            val partFile = partFileFor(number)
            val targetFile = audioFileFor(number)
            val metaFile = metaFileFor(number)
            runCatching { partFile.delete() }

            val copySuccess = runCatching {
                resolver.openInputStream(audioChild.uri)?.use { input ->
                    FileOutputStream(partFile).use { output ->
                        input.copyTo(output, bufferSize = 16 * 1024)
                        output.flush()
                    }
                } ?: return@runCatching false

                if (!partFile.isFile || partFile.length() < MIN_VALID_AUDIO_BYTES) {
                    runCatching { partFile.delete() }
                    return@runCatching false
                }
                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }
                val finalMetaText = if (!parsedMetaText.isNullOrBlank()) {
                    parsedMetaText
                } else {
                    JSONObject().apply {
                        put("ghazalId", ghazal.id)
                        put("ghazalNumber", ghazal.number)
                        put("matlaKey", expectedMatlaKey)
                        put("narratorName", GhazalAudioUiState.DEFAULT_NARRATOR_NAME)
                        put("sourceLabel", "بازیابی‌شده از پوشه پشتیبان")
                        put("isGarmaroudiVoice", true)
                        put("fileSizeBytes", targetFile.length())
                    }.toString()
                }
                metaFile.writeText(finalMetaText, Charsets.UTF_8)
                true
            }.getOrDefault(false)

            if (copySuccess) {
                copied++
            } else {
                runCatching { partFile.delete() }
                failed++
            }
            onProgress(index + 1, total)
        }

        AudioTransferSummary(copiedCount = copied, skippedCount = skipped, failedCount = failed)
    }

    private data class TreeChildEntry(
        val documentId: String,
        val displayName: String,
        val sizeBytes: Long,
        val uri: Uri,
    )

    private fun queryTreeChildren(treeUri: Uri): Map<String, TreeChildEntry> {
        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        val result = HashMap<String, TreeChildEntry>()
        runCatching {
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                while (cursor.moveToNext()) {
                    val docId = if (idCol >= 0) cursor.getString(idCol).orEmpty() else ""
                    val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else -1L
                    if (docId.isNotEmpty() && name.isNotEmpty()) {
                        result[name] = TreeChildEntry(
                            documentId = docId,
                            displayName = name,
                            sizeBytes = size,
                            uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId),
                        )
                    }
                }
            }
        }
        return result
    }

    private fun copyLocalFileToTree(
        resolver: android.content.ContentResolver,
        treeUri: Uri,
        parentDocUri: Uri,
        localFile: File,
        mimeType: String,
        existing: TreeChildEntry?,
    ): TreeChildEntry? {
        return runCatching {
            if (existing != null) {
                runCatching { DocumentsContract.deleteDocument(resolver, existing.uri) }
            }
            val createdUri = DocumentsContract.createDocument(resolver, parentDocUri, mimeType, localFile.name)
                ?: return@runCatching null
            resolver.openOutputStream(createdUri, "w")?.use { output ->
                localFile.inputStream().use { input ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
                output.flush()
            } ?: return@runCatching null
            val createdId = DocumentsContract.getDocumentId(createdUri)
            TreeChildEntry(
                documentId = createdId,
                displayName = localFile.name,
                sizeBytes = localFile.length(),
                uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, createdId),
            )
        }.onFailure { err ->
            Log.w(TAG, "Failed exporting ${localFile.name} to SAF tree", err)
        }.getOrNull()
    }

    private fun extractGhazalNumberFromAudioName(name: String): Int? {
        val match = Regex("""^ghazal_(\d+)\.mp3$""", RegexOption.IGNORE_CASE).matchEntire(name.trim()) ?: return null
        val num = match.groupValues[1].toIntOrNull() ?: return null
        return num.takeIf { it in 1..495 }
    }

    /**
     * Resolves an exact, verse-verified audio source for [ghazal].
     * Returns an already-downloaded offline file immediately if available.
     */
    suspend fun resolveGhazalAudio(ghazal: Ghazal): AudioResolutionResult {
        if (ghazal.number !in 1..495) {
            return AudioResolutionResult.Unavailable(
                persianMessage = "شمارهٔ غزل برای پخش صوت معتبر نیست.",
                isOffline = false,
            )
        }

        return withContext(Dispatchers.IO) {
            // 1. Already downloaded & verified offline audio for this exact ghazal
            findVerifiedOfflineAudio(ghazal)?.let { offline ->
                return@withContext AudioResolutionResult.Found(offline)
            }

            val catalog = loadCatalogConfig()

            // 2. Bundled APK assets under assets/audio/garmaroudi/
            findBundledAssetForGhazal(catalog.localAssetDir, ghazal.number)?.let { assetPath ->
                return@withContext AudioResolutionResult.Found(
                    ResolvedGhazalAudio(
                        ghazalId = ghazal.id,
                        ghazalNumber = ghazal.number,
                        sourceType = AudioSourceType.LOCAL_ASSET,
                        uriOrPath = assetPath,
                        narratorName = catalog.narrator,
                        sourceLabel = "صوت ذخیره‌شده",
                        isGarmaroudiVoice = true,
                        isLocalOfflineFile = true,
                    ),
                )
            }

            // 3. Previously resolved remote source for this exact ghazal (verified in this session)
            resolvedRemoteCache[cacheKey(ghazal)]?.let { cachedRemote ->
                if (!networkChecker.isOnline()) {
                    return@withContext AudioResolutionResult.Unavailable(
                        persianMessage = "اتصال اینترنت برقرار نیست و این غزل هنوز دانلود نشده است.",
                        isOffline = true,
                    )
                }
                return@withContext AudioResolutionResult.Found(cachedRemote)
            }

            // Network required from here
            if (!networkChecker.isOnline()) {
                return@withContext AudioResolutionResult.Unavailable(
                    persianMessage = "اتصال اینترنت برقرار نیست و فایل صوتی غزل ${PersianNumbers.toPersian(ghazal.number)} ذخیره نشده است.",
                    isOffline = true,
                )
            }

            // 4. Explicit per-ghazal URL or configurable template in catalog
            val explicitUrl = catalog.ghazalUrls[ghazal.number]
                ?.trim()
                ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                ?.let { normalizeAudioUrl(it) }
                ?: buildUrlFromTemplate(catalog.customUrlTemplate, ghazal.number)

            if (!explicitUrl.isNullOrBlank()) {
                val resolved = ResolvedGhazalAudio(
                    ghazalId = ghazal.id,
                    ghazalNumber = ghazal.number,
                    sourceType = AudioSourceType.CUSTOM_URL,
                    uriOrPath = explicitUrl,
                    narratorName = catalog.narrator,
                    sourceLabel = "آرشیو استاد گرمارودی",
                    isGarmaroudiVoice = true,
                )
                resolvedRemoteCache[cacheKey(ghazal)] = resolved
                return@withContext AudioResolutionResult.Found(resolved)
            }

            // 5. Strictly verse-verified Ganjoor API lookup (bounded timeout)
            if (catalog.ganjoorApiEnabled) {
                val verified = withTimeoutOrNull(TOTAL_RESOLVE_TIMEOUT_MS) {
                    resolveVerifiedFromGanjoor(ghazal)
                }
                if (verified != null) {
                    resolvedRemoteCache[cacheKey(ghazal)] = verified
                    return@withContext AudioResolutionResult.Found(verified)
                }
            }

            AudioResolutionResult.Unavailable(
                persianMessage = "صوتِ متناظر با غزل ${PersianNumbers.toPersian(ghazal.number)} در گنجور یافت نشد یا سرور پاسخ نداد.",
                isOffline = false,
            )
        }
    }

    /**
     * Downloads a remote verified recitation into `filesDir/hafez_audio_offline/ghazal_{number}.mp3`
     * with atomic `.part` validation so incomplete/corrupted files are NEVER committed.
     */
    suspend fun downloadToOfflineCache(
        ghazal: Ghazal,
        remoteSource: ResolvedGhazalAudio,
        onProgress: (Float?) -> Unit = {},
    ): AudioDownloadResult {
        if (remoteSource.isLocalOfflineFile) {
            return AudioDownloadResult.Ready(remoteSource)
        }
        if (!networkChecker.isOnline()) {
            return AudioDownloadResult.Failed("اتصال اینترنت برقرار نیست؛ امکان دانلود فایل صوتی وجود ندارد.")
        }

        return withContext(Dispatchers.IO) {
            if (!hasSufficientFreeStorage()) {
                return@withContext AudioDownloadResult.Failed(
                    persianMessage = "فضای خالی حافظه دستگاه کافی نیست؛ لطفاً فضای ذخیره‌سازی را بررسی کنید.",
                    isStorageError = true,
                )
            }

            val dir = offlineDir()
            if (!dir.exists() && !dir.mkdirs()) {
                return@withContext AudioDownloadResult.Failed(
                    persianMessage = "امکان ایجاد پوشهٔ ذخیره‌سازی وجود ندارد.",
                    isStorageError = true,
                )
            }

            val partFile = partFileFor(ghazal.number)
            val targetFile = audioFileFor(ghazal.number)
            val metaFile = metaFileFor(ghazal.number)
            runCatching { partFile.delete() }

            val request = Request.Builder()
                .url(remoteSource.uriOrPath)
                .header("Accept", "audio/mpeg, audio/*;q=0.9, */*;q=0.5")
                .header("User-Agent", "FalHafezAndroid/1.0")
                .build()

            try {
                val downloadOutcome = executeCancellableDownload(request, partFile, onProgress)
                if (downloadOutcome is DownloadStreamOutcome.Error) {
                    runCatching { partFile.delete() }
                    return@withContext AudioDownloadResult.Failed(
                        persianMessage = downloadOutcome.persianMessage,
                        isStorageError = downloadOutcome.isStorageError,
                    )
                }

                val writtenBytes = (downloadOutcome as DownloadStreamOutcome.Success).bytesWritten
                if (!partFile.isFile || writtenBytes < MIN_VALID_AUDIO_BYTES) {
                    runCatching { partFile.delete() }
                    return@withContext AudioDownloadResult.Failed("فایل صوتی دریافت‌شده ناقص یا خالی بود و ذخیره نشد.")
                }

                // Commit atomically: replace target file + write verification metadata sidecar
                if (targetFile.exists()) {
                    targetFile.delete()
                }
                val renamed = partFile.renameTo(targetFile)
                if (!renamed) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }

                val metaJson = JSONObject().apply {
                    put("ghazalId", ghazal.id)
                    put("ghazalNumber", ghazal.number)
                    put("matlaKey", computeMatlaKey(ghazal))
                    put("narratorName", remoteSource.narratorName)
                    put("sourceLabel", remoteSource.sourceLabel)
                    put("isGarmaroudiVoice", remoteSource.isGarmaroudiVoice)
                    put("ganjoorPoemId", remoteSource.ganjoorPoemId)
                    put("ganjoorUrl", remoteSource.ganjoorUrl)
                    put("fileSizeBytes", targetFile.length())
                }
                metaFile.writeText(metaJson.toString(), Charsets.UTF_8)

                val localSource = remoteSource.copy(
                    sourceType = AudioSourceType.OFFLINE_DOWNLOADED,
                    uriOrPath = targetFile.absolutePath,
                    isLocalOfflineFile = true,
                    fileSizeBytes = targetFile.length(),
                )
                AudioDownloadResult.Ready(localSource)
            } catch (ce: CancellationException) {
                runCatching { partFile.delete() }
                throw ce
            } catch (err: Exception) {
                Log.w(TAG, "Failed downloading audio for ghazal ${ghazal.number}", err)
                runCatching { partFile.delete() }
                val storageErr = isLikelyStorageException(err)
                AudioDownloadResult.Failed(
                    persianMessage = if (storageErr) {
                        "خطا در ذخیره‌سازی یا کمبود فضای حافظه دستگاه؛ فایل ناقص حذف شد."
                    } else {
                        "دانلود فایل صوتی ناموفق بود؛ لطفاً اتصال اینترنت را بررسی کرده و دوباره تلاش کنید."
                    },
                    isStorageError = storageErr,
                )
            }
        }
    }

    /**
     * Step A: Check `/hafez/ghazal/sh{number}` on Ganjoor AND strictly verify its opening couplet.
     * Step B: If Ganjoor's numbering differs from our local Divan (e.g., #184 vs Ganjoor #255),
     *         search Ganjoor's Hafez Ghazals (`poetId=2&catId=24`) by the displayed ghazal's exact
     *         opening verse, verify the matched poem's text, and fetch ONLY that verified poem's recitations.
     */
    private suspend fun resolveVerifiedFromGanjoor(ghazal: Ghazal): ResolvedGhazalAudio? {
        // Step A: Direct URL check + strict verse verification
        val directUrl = "https://api.ganjoor.net/api/ganjoor/poem" +
            "?url=/hafez/ghazal/sh${ghazal.number}" +
            "&catInfo=false&catPoems=false&rhymes=false&recitations=true" +
            "&images=false&songs=false&comments=false&verseDetails=false&navigation=false"

        val directBody = executeCancellableString(buildJsonRequest(directUrl))
        if (!directBody.isNullOrBlank()) {
            val directMatched = runCatching {
                val obj = JSONObject(directBody)
                if (doesGanjoorPoemMatchGhazal(ghazal, obj)) {
                    extractBestRecitationFromGanjoorPoem(ghazal, obj)
                } else {
                    null
                }
            }.getOrNull()
            if (directMatched != null) return directMatched
        }

        // Step B: Search Ganjoor Hafez Ghazals by the ghazal's actual opening hemistich
        val searchQueries = buildGanjoorSearchQueries(ghazal)
        for (query in searchQueries) {
            val encoded = runCatching { URLEncoder.encode(query, "UTF-8") }.getOrNull() ?: continue
            val searchUrl = "https://api.ganjoor.net/api/ganjoor/poems/search" +
                "?term=$encoded&poetId=$GANJOOR_HAFEZ_POET_ID&catId=$GANJOOR_HAFEZ_GHAZAL_CAT_ID&PageNumber=1&PageSize=10"
            val searchBody = executeCancellableString(buildJsonRequest(searchUrl)) ?: continue

            val matchedCandidate = runCatching {
                findVerifiedPoemCandidateInSearchJson(ghazal, searchBody)
            }.getOrNull() ?: continue

            // If search result already includes recitations, use them; otherwise fetch by verified poemId
            val recitationsAlreadyPresent = matchedCandidate.poemJson.optJSONArray("recitations")
            if (recitationsAlreadyPresent != null && recitationsAlreadyPresent.length() > 0) {
                val resolved = extractBestRecitationFromGanjoorPoem(ghazal, matchedCandidate.poemJson)
                if (resolved != null) return resolved
            }

            if (matchedCandidate.poemId > 0) {
                val recUrl = "https://api.ganjoor.net/api/ganjoor/poem/${matchedCandidate.poemId}/recitations"
                val recBody = executeCancellableString(buildJsonRequest(recUrl))
                if (!recBody.isNullOrBlank()) {
                    val resolved = runCatching {
                        extractBestRecitationFromArray(
                            ghazal = ghazal,
                            recitations = JSONArray(recBody),
                            ganjoorPoemId = matchedCandidate.poemId,
                            ganjoorUrl = matchedCandidate.fullUrl,
                        )
                    }.getOrNull()
                    if (resolved != null) return resolved
                }
            }

            if (matchedCandidate.fullUrl.isNotBlank()) {
                val encodedFullUrl = runCatching { URLEncoder.encode(matchedCandidate.fullUrl, "UTF-8") }.getOrNull()
                if (!encodedFullUrl.isNullOrBlank()) {
                    val byUrlEndpoint = "https://api.ganjoor.net/api/ganjoor/poem" +
                        "?url=$encodedFullUrl&catInfo=false&catPoems=false&rhymes=false&recitations=true" +
                        "&images=false&songs=false&comments=false&verseDetails=false&navigation=false"
                    val byUrlBody = executeCancellableString(buildJsonRequest(byUrlEndpoint))
                    if (!byUrlBody.isNullOrBlank()) {
                        val resolved = runCatching {
                            val obj = JSONObject(byUrlBody)
                            if (doesGanjoorPoemMatchGhazal(ghazal, obj)) {
                                extractBestRecitationFromGanjoorPoem(ghazal, obj)
                            } else {
                                null
                            }
                        }.getOrNull()
                        if (resolved != null) return resolved
                    }
                }
            }
        }

        return null
    }

    private fun buildJsonRequest(url: String): Request = Request.Builder()
        .url(url)
        .header("Accept", "application/json")
        .header("User-Agent", "FalHafezAndroid/1.0")
        .build()

    private fun findBundledAssetForGhazal(assetDir: String, ghazalNumber: Int): String? {
        val files = runCatching { context.assets.list(assetDir)?.toSet().orEmpty() }
            .getOrDefault(emptySet())
        if (files.isEmpty()) return null
        val padded = ghazalNumber.toString().padStart(3, '0')
        val candidates = listOf(
            "ghazal_$padded.mp3",
            "ghazal_$ghazalNumber.mp3",
            "$padded.mp3",
            "$ghazalNumber.mp3",
            "ghazal_$padded.m4a",
            "ghazal_$ghazalNumber.m4a",
        )
        val matched = candidates.firstOrNull { it in files } ?: return null
        return "$assetDir/$matched"
    }

    private suspend fun executeCancellableString(request: Request): String? =
        try {
            suspendCancellableCoroutine { cont ->
                val call = metadataHttpClient.newCall(request)
                cont.invokeOnCancellation {
                    runCatching { call.cancel() }
                }
                call.enqueue(
                    object : Callback {
                        override fun onFailure(call: Call, e: IOException) {
                            if (cont.isActive) cont.resume(null)
                        }

                        override fun onResponse(call: Call, response: Response) {
                            response.use { res ->
                                val text = if (res.isSuccessful) {
                                    runCatching { res.body?.string() }.getOrNull()
                                } else {
                                    null
                                }
                                if (cont.isActive) cont.resume(text)
                            }
                        }
                    },
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }

    private sealed interface DownloadStreamOutcome {
        data class Success(val bytesWritten: Long) : DownloadStreamOutcome
        data class Error(
            val persianMessage: String,
            val isStorageError: Boolean = false,
        ) : DownloadStreamOutcome
    }

    private suspend fun executeCancellableDownload(
        request: Request,
        destFile: File,
        onProgress: (Float?) -> Unit,
    ): DownloadStreamOutcome {
        val coroutineContext = currentCoroutineContext()
        val call = downloadHttpClient.newCall(request)
        return try {
            suspendCancellableCoroutine { cont ->
                cont.invokeOnCancellation {
                    runCatching { call.cancel() }
                }
                call.enqueue(
                    object : Callback {
                        override fun onFailure(call: Call, e: IOException) {
                            if (cont.isActive) {
                                cont.resume(
                                    DownloadStreamOutcome.Error(
                                        "اتصال به سرور دانلود صوت برقرار نشد یا زمان انتظار به پایان رسید.",
                                    ),
                                )
                            }
                        }

                        override fun onResponse(call: Call, response: Response) {
                            response.use { res ->
                                if (!res.isSuccessful) {
                                    if (cont.isActive) {
                                        cont.resume(
                                            DownloadStreamOutcome.Error(
                                                "سرور صوتی پاسخ معتبر نداد (کد ${PersianNumbers.toPersian(res.code)}).",
                                            ),
                                        )
                                    }
                                    return
                                }

                                val contentType = res.header("Content-Type").orEmpty().lowercase()
                                if (contentType.contains("text/html") || contentType.contains("application/json")) {
                                    if (cont.isActive) {
                                        cont.resume(
                                            DownloadStreamOutcome.Error(
                                                "فایل بازگشتی از سرور، صوت معتبر نیست.",
                                            ),
                                        )
                                    }
                                    return
                                }

                                val body = res.body
                                if (body == null) {
                                    if (cont.isActive) {
                                        cont.resume(
                                            DownloadStreamOutcome.Error("بدنهٔ فایل صوتی خالی بود."),
                                        )
                                    }
                                    return
                                }

                                val expectedLength = body.contentLength()
                                var totalRead = 0L
                                val buffer = ByteArray(16 * 1024)

                                try {
                                    body.byteStream().use { input ->
                                        FileOutputStream(destFile).use { output ->
                                            var lastReportedPercent = -1
                                            while (true) {
                                                coroutineContext.ensureActive()
                                                val read = input.read(buffer)
                                                if (read == -1) break
                                                output.write(buffer, 0, read)
                                                totalRead += read
                                                if (expectedLength > 0L) {
                                                    val fraction = (totalRead.toFloat() / expectedLength.toFloat()).coerceIn(0f, 1f)
                                                    val percent = (fraction * 100f).toInt()
                                                    if (percent != lastReportedPercent) {
                                                        lastReportedPercent = percent
                                                        onProgress(fraction)
                                                    }
                                                } else if (lastReportedPercent == -1) {
                                                    lastReportedPercent = 0
                                                    onProgress(null)
                                                }
                                            }
                                            output.flush()
                                        }
                                    }
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (ioErr: Exception) {
                                    val storageErr = isLikelyStorageException(ioErr)
                                    if (cont.isActive) {
                                        cont.resume(
                                            DownloadStreamOutcome.Error(
                                                persianMessage = if (storageErr) {
                                                    "فضای کافی برای ذخیرهٔ فایل صوتی در حافظه دستگاه وجود ندارد."
                                                } else {
                                                    "دانلود فایل صوتی نیمه‌تمام ماند؛ لطفاً دوباره تلاش کنید."
                                                },
                                                isStorageError = storageErr,
                                            ),
                                        )
                                    }
                                    return
                                }

                                if (expectedLength > 0L && totalRead != expectedLength) {
                                    if (cont.isActive) {
                                        cont.resume(
                                            DownloadStreamOutcome.Error(
                                                "فایل صوتی به‌طور کامل دریافت نشد؛ لطفاً دوباره تلاش کنید.",
                                            ),
                                        )
                                    }
                                    return
                                }

                                if (cont.isActive) {
                                    cont.resume(DownloadStreamOutcome.Success(totalRead))
                                }
                            }
                        }
                    },
                )
            }
        } catch (ce: CancellationException) {
            runCatching { call.cancel() }
            throw ce
        }
    }

    internal data class VerifiedGanjoorCandidate(
        val poemId: Int,
        val fullUrl: String,
        val poemJson: JSONObject,
    )

    companion object {
        const val PER_ATTEMPT_TIMEOUT_MS = 7_500L
        const val TOTAL_RESOLVE_TIMEOUT_MS = 10_000L
        const val DOWNLOAD_TIMEOUT_MS = 22_000L
        const val MIN_FREE_STORAGE_BYTES = 25L * 1024L * 1024L // 25 MB safety buffer

        internal fun isLikelyStorageException(err: Throwable): Boolean {
            val msg = err.message.orEmpty().lowercase()
            return msg.contains("enospc") ||
                msg.contains("no space left") ||
                msg.contains("disk full") ||
                msg.contains("read-only file system") ||
                msg.contains("permission denied")
        }

        internal fun parseCatalogJson(rawJson: String): AudioCatalogConfig {
            val root = JSONObject(rawJson)
            val urlsObj = root.optJSONObject("ghazalUrls")
            val map = buildMap {
                if (urlsObj != null) {
                    val keys = urlsObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val num = key.toIntOrNull() ?: continue
                        val url = urlsObj.optString(key, "").trim()
                        if (url.isNotEmpty()) put(num, url)
                    }
                }
            }
            return AudioCatalogConfig(
                narrator = root.optString("narrator", GhazalAudioUiState.DEFAULT_NARRATOR_NAME)
                    .trim()
                    .ifEmpty { GhazalAudioUiState.DEFAULT_NARRATOR_NAME },
                ganjoorApiEnabled = root.optBoolean("ganjoorApiEnabled", true),
                customUrlTemplate = root.optString("customUrlTemplate", "").trim(),
                localAssetDir = root.optString("localAssetDir", "audio/garmaroudi").trim(),
                ghazalUrls = map,
            )
        }

        internal fun normalizeAudioUrl(url: String): String {
            val clean = url.trim()
            return if (clean.startsWith("http://", ignoreCase = true) &&
                (clean.contains("ganjoor.net", ignoreCase = true) ||
                    clean.contains("shenoto.com", ignoreCase = true))
            ) {
                "https://" + clean.substring(7)
            } else {
                clean
            }
        }

        internal fun buildUrlFromTemplate(template: String, ghazalNumber: Int): String? {
            val clean = template.trim()
            if (clean.isEmpty()) return null
            if (!clean.startsWith("https://") && !clean.startsWith("http://")) return null
            val padded3 = ghazalNumber.toString().padStart(3, '0')
            val expanded = clean
                .replace("{number3}", padded3)
                .replace("{number}", ghazalNumber.toString())
                .replace("{id}", ghazalNumber.toString())
            return normalizeAudioUrl(expanded)
        }

        internal fun normalizeForVerseMatch(text: String): String {
            val base = PersianNumbers.normalizePersianForSearch(text)
            return buildString(base.length) {
                for (ch in base) {
                    when (ch) {
                        'آ', 'أ', 'إ', 'ٱ' -> append('ا')
                        'ۀ', 'ة' -> append('ه')
                        'ؤ' -> append('و')
                        'ئ' -> append('ی')
                        else -> if (ch.isLetterOrDigit() || ch == ' ') append(ch)
                    }
                }
            }.replace(Regex("""\s+"""), " ").trim()
        }

        internal fun compactVerseForMatch(text: String): String =
            normalizeForVerseMatch(text).replace(" ", "")

        internal fun computeMatlaKey(ghazal: Ghazal): String {
            val first = ghazal.beyts.firstOrNull()?.first.orEmpty().ifBlank { ghazal.title }
            val second = ghazal.beyts.firstOrNull()?.second.orEmpty()
            return compactVerseForMatch("$first$second")
        }

        internal fun buildGanjoorSearchQueries(ghazal: Ghazal): List<String> {
            val firstHemistich = ghazal.beyts.firstOrNull()?.first.orEmpty().ifBlank { ghazal.title }
            val normalizedFirst = normalizeForVerseMatch(firstHemistich)
            val words = normalizedFirst.split(' ').filter { it.length >= 2 }
            val queries = LinkedHashSet<String>()
            if (words.size >= 4) {
                queries.add(words.take(4).joinToString(" "))
            }
            if (words.size >= 3) {
                queries.add(words.takeLast(3).joinToString(" "))
            }
            if (normalizedFirst.isNotBlank()) {
                queries.add(normalizedFirst)
            }
            return queries.toList()
        }

        internal fun diceBigramSimilarity(a: String, b: String): Double {
            if (a.isEmpty() || b.isEmpty()) return 0.0
            if (a == b) return 1.0
            if (a.length < 2 || b.length < 2) return 0.0
            val aCounts = HashMap<String, Int>()
            for (i in 0 until a.length - 1) {
                val bg = a.substring(i, i + 2)
                aCounts[bg] = (aCounts[bg] ?: 0) + 1
            }
            var intersection = 0
            for (i in 0 until b.length - 1) {
                val bg = b.substring(i, i + 2)
                val count = aCounts[bg] ?: 0
                if (count > 0) {
                    intersection++
                    aCounts[bg] = count - 1
                }
            }
            return (2.0 * intersection) / ((a.length - 1) + (b.length - 1)).toDouble()
        }

        /**
         * Strictly verifies whether a Ganjoor poem JSON object matches the exact displayed [ghazal]
         * by comparing the normalized opening couplet (first & second hemistich).
         */
        internal fun doesGanjoorPoemMatchGhazal(
            ghazal: Ghazal,
            ganjoorPoemObj: JSONObject,
        ): Boolean {
            val localFirstRaw = ghazal.beyts.firstOrNull()?.first.orEmpty().ifBlank { ghazal.title }
            val localSecondRaw = ghazal.beyts.firstOrNull()?.second.orEmpty()
            val localFirst = compactVerseForMatch(localFirstRaw)
            val localSecond = compactVerseForMatch(localSecondRaw)
            if (localFirst.length < 6) return false

            val remoteLines = extractOpeningLinesFromGanjoorPoem(ganjoorPoemObj)
            if (remoteLines.isEmpty()) return false

            val remoteFirst = compactVerseForMatch(remoteLines[0])
            val remoteSecond = remoteLines.getOrNull(1)?.let { compactVerseForMatch(it) }.orEmpty()

            val firstScore = diceBigramSimilarity(localFirst, remoteFirst)
            if (firstScore < 0.72) return false

            if (localSecond.length >= 6 && remoteSecond.length >= 6) {
                val secondScore = diceBigramSimilarity(localSecond, remoteSecond)
                return secondScore >= 0.65
            }

            // Fallback if Ganjoor returned combined single-line excerpt containing both hemistichs
            val combinedRemote = compactVerseForMatch(remoteLines.joinToString(" "))
            return combinedRemote.contains(localFirst) || firstScore >= 0.80
        }

        private fun extractOpeningLinesFromGanjoorPoem(obj: JSONObject): List<String> {
            val verses = obj.optJSONArray("verses")
            if (verses != null && verses.length() > 0) {
                val collected = ArrayList<String>(2)
                for (i in 0 until verses.length()) {
                    val v = verses.optJSONObject(i) ?: continue
                    val text = v.optString("text", "").trim()
                    if (text.isNotEmpty()) {
                        collected.add(text)
                        if (collected.size >= 2) break
                    }
                }
                if (collected.isNotEmpty()) return collected
            }

            val plainText = obj.optString("plainText", "").trim()
            if (plainText.isNotEmpty()) {
                val lines = plainText
                    .replace("\r\n", "\n")
                    .split('\n')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (lines.isNotEmpty()) return lines.take(2)
            }

            val excerpt = obj.optString("excerpt", "").trim()
            if (excerpt.isNotEmpty()) {
                val lines = excerpt
                    .replace("\r\n", "\n")
                    .split('\n')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (lines.isNotEmpty()) return lines.take(2)
            }

            return emptyList()
        }

        internal fun findVerifiedPoemCandidateInSearchJson(
            ghazal: Ghazal,
            rawSearchJson: String,
        ): VerifiedGanjoorCandidate? {
            val trimmed = rawSearchJson.trim()
            if (trimmed.isEmpty()) return null
            val items: JSONArray = when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val root = JSONObject(trimmed)
                    root.optJSONArray("items")
                        ?: root.optJSONArray("poems")
                        ?: root.optJSONArray("results")
                        ?: return null
                }

                else -> return null
            }

            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                if (doesGanjoorPoemMatchGhazal(ghazal, item)) {
                    val poemId = item.optInt("id", 0)
                    val fullUrl = item.optString("fullUrl", "").trim()
                    return VerifiedGanjoorCandidate(
                        poemId = poemId,
                        fullUrl = fullUrl,
                        poemJson = item,
                    )
                }
            }
            return null
        }

        internal fun extractBestRecitationFromGanjoorPoem(
            ghazal: Ghazal,
            poemObj: JSONObject,
        ): ResolvedGhazalAudio? {
            val recitations = poemObj.optJSONArray("recitations") ?: return null
            return extractBestRecitationFromArray(
                ghazal = ghazal,
                recitations = recitations,
                ganjoorPoemId = poemObj.optInt("id", 0),
                ganjoorUrl = poemObj.optString("fullUrl", "").trim(),
            )
        }

        internal fun extractBestRecitationFromArray(
            ghazal: Ghazal,
            recitations: JSONArray,
            ganjoorPoemId: Int,
            ganjoorUrl: String,
        ): ResolvedGhazalAudio? {
            if (recitations.length() == 0) return null

            var preferredGarmaroudi: ResolvedGhazalAudio? = null
            var verifiedFallback: ResolvedGhazalAudio? = null

            for (i in 0 until recitations.length()) {
                val rec = recitations.optJSONObject(i) ?: continue
                val rawUrl = rec.optString("mp3Url", "").trim()
                if (!rawUrl.startsWith("https://") && !rawUrl.startsWith("http://")) continue
                val mp3Url = normalizeAudioUrl(rawUrl)

                val artist = rec.optString("audioArtist", "").trim()
                val title = rec.optString("audioTitle", "").trim()
                val normalizedCombined = PersianNumbers.normalizePersianForSearch("$artist $title")

                val isGarmaroudi = normalizedCombined.contains("گرمارودی") ||
                    normalizedCombined.contains("garmaroudi") ||
                    normalizedCombined.contains("garmaroodi")

                if (isGarmaroudi) {
                    preferredGarmaroudi = ResolvedGhazalAudio(
                        ghazalId = ghazal.id,
                        ghazalNumber = ghazal.number,
                        sourceType = AudioSourceType.GANJOOR_GARMAROUDI,
                        uriOrPath = mp3Url,
                        narratorName = GhazalAudioUiState.DEFAULT_NARRATOR_NAME,
                        sourceLabel = "گنجور · استاد گرمارودی",
                        isGarmaroudiVoice = true,
                        ganjoorPoemId = ganjoorPoemId,
                        ganjoorUrl = ganjoorUrl,
                    )
                    break
                } else if (verifiedFallback == null) {
                    val displayArtist = artist.ifBlank { "خوانشگر گنجور" }
                    verifiedFallback = ResolvedGhazalAudio(
                        ghazalId = ghazal.id,
                        ghazalNumber = ghazal.number,
                        sourceType = AudioSourceType.GANJOOR_VERIFIED,
                        uriOrPath = mp3Url,
                        narratorName = displayArtist,
                        sourceLabel = "خوانش منطبق گنجور",
                        isGarmaroudiVoice = false,
                        ganjoorPoemId = ganjoorPoemId,
                        ganjoorUrl = ganjoorUrl,
                    )
                }
            }

            return preferredGarmaroudi ?: verifiedFallback
        }

        fun formatDurationPersian(milliseconds: Long): String {
            val safeSeconds = (milliseconds.coerceAtLeast(0L) / 1000L).toInt()
            val minutes = safeSeconds / 60
            val seconds = safeSeconds % 60
            val formatted = String.format(Locale.US, "%02d:%02d", minutes, seconds)
            return PersianNumbers.toPersian(formatted)
        }

        fun formatFileSizePersian(bytes: Long): String {
            if (bytes <= 0L) return ""
            val kb = bytes / 1024.0
            return if (kb < 1024.0) {
                "${PersianNumbers.toPersian(kb.toInt().coerceAtLeast(1))} کیلوبایت"
            } else {
                val mb = kb / 1024.0
                val formatted = String.format(Locale.US, "%.1f", mb).replace('.', '٫')
                "${PersianNumbers.toPersian(formatted)} مگابایت"
            }
        }
    }
}
