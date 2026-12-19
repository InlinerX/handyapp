package de.myhub.app.ui.home

import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.myhub.app.data.LinkEntity
import de.myhub.app.navigation.Dest
import de.myhub.app.ui.links.LinksViewModel
import de.myhub.app.ui.links.hostOf
import de.myhub.app.ui.music.MusicViewModel
import de.myhub.app.ui.notes.NotesViewModel
import de.myhub.app.ui.links.openUrl
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    userName: String,
    linksVm: LinksViewModel,
    notesVm: NotesViewModel,
    musicVm: MusicViewModel,
    onOpenRoute: (String) -> Unit,
    onNavigate: (Dest) -> Unit,
    onComingSoon: (String) -> Unit,
) {
    val context = LocalContext.current
    val links by linksVm.allLinks.collectAsState()
    val recent = links.filter { it.lastOpenedAt > 0 }.sortedByDescending { it.lastOpenedAt }.take(5)
    val allSongs by musicVm.songs.collectAsState()
    val recentSongs = allSongs.filter { it.lastPlayedAt > 0 }.sortedByDescending { it.lastPlayedAt }.take(3)
    val allNotes by notesVm.notes.collectAsState()
    val recentNotes = allNotes.sortedByDescending { it.updatedAt }.take(3)
    val favorites = links.filter { it.favorite }.sortedBy { it.title.lowercase() }

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000)
        }
    }
    val greeting = when (now.hour) {
        in 5..10 -> "Guten Morgen"
        in 11..17 -> "Hallo"
        in 18..22 -> "Guten Abend"
        else -> "Gute Nacht"
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Column(Modifier.fillMaxWidth().padding(24.dp)) {
                    Text(
                        if (userName.isBlank()) greeting else "$greeting, $userName",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        now.format(DateTimeFormatter.ofPattern("HH:mm")),
                        style = MaterialTheme.typography.displayLarge,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        now.format(DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", Locale.GERMAN)),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }

        item {
            SectionTitle("Schnellzugriff")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickTile("Links", Icons.Rounded.Link, Modifier.weight(1f)) { onNavigate(Dest.Links) }
                QuickTile("Musik", Icons.Rounded.MusicNote, Modifier.weight(1f)) { onNavigate(Dest.Music) }
                QuickTile("Notizen", Icons.Rounded.StickyNote2, Modifier.weight(1f)) { onOpenRoute("tool/notes") }
                QuickTile("Tools", Icons.Rounded.Apps, Modifier.weight(1f)) { onNavigate(Dest.Tools) }
            }
        }

        item { SectionTitle("Zuletzt geöffnete Links") }
        if (recent.isEmpty()) {
            item { EmptyHint("Noch keine Links geöffnet.") }
        } else {
            items(recent, key = { "recent_${it.id}" }) { link ->
                LinkRow(link) { linksVm.markOpened(link); openUrl(context, link.url) }
            }
        }

        item { SectionTitle("Favoriten") }
        if (favorites.isEmpty()) {
            item { EmptyHint("Markiere Links mit dem Stern, dann erscheinen sie hier.") }
        } else {
            items(favorites, key = { "fav_${it.id}" }) { link ->
                LinkRow(link) { linksVm.markOpened(link); openUrl(context, link.url) }
            }
        }

        item { SectionTitle("Zuletzt gehörte Musik") }
        if (recentSongs.isEmpty()) {
            item { EmptyHint("Noch keine Musik gehört.") }
        } else {
            items(recentSongs, key = { "song_${it.id}" }) { song ->
                Card(
                    onClick = { onNavigate(Dest.Music) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(song.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            song.artist, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        item { SectionTitle("Notizen") }
        if (recentNotes.isEmpty()) {
            item { EmptyHint("Noch keine Notizen.") }
        } else {
            items(recentNotes, key = { "note_${it.id}" }) { note ->
                Card(
                    onClick = { onOpenRoute("tool/notes") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        note.title.ifBlank { "Ohne Titel" },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
            }
        }

        item {
            SectionTitle("Speicherplatz")
            StorageCard()
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun EmptyHint(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun QuickTile(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, label, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun LinkRow(link: LinkEntity, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(link.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                hostOf(link.url),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StorageCard() {
    val context = LocalContext.current
    val stat = remember { StatFs(Environment.getDataDirectory().path) }
    val total = stat.totalBytes
    val free = stat.availableBytes
    val used = total - free
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(16.dp)) {
            LinearProgressIndicator(
                progress = { if (total > 0) used.toFloat() / total else 0f },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "${Formatter.formatFileSize(context, used)} belegt · ${Formatter.formatFileSize(context, free)} frei von ${Formatter.formatFileSize(context, total)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
