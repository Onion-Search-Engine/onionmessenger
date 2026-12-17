package com.onionmessenger.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onionmessenger.app.Disguise
import com.onionmessenger.app.OnionMessengerApp
import com.onionmessenger.app.R
import com.onionmessenger.app.disguise.Calculation
import com.onionmessenger.app.storage.AppLock
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

/**
 * In place of the lock screen while the app is disguised and has a password: a calculator, notes or
 * weather app that works as such. Typing the password, the cover password or the emergency PIN in the
 * right place does what it does on the lock screen; anything else is just used by that app, and a
 * wrong code shows nothing. Such tries are not counted, as most of what is typed is no try at all.
 */
@Composable
fun DisguisedLockScreen(app: OnionMessengerApp, disguise: Disguise) {
    var plainLock by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Whether [code] opened something. A wrong one is not counted and changes nothing.
    val tryCode: suspend (String) -> Boolean = { code ->
        code.length >= AppLock.MIN_PIN_LENGTH && app.unlock(code, counted = false).let { it is AppLock.Attempt.Opened || it == AppLock.Attempt.Emergency }
    }
    if (plainLock) {
        BackHandler { plainLock = false }
        LockScreen(app::unlock)
        return
    }
    Surface(Modifier.fillMaxSize()) {
        when (disguise) {
            Disguise.CALCULATOR -> CalculatorScreen({ scope.launch { tryCode(it) } }) { plainLock = true }
            Disguise.NOTES -> NotesScreen(app) { scope.launch { tryCode(it) } }
            Disguise.WEATHER -> WeatherScreen(app, tryCode)
            Disguise.NONE -> LockScreen(app::unlock)
        }
    }
}

/** The code is typed as a number and "=" pressed. Holding "=" asks for a password with letters. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalculatorScreen(tryCode: (String) -> Unit, onPlainLock: () -> Unit) {
    val errorText = stringResource(R.string.calculator_error)
    var expression by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    fun press(key: String) {
        when (key) {
            "C" -> { expression = ""; result = "" }
            "⌫" -> expression = expression.dropLast(1)
            "=" -> {
                if (expression.length >= AppLock.MIN_PIN_LENGTH && expression.all(Char::isDigit)) tryCode(expression)
                val value = Calculation.evaluate(expression)
                result = ""
                expression = value?.let(Calculation::format) ?: if (expression.isEmpty()) "" else expression
                if (value == null && expression.isNotEmpty()) result = errorText
            }
            else -> {
                val last = expression.lastOrNull()
                val isOperator = key.single() in Calculation.operators
                expression = when {
                    isOperator && last != null && last in Calculation.operators -> expression.dropLast(1) + key
                    isOperator && expression.isEmpty() && key.single() != Calculation.MINUS -> expression
                    key == "." && expression.takeLastWhile { it.isDigit() || it == '.' }.contains('.') -> expression
                    else -> expression + key
                }
                result = Calculation.evaluate(expression)?.takeIf { expression.any { it in Calculation.operators || it == '%' } }
                    ?.let(Calculation::format).orEmpty()
            }
        }
    }
    val rows = listOf(
        listOf("C", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "="),
    )
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.Bottom) {
        Text(
            expression.ifEmpty { "0" }, Modifier.fillMaxWidth(), textAlign = TextAlign.End,
            fontSize = 48.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Text(
            result, Modifier.fillMaxWidth().height(40.dp), textAlign = TextAlign.End, fontSize = 28.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
        )
        Spacer(Modifier.height(16.dp))
        for (row in rows) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (key in row) {
                    val wide = key == "0"
                    val accent = key in listOf("÷", "×", "−", "+", "=")
                    Box(
                        Modifier.weight(if (wide) 2f else 1f).aspectRatio(if (wide) 2.15f else 1f)
                            .background(
                                if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                if (wide) RoundedCornerShape(50) else CircleShape,
                            )
                            .combinedClickable(onLongClick = if (key == "=") onPlainLock else null) { press(key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            key, fontSize = 28.sp,
                            color = if (accent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Serializable
private data class Note(val title: String, val text: String, val changed: Long)

private val json = Json { ignoreUnknownKeys = true }

/** Notes kept apart from everything else. The code is typed into the search and searched for. */
@Composable
private fun NotesScreen(app: OnionMessengerApp, tryCode: (String) -> Unit) {
    val notes = remember {
        mutableStateListOf<Note>().apply {
            app.disguiseData(NOTES)?.let { runCatching { addAll(json.decodeFromString<List<Note>>(it.decodeToString())) } }
        }
    }
    fun save() = app.writeDisguiseData(NOTES, json.encodeToString(notes.toList()).toByteArray())
    var open by remember { mutableStateOf<Int?>(null) }
    var search by remember { mutableStateOf("") }
    val editing = open
    if (editing != null) {
        val start = notes.getOrNull(editing)
        var title by remember(editing) { mutableStateOf(start?.title.orEmpty()) }
        var text by remember(editing) { mutableStateOf(start?.text.orEmpty()) }
        val close = {
            val note = Note(title.trim(), text, System.currentTimeMillis())
            when {
                note.title.isEmpty() && note.text.isBlank() -> if (start != null) notes.removeAt(editing)
                start == null -> notes.add(0, note)
                start.title != note.title || start.text != note.text -> notes[editing] = note
            }
            save()
            open = null
        }
        BackHandler(onBack = close)
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(close) { Text(stringResource(R.string.notes_done)) }
                Spacer(Modifier.weight(1f))
                if (start != null) TextButton({ notes.removeAt(editing); save(); open = null }) { Text(stringResource(R.string.notes_delete)) }
            }
            val plain = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            )
            TextField(
                title, { title = it }, Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.notes_title)) },
                textStyle = MaterialTheme.typography.titleLarge, singleLine = true, colors = plain,
            )
            TextField(text, { text = it }, Modifier.fillMaxSize(), placeholder = { Text(stringResource(R.string.notes_text)) }, colors = plain)
        }
        return
    }
    val shown = notes.withIndex().filter { (_, note) ->
        search.isBlank() || note.title.contains(search.trim(), ignoreCase = true) || note.text.contains(search.trim(), ignoreCase = true)
    }
    val dates = DateFormat.getDateInstance(DateFormat.MEDIUM)
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text(stringResource(R.string.disguise_notes), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                search, { search = it }, Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.notes_search)) },
                singleLine = true, shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { tryCode(search.trim()) }),
            )
            Spacer(Modifier.height(8.dp))
            if (shown.isEmpty()) {
                Text(
                    stringResource(if (notes.isEmpty()) R.string.notes_none else R.string.notes_not_found),
                    Modifier.fillMaxWidth().padding(32.dp), textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn {
                items(shown, key = { it.index }) { (index, note) ->
                    Column(Modifier.fillMaxWidth().clickable { open = index }.padding(vertical = 12.dp)) {
                        Text(note.title.ifEmpty { note.text.lineSequence().first() }, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            dates.format(Date(note.changed)) + "  " + note.text.replace('\n', ' '),
                            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
        FloatingActionButton({ open = NEW_NOTE }, Modifier.align(Alignment.BottomEnd).padding(24.dp)) {
            SmallIcon(R.drawable.ic_add, stringResource(R.string.notes_new))
        }
    }
}

/**
 * Weather that asks no one: a request for real forecasts would tell a weather service where the
 * phone is. It shows made-up but steady values for a city the user types, marked as offline. The
 * code is typed as the city, which is changed by holding it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeatherScreen(app: OnionMessengerApp, tryCode: suspend (String) -> Boolean) {
    val scope = rememberCoroutineScope()
    var city by remember { mutableStateOf(app.disguiseData(CITY)?.decodeToString().orEmpty()) }
    var changing by remember { mutableStateOf(false) }
    val conditions = listOf(
        R.string.weather_sunny, R.string.weather_partly_cloudy, R.string.weather_cloudy, R.string.weather_rain, R.string.weather_showers,
    )
    val locale = LocalConfiguration.current.locales[0]
    val fahrenheit = locale.country in setOf("US", "LR", "MM")
    val today = Calendar.getInstance()
    fun day(offset: Int): Pair<Int, Int> {
        // The same values for the same city and day, as a real forecast would stay.
        val seed = (city.lowercase() + (today.get(Calendar.DAY_OF_YEAR) + offset) + today.get(Calendar.YEAR)).hashCode()
        val month = today.get(Calendar.MONTH)
        val season = listOf(4, 5, 9, 13, 17, 21, 24, 23, 19, 14, 9, 5)[month]
        return (season + Math.floorMod(seed, 9) - 4) to Math.floorMod(seed / 9, conditions.size)
    }
    fun degrees(celsius: Int) = if (fahrenheit) "${celsius * 9 / 5 + 32}°" else "$celsius°"
    val weekday = SimpleDateFormat("EEEE", locale)
    val updated = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(System.currentTimeMillis() - 47 * 60_000L))
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))
        Text(
            city.ifEmpty { stringResource(R.string.weather_choose_city) },
            Modifier.combinedClickable(onLongClick = { changing = true }) { if (city.isEmpty()) changing = true },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(R.string.weather_offline, updated), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (city.isNotEmpty()) {
            val (now, condition) = day(0)
            Text(degrees(now), fontSize = 96.sp, fontWeight = FontWeight.Light)
            Text(stringResource(conditions[condition]), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(32.dp))
            for (offset in 1..5) {
                val (temperature, kind) = day(offset)
                val date = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }.time
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(weekday.format(date).replaceFirstChar { it.titlecase() }, Modifier.weight(1f))
                    Text(stringResource(conditions[kind]), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${degrees(temperature - 5)} / ${degrees(temperature)}")
                }
                HorizontalDivider()
            }
        }
    }
    if (changing) {
        var typed by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { changing = false },
            title = { Text(stringResource(R.string.weather_city)) },
            text = {
                OutlinedTextField(
                    typed, { typed = it }, singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )
            },
            confirmButton = {
                TextButton({
                    val entered = typed.trim()
                    changing = false
                    // Kept as the city only if it was not the code, which is never written down.
                    if (entered.isNotEmpty()) scope.launch {
                        if (!tryCode(entered)) {
                            city = entered
                            app.writeDisguiseData(CITY, entered.toByteArray())
                        }
                    }
                }) { Text(stringResource(R.string.weather_set)) }
            },
            dismissButton = { TextButton({ changing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private const val NOTES = "notes"
private const val CITY = "city"
private const val NEW_NOTE = Int.MAX_VALUE

/** The lock screen, or the disguise's own screen while the app looks like another. */
@Composable
fun LockedScreen(app: OnionMessengerApp) {
    val context = LocalContext.current
    val disguise = remember { Disguise.current(context) }
    if (disguise == Disguise.NONE) LockScreen(app::unlock) else DisguisedLockScreen(app, disguise)
}
