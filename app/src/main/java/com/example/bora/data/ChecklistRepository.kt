package com.example.bora.data

import com.example.bora.model.Checklist
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.File
import java.io.IOException

class ChecklistDataException(cause: Throwable) : Exception(cause)

class ChecklistRepository(
    private val readBuiltInJson: () -> String,
    private val customFile: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val mutex = Mutex()
    private var loaded = false

    private val _checklists = MutableStateFlow<Map<String, Checklist>>(emptyMap())
    val checklists: StateFlow<Map<String, Checklist>> = _checklists.asStateFlow()

    suspend fun load(forceReload: Boolean = false) = mutex.withLock {
        if (loaded && !forceReload) return@withLock
        val all = io {
            val builtIn = ChecklistJson.decode(readBuiltInJson()).map { it.copy(isCustom = false) }
            val custom = readCustom().map { it.copy(isCustom = true) }
            builtIn + custom
        }
        _checklists.value = all.associateByTo(LinkedHashMap()) { it.id }
        loaded = true
    }

    fun findById(id: String?): Checklist? = id?.let { _checklists.value[it] }

    suspend fun add(checklist: Checklist) = mutex.withLock {
        val saved = checklist.copy(isCustom = true)
        val custom = _checklists.value.values.filter { it.isCustom } + saved
        io { writeCustom(custom) }
        _checklists.value = LinkedHashMap(_checklists.value).apply { put(saved.id, saved) }
    }

    suspend fun delete(id: String) = mutex.withLock {
        val custom = _checklists.value.values.filter { it.isCustom && it.id != id }
        io { writeCustom(custom) }
        _checklists.value = LinkedHashMap(_checklists.value).apply { remove(id) }
    }

    private fun readCustom(): List<Checklist> =
        if (customFile.exists()) ChecklistJson.decode(customFile.readText()) else emptyList()

    private fun writeCustom(checklists: List<Checklist>) {
        val temp = File(customFile.parentFile, "${customFile.name}.tmp")
        temp.writeText(ChecklistJson.encode(checklists))
        if (!temp.renameTo(customFile)) {
            customFile.delete()
            if (!temp.renameTo(customFile)) throw IOException("Falha ao gravar as listas")
        }
    }

    private suspend fun <T> io(block: () -> T): T = withContext(ioDispatcher) {
        try {
            block()
        } catch (e: IOException) {
            throw ChecklistDataException(e)
        } catch (e: SerializationException) {
            throw ChecklistDataException(e)
        }
    }
}
