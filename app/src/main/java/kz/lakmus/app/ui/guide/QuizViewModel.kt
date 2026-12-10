package kz.lakmus.app.ui.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.lakmus.app.LakmusApp
import kz.lakmus.app.content.QuizItem

data class QuizState(
    val item: QuizItem? = null,
    val loading: Boolean = true,
    val answer: Boolean? = null,
    val level: Int = 1,
    val correct: Int = 0,
    val answered: Int = 0,
    val streak: Int = 0,
    val levelMessage: String? = null,
    val aiMode: Boolean = false,
)

/**
 * Адаптивный мини-тест: 2 верных ответа подряд — уровень выше,
 * ошибка — уровень ниже. Задания генерирует ИИ (или берутся из встроенного банка).
 */
class QuizViewModel(app: LakmusApp) : ViewModel() {
    private val repo = app.repository
    private val seen = mutableSetOf<String>()
    private var rightInRow = 0

    private val _state = MutableStateFlow(QuizState(aiMode = app.settings.current.aiAvailable))
    val state = _state.asStateFlow()

    init { load() }

    private fun load() {
        _state.update { it.copy(loading = true, answer = null) }
        viewModelScope.launch {
            val item = repo.nextQuiz(_state.value.level, seen)
            seen += item.text
            _state.update { it.copy(item = item, loading = false) }
        }
    }

    fun answer(isScam: Boolean) {
        val s = _state.value
        val item = s.item ?: return
        if (s.answer != null) return
        val right = isScam == item.isScam
        var level = s.level
        var msg: String? = null
        if (right) {
            rightInRow++
            if (rightInRow >= 2 && level < 3) {
                level++; rightInRow = 0; msg = "Отлично! Уровень повышен ⬆"
            }
        } else {
            rightInRow = 0
            if (level > 1) { level--; msg = "Уровень понижен — потренируемся на более простых" }
        }
        _state.update {
            it.copy(
                answer = isScam,
                level = level,
                correct = it.correct + if (right) 1 else 0,
                answered = it.answered + 1,
                streak = if (right) it.streak + 1 else 0,
                levelMessage = msg,
            )
        }
    }

    fun next() {
        _state.update { it.copy(levelMessage = null) }
        load()
    }
}
