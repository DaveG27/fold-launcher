package com.daveg27.fold.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daveg27.fold.Apps
import com.daveg27.fold.BuildConfig
import com.daveg27.fold.Ha
import com.daveg27.fold.LauncherActivity
import com.daveg27.fold.LauncherState
import com.daveg27.fold.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(act: LauncherActivity, s: LauncherState, accent: Color) {
    var url by remember { mutableStateOf(Prefs.haUrl) }
    var token by remember { mutableStateOf(Prefs.haToken) }
    var heating by remember { mutableStateOf(Prefs.heating) }
    var weather by remember { mutableStateOf(Prefs.weather) }
    var camera by remember { mutableStateOf(Prefs.camera) }
    var tiles by remember { mutableStateOf(Prefs.tiles.joinToString("\n")) }
    var result by remember { mutableStateOf("") }
    var pickPw by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun save() {
        Prefs.haUrl = url; Prefs.haToken = token
        Prefs.heating = heating; Prefs.weather = weather; Prefs.camera = camera
        Prefs.tiles = tiles.lines().map { it.trim() }.filter { it.contains('.') }
        act.prefsChanged()
    }
    // closing with Back saves too
    DisposableEffect(Unit) { onDispose { save() } }

    Column(
        Modifier.fillMaxSize().background(C.bg).safeDrawingPadding().padding(horizontal = 18.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Settings", color = accent, fontSize = 30.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            IconButton(onClick = { save(); s.settings.value = false }) { Icon(Icons.Rounded.Close, "Close settings", tint = C.dim) }
        }

        Button(onClick = { act.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = C.bg), modifier = Modifier.fillMaxWidth()) {
            Text("Make Fold your home screen")
        }

        Label("Home Assistant")
        Field("Address", url, "http://192.168.1.x:8123  or your Nabu Casa link") { url = it }
        Field("Long-lived access token", token, "HA › your profile › Security › Create token", password = true) { token = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = {
                save(); result = "Testing…"
                scope.launch { result = withContext(Dispatchers.IO) { Ha.test() } }
            }) { Text("Test connection") }
            Text("  $result", color = if (result == "Connected") C.green else C.dim, fontSize = 14.sp)
        }
        Field("Heating (climate entity)", heating) { heating = it }
        Field("Weather entity", weather) { weather = it }
        Field("Camera on the big screen", camera) { camera = it }
        Text("Tiles: one entity per line, in order", color = C.dim, fontSize = 13.sp)
        OutlinedTextField(tiles, { tiles = it }, minLines = 4, modifier = Modifier.fillMaxWidth())

        Label("Look")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            C.accents.forEachIndexed { i, c ->
                Box(Modifier.size(44.dp).clip(CircleShape).background(c)
                    .border(3.dp, if (Prefs.accent == i) Color.White else Color.Transparent, CircleShape)
                    .clickable { Prefs.accent = i; act.prefsChanged() })
            }
        }

        Label("Vault")
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.card).clickable { pickPw = true }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Password app", color = Color.White, fontSize = 16.sp)
                Text(Apps.find(Prefs.passwordPkg)?.label ?: "Bitwarden (not installed yet)", color = C.dim, fontSize = 13.sp)
            }
            Text("Change", color = accent)
        }
        Text("Panels and Telegram groups are edited inside the Vault (long-press the clock).", color = C.dim, fontSize = 13.sp)

        Label("App")
        OutlinedButton(onClick = { act.checkUpdate(force = true) }) { Text("Check for updates") }
        Text("Fold ${BuildConfig.VERSION_NAME}", color = C.dim, fontSize = 13.sp)
        Spacer(Modifier.size(30.dp))
    }

    if (pickPw) {
        AlertDialog(
            onDismissRequest = { pickPw = false },
            containerColor = C.card2,
            title = { Text("Password app", color = Color.White) },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(s.apps.value, key = { it.pkg + it.activity }) { a ->
                        Row(Modifier.fillMaxWidth().clickable { Prefs.passwordPkg = a.pkg; pickPw = false; act.prefsChanged() }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Image(a.icon, null, Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
                            Text("  ${a.label}", color = Color.White)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickPw = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Field(label: String, value: String, hint: String = "", password: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true,
        placeholder = { if (hint.isNotEmpty()) Text(hint, fontSize = 13.sp) },
        visualTransformation = if (password && value.isNotEmpty()) androidx.compose.ui.text.input.PasswordVisualTransformation()
            else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else KeyboardType.Uri),
        modifier = Modifier.fillMaxWidth()
    )
}
