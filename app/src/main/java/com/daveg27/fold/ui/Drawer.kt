package com.daveg27.fold.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daveg27.fold.Apps
import com.daveg27.fold.LauncherActivity
import com.daveg27.fold.LauncherState
import com.daveg27.fold.Prefs

@Composable
fun Drawer(act: LauncherActivity, s: LauncherState, wide: Boolean, accent: Color) {
    var q by remember { mutableStateOf("") }
    val hidden = Prefs.hidden
    val apps = s.apps.value.filter { it.pkg !in hidden }
        .filter { q.isBlank() || it.label.contains(q.trim(), ignoreCase = true) }
    Column(
        Modifier.fillMaxSize().background(C.bg.copy(alpha = 0.97f)).safeDrawingPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(25.dp)).background(C.card)
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(25.dp)).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, tint = accent, modifier = Modifier.size(20.dp))
                Box(Modifier.weight(1f).padding(start = 10.dp)) {
                    if (q.isEmpty()) Text("Search apps", color = C.dim, fontSize = 16.sp)
                    BasicTextField(q, { q = it }, singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { apps.firstOrNull()?.let { Apps.launch(act, it); s.drawer.value = false } }),
                        modifier = Modifier.fillMaxWidth())
                }
            }
            IconButton(onClick = { s.drawer.value = false }) {
                Icon(Icons.Rounded.KeyboardArrowDown, "Close apps", tint = C.dim)
            }
        }
        LazyVerticalGrid(GridCells.Adaptive(if (wide) 88.dp else 80.dp), Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(apps, key = { it.pkg + "/" + it.activity }) { a -> DrawerApp(act, s, a) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerApp(act: LauncherActivity, s: LauncherState, a: Apps.App) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .combinedClickable(onClick = { Apps.launch(act, a); s.drawer.value = false }, onLongClick = { menu = true })
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(a.icon, null, Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)))
            Text(a.label, color = Color(0xFFC8D6E5), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp))
        }
        DropdownMenu(menu, { menu = false }, Modifier.background(C.card2)) {
            val inDock = a.pkg in Prefs.dock
            DropdownMenuItem({ Text(if (inDock) "Remove from dock" else "Add to dock") }, {
                Prefs.dock = if (inDock) Prefs.dock - a.pkg else (Prefs.dock + a.pkg).takeLast(6)
                menu = false; act.prefsChanged()
            })
            DropdownMenuItem({ Text("Move to Vault (hide)") }, {
                Prefs.hidden = (Prefs.hidden + a.pkg).distinct()
                Prefs.dock = Prefs.dock - a.pkg
                menu = false; act.prefsChanged(); act.toast("${a.label} is now only in the Vault")
            })
            DropdownMenuItem({ Text("App info") }, { menu = false; Apps.appInfo(act, a.pkg) })
            DropdownMenuItem({ Text("Uninstall") }, { menu = false; Apps.uninstall(act, a.pkg) })
        }
    }
}
