package com.example.bora.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bora.data.ChecklistDataException
import com.example.bora.data.ChecklistRepository
import com.example.bora.model.Checklist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ChecklistDetailUiState {
    data object Loading : ChecklistDetailUiState
    data object Error : ChecklistDetailUiState
    data object NotFound : ChecklistDetailUiState
    data object Deleted : ChecklistDetailUiState

    data class Content(
        val checklist: Checklist,
        val checkedIds: Set<String> = emptySet(),
        val isDeleting: Boolean = false,
        val deleteFailed: Boolean = false,
    ) : ChecklistDetailUiState {
        val checkedCount: Int get() = checkedIds.size
        val totalCount: Int get() = checklist.items.size
        val isComplete: Boolean get() = totalCount > 0 && checkedCount == totalCount
    }
}

class ChecklistDetailViewModel(
    private val checklistId: String,
    private val repository: ChecklistRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<ChecklistDetailUiState>(ChecklistDetailUiState.Loading)
    val uiState: StateFlow<ChecklistDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() = load(forceReload = true)

    fun toggle(itemId: String) = updateContent { content ->
        val checked = if (itemId in content.checkedIds) content.checkedIds - itemId else content.checkedIds + itemId
        content.copy(checkedIds = checked)
    }

    fun uncheckAll() = updateContent { it.copy(checkedIds = emptySet()) }

    fun dismissDeleteError() = updateContent { it.copy(deleteFailed = false) }

    fun delete() {
        val content = _uiState.value as? ChecklistDetailUiState.Content ?: return
        if (!content.checklist.isCustom || content.isDeleting) return
        updateContent { it.copy(isDeleting = true, deleteFailed = false) }
        viewModelScope.launch {
            try {
                repository.delete(checklistId)
                _uiState.value = ChecklistDetailUiState.Deleted
            } catch (e: ChecklistDataException) {
                updateContent { it.copy(isDeleting = false, deleteFailed = true) }
            }
        }
    }

    private fun load(forceReload: Boolean = false) {
        viewModelScope.launch {
            _uiState.value = ChecklistDetailUiState.Loading
            _uiState.value = try {
                repository.load(forceReload)
                repository.findById(checklistId)
                    ?.let { ChecklistDetailUiState.Content(it) }
                    ?: ChecklistDetailUiState.NotFound
            } catch (e: ChecklistDataException) {
                ChecklistDetailUiState.Error
            }
        }
    }

    private fun updateContent(transform: (ChecklistDetailUiState.Content) -> ChecklistDetailUiState.Content) {
        _uiState.update { state ->
            if (state is ChecklistDetailUiState.Content) transform(state) else state
        }
    }
}
