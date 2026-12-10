package kz.lakmus.app.ui.check

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.lakmus.app.LakmusApp
import kz.lakmus.app.data.SenderType
import kz.lakmus.app.data.UserFacingException

data class CheckUiState(
    val text: String = "",
    val imageUri: Uri? = null,
    val sender: SenderType = SenderType.UNKNOWN,
    val senderInfo: String = "",
    val loading: Boolean = false,
    val error: String? = null,
)

class CheckViewModel(private val app: LakmusApp) : ViewModel() {
    private val repo = app.repository

    private val _state = MutableStateFlow(CheckUiState())
    val state = _state.asStateFlow()

    val settings = app.settings.state
    val recent = repo.all.map { it.take(3) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _openResult = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val openResult = _openResult.asSharedFlow()

    init {
        // Сообщение пришло через «Поделиться» — сразу подставляем и проверяем
        viewModelScope.launch {
            app.incomingShare.collect { shared ->
                if (shared != null) {
                    app.incomingShare.value = null
                    _state.update { it.copy(text = shared.text, imageUri = shared.imageUri, error = null) }
                    analyze()
                }
            }
        }
    }

    fun setText(t: String) = _state.update { it.copy(text = t.take(4000), error = null) }
    fun setImage(u: Uri?) = _state.update { it.copy(imageUri = u, error = null) }
    fun setSender(s: SenderType) = _state.update { it.copy(sender = if (it.sender == s) SenderType.UNKNOWN else s) }
    fun setSenderInfo(s: String) = _state.update { it.copy(senderInfo = s.take(60)) }
    fun dismissError() = _state.update { it.copy(error = null) }
    fun clear() = _state.update { CheckUiState() }

    fun analyze() {
        val s = _state.value
        if (s.loading) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val id = repo.analyzeAndSave(s.text, s.imageUri, s.sender, s.senderInfo)
                _state.value = CheckUiState()
                _openResult.emit(id)
            } catch (e: UserFacingException) {
                _state.update { it.copy(loading = false, error = e.message) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = "Что-то пошло не так: ${e.message ?: e.javaClass.simpleName}") }
            }
        }
    }
}
