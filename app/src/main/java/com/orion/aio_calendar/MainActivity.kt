package com.orion.aio_calendar

import android.Manifest
import android.app.Activity
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.location.LocationManager
import android.provider.Settings
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.security.MessageDigest

private val Ink = Color(0xFF090B11)
private fun aioColorScheme(dark: Boolean) = if (dark) darkColorScheme(
    primary = Color(0xFFC8C1FF), onPrimary = Color(0xFF090B11),
    secondary = Color(0xFF9FA9C8), onSecondary = Color(0xFF10131B),
    tertiary = Color(0xFFFFB38A), onTertiary = Color(0xFF2A160D),
    background = Color(0xFF10131B), onBackground = Color(0xFFF2F3FA),
    surface = Color(0xFF1B1F2A), onSurface = Color(0xFFF2F3FA),
    surfaceVariant = Color(0xFF252A37), onSurfaceVariant = Color(0xFFB6BDCC),
    outline = Color(0xFF414858), outlineVariant = Color(0xFF303746)
) else lightColorScheme(
    primary = Color(0xFF625B88), onPrimary = Color.White,
    secondary = Color(0xFF777F9D), onSecondary = Color.White,
    tertiary = Color(0xFFB4532A), onTertiary = Color.White,
    background = Color(0xFFF3F4F8), onBackground = Color(0xFF202331),
    surface = Color.White, onSurface = Color(0xFF202331),
    surfaceVariant = Color(0xFFEAEAF2), onSurfaceVariant = Color(0xFF5D6678),
    outline = Color(0xFFB9BAC8), outlineVariant = Color(0xFFDADBE5)
)
private val AioTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        displayMedium = base.displayMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        displaySmall = base.displaySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        headlineLarge = base.headlineLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        headlineMedium = base.headlineMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        headlineSmall = base.headlineSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        titleLarge = base.titleLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        titleMedium = base.titleMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        titleSmall = base.titleSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        bodyLarge = base.bodyLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        bodyMedium = base.bodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        bodySmall = base.bodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        labelLarge = base.labelLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        labelMedium = base.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif),
        labelSmall = base.labelSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif)
    )
}
private const val RELEASE_API = "https://api.github.com/repos/MahmudUday/aio-calendar/releases/latest"
private data class AppRelease(val version: String, val tag: String, val notes: String, val apkUrl: String, val sha256: String)
private data class RamadanDay(val day: Int, val date: LocalDate, val sehri: String, val fajr: String, val iftar: String)

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("aio_events", "AIO Calendar reminders", NotificationManager.IMPORTANCE_DEFAULT))
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent { AioApp() }
    }
}
private data class AioEvent(val id: Long, val date: String, val title: String, val note: String)
private data class BangladeshHoliday(val date: LocalDate, val title: String, val kind: String)
private val cumillaRamadan2027: List<RamadanDay> = listOf(
"5:14|5:18|5:49","5:13|5:18|5:50","5:13|5:17|5:51","5:13|5:17|5:51","5:12|5:16|5:52",
"5:11|5:16|5:53","5:11|5:15|5:53","5:10|5:14|5:54","5:10|5:14|5:54","5:09|5:13|5:55",
"5:09|5:13|5:55","5:08|5:12|5:56","5:07|5:11|5:56","5:07|5:11|5:57","5:06|5:10|5:57",
"5:05|5:09|5:58","5:04|5:08|5:59","5:04|5:08|5:59","5:03|5:07|6:00","5:02|5:06|6:00",
"5:01|5:05|6:00","5:00|5:04|6:01","5:00|5:04|6:01","4:59|5:03|6:02","4:58|5:02|6:02",
"4:57|5:01|6:03","4:56|5:00|6:03","4:55|4:59|6:04","4:54|4:58|6:04","4:54|4:57|6:05"
).mapIndexed { index, value ->
    val times = value.split("|")
    RamadanDay(index + 1, LocalDate.of(2027, 2, 9).plusDays(index.toLong()), times[0], times[1], times[2])
}
private fun bangladeshHolidays(year: Int): List<BangladeshHoliday> {
 val rows = when (year) {
  2026 -> listOf("2026-02-04|Shab-e-Barat|Executive", "2026-02-21|Shaheed Day & International Mother Language Day|General", "2026-03-17|Shab-e-Qadr|Executive", "2026-03-18|Additional public holiday|Executive", "2026-03-19|Eid-ul-Fitr holiday|Executive", "2026-03-20|Jumatul Bida|General", "2026-03-21|Eid-ul-Fitr|General", "2026-03-22|Eid-ul-Fitr holiday|Executive", "2026-03-23|Eid-ul-Fitr holiday|Executive", "2026-03-26|Independence & National Day|General", "2026-04-14|Bangla New Year|Executive", "2026-05-01|May Day & Buddha Purnima|General", "2026-05-26|Eid-ul-Azha holiday|Executive", "2026-05-27|Eid-ul-Azha holiday|Executive", "2026-05-28|Eid-ul-Azha|General", "2026-05-29|Eid-ul-Azha holiday|Executive", "2026-05-30|Eid-ul-Azha holiday|Executive", "2026-05-31|Eid-ul-Azha holiday|Executive", "2026-06-26|Ashura|Executive", "2026-08-05|July Mass Uprising Day|General", "2026-08-26|Eid-e-Miladunnabi|General", "2026-09-04|Janmashtami|General", "2026-10-20|Maha Nabami|Executive", "2026-10-21|Bijoya Dashami|General", "2026-10-22|Durga Puja additional holiday|Executive", "2026-11-07|National Revolution & Solidarity Day|General", "2026-12-16|Victory Day|General", "2026-12-25|Christmas Day|General")
  2027 -> listOf("2027-01-24|Shab-e-Barat|Executive", "2027-02-21|Shaheed Day & International Mother Language Day|General", "2027-03-05|Jumatul Bida|General", "2027-03-07|Shab-e-Qadr|Executive", "2027-03-08|Eid-ul-Fitr holiday|Executive", "2027-03-09|Eid-ul-Fitr holiday|Executive", "2027-03-10|Eid-ul-Fitr|General", "2027-03-11|Eid-ul-Fitr holiday|Executive", "2027-03-12|Eid-ul-Fitr holiday|Executive", "2027-03-26|Independence & National Day|General", "2027-04-14|Bangla New Year|Executive", "2027-05-01|May Day|General", "2027-05-15|Eid-ul-Azha holiday|Executive", "2027-05-16|Eid-ul-Azha holiday|Executive", "2027-05-17|Eid-ul-Azha|General", "2027-05-18|Eid-ul-Azha holiday|Executive", "2027-05-19|Eid-ul-Azha holiday|Executive", "2027-05-20|Buddha Purnima|General", "2027-05-20|Eid-ul-Azha holiday|Executive", "2027-06-16|Ashura|Executive", "2027-08-05|July Mass Uprising Day|General", "2027-08-15|Eid-e-Miladunnabi|General", "2027-08-25|Janmashtami|General", "2027-10-09|Maha Nabami|Executive", "2027-10-10|Bijoya Dashami|General", "2027-11-07|National Revolution & Solidarity Day|General", "2027-12-16|Victory Day|General", "2027-12-25|Christmas Day|General")
  else -> emptyList()
 }
 return rows.mapNotNull { row -> val p = row.split("|"); runCatching { BangladeshHoliday(LocalDate.parse(p[0]), p[1], p[2]) }.getOrNull() }
}

@Composable
private fun AioApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("aio_local", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", true)) }
    var notificationsEnabled by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var autoUpdate by remember { mutableStateOf(prefs.getBoolean("auto_update", true)) }
    var haptics by remember { mutableStateOf(prefs.getBoolean("haptics", true)) }
    var compactCalendar by remember { mutableStateOf(prefs.getBoolean("compact_calendar", false)) }
    var showGovtHolidays by remember { mutableStateOf(prefs.getBoolean("show_govt_holidays", true)) }
    var hijriOffset by remember { mutableIntStateOf(prefs.getInt("hijri_offset", 0).coerceIn(-2, 2)) }
    var hijriLanguage by remember { mutableStateOf(prefs.getString("hijri_language", "English") ?: "English") }
    var weekStart by remember { mutableStateOf(prefs.getString("week_start", "Saturday") ?: "Saturday") }
    var language by remember { mutableStateOf(prefs.getString("language", "English") ?: "English") }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var events by remember { mutableStateOf(loadEvents(prefs)) }
    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: "[]"
                val array = if (raw.trimStart().startsWith("{")) JSONObject(raw).optJSONArray("events") ?: JSONArray() else JSONArray(raw)
                val restored = (0 until array.length()).map { index ->
                    val item = array.getJSONObject(index)
                    AioEvent(item.getLong("id"), item.getString("date"), item.getString("title"), item.optString("note"))
                }
                events = restored
                saveEvents(prefs, restored)
                android.widget.Toast.makeText(context, "Backup restored", android.widget.Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                android.widget.Toast.makeText(context, "Invalid backup file", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
    val jsonExportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            val root = JSONObject().put("schemaVersion", 1).put("app", "AIO Calendar").put("events", JSONArray().also { array ->
                events.forEach { array.put(JSONObject().put("id", it.id).put("date", it.date).put("title", it.title).put("note", it.note)) }
            })
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(root.toString(2)) }
            android.widget.Toast.makeText(context, "Backup exported", android.widget.Toast.LENGTH_SHORT).show()
        }.onFailure { android.widget.Toast.makeText(context, "Could not export backup", android.widget.Toast.LENGTH_LONG).show() }
    }
    val icsExportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        if (uri != null) runCatching {
            fun esc(value: String) = value.replace("\\", "\\\\").replace(",", "\\,").replace(";", "\\;").replace("\n", "\\n")
            val body = buildString {
                append("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//ORION//AIO Calendar//EN\r\n")
                events.forEach { event ->
                    val date = LocalDate.parse(event.date).format(DateTimeFormatter.BASIC_ISO_DATE)
                    append("BEGIN:VEVENT\r\nUID:").append(event.id).append("@aio-calendar\r\n")
                    append("DTSTAMP:").append(java.time.Instant.now().toString().replace("-", "").replace(":", "").substringBefore(".")).append("Z\r\n")
                    append("DTSTART;VALUE=DATE:").append(date).append("\r\n")
                    append("SUMMARY:").append(esc(event.title)).append("\r\n")
                    if (event.note.isNotBlank()) append("DESCRIPTION:").append(esc(event.note)).append("\r\n")
                    append("END:VEVENT\r\n")
                }
                append("END:VCALENDAR\r\n")
            }
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(body) }
            android.widget.Toast.makeText(context, "Calendar exported", android.widget.Toast.LENGTH_SHORT).show()
        }.onFailure { android.widget.Toast.makeText(context, "Could not export calendar", android.widget.Toast.LENGTH_LONG).show() }
    }
    var page by remember { mutableIntStateOf(when (language) { "বাংলা" -> 1; "Hijri" -> 2; else -> 0 }) }
    var showAdd by remember { mutableStateOf(false) }
    var showEvents by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showWelcome by remember { mutableStateOf(true) }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var editingEventId by remember { mutableStateOf<Long?>(null) }
    var eventSearch by remember { mutableStateOf("") }
    var sync by remember { mutableStateOf(prefs.getString("sync", "Offline-ready") ?: "Offline-ready") }
    var prayer by remember { mutableStateOf(prefs.getString("prayer", "Refresh for prayer times") ?: "") }
    var prayerCity by remember { mutableStateOf(prefs.getString("prayer_city", "Cumilla") ?: "Cumilla") }
    val hasLocationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    var currentLat by remember { mutableStateOf(if (hasLocationPermission) prefs.getString("current_lat", "")?.toDoubleOrNull() else null) }
    var currentLon by remember { mutableStateOf(if (hasLocationPermission) prefs.getString("current_lon", "")?.toDoubleOrNull() else null) }
    var locationLabel by remember { mutableStateOf(if (hasLocationPermission && currentLat != null && currentLon != null) "Current location" else "Cumilla") }
    var ramadanRows by remember { mutableStateOf(cumillaRamadan2027) }
    var ramadanSource by remember { mutableStateOf("Islamic Foundation Bangladesh · Cumilla district timetable") }
    var holidays by remember { mutableStateOf(prefs.getString("holidays", "Holiday data not refreshed") ?: "") }
    var updateStatus by remember { mutableStateOf("Ready to check for a new version.") }
    var latestRelease by remember { mutableStateOf<AppRelease?>(null) }
    var updateBusy by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(-1f) }
    var downloadMessage by remember { mutableStateOf("") }
    val locationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val allowed = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (allowed) {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val location = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
                .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
                .maxByOrNull { it.time }
            if (location != null) {
                currentLat = location.latitude; currentLon = location.longitude
                locationLabel = "Current location"
                prefs.edit().putString("current_lat", location.latitude.toString()).putString("current_lon", location.longitude.toString()).apply()
                scope.launch {
                    sync = "Updating for your current location…"
                    val data = refreshOnline(prayerCity, location.latitude, location.longitude)
                    prayer = data.first; holidays = data.second; sync = "Location-based prayer times updated"
                    prefs.edit().putString("prayer", prayer).putString("holidays", holidays).putString("sync", sync).apply()
                }
            } else android.widget.Toast.makeText(context, "Location is enabled, but no recent fix is available. Turn on device location and try again.", android.widget.Toast.LENGTH_LONG).show()
        } else android.widget.Toast.makeText(context, "Location permission was not granted. Cumilla remains the default.", android.widget.Toast.LENGTH_LONG).show()
    }
    LaunchedEffect(prayerCity, currentLat, currentLon) {
        if (currentLat != null && currentLon != null) {
            val rows = loadRamadanCalendar(currentLat, currentLon, null)
            if (rows.isNotEmpty()) { ramadanRows = rows; ramadanSource = "Current location · calculated schedule estimate" }
            else { ramadanRows = cumillaRamadan2027; ramadanSource = "Offline fallback · Cumilla district timetable" }
        } else if (prayerCity == "Cumilla") {
            ramadanRows = cumillaRamadan2027
            ramadanSource = "Islamic Foundation Bangladesh · Cumilla district timetable"
        } else {
            val rows = loadRamadanCalendar(null, null, prayerCity)
            if (rows.isNotEmpty()) { ramadanRows = rows; ramadanSource = prayerCity + " · calculated schedule estimate" }
            else { ramadanRows = cumillaRamadan2027; ramadanSource = "No local data · Cumilla district timetable shown as fallback" }
        }
    }
    LaunchedEffect(Unit) {
        if (autoUpdate) {
            updateBusy = true
            val release = checkLatestRelease()
            updateBusy = false
            latestRelease = release
            if (release != null && compareVersions(release.version, BuildConfig.VERSION_NAME) > 0) {
                updateStatus = "A new version is ready to install."
                if (!showWelcome) showUpdateDialog = true
            } else if (release != null) updateStatus = "You are using the latest version."
            else updateStatus = "Could not reach the public update feed. Check your internet connection."
        }
        if (sync == "Offline-ready") {
            val data = refreshOnline(prayerCity, currentLat, currentLon)
            prayer = data.first; holidays = data.second
            sync = "Updated · cached for offline"
            prefs.edit().putString("prayer", prayer).putString("holidays", holidays).putString("sync", sync).apply()
        }
    }
    val fg = if (dark) Color(0xFFF2F3FA) else Color(0xFF202331)
    SideEffect {
        (context as? Activity)?.window?.let { window ->
            val barColor = if (dark) android.graphics.Color.rgb(16, 19, 27) else android.graphics.Color.rgb(243, 244, 248)
            window.statusBarColor = barColor
            window.navigationBarColor = barColor
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
            if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        }
    }
    val card = if (dark) Color(0xD51B1F2A) else Color.White
    MaterialTheme(colorScheme = aioColorScheme(dark), typography = AioTypography) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(if (dark) listOf(Color(0xFF202331), Ink, Color(0xFF10131B)) else listOf(Color(0xFFF5F6FA), Color(0xFFEEF0F6), Color(0xFFF8F8FB))))) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 17.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        val headerScale by animateFloatAsState(if (page == 3) 1.025f else 1f, tween(650), label = "header-emphasis")
                        Text("AIO CALENDAR", color = fg, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.1.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif, modifier = Modifier.scale(headerScale))
                        AnimatedContent(targetState = page, transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) }, label = "header-subtitle") { active ->
                            Text(listOf("ENGLISH CALENDAR", "বাংলা ক্যালেন্ডার", "HIJRI CALENDAR", "RAMADAN & ISLAMIC").getOrElse(active) { "CALENDAR" }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    IconButton(onClick = { showEvents = true }) { Icon(Icons.Default.EventNote, "Events", tint = fg) }
                    IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, "Settings", tint = fg) }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = page,
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    transitionSpec = { (fadeIn(tween(280)) + slideInHorizontally(tween(320)) { it / 9 }) togetherWith (fadeOut(tween(170)) + slideOutHorizontally(tween(220)) { -it / 12 }) },
                    label = "calendar-page") { active ->
                    when (active) {
                        0, 1, 2 -> CalendarPage(active, month, { month = it }, selected, { selected = it; month = YearMonth.from(it) }, events, card, fg, hijriLanguage == "বাংলা", weekStart, compactCalendar, haptics, showGovtHolidays, hijriOffset)
                        else -> RamadanPage(card, fg, prayer, holidays, selected, hijriLanguage == "বাংলা", locationLabel, hijriOffset, ramadanRows, ramadanSource)
                    }
                }
                }
                FloatingCalendarNav(page, { page = it }, dark, card, fg)
                Spacer(Modifier.height(9.dp))
            }
        }
    }
    MaterialTheme(colorScheme = aioColorScheme(dark), typography = AioTypography) {
    if (downloadProgress >= 0f) AlertDialog(
        onDismissRequest = { downloadProgress = -1f },
        title = { Text("AIO Calendar update") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(downloadMessage, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            LinearProgressIndicator(progress = { downloadProgress }, modifier = Modifier.fillMaxWidth())
            Text((downloadProgress * 100).toInt().toString() + "%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        } },
        confirmButton = { TextButton(onClick = { downloadProgress = -1f }) { Text("Hide") } }
    )
    if (showUpdateDialog && latestRelease != null) AlertDialog(
        onDismissRequest = { showUpdateDialog = false },
        icon = { Icon(Icons.Default.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp)) },
        title = { Text("AIO Calendar update available", fontWeight = FontWeight.Black) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Version " + latestRelease!!.version + " is ready.")
            if (latestRelease!!.notes.isNotBlank()) Text(latestRelease!!.notes.take(700), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Text("Your personal events stay on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        } },
        confirmButton = { Button(onClick = { showUpdateDialog = false; startApkDownload(context, latestRelease!!.apkUrl, latestRelease!!.sha256) { id ->
            downloadProgress = 0f
            downloadMessage = "Preparing update download…"
            scope.launch { monitorApkDownload(context, id) { progress, message -> downloadProgress = progress; downloadMessage = message } }
        } }) { Icon(Icons.Default.Download, null); Text(" Download & install") } },
        dismissButton = { TextButton(onClick = { showUpdateDialog = false }) { Text("Later") } }
    )
    if (showWelcome) AlertDialog(
        onDismissRequest = { showWelcome = false; prefs.edit().putBoolean("welcome_seen", true).apply(); if (latestRelease != null && compareVersions(latestRelease!!.version, BuildConfig.VERSION_NAME) > 0) showUpdateDialog = true },
        icon = { Icon(Icons.Default.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp)) },
        title = { Text("Assalamu Alaikum", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary) },
        text = { Text("Welcome to AIO CALENDAR. Your everyday companion for English, Bangla, Hijri and Ramadan dates. May Allah fill your days with barakah, peace and goodness. Your personal events stay private on this device.") },
        confirmButton = { Button(onClick = { showWelcome = false; prefs.edit().putBoolean("welcome_seen", true).apply(); if (latestRelease != null && compareVersions(latestRelease!!.version, BuildConfig.VERSION_NAME) > 0) showUpdateDialog = true }) { Text("Let's begin") } }
    )
    if (showAdd) AlertDialog(onDismissRequest = { showAdd = false; editingEventId = null; title = ""; note = "" }, title = { Text((if (editingEventId == null) "Add event · " else "Edit event · ") + selected.toString()) }, text = {
        Column { OutlinedTextField(title, { title = it }, label = { Text("Event title") }, singleLine = true); Spacer(Modifier.height(8.dp)); OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }) }
    }, confirmButton = { TextButton(onClick = { if (title.isNotBlank()) { val id = editingEventId ?: System.currentTimeMillis(); val e = AioEvent(id, selected.toString(), title.trim(), note.trim()); events = if (editingEventId == null) events + e else events.map { if (it.id == id) e else it }; saveEvents(prefs, events); AioEventReminderReceiver.cancel(context, e.id); AioEventReminderReceiver.schedule(context, e.id, e.date, e.title); notifySaved(context, if (editingEventId == null) "Event saved: " + e.title else "Event updated: " + e.title); title = ""; note = ""; editingEventId = null; showAdd = false } }) { Text("Save") } }, dismissButton = { TextButton(onClick = { showAdd = false; editingEventId = null; title = ""; note = "" }) { Text("Cancel") } })
    if (showEvents) AlertDialog(onDismissRequest = { showEvents = false }, title = { Text("My events") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(eventSearch, { eventSearch = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search events") }, leadingIcon = { Icon(Icons.Default.Search, null) })
            val filteredEvents = events.filter { it.title.contains(eventSearch, true) || it.note.contains(eventSearch, true) || it.date.contains(eventSearch, true) }.sortedBy { it.date }
            if (filteredEvents.isEmpty()) Text(if (events.isEmpty()) "No saved events yet." else "No matching events.")
            else LazyColumn(Modifier.heightIn(max = 330.dp)) {
                items(filteredEvents, key = { it.id }) { e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable { selected = LocalDate.parse(e.date); month = YearMonth.from(selected); showEvents = false; page = 0 }) { Text(e.title, fontWeight = FontWeight.SemiBold); Text(e.date, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp); if (e.note.isNotBlank()) Text(e.note, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 2) }
                        IconButton(onClick = { selected = LocalDate.parse(e.date); title = e.title; note = e.note; editingEventId = e.id; showEvents = false; showAdd = true }) { Icon(Icons.Default.Edit, "Edit event") }
                        IconButton(onClick = { AioEventReminderReceiver.cancel(context, e.id); events = events.filterNot { it.id == e.id }; saveEvents(prefs, events) }) { Icon(Icons.Default.DeleteOutline, "Delete event") }
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = { showEvents = false }) { Text("Close") } }, dismissButton = { TextButton(onClick = { showEvents = false; editingEventId = null; title = ""; note = ""; showAdd = true }) { Text("Add event") } })
    }
    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = MaterialTheme.colorScheme.primary, secondary = MaterialTheme.colorScheme.secondary, surface = Color(0xFF1B1F2A)) else lightColorScheme(primary = Color(0xFF69638F), secondary = Color(0xFF858DAA), surface = Color(0xFFFBFBFF)), typography = AioTypography) {
    if (showSettings) {
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(if (dark) listOf(Color(0xFF202331), Ink, Color(0xFF10131B)) else listOf(Color(0xFFF5F6FA), Color(0xFFEEF0F6), Color(0xFFF8F8FB)))).statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("PERSONALISE YOUR SPACE", color = MaterialTheme.colorScheme.primary, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Text("Settings", color = fg, fontSize = 27.sp, fontWeight = FontWeight.Black)
                    Text("AIO Calendar · controls & preferences", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
                IconButton(onClick = { showSettings = false }) { Icon(Icons.Default.Close, "Close settings", tint = fg) }
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsSection("Appearance & interaction", Icons.Default.Palette) {
                    Text("Choose your preferred appearance", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Button(onClick = { dark = true; prefs.edit().putBoolean("dark", true).apply() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = if (dark) MaterialTheme.colorScheme.primary else card, contentColor = if (dark) MaterialTheme.colorScheme.onPrimary else fg), border = androidx.compose.foundation.BorderStroke(1.dp, if (dark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .35f))) {
                            Icon(Icons.Default.DarkMode, null); Spacer(Modifier.width(5.dp)); Text("Dark mode")
                        }
                        Button(onClick = { dark = false; prefs.edit().putBoolean("dark", false).apply() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = if (!dark) MaterialTheme.colorScheme.primary else card, contentColor = if (!dark) MaterialTheme.colorScheme.onPrimary else fg), border = androidx.compose.foundation.BorderStroke(1.dp, if (!dark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .35f))) {
                            Icon(Icons.Default.LightMode, null); Spacer(Modifier.width(5.dp)); Text("Light mode")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Compact calendar", fontWeight = FontWeight.SemiBold, color = fg); Text("Reduce spacing in date cells", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp) }; Switch(compactCalendar, { compactCalendar = it; prefs.edit().putBoolean("compact_calendar", it).apply() }) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Touch haptics", fontWeight = FontWeight.SemiBold, color = fg); Text("Subtle feedback on date selection", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp) }; Switch(haptics, { haptics = it; prefs.edit().putBoolean("haptics", it).apply() }) }
                }
                SettingsSection("Calendar preferences", Icons.Default.CalendarMonth) {
                    Text("Default calendar", fontWeight = FontWeight.SemiBold, color = fg)
                    listOf("English", "বাংলা", "Hijri").forEach { item ->
                        Row(Modifier.fillMaxWidth().clickable { language = item; page = when (item) { "বাংলা" -> 1; "Hijri" -> 2; else -> 0 }; prefs.edit().putString("language", item).apply() }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(language == item, { language = item; page = when (item) { "বাংলা" -> 1; "Hijri" -> 2; else -> 0 }; prefs.edit().putString("language", item).apply() }); Text(item, color = fg)
                        }
                    }
                    Divider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .2f))
                    Text("Hijri date language", fontWeight = FontWeight.SemiBold, color = fg)
                    Text("Local moon-sighting adjustment · " + (if (hijriOffset > 0) "+" else "") + hijriOffset + " day(s)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Slider(value = hijriOffset.toFloat(), onValueChange = { hijriOffset = it.toInt() }, valueRange = -2f..2f, steps = 3, onValueChangeFinished = { prefs.edit().putInt("hijri_offset", hijriOffset).apply() })
                    Text("This adjusts the displayed Hijri date only; official dates follow local moon sighting.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("English", "বাংলা").forEach { item -> FilterChip(selected = hijriLanguage == item, onClick = { hijriLanguage = item; prefs.edit().putString("hijri_language", item).apply() }, label = { Text(item) }) } }
                    Text("Week starts on", fontWeight = FontWeight.SemiBold, color = fg)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("Saturday", "Sunday", "Monday").forEach { item -> FilterChip(selected = weekStart == item, onClick = { weekStart = item; prefs.edit().putString("week_start", item).apply() }, label = { Text(item) }) } }
                }
                SettingsSection("Bangladesh holidays", Icons.Default.Flag) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Show government holidays", color = fg, fontWeight = FontWeight.SemiBold); Text("Mark official holidays in every calendar", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp) }; Switch(showGovtHolidays, { showGovtHolidays = it; prefs.edit().putBoolean("show_govt_holidays", it).apply() }) }
                    Text("Official 2026–2027 general and executive dates are included. Moon-sighting dates may change.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
                SettingsSection("Prayer time location", Icons.Default.LocationOn) {
                    Text("Use your device location for local prayer calculations. Coordinates are sent to AlAdhan only to calculate timings. If permission is denied, Cumilla remains the default. Confirm religious timings with your local mosque.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.MyLocation, null); Text(if (currentLat != null) " Refresh location" else " Use my location")
                        }
                        OutlinedButton(onClick = {
                            currentLat = null; currentLon = null; prayerCity = "Cumilla"; locationLabel = "Cumilla"
                            prefs.edit().remove("current_lat").remove("current_lon").putString("prayer_city", "Cumilla").apply()
                            scope.launch { val data = refreshOnline("Cumilla"); prayer = data.first; holidays = data.second; sync = "Cumilla timings refreshed"; prefs.edit().putString("prayer", prayer).putString("holidays", holidays).putString("sync", sync).apply() }
                        }, modifier = Modifier.weight(1f)) { Text("Default · Cumilla") }
                    }
                    Text("Prayer location · " + locationLabel, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Dhaka", "Savar", "Chattogram").forEach { city ->
                            FilterChip(selected = prayerCity == city, onClick = {
                                prayerCity = city; currentLat = null; currentLon = null; locationLabel = city
                                prefs.edit().remove("current_lat").remove("current_lon").putString("prayer_city", city).apply()
                                scope.launch {
                                    sync = "Refreshing prayer times for " + city + "…"
                                    val data = refreshOnline(city)
                                    prayer = data.first; holidays = data.second
                                    sync = "Prayer times refreshed · " + city
                                    prefs.edit().putString("prayer", prayer).putString("holidays", holidays).putString("sync", sync).apply()
                                }
                            }, label = { Text(city) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Cumilla", "Feni", "Sylhet").forEach { city ->
                            FilterChip(selected = prayerCity == city, onClick = {
                                prayerCity = city; currentLat = null; currentLon = null; locationLabel = city
                                prefs.edit().remove("current_lat").remove("current_lon").putString("prayer_city", city).apply()
                                scope.launch {
                                    sync = "Refreshing prayer times for " + city + "…"
                                    val data = refreshOnline(city)
                                    prayer = data.first; holidays = data.second
                                    sync = "Prayer times refreshed · " + city
                                    prefs.edit().putString("prayer", prayer).putString("holidays", holidays).putString("sync", sync).apply()
                                }
                            }, label = { Text(city) })
                        }
                    }
                    Text(sync, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
                SettingsSection("Notifications", Icons.Default.NotificationsActive) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Event notifications", color = fg, fontWeight = FontWeight.SemiBold); Text("Reminder at 9:00 AM on the event day; alarms are restored after reboot", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp) }; Switch(notificationsEnabled, { notificationsEnabled = it; prefs.edit().putBoolean("notifications", it).apply() }) }
                }
                SettingsSection("Personal event backup", Icons.Default.FolderCopy) {
                    Text("Export a copy or restore your events from a JSON backup. Your events stay on this device unless you choose to share a backup.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    OutlinedButton(onClick = { jsonExportPicker.launch("AIO-CALENDAR-backup.json") }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.FileUpload, null); Text(" Export JSON backup") }
                    OutlinedButton(onClick = { icsExportPicker.launch("AIO-CALENDAR-events.ics") }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.CalendarMonth, null); Text(" Export calendar · ICS") }
                    OutlinedButton(onClick = { backupPicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.FileDownload, null); Text(" Restore backup") }
                }
                SettingsSection("Automatic updates", Icons.Default.SystemUpdate) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Check on app launch", color = fg, fontWeight = FontWeight.SemiBold); Text("Show an update alert when a new release is available", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp) }; Switch(autoUpdate, { autoUpdate = it; prefs.edit().putBoolean("auto_update", it).apply() }) }
                    Text(updateStatus, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    latestRelease?.let { Text("Latest release · " + it.version, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    if (updateBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (downloadProgress >= 0f) { Text(downloadMessage, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp); LinearProgressIndicator(progress = { downloadProgress }, modifier = Modifier.fillMaxWidth()) }
                    else if (downloadMessage.isNotBlank()) Text(downloadMessage, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Button(onClick = {
                        scope.launch {
                            updateBusy = true
                            val result = checkLatestRelease()
                            updateBusy = false
                            latestRelease = result
                            updateStatus = when {
                                result == null -> "Cannot reach the public update feed. Connect to the internet and try again."
                                compareVersions(result.version, BuildConfig.VERSION_NAME) <= 0 -> "You are using the latest version."
                                else -> "Version " + result.version + " is available."
                            }
                            if (result != null && compareVersions(result.version, BuildConfig.VERSION_NAME) > 0) showUpdateDialog = true
                        }
                    }, modifier = Modifier.fillMaxWidth(), enabled = !updateBusy) { Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(7.dp)); Text("Check for updates") }
                    latestRelease?.takeIf { compareVersions(it.version, BuildConfig.VERSION_NAME) > 0 }?.let { release ->
                        OutlinedButton(onClick = { startApkDownload(context, release.apkUrl, release.sha256) { id ->
                            downloadProgress = 0f
                            downloadMessage = "Preparing update download…"
                            scope.launch { monitorApkDownload(context, id) { progress, message -> downloadProgress = progress; downloadMessage = message } }
                        } }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Download, null); Text(" Download & install " + release.version) }
                    }
                }
                SettingsSection("App credits", Icons.Default.Verified) {
                    Text("MAHMUD UDAY", color = fg, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                    Text("Creator · AIO Calendar", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://orion.is-a.dev"))) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Language, null); Text(" Website") }
                        OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/MahmudUday"))) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Code, null); Text(" GitHub") }
                    }
                }
                SettingsSection("What's new · v" + BuildConfig.VERSION_NAME, Icons.Default.History) {
                    Text("• 2027 Ramadan calendar with daily Sehri, Fajr and Iftar times", color = fg, fontSize = 11.sp)
                    Text("• Optional current-location prayer calculations with Cumilla fallback", color = fg, fontSize = 11.sp)
                    Text("• Complete light-theme contrast, surfaces and dialog refinements", color = fg, fontSize = 11.sp)
                    Text("• Redesigned adaptive launcher icon with improved safe-area fit", color = fg, fontSize = 11.sp)
                    Text("• Refined theme-aware calendar, Ramadan and settings components", color = fg, fontSize = 11.sp)
                }
                SettingsSection("About AIO Calendar", Icons.Default.Info) {
                    Text("AIO CALENDAR · v" + BuildConfig.VERSION_NAME, color = fg, fontWeight = FontWeight.Bold)
                    Text("English · Bangla · Hijri · Ramadan · Local events · Offline access", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Text("No account or cloud sync. Personal events remain on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Text("Bangla and Hijri dates are calendar estimates; verify religious dates locally.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(onClick = { showSettings = false }, modifier = Modifier.fillMaxWidth()) { Text("Done") }
        }
    }
    }

}

@Composable
private fun CalendarPage(page: Int, month: YearMonth, onMonth: (YearMonth) -> Unit, selected: LocalDate, onSelect: (LocalDate) -> Unit, events: List<AioEvent>, card: Color, fg: Color, hijriBangla: Boolean, weekStart: String, compact: Boolean, haptics: Boolean, showGovtHolidays: Boolean, hijriOffset: Int) {
    val bnPage = page == 1
    val hijriPage = page == 2
    val haptic = LocalHapticFeedback.current
    val holidays = if (showGovtHolidays) (bangladeshHolidays(month.year - 1) + bangladeshHolidays(month.year) + bangladeshHolidays(month.year + 1)) else emptyList()
    val title = when (page) { 0 -> month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)); 1 -> banglaMonthTitle(selected); else -> hijriMonthTitle(selected, hijriBangla, hijriOffset) }
    val displayedStart = when { hijriPage -> LocalDate.from(HijrahDate.from(selected.plusDays(hijriOffset.toLong())).with(java.time.temporal.ChronoField.DAY_OF_MONTH, 1)).minusDays(hijriOffset.toLong()); bnPage -> banglaMonthStart(selected); else -> month.atDay(1) }
    val displayedDays = when { hijriPage -> HijrahDate.from(selected.plusDays(hijriOffset.toLong())).range(java.time.temporal.ChronoField.DAY_OF_MONTH).maximum.toInt(); bnPage -> banglaMonthLength(selected); else -> month.lengthOfMonth() }
    val todayDate = LocalDate.now()
    Column(Modifier.fillMaxWidth().animateContentSize(), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        GlassCard(card, page) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("SELECTED DATE", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                    Text(selected.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)), color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(when (page) { 0 -> selected.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)); 1 -> banglaDate(selected); else -> hijriDate(selected, hijriBangla, hijriOffset) }, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(when (page) { 0 -> "বাংলা · " + banglaDate(selected); 1 -> "English · " + selected.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)); else -> "English · " + selected.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)) }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    Text(when (page) { 0 -> "Hijri · " + hijriDate(selected, hijriBangla, hijriOffset); 1 -> "Hijri · " + hijriDate(selected, hijriBangla, hijriOffset); else -> "বাংলা · " + banglaDate(selected) }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
                Box(Modifier.size(62.dp).shadow(12.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = .98f), MaterialTheme.colorScheme.secondary.copy(alpha = .88f)))), contentAlignment = Alignment.Center) {
                    Text(if (page == 1) banglaDay(selected) else if (page == 2) hijriDayNumber(selected, hijriOffset, hijriBangla) else selected.dayOfMonth.toString(), color = MaterialTheme.colorScheme.onPrimary, fontSize = 27.sp, fontWeight = FontWeight.Black)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (hijriPage) {
                    val target = HijrahDate.from(selected.plusDays(hijriOffset.toLong())).minus(1, java.time.temporal.ChronoUnit.MONTHS).with(java.time.temporal.ChronoField.DAY_OF_MONTH, 1)
                    val local = LocalDate.from(target).minusDays(hijriOffset.toLong()); onSelect(local); onMonth(YearMonth.from(local))
                } else if (bnPage) { val local = banglaMonthStart(selected).minusDays(1); onSelect(local); onMonth(YearMonth.from(local)) } else onMonth(month.minusMonths(1))
            }) { Icon(Icons.Default.ChevronLeft, null, tint = fg) }
            Text(title, Modifier.weight(1f), color = fg, textAlign = TextAlign.Center, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = {
                if (hijriPage) {
                    val target = HijrahDate.from(selected.plusDays(hijriOffset.toLong())).plus(1, java.time.temporal.ChronoUnit.MONTHS).with(java.time.temporal.ChronoField.DAY_OF_MONTH, 1)
                    val local = LocalDate.from(target).minusDays(hijriOffset.toLong()); onSelect(local); onMonth(YearMonth.from(local))
                } else if (bnPage) { val local = banglaMonthStart(selected).plusDays(banglaMonthLength(selected).toLong()); onSelect(local); onMonth(YearMonth.from(local)) } else onMonth(month.plusMonths(1))
            }) { Icon(Icons.Default.ChevronRight, null, tint = fg) }
            TextButton(onClick = { onMonth(YearMonth.now()); onSelect(LocalDate.now()) }) { Text("Today") }
        }
        GlassCard(card, page) {
            Row(Modifier.fillMaxWidth()) {
                val baseLabels = if (bnPage) listOf("র","সো","ম","বু","বৃ","শু","শ") else listOf("S","M","T","W","T","F","S")
                val labels = when (weekStart) { "Saturday" -> listOf(baseLabels[6]) + baseLabels.take(6); "Monday" -> baseLabels.drop(1) + baseLabels.first(); else -> baseLabels }
                labels.forEachIndexed { index, label ->
                    Text(label, Modifier.weight(1f), color = if (weekStart == "Saturday" && index == 6 || weekStart == "Sunday" && index == 5) MaterialTheme.colorScheme.primary.copy(alpha = .9f) else MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .4.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            val first = when (weekStart) { "Saturday" -> (displayedStart.dayOfWeek.value + 1) % 7; "Monday" -> displayedStart.dayOfWeek.value - 1; else -> displayedStart.dayOfWeek.value % 7 }
            val total = ((first + displayedDays + 6) / 7) * 7
            for (week in 0 until total / 7) Row(Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val day = week * 7 + col - first + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                        if (day in 1..displayedDays) {
                            val date = when { hijriPage -> LocalDate.from(HijrahDate.from(selected.plusDays(hijriOffset.toLong())).with(java.time.temporal.ChronoField.DAY_OF_MONTH, day.toLong())).minusDays(hijriOffset.toLong()); bnPage -> displayedStart.plusDays((day - 1).toLong()); else -> month.atDay(day) }
                            val chosen = selected == date
                            val today = date == LocalDate.now()
                            val marked = events.any { it.date == date.toString() }
                            val holiday = holidays.firstOrNull { it.date == date }
                            val dayScale by animateFloatAsState(if (chosen) 1.035f else 1f, spring(dampingRatio = .62f, stiffness = 520f), label = "selected-day-scale")
                            val dayNumber = when { bnPage -> banglaDay(date); hijriPage -> hijriDayNumber(date, hijriOffset, hijriBangla); else -> day.toString() }
                            val secondaryLines = when {
                                bnPage -> listOf("E " + date.dayOfMonth, "H " + hijriDayNumber(date, hijriOffset, hijriBangla))
                                hijriPage -> listOf("E " + date.dayOfMonth, "B " + banglaDay(date))
                                else -> listOf("B " + banglaDay(date), "H " + hijriDayNumber(date, hijriOffset, hijriBangla))
                            }
                            Column(
                                Modifier.fillMaxSize().scale(dayScale).clip(CircleShape)
                                    .background(if (chosen) Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                                    .border(if (today && !chosen) 1.dp else 0.dp, if (today && !chosen) MaterialTheme.colorScheme.primary.copy(alpha = .75f) else Color.Transparent, CircleShape)
                                    .clickable { if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSelect(date) }
                                    .padding(vertical = if (compact) 4.dp else 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(dayNumber, color = if (chosen) MaterialTheme.colorScheme.onPrimary else fg, fontWeight = if (chosen || today) FontWeight.ExtraBold else FontWeight.Medium, fontSize = 14.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (marked) Box(Modifier.size(4.dp).background(if (chosen) Ink else MaterialTheme.colorScheme.primary, CircleShape))
                                    if (holiday != null) Box(Modifier.size(4.dp).background(if (chosen) Ink else MaterialTheme.colorScheme.tertiary, CircleShape))
                                }
                            }
                        }
                    }
                }
            }
        }
        Text("TODAY'S OTHER CALENDAR DATES", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (page) {
                0 -> {
                    DateTile("TODAY · BANGLA", banglaDate(todayDate), card, fg, Modifier.weight(1f))
                    DateTile("TODAY · HIJRI", hijriDate(todayDate, hijriBangla, hijriOffset), card, fg, Modifier.weight(1f))
                }
                1 -> {
                    DateTile("TODAY · ENGLISH", todayDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)), card, fg, Modifier.weight(1f))
                    DateTile("TODAY · HIJRI", hijriDate(todayDate, hijriBangla, hijriOffset), card, fg, Modifier.weight(1f))
                }
                else -> {
                    DateTile("TODAY · ENGLISH", todayDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)), card, fg, Modifier.weight(1f))
                    DateTile("TODAY · BANGLA", banglaDate(todayDate), card, fg, Modifier.weight(1f))
                }
            }
        }
        holidays.filter { it.date == selected }.takeIf { it.isNotEmpty() }?.let { dayHolidays ->
            GlassCard(card, page) {
                Text("Bangladesh government holiday", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                dayHolidays.forEach { holiday -> Text(holiday.title + " · " + holiday.kind, color = fg, fontSize = 12.sp) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("Events on selected date", color = fg, fontWeight = FontWeight.Bold); Text(events.count { it.date == selected.toString() }.toString() + " saved", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp) }
        }
    }
}

@Composable
private fun RamadanPage(card: Color, fg: Color, prayer: String, holidays: String, selected: LocalDate, hijriBangla: Boolean, prayerCity: String, hijriOffset: Int, schedule: List<RamadanDay>, scheduleSource: String) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(card, 3) {
            Text("RAMADAN 1448 · 2027", color = MaterialTheme.colorScheme.primary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
            Text("Assalamu Alaikum", color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Expected first fast · 9 February 2027 · subject to moon sighting", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Text("Selected Hijri date · " + hijriDate(selected, hijriBangla, hijriOffset), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        GlassCard(card, 3) {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.NightsStay, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(8.dp)); Text("Daily prayer times · " + prayerCity, color = fg, fontWeight = FontWeight.Bold) }
            Text(prayer, color = fg, fontSize = 12.sp)
            Text("Follow your local mosque and the official moon-sighting announcement for religious observance.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        GlassCard(card, 3) {
            Text("30-day Sehri & Iftar calendar", color = fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(scheduleSource, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            Spacer(Modifier.height(7.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("DATE", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, modifier = Modifier.weight(1.3f))
                Text("SEHRI", color = MaterialTheme.colorScheme.primary, fontSize = 9.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("FAJR", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("IFTAR", color = MaterialTheme.colorScheme.primary, fontSize = 9.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }
            schedule.forEach { row ->
                val active = selected == row.date
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = .14f) else Color.Transparent).padding(horizontal = 7.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(row.day.toString().padStart(2, '0') + " · " + row.date.format(DateTimeFormatter.ofPattern("dd MMM")), color = if (active) MaterialTheme.colorScheme.primary else fg, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1.3f))
                    Text(row.sehri, color = fg, fontSize = 11.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text(row.fajr, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text(row.iftar, color = fg, fontSize = 11.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                }
                Divider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .12f))
            }
            Text("Expected date range: 9 February – 10 March 2027. The 30th fast is only observed if Ramadan completes 30 days.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
        GlassCard(card, 3) {
            Text("Bangladesh public holidays", color = fg, fontWeight = FontWeight.Bold)
            Text(holidays, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        GlassCard(card, 3) {
            Text("Offline ready", color = fg, fontWeight = FontWeight.Bold)
            Text("Your saved personal events and the Cumilla Ramadan timetable remain available without internet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

@Composable
private fun FloatingCalendarNav(page: Int, onSelect: (Int) -> Unit, dark: Boolean, card: Color, fg: Color) {
    val items = listOf(Triple("English", Icons.Default.CalendarMonth, 0), Triple("বাংলা", Icons.Default.Translate, 1), Triple("Hijri", Icons.Default.AutoAwesome, 2), Triple("Ramadan", Icons.Default.NightsStay, 3))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(27.dp)).background(if (dark) Color(0xC21A1E29) else MaterialTheme.colorScheme.surface.copy(alpha = .97f)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(27.dp)).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        items.forEach { item ->
            val active = page == item.third
            val scale by animateFloatAsState(if (active) 1.04f else .92f, spring(dampingRatio = .48f, stiffness = 420f), label = "nav-scale")
            Column(Modifier.weight(1f).scale(scale).clip(RoundedCornerShape(20.dp)).background(if (active) Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = .95f), MaterialTheme.colorScheme.secondary.copy(alpha = .9f))) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))).clickable { onSelect(item.third) }.padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(item.second, null, tint = if (active) MaterialTheme.colorScheme.onPrimary else fg, modifier = Modifier.size(19.dp))
                Text(item.first, color = if (active) MaterialTheme.colorScheme.onPrimary else fg, fontSize = 9.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(19.dp)).clip(RoundedCornerShape(19.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(19.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
        content()
    }
}
@Composable private fun GlassCard(color: Color, page: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().shadow(7.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(color.copy(alpha = .99f), color))).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)).padding(16.dp).animateContentSize(), content = content)
}
@Composable private fun DateTile(label: String, value: String, color: Color, fg: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(17.dp)).background(color).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(17.dp)).padding(10.dp)) { Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp); Text(value, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}
private fun bn(value: Int) = value.toString().map { "০১২৩৪৫৬৭৮৯"[it.digitToInt()] }.joinToString("")
private fun hijriDayNumber(date: LocalDate, adjustment: Int, bangla: Boolean): String {
    val day = HijrahDate.from(date.plusDays(adjustment.toLong())).get(java.time.temporal.ChronoField.DAY_OF_MONTH)
    return if (bangla) bn(day) else day.toString()
}
private val banglaMonthNames = listOf("বৈশাখ","জ্যৈষ্ঠ","আষাঢ়","শ্রাবণ","ভাদ্র","আশ্বিন","কার্তিক","অগ্রহায়ণ","পৌষ","মাঘ","ফাল্গুন","চৈত্র")
private fun banglaYearStart(date: LocalDate): LocalDate =
    if (date >= LocalDate.of(date.year, 4, 14)) LocalDate.of(date.year, 4, 14) else LocalDate.of(date.year - 1, 4, 14)
private fun banglaYearLengths(start: LocalDate): List<Int> =
    listOf(31,31,31,31,31,31,30,30,30,30,if (java.time.Year.isLeap((start.year + 1).toLong())) 30 else 29,30)
private fun banglaMonthInfo(date: LocalDate): Triple<Int, Int, Int> {
    val start = banglaYearStart(date)
    var offset = java.time.temporal.ChronoUnit.DAYS.between(start, date).toInt()
    val lengths = banglaYearLengths(start)
    var index = 0
    while (index < 11 && offset >= lengths[index]) { offset -= lengths[index]; index++ }
    val year = if (date >= LocalDate.of(date.year, 4, 14)) date.year - 593 else date.year - 594
    return Triple(index, offset + 1, year)
}
private fun banglaMonthStart(date: LocalDate): LocalDate {
    val start = banglaYearStart(date)
    val (index, _, _) = banglaMonthInfo(date)
    return start.plusDays(banglaYearLengths(start).take(index).sum().toLong())
}
private fun banglaMonthLength(date: LocalDate): Int {
    val start = banglaYearStart(date)
    val (index, _, _) = banglaMonthInfo(date)
    return banglaYearLengths(start)[index]
}
private fun banglaDate(date: LocalDate): String {
    val (index, day, year) = banglaMonthInfo(date)
    return bn(day) + " " + banglaMonthNames[index] + " " + bn(year)
}
private fun banglaDay(date: LocalDate): String = banglaDate(date).substringBefore(" ")
private fun banglaMonthTitle(date: LocalDate): String {
    val (index, _, year) = banglaMonthInfo(date)
    return banglaMonthNames[index] + " " + bn(year)
}
private fun hijriDate(date: LocalDate, bangla: Boolean = false, adjustment: Int = 0): String = try {
    val h = HijrahDate.from(date.plusDays(adjustment.toLong()))
    val day = h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
    val month = h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
    val year = h.get(java.time.temporal.ChronoField.YEAR)
    val en = listOf("Muharram","Safar","Rabi al-Awwal","Rabi al-Thani","Jumada al-Ula","Jumada al-Akhirah","Rajab","Sha'ban","Ramadan","Shawwal","Dhu al-Qadah","Dhu al-Hijjah")
    val bnNames = listOf("মুহররম","সফর","রবিউল আউয়াল","রবিউস সানি","জমাদিউল আউয়াল","জমাদিউস সানি","রজব","শাবান","রমজান","শাওয়াল","জিলকদ","জিলহজ")
    if (bangla) bn(day) + " " + bnNames[month - 1] + " " + bn(year) + " হিজরি" else "$day ${en[month - 1]} $year AH"
} catch (_: Exception) { "Hijri date unavailable" }
private fun hijriMonthTitle(date: LocalDate, bangla: Boolean = false, adjustment: Int = 0): String = try {
    val h = HijrahDate.from(date.plusDays(adjustment.toLong()))
    val month = h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
    val year = h.get(java.time.temporal.ChronoField.YEAR)
    val en = listOf("Muharram","Safar","Rabi al-Awwal","Rabi al-Thani","Jumada al-Ula","Jumada al-Akhirah","Rajab","Sha'ban","Ramadan","Shawwal","Dhu al-Qadah","Dhu al-Hijjah")
    val bnNames = listOf("মুহররম","সফর","রবিউল আউয়াল","রবিউস সানি","জমাদিউল আউয়াল","জমাদিউস সানি","রজব","শাবান","রমজান","শাওয়াল","জিলকদ","জিলহজ")
    if (bangla) bnNames[month - 1] + " " + bn(year) + " হিজরি" else "${en[month - 1]} $year AH"
} catch (_: Exception) { "Hijri calendar" }
private fun loadEvents(p: android.content.SharedPreferences): List<AioEvent> = try {
    val a = JSONArray(p.getString("events", "[]"))
    (0 until a.length()).map { val o = a.getJSONObject(it); AioEvent(o.getLong("id"), o.getString("date"), o.getString("title"), o.optString("note")) }
} catch (_: Exception) { emptyList() }
private fun saveEvents(p: android.content.SharedPreferences, events: List<AioEvent>) {
    val a = JSONArray()
    events.forEach { a.put(JSONObject().put("id", it.id).put("date", it.date).put("title", it.title).put("note", it.note)) }
    p.edit().putString("events", a.toString()).apply()
}
private fun notifySaved(context: Context, title: String) {
    if (!context.getSharedPreferences("aio_local", Context.MODE_PRIVATE).getBoolean("notifications", true)) return
    if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    val n = NotificationCompat.Builder(context, "aio_events").setSmallIcon(R.drawable.ic_calendar_mark).setContentTitle("AIO Calendar").setContentText("Event saved: " + title).setAutoCancel(true).build()
    NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), n)
}
private fun compareVersions(left: String, right: String): Int {
    val a = left.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
    val b = right.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) {
        val diff = a.getOrElse(i) { 0 }.compareTo(b.getOrElse(i) { 0 })
        if (diff != 0) return diff
    }
    return 0
}
private suspend fun checkLatestRelease(): AppRelease? = withContext(Dispatchers.IO) {
    try {
        val request = Request.Builder()
            .url(RELEASE_API)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "AIO-CALENDAR-Android/" + BuildConfig.VERSION_NAME)
            .header("X-GitHub-Api-Version", "2022-11-28")
            .get()
            .build()
        OkHttpClient().newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            val payload = response.body?.string().orEmpty()
            if (payload.isBlank()) return@withContext null
            val json = JSONObject(payload)
            val assets = json.optJSONArray("assets") ?: JSONArray()
            var apk: String? = null
            var sha256 = ""
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                if (asset.optString("name").endsWith(".apk")) { apk = asset.optString("browser_download_url"); sha256 = asset.optString("digest").removePrefix("sha256:"); break }
            }
            if (apk.isNullOrBlank() || sha256.isBlank()) null else {
                val tag = json.optString("tag_name").trim()
                if (tag.isBlank()) null else AppRelease(tag.removePrefix("v"), tag, json.optString("body"), apk!!, sha256)
            }
        }
    } catch (_: Exception) { null }
}
private fun startApkDownload(context: Context, url: String, sha256: String = "", onStarted: (Long) -> Unit = {}) {
    try {
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            val permissionIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permissionIntent)
            android.widget.Toast.makeText(context, "Allow AIO Calendar to install updates, then tap Download & install again.", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("AIO Calendar update")
            .setDescription("Downloading verified AIO Calendar update")
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "AIO-CALENDAR-update-" + System.currentTimeMillis() + ".apk")
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val downloadId = manager.enqueue(request)
        context.getSharedPreferences("aio_local", Context.MODE_PRIVATE).edit().putLong("update_download_id", downloadId).putString("update_sha256", sha256).apply()
        onStarted(downloadId)
        android.widget.Toast.makeText(context, "Downloading update. The installer will open when download completes.", android.widget.Toast.LENGTH_LONG).show()
    } catch (_: Exception) {
        android.widget.Toast.makeText(context, "Could not start the update download. Please retry from Settings.", android.widget.Toast.LENGTH_LONG).show()
    }
}
private suspend fun monitorApkDownload(context: Context, id: Long, onUpdate: (Float, String) -> Unit) = withContext(Dispatchers.IO) {
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    var finished = false
    val deadline = System.currentTimeMillis() + 300_000L
    while (!finished && System.currentTimeMillis() < deadline) {
        manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
            if (!cursor.moveToFirst()) { onUpdate(-1f, "Download not found."); finished = true } else {
                val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val soFar = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                when (status) {
                    DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PENDING -> { val p = if (total > 0) soFar.toFloat() / total else 0f; onUpdate(p, if (total > 0) "Downloading update · " + (p * 100).toInt() + "%" else "Downloading update…") }
                    DownloadManager.STATUS_SUCCESSFUL -> { onUpdate(1f, "Download complete · opening installer…"); finished = true }
                    DownloadManager.STATUS_FAILED -> { onUpdate(-1f, "Download failed. Please try again."); finished = true }
                }
            }
        }
        if (!finished) kotlinx.coroutines.delay(450)
    }
    if (!finished) onUpdate(-1f, "Download is continuing in the background. The installer will open when it completes.")
}
private suspend fun refreshOnline(city: String = "Cumilla", latitude: Double? = null, longitude: Double? = null): Pair<String, String> = withContext(Dispatchers.IO) {
    val client = OkHttpClient()
    var prayerText = "Prayer times unavailable. Refresh when online."
    var holidayText = "Bangladesh holiday data unavailable."
    try {
        val prayerUrl = if (latitude != null && longitude != null) "https://api.aladhan.com/v1/timings/" + LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")) + "?latitude=" + latitude + "&longitude=" + longitude + "&method=1" else "https://api.aladhan.com/v1/timingsByCity?city=" + java.net.URLEncoder.encode(city, "UTF-8") + "&country=Bangladesh&method=1"
        val req = Request.Builder().url(prayerUrl).build()
        client.newCall(req).execute().use { response ->
            if (response.isSuccessful) {
                val t = JSONObject(response.body?.string() ?: "{}").getJSONObject("data").getJSONObject("timings")
                prayerText = "Fajr " + t.optString("Fajr") + " · Dhuhr " + t.optString("Dhuhr") + " · Asr " + t.optString("Asr") + " · Maghrib " + t.optString("Maghrib") + " · Isha " + t.optString("Isha")
            }
        }
    } catch (_: Exception) {}
    try {
        val year = LocalDate.now().year
        val req = Request.Builder().url("https://date.nager.at/api/v3/PublicHolidays/" + year + "/BD").build()
        client.newCall(req).execute().use { if (it.isSuccessful) holidayText = "Bangladesh public holiday list checked for " + year }
    } catch (_: Exception) {}
    prayerText to holidayText
}
private suspend fun loadRamadanCalendar(latitude: Double?, longitude: Double?, city: String?): List<RamadanDay> = withContext(Dispatchers.IO) {
    try {
        val client = OkHttpClient()
        val results = mutableListOf<RamadanDay>()
        for (month in listOf(2, 3)) {
            val url = if (latitude != null && longitude != null) {
                "https://api.aladhan.com/v1/calendar/2027/" + month + "?latitude=" + latitude + "&longitude=" + longitude + "&method=1"
            } else {
                "https://api.aladhan.com/v1/calendarByCity/2027/" + month + "?city=" + java.net.URLEncoder.encode(city ?: "Cumilla", "UTF-8") + "&country=Bangladesh&method=1"
            }
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (response.isSuccessful) {
                    val days = JSONObject(response.body?.string() ?: "{}").optJSONArray("data") ?: JSONArray()
                    for (i in 0 until days.length()) {
                        val item = days.getJSONObject(i)
                        val dateText = item.optJSONObject("date")?.optJSONObject("gregorian")?.optString("date").orEmpty()
                        val date = runCatching { LocalDate.parse(dateText, DateTimeFormatter.ofPattern("dd-MM-yyyy")) }.getOrNull() ?: continue
                        if (date < LocalDate.of(2027, 2, 9) || date > LocalDate.of(2027, 3, 10)) continue
                        val timings = item.optJSONObject("timings") ?: continue
                        fun clean(value: String) = value.substringBefore(" ").trim()
                        results.add(RamadanDay(results.size + 1, date, clean(timings.optString("Imsak", timings.optString("Fajr"))), clean(timings.optString("Fajr")), clean(timings.optString("Maghrib"))))
                    }
                }
            }
        }
        results.sortedBy { it.date }.mapIndexed { index, row -> row.copy(day = index + 1) }
    } catch (_: Exception) { emptyList() }
}
class AioUpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        val prefs = context.getSharedPreferences("aio_local", Context.MODE_PRIVATE)
        if (id < 0 || id != prefs.getLong("update_download_id", -1L)) return
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val status = manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) else -1
        }
        if (status != DownloadManager.STATUS_SUCCESSFUL) {
            prefs.edit().remove("update_download_id").remove("update_sha256").apply()
            android.widget.Toast.makeText(context, "Update download failed. Please retry from Settings.", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val uri = manager.getUriForDownloadedFile(id) ?: return
        val expected = prefs.getString("update_sha256", "").orEmpty()
        if (expected.isBlank()) {
            manager.remove(id)
            prefs.edit().remove("update_download_id").remove("update_sha256").apply()
            android.widget.Toast.makeText(context, "This release has no SHA-256 checksum. Installation was stopped for safety.", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        if (expected.isNotBlank()) {
            val actual = runCatching {
                val digest = MessageDigest.getInstance("SHA-256")
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val buffer = ByteArray(8192)
                    while (true) { val count = stream.read(buffer); if (count < 0) break; digest.update(buffer, 0, count) }
                } ?: throw IllegalStateException("APK stream unavailable")
                digest.digest().joinToString("") { "%02x".format(it) }
            }.getOrNull()
            if (actual == null || !actual.equals(expected, true)) {
                manager.remove(id)
                prefs.edit().remove("update_download_id").remove("update_sha256").apply()
                android.widget.Toast.makeText(context, "APK verification failed. The file was not opened.", android.widget.Toast.LENGTH_LONG).show()
                return
            }
        }
        prefs.edit().remove("update_download_id").remove("update_sha256").apply()
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            android.widget.Toast.makeText(context, "Allow AIO Calendar to install updates, then download again from Settings.", android.widget.Toast.LENGTH_LONG).show()
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        val install = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(install) } catch (_: Exception) {
            android.widget.Toast.makeText(context, "Open Downloads and tap the verified APK to install.", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}
