package com.onionmessenger.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onionmessenger.app.R
import com.onionmessenger.app.contacts.Avatar
import com.onionmessenger.app.transport.Transport
import com.onionmessenger.app.transport.TransportAddress
import com.onionmessenger.app.transport.TransportState

/** For codes and addresses: they read left to right in every language and must not be "corrected". */
internal val CodeKeyboard = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii)
internal val LeftToRight = TextStyle(textDirection = TextDirection.Ltr)

// White initials are readable on all of them.
private val AvatarColors = listOf(
    Color(0xFFA84A0C), Color(0xFF006A62), Color(0xFF3E6B1F), Color(0xFF5A4B9A), Color(0xFF9B3A5A), Color(0xFF2C5F8F),
)

/** The person's picture, or their initial on a colour that stays the same for [id]. */
@Composable
internal fun AvatarImage(avatar: Avatar?, name: String, id: String, size: Dp) {
    val bitmap = remember(avatar) { avatar?.decode()?.asImageBitmap() }
    // The name is always written next to it, so screen readers skip the picture.
    val modifier = Modifier.size(size).clip(CircleShape).clearAndSetSemantics {}
    if (bitmap != null) {
        Image(bitmap, null, modifier, contentScale = ContentScale.Crop)
        return
    }
    Box(modifier.background(AvatarColors[id.take(4).toInt(16) % AvatarColors.size]), Alignment.Center) {
        val first = if (name.isEmpty()) "" else name.substring(0, name.offsetByCodePoints(0, 1))
        Text(first.uppercase(), color = Color.White, fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun SmallIcon(@DrawableRes icon: Int, description: String? = null) = Icon(painterResource(icon), description)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BackTopBar(
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
    title: @Composable () -> Unit,
) = TopAppBar(
    title = title,
    navigationIcon = {
        if (onBack != null) IconButton(onBack) { SmallIcon(R.drawable.ic_back, stringResource(R.string.back)) }
    },
    actions = actions,
)

@Composable
internal fun ScrollingPage(
    title: String,
    onBack: (() -> Unit)?,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) = Scaffold(
    topBar = { BackTopBar(onBack) { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
    bottomBar = bottomBar,
) { padding ->
    Column(
        Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

/** Groups what belongs together. */
@Composable
internal fun Section(title: String? = null, content: @Composable ColumnScope.() -> Unit) = Card(
    Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (title != null) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        content()
    }
}

@Composable
internal fun MenuRow(@DrawableRes icon: Int, title: String, subtitle: String, onClick: () -> Unit) = Card(
    onClick,
    Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
) {
    Row(
        Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(painterResource(R.drawable.ic_next), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun SwitchRow(
    title: String,
    description: String,
    status: String? = null,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) = Row(
    Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f).padding(end = 16.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (status != null) {
            Text(status, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        }
    }
    Switch(checked, onCheckedChange = null)
}

@Composable
internal fun Detail(label: String, value: String) = Column {
    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    SelectionContainer { Text(value, fontFamily = FontFamily.Monospace, style = LocalTextStyle.current.merge(LeftToRight)) }
}

/** Addresses with the name of their network. */
@Composable
internal fun AddressList(addresses: List<TransportAddress>) =
    addresses.forEach { Detail(transportName(it.scheme), it.value) }

/** Tor first, because it is the one to recommend, then from far to near. */
internal fun List<Transport>.forDisplay() = asReversed().sortedBy { it.scheme != "tor" }

@Composable
internal fun transportName(scheme: String) = stringResource(
    when (scheme) {
        "tor" -> R.string.transport_tor
        "i2p" -> R.string.transport_i2p
        "lan" -> R.string.transport_lan
        "bt" -> R.string.transport_bt
        else -> R.string.transport_ip
    },
)

@Composable
internal fun transportStatus(state: TransportState) = when (state) {
    TransportState.Stopped -> stringResource(R.string.status_off)
    is TransportState.Starting -> stringResource(R.string.status_connecting, state.percent)
    TransportState.NoNetwork -> stringResource(R.string.status_no_network)
    TransportState.Ready -> stringResource(R.string.status_ready)
    TransportState.Blocked -> stringResource(R.string.status_blocked)
    TransportState.Unsupported -> stringResource(R.string.status_unsupported)
    is TransportState.Failed -> stringResource(R.string.status_failed, state.reason)
}
