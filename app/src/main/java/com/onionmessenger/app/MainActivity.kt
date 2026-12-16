package com.onionmessenger.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.ui.LoadingScreen
import com.onionmessenger.app.ui.MessengerScreens
import com.onionmessenger.app.ui.OnionTheme
import com.onionmessenger.app.ui.StorageErrorScreen
import com.onionmessenger.app.ui.WelcomeScreen

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLanguage.wrap(newBase))

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openChatFrom(intent)
    }

    private fun openChatFrom(intent: Intent) {
        val contact = intent.getStringExtra(MessageNotifier.EXTRA_CONTACT) ?: return
        (application as OnionMessengerApp).requestedChat.value = contact
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as OnionMessengerApp
        // Not after a rotation, which delivers the same intent again.
        if (savedInstanceState == null) openChatFrom(intent)
        setContent {
            OnionTheme {
                val state by app.state.collectAsStateWithLifecycle()
                when (val current = state) {
                    AppState.Loading -> LoadingScreen()
                    AppState.NeedsProfile -> WelcomeScreen(app::createProfile, app::importProfile)
                    AppState.StorageError -> StorageErrorScreen()
                    is AppState.Running -> {
                        val askNotifications =
                            rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
                        LaunchedEffect(current) {
                            app.connect()
                            if (Build.VERSION.SDK_INT >= 33) {
                                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        val online by app.online.collectAsStateWithLifecycle()
                        MessengerScreens(app, current, online)
                    }
                }
            }
        }
    }
}
