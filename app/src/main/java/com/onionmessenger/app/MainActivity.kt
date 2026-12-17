package com.onionmessenger.app

import android.content.pm.ApplicationInfo
import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.ui.IncognitoKeyboard
import com.onionmessenger.app.ui.LoadingScreen
import com.onionmessenger.app.ui.LockedScreen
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
        if (intent.getBooleanExtra(MessageNotifier.EXTRA_UPDATES, false)) {
            (application as OnionMessengerApp).requestedChat.value = MessageNotifier.UPDATES_SCREEN
            return
        }
        val contact = intent.getStringExtra(MessageNotifier.EXTRA_CONTACT) ?: return
        (application as OnionMessengerApp).requestedChat.value = contact
    }

    /**
     * Every launcher for a result ends here: picking a file, saving a copy, choosing a backup. Coming back
     * from those is part of using the app, so it does not lock, or the answer would be lost.
     */
    @Deprecated("Called by the activity result launchers")
    override fun startActivityForResult(intent: Intent, requestCode: Int, options: Bundle?) {
        (application as OnionMessengerApp).expectReturn()
        @Suppress("DEPRECATION")
        super.startActivityForResult(intent, requestCode, options)
    }

    override fun onStart() {
        super.onStart()
        (application as OnionMessengerApp).onScreenShown()
    }

    override fun onStop() {
        super.onStop()
        (application as OnionMessengerApp).onScreenHidden()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as OnionMessengerApp
        // Not after a rotation, which delivers the same intent again.
        if (savedInstanceState == null) openChatFrom(intent)
        // For the website's screenshots, taken from debug builds by tools/screenshots.py. Never in a release.
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0 && intent.getBooleanExtra(EXTRA_SCREENSHOTS, false)) {
            screenshotsForWebsite = true
        }
        // A prototype of calls measures delays to a contact named in the intent. Debug builds only.
        val probe = intent.getStringExtra(EXTRA_PROBE)
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0 && probe != null && savedInstanceState == null) {
            lifecycleScope.launch {
                val running = app.state.first { it is AppState.Running } as AppState.Running
                val contact = running.messenger.probeTarget(probe)
                val seconds = intent.getIntExtra(EXTRA_PROBE_SECONDS, 20)
                running.messenger.probeLatency(contact.id, seconds)
                android.util.Log.i("LatencyProbe", "done")
            }
        }
        // Keeps screenshots, screen recording and the preview in recent apps from showing anything.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                app.lock.options.collect { options ->
                    if (options.blockScreenshots && !screenshotsForWebsite) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }
        }
        setContent {
            IncognitoKeyboard { OnionTheme {
                val state by app.state.collectAsStateWithLifecycle()
                val screenLocked by app.screenLocked.collectAsStateWithLifecycle()
                if (screenLocked && state is AppState.Running) {
                    LockedScreen(app)
                    return@OnionTheme
                }
                when (val current = state) {
                    AppState.Loading -> LoadingScreen()
                    AppState.Locked -> LockedScreen(app)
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
            } }
        }
    }

    private companion object {
        const val EXTRA_SCREENSHOTS = "screenshots"
        const val EXTRA_PROBE = "probe"
        const val EXTRA_PROBE_SECONDS = "probe_seconds"

        /** Until the process ends. */
        @Volatile var screenshotsForWebsite = false
    }
}
