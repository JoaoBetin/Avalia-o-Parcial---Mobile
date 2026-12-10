package com.example.bora.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class ChecklistItem(
    val id: String,
    val title: String,
    val note: String? = null,
)

@Serializable
data class Checklist(
    val id: String,
    val title: String,
    val description: String? = null,
    val items: List<ChecklistItem>,
    @Transient val isCustom: Boolean = false,
)
