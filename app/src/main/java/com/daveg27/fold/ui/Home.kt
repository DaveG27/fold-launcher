package com.daveg27.fold.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daveg27.fold.Apps
import com.daveg27.fold.Ha
import com.daveg27.fold.LauncherActivity
import com.daveg27.fold.LauncherState
import com.daveg27.fold.Prefs
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun Home(act: LauncherActivity, s: LauncherState, wide: Boolean, accent: Color) {
    var dragged = 0f
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        if (dragged < -120f) s.drawer.value = true
                        else if (dragged > 160f) act.pullDownNotifications()
                    }
                ) { _, dy -> dragged += dy }
            }
            .safeDrawingPadding()
            .padding(horizontal = if (wide) 24.dp else 18.dp, vertical = 12.dp)
    ) {
        if (wide) Inner(act, s, accent) else Cover(act, s, accent)
    }
}

// ------------------------------------------------------------------ folded (cover screen)

@Composable
private fun Cover(act: LauncherActivity, s: LauncherState, accent: Color) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TopBar(act, s, accent)
        Clock(act, accent, big = true)
        Drives(act, accent, wide = false)
        HomePanel(act, s, accent, columns = 3)
        Spacer(Modifier.weight(1f))
        Dock(act, s, accent)
        SwipeHint(s)
    }
}

// ------------------------------------------------------------------ unfolded (inner screen)

@Composable
private fun Inner(act: LauncherActivity, s: LauncherState, accent: Color) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TopBar(act, s, accent)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.weight(1f)) { Clock(act, accent, big = false) }
            SearchPill(Modifier.width(300.dp)) { s.drawer.value = true }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                CameraCard(act, s, Modifier.weight(1f).fillMaxWidth())
                Drives(act, accent, wide = true)
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                HomePanel(act, s, accent, columns = 2)
            }
        }
        Dock(act, s, accent)
        SwipeHint(s)
    }
}

// ------------------------------------------------------------------ pieces

@Composable
private fun TopBar(act: LauncherActivity, s: LauncherState, accent: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val u = s.update.value
        if (u != null) {
            Row(
                Modifier.clip(RoundedCornerShape(18.dp)).background(accent).clickable { act.installUpdate() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.SystemUpdate, null, tint = C.bg, modifier = Modifier.size(18.dp))
                Text(if (s.updating.value) "  Downloading…" else "  Update to ${u.name}", color = C.bg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = { s.settings.value = true }) {
            Icon(Icons.Rounded.Settings, "Launcher settings", tint = C.dim)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Clock(act: LauncherActivity, accent: Color, big: Boolean) {
    val now by produceState(Date()) { while (true) { value = Date(); delay(1000) } }
    val time = SimpleDateFormat("HH:mm", Locale.UK).format(now)
    val date = SimpleDateFormat("EEE d MMM", Locale.UK).format(now).uppercase()
    val w = act.state.entities[Prefs.weather]
    val weather = w?.let { e ->
        val t = e.attrs.optDouble("temperature", Double.NaN)
        (if (!t.isNaN()) "${Math.round(t)}° " else "") + e.state.replace("-", " ").replace("partlycloudy", "partly cloudy").uppercase()
    }
    val pulse = rememberInfiniteTransition(label = "pulse").animateFloat(0.35f, 1f,
        infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "a")
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f).combinedClickable(
            onClick = { Apps.launchPkg(act, "com.sec.android.app.clockpackage") },
            onLongClick = { act.openVault() }
        )) {
            Text(time, color = accent, style = TextStyle(
                fontSize = if (big) 88.sp else 64.sp, fontWeight = FontWeight.Medium, letterSpacing = (-3).sp,
                lineHeight = if (big) 88.sp else 64.sp,
                shadow = Shadow(accent.copy(alpha = 0.55f), blurRadius = 36f)
            ))
            Text(date + (weather?.let { " · $it" } ?: ""), color = C.dim, fontSize = 14.sp, letterSpacing = 1.sp)
        }
        Box(Modifier.padding(top = 14.dp).size(10.dp).alpha(pulse.value).clip(CircleShape)
            .background(if (Ha.configured && !act.state.haError.value) C.green else C.dim))
    }
}

@Composable
private fun SearchPill(modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(48.dp).clip(RoundedCornerShape(24.dp)).background(C.card)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, null, tint = C.dim, modifier = Modifier.size(20.dp))
        Text("  Search apps", color = C.dim, fontSize = 15.sp)
    }
}

@Composable
private fun Drives(act: LauncherActivity, accent: Color, wide: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label("Zipvia")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DriveButton(Modifier.weight(1.3f), Icons.Rounded.Work, "Work", "Drive there", accent, filled = true) {
                Apps.zipvia(act, "com.daveg.apex.GO_WORK")
            }
            DriveButton(Modifier.weight(1f), Icons.Rounded.Home, "Home", "Drive home", accent, filled = false) {
                Apps.zipvia(act, "com.daveg.apex.GO_HOME")
            }
            DriveButton(Modifier.weight(1f), Icons.Rounded.Navigation, "Zipvia", "Open", C.amber, filled = false) {
                Apps.zipvia(act, null)
            }
        }
    }
}

@Composable
private fun DriveButton(modifier: Modifier, icon: ImageVector, title: String, sub: String, col: Color, filled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .shadow(if (filled) 18.dp else 0.dp, shape, ambientColor = col, spotColor = col)
            .clip(shape)
            .background(if (filled) col else C.card)
            .border(1.dp, col.copy(alpha = if (filled) 0f else 0.4f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, null, tint = if (filled) C.bg else col, modifier = Modifier.size(22.dp))
        Text(title, color = if (filled) C.bg else Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(sub, color = if (filled) C.bg.copy(alpha = 0.8f) else C.dim, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun ColumnScope.HomePanel(act: LauncherActivity, s: LauncherState, accent: Color, columns: Int) {
    Label("Home")
    if (!Ha.configured) {
        Card(C.magenta, Modifier.fillMaxWidth().clickable { s.settings.value = true }) {
            Column {
                Text("Connect Home Assistant", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text("Tap to add your address and token", color = C.dim, fontSize = 13.sp)
            }
        }
        return
    }
    Spacer(Modifier.height(0.dp))
    HeatingCard(act, s)
    Spacer(Modifier.height(10.dp))
    val tiles = Prefs.tiles
    tiles.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { id -> Tile(act, s, id, Modifier.weight(1f)) }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun HeatingCard(act: LauncherActivity, s: LauncherState) {
    val e = s.entities[Prefs.heating]
    val cur = e?.attrs?.optDouble("current_temperature", Double.NaN) ?: Double.NaN
    val target = e?.attrs?.optDouble("temperature", Double.NaN) ?: Double.NaN
    val heatingNow = e?.attrs?.optString("hvac_action") == "heating"
    Card(C.magenta, Modifier.fillMaxWidth(), fill = Color(0xFF140A18), pad = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Thermostat, null, tint = if (heatingNow) C.magenta else C.dim, modifier = Modifier.size(26.dp))
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(if (cur.isNaN()) "Heating" else "${fmt(cur)}° inside", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    when { e == null -> "Loading…"; e.state == "off" -> "Heating off"; target.isNaN() -> e.state; else -> "Set to ${fmt(target)}°" + if (heatingNow) " · heating" else "" },
                    color = Color(0xFFC9A8D6), fontSize = 13.sp
                )
            }
            RoundBtn(Icons.Rounded.Remove, "Lower heating") { act.nudgeHeating(-0.5) }
            Spacer(Modifier.width(8.dp))
            RoundBtn(Icons.Rounded.Add, "Raise heating") { act.nudgeHeating(0.5) }
        }
    }
}

private fun fmt(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else "%.1f".format(d)

@Composable
private fun RoundBtn(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(C.card2).border(1.dp, C.magenta.copy(alpha = 0.4f), CircleShape)
        .clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = Color.White)
    }
}

@Composable
private fun Tile(act: LauncherActivity, s: LauncherState, id: String, modifier: Modifier) {
    val e = s.entities[id]
    val on = e?.on == true
    val col = when {
        id.startsWith("light.") -> C.amber
        id.contains("socket") || id.contains("heater") -> C.magenta
        else -> C.cyan
    }
    val icon = if (id.startsWith("light.") || !(id.contains("socket") || id.contains("heater"))) Icons.Rounded.Lightbulb else Icons.Rounded.Power
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .height(84.dp)
            .shadow(if (on) 14.dp else 0.dp, shape, ambientColor = col, spotColor = col)
            .clip(shape)
            .background(if (on) col.copy(alpha = 0.16f) else C.card)
            .border(1.dp, col.copy(alpha = if (on) 0.8f else 0.25f), shape)
            .clickable { act.toggle(id) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(icon, null, tint = if (on) col else C.dim, modifier = Modifier.size(22.dp))
        Column {
            Text(e?.name?.let { shortName(it) } ?: id.substringAfter('.').replace('_', ' '), color = Color.White, fontSize = 14.sp,
                fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(when { e == null -> "…"; e.state == "unavailable" -> "Offline"; on -> "On"; else -> "Off" },
                color = if (on) col else C.dim, fontSize = 12.sp)
        }
    }
}

/** "Living room Lamp 1" reads fine; drop repeated words like "Garden Garden". */
private fun shortName(n: String): String {
    val w = n.trim().split(Regex("\\s+"))
    return if (w.size >= 2 && w.size % 2 == 0 && w.subList(0, w.size / 2) == w.subList(w.size / 2, w.size)) w.subList(0, w.size / 2).joinToString(" ") else n.trim()
}

@Composable
private fun CameraCard(act: LauncherActivity, s: LauncherState, modifier: Modifier) {
    val img = s.camera.value
    Card(C.cyan, modifier.clickable {
        if (!Apps.launchPkg(act, "com.tplink.iot")) act.refreshHa()
    }, pad = 0.dp) {
        if (img != null) Image(img, "Camera", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Row(Modifier.padding(14.dp).clip(RoundedCornerShape(12.dp)).background(C.bg.copy(alpha = 0.7f)).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Videocam, null, tint = C.cyan, modifier = Modifier.size(18.dp))
            Text(if (Ha.configured) "  Front garden · tap for Tapo" else "  Camera needs Home Assistant", color = Color.White, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Dock(act: LauncherActivity, s: LauncherState, accent: Color) {
    val apps = s.apps.value
    val dock = Prefs.dock.mapNotNull { p -> apps.firstOrNull { it.pkg == p } }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(C.card)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(26.dp)).padding(12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically
    ) {
        dock.forEach { a -> AppIcon(a, 52.dp) { Apps.launch(act, a) } }
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(accent.copy(alpha = 0.15f))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .clickable { s.drawer.value = true }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Apps, "All apps", tint = accent)
        }
    }
}

@Composable
fun AppIcon(a: Apps.App, size: Dp, onClick: () -> Unit) {
    Image(a.icon, a.label, Modifier.size(size).clip(RoundedCornerShape(size / 3.2f)).clickable(onClick = onClick))
}

@Composable
private fun SwipeHint(s: LauncherState) {
    Row(Modifier.fillMaxWidth().clickable { s.drawer.value = true }, horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.KeyboardArrowUp, null, tint = C.dim, modifier = Modifier.size(18.dp))
        Text(" SWIPE UP FOR APPS", color = C.dim, fontSize = 11.sp, letterSpacing = 1.sp)
    }
}

@Suppress("unused")
private val keepMic = Icons.Rounded.Mic
@Suppress("unused")
private fun Modifier.square() = this.aspectRatio(1f)
