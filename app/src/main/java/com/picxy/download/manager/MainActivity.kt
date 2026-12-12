package com.picxy.download.manager

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.picxy.download.manager.crash.CrashHandler
import com.picxy.download.manager.ui.CrashScreen
import com.picxy.download.manager.ui.PdmRoot
import com.picxy.download.manager.ui.theme.PdmTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val pendingUrl = MutableStateFlow<String?>(null)

    private val notifications = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val storage = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawable(ColorDrawable(Color.parseColor("#07070A")))

        consume(intent)
        askForPermissions()

        val crashReport = CrashHandler.read(this)

        setContent {
            PdmTheme {
                var crash by remember { mutableStateOf(crashReport) }

                if (crash != null) {
                    CrashScreen(
                        report = crash!!,
                        onDismiss = {
                            CrashHandler.clear(this)
                            crash = null
                        },
                        onShare = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "PDM crash report")
                                putExtra(Intent.EXTRA_TEXT, crash)
                            }
                            runCatching {
                                startActivity(Intent.createChooser(share, "Share crash report"))
                            }
                        }
                    )
                } else {
                    PdmRoot(
                        pendingUrl = pendingUrl,
                        onShowCrash = { crash = CrashHandler.read(this) ?: "No crash has been recorded." }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consume(intent)
    }

    private fun consume(intent: Intent?) {
        if (intent == null) return
        val url = when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString?.takeIf { isHttp(it) }
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.let { LINK.find(it)?.value }
            else -> null
        }
        if (url != null) pendingUrl.value = url
    }

    private fun isHttp(value: String): Boolean =
        value.startsWith("http://", true) || value.startsWith("https://", true)

    private fun askForPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            storage.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    companion object {
        private val LINK = Regex("https?://[^\\s\"'<>]+")
    }
}
