package app.deardecember

import android.app.*
import android.content.*
import android.util.AtomicFile
import org.json.JSONObject
import java.time.*

class Reminders : BroadcastReceiver() {
    companion object {
        private const val DUE = "app.deardecember.REMINDER"
        private const val PLAN = "app.deardecember.PLANNING"
        private fun delivery(context: Context) = context.getSharedPreferences("local_alerts", Context.MODE_PRIVATE)
        private fun shifted(context: Context) =
            (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0 &&
            context.getSharedPreferences("debug_clock", Context.MODE_PRIVATE).getLong("offset", 0) != 0L
        private const val CHANNEL = "daily-check-ins"
        private const val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        fun schedule(context: Context, journal: Journal) {
            val alarm = context.getSystemService(AlarmManager::class.java) ?: return
            val planIntent = Intent(context, Reminders::class.java).setAction(PLAN)
            val planning = PendingIntent.getBroadcast(context, 18, planIntent, flags)
            alarm.cancel(planning)
            val now = appNow(context)
            val alert = journal.nextPlanningAlert(now, delivery(context).getInt("planYear", 0))
            val manager = context.getSystemService(NotificationManager::class.java)
            if (alert != null && !shifted(context) && manager?.areNotificationsEnabled() == true &&
                manager.getNotificationChannel("december-planning")?.importance != NotificationManager.IMPORTANCE_NONE) {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alert.toInstant().toEpochMilli(), planning)
            }
            val next = journal.goals.filter { it.reminder.isNotEmpty() && !it.archived }.map { g ->
                val day = maxOf(now.toLocalDate(), g.created, g.paused.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) } ?: now.toLocalDate())
                val t = day.atTime(LocalTime.parse(g.reminder)).atZone(now.zone)
                if (t > now) t else t.plusDays(1)
            }.minOrNull()
            val intent = Intent(context, Reminders::class.java).setAction(DUE)
                .putExtra("due", next?.toLocalDateTime()?.toString())
            val pending = PendingIntent.getBroadcast(context, 16, intent, flags)
            alarm.cancel(pending)
            if (next != null && !shifted(context)) alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis()+Duration.between(now,next).toMillis(), pending)
        }
    }
    private fun deliverPlanning(context: Context, journal: Journal) = synchronized(Reminders::class.java) {
        val now = appNow(context)
        val day = now.toLocalDate()
        val year = day.year + 1
        if (!journal.planningReminder || !journal.needsDecemberPlan(day) || day.dayOfMonth != 1 ||
            now.hour < 9 || delivery(context).getInt("planYear", 0) >= year) return@synchronized
        val manager = context.getSystemService(NotificationManager::class.java) ?: return@synchronized
        val channel = "december-planning"
        manager.createNotificationChannel(NotificationChannel(channel, "December planning", NotificationManager.IMPORTANCE_DEFAULT))
        if (!manager.areNotificationsEnabled() ||
            manager.getNotificationChannel(channel)?.importance == NotificationManager.IMPORTANCE_NONE) return@synchronized
        val open = PendingIntent.getActivity(context, 19, Intent(context, MainActivity::class.java), flags)
        manager.notify(19, Notification.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle("Dear December").setContentText("What would you love to do in $year?")
            .setOnlyAlertOnce(true).setAutoCancel(true).setContentIntent(open).build())
        delivery(context).edit().putInt("planYear", year).commit()
    }

    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        Thread { synchronized(journalFileLock) {
            try {
                val file = AtomicFile(context.noBackupFilesDir.resolve("journal.json"))
                val journal = decode(JSONObject(String(file.readFully())))
                schedule(context, journal)
                if (shifted(context)) return@Thread
                if (intent.action == PLAN) {
                    deliverPlanning(context, journal)
                    schedule(context, journal)
                    return@Thread
                }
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
        } }.start()
    }
}
