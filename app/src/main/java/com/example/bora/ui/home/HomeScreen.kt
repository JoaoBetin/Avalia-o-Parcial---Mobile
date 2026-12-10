package com.example.bora.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.bora.model.Checklist
import com.example.bora.model.ChecklistItem
import com.example.bora.ui.components.LoadingView
import com.example.bora.ui.components.MessageView
import com.example.bora.ui.components.appRepository
import com.example.bora.ui.theme.BoraTheme

@Composable
fun HomeRoute(onOpenChecklist: (String) -> Unit, onNewChecklist: () -> Unit) {
    val repository = appRepository()
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory { initializer { HomeViewModel(repository) } },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onOpenChecklist = onOpenChecklist,
        onNewChecklist = onNewChecklist,
        onRetry = viewModel::retry,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenChecklist: (String) -> Unit,
    onNewChecklist: () -> Unit,
    onRetry: () -> Unit,
) {
    Scaffold(
        floatingActionButton = {
            if (state is HomeUiState.Success) {
                ExtendedFloatingActionButton(onClick = onNewChecklist) {
                    Text(stringResource(R.string.new_checklist))
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (state) {
            HomeUiState.Loading -> LoadingView(stringResource(R.string.loading_lists), modifier)
            HomeUiState.Error -> MessageView(
                title = stringResource(R.string.error_load),
                modifier = modifier,
                actionLabel = stringResource(R.string.try_again),
                onAction = onRetry,
            )
            HomeUiState.Empty -> MessageView(
                title = stringResource(R.string.home_empty_title),
                modifier = modifier,
                description = stringResource(R.string.home_empty_description),
                actionLabel = stringResource(R.string.new_checklist),
                onAction = onNewChecklist,
            )
            is HomeUiState.Success -> ChecklistOverview(state, onOpenChecklist, modifier)
        }
    }
}

@Composable
private fun ChecklistOverview(
    state: HomeUiState.Success,
    onOpenChecklist: (String) -> Unit,
    modifier: Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { HomeHeader() }
        checklistSection(R.string.ready_lists_heading, state.readyLists, onOpenChecklist)
        checklistSection(R.string.my_lists_heading, state.myLists, onOpenChecklist)
        if (state.myLists.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.my_lists_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun LazyListScope.checklistSection(
    headingRes: Int,
    lists: List<Checklist>,
    onOpenChecklist: (String) -> Unit,
) {
    item {
        Text(
            stringResource(headingRes),
            modifier = Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
    itemsIndexed(lists, key = { _, checklist -> checklist.id }) { index, checklist ->
        ChecklistCard(index + 1, checklist) { onOpenChecklist(checklist.id) }
    }
}

@Composable
private fun HomeHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.eyebrow),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(R.string.home_title),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(R.string.home_description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChecklistCard(number: Int, checklist: Checklist, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                stringResource(R.string.list_number, number),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(checklist.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                checklist.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.item_count, checklist.items.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    val sample = Checklist(
        id = "trabalho",
        title = "Dia de trabalho",
        description = "Saia com o essencial.",
        items = listOf(ChecklistItem("chaves", "Chaves")),
    )
    BoraTheme {
        HomeScreen(HomeUiState.Success(listOf(sample), emptyList()), {}, {}, {})
    }
}
