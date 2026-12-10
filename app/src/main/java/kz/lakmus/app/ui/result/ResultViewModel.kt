package kz.lakmus.app.ui.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.lakmus.app.LakmusApp

class ResultViewModel(private val app: LakmusApp, private val id: Long) : ViewModel() {
    private val repo = app.repository
    val check = repo.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun toggleFavorite() = viewModelScope.launch {
        check.value?.let { repo.setFavorite(id, !it.favorite) }
    }

    fun setFeedback(v: Int) = viewModelScope.launch {
        val cur = check.value?.feedback ?: 0
        repo.setFeedback(id, if (cur == v) 0 else v)
    }

    fun setNote(note: String) = viewModelScope.launch { repo.setNote(id, note) }

    // Удаление в области приложения: экран закрывается сразу, а операция должна завершиться
    fun delete() = app.appScope.launch { repo.delete(listOf(id)) }
}
