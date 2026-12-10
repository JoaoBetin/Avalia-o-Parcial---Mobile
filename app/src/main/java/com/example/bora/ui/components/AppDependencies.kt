package com.example.bora.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.bora.BoraApplication
import com.example.bora.data.ChecklistRepository

@Composable
fun appRepository(): ChecklistRepository =
    (LocalContext.current.applicationContext as BoraApplication).repository
