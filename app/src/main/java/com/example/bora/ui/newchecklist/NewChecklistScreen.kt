package com.example.bora.ui.newchecklist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.bora.R
import com.example.bora.model.ChecklistItem
import com.example.bora.ui.components.appRepository
import com.example.bora.ui.theme.BoraTheme

@Composable
fun NewChecklistRoute(onBack: () -> Unit, onSaved: (String) -> Unit) {
    val repository = appRepository()
    val viewModel: NewChecklistViewModel = viewModel(
        factory = viewModelFactory { initializer { NewChecklistViewModel(repository) } },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val saveStatus = state.saveStatus
    LaunchedEffect(saveStatus) {
        if (saveStatus is SaveStatus.Saved) onSaved(saveStatus.checklistId)
    }

    NewChecklistScreen(
        state = state,
        actions = NewChecklistActions(
            onBack = onBack,
            onTitleChange = viewModel::onTitleChange,
            onDescriptionChange = viewModel::onDescriptionChange,
            onItemTitleChange = viewModel::onItemTitleChange,
            onItemNoteChange = viewModel::onItemNoteChange,
            onAddItem = viewModel::addItem,
            onRemoveItem = viewModel::removeItem,
            onSave = viewModel::save,
            onErrorShown = viewModel::dismissError,
        ),
    )
}

data class NewChecklistActions(
    val onBack: () -> Unit = {},
    val onTitleChange: (String) -> Unit = {},
    val onDescriptionChange: (String) -> Unit = {},
    val onItemTitleChange: (String) -> Unit = {},
    val onItemNoteChange: (String) -> Unit = {},
    val onAddItem: () -> Unit = {},
    val onRemoveItem: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onErrorShown: () -> Unit = {},
)

@Composable
fun NewChecklistScreen(state: NewChecklistUiState, actions: NewChecklistActions) {
    val snackbarHostState = remember { SnackbarHostState() }
    val saveError = stringResource(R.string.error_save)
    LaunchedEffect(state.saveStatus) {
        if (state.saveStatus == SaveStatus.Error) {
            snackbarHostState.showSnackbar(saveError)
            actions.onErrorShown()
        }
    }
    val isSaving = state.saveStatus == SaveStatus.Saving

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TextButton(onClick = actions.onBack, contentPadding = PaddingValues(0.dp)) {
                    Text(stringResource(R.string.back))
                }
                Text(
                    stringResource(R.string.new_checklist_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            item {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = actions.onTitleChange,
                    label = { Text(stringResource(R.string.field_title)) },
                    isError = state.showTitleError,
                    supportingText = errorText(state.showTitleError, R.string.error_title_required),
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                OutlinedTextField(
                    value = state.description,
                    onValueChange = actions.onDescriptionChange,
                    label = { Text(stringResource(R.string.field_description)) },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item { NewItemForm(state, actions, enabled = !isSaving) }
            item {
                Text(
                    stringResource(R.string.items_heading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                val emptyText = if (state.showItemsError) R.string.error_items_required else R.string.items_empty
                if (state.items.isEmpty()) {
                    Text(
                        stringResource(emptyText),
                        color = if (state.showItemsError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
            items(state.items, key = { it.id }) { item ->
                DraftItemRow(item, enabled = !isSaving) { actions.onRemoveItem(item.id) }
            }
            item {
                Button(onClick = actions.onSave, enabled = !isSaving, modifier = Modifier.fillMaxWidth()) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp).padding(end = 4.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(stringResource(R.string.saving))
                    } else {
                        Text(stringResource(R.string.save_checklist))
                    }
                }
            }
        }
    }
}

@Composable
private fun NewItemForm(state: NewChecklistUiState, actions: NewChecklistActions, enabled: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = state.itemTitle,
                onValueChange = actions.onItemTitleChange,
                label = { Text(stringResource(R.string.field_item_title)) },
                isError = state.showItemTitleError,
                supportingText = errorText(state.showItemTitleError, R.string.error_item_title_required),
                singleLine = true,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.itemNote,
                onValueChange = actions.onItemNoteChange,
                label = { Text(stringResource(R.string.field_item_note)) },
                singleLine = true,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = actions.onAddItem, enabled = enabled) {
                Text(stringResource(R.string.add_item))
            }
        }
    }
}

@Composable
private fun DraftItemRow(item: ChecklistItem, enabled: Boolean, onRemove: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.bodyLarge)
                item.note?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            TextButton(onClick = onRemove, enabled = enabled) {
                Text(stringResource(R.string.remove_item))
            }
        }
    }
}

private fun errorText(show: Boolean, messageRes: Int): (@Composable () -> Unit)? =
    if (show) ({ Text(stringResource(messageRes)) }) else null

@Preview(showBackground = true)
@Composable
private fun NewChecklistPreview() {
    BoraTheme {
        NewChecklistScreen(
            NewChecklistUiState(title = "Praia", items = listOf(ChecklistItem("1", "Protetor solar", "FPS 50"))),
            NewChecklistActions(),
        )
    }
}
