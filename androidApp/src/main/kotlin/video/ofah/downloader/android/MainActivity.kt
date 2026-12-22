package video.ofah.downloader.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import video.ofah.downloader.App
import video.ofah.downloader.platform.AndroidBridge

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as OfahApplication
        handleIntent(intent)

        AndroidBridge.applySystemBars = { dark ->
            try {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            } catch (_: Exception) {
            }
        }
        AndroidBridge.applySystemBars?.invoke(app.container.settings.value.theme == video.ofah.downloader.model.ThemeMode.DARK)

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (AndroidBridge.backHandler?.invoke() == true) return
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
            }
        })

        setContent {
            App(app.container)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
            val url = extractUrl(text) ?: return
            AndroidBridge.emitIncomingUrl(url)
        }
    }

    private fun extractUrl(text: String): String? {
        val match = Regex("https?://[^\\s]+").find(text) ?: return null
        return match.value.trimEnd('.', ',', ')', ']', '"', '\'', '»', '،')
    }

    override fun onDestroy() {
        if (isFinishing) {
            AndroidBridge.destroyBrowser?.invoke()
        }
        super.onDestroy()
    }
}
