package com.example.bora.data

import com.example.bora.model.Checklist
import kotlinx.serialization.json.Json

object ChecklistJson {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    fun decode(text: String): List<Checklist> = json.decodeFromString(text)

    fun encode(checklists: List<Checklist>): String = json.encodeToString(checklists)
}
