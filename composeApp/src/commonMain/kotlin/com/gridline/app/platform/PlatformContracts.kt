package com.gridline.app.platform

interface KeyValueStorage {
    fun read(key: String): String?
    fun write(key: String, value: String)
    fun delete(key: String)
}

expect class PlatformStorage : KeyValueStorage

expect class PlatformSharer {
    fun shareText(text: String, title: String)
}

expect class PlatformSoundPlayer {
    fun playCompletionChime()
    fun release()
}
