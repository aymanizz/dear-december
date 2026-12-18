package app.deardecember

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import app.deardecember.core.GoalIcons

internal fun goalDrawable(key: String) = when (key) {
    "book" -> R.drawable.book
    "shoe" -> R.drawable.shoe
    "water" -> R.drawable.water
    "star" -> R.drawable.star
    "sprout" -> R.drawable.sprout
    "heart" -> R.drawable.heart
    "weights" -> R.drawable.weights
    "bicycle" -> R.drawable.bicycle
    "summit" -> R.drawable.summit
    "moon" -> R.drawable.moon
    "coins" -> R.drawable.coins
    "cottage" -> R.drawable.cottage
    "fruit" -> R.drawable.fruit
    "coffee" -> R.drawable.coffee
    "pencil" -> R.drawable.pencil
    "palette" -> R.drawable.palette
    "camera" -> R.drawable.camera
    "guitar" -> R.drawable.guitar
    "plane" -> R.drawable.plane
    else -> R.drawable.lotus
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalIconField(goal: Goal, choose: (String) -> Unit) {
    var open by rememberSaveable(goal.id) { mutableStateOf(false) }
    val current = goal.displayIcon
    Surface(onClick = { open = true }, shape = RoundedCornerShape(16.dp), modifier = wide) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Art(goal)
            Column(Modifier.weight(1f)) {
                Text("Goal icon", style = MaterialTheme.typography.labelMedium)
                Text(current.label)
            }
            Text("Change", color = MaterialTheme.colorScheme.primary)
        }
    }
    if (!open) return
    fun select(key: String) {
        choose(key)
        open = false
    }
    ModalBottomSheet(
        onDismissRequest = { open = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        val suggestion = GoalIcons.resolve(null, goal.title)
        Text("Goal icon", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge)
        TextButton({ select(suggestion.key) }, Modifier.padding(horizontal = 10.dp)) {
            Image(painterResource(goalDrawable(suggestion.key)), null, Modifier.size(26.dp))
            Spacer(Modifier.width(8.dp))
            Text("Use suggested icon · ${suggestion.label}")
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(76.dp), modifier = wide.heightIn(max = 480.dp),
            contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(GoalIcons.choices, key = { it.key }) { icon ->
                val active = current.key == icon.key
                Surface(selected = active, onClick = { select(icon.key) },
                    modifier = Modifier.semantics { role = Role.RadioButton },
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(painterResource(goalDrawable(icon.key)), null, Modifier.size(40.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(icon.label, style = MaterialTheme.typography.labelSmall)
                        }
                        if (active) Icon(painterResource(R.drawable.ic_check), null,
                            Modifier.align(Alignment.TopEnd).padding(4.dp).size(16.dp))
                    }
                }
            }
        }
    }
}
