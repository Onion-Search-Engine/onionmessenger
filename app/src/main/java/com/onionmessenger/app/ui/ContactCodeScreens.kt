package com.onionmessenger.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.onionmessenger.app.AppState
import com.onionmessenger.app.R
import com.onionmessenger.app.contacts.ContactCode
import com.onionmessenger.app.messenger.AddContactResult
import com.onionmessenger.app.messenger.Messenger
import com.onionmessenger.app.transport.DirectTransport
import kotlinx.coroutines.launch

@Composable
fun MyCodeScreen(app: AppState.Running, tabs: @Composable () -> Unit) = ScrollingPage(
    stringResource(R.string.my_code), onBack = null, bottomBar = tabs,
) {
    // Never remembered beyond this visit: sharing an IP address should be a decision each time.
    var includeIp by remember { mutableStateOf(false) }
    val code by remember(includeIp) { app.messenger.contactCode(includeIp) }.collectAsStateWithLifecycle(null)
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val current = code ?: return@ScrollingPage
    Text(stringResource(R.string.my_code_body))
    if (current.addresses.isEmpty()) Text(stringResource(R.string.my_code_waiting))
    CodeCard(current)
    if (settings.direct) {
        SwitchRow(stringResource(R.string.include_ip), stringResource(R.string.include_ip_body), checked = includeIp) {
            includeIp = it
        }
    }
    if (current.addresses.isNotEmpty()) {
        Section(stringResource(R.string.my_address)) { AddressList(current.addresses) }
    }
    Section { Detail(stringResource(R.string.key_fingerprint), current.fingerprint.display) }
}

/** The code as a QR code, with buttons to pass it on. */
@Composable
internal fun ColumnScope.CodeCard(code: ContactCode) {
    val context = LocalContext.current
    val text = remember(code) { code.encode() }
    val qr = remember(text) { qrCode(text).asImageBitmap() }
    Surface(
        // Scanners need the light quiet zone, in dark theme too.
        color = Color.White,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 320.dp),
    ) {
        Image(
            bitmap = qr,
            contentDescription = stringResource(R.string.my_code_qr),
            filterQuality = FilterQuality.None,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button({ context.share(text) }, Modifier.weight(1f)) { Text(stringResource(R.string.share)) }
        OutlinedButton({ context.copy(text) }, Modifier.weight(1f)) { Text(stringResource(R.string.copy)) }
    }
}

@Composable
fun AddContactScreen(
    messenger: Messenger,
    supportedSchemes: Set<String>,
    onAdded: (String) -> Unit,
    onBack: () -> Unit,
) = ScrollingPage(stringResource(R.string.add_contact), onBack) {
    var allowDirect by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable { mutableStateOf("") }
    var isOwnCode by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var note by rememberSaveable { mutableStateOf("") }
    // A code can also be scanned from a web page, so only the user can tell.
    var scanned by rememberSaveable { mutableStateOf(false) }
    var inPerson by rememberSaveable { mutableStateOf(false) }
    fun use(code: String, fromCamera: Boolean) {
        text = code
        isOwnCode = false
        scanned = fromCamera
        inPerson = false
    }
    val scan = rememberTextScanner { use(it, fromCamera = true) }
    val code = remember(text) { runCatching { ContactCode.parse(text) }.getOrNull() }
    val error = when {
        text.isBlank() -> null
        code == null -> R.string.code_invalid
        isOwnCode -> R.string.code_own
        code.addresses.isNotEmpty() && code.addresses.none { it.scheme in supportedSchemes } -> R.string.code_unreachable
        else -> null
    }

    Button(
        onClick = scan,
        modifier = Modifier.fillMaxWidth(),
    ) {
        SmallIcon(R.drawable.ic_qr)
        Text(stringResource(R.string.scan), Modifier.padding(start = 12.dp))
    }
    OutlinedTextField(
        value = text,
        onValueChange = { use(it, fromCamera = false) },
        label = { Text(stringResource(R.string.code_label)) },
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it)) } },
        maxLines = 6,
        keyboardOptions = CodeKeyboard,
        textStyle = LeftToRight,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    )
    if (code != null && error == null) {
        Section {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                AvatarImage(null, code.name, code.fingerprint.hex, 56.dp)
                Text(code.name, style = MaterialTheme.typography.headlineSmall)
            }
            Detail(stringResource(R.string.key_fingerprint), code.fingerprint.display)
            Text(stringResource(R.string.verify_fingerprint))
        }
        if (code.addresses.any { it.scheme == DirectTransport.SCHEME }) {
            SwitchRow(
                stringResource(R.string.allow_direct), stringResource(R.string.allow_direct_body, code.name),
                checked = allowDirect,
            ) { allowDirect = it }
        }
        if (scanned) {
            SwitchRow(stringResource(R.string.in_person), stringResource(R.string.in_person_body), checked = inPerson) { inPerson = it }
        }
        OutlinedTextField(
            note, { note = it.take(Messenger.MAX_NOTE) },
            label = { Text(stringResource(R.string.request_note)) },
            maxLines = 4,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                scope.launch {
                    if (messenger.addContact(code, allowDirect, note, verified = scanned && inPerson) == AddContactResult.OWN_CODE) isOwnCode = true
                    else onAdded(code.fingerprint.hex)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.add_contact)) }
    }
}

/** Opens the camera and hands over what it read, whatever that is. */
@Composable
internal fun rememberTextScanner(onScanned: (String) -> Unit): () -> Unit {
    val prompt = stringResource(R.string.scan_prompt)
    val scanner = rememberLauncherForActivityResult(ScanContract()) { result -> result.contents?.let(onScanned) }
    return {
        scanner.launch(
            ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setPrompt(prompt)
                .setBeepEnabled(false).setOrientationLocked(false),
        )
    }
}

/** Like [rememberTextScanner], but says so if it is not a contact code. */
@Composable
internal fun rememberScanner(onScanned: (ContactCode) -> Unit): () -> Unit {
    val context = LocalContext.current
    val invalid = stringResource(R.string.code_invalid)
    return rememberTextScanner { text ->
        runCatching { ContactCode.parse(text) }.getOrNull()?.let(onScanned)
            ?: Toast.makeText(context, invalid, Toast.LENGTH_LONG).show()
    }
}

/** One pixel per module; the view scales it up without smoothing. */
internal fun qrCode(text: String): Bitmap {
    val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L, EncodeHintType.MARGIN to 4)
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
    val pixels = IntArray(matrix.width * matrix.height) { index ->
        if (matrix[index % matrix.width, index / matrix.width]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
    }
    return Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
}

internal fun Context.copy(code: String) = getSystemService(ClipboardManager::class.java)
    .setPrimaryClip(ClipData.newPlainText(getString(R.string.clipboard_label), code))

internal fun Context.share(code: String) = startActivity(
    Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, code), null),
)
