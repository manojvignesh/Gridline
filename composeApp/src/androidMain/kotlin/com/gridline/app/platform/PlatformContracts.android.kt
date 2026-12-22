package com.gridline.app.platform

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.SoundPool
import com.gridline.app.R
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

actual class PlatformStorage(private val context: Context) : KeyValueStorage {
    private val lock = Any()

    override fun read(key: String): String? = synchronized(lock) {
        val target = resolveFile(key)
        if (!target.isFile) return null
        try {
            target.readText(Charsets.UTF_8)
        } catch (_: IOException) {
            null
        }
    }

    override fun write(key: String, value: String) = synchronized(lock) {
        val dir = context.filesDir
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val target = resolveFile(key)
        val temp = File(dir, "$key.tmp")
        try {
            FileOutputStream(temp).use { out ->
                out.write(value.toByteArray(Charsets.UTF_8))
                out.flush()
                out.fd.sync()
            }
            if (!temp.renameTo(target)) {
                if (target.exists()) {
                    target.delete()
                }
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
            }
        } catch (e: IOException) {
            temp.delete()
            throw e
        }
    }

    override fun delete(key: String) = synchronized(lock) {
        val target = resolveFile(key)
        if (target.exists()) {
            target.delete()
        }
    }

    private fun resolveFile(key: String): File {
        require(key.isNotBlank() && '/' !in key && '\\' !in key && key != "." && key != "..") {
            "Invalid storage key: '$key'"
        }
        return File(context.filesDir, key)
    }
}

actual class PlatformSharer(private val context: Context) {
    actual fun shareText(text: String, title: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, title)
        if (context !is Activity) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

actual class PlatformSoundPlayer(context: Context) {
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val soundPool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(audioAttributes)
        .build()

    @Volatile
    private var loaded: Boolean = false

    @Volatile
    private var released: Boolean = false

    @Volatile
    private var pendingPlay: Boolean = false

    private val chimeSoundId: Int

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (!released && sampleId == chimeSoundId && status == 0) {
                loaded = true
                if (pendingPlay) {
                    pendingPlay = false
                    soundPool.play(chimeSoundId, 1f, 1f, 1, 0, 1f)
                }
            }
        }
        chimeSoundId = soundPool.load(context.applicationContext, R.raw.completion_chime, 1)
    }

    actual fun playCompletionChime() {
        if (released || chimeSoundId == 0) return
        if (loaded) {
            soundPool.play(chimeSoundId, 1f, 1f, 1, 0, 1f)
        } else {
            pendingPlay = true
        }
    }

    actual fun release() {
        if (released) return
        released = true
        loaded = false
        pendingPlay = false
        soundPool.release()
    }
}
