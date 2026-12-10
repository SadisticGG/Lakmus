package kz.lakmus.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.lakmus.app.ui.LakmusRoot
import kz.lakmus.app.ui.theme.LakmusTheme

class MainActivity : ComponentActivity() {

    /** Куда перейти при открытии из уведомления. */
    private val openRequest = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)

        val app = application as LakmusApp
        setContent {
            val settings by app.settings.state.collectAsStateWithLifecycle()
            LakmusTheme(settings.theme) {
                LakmusRoot(
                    openRequest = openRequest.value,
                    onOpenHandled = { openRequest.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        val app = application as LakmusApp
        intent.getStringExtra(EXTRA_OPEN)?.let { openRequest.value = it }
        if (intent.action == Intent.ACTION_SEND) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val image: Uri? = if (intent.type?.startsWith("image/") == true) {
                if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
            } else null
            if (text.isNotBlank() || image != null) {
                app.incomingShare.value = SharedContent(text = text, imageUri = image)
                openRequest.value = "check"
            }
        }
    }

    companion object {
        const val EXTRA_OPEN = "open"
    }
}
