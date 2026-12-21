package com.daveg27.fold

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Checks this app's GitHub releases for a newer version and installs it. */
object Updater {
    const val REPO = "DaveG27/fold-launcher"

    data class Update(val code: Int, val name: String, val notes: String, val apkUrl: String)

    /** Background thread. Null = up to date (or couldn't check). */
    fun check(): Update? {
        val c = URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection
        return try {
            c.connectTimeout = 10000; c.readTimeout = 10000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            if (c.responseCode != 200) return null
            val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val tag = j.optString("tag_name")
            val code = tag.substringAfterLast('.').toIntOrNull() ?: return null
            if (code <= BuildConfig.VERSION_CODE) return null
            val assets = j.optJSONArray("assets") ?: return null
            var url: String? = null
            for (i in 0 until assets.length()) assets.getJSONObject(i).let { if (it.optString("name").endsWith(".apk")) url = it.optString("browser_download_url") }
            Update(code, tag.removePrefix("v"), j.optString("body").lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().take(160), url ?: return null)
        } catch (_: Exception) { null } finally { c.disconnect() }
    }

    /** Background thread. */
    fun download(ctx: Context, u: Update): File {
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val out = File(dir, "Fold-${u.name}.apk")
        var url = URL(u.apkUrl); var hops = 0
        var c: HttpURLConnection
        while (true) {
            c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false; c.connectTimeout = 15000; c.readTimeout = 30000
            val code = c.responseCode; val loc = c.getHeaderField("Location")
            if (code in 300..399 && loc != null && hops++ < 8) { c.disconnect(); url = URL(url, loc); continue }
            if (code != 200) { c.disconnect(); throw IllegalStateException("Download failed (HTTP $code)") }
            break
        }
        try { c.inputStream.use { i -> out.outputStream().use { o -> i.copyTo(o) } } } finally { c.disconnect() }
        return out
    }

    fun needsPermission(ctx: Context) = !ctx.packageManager.canRequestPackageInstalls()

    fun permissionIntent(ctx: Context) = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:${ctx.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun install(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", apk)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
