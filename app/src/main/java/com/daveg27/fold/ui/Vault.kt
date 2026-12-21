package com.daveg27.fold.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daveg27.fold.Apps
import com.daveg27.fold.LauncherActivity
import com.daveg27.fold.LauncherState
import com.daveg27.fold.Prefs

private val TG = Color(0xFF2AABEE)

@Composable
fun Vault(act: LauncherActivity, s: LauncherState, wide: Boolean) {
    var editing by remember { mutableStateOf<String?>(null) }   // "panels" | "groups"
    @Suppress("UNUSED_VARIABLE") val tick = s.prefsTick.value
    Column(
        Modifier.fillMaxSize().background(C.vaultBg).safeDrawingPadding()
            .padding(horizontal = if (wide) 28.dp else 18.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Label("Unlocked · locks when you leave", Color(0xFFA49CC8))
                Text("Vault", color = C.violet, style = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.Medium,
                    shadow = Shadow(C.violet.copy(alpha = 0.6f), blurRadius = 30f)))
            }
            IconButton(onClick = { s.vault.value = false }) { Icon(Icons.Rounded.Lock, "Lock vault", tint = C.violet) }
        }

        Section("Panels", { editing = "panels" }) {
            val p = Prefs.panels
            if (p.isEmpty()) Empty("Add your panels' names and web addresses") { editing = "panels" }
            p.forEachIndexed { i, l ->
                LinkRow(l.name, l.url.removePrefix("https://").removePrefix("http://").substringBefore('/'),
                    listOf(C.violet, C.magenta, C.cyan)[i % 3], "P${i + 1}") { Apps.openUrl(act, l.url) }
            }
        }

        Section("Telegram", { editing = "groups" }) {
            val g = Prefs.groups
            g.forEach { l -> LinkRow(l.name, "Telegram group", TG, "Tg") { Apps.openUrl(act, l.url) } }
            LinkRow("Open Telegram", if (g.isEmpty()) "Add groups with the pencil" else "All chats", TG, "Tg") {
                if (!Apps.launchPkg(act, "org.telegram.messenger") && !Apps.launchPkg(act, "org.telegram.messenger.web")) act.toast("Telegram isn't installed")
            }
        }

        val hidden = Prefs.hidden.mapNotNull { p -> s.apps.value.firstOrNull { it.pkg == p } }
        if (hidden.isNotEmpty()) {
            Label("Hidden apps · long-press to unhide", Color(0xFFA49CC8))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                hidden.forEach { a -> HiddenApp(act, a) }
            }
        }

        val pw = Prefs.passwordPkg
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.violet)
                .clickable {
                    if (!Apps.launchPkg(act, pw)) {
                        act.toast("Install Bitwarden, or pick your password app in Settings")
                        Apps.openUrl(act, "https://play.google.com/store/apps/details?id=com.x8bit.bitwarden")
                    }
                }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Key, null, tint = C.vaultBg, modifier = Modifier.size(26.dp))
            Column(Modifier.padding(start = 14.dp)) {
                Text("Passwords", color = C.vaultBg, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(Apps.find(pw)?.label ?: "Bitwarden", color = C.vaultBg, fontSize = 13.sp)
            }
        }
        Text("Hidden from the app drawer and search. Long-press the clock to open.", color = Color(0xFFA49CC8), fontSize = 13.sp)
        Spacer(Modifier.size(20.dp))
    }

    editing?.let { which -> EditLinks(act, which) { editing = null } }
}

@Composable
private fun Section(title: String, onEdit: () -> Unit, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Label(title, Color(0xFFA49CC8)) }
            IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit $title", tint = Color(0xFFA49CC8), modifier = Modifier.size(20.dp)) }
        }
        content()
    }
}

@Composable
private fun Empty(text: String, onClick: () -> Unit) {
    Text(text, color = Color(0xFFA49CC8), fontSize = 14.sp,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF110E22)).clickable(onClick = onClick).padding(16.dp))
}

@Composable
private fun LinkRow(name: String, sub: String, col: Color, tag: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF110E22))
            .border(1.dp, col.copy(alpha = 0.3f), RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(col), contentAlignment = Alignment.Center) {
            if (tag == "Tg") Icon(Icons.Rounded.Send, null, tint = C.vaultBg, modifier = Modifier.size(20.dp))
            else Text(tag, color = C.vaultBg, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = Color(0xFFA49CC8), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFFA49CC8))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HiddenApp(act: LauncherActivity, a: Apps.App) {
    Column(
        Modifier.width(72.dp).combinedClickable(onClick = { Apps.launch(act, a) }, onLongClick = {
            Prefs.hidden = Prefs.hidden - a.pkg; act.prefsChanged(); act.toast("${a.label} is back in your apps")
        }),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(a.icon, null, Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)))
        Text(a.label, color = Color(0xFFC8C0F0), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Add, change or remove panels / Telegram groups: one "Name | address" per line. */
@Composable
private fun EditLinks(act: LauncherActivity, which: String, close: () -> Unit) {
    val start = (if (which == "panels") Prefs.panels else Prefs.groups).joinToString("\n") { "${it.name} | ${it.url}" }
    var text by remember { mutableStateOf(start) }
    AlertDialog(
        onDismissRequest = close,
        containerColor = Color(0xFF14112A),
        title = { Text(if (which == "panels") "Panels" else "Telegram groups", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (which == "panels") "One per line:  Name | web address\ne.g.  Reborn | panel.example.com"
                     else "One per line:  Name | group link\ne.g.  Reborn team | t.me/groupname",
                    color = Color(0xFFA49CC8), fontSize = 13.sp)
                OutlinedTextField(text, { text = it }, minLines = 4, modifier = Modifier.fillMaxWidth())
                Text("Names and addresses only. Logins stay in your browser or Bitwarden.", color = Color(0xFFA49CC8), fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val list = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
                    val name = line.substringBefore('|').trim()
                    val url = line.substringAfter('|', "").trim().ifEmpty { name }
                    Prefs.Link(name, url)
                }
                if (which == "panels") Prefs.panels = list else Prefs.groups = list
                act.prefsChanged(); close()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = close) { Text("Cancel") } }
    )
}
