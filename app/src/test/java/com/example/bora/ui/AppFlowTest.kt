package com.example.bora.ui

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.bora.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun waitForText(text: String) {
        compose.waitUntil(5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun opensChecklistAndChecksItems() {
        waitForText("Dia de trabalho")
        compose.onNodeWithText("Dia de trabalho").performClick()

        waitForText("Conferidos: 0 de 6")
        compose.onNodeWithText("Chaves").assertIsOff().performClick()
        compose.onNodeWithText("Chaves").assertIsOn()
        compose.onNodeWithText("Conferidos: 1 de 6").assertExists()

        compose.onNodeWithText("Desmarcar todos").performClick()
        compose.onNodeWithText("Conferidos: 0 de 6").assertExists()

        compose.onNodeWithText("← Voltar").performClick()
        waitForText("Tudo pronto\npara sair?")
    }

    @Test
    fun createsCustomChecklistAndDeletesIt() {
        waitForText("Nova lista")
        compose.onNodeWithText("Nova lista").performClick()

        waitForText("Monte sua lista")
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Salvar lista"))
        compose.onNodeWithText("Salvar lista").performClick()
        compose.onNodeWithText("Adicione pelo menos um item.").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Nome da lista"))
        compose.onNodeWithText("Informe um nome para a lista.").assertExists()

        compose.onNode(hasSetTextAction() and hasText("Nome da lista")).performTextInput("Praia")
        compose.onNode(hasSetTextAction() and hasText("Item")).performTextInput("Protetor solar")
        compose.onNode(hasSetTextAction() and hasText("Observação do item (opcional)")).performTextInput("FPS 50")
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Adicionar item"))
        compose.onNodeWithText("Adicionar item").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Remover"))
        compose.onNodeWithText("Remover").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Salvar lista"))
        compose.onNodeWithText("Salvar lista").performClick()

        waitForText("Conferidos: 0 de 1")
        compose.onNodeWithText("FPS 50").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Excluir lista"))
        compose.onNodeWithText("Excluir lista").performClick()

        waitForText("Listas prontas")
        val emptyMessage = "Você ainda não criou nenhuma lista. Toque em “Nova lista” para montar a sua."
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(emptyMessage))
        compose.onNodeWithText(emptyMessage).assertExists()
    }
}
