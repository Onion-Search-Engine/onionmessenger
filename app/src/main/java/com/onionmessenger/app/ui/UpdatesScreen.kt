package com.onionmessenger.app.ui

import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.AppState
import com.onionmessenger.app.R
import com.onionmessenger.app.files.AppPackage
import com.onionmessenger.app.update.UpdateCheck
import com.onionmessenger.app.update.UpdateState

/** The release found last time, unless it is not newer than what is installed by now. */
internal fun UpdateState.newerThan(context: Context): UpdateCheck.Release? =
    available?.let { UpdateCheck.newest(listOf(it), AppPackage.version(context)) }

@Composable
fun UpdatesScreen(app: AppState.Running, onBack: () -> Unit) = ScrollingPage(stringResource(R.string.updates), onBack) {
    val context = LocalContext.current
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val updates by app.updates.collectAsStateWithLifecycle()
    val change = app.rememberChange()
    Text(stringResource(R.string.updates_body, AppPackage.version(context)))
    Section {
        SwitchRow(stringResource(R.string.updates_check), stringResource(R.string.updates_check_body), checked = settings.checkUpdates) { on ->
            change { it.copy(checkUpdates = on) }
        }
    }
    if (settings.checkUpdates) {
        Text(
            if (updates.checkedAt == 0L) {
                stringResource(R.string.updates_not_yet)
            } else {
                stringResource(R.string.updates_checked, DateUtils.getRelativeTimeSpanString(updates.checkedAt).toString())
            },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    val release = updates.newerThan(context)
    if (release != null) {
        val own = remember { AppPackage.certificateSha256(context) }
        Section(stringResource(R.string.update_available, release.version)) {
            if (own in release.certificates) {
                Text(stringResource(R.string.update_install_body))
                release.fileSha256?.let { Detail(stringResource(R.string.share_file_hash, release.version), it.chunked(4).joinToString(" ")) }
                Detail(stringResource(R.string.share_certificate), own.chunked(4).joinToString(" "))
            } else {
                // The notes should name the same certificate. If not, someone may have published in our name.
                Text(stringResource(R.string.update_other_certificate), color = MaterialTheme.colorScheme.error)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button({ context.open(DOWNLOAD_PAGE) }) { Text(stringResource(R.string.update_download_page)) }
                OutlinedButton({ context.open(release.url) }) { Text(stringResource(R.string.update_notes)) }
            }
        }
    }
}

private fun Context.open(url: String) = startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
