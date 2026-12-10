package kz.lakmus.app.ui.history

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.lakmus.app.LakmusApp
import kz.lakmus.app.data.CheckEntity
import kz.lakmus.app.data.Scheme
import kz.lakmus.app.data.Verdict
import kz.lakmus.app.export.Exporter

enum class HistorySort { NEW, RISK }

data class HistoryFilters(
    val query: String = "",
    val verdicts: Set<Verdict> = emptySet(),
    val scheme: Scheme? = null,
    val favorites: Boolean = false,
    val sort: HistorySort = HistorySort.NEW,
    val selected: Set<Long> = emptySet(),
    val hidden: Set<Long> = emptySet(),
)

data class HistoryUi(
    val items: List<CheckEntity> = emptyList(),
    val query: String = "",
    val verdicts: Set<Verdict> = emptySet(),
    val scheme: Scheme? = null,
    val favorites: Boolean = false,
    val sort: HistorySort = HistorySort.NEW,
    val selected: Set<Long> = emptySet(),
)

class HistoryViewModel(private val app: LakmusApp) : ViewModel() {
    private val repo = app.repository
    private val filters = MutableStateFlow(HistoryFilters())

    val total = repo.all.map { it.size }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), -1)

    val ui = combine(repo.all, filters) { all, f ->
        val q = f.query.trim()
        val items = all.asSequence()
            .filter { it.id !in f.hidden }
            .filter { q.isEmpty() || it.text.contains(q, true) || it.note.contains(q, true) || it.senderInfo.contains(q, true) }
            .filter { f.verdicts.isEmpty() || it.verdictEnum in f.verdicts }
            .filter { f.scheme == null || it.schemeEnum == f.scheme }
            .filter { !f.favorites || it.favorite }
            .let { s -> if (f.sort == HistorySort.RISK) s.sortedByDescending { it.risk } else s.sortedByDescending { it.createdAt } }
            .toList()
        HistoryUi(items, f.query, f.verdicts, f.scheme, f.favorites, f.sort, f.selected)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryUi())

    fun setQuery(q: String) = filters.update { it.copy(query = q) }
    fun toggleVerdict(v: Verdict) = filters.update { it.copy(verdicts = if (v in it.verdicts) it.verdicts - v else it.verdicts + v) }
    fun setScheme(s: Scheme?) = filters.update { it.copy(scheme = s) }
    fun toggleFavorites() = filters.update { it.copy(favorites = !it.favorites) }
    fun toggleSort() = filters.update { it.copy(sort = if (it.sort == HistorySort.NEW) HistorySort.RISK else HistorySort.NEW) }
    fun resetFilters() = filters.update { HistoryFilters(hidden = it.hidden) }

    fun toggleSelect(id: Long) = filters.update { it.copy(selected = if (id in it.selected) it.selected - id else it.selected + id) }
    fun clearSelection() = filters.update { it.copy(selected = emptySet()) }

    fun deleteSelected() {
        val ids = filters.value.selected.toList()
        filters.update { it.copy(selected = emptySet()) }
        app.appScope.launch { repo.delete(ids) }
    }

    /** Смахнули — скрываем, пока висит снекбар «Вернуть». */
    fun hide(id: Long) = filters.update { it.copy(hidden = it.hidden + id) }
    fun unhide(id: Long) = filters.update { it.copy(hidden = it.hidden - id) }
    fun deleteNow(id: Long) {
        app.appScope.launch {
            repo.delete(listOf(id))
            filters.update { it.copy(hidden = it.hidden - id) }
        }
    }

    fun clearAll() = app.appScope.launch { repo.clear() }

    suspend fun exportCsv(context: Context) = Exporter.csv(context, ui.value.items.ifEmpty { repo.getAll() })
}
