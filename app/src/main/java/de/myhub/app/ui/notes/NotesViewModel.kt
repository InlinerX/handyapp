package de.myhub.app.ui.notes

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.myhub.app.data.AppDatabase
import de.myhub.app.data.NoteEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class CheckItem(val checked: Boolean = false, val text: String = "")

fun parseItems(content: String): List<CheckItem> =
    content.lines().filter { it.isNotEmpty() }.map { line ->
        when {
            line.startsWith("1|") -> CheckItem(true, line.removePrefix("1|"))
            line.startsWith("0|") -> CheckItem(false, line.removePrefix("0|"))
            else -> CheckItem(false, line)
        }
    }

fun serializeItems(items: List<CheckItem>): String =
    items.joinToString("\n") { (if (it.checked) "1|" else "0|") + it.text.replace("\n", " ") }

class NotesViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).noteDao()
    private val mutex = Mutex()

    val notes: StateFlow<List<NoteEntity>> =
        dao.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val query = MutableStateFlow("")

    val visible: StateFlow<List<NoteEntity>> = combine(notes, query) { list, q ->
        list.filter { q.isBlank() || it.title.contains(q, true) || it.content.contains(q, true) }
            .sortedWith(compareByDescending<NoteEntity> { it.favorite }.thenByDescending { it.updatedAt })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Speichert (neu oder geändert) und gibt die ID der Notiz zurück. */
    suspend fun save(note: NoteEntity): Long = mutex.withLock {
        val n = note.copy(updatedAt = System.currentTimeMillis())
        if (n.id == 0L) dao.insert(n) else { dao.update(n); n.id }
    }

    fun toggleFavorite(note: NoteEntity) {
        viewModelScope.launch { dao.update(note.copy(favorite = !note.favorite)) }
    }

    fun delete(note: NoteEntity) {
        viewModelScope.launch { dao.delete(note) }
    }
}
