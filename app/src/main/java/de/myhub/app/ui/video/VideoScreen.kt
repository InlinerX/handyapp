package de.myhub.app.ui.video

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import de.myhub.app.data.LinkEntity
import de.myhub.app.ui.common.ScreenHeader
import de.myhub.app.ui.links.LinksViewModel

@Composable
fun VideoScreen(onBack: () -> Unit, linksVm: LinksViewModel, vm: VideoViewModel = viewModel()) {
    var tab by remember { mutableStateOf(0) }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        ScreenHeader("Videos", onBack)
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("YouTube") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Meine Videos (offline)") })
        }
        if (tab == 0) YouTubeTab(linksVm) else LocalTab(vm)
    }
}

// ---------- YouTube ansehen (offizieller Einbett-Player, braucht Internet) ----------
@Composable
private fun YouTubeTab(linksVm: LinksViewModel) {
    val context = LocalContext.current
    val links by linksVm.allLinks.collectAsState()
    var input by remember { mutableStateOf("") }
    var videoId by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val saved = links.filter { extractYoutubeId(it.url) != null }

    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = input, onValueChange = { input = it; message = null },
            label = { Text("YouTube-Link einfügen") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            supportingText = { message?.let { Text(it) } },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val id = extractYoutubeId(input)
                if (id == null) message = "Das ist kein gültiger YouTube-Link." else videoId = id
            }) { Text("Abspielen") }
            OutlinedButton(
                enabled = videoId != null,
                onClick = {
                    videoId?.let { id ->
                        linksVm.save(LinkEntity(title = "YouTube-Video", url = "https://www.youtube.com/watch?v=$id", category = "YouTube")) { ok ->
                            message = if (ok) "In Links gespeichert." else "Ist schon in deinen Links."
                        }
                    }
                },
            ) { Text("In Links speichern") }
        }

        videoId?.let { id ->
            YouTubePlayer(id, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
            OutlinedButton(onClick = {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$id")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }) { Text("In YouTube öffnen") }
        }

        if (saved.isNotEmpty()) {
            Text("Gespeicherte YouTube-Links", style = MaterialTheme.typography.titleMedium)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(saved, key = { it.id }) { link ->
                    Card(
                        onClick = { videoId = extractYoutubeId(link.url) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Text(link.title, Modifier.padding(16.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubePlayer(videoId: String, modifier: Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                setBackgroundColor(android.graphics.Color.BLACK)
            }
        },
        update = { wv ->
            if (wv.tag != videoId) {
                wv.tag = videoId
                val html = """
                    <html><body style="margin:0;background:#000">
                    <iframe style="position:absolute;top:0;left:0;width:100%;height:100%;border:0"
                      src="https://www.youtube.com/embed/$videoId?playsinline=1&rel=0"
                      allow="autoplay; encrypted-media; picture-in-picture" allowfullscreen></iframe>
                    </body></html>
                """.trimIndent()
                wv.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "utf-8", null)
            }
        },
        onRelease = { it.destroy() },
    )
}

// ---------- Eigene Videos vom Handy (offline) ----------
@Composable
private fun LocalTab(vm: VideoViewModel) {
    val videos by vm.videos.collectAsState()
    var current by remember { mutableStateOf<LocalVideo?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.add(uris)
    }

    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = { picker.launch(arrayOf("video/*")) }) {
            Icon(Icons.Rounded.Add, null)
            Text("Videos hinzufügen", Modifier.padding(start = 8.dp))
        }
        current?.let { v -> LocalPlayer(Uri.parse(v.uri), Modifier.fillMaxWidth().aspectRatio(16f / 9f)) }

        if (videos.isEmpty()) {
            Text(
                "Noch keine Videos. Füge Videodateien von deinem Handy hinzu, sie laufen ohne Internet.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(videos, key = { it.uri }) { video ->
                Card(
                    onClick = { current = video },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Row(Modifier.padding(start = 16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(video.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { if (current == video) current = null; vm.remove(video) }) {
                            Icon(Icons.Rounded.Delete, "Aus Liste entfernen")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalPlayer(uri: Uri, modifier: Modifier) {
    val context = LocalContext.current
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    AndroidView(
        modifier = modifier,
        factory = { ctx -> PlayerView(ctx).apply { this.player = player } },
        update = { it.player = player },
    )
}
