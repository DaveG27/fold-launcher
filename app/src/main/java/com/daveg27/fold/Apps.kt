package com.daveg27.fold

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/** The phone's apps (anything with an icon), with icons ready to draw. */
object Apps {
    data class App(val label: String, val pkg: String, val activity: String, val icon: ImageBitmap)

    @Volatile var all: List<App> = emptyList()
        private set

    /** Background thread. */
    fun load(ctx: Context): List<App> {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(i, PackageManager.ResolveInfoFlags.of(0L))
            .filter { it.activityInfo.packageName != ctx.packageName }
            .map { r ->
                val bmp: Bitmap = try { r.loadIcon(pm).toBitmap(144, 144) } catch (_: Exception) { Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888) }
                App(r.loadLabel(pm).toString(), r.activityInfo.packageName, r.activityInfo.name, bmp.asImageBitmap())
            }
            .distinctBy { it.pkg + "/" + it.activity }
            .sortedBy { it.label.lowercase() }
        all = list
        return list
    }

    fun find(pkg: String): App? = all.firstOrNull { it.pkg == pkg }

    fun launch(ctx: Context, a: App) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(a.pkg, a.activity))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
        } catch (_: Exception) { launchPkg(ctx, a.pkg) }
    }

    fun launchPkg(ctx: Context, pkg: String): Boolean {
        return try {
            val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
            ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
        } catch (_: Exception) { false }
    }

    fun installed(ctx: Context, pkg: String): Boolean = try {
        ctx.packageManager.getPackageInfo(pkg, 0); true
    } catch (_: Exception) { false }

    fun openUrl(ctx: Context, url: String) {
        try {
            val u = if (url.contains("://") || url.startsWith("tg:")) url else "https://$url"
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) { }
    }

    fun appInfo(ctx: Context, pkg: String) {
        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun uninstall(ctx: Context, pkg: String) {
        ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ---- Zipvia ----
    const val ZIPVIA = "com.daveg.apex"

    fun zipvia(ctx: Context, action: String?) {
        try {
            val i = Intent().setClassName(ZIPVIA, "$ZIPVIA.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (action != null) i.action = action else i.action = Intent.ACTION_MAIN
            ctx.startActivity(i)
        } catch (_: Exception) { launchPkg(ctx, ZIPVIA) }
    }
}
