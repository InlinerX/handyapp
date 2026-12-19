package de.myhub.app.ui.video

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Context.videoStore: DataStore<Preferences> by preferencesDataStore(name = "myhub_videos")

data class LocalVideo(val uri: String, val name: String)

private val SEP = "\u0001"

fun extractYoutubeId(text: String): String? =
    Regex("""(?:youtu\.be/|youtube\.com/(?:watch\?(?:.*&)?v=|embed/|shorts/|live/))([A-Za-z0-9_-]{11})""")
        .find(text)?.groupValues?.get(1)

class VideoViewModel(private val app: Application) : AndroidViewModel(app) {
    private val key = stringSetPreferencesKey("local_videos")

    val videos: StateFlow<List<LocalVideo>> = app.videoStore.data.map { p ->
        (p[key] ?: emptySet()).mapNotNull {
            val parts = it.split(SEP, limit = 2)
            if (parts.size == 2) LocalVideo(parts[0], parts[1]) else null
        }.sortedBy { v -> v.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun add(uris: List<Uri>) {
        viewModelScope.launch {
            val entries = uris.map { uri ->
                runCatching {
                    app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                "$uri$SEP${displayName(uri)}"
            }
            app.videoStore.edit { it[key] = (it[key] ?: emptySet()) + entries }
        }
    }

    fun remove(video: LocalVideo) {
        viewModelScope.launch {
            app.videoStore.edit { p ->
                p[key] = (p[key] ?: emptySet()).filterNot { it.startsWith(video.uri + SEP) }.toSet()
            }
        }
    }

    private fun displayName(uri: Uri): String =
        runCatching {
            app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment ?: "Video"
}
