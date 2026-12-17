package com.onionmessenger.app.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.Process
import android.provider.Settings
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.AppState
import com.onionmessenger.app.R
import com.onionmessenger.app.messenger.DeliveryIssue
import com.onionmessenger.app.settings.BridgeMode
import com.onionmessenger.app.transport.TransportState
import kotlinx.coroutines.delay

private enum class Verdict { GOOD, WAIT, BAD, INFO }

/**
 * Looks at what usually stands in the way, without sending anything anywhere: it reads only what
 * Android and the app already know.
 */
@Composable
internal fun ConnectionCheckScreen(app: AppState.Running, onBridges: () -> Unit, onBackground: () -> Unit, onBack: () -> Unit) =
    ScrollingPage(stringResource(R.string.check), onBack) {
        val context = LocalContext.current
        // Read again every few seconds, and when coming back from Android's settings.
        var tick by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) {
            while (true) {
                delay(3000)
                tick++
            }
        }
        LifecycleResumeEffect(Unit) {
            tick++
            onPauseOrDispose {}
        }
        val settings by app.settings.settings.collectAsStateWithLifecycle()
        val stalled by app.torStalled.collectAsStateWithLifecycle()
        val issues by app.messenger.deliveryIssues.collectAsStateWithLifecycle()
        val phone = remember(tick) { PhoneState.read(context) }

        Text(stringResource(R.string.check_body))

        Section(stringResource(R.string.check_phone)) {
            when {
                !phone.hasNetwork -> Finding(Verdict.BAD, stringResource(R.string.check_no_network), stringResource(R.string.check_no_network_body))
                !phone.validated -> Finding(Verdict.BAD, stringResource(R.string.check_not_validated, phone.kind(context)), stringResource(R.string.check_not_validated_body))
                else -> Finding(Verdict.GOOD, stringResource(R.string.check_network, phone.kind(context)), null)
            }
            if (phone.restricted) {
                Finding(Verdict.BAD, stringResource(R.string.check_restricted), stringResource(R.string.check_restricted_body))
            }
            if (!rememberExempt()) {
                Finding(Verdict.WAIT, stringResource(R.string.check_battery), stringResource(R.string.check_battery_body))
                OutlinedButton(onBackground) { Text(stringResource(R.string.background)) }
            }
            val time = DateUtils.formatDateTime(context, System.currentTimeMillis(), DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)
            if (phone.autoTime) {
                Finding(Verdict.GOOD, stringResource(R.string.check_clock, time), null)
            } else {
                Finding(Verdict.WAIT, stringResource(R.string.check_clock_manual, time), stringResource(R.string.check_clock_body))
            }
        }

        Section(stringResource(R.string.connections)) {
            val states = app.transports.forDisplay().map { it to it.state.collectAsStateWithLifecycle().value }
            for ((transport, state) in states) {
                if (state == TransportState.Stopped) continue
                val verdict = when (state) {
                    TransportState.Ready -> Verdict.GOOD
                    is TransportState.Starting -> if (transport.scheme == "tor" && stalled) Verdict.BAD else Verdict.WAIT
                    TransportState.NoNetwork -> Verdict.WAIT
                    else -> Verdict.BAD
                }
                Finding(verdict, "${transportName(transport.scheme)}: ${transportStatus(state)}", null)
                if (transport.scheme == "tor" && state != TransportState.Ready && (stalled || state == TransportState.Blocked)) {
                    Text(
                        if (settings.bridgeMode == BridgeMode.NONE) stringResource(R.string.check_tor_blocked)
                        else stringResource(R.string.check_tor_blocked_bridges, stringResource(settings.bridgeMode.label)),
                    )
                    OutlinedButton(onBridges) { Text(stringResource(R.string.bridges)) }
                }
            }
            if (states.all { it.second == TransportState.Stopped }) {
                Finding(Verdict.BAD, stringResource(R.string.check_none_on), null)
            }
        }

        Section(stringResource(R.string.check_contacts)) {
            val unreachable = issues.count { it.value == DeliveryIssue.UNREACHABLE }
            if (unreachable == 0) {
                Finding(Verdict.GOOD, stringResource(R.string.check_contacts_fine), null)
            } else {
                Finding(Verdict.INFO, stringResource(R.string.check_contacts_unreachable, unreachable), stringResource(R.string.check_contacts_unreachable_body))
            }
        }

        Section(stringResource(R.string.check_data)) {
            Finding(
                Verdict.INFO,
                stringResource(R.string.check_data_used, fileSize(phone.bytesUsed)),
                stringResource(if (settings.dataSaver) R.string.check_data_saver_on else R.string.check_data_saver_off),
            )
        }
    }

@Composable
private fun Finding(verdict: Verdict, title: String, detail: String?) = Row(
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.Top,
) {
    val colors = MaterialTheme.colorScheme
    val (mark, color) = when (verdict) {
        Verdict.GOOD -> "✓" to colors.primary
        Verdict.WAIT -> "…" to colors.secondary
        Verdict.BAD -> "!" to colors.error
        Verdict.INFO -> "i" to colors.onSurfaceVariant
    }
    Text(mark, Modifier.width(16.dp), color = color, fontWeight = FontWeight.Bold)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    }
}

/** What Android says about the network, the clock and this app. */
private class PhoneState(
    val hasNetwork: Boolean,
    val validated: Boolean,
    val wifi: Boolean,
    val vpn: Boolean,
    val restricted: Boolean,
    val autoTime: Boolean,
    val bytesUsed: Long,
) {
    @Composable
    fun kind(context: Context) = stringResource(
        when {
            vpn -> R.string.check_kind_vpn
            wifi -> R.string.check_kind_wifi
            else -> R.string.check_kind_mobile
        },
    )

    companion object {
        fun read(context: Context): PhoneState {
            val connectivity = context.getSystemService(ConnectivityManager::class.java)
            val capabilities = connectivity?.activeNetwork?.let(connectivity::getNetworkCapabilities)
            val uid = Process.myUid()
            val used = listOf(TrafficStats.getUidRxBytes(uid), TrafficStats.getUidTxBytes(uid)).filter { it > 0 }.sum()
            return PhoneState(
                hasNetwork = capabilities != null,
                validated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
                wifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
                vpn = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true,
                restricted = connectivity?.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED,
                autoTime = Settings.Global.getInt(context.contentResolver, Settings.Global.AUTO_TIME, 1) == 1,
                bytesUsed = used,
            )
        }
    }
}
