package de.myhub.app.ui.links

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.myhub.app.data.AppDatabase
import de.myhub.app.data.LinkEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LinkSort(val label: String) {
    NEWEST("Neueste zuerst"),
    NAME("Name A–Z"),
    MOST_USED("Meist geöffnet"),
    RECENT_OPENED("Zuletzt geöffnet"),
}

fun normalizeUrl(raw: String): String {
    val t = raw.trim()
    if (t.isEmpty()) return t
    return if (t.contains("://")) t else "https://$t"
}

fun hostOf(url: String): String = Uri.parse(url).host?.removePrefix("www.") ?: url

class LinksViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).linkDao()

    val allLinks: StateFlow<List<LinkEntity>> =
        dao.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val query = MutableStateFlow("")
    val sort = MutableStateFlow(LinkSort.NEWEST)
    val selectedCategory = MutableStateFlow<String?>(null)

    val categories: StateFlow<List<String>> = allLinks
        .map { list -> list.map { it.category.trim() }.filter { it.isNotEmpty() }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val visible: StateFlow<List<LinkEntity>> =
        combine(allLinks, query, sort, selectedCategory) { list, q, s, cat ->
            val filtered = list.filter { l ->
                (cat == null || l.category.equals(cat, ignoreCase = true)) &&
                    (q.isBlank() ||
                        l.title.contains(q, true) || l.url.contains(q, true) ||
                        l.description.contains(q, true) || l.category.contains(q, true))
            }
            when (s) {
                LinkSort.NEWEST -> filtered.sortedByDescending { it.createdAt }
                LinkSort.NAME -> filtered.sortedBy { it.title.lowercase() }
                LinkSort.MOST_USED -> filtered.sortedByDescending { it.openCount }
                LinkSort.RECENT_OPENED -> filtered.sortedByDescending { it.lastOpenedAt }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Speichert einen neuen oder geänderten Link. onDone(false) = Duplikat. */
    fun save(input: LinkEntity, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val url = normalizeUrl(input.url)
            val duplicate = dao.findByUrl(url)
            if (duplicate != null && duplicate.id != input.id) {
                onDone(false)
                return@launch
            }
            val link = input.copy(
                url = url,
                title = input.title.trim().ifBlank { hostOf(url) },
                description = input.description.trim(),
                category = input.category.trim(),
            )
            if (link.id == 0L) dao.insert(link) else dao.update(link)
            onDone(true)
        }
    }

    fun toggleFavorite(link: LinkEntity) {
        viewModelScope.launch { dao.update(link.copy(favorite = !link.favorite)) }
    }

    fun markOpened(link: LinkEntity) {
        viewModelScope.launch {
            dao.update(link.copy(lastOpenedAt = System.currentTimeMillis(), openCount = link.openCount + 1))
        }
    }

    fun delete(link: LinkEntity) {
        viewModelScope.launch { dao.delete(link) }
    }
}
