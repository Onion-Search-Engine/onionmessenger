package com.onionmessenger.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onionmessenger.app.R
import com.onionmessenger.app.contacts.ContactCode

@Composable
fun LoadingScreen() = Surface(Modifier.fillMaxSize()) {
    Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun StorageErrorScreen() = MessagePage {
    Text(stringResource(R.string.storage_error_title), style = MaterialTheme.typography.headlineMedium)
    Text(stringResource(R.string.storage_error_body))
}

@Composable
fun WelcomeScreen(onCreate: (String) -> Unit, onImport: suspend (ByteArray, String) -> Unit) = MessagePage {
    var name by rememberSaveable { mutableStateOf("") }
    val pickBackup = rememberImport(replaces = false, onImport)
    Image(painterResource(R.drawable.logo), null, Modifier.align(Alignment.CenterHorizontally).height(168.dp))
    Text(
        stringResource(R.string.welcome_title),
        Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )
    Text(stringResource(R.string.welcome_body), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(R.string.name_label)) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = { onCreate(name.trim()) },
        enabled = ContactCode.isValidName(name.trim()),
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.create_profile)) }
    OutlinedButton(pickBackup, Modifier.fillMaxWidth()) { Text(stringResource(R.string.import_title)) }
    Text(
        stringResource(R.string.welcome_warning),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun MessagePage(content: @Composable ColumnScope.() -> Unit) = Surface(Modifier.fillMaxSize()) {
    Column(
        Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}
