package id.web.ilham.tvlauncher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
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
import java.time.LocalTime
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
private const val ORIGINAL_LAUNCHER = "com.google.android.tvlauncher"

/** Keeps text readable where the sun or a pale cloud passes behind it. */
private val textShadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 2f), 6f)

@Composable
private fun Label(text: String, size: TextUnit, color: Color = TextMain, weight: FontWeight = FontWeight.Normal, modifier: Modifier = Modifier, spacing: TextUnit = 0.sp) {
    BasicText(text, modifier, TextStyle(color = color, fontSize = size, fontWeight = weight, letterSpacing = spacing, shadow = textShadow), maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
fun Launcher(prefs: Prefs, apps: List<App>, resumes: Int, homePresses: Int) {
    var city by remember { mutableStateOf(prefs.city) }
    var clock24 by remember { mutableStateOf(prefs.clock24) }
    var takeHome by remember { mutableStateOf(prefs.takeHome) }
    var confirmOriginal by remember { mutableStateOf(false) }
    var permissionsOpen by remember { mutableStateOf(false) }
    var prayersOpen by remember { mutableStateOf(false) }
    var showPrayers by remember { mutableStateOf(prefs.showPrayers) }
    var showHijri by remember { mutableStateOf(prefs.showHijri) }
    var showAyah by remember { mutableStateOf(prefs.showAyah) }
    var shownOpen by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    var prayerOffsets by remember { mutableStateOf(prefs.prayerOffsets) }
    var scene by remember { mutableStateOf(prefs.scene) }
    var picture by remember { mutableStateOf<ImageBitmap?>(null) }
    var scenesOpen by remember { mutableStateOf(false) }
    var picturesOpen by remember { mutableStateOf(false) }
    // Many players stop a moment after they leave the screen, so their card waits until they have stayed.
    var settledResume by remember { mutableIntStateOf(-1) }
    LaunchedEffect(resumes) {
        delay(3_000)
        settledResume = resumes
    }
    // The settings entry to focus, so returning from a submenu lands where it was opened.
    var settingsFocus by remember { mutableIntStateOf(R.string.location_menu) }
    var noticesOpen by remember { mutableStateOf(false) }
    var recentOpen by remember { mutableStateOf(false) }
    var subuhAngle by remember { mutableIntStateOf(prefs.subuhAngle) }
    var ayah by remember { mutableStateOf<Ayah?>(null) }
    var favourites by remember { mutableStateOf(prefs.favourites) }
    var drawerOpen by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<App?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    var locationOpen by remember { mutableStateOf(false) }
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

    LaunchedEffect(Unit) { picture = withContext(Dispatchers.IO) { Pictures.chosen(context.applicationContext) } }

    val today = now.toLocalDate()
    LaunchedEffect(today, resumes, showAyah) {
        if (!showAyah) return@LaunchedEffect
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
    val todayTimes = remember(today, city, subuhAngle, prayerOffsets) {
        PrayerTimes.of(today, city.latitude, city.longitude, offset, subuhAngle.toDouble(), city.elevation, prayerOffsets)
    }
    val sky = DayCycle.at(DayCycle.minuteOf(now.toLocalTime()), todayTimes)

    val byName = remember(apps) { apps.associateBy { it.packageName } }
    val chosen = favourites ?: Apps.defaultFavourites(apps)
    val dock = chosen.mapNotNull { byName[it] }
    
    fun saveFavourites(value: List<String>) {
        favourites = value
        prefs.favourites = value
    }

    // The box's own memory cleaner, which the stock launcher's rocket button opens.
    val boost = remember(resumes) {
        Intent().setClassName("com.yxt.memoryclean", "com.yxt.memoryclean.MainActivity")
            .takeIf { context.packageManager.resolveActivity(it, 0) != null }
    }

    val first = remember { FocusRequester() }
    val dockState = rememberLazyListState()
    // One requester per pinned app, to put the focus back after its menu changes the dock.
    val dockFocus = remember { mutableMapOf<String, FocusRequester>() }
    var focusNext by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(focusNext) {
        val target = focusNext ?: return@LaunchedEffect
        // Item 0 is the drawer tile, which stands for "nothing to the left".
        val index = dock.indexOfFirst { it.packageName == target } + 1
        if (dockState.layoutInfo.visibleItemsInfo.none { it.index == index }) dockState.scrollToItem(index)
        delay(200)
        runCatching { (dockFocus[target] ?: first).requestFocus() }
        focusNext = null
    }
    LaunchedEffect(homePresses, apps.isEmpty()) {
        drawerOpen = false
        menuFor = null
        settingsOpen = false
        locationOpen = false
        permissionsOpen = false
        prayersOpen = false
        shownOpen = false
        aboutOpen = false
        scenesOpen = false
        picturesOpen = false
        confirmOriginal = false
        noticesOpen = false
        recentOpen = false
        dockState.scrollToItem(0)
        delay(50)
        runCatching { first.requestFocus() }
    }
    // Closing the drawer puts the focus back on its tile.
    var drawerWasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(drawerOpen) {
        if (!drawerOpen && drawerWasOpen) {
            dockState.scrollToItem(0)
            delay(100)
            runCatching { first.requestFocus() }
        }
        drawerWasOpen = drawerOpen
    }
    // Home has nowhere to go back to.
    BackHandler { drawerOpen = false }

    Box(Modifier.fillMaxSize()) {
        Wallpaper(sky, conditionOf(weather?.code), Hijri.of(today).day, scene, picture)
        if (drawerOpen) {
            Drawer(apps, onOpen = { context.open(it.intent) }, onMenu = { menuFor = it })
        } else {
            Header(now, city, weather, subuhAngle, prayerOffsets, clock24, showPrayers, showHijri)
            ayah?.takeIf { showAyah }?.let { AyahCard(it, Modifier.align(Alignment.TopEnd).padding(top = 110.dp, end = 57.dp)) }
            val floating = NotificationService.pictureInPicture != null
            val track = NowPlaying.track.takeIf { floating || settledResume == resumes }
            // Sound that no card can control, from an app that kept playing after Home.
            val stray = soundPlaying() && !floating && track?.playing != true && settledResume == resumes
            if (stray) {
                SoundCard(Modifier.padding(start = 60.dp, top = 265.dp)) { recentOpen = true }
            } else if (track != null || floating) {
                val app = track?.let { byName[it.packageName] }
                NowPlayingCard(track, app, floating, Modifier.padding(start = 60.dp, top = 265.dp), onClose = {
                    NowPlaying.end(context)
                    NotificationService.closePictureInPicture()
                }) {
                    if (!NotificationService.expandPictureInPicture() && track != null) {
                        if (runCatching { track.open?.send() != null }.getOrDefault(false).not()) app?.let { context.open(it.intent) }
                    }
                }
            }
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 51.dp, end = 57.dp)
                    .clip(RoundedCornerShape(25.dp)).background(Surface.copy(alpha = 0.45f))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(25.dp)).padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Row {
                    if (NotificationService.pictureInPicture != null) {
                        IconButton(Icons.Pip, stringResource(R.string.pip)) { PipControls.open(context) }
                    }
                    if (boost != null) {
                        IconButton(Icons.Rocket, stringResource(R.string.boost)) { context.open(boost) }
                    }
                    IconButton(Icons.Recent, stringResource(R.string.recent_apps)) { recentOpen = true }
                    Box {
                        IconButton(Icons.Bell, stringResource(R.string.notifications)) { noticesOpen = true }
                        val count = NotificationService.notices.size
                        if (count > 0) {
                            Box(Modifier.align(Alignment.TopEnd).size(16.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFC41508)), contentAlignment = Alignment.Center) {
                                Label(if (count > 9) "9+" else "$count", 8.sp, Color.White, FontWeight.Bold)
                            }
                        }
                    }
                    IconButton(Icons.Gear, stringResource(R.string.settings)) {
                        settingsFocus = R.string.location_menu
                        settingsOpen = true
                    }
                }
            }
            // The dock holds the pinned apps and scrolls when there are more than fit.
            LazyRow(
                state = dockState,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 428.dp).width((100 * COLUMNS + 18 * (COLUMNS - 1) + 26).dp)
                    .clip(RoundedCornerShape(30.dp)).background(Color.Black.copy(alpha = 0.25f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(30.dp))
                    // Left and Right stop at the ends instead of jumping to something above.
                    .focusProperties {
                        onExit = {
                            if (requestedFocusDirection == FocusDirection.Left || requestedFocusDirection == FocusDirection.Right) cancelFocusChange()
                        }
                    }
                    .focusGroup(),
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item { DrawerTile(Modifier.focusRequester(first)) { drawerOpen = true } }
                items(dock, key = { it.packageName }) { app ->
                    val requester = dockFocus.getOrPut(app.packageName) { FocusRequester() }
                    Tile(app, Modifier.focusRequester(requester), 100.dp, onOpen = { context.open(app.intent) }, onMenu = { menuFor = app })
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
            onToggle = {
                if (index >= 0 && !drawerOpen) {
                    val position = dock.indexOfFirst { it.packageName == app.packageName }
                    focusNext = dock.getOrNull(position - 1)?.packageName ?: ""
                }
                saveFavourites(if (index >= 0) chosen - app.packageName else chosen + app.packageName)
            },
            onMove = { step ->
                if (index >= 0 && index + step in chosen.indices) {
                    saveFavourites(chosen.toMutableList().apply { add(index + step, removeAt(index)) })
                    if (!drawerOpen) focusNext = app.packageName
                }
            },
            onInfo = { context.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}"))) },
            onUninstall = { context.open(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))) },
        )
    }
    if (settingsOpen) {
        SettingsDialog(
            city, scene, takeHome, clock24, settingsFocus, onDismiss = { settingsOpen = false },
            onClock24 = {
                clock24 = it
                prefs.clock24 = it
            },
            onTakeHome = { take ->
                if (take) {
                    takeHome = true
                    prefs.takeHome = true
                } else {
                    // Easy to pick by mistake and it looks like Home broke, so ask first.
                    settingsOpen = false
                    settingsFocus = R.string.use_original
                    confirmOriginal = true
                }
            },
            onLocation = {
                settingsOpen = false
                settingsFocus = R.string.location_menu
                locationOpen = true
            },
            onPrayers = {
                settingsOpen = false
                settingsFocus = R.string.prayer_times
                prayersOpen = true
            },
            onShown = {
                settingsOpen = false
                settingsFocus = R.string.show_on_home
                shownOpen = true
            },
            onAbout = {
                settingsOpen = false
                settingsFocus = R.string.about
                aboutOpen = true
            },
            onWallpaper = {
                settingsOpen = false
                settingsFocus = R.string.wallpaper
                scenesOpen = true
            },
            onPermissions = {
                settingsOpen = false
                settingsFocus = R.string.permissions
                permissionsOpen = true
            },
        )
    }
    if (prayersOpen) {
        PrayerDialog(
            subuhAngle, prayerOffsets, todayTimes,
            onSubuh = {
                subuhAngle = it
                prefs.subuhAngle = it
            },
            onOffsets = {
                prayerOffsets = it
                prefs.prayerOffsets = it
            },
        ) {
            prayersOpen = false
            settingsOpen = true
        }
    }
    if (shownOpen) {
        val back = {
            shownOpen = false
            settingsOpen = true
        }
        ShownDialog(
            showPrayers, showHijri, showAyah,
            onPrayers = { showPrayers = it; prefs.showPrayers = it },
            onHijri = { showHijri = it; prefs.showHijri = it },
            onAyah = { showAyah = it; prefs.showAyah = it },
            onDismiss = back,
        )
    }
    if (aboutOpen) {
        AboutDialog {
            aboutOpen = false
            settingsOpen = true
        }
    }
    if (locationOpen) {
        // Back returns to the settings menu; choosing a place closes it.
        LocationDialog(
            city,
            onDismiss = {
                locationOpen = false
                settingsOpen = true
            },
        ) {
            city = it
            prefs.city = it
            weather = null
            locationOpen = false
        }
    }
    if (permissionsOpen) {
        PermissionsDialog {
            permissionsOpen = false
            settingsOpen = true
        }
    }
    if (scenesOpen) {
        SceneDialog(
            scene,
            onDismiss = {
                scenesOpen = false
                settingsOpen = true
            },
        ) { chosen ->
            scenesOpen = false
            if (chosen == Scene.PICTURE) {
                picturesOpen = true
            } else {
                scene = chosen
                prefs.scene = chosen
            }
        }
    }
    if (picturesOpen) {
        PictureDialog(
            onDismiss = {
                picturesOpen = false
                scenesOpen = true
            },
        ) {
            picturesOpen = false
            picture = it
            scene = Scene.PICTURE
            prefs.scene = Scene.PICTURE
        }
    }
    if (noticesOpen) NoticesDialog { noticesOpen = false }
    if (recentOpen) {
        RecentDialog(
            apps,
            onDismiss = { recentOpen = false },
            onOpen = {
                recentOpen = false
                context.open(it.intent)
            },
            onInfo = {
                recentOpen = false
                context.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${it.packageName}")))
            },
        )
    }
    if (confirmOriginal) {
        // Cancel and Back both return to the settings menu.
        val back = {
            confirmOriginal = false
            settingsOpen = true
        }
        ConfirmOriginalDialog(onDismiss = back) {
            confirmOriginal = false
            takeHome = false
            prefs.takeHome = false
            context.open(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(ORIGINAL_LAUNCHER))
        }
    }
}

private fun Context.open(intent: Intent) {
    runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
private fun Header(now: LocalDateTime, city: City, weather: Weather?, subuhAngle: Int, offsets: Map<Prayer, Int>, clock24: Boolean, showPrayers: Boolean, showHijri: Boolean) {
    val locale = Locale.getDefault()
    val today = now.toLocalDate()
    val offset = ZoneId.systemDefault().rules.getOffset(now).totalSeconds / 3600.0
    fun timesOn(date: LocalDate) = PrayerTimes.of(date, city.latitude, city.longitude, offset, subuhAngle.toDouble(), city.elevation, offsets)
    val times = remember(today, city, subuhAngle, offsets) { timesOn(today) }
    val upcoming = Prayer.entries.firstOrNull { times.getValue(it).atDate(today) > now }
    val next = upcoming ?: Prayer.SUBUH
    val nextAt = if (upcoming != null) times.getValue(next).atDate(today) else timesOn(today.plusDays(1)).getValue(next).atDate(today.plusDays(1))
    val minutes = ChronoUnit.MINUTES.between(now.truncatedTo(ChronoUnit.MINUTES), nextAt)
    val prayers = stringArrayResource(R.array.prayers)
    val months = stringArrayResource(R.array.hijri_months)
    val hijri = Hijri.of(today)

    Column(Modifier.padding(start = 60.dp, top = 18.dp)) {
        val greeting = when (now.hour) {
            in 4..10 -> R.string.morning
            in 11..14 -> R.string.day
            in 15..17 -> R.string.afternoon
            else -> R.string.night
        }
        Label(stringResource(greeting).uppercase(locale), 12.sp, TextMain.copy(alpha = 0.6f), FontWeight.Medium, spacing = 3.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(now.format(DateTimeFormatter.ofPattern(if (clock24) "HH:mm" else "h:mm", Locale.US)), 50.sp)
            if (!clock24) Label(now.format(DateTimeFormatter.ofPattern("a", Locale.US)), 15.sp, modifier = Modifier.padding(start = 6.dp, top = 14.dp))
            Box(Modifier.padding(horizontal = 16.dp).size(1.dp, 28.dp).background(Color.White.copy(alpha = 0.3f)))
            Column {
                val condition = weather?.let { "  •  ${weatherIcon(it.code)} ${it.temperature}°C  ${stringResource(weatherName(it.code))}" } ?: ""
                Label(city.name + condition, 16.sp)
                Label(
                    now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)).uppercase(locale),
                    15.sp, TextMain.copy(alpha = 0.75f), modifier = Modifier.padding(top = 2.dp), spacing = 0.5.sp,
                )
            }
        }
        val label = prayers[next.ordinal] + if (upcoming == null) " " + stringResource(R.string.tomorrow) else ""
        val line = listOfNotNull(
            "$label  ${stringResource(R.string.countdown, minutes / 60, minutes % 60)}".takeIf { showPrayers },
            "${hijri.day} ${months[hijri.month - 1]} ${hijri.year} H".takeIf { showHijri },
        ).joinToString("   |   ")
        if (line.isNotEmpty()) Label(line, 17.sp, modifier = Modifier.padding(bottom = 6.dp))
        if (!showPrayers && !showHijri) return@Column

        Column(Modifier.width(430.dp).clip(RoundedCornerShape(8.dp)).background(Panel).border(1.dp, Accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))) {
            if (showPrayers) {
                Row {
                    Prayer.entries.forEach { prayer ->
                        Column(
                            Modifier.weight(1f).background(if (prayer == next) Accent.copy(alpha = 0.3f) else Color.Transparent)
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                        ) {
                            Label(prayers[prayer.ordinal], 14.sp, prayerColors[prayer.ordinal])
                            Label(times.getValue(prayer).format(DateTimeFormatter.ofPattern("HH:mm")), 22.sp, weight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            if (showPrayers && showHijri) Box(Modifier.fillMaxWidth().height(1.dp).background(Outline))
            if (showHijri) {
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
                    listOf(Triple(R.string.ramadan, 9, 1), Triple(R.string.fitr, 10, 1), Triple(R.string.adha, 12, 10)).forEachIndexed { index, (name, month, day) ->
                        val date = Hijri.next(today, month, day)
                        if (index > 0) Box(Modifier.size(1.dp, 50.dp).background(Outline))
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Label(stringResource(name), 15.sp)
                            Label(stringResource(R.string.days_left, ChronoUnit.DAYS.between(today, date)), 17.sp, weight = FontWeight.Bold)
                            Label(date.format(formatter), 13.sp, TextSoft)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AyahCard(ayah: Ayah, modifier: Modifier) {
    Column(
        modifier.width(398.dp).clip(RoundedCornerShape(12.dp)).background(Surface.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp)).padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Label(stringResource(R.string.ayah_of_day).uppercase(Locale.getDefault()), 13.sp, Accent, FontWeight.SemiBold, spacing = 2.sp)
        // Verses are never cut off: longer ones get smaller type.
        val long = ayah.arabic.length > 110
        BasicText(
            ayah.arabic, Modifier.fillMaxWidth().padding(top = 8.dp),
            TextStyle(color = TextMain, fontSize = if (long) 22.sp else 27.sp, textAlign = TextAlign.Right, textDirection = TextDirection.Rtl),
        )
        BasicText(
            ayah.translation, Modifier.padding(top = 8.dp),
            TextStyle(color = TextMain, fontSize = if (ayah.translation.length > 150) 15.sp else 17.sp),
        )
        Label("QS. ${ayah.surah} ${ayah.reference}", 13.sp, TextSoft, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun CardButton(text: String, onClick: () -> Unit) {
    Focusable(Modifier.height(28.dp), 8.dp, onClick) { focused ->
        Box(
            Modifier.fillMaxHeight().background(if (focused) Color.White else Color.White.copy(alpha = 0.14f)).padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(text, style = TextStyle(if (focused) Color(0xFF0C1117) else Color.White, 12.sp))
        }
    }
}

@Composable
private fun NowPlayingCard(track: Track?, app: App?, floating: Boolean, modifier: Modifier, onClose: () -> Unit, onOpen: () -> Unit) {
    val context = LocalContext.current
    val title = track?.title?.ifEmpty { null } ?: app?.label ?: NotificationService.pictureInPictureTitle ?: stringResource(R.string.pip)
    val detail = if (track == null) stringResource(R.string.pip_window) else track.artist.ifEmpty { app?.label.orEmpty() }
    Row(
        modifier.width(430.dp).height(if (track == null) 80.dp else 112.dp).clip(RoundedCornerShape(12.dp)).background(Panel).padding(7.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Cover art when the player publishes some.
        track?.art?.let { Image(it, null, Modifier.size(98.dp), contentScale = ContentScale.Crop) }
        Column(Modifier.weight(1f)) {
            Label(title, 14.sp, weight = FontWeight.SemiBold)
            Label(detail, 12.sp, TextSoft)
            Spacer(Modifier.weight(1f))
            if (track != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(Icons.Previous, stringResource(R.string.previous), 28.dp) { NowPlaying.previous() }
                    IconButton(if (track.playing) Icons.Pause else Icons.Play, stringResource(R.string.play_pause), 28.dp) { NowPlaying.toggle() }
                    IconButton(Icons.Next, stringResource(R.string.next), 28.dp) { NowPlaying.next() }
                }
                Spacer(Modifier.height(4.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CardButton(stringResource(R.string.full_screen), onOpen)
                if (floating) CardButton(stringResource(R.string.detail)) { PipControls.open(context) }
                CardButton(stringResource(R.string.close), onClose)
            }
        }
    }
}

/** Stands where the now playing card would, when something is audible but offers no controls. */
@Composable
private fun SoundCard(modifier: Modifier, onRecent: () -> Unit) {
    Column(modifier.width(430.dp).clip(RoundedCornerShape(12.dp)).background(Panel).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp)) {
        Label("\uD83D\uDD0A  ${stringResource(R.string.sound_playing)}", 14.sp, weight = FontWeight.SemiBold)
        Label(stringResource(R.string.sound_playing_hint), 12.sp, TextSoft, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
        Row { CardButton(stringResource(R.string.recent_apps), onRecent) }
    }
}

/** Common focus behaviour: the focused item grows and gets a white ring. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Focusable(modifier: Modifier, corner: Dp, onClick: () -> Unit, onLongClick: (() -> Unit)? = null, grow: Float = 1.1f, content: @Composable BoxScope.(Boolean) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(corner)
    Box(
        modifier.onFocusChanged { focused = it.isFocused }.scale(if (focused) grow else 1f).clip(shape)
            .border(2.dp, if (focused) Color.White else Color.Transparent, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) { content(focused) }
}

@Composable
private fun Tile(app: App, modifier: Modifier = Modifier, width: Dp = 115.dp, onOpen: () -> Unit, onMenu: () -> Unit) {
    Focusable(modifier.size(width, width * 9 / 16).semantics { contentDescription = app.label }, 8.dp, onOpen, onMenu) {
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
    Focusable(modifier.size(100.dp, 56.dp), 8.dp, onClick) {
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
                    Box(if (index == 0) Modifier.focusRequester(first) else Modifier) { Tile(app, onOpen = { onOpen(app) }, onMenu = { onMenu(app) }) }
                    Label(app.label, 10.sp, TextSoft, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun DialogBox(title: String, onDismiss: () -> Unit, width: Dp = 300.dp, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismiss) {
        // Set by a fresh press made inside this dialog.
        var armed by remember { mutableStateOf(false) }
        val focus = LocalFocusManager.current
        Column(
            Modifier.width(width).heightIn(max = 500.dp).clip(RoundedCornerShape(16.dp)).background(Surface)
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.DirectionUp || event.key == Key.DirectionDown) {
                        if (event.type == KeyEventType.KeyDown) {
                            val up = event.key == Key.DirectionUp
                            if (!focus.moveFocus(if (up) FocusDirection.Up else FocusDirection.Down)) {
                                val back = if (up) FocusDirection.Down else FocusDirection.Up
                                while (focus.moveFocus(back)) Unit
                            }
                        }
                        return@onPreviewKeyEvent true
                    }
                    val confirm = event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter
                    if (!confirm) return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) armed = true
                    !armed
                }
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Label(title, 16.sp, weight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
            content()
        }
    }
}

@Composable
private fun MenuItem(text: String, modifier: Modifier = Modifier, wrap: Boolean = false, icon: ImageBitmap? = null, onClick: () -> Unit) {
    Focusable(modifier.fillMaxWidth(), 8.dp, onClick, grow = 1f) { focused ->
        Row(
            Modifier.fillMaxWidth().background(if (focused) Accent.copy(alpha = 0.35f) else Color.Transparent).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (icon != null) Image(icon, null, Modifier.size(32.dp))
            BasicText(
                text, Modifier.weight(1f),
                TextStyle(color = if (focused) Color.White else TextMain, fontSize = 13.sp),
                maxLines = if (wrap) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AppMenu(app: App, isFavourite: Boolean, onDismiss: () -> Unit, onToggle: () -> Unit, onMove: (Int) -> Unit, onInfo: () -> Unit, onUninstall: () -> Unit) {
    val first = remember { FocusRequester() }
    fun run(action: () -> Unit) = { action(); onDismiss() }
    DialogBox(app.label, onDismiss) {
        LaunchedEffect(Unit) { delay(100); runCatching { first.requestFocus() } }
        MenuItem(stringResource(if (isFavourite) R.string.unpin else R.string.pin), Modifier.focusRequester(first), onClick = run(onToggle))
        if (isFavourite) {
            MenuItem(stringResource(R.string.move_left), onClick = run { onMove(-1) })
            MenuItem(stringResource(R.string.move_right), onClick = run { onMove(1) })
        }
        MenuItem(stringResource(R.string.app_info), onClick = run(onInfo))
        MenuItem(stringResource(R.string.uninstall), onClick = run(onUninstall))
    }
}

@Composable
private fun SettingsDialog(
    city: City,
    scene: Scene,
    takeHome: Boolean,
    clock24: Boolean,
    focus: Int,
    onDismiss: () -> Unit,
    onClock24: (Boolean) -> Unit,
    onTakeHome: (Boolean) -> Unit,
    onPrayers: () -> Unit,
    onShown: () -> Unit,
    onAbout: () -> Unit,
    onLocation: () -> Unit,
    onWallpaper: () -> Unit,
    onPermissions: () -> Unit,
) {
    val context = LocalContext.current
    val start = remember { FocusRequester() }
    fun entry(id: Int) = if (id == focus) Modifier.focusRequester(start) else Modifier
    DialogBox(stringResource(R.string.settings), onDismiss) {
        LaunchedEffect(Unit) { delay(100); runCatching { start.requestFocus() } }
        MenuItem(stringResource(R.string.location_menu, city.name), entry(R.string.location_menu), onClick = onLocation)
        MenuItem(stringResource(R.string.wallpaper, stringResource(scene.label)), entry(R.string.wallpaper), onClick = onWallpaper)
        MenuItem(stringResource(if (clock24) R.string.clock_24 else R.string.clock_12)) { onClock24(!clock24) }
        MenuItem(stringResource(R.string.prayer_times), entry(R.string.prayer_times), onClick = onPrayers)
        MenuItem(stringResource(R.string.show_on_home), entry(R.string.show_on_home), onClick = onShown)
        MenuItem(stringResource(if (takeHome) R.string.use_original else R.string.use_this), entry(R.string.use_original)) { onTakeHome(!takeHome) }
        MenuItem(stringResource(R.string.permissions), entry(R.string.permissions), onClick = onPermissions)
        MenuItem(stringResource(R.string.system_settings)) { context.open(Intent(Settings.ACTION_SETTINGS)) }
        MenuItem(stringResource(R.string.about), entry(R.string.about), onClick = onAbout)
    }
}

/** Which of the Islamic features appear on the home screen. */
@Composable
private fun ShownDialog(
    prayers: Boolean,
    hijri: Boolean,
    ayah: Boolean,
    onPrayers: (Boolean) -> Unit,
    onHijri: (Boolean) -> Unit,
    onAyah: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val first = remember { FocusRequester() }
    DialogBox(stringResource(R.string.show_on_home), onDismiss) {
        LaunchedEffect(Unit) { delay(100); runCatching { first.requestFocus() } }
        @Composable
        fun toggle(name: Int, on: Boolean, modifier: Modifier = Modifier, change: (Boolean) -> Unit) =
            MenuItem("${if (on) "☑" else "☐"}  ${stringResource(name)}", modifier) { change(!on) }
        toggle(R.string.prayer_times, prayers, Modifier.focusRequester(first), onPrayers)
        toggle(R.string.hijri_calendar, hijri, change = onHijri)
        toggle(R.string.ayah_of_day, ayah, change = onAyah)
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    val close = remember { FocusRequester() }
    DialogBox(stringResource(R.string.about), onDismiss, 440.dp) {
        LaunchedEffect(Unit) { delay(100); runCatching { close.requestFocus() } }
        Label("${stringResource(R.string.app_name)} $version", 15.sp, weight = FontWeight.SemiBold)
        listOf(R.string.about_hijri, R.string.about_prayers, R.string.about_sources).forEach {
            BasicText(stringResource(it), Modifier.padding(top = 8.dp), TextStyle(TextSoft, 12.sp))
        }
        MenuItem(stringResource(R.string.close), Modifier.padding(top = 8.dp).focusRequester(close), onClick = onDismiss)
    }
}

/** Recently opened apps. Choosing one offers to open it, or its system page, where it can be force stopped. */
@Composable
private fun RecentDialog(apps: List<App>, onDismiss: () -> Unit, onOpen: (App) -> Unit, onInfo: (App) -> Unit) {
    val context = LocalContext.current
    val allowed = remember { Recent.allowed(context) }
    var found by remember { mutableStateOf<List<RecentApp>?>(null) }
    var chosen by remember { mutableStateOf<App?>(null) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { found = withContext(Dispatchers.IO) { Recent.load(context.applicationContext, apps) } }
    val app = chosen
    if (app != null) {
        DialogBox(app.label, { chosen = null }) {
            LaunchedEffect(Unit) { delay(100); runCatching { first.requestFocus() } }
            MenuItem(stringResource(R.string.open_app), Modifier.focusRequester(first)) { onOpen(app) }
            MenuItem(stringResource(R.string.force_stop_info)) { onInfo(app) }
        }
        return
    }
    DialogBox(stringResource(R.string.recent_apps), onDismiss, 360.dp) {
        val recent = found
        LaunchedEffect(recent) { delay(100); runCatching { first.requestFocus() } }
        when {
            !allowed -> {
                BasicText(stringResource(R.string.usage_needed), Modifier.padding(bottom = 8.dp), TextStyle(TextSoft, 13.sp))
                MenuItem(stringResource(R.string.usage_access), Modifier.focusRequester(first)) {
                    context.open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    onDismiss()
                }
            }
            recent.isNullOrEmpty() -> {
                BasicText(stringResource(R.string.recent_none), Modifier.padding(bottom = 8.dp), TextStyle(TextSoft, 13.sp))
                MenuItem(stringResource(R.string.close), Modifier.focusRequester(first), onClick = onDismiss)
            }
            else -> recent.forEachIndexed { index, item ->
                val ago = DateUtils.getRelativeTimeSpanString(item.lastUsed, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
                val here = if (index == 0) Modifier.focusRequester(first) else Modifier
                MenuItem("${item.app.label}  ·  $ago", here, icon = item.app.image) { chosen = item.app }
            }
        }
    }
}

private const val MAX_OFFSET = 30

/** The Subuh method and a correction for each prayer. Left and right change the minutes of the chosen row. */
@Composable
private fun PrayerDialog(
    subuhAngle: Int,
    offsets: Map<Prayer, Int>,
    times: Map<Prayer, LocalTime>,
    onSubuh: (Int) -> Unit,
    onOffsets: (Map<Prayer, Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    val first = remember { FocusRequester() }
    val names = stringArrayResource(R.array.prayers)
    DialogBox(stringResource(R.string.prayer_times), onDismiss, 360.dp) {
        LaunchedEffect(Unit) { delay(100); runCatching { first.requestFocus() } }
        MenuItem(stringResource(if (subuhAngle == 20) R.string.subuh_kemenag else R.string.subuh_muhammadiyah), Modifier.focusRequester(first)) {
            onSubuh(if (subuhAngle == 20) 18 else 20)
        }
        BasicText(stringResource(R.string.offset_hint), Modifier.padding(horizontal = 14.dp, vertical = 6.dp), TextStyle(TextSoft, 12.sp))
        Prayer.entries.forEach { prayer ->
            val minutes = offsets[prayer] ?: 0
            fun set(value: Int) = onOffsets(offsets + (prayer to value))
            val keys = Modifier.onPreviewKeyEvent { event ->
                val step = when (event.key) {
                    Key.DirectionLeft -> -1
                    Key.DirectionRight -> 1
                    else -> return@onPreviewKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) set((minutes + step).coerceIn(-MAX_OFFSET, MAX_OFFSET))
                true
            }
            val shown = if (minutes > 0) "+$minutes" else "$minutes"
            val at = times.getValue(prayer).format(DateTimeFormatter.ofPattern("HH:mm"))
            // OK steps upwards too, and starts again from the bottom after the top.
            MenuItem("${names[prayer.ordinal]}  $at     ◀  ${stringResource(R.string.offset_minutes, shown)}  ▶", keys) {
                set(if (minutes >= MAX_OFFSET) -MAX_OFFSET else minutes + 1)
            }
        }
        MenuItem(stringResource(R.string.offset_reset)) { onOffsets(Prayer.entries.associateWith { 0 }) }
    }
}

@Composable
private fun SceneDialog(current: Scene, onDismiss: () -> Unit, onChoose: (Scene) -> Unit) {
    val start = remember { FocusRequester() }
    DialogBox(stringResource(R.string.wallpaper_title), onDismiss) {
        LaunchedEffect(Unit) { delay(100); runCatching { start.requestFocus() } }
        Scene.entries.forEach { scene ->
            val name = stringResource(scene.label)
            MenuItem(if (scene == current) "✓  $name" else name, if (scene == current) Modifier.focusRequester(start) else Modifier) { onChoose(scene) }
        }
    }
}

@Composable
private fun PictureDialog(onDismiss: () -> Unit, onChosen: (ImageBitmap) -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext
    val scope = rememberCoroutineScope()
    var allowed by remember { mutableStateOf(context.checkSelfPermission(Pictures.permission) == PackageManager.PERMISSION_GRANTED) }
    var found by remember { mutableStateOf<List<Uri>?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (!allowed) ask.launch(Pictures.permission) }
    LaunchedEffect(allowed) { if (allowed) found = withContext(Dispatchers.IO) { Pictures.list(app) } }
    DialogBox(stringResource(R.string.scene_picture), onDismiss, 440.dp) {
        val pictures = found
        if (!allowed || pictures.isNullOrEmpty()) {
            LaunchedEffect(allowed, pictures) { delay(100); runCatching { first.requestFocus() } }
            val message = when {
                !allowed -> R.string.pictures_denied
                pictures == null -> R.string.pictures_loading
                else -> R.string.pictures_none
            }
            BasicText(stringResource(message), Modifier.padding(bottom = 8.dp), TextStyle(TextSoft, 13.sp))
            MenuItem(stringResource(R.string.cancel), Modifier.focusRequester(first), onClick = onDismiss)
        } else {
            LaunchedEffect(Unit) { delay(300); runCatching { first.requestFocus() } }
            pictures.chunked(3).forEachIndexed { row, three ->
                Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    three.forEachIndexed { column, uri ->
                        val small by produceState<ImageBitmap?>(null, uri) {
                            value = withContext(Dispatchers.IO) { Pictures.read(app, uri, 240)?.asImageBitmap() }
                        }
                        val here = if (row == 0 && column == 0) Modifier.focusRequester(first) else Modifier
                        Focusable(here.size(128.dp, 72.dp), 8.dp, {
                            scope.launch {
                                val chosen = withContext(Dispatchers.IO) { if (Pictures.choose(app, uri)) Pictures.chosen(app) else null }
                                if (chosen != null) onChosen(chosen)
                            }
                        }) {
                            Box(Modifier.fillMaxSize().background(Color(0xFF1C2530))) {
                                small?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val first = remember { FocusRequester() }
    DialogBox(stringResource(R.string.permissions), onDismiss) {
        LaunchedEffect(Unit) { delay(100); runCatching { first.requestFocus() } }
        MenuItem(stringResource(R.string.home_button), Modifier.focusRequester(first)) { context.open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        MenuItem(stringResource(R.string.notification_access)) { context.open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        MenuItem(stringResource(R.string.usage_access)) { context.open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
    }
}

@Composable
private fun LocationDialog(city: City, onDismiss: () -> Unit, onCity: (City) -> Unit) {
    var name by remember { mutableStateOf(city.name) }
    var message by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    fun search() {
        scope.launch {
            val found = withContext(Dispatchers.IO) { OpenMeteo.find(name.trim()) }
            if (found == null) {
                message = R.string.city_not_found
            } else {
                onCity(found)
            }
        }
    }
    val currentLocation = stringResource(R.string.current_location)
    fun locate() {
        message = R.string.locating
        scope.launch {
            val found = DeviceLocation.city(context.applicationContext, currentLocation)
            if (found == null) {
                message = R.string.location_unavailable
            } else {
                onCity(found)
            }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) locate() else message = R.string.location_denied
    }
    val firstItem = remember { FocusRequester() }
    DialogBox(stringResource(R.string.location), onDismiss) {
        LaunchedEffect(Unit) { delay(100); runCatching { firstItem.requestFocus() } }
        MenuItem(stringResource(R.string.device_location), Modifier.focusRequester(firstItem)) {
            if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                locate()
            } else {
                permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
        var focused by remember { mutableStateOf(false) }
        BasicTextField(
            name, { name = it; message = null },
            Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.clip(RoundedCornerShape(8.dp)).background(Color(0xFF1C2530))
                .border(1.dp, if (focused) Accent else Outline, RoundedCornerShape(8.dp)).padding(10.dp),
            singleLine = true,
            textStyle = TextStyle(TextMain, 14.sp),
            cursorBrush = SolidColor(Accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { search() }),
        )
        message?.let { Label(stringResource(it), 11.sp, Color(0xFFF8BA4F)) }
        MenuItem(stringResource(R.string.save_city)) { search() }
    }
}

@Composable
private fun ConfirmOriginalDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val cancel = remember { FocusRequester() }
    DialogBox(stringResource(R.string.use_original), onDismiss) {
        LaunchedEffect(Unit) { delay(100); runCatching { cancel.requestFocus() } }
        BasicText(stringResource(R.string.use_original_explained), Modifier.padding(bottom = 8.dp), TextStyle(TextSoft, 13.sp))
        MenuItem(stringResource(R.string.cancel), Modifier.focusRequester(cancel), onClick = onDismiss)
        MenuItem(stringResource(R.string.use_original_confirm), onClick = onConfirm)
    }
}

@Composable
private fun NoticesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val notices = NotificationService.notices
    val first = remember { FocusRequester() }
    DialogBox(stringResource(R.string.notifications), onDismiss, 440.dp) {
        LaunchedEffect(Unit) { delay(100); runCatching { first.requestFocus() } }
        if (!NotificationService.hasAccess(context)) {
            BasicText(stringResource(R.string.notification_needed), style = TextStyle(TextSoft, 12.sp))
            MenuItem(stringResource(R.string.notification_access), Modifier.focusRequester(first)) {
                context.open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        } else if (notices.isEmpty()) {
            MenuItem(stringResource(R.string.no_notifications), Modifier.focusRequester(first), onClick = onDismiss)
        } else {
            notices.forEachIndexed { index, notice ->
                MenuItem(
                    if (notice.text.isEmpty()) notice.title else "${notice.title}\n${notice.text}",
                    if (index == 0) Modifier.focusRequester(first) else Modifier,
                    wrap = true,
                    icon = notice.icon,
                ) {
                    runCatching { notice.open?.send() }
                    onDismiss()
                }
            }
            if (notices.any { it.clearable }) MenuItem(stringResource(R.string.clear_all)) { NotificationService.clearAll() }
        }
    }
}

private fun weatherIcon(code: Int) = when (conditionOf(code)) {
    Condition.CLEAR -> "☀️"
    Condition.PARTLY -> "⛅"
    Condition.CLOUDY -> "☁️"
    Condition.FOG -> "🌫️"
    Condition.STORM -> "⛈️"
    else -> "🌧️"
}

private fun weatherName(code: Int) = when (conditionOf(code)) {
    Condition.CLEAR -> R.string.clear
    Condition.PARTLY -> R.string.partly_cloudy
    Condition.CLOUDY -> R.string.cloudy
    Condition.FOG -> R.string.fog
    Condition.DRIZZLE -> R.string.drizzle
    Condition.STORM -> R.string.storm
    Condition.RAIN -> R.string.rain
}
