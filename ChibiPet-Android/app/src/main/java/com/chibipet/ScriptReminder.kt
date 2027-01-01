package com.chibipet

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class ScriptReminder(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val message: String,
    val enabled: Boolean = true
)

object ScriptReminderStore {
    private const val PREFS = "chibi_pet_script_reminders"
    private const val KEY = "items"

    fun all(context: Context): List<ScriptReminder> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                ScriptReminder(
                    item.optInt("id"), item.optInt("hour"), item.optInt("minute"),
                    item.optString("message"), item.optBoolean("enabled", true)
                ).takeIf { it.id != 0 && it.hour in 0..23 && it.minute in 0..59 && it.message.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, items: List<ScriptReminder>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().put("id", item.id).put("hour", item.hour)
                .put("minute", item.minute).put("message", item.message).put("enabled", item.enabled))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
        items.forEach { if (it.enabled) schedule(context, it) else cancel(context, it.id) }
    }

    fun schedule(context: Context, reminder: ScriptReminder) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarm.canScheduleExactAlarms()) return
        val intent = Intent(context, ScriptReminderReceiver::class.java).putExtra("reminder_id", reminder.id)
        val pending = PendingIntent.getBroadcast(
            context, reminder.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, reminder.hour)
            set(Calendar.MINUTE, reminder.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
    }

    fun cancel(context: Context, id: Int) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScriptReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, id, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) alarm.cancel(pending)
    }
}

class ScriptReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("reminder_id", 0)
        val reminder = ScriptReminderStore.all(context).firstOrNull { it.id == id && it.enabled } ?: return
        val serviceIntent = Intent(context, PetOverlayService::class.java)
            .setAction(PetOverlayService.ACTION_SCRIPT_REMINDER)
            .putExtra(PetOverlayService.EXTRA_SCRIPT_MESSAGE, reminder.message)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(serviceIntent)
            else context.startService(serviceIntent)
        }
        ScriptReminderStore.schedule(context, reminder)
    }
}
