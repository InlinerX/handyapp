package de.myhub.app.ui.links

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.myhub.app.data.LinkEntity

fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(context, "Link konnte nicht geöffnet werden", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinksScreen(
    vm: LinksViewModel,
    sharedUrl: String?,
    onSharedConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val links by vm.visible.collectAsState()
    val allLinks by vm.allLinks.collectAsState()
    val categories by vm.categories.collectAsState()
    val query by vm.query.collectAsState()
    val sort by vm.sort.collectAsState()
    val selectedCategory by vm.selectedCategory.collectAsState()

    var editing by remember { mutableStateOf<LinkEntity?>(null) }
    var dialogError by remember { mutableStateOf<String?>(null) }
    var toDelete by remember { mutableStateOf<LinkEntity?>(null) }
    var sortMenu by remember { mutableStateOf(false) }

    // Link aus dem Android-Teilen-Menü: Dialog direkt vorbefüllt öffnen
    LaunchedEffect(sharedUrl) {
        if (sharedUrl != null) {
            dialogError = null
            editing = LinkEntity(url = sharedUrl)
            onSharedConsumed()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Links", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                Box {
                    IconButton(onClick = { sortMenu = true }) { Icon(Icons.Rounded.Sort, "Sortieren") }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        LinkSort.entries.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(if (s == sort) "✓ ${s.label}" else s.label) },
                                onClick = { vm.sort.value = s; sortMenu = false },
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { vm.query.value = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Links durchsuchen …") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { vm.query.value = "" }) { Icon(Icons.Rounded.Close, "Leeren") }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
            )

            if (categories.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { vm.selectedCategory.value = null },
                            label = { Text("Alle") },
                        )
                    }
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { vm.selectedCategory.value = if (selectedCategory == cat) null else cat },
                            label = { Text(cat) },
                        )
                    }
                }
            }

            if (links.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (allLinks.isEmpty())
                            "Noch keine Links gespeichert.\nTippe auf „Neuer Link“ oder teile einen Link aus dem Browser mit MYHUB."
                        else "Keine Treffer.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(links, key = { it.id }) { link ->
                        LinkCard(
                            link = link,
                            onOpen = { vm.markOpened(link); openUrl(context, link.url) },
                            onFavorite = { vm.toggleFavorite(link) },
                            onEdit = { dialogError = null; editing = link },
                            onDelete = { toDelete = link },
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { dialogError = null; editing = LinkEntity() },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("Neuer Link") },
        )
    }

    editing?.let { initial ->
        LinkDialog(
            initial = initial,
            categories = categories,
            error = dialogError,
            onDismiss = { editing = null },
            onSave = { link ->
                vm.save(link) { ok ->
                    if (ok) editing = null else dialogError = "Dieser Link ist bereits gespeichert."
                }
            },
        )
    }

    toDelete?.let { link ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Link löschen?") },
            text = { Text("„${link.title}“ wird dauerhaft gelöscht.") },
            confirmButton = { TextButton(onClick = { vm.delete(link); toDelete = null }) { Text("Löschen") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun LinkCard(
    link: LinkEntity,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Card(
        onClick = onOpen,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(link.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    hostOf(link.url),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (link.description.isNotBlank()) {
                    Text(
                        link.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (link.category.isNotBlank()) {
                    SuggestionChip(onClick = {}, label = { Text(link.category) }, modifier = Modifier.padding(top = 6.dp))
                }
            }
            IconButton(onClick = onFavorite) {
                Icon(
                    if (link.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    "Favorit",
                    tint = if (link.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "Mehr") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Öffnen") }, leadingIcon = { Icon(Icons.Rounded.OpenInNew, null) }, onClick = { menu = false; onOpen() })
                    DropdownMenuItem(text = { Text("Bearbeiten") }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text("Löschen") }, leadingIcon = { Icon(Icons.Rounded.Delete, null) }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun LinkDialog(
    initial: LinkEntity,
    categories: List<String>,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (LinkEntity) -> Unit,
) {
    var title by remember { mutableStateOf(initial.title) }
    var url by remember { mutableStateOf(initial.url) }
    var description by remember { mutableStateOf(initial.description) }
    var category by remember { mutableStateOf(initial.category) }
    var favorite by remember { mutableStateOf(initial.favorite) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Neuer Link" else "Link bearbeiten") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = url, onValueChange = { url = it },
                    label = { Text("Adresse (URL)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    isError = error != null,
                    supportingText = { if (error != null) Text(error) },
                )
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Name (optional)") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Beschreibung") }, minLines = 2)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategorie") }, singleLine = true)
                if (categories.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { c -> SuggestionChip(onClick = { category = c }, label = { Text(c) }) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Favorit", Modifier.weight(1f))
                    Switch(checked = favorite, onCheckedChange = { favorite = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = url.isNotBlank(),
                onClick = { onSave(initial.copy(title = title, url = url, description = description, category = category, favorite = favorite)) },
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}
