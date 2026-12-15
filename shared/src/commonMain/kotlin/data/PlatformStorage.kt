package data

interface PlatformStorage {
    fun read(): String?
    fun write(content: String)
    fun currentMonth(): String
}

object StorageProvider {
    var storage: PlatformStorage? = null
    fun currentMonth(): String = storage?.currentMonth() ?: ""
}