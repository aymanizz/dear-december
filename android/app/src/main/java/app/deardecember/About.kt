package app.deardecember

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

@Composable
fun About(ui: ScreenState) {
    val context = LocalContext.current
    fun open(page: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, "https://aymanizz.github.io/dear-december/$page/".toUri()))
        } catch (_: ActivityNotFoundException) {
            ui.store.error = "Open a browser and visit aymanizz.github.io/dear-december/$page/"
        }
    }
    Text("Dear December", style = MaterialTheme.typography.headlineSmall)
    Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
    TextButton({ open("privacy") }) { Text("Privacy policy") }
    TextButton({ open("support") }) { Text("Help and support") }
    TextButton({ ui.push("licenses") }) { Text("Open source licenses") }
    DeleteData(ui.store)
}

@Composable
fun Licenses() {
    val assets = LocalContext.current.assets
    SelectionContainer {
        Text(remember { assets.open("licenses/dear-december.txt").bufferedReader().use { it.readText() } })
    }
    Text("Material Symbols by Google, AndroidX, Material 3, Kotlin and kotlinx.coroutines", style = MaterialTheme.typography.titleMedium)
    SelectionContainer {
        Text(remember { assets.open("licenses/material-symbols.txt").bufferedReader().use { it.readText() } })
    }
}
