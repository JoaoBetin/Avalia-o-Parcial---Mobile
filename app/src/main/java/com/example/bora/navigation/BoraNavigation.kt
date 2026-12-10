package com.example.bora.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.bora.ui.detail.ChecklistDetailRoute
import com.example.bora.ui.home.HomeRoute
import com.example.bora.ui.newchecklist.NewChecklistRoute
import kotlinx.serialization.Serializable

@Serializable
data object HomeKey : NavKey

@Serializable
data class ChecklistDetailKey(val checklistId: String) : NavKey

@Serializable
data object NewChecklistKey : NavKey

@Composable
fun BoraNavigation() {
    val backStack = rememberNavBackStack(HomeKey)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<HomeKey> {
                HomeRoute(
                    onOpenChecklist = { id -> backStack.add(ChecklistDetailKey(id)) },
                    onNewChecklist = { backStack.add(NewChecklistKey) },
                )
            }
            entry<ChecklistDetailKey> { key ->
                ChecklistDetailRoute(
                    checklistId = key.checklistId,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<NewChecklistKey> {
                NewChecklistRoute(
                    onBack = { backStack.removeLastOrNull() },
                    onSaved = { id ->
                        backStack.removeLastOrNull()
                        backStack.add(ChecklistDetailKey(id))
                    },
                )
            }
        },
    )
}
