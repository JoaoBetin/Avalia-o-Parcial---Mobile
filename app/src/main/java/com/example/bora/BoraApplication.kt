package com.example.bora

import android.app.Application
import com.example.bora.data.ChecklistRepository
import java.io.File

class BoraApplication : Application() {
    val repository: ChecklistRepository by lazy {
        ChecklistRepository(
            readBuiltInJson = { assets.open("checklists.json").bufferedReader().use { it.readText() } },
            customFile = File(filesDir, "custom_checklists.json"),
        )
    }
}
