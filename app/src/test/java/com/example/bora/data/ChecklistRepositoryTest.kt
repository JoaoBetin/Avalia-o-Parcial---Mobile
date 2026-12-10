package com.example.bora.data

import com.example.bora.model.Checklist
import com.example.bora.model.ChecklistItem
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ChecklistRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val builtInJson = """
        [{"id":"trabalho","title":"Dia de trabalho","items":[
          {"id":"chaves","title":"Chaves"},
          {"id":"carregador","title":"Carregador","note":"Na mochila"}
        ]}]
    """.trimIndent()

    private fun repository(
        scheduler: TestCoroutineScheduler,
        json: String = builtInJson,
        file: File = File(folder.root, "custom.json"),
    ) = ChecklistRepository({ json }, file, StandardTestDispatcher(scheduler))

    @Test
    fun loadDecodesBuiltInListsWithOptionalFields() = runTest {
        val repo = repository(scheduler = testScheduler)
        repo.load()

        val checklist = repo.findById("trabalho")!!
        assertNull(checklist.description)
        assertNull(checklist.items[0].note)
        assertEquals("Na mochila", checklist.items[1].note)
        assertFalse(checklist.isCustom)
    }

    @Test
    fun findByIdReturnsNullForMissingOrNullId() = runTest {
        val repo = repository(scheduler = testScheduler)
        repo.load()

        assertNull(repo.findById(null))
        assertNull(repo.findById("inexistente"))
    }

    @Test
    fun addPersistsCustomListAndSurvivesReload() = runTest {
        val file = File(folder.root, "custom.json")
        val repo = repository(file = file, scheduler = testScheduler)
        repo.load()
        repo.add(Checklist("praia", "Praia", null, listOf(ChecklistItem("protetor", "Protetor"))))

        val reloaded = repository(file = file, scheduler = testScheduler)
        reloaded.load()
        val custom = reloaded.findById("praia")!!
        assertTrue(custom.isCustom)
        assertEquals(listOf("trabalho", "praia"), reloaded.checklists.value.keys.toList())
        assertFalse("isCustom é @Transient e não vai para o JSON", file.readText().contains("isCustom"))
    }

    @Test
    fun deleteRemovesCustomList() = runTest {
        val repo = repository(scheduler = testScheduler)
        repo.load()
        repo.add(Checklist("praia", "Praia", null, listOf(ChecklistItem("protetor", "Protetor"))))
        repo.delete("praia")

        assertNull(repo.findById("praia"))
    }

    @Test
    fun invalidJsonIsReportedAsDataException() = runTest {
        val repo = repository(json = "{ isso não é json", scheduler = testScheduler)
        try {
            repo.load()
            fail("Era esperado ChecklistDataException")
        } catch (e: ChecklistDataException) {
            assertTrue(repo.checklists.value.isEmpty())
        }
    }
}
