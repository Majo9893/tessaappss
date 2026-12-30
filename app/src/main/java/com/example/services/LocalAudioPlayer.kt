package com.example.services

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.AudioLibrarySource
import com.example.data.LocalAudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "LocalAudioPlayer"
private val AUDIO_EXTS = setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "wma", "opus")

/**
 * Plays real audio tracks from the Podofo radio's library (Internal Disk / USB / SD Card / Playlist)
 * via Android's zero-permission Storage Access Framework (OpenMultipleDocuments + OpenDocumentTree)
 * with live progress tracking, repeat toggle, seek control, and active AudioSession callback for DSP EQ.
 */
class LocalAudioPlayer(
    private val context: Context,
    private val onAudioSessionReady: (Int) -> Unit = {},
    private val onTrackChanged: (LocalAudioTrack, Boolean) -> Unit = { _, _ -> }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null
    private var player: MediaPlayer? = null

    private val _queue = MutableStateFlow<List<LocalAudioTrack>>(emptyList())
    val queue: StateFlow<List<LocalAudioTrack>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _activeLibrarySource = MutableStateFlow(AudioLibrarySource.DISK)
    val activeLibrarySource: StateFlow<AudioLibrarySource> = _activeLibrarySource.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _repeatEnabled = MutableStateFlow(false)
    val repeatEnabled: StateFlow<Boolean> = _repeatEnabled.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    val currentTrack: LocalAudioTrack?
        get() = _queue.value.getOrNull(_currentIndex.value)

    fun setLibrarySource(source: AudioLibrarySource) {
        _activeLibrarySource.value = source
    }

    fun toggleRepeat() {
        val next = !_repeatEnabled.value
        _repeatEnabled.value = next
        runCatching { player?.isLooping = next }
    }

    fun toggleShuffle() {
        _shuffleEnabled.value = !_shuffleEnabled.value
    }

    fun removeTrackAt(index: Int) {
        val list = _queue.value.toMutableList()
        if (index !in list.indices) return
        val removingCurrent = index == _currentIndex.value
        list.removeAt(index)
        _queue.value = list
        if (list.isEmpty()) {
            stopInternal()
            _currentIndex.value = 0
        } else if (removingCurrent) {
            playIndex(index.coerceAtMost(list.lastIndex))
        } else if (index < _currentIndex.value) {
            _currentIndex.value = (_currentIndex.value - 1).coerceAtLeast(0)
        }
    }

    fun clearQueue() {
        stopInternal()
        _queue.value = emptyList()
        _currentIndex.value = 0
    }

    fun seekTo(positionMs: Long) {
        val mp = player ?: return
        runCatching {
            val dur = _durationMs.value.coerceAtLeast(0L)
            val clamped = positionMs.coerceIn(0L, if (dur > 0L) dur else positionMs).toInt()
            mp.seekTo(clamped)
            _positionMs.value = clamped.toLong()
        }
    }

    fun loadTracks(uris: List<Uri>, source: AudioLibrarySource = _activeLibrarySource.value): LocalAudioTrack? {
        if (uris.isEmpty()) return null
        val newTracks = uris.map { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = resolveDisplayName(uri)
                .substringBeforeLast('.')
                .replace('_', ' ')
                .ifBlank { "Audio skladba" }
            val duration = resolveDurationMs(uri)
            LocalAudioTrack(
                uriString = uri.toString(),
                title = displayName,
                subtitle = "${source.labelCs} · knihovna rádia",
                durationMs = duration,
                source = source
            )
        }
        val combined = if (source == AudioLibrarySource.PLAYLIST) {
            (_queue.value + newTracks).distinctBy { it.uriString }
        } else {
            newTracks
        }
        _queue.value = combined
        val startIdx = if (source == AudioLibrarySource.PLAYLIST) {
            (_queue.value.size - newTracks.size).coerceAtLeast(0)
        } else 0
        return playIndex(startIdx)
    }

    /**
     * Scans all audio files from a user-selected folder on the Podofo radio's Internal Disk,
     * USB flash drive, or SD card via Android SAF OpenDocumentTree (zero storage permissions!).
     */
    suspend fun loadFolderTree(treeUri: Uri, source: AudioLibrarySource): List<LocalAudioTrack> {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val found = withContext(Dispatchers.IO) {
            val result = mutableListOf<LocalAudioTrack>()
            val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                ?: return@withContext emptyList()
            collectAudioFromTree(treeUri, rootDocId, source, result, maxItems = 160, depth = 0)
            result.sortedBy { it.title.lowercase() }
        }
        if (found.isNotEmpty()) {
            _activeLibrarySource.value = source
            _queue.value = found
            playIndex(0)
        }
        return found
    }

    private fun collectAudioFromTree(
        treeUri: Uri,
        parentDocId: String,
        source: AudioLibrarySource,
        out: MutableList<LocalAudioTrack>,
        maxItems: Int,
        depth: Int
    ) {
        if (depth > 3 || out.size >= maxItems) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
                val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (c.moveToNext() && out.size < maxItems) {
                    val docId = if (idIdx >= 0) c.getString(idIdx).orEmpty() else continue
                    val name = if (nameIdx >= 0) c.getString(nameIdx).orEmpty() else "Skladba"
                    val mime = if (mimeIdx >= 0) c.getString(mimeIdx).orEmpty() else ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        collectAudioFromTree(treeUri, docId, source, out, maxItems, depth + 1)
                    } else {
                        val ext = name.substringAfterLast('.', "").lowercase()
                        if (mime.startsWith("audio/") || ext in AUDIO_EXTS) {
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            out.add(
                                LocalAudioTrack(
                                    uriString = docUri.toString(),
                                    title = name.substringBeforeLast('.').replace('_', ' '),
                                    subtitle = "${source.labelCs} · rádio knihovna",
                                    durationMs = 0L,
                                    source = source
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    fun playIndex(index: Int): LocalAudioTrack? {
        val list = _queue.value
        if (list.isEmpty()) return null
        val safeIdx = ((index % list.size) + list.size) % list.size
        _currentIndex.value = safeIdx
        val track = list[safeIdx]
        stopInternal()
        return runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                isLooping = _repeatEnabled.value
                setDataSource(context, Uri.parse(track.uriString))
                setOnCompletionListener {
                    if (!_repeatEnabled.value) {
                        next()
                    }
                }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "MediaPlayer error $what / $extra")
                    _isPlaying.value = false
                    true
                }
                prepare()
                start()
            }
            player = mp
            _isPlaying.value = true
            _durationMs.value = mp.duration.toLong().coerceAtLeast(track.durationMs)
            _positionMs.value = 0L
            onAudioSessionReady(mp.audioSessionId)
            onTrackChanged(track, true)
            startProgressLoop()
            track
        }.onFailure { e ->
            Log.e(TAG, "Failed playing track ${track.title}", e)
            _isPlaying.value = false
        }.getOrNull()
    }

    fun togglePlayPause(): Boolean? {
        val mp = player ?: return null
        return runCatching {
            if (mp.isPlaying) {
                mp.pause()
                _isPlaying.value = false
                currentTrack?.let { onTrackChanged(it, false) }
                false
            } else {
                mp.start()
                _isPlaying.value = true
                currentTrack?.let { onTrackChanged(it, true) }
                startProgressLoop()
                true
            }
        }.getOrNull()
    }

    fun next(): LocalAudioTrack? {
        val list = _queue.value
        if (list.isEmpty()) return null
        if (_shuffleEnabled.value && list.size > 1) {
            val candidates = list.indices.filter { it != _currentIndex.value }
            return playIndex(candidates.random())
        }
        return playIndex(_currentIndex.value + 1)
    }

    fun previous(): LocalAudioTrack? {
        if (_queue.value.isEmpty()) return null
        return playIndex(_currentIndex.value - 1)
    }

    fun pause() {
        runCatching {
            if (player?.isPlaying == true) {
                player?.pause()
            }
        }
        _isPlaying.value = false
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = player
                if (mp != null && _isPlaying.value) {
                    runCatching {
                        _positionMs.value = mp.currentPosition.toLong().coerceAtLeast(0L)
                        val dur = mp.duration.toLong()
                        if (dur > 0L) _durationMs.value = dur
                    }
                }
                delay(450L)
            }
        }
    }

    private fun stopInternal() {
        progressJob?.cancel()
        progressJob = null
        player?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        player = null
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = 0L
    }

    private fun resolveDisplayName(uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx).orEmpty()
                }
            }
        }
        return uri.lastPathSegment.orEmpty()
    }

    private fun resolveDurationMs(uri: Uri): Long {
        return runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } finally {
                retriever.release()
            }
        }.getOrDefault(0L)
    }

    fun release() {
        stopInternal()
        scope.cancel()
    }
}
