package com.orion.aio_calendar

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.json.JSONArray
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar

class AioEventReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("event_id", 0L)
        val title = intent.getStringExtra("event_title") ?: "Calendar event"
        ensureChannel(context)
        val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val contentIntent = PendingIntent.getActivity(context, id.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, "aio_events")
            .setSmallIcon(R.drawable.ic_calendar_mark)
            .setContentTitle("AIO Calendar · Event reminder")
            .setContentText(title)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$title · Today"))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        if (context.getSharedPreferences("aio_local", Context.MODE_PRIVATE).getBoolean("notifications", true)) {
            runCatching { NotificationManagerCompat.from(context).notify(id.hashCode(), notification) }
        }
    }

    companion object {
        fun schedule(context: Context, id: Long, date: String, title: String) {
            val day = runCatching { LocalDate.parse(date) }.getOrNull() ?: return
            val trigger = day.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (trigger <= System.currentTimeMillis()) return
            val intent = Intent(context, AioEventReminderReceiver::class.java)
                .putExtra("event_id", id).putExtra("event_title", title)
            val pending = PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }

        fun cancel(context: Context, id: Long) {
            val intent = Intent(context, AioEventReminderReceiver::class.java)
            val pending = PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            if (pending != null) (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        }

        fun rescheduleAll(context: Context) {
            val prefs = context.getSharedPreferences("aio_local", Context.MODE_PRIVATE)
            val array = runCatching { JSONArray(prefs.getString("events", "[]")) }.getOrNull() ?: return
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                schedule(context, item.optLong("id"), item.optString("date"), item.optString("title"))
            }
        }

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= 26) {
                val manager = context.getSystemService(NotificationManager::class.java)
                manager.createNotificationChannel(NotificationChannel("aio_events", "AIO Calendar reminders", NotificationManager.IMPORTANCE_DEFAULT))
            }
        }
    }
}

class AioCalendarBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) AioEventReminderReceiver.rescheduleAll(context)
    }
}
