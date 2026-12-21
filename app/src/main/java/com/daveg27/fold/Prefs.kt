package com.daveg27.fold

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Everything the launcher remembers. Panel and group names stay on the phone only. */
object Prefs {
    private lateinit var sp: SharedPreferences
    fun init(ctx: Context) { sp = ctx.getSharedPreferences("fold", Context.MODE_PRIVATE) }

    data class Link(val name: String, val url: String)

    var haUrl: String
        get() = sp.getString("haUrl", "") ?: ""
        set(v) = sp.edit().putString("haUrl", v.trim().trimEnd('/')).apply()
    var haToken: String
        get() = sp.getString("haToken", "") ?: ""
        set(v) = sp.edit().putString("haToken", v.trim()).apply()

    /** Home Assistant tiles, in order. */
    var tiles: List<String>
        get() = list("tiles", DEFAULT_TILES)
        set(v) = putList("tiles", v)
    var heating: String
        get() = sp.getString("heating", "climate.living_room_living_room") ?: ""
        set(v) = sp.edit().putString("heating", v.trim()).apply()
    var weather: String
        get() = sp.getString("weather", "weather.home") ?: ""
        set(v) = sp.edit().putString("weather", v.trim()).apply()
    var camera: String
        get() = sp.getString("camera", "camera.garden_front_garden_live_view") ?: ""
        set(v) = sp.edit().putString("camera", v.trim()).apply()

    /** Packages pinned to the dock. */
    var dock: List<String>
        get() = list("dock", DEFAULT_DOCK)
        set(v) = putList("dock", v)
    /** Packages moved into the Vault: hidden from the drawer and search. */
    var hidden: List<String>
        get() = list("hidden", emptyList())
        set(v) = putList("hidden", v)

    var panels: List<Link>
        get() = links("panels")
        set(v) = putLinks("panels", v)
    var groups: List<Link>
        get() = links("groups")
        set(v) = putLinks("groups", v)
    var passwordPkg: String
        get() = sp.getString("passwordPkg", "com.x8bit.bitwarden") ?: ""
        set(v) = sp.edit().putString("passwordPkg", v).apply()

    /** 0 cyan, 1 magenta, 2 green, 3 amber */
    var accent: Int
        get() = sp.getInt("accent", 0)
        set(v) = sp.edit().putInt("accent", v).apply()

    var lastUpdateCheck: Long
        get() = sp.getLong("lastUpdateCheck", 0)
        set(v) = sp.edit().putLong("lastUpdateCheck", v).apply()

    private val DEFAULT_TILES = listOf(
        "switch.living_room_lamp_1", "switch.hall_arch", "switch.dining_room_trees",
        "switch.kitchen_stars", "light.porch_lights", "switch.red_socket"
    )
    private val DEFAULT_DOCK = listOf(
        "com.samsung.android.dialer", "com.whatsapp", "com.daveg.apex", "com.sec.android.app.camera", "com.android.chrome"
    )

    private fun list(key: String, def: List<String>): List<String> {
        val s = sp.getString(key, null) ?: return def
        return try { JSONArray(s).let { a -> (0 until a.length()).map { a.getString(it) } } } catch (_: Exception) { def }
    }
    private fun putList(key: String, v: List<String>) = sp.edit().putString(key, JSONArray(v).toString()).apply()

    private fun links(key: String): List<Link> = try {
        val a = JSONArray(sp.getString(key, "[]")); (0 until a.length()).map { a.getJSONObject(it).let { o -> Link(o.optString("name"), o.optString("url")) } }
    } catch (_: Exception) { emptyList() }
    private fun putLinks(key: String, v: List<Link>) = sp.edit().putString(key,
        JSONArray().apply { v.forEach { put(JSONObject().put("name", it.name).put("url", it.url)) } }.toString()).apply()
}
