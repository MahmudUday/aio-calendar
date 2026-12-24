package com.orion.aio_calendar

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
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

private val Ink = Color(0xFF090C12)
private val Panel = Color(0xCC1A2230)
private val Silver = Color(0xFFE7EDF5)
private val Mint = Color(0xFF8BE7D1)
private val Violet = Color(0xFFB9A5FF)
private val Muted = Color(0xFF929EAE)

class MainActivity : ComponentActivity() {
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("aio_events", "AIO Calendar reminders", NotificationManager.IMPORTANCE_DEFAULT))
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent { AioApp() }
    }
}
private data class AioEvent(val id: Long, val date: String, val title: String, val note: String)

@Composable
private fun AioApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("aio_local", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", true)) }
    var bangla by remember { mutableStateOf(prefs.getBoolean("bn", false)) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var events by remember { mutableStateOf(loadEvents(prefs)) }
    var page by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var sync by remember { mutableStateOf(prefs.getString("sync", "Offline-ready") ?: "Offline-ready") }
    var prayer by remember { mutableStateOf(prefs.getString("prayer", "Refresh for prayer times") ?: "") }
    var holidays by remember { mutableStateOf(prefs.getString("holidays", "Holiday data not refreshed") ?: "") }
    LaunchedEffect(Unit) { if (sync == "Offline-ready") { val data = refreshOnline(); prayer = data.first; holidays = data.second; sync = "Updated · cached for offline"; prefs.edit().putString("prayer", prayer).putString("holidays", holidays).putString("sync", sync).apply() } }
    val fg = if (dark) Silver else Color(0xFF202A38)
    val card = if (dark) Panel else Color(0xDFFFFFFF)
    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Mint, secondary = Violet) else lightColorScheme(primary = Color(0xFF267D72), secondary = Color(0xFF6856A5))) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(if (dark) listOf(Color(0xFF182638), Ink, Color(0xFF171321)) else listOf(Color(0xFFE5F0F1), Color(0xFFF8F9FC), Color(0xFFEDEBFA))))) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 17.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("AIO", color = fg, fontSize = 29.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp); Text("ALL IN ONE CALENDAR", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp) }
                    IconButton(onClick = { dark = !dark; prefs.edit().putBoolean("dark", dark).apply() }) { Icon(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode, null, tint = fg) }
                    TextButton(onClick = { bangla = !bangla; prefs.edit().putBoolean("bn", bangla).apply() }) { Text(if (bangla) "EN" else "বাং", color = fg) }
                    IconButton(onClick = { scope.launch { sync = "Refreshing…"; val data = refreshOnline(); prayer = data.first; holidays = data.second; sync = "Updated · cached for offline"; prefs.edit().putString("prayer", prayer).putString("holidays", holidays).putString("sync", sync).apply() } }) { Icon(Icons.Default.Sync, null, tint = Mint) }
                }
                when (page) {
                    0 -> {
                        GlassCard(card, dark) {
                            Text(if (bangla) banglaDate(selected) else selected.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)), color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(hijriDate(selected), color = Muted, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Default.ChevronLeft, null, tint = fg) }
                            Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)), Modifier.weight(1f), color = fg, textAlign = TextAlign.Center, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Default.ChevronRight, null, tint = fg) }
                            TextButton(onClick = { month = YearMonth.now(); selected = LocalDate.now() }) { Text("Today") }
                        }
                        GlassCard(card, dark) {
                            Row(Modifier.fillMaxWidth()) { listOf("S","M","T","W","T","F","S").forEach { Text(it, Modifier.weight(1f), color = Muted, textAlign = TextAlign.Center, fontSize = 11.sp) } }
                            Spacer(Modifier.height(6.dp))
                            val first = month.atDay(1).dayOfWeek.value % 7
                            val total = ((first + month.lengthOfMonth() + 6) / 7) * 7
                            for (week in 0 until total / 7) Row(Modifier.fillMaxWidth()) {
                                for (col in 0..6) {
                                    val day = week * 7 + col - first + 1
                                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                                        if (day in 1..month.lengthOfMonth()) {
                                            val date = month.atDay(day); val chosen = selected == date
                                            val marked = events.any { it.date == date.toString() }
                                            Column(Modifier.fillMaxSize().clip(CircleShape).background(if (chosen) Brush.linearGradient(listOf(Mint, Violet)) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))).clickable { selected = date }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                                Text(if (bangla) bn(day) else day.toString(), color = if (chosen) Ink else fg, fontWeight = if (chosen) FontWeight.Black else FontWeight.Medium, fontSize = 14.sp)
                                                if (marked) Box(Modifier.padding(top = 2.dp).size(4.dp).background(if (chosen) Ink else Mint, CircleShape))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(9.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DateTile("বাংলা তারিখ", banglaDate(selected), card, fg, Modifier.weight(1f))
                            DateTile("HIJRI DATE", hijriDate(selected), card, fg, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (bangla) "দিনের ইভেন্ট" else "Events & reminders", color = fg, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            FilledTonalButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, null); Text(" Add") }
                        }
                        val daily = events.filter { it.date == selected.toString() }
                        if (daily.isEmpty()) Text("Nothing planned. Add an event for this date.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp))
                        else LazyColumn(Modifier.heightIn(max = 145.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(daily, key = { it.id }) { e ->
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(card).padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.width(4.dp).height(32.dp).clip(CircleShape).background(Mint)); Spacer(Modifier.width(9.dp))
                                    Column(Modifier.weight(1f)) { Text(e.title, color = fg, fontWeight = FontWeight.SemiBold); if (e.note.isNotBlank()) Text(e.note, color = Muted, fontSize = 11.sp) }
                                    IconButton(onClick = { events = events.filterNot { it.id == e.id }; saveEvents(prefs, events) }) { Icon(Icons.Default.DeleteOutline, null, tint = Muted) }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        GlassCard(card, dark) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.CloudDone, null, tint = Mint); Spacer(Modifier.width(8.dp)); Column { Text("Calendar data", color = fg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp); Text(sync, color = Muted, fontSize = 10.sp) } } }
                    }
                    1 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Ramadan & Islamic calendar", color = fg, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        GlassCard(card, dark) { Text("Selected Hijri date", color = Muted); Text(hijriDate(selected), color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold); Text("Ramadan is Hijri month 9. Dates can vary by local moon sighting.", color = Muted, fontSize = 12.sp) }
                        GlassCard(card, dark) { Text("Prayer times · Chattogram", color = fg, fontWeight = FontWeight.Bold); Text(prayer, color = fg, fontSize = 13.sp); Text("Verify Sehri and Iftar with the trusted local timetable.", color = Muted, fontSize = 11.sp) }
                        GlassCard(card, dark) { Text("Bangladesh holidays", color = fg, fontWeight = FontWeight.Bold); Text(holidays, color = Muted, fontSize = 12.sp) }
                    }
                    2 -> Column {
                        Text("My events", color = fg, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text("Saved only on this phone. Available offline.", color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        LazyColumn { items(events.sortedBy { it.date }, key = { it.id }) { e ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(card).clickable { selected = LocalDate.parse(e.date); month = YearMonth.from(selected); page = 0 }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Text(e.title, color = fg, fontWeight = FontWeight.SemiBold); Text(e.date, color = Muted, fontSize = 11.sp) }
                                Icon(Icons.Default.ChevronRight, null, tint = Muted)
                            }
                        } }
                    }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Settings", color = fg, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        GlassCard(card, dark) { Row(verticalAlignment = Alignment.CenterVertically) { Text("Dark appearance", Modifier.weight(1f), color = fg); Switch(dark, { dark = it; prefs.edit().putBoolean("dark", it).apply() }) } }
                        GlassCard(card, dark) { Row(verticalAlignment = Alignment.CenterVertically) { Text("বাংলা labels", Modifier.weight(1f), color = fg); Switch(bangla, { bangla = it; prefs.edit().putBoolean("bn", it).apply() }) } }
                        GlassCard(card, dark) { Text("AIO CALENDAR · v1.0.0", color = fg, fontWeight = FontWeight.Bold); Text("English · Bangla · Hijri · Ramadan · Events · Offline access", color = Muted, fontSize = 12.sp); Text("No account. Personal events are not uploaded.", color = Muted, fontSize = 12.sp) }
                        GlassCard(card, dark) { Text("Data refresh", color = fg, fontWeight = FontWeight.Bold); Text(sync, color = Muted, fontSize = 11.sp); Text(holidays, color = Muted, fontSize = 11.sp) }
                    }
                }
                Spacer(Modifier.weight(1f, fill = false))
                NavigationBar(containerColor = card, tonalElevation = 0.dp) {
                    NavigationBarItem(selected = page == 0, onClick = { page = 0 }, icon = { Icon(Icons.Default.CalendarMonth, null) }, label = { Text("Calendar") })
                    NavigationBarItem(selected = page == 1, onClick = { page = 1 }, icon = { Icon(Icons.Default.NightsStay, null) }, label = { Text("Ramadan") })
                    NavigationBarItem(selected = page == 2, onClick = { page = 2 }, icon = { Icon(Icons.Default.EventNote, null) }, label = { Text("Events") })
                    NavigationBarItem(selected = page == 3, onClick = { page = 3 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Settings") })
                }
            }
        }
    }
    if (showAdd) AlertDialog(onDismissRequest = { showAdd = false }, title = { Text("Add event · " + selected.toString()) }, text = {
        Column { OutlinedTextField(title, { title = it }, label = { Text("Event title") }, singleLine = true); Spacer(Modifier.height(8.dp)); OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }) }
    }, confirmButton = { TextButton(onClick = { if (title.isNotBlank()) { val e = AioEvent(System.currentTimeMillis(), selected.toString(), title.trim(), note.trim()); events = events + e; saveEvents(prefs, events); notifySaved(context, e.title); title = ""; note = ""; showAdd = false } }) { Text("Save") } }, dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } })
}

@Composable private fun GlassCard(color: Color, dark: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(color).border(1.dp, (if (dark) Color.White else Color(0xFF718096)).copy(alpha = .15f), RoundedCornerShape(23.dp)).padding(14.dp), content = content)
}
@Composable private fun DateTile(label: String, value: String, color: Color, fg: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(color).padding(10.dp)) { Text(label, color = Muted, fontSize = 10.sp); Text(value, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}
private fun bn(value: Int) = value.toString().map { "০১২৩৪৫৬৭৮৯"[it.digitToInt()] }.joinToString("")
private fun banglaDate(date: LocalDate): String {
    val start = if (date >= LocalDate.of(date.year, 4, 14)) LocalDate.of(date.year, 4, 14) else LocalDate.of(date.year - 1, 4, 14)
    val names = listOf("বৈশাখ","জ্যৈষ্ঠ","আষাঢ়","শ্রাবণ","ভাদ্র","আশ্বিন","কার্তিক","অগ্রহায়ণ","পৌষ","মাঘ","ফাল্গুন","চৈত্র")
    val lengths = listOf(31,31,31,31,31,30,30,30,30,30,if (date.isLeapYear) 30 else 29,30)
    var offset = java.time.temporal.ChronoUnit.DAYS.between(start, date).toInt()
    var index = 0
    while (index < 11 && offset >= lengths[index]) { offset -= lengths[index]; index++ }
    val year = if (date >= LocalDate.of(date.year, 4, 14)) date.year - 593 else date.year - 594
    return bn(offset + 1) + " " + names[index] + " " + bn(year)
}
private fun hijriDate(date: LocalDate): String = try {
    val fmt = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH).withChronology(java.time.chrono.HijrahChronology.INSTANCE)
    fmt.format(HijrahDate.from(date)) + " AH"
} catch (_: Exception) { "Hijri date unavailable" }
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
    if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    val n = NotificationCompat.Builder(context, "aio_events").setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("AIO Calendar").setContentText("Event saved: " + title).setAutoCancel(true).build()
    NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), n)
}
private suspend fun refreshOnline(): Pair<String, String> = withContext(Dispatchers.IO) {
    val client = OkHttpClient()
    var prayerText = "Prayer times unavailable. Refresh when online."
    var holidayText = "Bangladesh holiday data unavailable."
    try {
        val req = Request.Builder().url("https://api.aladhan.com/v1/timingsByCity?city=Chittagong&country=Bangladesh&method=1").build()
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
