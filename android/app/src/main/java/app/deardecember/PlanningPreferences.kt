package app.deardecember

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun PlanningPrompt(ui: ScreenState) {
    if (!ui.journal.needsDecemberPlan(ui.today)) return
    Card(onClick = { ui.push("start") }, modifier = wide, colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Plan for ${letterYear(ui.today)}", style = MaterialTheme.typography.titleMedium)
            Text("Choose a goal to start in January.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun PlanningPreferences(ui: ScreenState) {
    val context = LocalContext.current
    val manager = context.getSystemService(NotificationManager::class.java)
    var denied by remember { mutableStateOf(false) }
    fun save(on: Boolean) {
        denied = false
        ui.store.save(ui.journal.copy(planningReminder = on))
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) save(true) else denied = true
    }
    Row(wide, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text("December planning reminder", style = MaterialTheme.typography.titleMedium)
            Text("On 1 December, remind me if I haven’t set a goal for next year.", style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = ui.journal.planningReminder, enabled = !ui.store.busy, onCheckedChange = { on ->
            when {
                !on || manager?.areNotificationsEnabled() == true -> save(on)
                Build.VERSION.SDK_INT >= 33 -> request.launch(Manifest.permission.POST_NOTIFICATIONS)
                else -> denied = true
            }
        })
    }
    if (denied || ui.journal.planningReminder && manager?.areNotificationsEnabled() != true) {
        TextButton({
            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }) { Text("Allow notifications in Android settings") }
    }
}
