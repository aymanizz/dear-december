package app.deardecember

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppHeader(ui: ScreenState) {
    val title = when (ui.page) {
        "home" -> listOf("Today","My goals","My year","Insights","")[ui.tab]
        "profile" -> "My preferences"
        "backup" -> "Back up and restore"
        "about" -> "About"
        "licenses" -> "Open source licenses"
        "history" -> "Activity history"
        "detail" -> "Goal details"
        "date" -> "Review a day"
        "plan" -> if (ui.journal.find(ui.draft.id) != null) "Edit your plan" else "Your suggested plan"
        "reflect" -> "December memories"
        "celebrate" -> "A moment to keep"
        "clarify" -> "Reading"
        "start" -> if (ui.journal.started) "New goal" else ""
        else -> ""
    }
    TopAppBar(
        title = {
            if (title.isNotEmpty()) Text(title)
            else Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.envelope), null, Modifier.size(30.dp))
                Spacer(Modifier.width(8.dp))
                Text("Dear December", color = MaterialTheme.colorScheme.primary,
                    fontSize = 22.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif)
            }
        },
        navigationIcon = {
            if (ui.stack.isNotEmpty()) IconButton(onClick = { ui.back() }) {
                Icon(painterResource(R.drawable.ic_back), "Back")
            }
        },
        actions = {
            if (ui.page == "home") {
                if (ui.tab == 1) IconButton({ ui.push("start") }) {
                    Icon(painterResource(R.drawable.ic_plus), "Add goal")
                }
                IconButton({ ui.push("profile") }) {
                    Icon(painterResource(R.drawable.ic_profile), "Profile")
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
    )
}
