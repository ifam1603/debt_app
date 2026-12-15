package org.example.debt_app

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import data.DebtRepository
import data.PlatformStorage
import data.StorageProvider

import java.io.File
import java.util.Calendar

class DesktopStorage : PlatformStorage {
    private val dir = File(System.getProperty("user.home"), ".debt_app").apply { mkdirs() }
    private val file = File(dir, "debts.json")
    override fun read(): String? = if (file.exists()) file.readText() else null
    override fun write(content: String) { file.writeText(content) }
    override fun currentMonth(): String {
        val c = Calendar.getInstance()
        return "%04d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1)
    }
}

fun main() {
    StorageProvider.storage = DesktopStorage()
    DebtRepository.load()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Debt App — Deudas Familia",
            state = rememberWindowState(width = 900.dp, height = 800.dp)
        ) {
            App()
        }
    }
}
