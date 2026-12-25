package id.web.ilham.tvlauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// Azure design system, dark palette.
private val Surface = Color(0xFF141B23)
private val Outline = Color(0xFF26313D)
private val TextMain = Color(0xFFEAF0F6)
private val TextSoft = Color(0xFF9DAAB8)
private val Accent = Color(0xFF5AA3F6)
private val Panel = Surface.copy(alpha = 0.82f)
private val prayerColors = listOf(Color(0xFFEAF0F6), Color(0xFFF8BA4F), Color(0xFFF2A98B), Color(0xFF45D6D6), Color(0xFFA9A6E8))

private const val COLUMNS = 6

@Composable
private fun Label(text: String, size: TextUnit, color: Color = TextMain, weight: FontWeight = FontWeight.Normal, modifier: Modifier = Modifier, spacing: TextUnit = 0.sp) {
    BasicText(text, modifier, TextStyle(color = color, fontSize = size, fontWeight = weight, letterSpacing = spacing), maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
fun Launcher(prefs: Prefs, apps: List<App>, resumes: Int, homePresses: Int) {
    var city by remember { mutableStateOf(prefs.city) }
    var fixedSky by remember { mutableIntStateOf(prefs.sky) }
    var subuhAngle by remember { mutableIntStateOf(prefs.subuhAngle) }
    var ayah by remember { mutableStateOf<Ayah?>(null) }
    var favourites by remember { mutableStateOf(prefs.favourites) }
    var drawerOpen by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<App?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var weather by remember { mutableStateOf<Weather?>(null) }
    val context = LocalContext.current

    LaunchedEffect(resumes) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000L * (60 - now.second))
        }
    }
    LaunchedEffect(city, resumes) {
        while (true) {
            val result = withContext(Dispatchers.IO) { OpenMeteo.weather(city) }
            if (result != null) weather = result
            delay(if (result == null) 60_000L else 30 * 60_000L)
        }
    }

    val today = now.toLocalDate()
    LaunchedEffect(today, resumes) {
        while (true) {
            val result = withContext(Dispatchers.IO) { Ayahs.load(context.applicationContext, today) }
            if (result != null) {
                ayah = result
                break
            }
            delay(60_000L)
        }
    }
    val offset = ZoneId.systemDefault().rules.getOffset(now).totalSeconds / 3600.0
    val todayTimes = remember(today, city, subuhAngle) {
        PrayerTimes.of(today, city.latitude, city.longitude, offset, subuhAngle.toDouble(), city.elevation)
    }
    val sky = Sky.entries.getOrNull(fixedSky) ?: Sky.at(now.toLocalTime(), todayTimes)

    val byName = remember(apps) { apps.associateBy { it.packageName } }
    val chosen = favourites ?: Apps.defaultFavourites(apps)
    val dock = chosen.mapNotNull { byName[it] }
    val others = apps.filter { it.packageName !in chosen }

    fun saveFavourites(value: List<String>) {
        favourites = value
        prefs.favourites = value
    }

    val first = remember { FocusRequester() }
    val list = rememberLazyListState()
    LaunchedEffect(homePresses, apps.isEmpty()) {
        drawerOpen = false
        menuFor = null
        settingsOpen = false
        list.scrollToItem(0)
        delay(50)
        runCatching { first.requestFocus() }
    }
    // Closing the drawer puts the focus back on its tile.
    var drawerWasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(drawerOpen) {
        if (!drawerOpen && drawerWasOpen) {
            list.scrollToItem(0)
            delay(100)
            runCatching { first.requestFocus() }
        }
        drawerWasOpen = drawerOpen
    }
    // Home has nowhere to go back to.
    BackHandler { drawerOpen = false }

    Box(Modifier.fillMaxSize()) {
        Wallpaper(sky)
        if (drawerOpen) {
            Drawer(apps, onOpen = { context.open(it.intent) }, onMenu = { menuFor = it })
        } else {
            LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    Box(Modifier.fillMaxWidth().height(377.dp)) {
                        Header(now, city, weather, subuhAngle)
                        ayah?.let { AyahCard(it, Modifier.align(Alignment.TopEnd).padding(top = 122.dp, end = 57.dp)) }
                        Row(
                            Modifier.align(Alignment.TopEnd).padding(top = 51.dp, end = 57.dp)
                                .clip(RoundedCornerShape(25.dp)).background(Surface.copy(alpha = 0.45f))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(25.dp)).padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            IconButton(Icons.Wifi, stringResource(R.string.wifi)) { context.open(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                            IconButton(Icons.Picture, stringResource(R.string.wallpaper)) {
                                // Automatic, then each sky in turn.
                                fixedSky = if (fixedSky + 1 >= Sky.entries.size) -1 else fixedSky + 1
                                prefs.sky = fixedSky
                                val name = if (fixedSky < 0) R.string.sky_auto else skyNames[fixedSky]
                                Toast.makeText(context, name, Toast.LENGTH_SHORT).show()
                            }
                            IconButton(Icons.Gear, stringResource(R.string.settings)) { settingsOpen = true }
                        }
                    }
                }
                item {
                    Row(
                        Modifier.padding(start = 57.dp).clip(RoundedCornerShape(36.dp)).background(Color.Black.copy(alpha = 0.25f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(36.dp)).padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(23.dp),
                    ) {
                        DrawerTile(Modifier.focusRequester(first)) { drawerOpen = true }
                        dock.take(COLUMNS - 1).forEach { app -> Tile(app, onOpen = { context.open(app.intent) }, onMenu = { menuFor = app }) }
                        repeat(COLUMNS - 1 - dock.take(COLUMNS - 1).size) { Spacer(Modifier.size(115.dp, 64.dp)) }
                    }
                }
                itemsIndexed((dock.drop(COLUMNS - 1) + others).chunked(COLUMNS)) { _, row ->
                    Row(Modifier.padding(start = 71.dp, top = 24.dp), horizontalArrangement = Arrangement.spacedBy(23.dp)) {
                        row.forEach { app -> Tile(app, onOpen = { context.open(app.intent) }, onMenu = { menuFor = app }) }
                    }
                }
            }
        }
    }

    menuFor?.let { app ->
        val index = chosen.indexOf(app.packageName)
        AppMenu(
            app,
            isFavourite = index >= 0,
            onDismiss = { menuFor = null },
            onToggle = { saveFavourites(if (index >= 0) chosen - app.packageName else chosen + app.packageName) },
            onMove = { step ->
                if (index >= 0 && index + step in chosen.indices) {
                    saveFavourites(chosen.toMutableList().apply { add(index + step, removeAt(index)) })
                }
            },
            onInfo = { context.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}"))) },
            onUninstall = { context.open(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))) },
        )
    }
    if (settingsOpen) {
        SettingsDialog(
            city, subuhAngle, onDismiss = { settingsOpen = false },
            onSubuh = {
                subuhAngle = it
                prefs.subuhAngle = it
            },
        ) {
            city = it
            prefs.city = it
            weather = null
        }
    }
}

private fun Context.open(intent: Intent) {
    runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
private fun Header(now: LocalDateTime, city: City, weather: Weather?, subuhAngle: Int) {
    val locale = Locale.getDefault()
    val today = now.toLocalDate()
    val offset = ZoneId.systemDefault().rules.getOffset(now).totalSeconds / 3600.0
    fun timesOn(date: LocalDate) = PrayerTimes.of(date, city.latitude, city.longitude, offset, subuhAngle.toDouble(), city.elevation)
    val times = remember(today, city, subuhAngle) { timesOn(today) }
    val upcoming = Prayer.entries.firstOrNull { times.getValue(it).atDate(today) > now }
    val next = upcoming ?: Prayer.SUBUH
    val nextAt = if (upcoming != null) times.getValue(next).atDate(today) else timesOn(today.plusDays(1)).getValue(next).atDate(today.plusDays(1))
    val minutes = ChronoUnit.MINUTES.between(now.truncatedTo(ChronoUnit.MINUTES), nextAt)
    val prayers = stringArrayResource(R.array.prayers)
    val months = stringArrayResource(R.array.hijri_months)
    val hijri = Hijri.of(today)

    Column(Modifier.padding(start = 60.dp, top = 24.dp)) {
        val greeting = when (now.hour) {
            in 4..10 -> R.string.morning
            in 11..14 -> R.string.day
            in 15..17 -> R.string.afternoon
            else -> R.string.night
        }
        Label(stringResource(greeting).uppercase(locale), 12.sp, TextMain.copy(alpha = 0.6f), FontWeight.Medium, spacing = 3.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(now.format(DateTimeFormatter.ofPattern("h:mm", Locale.US)), 50.sp)
            Label(now.format(DateTimeFormatter.ofPattern("a", Locale.US)), 15.sp, modifier = Modifier.padding(start = 6.dp, top = 14.dp))
            Box(Modifier.padding(horizontal = 16.dp).size(1.dp, 28.dp).background(Color.White.copy(alpha = 0.3f)))
            Column {
                val condition = weather?.let { "  •  ${weatherIcon(it.code)} ${it.temperature}°C  ${stringResource(weatherName(it.code))}" } ?: ""
                Label(city.name + condition, 14.sp)
                Label(
                    now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)).uppercase(locale),
                    14.sp, TextMain.copy(alpha = 0.65f), modifier = Modifier.padding(top = 4.dp), spacing = 0.5.sp,
                )
            }
        }
        val label = prayers[next.ordinal] + if (upcoming == null) " " + stringResource(R.string.tomorrow) else ""
        Label(
            "$label  ${stringResource(R.string.countdown, minutes / 60, minutes % 60)}   |   ${hijri.day} ${months[hijri.month - 1]} ${hijri.year} H",
            15.sp, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )

        Column(Modifier.width(373.dp).clip(RoundedCornerShape(8.dp)).background(Panel).border(1.dp, Accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))) {
            Row {
                Prayer.entries.forEach { prayer ->
                    Column(
                        Modifier.weight(1f).background(if (prayer == next) Accent.copy(alpha = 0.3f) else Color.Transparent)
                            .padding(horizontal = 9.dp, vertical = 9.dp),
                    ) {
                        Label(prayers[prayer.ordinal], 11.sp, prayerColors[prayer.ordinal])
                        Label(times.getValue(prayer).format(DateTimeFormatter.ofPattern("HH:mm")), 18.sp, weight = FontWeight.SemiBold)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Outline))
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(55.dp), contentAlignment = Alignment.Center) { Icon(Icons.Calendar, 20.dp) }
                val formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", locale)
                listOf(Triple(R.string.ramadan, 9, 1), Triple(R.string.fitr, 10, 1), Triple(R.string.adha, 12, 10)).forEach { (name, month, day) ->
                    val date = Hijri.next(today, month, day)
                    Box(Modifier.size(1.dp, 34.dp).background(Outline))
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        Label(stringResource(name), 11.sp)
                        Label(stringResource(R.string.days_left, ChronoUnit.DAYS.between(today, date)), 11.sp, weight = FontWeight.Bold)
                        Label(date.format(formatter), 9.sp, TextSoft)
                    }
                }
            }
        }
        Label(stringResource(if (hijri.official) R.string.source else R.string.source_estimate), 8.sp, modifier = Modifier.padding(top = 5.dp))
    }
}

private val skyNames = listOf(R.string.sky_dawn, R.string.sky_morning, R.string.sky_day, R.string.sky_sunset, R.string.sky_night)

@Composable
private fun AyahCard(ayah: Ayah, modifier: Modifier) {
    Column(
        modifier.width(400.dp).clip(RoundedCornerShape(12.dp)).background(Surface.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp)).padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Label(stringResource(R.string.ayah_of_day).uppercase(Locale.getDefault()), 10.sp, Accent, FontWeight.SemiBold, spacing = 2.sp)
        // Verses are never cut off: longer ones get smaller type.
        val long = ayah.arabic.length > 110
        BasicText(
            ayah.arabic, Modifier.fillMaxWidth().padding(top = 8.dp),
            TextStyle(color = TextMain, fontSize = if (long) 17.sp else 21.sp, textAlign = TextAlign.Right, textDirection = TextDirection.Rtl),
        )
        BasicText(
            ayah.translation, Modifier.padding(top = 8.dp),
            TextStyle(color = TextMain, fontSize = if (ayah.translation.length > 140) 11.sp else 13.sp),
        )
        Label("QS. ${ayah.surah} ${ayah.reference}", 10.sp, TextSoft, modifier = Modifier.padding(top = 8.dp))
    }
}

/** Common focus behaviour: the focused item grows and gets a white ring. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Focusable(modifier: Modifier, corner: Dp, onClick: () -> Unit, onLongClick: (() -> Unit)? = null, content: @Composable BoxScope.(Boolean) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(corner)
    Box(
        modifier.onFocusChanged { focused = it.isFocused }.scale(if (focused) 1.1f else 1f).clip(shape)
            .border(2.dp, if (focused) Color.White else Color.Transparent, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) { content(focused) }
}

@Composable
private fun Tile(app: App, onOpen: () -> Unit, onMenu: () -> Unit) {
    Focusable(Modifier.size(115.dp, 64.dp).semantics { contentDescription = app.label }, 8.dp, onOpen, onMenu) {
        if (app.isBanner) {
            Image(app.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Row(Modifier.fillMaxSize().background(Surface).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(app.image, null, Modifier.size(32.dp))
                BasicText(app.label, Modifier.padding(start = 6.dp), TextStyle(TextMain, 11.sp, FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun DrawerTile(modifier: Modifier, onClick: () -> Unit) {
    Focusable(modifier.size(115.dp, 64.dp), 8.dp, onClick) {
        Row(
            Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Surface, Color(0xFF213349), Color(0xFF0F60BD)))),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Grid, 30.dp)
            Label(stringResource(R.string.drawer), 13.sp, weight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun Drawer(apps: List<App>, onOpen: (App) -> Unit, onMenu: (App) -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(apps.isEmpty()) {
        delay(50)
        runCatching { first.requestFocus() }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF0C1117).copy(alpha = 0.92f)).padding(start = 71.dp, top = 30.dp)) {
        Label(stringResource(R.string.all_apps), 22.sp, weight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 12.dp))
        LazyVerticalGrid(
            GridCells.Fixed(COLUMNS),
            Modifier.width((115 * COLUMNS + 23 * (COLUMNS - 1) + 24).dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(23.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            itemsIndexed(apps) { index, app ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(if (index == 0) Modifier.focusRequester(first) else Modifier) { Tile(app, { onOpen(app) }, { onMenu(app) }) }
                    Label(app.label, 10.sp, TextSoft, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun DialogBox(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismiss) {
        Column(Modifier.width(300.dp).clip(RoundedCornerShape(16.dp)).background(Surface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Label(title, 16.sp, weight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
            content()
        }
    }
}

@Composable
private fun MenuItem(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Focusable(modifier.fillMaxWidth(), 8.dp, onClick) { focused ->
        Label(text, 13.sp, if (focused) Color.White else TextMain, modifier = Modifier.fillMaxWidth().background(if (focused) Accent.copy(alpha = 0.35f) else Color.Transparent).padding(horizontal = 14.dp, vertical = 9.dp))
    }
}

@Composable
private fun AppMenu(app: App, isFavourite: Boolean, onDismiss: () -> Unit, onToggle: () -> Unit, onMove: (Int) -> Unit, onInfo: () -> Unit, onUninstall: () -> Unit) {
    val first = remember { FocusRequester() }
    fun run(action: () -> Unit) = { action(); onDismiss() }
    DialogBox(app.label, onDismiss) {
        LaunchedEffect(Unit) { delay(100); runCatching { first.requestFocus() } }
        MenuItem(stringResource(if (isFavourite) R.string.unpin else R.string.pin), Modifier.focusRequester(first), run(onToggle))
        if (isFavourite) {
            MenuItem(stringResource(R.string.move_left), onClick = run { onMove(-1) })
            MenuItem(stringResource(R.string.move_right), onClick = run { onMove(1) })
        }
        MenuItem(stringResource(R.string.app_info), onClick = run(onInfo))
        MenuItem(stringResource(R.string.uninstall), onClick = run(onUninstall))
    }
}

@Composable
private fun SettingsDialog(city: City, subuhAngle: Int, onDismiss: () -> Unit, onSubuh: (Int) -> Unit, onCity: (City) -> Unit) {
    var name by remember { mutableStateOf(city.name) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    fun search() {
        scope.launch {
            val found = withContext(Dispatchers.IO) { OpenMeteo.find(name.trim()) }
            if (found == null) {
                failed = true
            } else {
                onCity(found)
                onDismiss()
            }
        }
    }
    val firstItem = remember { FocusRequester() }
    DialogBox(stringResource(R.string.settings), onDismiss) {
        LaunchedEffect(Unit) { delay(100); runCatching { firstItem.requestFocus() } }
        Label(stringResource(R.string.city), 11.sp, TextSoft)
        var focused by remember { mutableStateOf(false) }
        BasicTextField(
            name, { name = it; failed = false },
            Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.clip(RoundedCornerShape(8.dp)).background(Color(0xFF1C2530))
                .border(1.dp, if (focused) Accent else Outline, RoundedCornerShape(8.dp)).padding(12.dp),
            singleLine = true,
            textStyle = TextStyle(TextMain, 14.sp),
            cursorBrush = SolidColor(Accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { search() }),
        )
        if (failed) Label(stringResource(R.string.city_not_found), 11.sp, Color(0xFFF85A4F))
        MenuItem(stringResource(R.string.save_city), Modifier.focusRequester(firstItem)) { search() }
        MenuItem(stringResource(if (subuhAngle == 20) R.string.subuh_kemenag else R.string.subuh_muhammadiyah)) {
            onSubuh(if (subuhAngle == 20) 18 else 20)
        }
        MenuItem(stringResource(R.string.default_launcher)) { context.open(Intent(Settings.ACTION_HOME_SETTINGS)) }
        MenuItem(stringResource(R.string.system_settings)) { context.open(Intent(Settings.ACTION_SETTINGS)) }
    }
}

private fun weatherIcon(code: Int) = when (code) {
    0 -> "☀️"
    1, 2 -> "⛅"
    3 -> "☁️"
    45, 48 -> "🌫️"
    95, 96, 99 -> "⛈️"
    else -> "🌧️"
}

private fun weatherName(code: Int) = when (code) {
    0 -> R.string.clear
    1, 2 -> R.string.partly_cloudy
    3 -> R.string.cloudy
    45, 48 -> R.string.fog
    51, 53, 55, 56, 57 -> R.string.drizzle
    95, 96, 99 -> R.string.storm
    else -> R.string.rain
}
