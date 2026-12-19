package de.myhub.app.ui.music

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import de.myhub.app.data.PlaylistEntity
import de.myhub.app.data.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun formatTime(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun MusicScreen(vm: MusicViewModel) {
    val context = LocalContext.current
    val visible by vm.visibleSongs.collectAsState()
    val all by vm.songs.collectAsState()
    val playlists by vm.playlists.collectAsState()
    val refs by vm.refs.collectAsState()
    val ui by vm.player.collectAsState()
    val query by vm.query.collectAsState()

    var tab by remember { mutableIntStateOf(0) }
    var openPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var showPlayer by remember { mutableStateOf(false) }
    var addToPlaylistFor by remember { mutableStateOf<SongEntity?>(null) }
    var newPlaylistDialog by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importSongs(uris)
    }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val current = all.find { it.id == ui.songId }
    if (showPlayer && current != null) {
        FullPlayer(vm, current, ui, onClose = { showPlayer = false })
        return
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Musik", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { openSpotify(context) }) { Text("Spotify öffnen") }
                FilledTonalButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                    Icon(Icons.Rounded.Add, null)
                    Text("Import", Modifier.padding(start = 4.dp))
                }
            }

            OutlinedTextField(
                value = query, onValueChange = { vm.query.value = it },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                placeholder = { Text("Songs und Interpreten suchen …") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { vm.query.value = "" }) { Icon(Icons.Rounded.Close, "Leeren") }
                },
                singleLine = true, shape = MaterialTheme.shapes.extraLarge,
            )

            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Titel") })
                Tab(selected = tab == 1, onClick = { tab = 1; openPlaylist = null }, text = { Text("Playlists") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Favoriten") })
            }

            Spacer(Modifier.height(8.dp))

            when {
                tab == 0 -> SongList(
                    songs = visible, empty = if (all.isEmpty()) "Noch keine Musik.\nTippe auf „Import“ und wähle Audiodateien von deinem Handy." else "Keine Treffer.",
                    ui = ui, vm = vm, queue = visible,
                    onAddToPlaylist = { addToPlaylistFor = it },
                )
                tab == 2 -> {
                    val favs = visible.filter { it.favorite }
                    SongList(
                        songs = favs, empty = "Noch keine Favoriten. Markiere Songs mit dem Stern.",
                        ui = ui, vm = vm, queue = favs,
                        onAddToPlaylist = { addToPlaylistFor = it },
                    )
                }
                openPlaylist == null -> {
                    Button(onClick = { newPlaylistDialog = true }) {
                        Icon(Icons.Rounded.Add, null)
                        Text("Neue Playlist", Modifier.padding(start = 4.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    if (playlists.isEmpty()) {
                        Text("Noch keine Playlists.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(playlists, key = { it.id }) { pl ->
                            val count = refs.count { it.playlistId == pl.id }
                            Card(
                                onClick = { openPlaylist = pl },
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            ) {
                                Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                        Text("$count Songs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { vm.deletePlaylist(pl) }) { Icon(Icons.Rounded.Delete, "Playlist löschen") }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val pl = openPlaylist!!
                    val ids = refs.filter { it.playlistId == pl.id }.map { it.songId }.toSet()
                    val plSongs = visible.filter { it.id in ids }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { openPlaylist = null }) { Text("‹ Playlists") }
                        Text(pl.name, style = MaterialTheme.typography.titleMedium)
                    }
                    SongList(
                        songs = plSongs, empty = "Diese Playlist ist leer. Füge Songs über das Menü (⋮) hinzu.",
                        ui = ui, vm = vm, queue = plSongs,
                        onAddToPlaylist = { addToPlaylistFor = it },
                        onRemoveFromPlaylist = { vm.removeFromPlaylist(pl.id, it.id) },
                    )
                }
            }
        }

        if (current != null) {
            MiniPlayer(current, ui, vm, onOpen = { showPlayer = true })
        }
    }

    if (newPlaylistDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newPlaylistDialog = false },
            title = { Text("Neue Playlist") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { vm.createPlaylist(name); newPlaylistDialog = false }) { Text("Erstellen") } },
            dismissButton = { TextButton(onClick = { newPlaylistDialog = false }) { Text("Abbrechen") } },
        )
    }

    addToPlaylistFor?.let { song ->
        AlertDialog(
            onDismissRequest = { addToPlaylistFor = null },
            title = { Text("Zu Playlist hinzufügen") },
            text = {
                if (playlists.isEmpty()) Text("Erstelle zuerst eine Playlist im Tab „Playlists“.")
                else Column {
                    playlists.forEach { pl ->
                        TextButton(onClick = { vm.addToPlaylist(pl.id, song.id); addToPlaylistFor = null }) { Text(pl.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { addToPlaylistFor = null }) { Text("Schließen") } },
        )
    }
}

private fun openSpotify(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

@Composable
private fun SongList(
    songs: List<SongEntity>,
    empty: String,
    ui: PlayerUi,
    vm: MusicViewModel,
    queue: List<SongEntity>,
    onAddToPlaylist: (SongEntity) -> Unit,
    onRemoveFromPlaylist: ((SongEntity) -> Unit)? = null,
) {
    if (songs.isEmpty()) {
        Text(empty, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(songs, key = { it.id }) { song ->
            SongRow(
                song = song, playing = ui.songId == song.id,
                onClick = { vm.play(song, queue) },
                onFavorite = { vm.toggleFavorite(song) },
                onAddToPlaylist = { onAddToPlaylist(song) },
                onRemoveFromPlaylist = onRemoveFromPlaylist?.let { f -> { f(song) } },
                onRemove = { vm.removeSong(song) },
            )
        }
    }
}

@Composable
private fun SongRow(
    song: SongEntity,
    playing: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(song.coverPath, 48.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                song.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                color = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onFavorite) {
            Icon(
                if (song.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favorit",
                tint = if (song.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "Mehr") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Zu Playlist hinzufügen") }, onClick = { menu = false; onAddToPlaylist() })
                if (onRemoveFromPlaylist != null) {
                    DropdownMenuItem(text = { Text("Aus Playlist entfernen") }, onClick = { menu = false; onRemoveFromPlaylist() })
                }
                DropdownMenuItem(text = { Text("Aus Bibliothek entfernen") }, onClick = { menu = false; onRemove() })
            }
        }
    }
}

@Composable
private fun Cover(path: String, size: Dp, modifier: Modifier = Modifier) {
    val bitmap by produceState<ImageBitmap?>(null, path) {
        value = if (path.isEmpty()) null else withContext(Dispatchers.IO) {
            runCatching {
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = 2 })?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(
        modifier.size(size).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MiniPlayer(song: SongEntity, ui: PlayerUi, vm: MusicViewModel, onOpen: () -> Unit) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Cover(song.coverPath, 44.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                Text(song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { vm.previous() }) { Icon(Icons.Rounded.SkipPrevious, "Zurück") }
            IconButton(onClick = { vm.togglePlay() }) {
                Icon(if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (ui.isPlaying) "Pause" else "Abspielen")
            }
            IconButton(onClick = { vm.next() }) { Icon(Icons.Rounded.SkipNext, "Weiter") }
        }
    }
}

@Composable
private fun FullPlayer(vm: MusicViewModel, song: SongEntity, ui: PlayerUi, onClose: () -> Unit) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat() }
    var volume by remember { mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    var drag by remember { mutableStateOf<Float?>(null) }
    val duration = ui.durationMs.coerceAtLeast(1L).toFloat()

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.KeyboardArrowDown, "Schließen") }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { vm.toggleFavorite(song) }) {
                Icon(
                    if (song.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favorit",
                    tint = if (song.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Cover(song.coverPath, 280.dp)
        Text(song.title, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(song.artist, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Column(Modifier.fillMaxWidth()) {
            Slider(
                value = drag ?: ui.positionMs.toFloat().coerceAtMost(duration),
                onValueChange = { drag = it },
                onValueChangeFinished = { drag?.let { vm.seekTo(it.toLong()) }; drag = null },
                valueRange = 0f..duration,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime((drag ?: ui.positionMs.toFloat()).toLong()), style = MaterialTheme.typography.labelSmall)
                Text(formatTime(ui.durationMs), style = MaterialTheme.typography.labelSmall)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.toggleShuffle() }) {
                Icon(Icons.Rounded.Shuffle, "Zufall", tint = if (ui.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { vm.previous() }) { Icon(Icons.Rounded.SkipPrevious, "Zurück", Modifier.size(36.dp)) }
            FilledIconButton(onClick = { vm.togglePlay() }, modifier = Modifier.size(72.dp)) {
                Icon(if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Abspielen/Pause", Modifier.size(40.dp))
            }
            IconButton(onClick = { vm.next() }) { Icon(Icons.Rounded.SkipNext, "Weiter", Modifier.size(36.dp)) }
            IconButton(onClick = { vm.cycleRepeat() }) {
                Icon(
                    if (ui.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Wiederholen",
                    tint = if (ui.repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.VolumeUp, "Lautstärke")
            Slider(
                value = volume,
                onValueChange = { volume = it; audio.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0) },
                valueRange = 0f..maxVol,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}
