package com.onionmessenger.app

import android.app.AlertDialog
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Bundle
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.AlertDialog as ComposeDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import com.onionmessenger.app.storage.AppLock
import com.onionmessenger.app.ui.OnionTheme
import kotlinx.coroutines.launch

/**
 * A tile in the quick settings, which the user adds there. Tapping it does the panic action chosen in
 * the app; erasing asks first, as a tap in a pocket is easy. Its name says nothing about the app.
 */
class PanicTile : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            label = getString(R.string.panic_tile)
            icon = Icon.createWithResource(this@PanicTile, R.drawable.ic_lock)
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        val app = application as OnionMessengerApp
        if (app.lock.options.value.panicAction != AppLock.PanicAction.ERASE) {
            Panic.run(app, trusted = true)
            return
        }
        val texts = AppLanguage.wrap(this)
        showDialog(
            AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setMessage(texts.getString(R.string.panic_erase_confirm))
                .setPositiveButton(texts.getString(R.string.panic_erase)) { _, _ -> Panic.run(app, trusted = true) }
                .setNegativeButton(texts.getString(R.string.cancel), null)
                .create(),
        )
    }
}

internal object Panic {
    /** PanicKit's names, which panic apps such as Ripple use. */
    const val ACTION_TRIGGER = "info.guardianproject.panic.action.TRIGGER"
    const val ACTION_CONNECT = "info.guardianproject.panic.action.CONNECT"
    const val ACTION_DISCONNECT = "info.guardianproject.panic.action.DISCONNECT"

    fun run(app: OnionMessengerApp, trusted: Boolean) {
        Thread { kotlinx.coroutines.runBlocking { app.panic(trusted) } }.start()
    }
}

/**
 * Receives requests from panic apps. Any app can send one, so the app only locks unless the request
 * comes from the panic app the user connected here; Android tells which app that is only when the
 * request is sent so as to expect an answer. Connecting asks the user.
 */
class PanicActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as OnionMessengerApp
        val caller = callingActivity?.packageName
        when (intent?.action) {
            Panic.ACTION_TRIGGER -> {
                val trusted = caller != null && caller == app.lock.options.value.panicTrigger
                Panic.run(app, trusted)
                finish()
            }
            Panic.ACTION_DISCONNECT -> {
                if (caller != null && caller == app.lock.options.value.panicTrigger) lifecycleScope.launch { app.setPanicTrigger(null) }
                setResult(RESULT_OK)
                finish()
            }
            Panic.ACTION_CONNECT -> if (caller == null || caller == packageName) {
                setResult(RESULT_CANCELED)
                finish()
            } else {
                val name = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(caller, 0)).toString() }.getOrDefault(caller)
                setContent {
                    OnionTheme {
                        ComposeDialog(
                            onDismissRequest = { setResult(RESULT_CANCELED); finish() },
                            title = { Text(stringResource(R.string.panic_connect_title)) },
                            text = { Text(stringResource(R.string.panic_connect_body, name)) },
                            confirmButton = {
                                TextButton({
                                    lifecycleScope.launch {
                                        app.setPanicTrigger(caller)
                                        setResult(RESULT_OK)
                                        finish()
                                    }
                                }) { Text(stringResource(R.string.panic_connect)) }
                            },
                            dismissButton = { TextButton({ setResult(RESULT_CANCELED); finish() }) { Text(stringResource(R.string.cancel)) } },
                        )
                    }
                }
            }
            else -> finish()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        finish()
    }
}
