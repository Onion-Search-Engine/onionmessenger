package com.onionmessenger.app.ui

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.onionmessenger.app.BackgroundGuide
import com.onionmessenger.app.R

/** Samsung suspends apps by rules of its own, on top of Android's. */
private val isSamsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

/** @param onContinue set when shown as part of the first start, rather than from the settings. */
@Composable
fun BackgroundScreen(onBack: () -> Unit, onContinue: (() -> Unit)? = null) =
    ScrollingPage(stringResource(R.string.background), onBack) {
        val context = LocalContext.current
        val exempt = rememberExempt()
        Text(stringResource(R.string.background_body))
        Section {
            Text(
                stringResource(if (exempt) R.string.background_allowed else R.string.background_restricted),
                style = MaterialTheme.typography.titleMedium,
            )
            if (!exempt) {
                Button({ context.askForExemption() }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.background_allow))
                }
            }
        }
        if (isSamsung) {
            Section(stringResource(R.string.background_samsung)) {
                Text(stringResource(R.string.background_samsung_body))
                OutlinedButton({ context.openBatterySettings() }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.background_open))
                }
            }
        }
        if (onContinue != null) {
            OutlinedButton(onContinue, Modifier.fillMaxWidth()) { Text(stringResource(R.string.background_continue)) }
        }
    }

/** Looked up again whenever the user comes back from Android's settings. */
@Composable
internal fun rememberExempt(): Boolean {
    val context = LocalContext.current
    var exempt by remember { mutableStateOf(BackgroundGuide.isExempt(context)) }
    LifecycleResumeEffect(context) {
        exempt = BackgroundGuide.isExempt(context)
        onPauseOrDispose {}
    }
    return exempt
}

// Meant for apps that cannot work otherwise. There is no server that could wake this one.
@SuppressLint("BatteryLife")
private fun Context.askForExemption() = open(
    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:$packageName".toUri()),
    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
)

private fun Context.openBatterySettings() = open(
    Intent(Intent.ACTION_POWER_USAGE_SUMMARY),
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()),
)

/** Opens the first that this phone has. */
private fun Context.open(vararg intents: Intent) {
    for (intent in intents) {
        try {
            return startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Try the next.
        } catch (_: SecurityException) {
            // Some phones have the screen but keep it to themselves.
        }
    }
}
