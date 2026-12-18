package app.deardecember

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deardecember.core.DailyBanner
import app.deardecember.core.Landscape
import app.deardecember.core.Landscapes
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Compile-time references keep the assets available when Android resource shrinking is enabled.
private val sceneDrawables = mapOf(
    "scene_autumn_reflections_evening" to R.drawable.scene_autumn_reflections_evening,
    "scene_autumn_reflections_morning" to R.drawable.scene_autumn_reflections_morning,
    "scene_autumn_reflections_night" to R.drawable.scene_autumn_reflections_night,
    "scene_autumn_reflections_noon" to R.drawable.scene_autumn_reflections_noon,
    "scene_coastal_escape_evening" to R.drawable.scene_coastal_escape_evening,
    "scene_coastal_escape_morning" to R.drawable.scene_coastal_escape_morning,
    "scene_coastal_escape_night" to R.drawable.scene_coastal_escape_night,
    "scene_coastal_escape_noon" to R.drawable.scene_coastal_escape_noon,
    "scene_desert_serenity_evening" to R.drawable.scene_desert_serenity_evening,
    "scene_desert_serenity_morning" to R.drawable.scene_desert_serenity_morning,
    "scene_desert_serenity_night" to R.drawable.scene_desert_serenity_night,
    "scene_desert_serenity_noon" to R.drawable.scene_desert_serenity_noon,
    "scene_japanese_garden_evening" to R.drawable.scene_japanese_garden_evening,
    "scene_japanese_garden_morning" to R.drawable.scene_japanese_garden_morning,
    "scene_japanese_garden_night" to R.drawable.scene_japanese_garden_night,
    "scene_japanese_garden_noon" to R.drawable.scene_japanese_garden_noon,
    "scene_mountain_journey_evening" to R.drawable.scene_mountain_journey_evening,
    "scene_mountain_journey_morning" to R.drawable.scene_mountain_journey_morning,
    "scene_mountain_journey_night" to R.drawable.scene_mountain_journey_night,
    "scene_mountain_journey_noon" to R.drawable.scene_mountain_journey_noon,
    "scene_spring_awakening_evening" to R.drawable.scene_spring_awakening_evening,
    "scene_spring_awakening_morning" to R.drawable.scene_spring_awakening_morning,
    "scene_spring_awakening_night" to R.drawable.scene_spring_awakening_night,
    "scene_spring_awakening_noon" to R.drawable.scene_spring_awakening_noon,
    "scene_winter_stillness_evening" to R.drawable.scene_winter_stillness_evening,
    "scene_winter_stillness_morning" to R.drawable.scene_winter_stillness_morning,
    "scene_winter_stillness_night" to R.drawable.scene_winter_stillness_night,
    "scene_winter_stillness_noon" to R.drawable.scene_winter_stillness_noon,
)

internal fun sceneDrawable(key: String?, hour: Int) = sceneDrawables.getValue(Landscapes.artwork(key, hour))

@Composable
internal fun rememberDailyBanner(today: LocalDate): DailyBanner {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("daily_banner", 0) }
    val previous = remember(prefs, today) { prefs.getString("selection", null) }
    val daily = remember(prefs, today) { DailyBanner(today.toString(), previous) }
    SideEffect {
        if (prefs.getString("selection", null) != daily.encoded) {
            prefs.edit().putString("selection", daily.encoded).apply()
        }
    }
    return daily
}

@Composable
fun DayBanner(date: LocalDate, ui: ScreenState) {
    val journal = ui.journal
    val hour = ui.now.hour
    val daily = rememberDailyBanner(ui.today)
    val words = daily.greeting(hour, journal.name)
    val night = words.period == "night"
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val ink = if (dark || night) Color(0xfffff5db) else Color(0xff173f33)
    val wash = if (dark) {
        Brush.horizontalGradient(0f to Color(0xf00b191f), .39f to Color(0xcc0b191f),
            .53f to Color(0xad0b191f), .84f to Color(0x1f0b191f))
    } else if (night) {
        Brush.horizontalGradient(0f to Color(0xe612213a), .41f to Color(0x97142643), .69f to Color(0x00142643))
    } else {
        Brush.horizontalGradient(0f to Color(0xeeffefd6), .39f to Color(0xaaffefd6), .67f to Color(0x00ffefd6))
    }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(380f / 210f)) {
        Image(painterResource(sceneDrawable(daily.landscape(journal.landscape).key, hour)), null, Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(wash))
        val w = maxWidth.value
        Column(Modifier.padding(start = (w * .05f).dp, top = (w * .046f).dp)
            .width((w * .54f).dp)) {
            Text(date.format(DateTimeFormatter.ofPattern("EEEE d MMMM")),
                color = ink, fontWeight = FontWeight.Medium,
                fontSize = (w * .0355f).sp, lineHeight = (w * .0497f).sp)
            Spacer(Modifier.height((w * .019f).dp))
            val size = (w * .074f).sp
            Text(words.lead, fontFamily = FontFamily.Serif, color = ink,
                fontSize = size, lineHeight = size * 1.04f)
            Text(words.accent, fontFamily = FontFamily.Serif, color = ink, fontStyle = FontStyle.Italic,
                fontSize = size, lineHeight = size * 1.04f)
        }
    }
}

@Composable
private fun SceneThumbnail(scene: Landscape, hour: Int) {
    val id = sceneDrawable(scene.key, hour)
    val resources = LocalContext.current.resources
    val image = remember(id, resources) {
        BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inSampleSize = 4 }).asImageBitmap()
    }
    Image(image, null, Modifier.width(88.dp).aspectRatio(380f / 210f).clip(RoundedCornerShape(8.dp)))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandscapePreferences(ui: ScreenState) {
    val journal = ui.journal
    val shuffle = journal.landscape == "shuffle"
    val scene = rememberDailyBanner(ui.today).landscape(journal.landscape)
    val hour = ui.now.hour
    var choosing by rememberSaveable { mutableStateOf(false) }
    Text("Today banner", style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth().toggleable(journal.showLandscape, role = Role.Switch,
        onValueChange = { ui.store.preferences(showLandscape = it) }), verticalAlignment = Alignment.CenterVertically) {
        Text("Show landscape", Modifier.weight(1f))
        Switch(checked = journal.showLandscape, onCheckedChange = null)
    }
    if (journal.showLandscape) {
        Row(Modifier.fillMaxWidth().toggleable(shuffle, role = Role.Switch,
            onValueChange = { ui.store.preferences(landscape = if (it) "shuffle" else scene.key) }),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Shuffle")
                Text("A different landscape each day", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = shuffle, onCheckedChange = null)
        }
        Card(onClick = { choosing = true }, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                SceneThumbnail(scene, hour)
                Text(scene.title, Modifier.weight(1f))
                Icon(painterResource(R.drawable.ic_next), "Choose landscape")
            }
        }
    }
    Text("The scene changes with the time of day. Hiding it also hides the greeting.",
        style = MaterialTheme.typography.bodySmall)
    if (choosing) {
        ModalBottomSheet(onDismissRequest = { choosing = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Text(if (shuffle) "Choose a fixed landscape" else "Choose landscape", Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleLarge)
            LazyColumn(Modifier.selectableGroup(), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(Landscapes.choices, key = { it.key }) { item ->
                    val selected = !shuffle && item.key == scene.key
                    Row(Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = {
                        ui.store.preferences(landscape = item.key)
                        choosing = false
                    }).padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        SceneThumbnail(item, hour)
                        Text(item.title, Modifier.weight(1f))
                        RadioButton(selected, onClick = null)
                    }
                }
            }
        }
    }
}
