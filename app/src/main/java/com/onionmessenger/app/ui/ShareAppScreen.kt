package com.onionmessenger.app.ui

import android.content.Intent
import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onionmessenger.app.AppState
import com.onionmessenger.app.R
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.files.AppPackage

/** The page of the website where the app can be downloaded. */
internal const val DOWNLOAD_PAGE = "https://onionmessenger.org/download.html"

/** Gives the app to someone else: its own installation file, or the way to the website. */
@Composable
fun ShareAppScreen(app: AppState.Running, contacts: List<Contact>, onBack: () -> Unit) = ScrollingPage(stringResource(R.string.share_app), onBack) {
    val context = LocalContext.current
    val size = remember { Formatter.formatShortFileSize(context, AppPackage.file(context).length()) }
    val version = remember { AppPackage.version(context) }
    val certificate = remember { AppPackage.certificateSha256(context) }
    var fileHash by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { fileHash = runCatching { AppPackage.fileSha256(context) }.getOrNull() }

    Section(stringResource(R.string.share_offline)) {
        Text(stringResource(R.string.share_offline_body, size))
        Button(
            {
                val send = Intent(Intent.ACTION_SEND)
                    .setType(AppPackage.TYPE)
                    .putExtra(Intent.EXTRA_STREAM, AppPackage.uri(context))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, null))
            },
            Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.share_send)) }
    }
    Section(stringResource(R.string.share_receiver)) {
        Text(stringResource(R.string.share_receiver_body))
        Detail(stringResource(R.string.share_certificate), certificate.chunked(4).joinToString(" "))
        Detail(
            stringResource(R.string.share_file_hash, version),
            fileHash?.chunked(4)?.joinToString(" ") ?: stringResource(R.string.share_hashing),
        )
    }
    Section(stringResource(R.string.share_online)) {
        Text(stringResource(R.string.share_online_body))
        val qr = remember { qrCode(DOWNLOAD_PAGE).asImageBitmap() }
        Surface(
            // Scanners need the light quiet zone, in dark theme too.
            color = Color.White,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 240.dp),
        ) {
            Image(qr, DOWNLOAD_PAGE, Modifier.fillMaxWidth().aspectRatio(1f), filterQuality = FilterQuality.None)
        }
        Detail(stringResource(R.string.share_link), DOWNLOAD_PAGE)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button({ context.share(DOWNLOAD_PAGE) }, Modifier.weight(1f)) { Text(stringResource(R.string.share)) }
            OutlinedButton({ context.copy(DOWNLOAD_PAGE) }, Modifier.weight(1f)) { Text(stringResource(R.string.copy)) }
        }
    }
    Section(stringResource(R.string.bridges_share)) { ShareBridges(app, contacts) }
}
