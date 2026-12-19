package de.myhub.app.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.myhub.app.data.NoteEntity
import de.myhub.app.ui.common.ScreenHeader
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Index 0 = Standard (keine Farbe). */
private val NoteColors = listOf<Color?>(
    null,
    Color(0xFFFF5C5C), Color(0xFFFF9F43), Color(0xFFFFD84D),
    Color(0xFF3DDC97), Color(0xFF4DA3FF), Color(0xFF8B7CFF),
)

@Composable
private fun noteContainer(index: Int): Color {
    val base = MaterialTheme.colorScheme.surfaceContainer
    val c = NoteColors.getOrNull(index) ?: return base
    return c.copy(alpha = 0.25f).compositeOver(base)
}

@Composable
fun NotesScreen(vm: NotesViewModel, onBack: () -> Unit) {
    val notes by vm.visible.collectAsState()
    val allNotes by vm.notes.collectAsState()
    val query by vm.query.collectAsState()
    var editing by remember { mutableStateOf<NoteEntity?>(null) }

    val current = editing
    if (current != null) {
        NoteEditor(initial = current, vm = vm, onClose = { editing = null })
        return
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
            ScreenHeader("Notizen", onBack)
            OutlinedTextField(
                value = query,
                onValueChange = { vm.query.value = it },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                placeholder = { Text("Notizen durchsuchen …") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { vm.query.value = "" }) { Icon(Icons.Rounded.Close, "Leeren") }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
            )
            if (notes.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (allNotes.isEmpty()) "Noch keine Notizen.\nTippe auf „Neue Notiz“." else "Keine Treffer.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(notes, key = { it.id }) { note ->
                        NoteCard(note, onClick = { editing = note }, onFavorite = { vm.toggleFavorite(note) })
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { editing = NoteEntity() },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("Neue Notiz") },
        )
    }
}

@Composable
private fun NoteCard(note: NoteEntity, onClick: () -> Unit, onFavorite: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = noteContainer(note.colorIndex)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text(
                    note.title.ifBlank { "Ohne Titel" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val preview = if (note.isChecklist) {
                    parseItems(note.content).take(4).joinToString("\n") { (if (it.checked) "☑ " else "☐ ") + it.text }
                } else note.content
                if (preview.isNotBlank()) {
                    Text(
                        preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            IconButton(onClick = onFavorite) {
                Icon(
                    if (note.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favorit",
                    tint = if (note.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NoteEditor(initial: NoteEntity, vm: NotesViewModel, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var noteId by remember { mutableLongStateOf(initial.id) }
    var title by remember { mutableStateOf(initial.title) }
    var color by remember { mutableIntStateOf(initial.colorIndex) }
    var favorite by remember { mutableStateOf(initial.favorite) }
    var checklist by remember { mutableStateOf(initial.isChecklist) }
    var text by remember { mutableStateOf(if (initial.isChecklist) "" else initial.content) }
    val items = remember {
        mutableStateListOf<CheckItem>().apply { if (initial.isChecklist) addAll(parseItems(initial.content)) }
    }
    var confirmDelete by remember { mutableStateOf(false) }

    fun isBlank(): Boolean =
        title.isBlank() && (if (checklist) items.all { it.text.isBlank() } else text.isBlank())

    fun build() = NoteEntity(
        id = noteId, title = title,
        content = if (checklist) serializeItems(items.filter { it.text.isNotBlank() }) else text,
        colorIndex = color, favorite = favorite, isChecklist = checklist,
        createdAt = initial.createdAt,
    )

    // Automatisch speichern, kurz nach jeder Änderung
    LaunchedEffect(title, text, color, favorite, checklist, items.toList()) {
        delay(600)
        if (!isBlank()) noteId = vm.save(build())
    }

    fun saveAndClose() {
        scope.launch {
            if (!isBlank()) noteId = vm.save(build())
            onClose()
        }
    }
    BackHandler { saveAndClose() }

    val transparent = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
    )

    Column(
        Modifier.fillMaxSize().background(noteContainer(color)).verticalScroll(rememberScrollState()).padding(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { saveAndClose() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Zurück") }
            Box(Modifier.weight(1f))
            IconButton(onClick = { favorite = !favorite }) {
                Icon(
                    if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favorit",
                    tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = {
                if (checklist) {
                    text = items.joinToString("\n") { it.text }
                    items.clear()
                } else {
                    items.clear()
                    items.addAll(text.lines().filter { it.isNotBlank() }.map { CheckItem(false, it) })
                    if (items.isEmpty()) items.add(CheckItem())
                    text = ""
                }
                checklist = !checklist
            }) {
                Icon(
                    Icons.Rounded.CheckBox, "Checkliste",
                    tint = if (checklist) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (noteId != 0L) {
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, "Löschen") }
            }
        }

        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NoteColors.forEachIndexed { i, c ->
                Box(
                    Modifier
                        .size(if (color == i) 34.dp else 28.dp)
                        .clip(CircleShape)
                        .background(c ?: MaterialTheme.colorScheme.outline)
                        .clickable { color = i },
                )
            }
        }

        TextField(
            value = title, onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Titel", style = MaterialTheme.typography.titleLarge) },
            textStyle = MaterialTheme.typography.titleLarge,
            colors = transparent, singleLine = true,
        )

        if (checklist) {
            items.forEachIndexed { i, item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = item.checked, onCheckedChange = { items[i] = item.copy(checked = it) })
                    TextField(
                        value = item.text,
                        onValueChange = { items[i] = item.copy(text = it) },
                        modifier = Modifier.weight(1f),
                        colors = transparent, singleLine = true,
                        placeholder = { Text("Eintrag") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                    )
                    IconButton(onClick = { items.removeAt(i) }) { Icon(Icons.Rounded.Close, "Eintrag entfernen") }
                }
            }
            TextButton(onClick = { items.add(CheckItem()) }, modifier = Modifier.padding(start = 8.dp)) {
                Icon(Icons.Rounded.Add, null)
                Text("Eintrag hinzufügen", Modifier.padding(start = 4.dp))
            }
        } else {
            TextField(
                value = text, onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Notiz schreiben …") },
                colors = transparent, minLines = 10,
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Notiz löschen?") },
            text = { Text("Die Notiz wird dauerhaft gelöscht.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.delete(build()); onClose() }) { Text("Löschen") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
        )
    }
}
