package com.daveg27.fold

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Home Assistant over its REST API, with a long-lived token. All calls: background thread. */
object Ha {
    data class Entity(val id: String, val state: String, val name: String, val attrs: JSONObject) {
        val on: Boolean get() = state == "on" || state == "heat" || state == "open"
        val domain: String get() = id.substringBefore('.')
    }

    val configured: Boolean get() = Prefs.haUrl.isNotBlank() && Prefs.haToken.isNotBlank()

    private fun open(path: String, method: String = "GET"): HttpURLConnection {
        val c = URL(Prefs.haUrl + path).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 6000; c.readTimeout = 8000
        c.setRequestProperty("Authorization", "Bearer ${Prefs.haToken}")
        c.setRequestProperty("Content-Type", "application/json")
        return c
    }

    fun state(id: String): Entity? {
        if (!configured || id.isBlank()) return null
        val c = open("/api/states/$id")
        return try {
            if (c.responseCode != 200) return null
            val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val a = j.optJSONObject("attributes") ?: JSONObject()
            Entity(id, j.optString("state"), a.optString("friendly_name", id).trim(), a)
        } catch (_: Exception) { null } finally { c.disconnect() }
    }

    /** Quick test for Settings: "OK" or what went wrong. */
    fun test(): String {
        if (!configured) return "Add the address and token first"
        return try {
            val c = open("/api/")
            try {
                when (val code = c.responseCode) {
                    200 -> "Connected"
                    401 -> "Token not accepted"
                    else -> "Home Assistant said HTTP $code"
                }
            } finally { c.disconnect() }
        } catch (e: Exception) { "Can't reach it: ${e.message ?: e.javaClass.simpleName}" }
    }

    fun call(domain: String, service: String, body: JSONObject): Boolean {
        if (!configured) return false
        val c = open("/api/services/$domain/$service", "POST")
        return try {
            c.doOutput = true
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            c.responseCode in 200..299
        } catch (_: Exception) { false } finally { c.disconnect() }
    }

    fun toggle(id: String) = call("homeassistant", "toggle", JSONObject().put("entity_id", id))

    fun setTemp(id: String, t: Double) = call("climate", "set_temperature", JSONObject().put("entity_id", id).put("temperature", t))

    fun snapshot(id: String): ImageBitmap? {
        if (!configured || id.isBlank()) return null
        val c = open("/api/camera_proxy/$id")
        return try {
            if (c.responseCode != 200) return null
            c.inputStream.use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
        } catch (_: Exception) { null } finally { c.disconnect() }
    }
}
