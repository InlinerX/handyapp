package de.myhub.app.ui.music

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import de.myhub.app.data.AppDatabase
import de.myhub.app.data.PlaylistEntity
import de.myhub.app.data.PlaylistSongEntity
import de.myhub.app.data.SongEntity
import de.myhub.app.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class PlayerUi(
    val songId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
)

class MusicViewModel(private val app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).musicDao()

    val songs: StateFlow<List<SongEntity>> =
        dao.observeSongs().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val playlists: StateFlow<List<PlaylistEntity>> =
        dao.observePlaylists().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val refs: StateFlow<List<PlaylistSongEntity>> =
        dao.observeRefs().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val query = MutableStateFlow("")
    val visibleSongs: StateFlow<List<SongEntity>> = combine(songs, query) { list, q ->
        list.filter { q.isBlank() || it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true) }
            .sortedBy { it.title.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val player = MutableStateFlow(PlayerUi())
    private var controller: MediaController? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = syncState()
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaItem?.mediaId?.toLongOrNull()?.let { id ->
                viewModelScope.launch { dao.markPlayed(id, System.currentTimeMillis()) }
            }
        }
    }

    init {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            runCatching { future.get() }.getOrNull()?.let { c ->
                controller = c
                c.addListener(listener)
                syncState()
            }
        }, ContextCompat.getMainExecutor(app))

        viewModelScope.launch {
            while (true) {
                delay(500)
                if (controller?.isPlaying == true) syncState()
            }
        }
    }

    private fun syncState() {
        val c = controller ?: return
        player.value = PlayerUi(
            songId = c.currentMediaItem?.mediaId?.toLongOrNull(),
            isPlaying = c.isPlaying,
            positionMs = c.currentPosition.coerceAtLeast(0),
            durationMs = c.duration.coerceAtLeast(0),
            shuffle = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
        )
    }

    private fun toItem(song: SongEntity): MediaItem =
        MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .apply { if (song.coverPath.isNotEmpty()) setArtworkUri(Uri.fromFile(File(song.coverPath))) }
                    .build(),
            )
            .build()

    fun play(song: SongEntity, queue: List<SongEntity>) {
        val c = controller ?: return
        val list = queue.ifEmpty { listOf(song) }
        val index = list.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        c.setMediaItems(list.map(::toItem), index, 0L)
        c.prepare()
        c.play()
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 3000) c.seekTo(0) else c.seekToPreviousMediaItem()
    }
    fun seekTo(ms: Long) { controller?.seekTo(ms) }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }
    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun toggleFavorite(song: SongEntity) {
        viewModelScope.launch { dao.setFavorite(song.id, !song.favorite) }
    }

    fun removeSong(song: SongEntity) {
        viewModelScope.launch {
            dao.deleteRefsForSong(song.id)
            dao.deleteSong(song.id)
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { dao.insertPlaylist(PlaylistEntity(name = name.trim())) }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            dao.deleteRefsForPlaylist(playlist.id)
            dao.deletePlaylist(playlist.id)
        }
    }

    fun addToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { dao.insertRef(PlaylistSongEntity(playlistId, songId)) }
    }

    fun removeFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { dao.deleteRef(playlistId, songId) }
    }

    /** Importiert Audiodateien (Storage Access Framework) samt Titel, Interpret und Cover. */
    fun importSongs(uris: List<Uri>) {
        viewModelScope.launch(Dispatchers.IO) {
            for (uri in uris) {
                runCatching {
                    app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                if (dao.findSongByUri(uri.toString()) != null) continue

                var title: String? = null
                var artist: String? = null
                var album: String? = null
                var duration = 0L
                var coverPath = ""
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(app, uri)
                    title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    retriever.embeddedPicture?.let { bytes ->
                        val dir = File(app.filesDir, "covers").apply { mkdirs() }
                        val file = File(dir, "${System.nanoTime()}.img")
                        file.writeBytes(bytes)
                        coverPath = file.absolutePath
                    }
                } catch (e: Exception) {
                    // Datei ohne lesbare Metadaten: Dateiname als Titel verwenden
                } finally {
                    runCatching { retriever.release() }
                }
                dao.insertSong(
                    SongEntity(
                        uri = uri.toString(),
                        title = title?.takeIf { it.isNotBlank() } ?: displayName(uri).substringBeforeLast('.'),
                        artist = artist?.takeIf { it.isNotBlank() } ?: "Unbekannter Interpret",
                        album = album?.takeIf { it.isNotBlank() } ?: "",
                        durationMs = duration,
                        coverPath = coverPath,
                    ),
                )
            }
        }
    }

    private fun displayName(uri: Uri): String =
        runCatching {
            app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment ?: "Song"

    override fun onCleared() {
        controller?.removeListener(listener)
        controller?.release()
        controller = null
        super.onCleared()
    }
}
