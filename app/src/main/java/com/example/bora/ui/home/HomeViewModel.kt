package com.example.bora.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bora.data.ChecklistDataException
import com.example.bora.data.ChecklistRepository
import com.example.bora.model.Checklist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Error : HomeUiState
    data object Empty : HomeUiState
    data class Success(val readyLists: List<Checklist>, val myLists: List<Checklist>) : HomeUiState
}

private enum class LoadStatus { Loading, Error, Loaded }

class HomeViewModel(private val repository: ChecklistRepository) : ViewModel() {
    private val status = MutableStateFlow(LoadStatus.Loading)

    val uiState: StateFlow<HomeUiState> = combine(status, repository.checklists) { status, lists ->
        when (status) {
            LoadStatus.Loading -> HomeUiState.Loading
            LoadStatus.Error -> HomeUiState.Error
            LoadStatus.Loaded -> {
                val all = lists.values.toList()
                if (all.isEmpty()) {
                    HomeUiState.Empty
                } else {
                    HomeUiState.Success(
                        readyLists = all.filterNot { it.isCustom },
                        myLists = all.filter { it.isCustom },
                    )
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    init {
        load()
    }

    fun retry() = load(forceReload = true)

    private fun load(forceReload: Boolean = false) {
        viewModelScope.launch {
            status.value = LoadStatus.Loading
            status.value = try {
                repository.load(forceReload)
                LoadStatus.Loaded
            } catch (e: ChecklistDataException) {
                LoadStatus.Error
            }
        }
    }
}
