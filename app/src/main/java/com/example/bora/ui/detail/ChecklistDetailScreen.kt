package com.example.bora.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.bora.R
import com.example.bora.model.Checklist
import com.example.bora.model.ChecklistItem
import com.example.bora.ui.components.LoadingView
import com.example.bora.ui.components.MessageView
import com.example.bora.ui.components.appRepository
import com.example.bora.ui.theme.BoraTheme

@Composable
fun ChecklistDetailRoute(checklistId: String, onBack: () -> Unit) {
    val repository = appRepository()
    val viewModel: ChecklistDetailViewModel = viewModel(
        factory = viewModelFactory { initializer { ChecklistDetailViewModel(checklistId, repository) } },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state) {
        if (state is ChecklistDetailUiState.Deleted) onBack()
    }

    ChecklistDetailScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onToggle = viewModel::toggle,
        onUncheckAll = viewModel::uncheckAll,
        onDelete = viewModel::delete,
        onDeleteErrorShown = viewModel::dismissDeleteError,
    )
}

@Composable
fun ChecklistDetailScreen(
    state: ChecklistDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggle: (String) -> Unit,
    onUncheckAll: () -> Unit,
    onDelete: () -> Unit,
    onDeleteErrorShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val deleteError = stringResource(R.string.error_delete)
    val deleteFailed = (state as? ChecklistDetailUiState.Content)?.deleteFailed == true
    LaunchedEffect(deleteFailed) {
        if (deleteFailed) {
            snackbarHostState.showSnackbar(deleteError)
            onDeleteErrorShown()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        val modifier = Modifier.padding(padding)
        when (state) {
            ChecklistDetailUiState.Loading, ChecklistDetailUiState.Deleted ->
                LoadingView(stringResource(R.string.loading_lists), modifier)
            ChecklistDetailUiState.Error -> MessageView(
                title = stringResource(R.string.error_load),
                modifier = modifier,
                actionLabel = stringResource(R.string.try_again),
                onAction = onRetry,
                secondaryActionLabel = stringResource(R.string.back),
                onSecondaryAction = onBack,
            )
            ChecklistDetailUiState.NotFound -> MessageView(
                title = stringResource(R.string.not_found),
                modifier = modifier,
                description = stringResource(R.string.not_found_description),
                actionLabel = stringResource(R.string.back),
                onAction = onBack,
            )
            is ChecklistDetailUiState.Content -> ChecklistContent(
                state, onBack, onToggle, onUncheckAll, onDelete, modifier,
            )
        }
    }
}

@Composable
private fun ChecklistContent(
    state: ChecklistDetailUiState.Content,
    onBack: () -> Unit,
    onToggle: (String) -> Unit,
    onUncheckAll: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                    Text(stringResource(R.string.back))
                }
                Text(
                    state.checklist.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                state.checklist.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { ProgressPanel(state, onUncheckAll) }
        items(state.checklist.items, key = { it.id }) { item ->
            ChecklistItemRow(item, checked = item.id in state.checkedIds) { onToggle(item.id) }
        }
        item {
            Text(
                stringResource(R.string.session_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.checklist.isCustom) {
            item {
                TextButton(onClick = onDelete, enabled = !state.isDeleting) {
                    Text(
                        stringResource(if (state.isDeleting) R.string.deleting else R.string.delete_checklist),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressPanel(state: ChecklistDetailUiState.Content, onUncheckAll: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.progress_count, state.checkedCount, state.totalCount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(stringResource(if (state.isComplete) R.string.all_ready else R.string.keep_checking))
            OutlinedButton(onClick = onUncheckAll, enabled = state.checkedIds.isNotEmpty()) {
                Text(stringResource(R.string.reset))
            }
        }
    }
}

@Composable
private fun ChecklistItemRow(item: ChecklistItem, checked: Boolean, onToggle: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
                .padding(horizontal = 8.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(8.dp))
            Column {
                Text(item.title, style = MaterialTheme.typography.bodyLarge)
                item.note?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ChecklistDetailPreview() {
    val checklist = Checklist(
        id = "academia",
        title = "Hora do treino",
        description = "Prepare a bolsa antes de sair.",
        items = listOf(
            ChecklistItem("garrafa", "Garrafa de água"),
            ChecklistItem("cadeado", "Cadeado", "Se o armário precisar."),
        ),
    )
    BoraTheme {
        ChecklistDetailScreen(
            ChecklistDetailUiState.Content(checklist, setOf("garrafa")), {}, {}, {}, {}, {}, {},
        )
    }
}
