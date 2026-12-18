package app.deardecember

import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.time.*

private val Context.debuggable get() = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
private val Context.clockPrefs get() = getSharedPreferences("debug_clock", Context.MODE_PRIVATE)
internal fun appNow(context: Context): ZonedDateTime {
    val system = ZonedDateTime.now()
    return if (context.debuggable) system.plusSeconds(context.clockPrefs.getLong("offset", 0)) else system
}

@Composable fun DebugClockPanel(ui: ScreenState) {
    val context = LocalContext.current
    if (!context.debuggable) return
    val selected = ui.now
    fun use(date: LocalDateTime?) {
        val system = ZonedDateTime.now()
        val offset = date?.let { Duration.between(system, it.atZone(system.zone)).seconds } ?: 0L
        context.clockPrefs.edit().putLong("offset",offset).apply()
        ui.refreshClock()
        Reminders.schedule(context,ui.journal)
    }
    Text("Debug clock",style = MaterialTheme.typography.titleMedium)
    Text("Only the app clock changes. Entries saved during testing stay in your journal.")
    DateButton("Date",selected.toLocalDate(), LocalDate.of(1900,1,1),LocalDate.of(2199,12,31)) {
        use(it.atTime(selected.toLocalTime()))
    }
    OutlinedButton({
        TimePickerDialog(context,{ _,h,m -> use(ui.today.atTime(h,m)) },selected.hour,selected.minute,true).show()
    }) { Text("Time · ${selected.toLocalTime().withSecond(0).withNano(0)}") }
    TextButton({ use(null) }) { Text("Reset to device time") }
}
