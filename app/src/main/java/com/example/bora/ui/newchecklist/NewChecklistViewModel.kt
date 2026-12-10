package com.example.bora.ui.newchecklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bora.data.ChecklistDataException
import com.example.bora.data.ChecklistRepository
import com.example.bora.model.Checklist
import com.example.bora.model.ChecklistItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface SaveStatus {
    data object Idle : SaveStatus
    data object Saving : SaveStatus
    data object Error : SaveStatus
    data class Saved(val checklistId: String) : SaveStatus
}

data class NewChecklistUiState(
    val title: String = "",
    val description: String = "",
    val itemTitle: String = "",
    val itemNote: String = "",
    val items: List<ChecklistItem> = emptyList(),
    val showTitleError: Boolean = false,
    val showItemTitleError: Boolean = false,
    val showItemsError: Boolean = false,
    val saveStatus: SaveStatus = SaveStatus.Idle,
)

class NewChecklistViewModel(private val repository: ChecklistRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(NewChecklistUiState())
    val uiState: StateFlow<NewChecklistUiState> = _uiState.asStateFlow()

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, showTitleError = false) }

    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }

    fun onItemTitleChange(value: String) = _uiState.update { it.copy(itemTitle = value, showItemTitleError = false) }

    fun onItemNoteChange(value: String) = _uiState.update { it.copy(itemNote = value) }

    fun addItem() = _uiState.update { state ->
        val title = state.itemTitle.trim()
        if (title.isEmpty()) return@update state.copy(showItemTitleError = true)
        val item = ChecklistItem(
            id = UUID.randomUUID().toString(),
            title = title,
            note = state.itemNote.trim().ifEmpty { null },
        )
        state.copy(items = state.items + item, itemTitle = "", itemNote = "", showItemsError = false)
    }

    fun removeItem(itemId: String) = _uiState.update { state ->
        state.copy(items = state.items.filterNot { it.id == itemId })
    }

    fun dismissError() = _uiState.update { it.copy(saveStatus = SaveStatus.Idle) }

    fun save() {
        val state = _uiState.value
        if (state.saveStatus == SaveStatus.Saving) return
        val title = state.title.trim()
        if (title.isEmpty() || state.items.isEmpty()) {
            _uiState.update { it.copy(showTitleError = title.isEmpty(), showItemsError = it.items.isEmpty()) }
            return
        }
        val checklist = Checklist(
            id = UUID.randomUUID().toString(),
            title = title,
            description = state.description.trim().ifEmpty { null },
            items = state.items,
        )
        _uiState.update { it.copy(saveStatus = SaveStatus.Saving) }
        viewModelScope.launch {
            val status = try {
                repository.load()
                repository.add(checklist)
                SaveStatus.Saved(checklist.id)
            } catch (e: ChecklistDataException) {
                SaveStatus.Error
            }
            _uiState.update { it.copy(saveStatus = status) }
        }
    }
}
