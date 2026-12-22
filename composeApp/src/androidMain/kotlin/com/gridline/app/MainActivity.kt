package com.gridline.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.gridline.app.platform.PlatformSharer
import com.gridline.app.platform.PlatformSoundPlayer
import com.gridline.app.platform.PlatformStorage
import kotlinx.coroutines.Dispatchers

class MainActivity : ComponentActivity() {
    private lateinit var storage: PlatformStorage
    private lateinit var sharer: PlatformSharer
    private lateinit var soundPlayer: PlatformSoundPlayer

    private var onBackgroundHook: (() -> Unit)? = null
    private var backHandlerHook: (() -> Boolean)? = null
    private var currentDarkTheme: Boolean? = null

    private val backPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            val handled = backHandlerHook?.invoke() ?: false
            if (!handled) {
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
                isEnabled = true
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        storage = PlatformStorage(applicationContext)
        sharer = PlatformSharer(this)
        soundPlayer = PlatformSoundPlayer(applicationContext)

        onBackPressedDispatcher.addCallback(this, backPressedCallback)

        val appVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "0.1.0"
        } catch (_: Exception) {
            "0.1.0"
        }

        setContent {
            GridlineApp(
                storage = storage,
                sharer = sharer,
                soundPlayer = soundPlayer,
                currentTimeEpochMs = System::currentTimeMillis,
                ioDispatcher = Dispatchers.IO,
                appVersion = appVersion,
                onRegisterBackgroundHook = { hook -> onBackgroundHook = hook },
                onRegisterBackHandler = { handler -> backHandlerHook = handler },
                onDarkThemeChanged = { dark ->
                    if (currentDarkTheme != dark) {
                        currentDarkTheme = dark
                        val style = if (dark) {
                            SystemBarStyle.dark(Color.Transparent.toArgb())
                        } else {
                            SystemBarStyle.light(
                                Color.Transparent.toArgb(),
                                Color.Transparent.toArgb(),
                            )
                        }
                        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                    }
                },
            )
        }
    }

    override fun onPause() {
        super.onPause()
        onBackgroundHook?.invoke()
    }

    override fun onStop() {
        super.onStop()
        onBackgroundHook?.invoke()
    }

    override fun onDestroy() {
        soundPlayer.release()
        super.onDestroy()
    }
}
