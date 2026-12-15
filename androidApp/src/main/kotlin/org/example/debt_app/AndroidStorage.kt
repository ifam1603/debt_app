package org.example.debt_app

import android.content.Context
import data.PlatformStorage
import java.io.File
import java.util.Calendar

class AndroidStorage(context: Context) : PlatformStorage {
    private val file = File(context.filesDir, "debts.json")
    override fun read(): String? = if (file.exists()) file.readText() else null
    override fun write(content: String) { file.writeText(content) }
    override fun currentMonth(): String {
        val c = Calendar.getInstance()
        return "%04d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1)
    }
}