package app.deardecember

import android.app.*
import android.content.*
import android.util.AtomicFile
import org.json.JSONObject
import java.time.*

class Reminders : BroadcastReceiver() {
    companion object {
        private const val DUE = "app.deardecember.REMINDER"
        private const val CHANNEL = "daily-check-ins"
        private const val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        fun schedule(context: Context, journal: Journal) {
            val alarm = context.getSystemService(AlarmManager::class.java) ?: return
            val now = appNow(context)
            val next = journal.goals.filter { it.reminder.isNotEmpty() && !it.archived }.map { g ->
                val day = maxOf(now.toLocalDate(), g.created, g.paused.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) } ?: now.toLocalDate())
                val t = day.atTime(LocalTime.parse(g.reminder)).atZone(now.zone)
                if (t > now) t else t.plusDays(1)
            }.minOrNull()
            val intent = Intent(context, Reminders::class.java).setAction(DUE)
                .putExtra("due", next?.toLocalDateTime()?.toString())
            val pending = PendingIntent.getBroadcast(context, 16, intent, flags)
            alarm.cancel(pending)
            if (next != null) alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis()+Duration.between(now,next).toMillis(), pending)
        }
    }
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        Thread {
            try {
                val file = AtomicFile(context.noBackupFilesDir.resolve("journal.json"))
                val journal = decode(JSONObject(String(file.readFully())))
                schedule(context, journal)
                if (intent.action != DUE) return@Thread
                val due = LocalDateTime.parse(intent.getStringExtra("due") ?: return@Thread)
                val day = appNow(context).toLocalDate()
                if (day != due.toLocalDate() || journal.goals.none {
                        it.active(day) && !it.upcoming(day) && it.reminder == due.toLocalTime().toString() && !journal.stats(it, day).done
                    }) return@Thread
                val manager = context.getSystemService(NotificationManager::class.java) ?: return@Thread
                manager.createNotificationChannel(NotificationChannel(CHANNEL, "Daily check-ins", NotificationManager.IMPORTANCE_DEFAULT))
                if (!manager.areNotificationsEnabled()) return@Thread
                val open = PendingIntent.getActivity(context, 1, Intent(context, MainActivity::class.java), flags)
                manager.notify(17, Notification.Builder(context, CHANNEL)
                    .setSmallIcon(android.R.drawable.ic_dialog_email)
                    .setContentTitle("Dear December").setContentText("A moment for your goals")
                    .setAutoCancel(true).setContentIntent(open).build())
            } catch (_: Exception) {
                // A locked store or revoked permission is reconciled on foreground.
            } finally { result.finish() }
        }.start()
    }
}
