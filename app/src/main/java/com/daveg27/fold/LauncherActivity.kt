package com.daveg27.fold

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.Bundle
import android.os.CancellationSignal
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.daveg27.fold.ui.Root
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Everything the screens show. Lives as long as the launcher does. */
class LauncherState {
    val apps = mutableStateOf<List<Apps.App>>(emptyList())
    val drawer = mutableStateOf(false)
    val vault = mutableStateOf(false)
    val settings = mutableStateOf(false)
    val entities = mutableStateMapOf<String, Ha.Entity>()
    val camera = mutableStateOf<ImageBitmap?>(null)
    val update = mutableStateOf<Updater.Update?>(null)
    val updating = mutableStateOf(false)
    val haError = mutableStateOf(false)
    /** Bumped when settings change, so the screens re-read Prefs. */
    val prefsTick = mutableStateOf(0)
}

class LauncherActivity : ComponentActivity() {
    val state = LauncherState()

    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { reloadApps() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        enableEdgeToEdge()
        setContent { Root(this, state) }

        registerReceiver(pkgReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED); addDataScheme("package")
        })
        reloadApps()

        // live Home Assistant while the home screen is showing
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                var n = 0
                while (true) {
                    refreshHa(withCamera = n % 2 == 0)
                    n++
                    delay(15_000)
                }
            }
        }
        checkUpdate(force = false)
    }

    override fun onDestroy() {
        try { unregisterReceiver(pkgReceiver) } catch (_: Exception) { }
        super.onDestroy()
    }

    /** Home pressed while already home: back to the main screen. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        state.drawer.value = false
        state.vault.value = false
        state.settings.value = false
    }

    /** The Vault locks the moment you leave. */
    override fun onPause() {
        super.onPause()
        state.vault.value = false
    }

    fun reloadApps() {
        lifecycleScope.launch {
            state.apps.value = withContext(Dispatchers.IO) { Apps.load(this@LauncherActivity) }
        }
    }

    fun refreshHa(withCamera: Boolean = true) {
        if (!Ha.configured) return
        lifecycleScope.launch {
            val ids = (Prefs.tiles + Prefs.heating + Prefs.weather).filter { it.isNotBlank() }.distinct()
            val got = withContext(Dispatchers.IO) { ids.mapNotNull { Ha.state(it) } }
            state.haError.value = got.isEmpty()
            got.forEach { state.entities[it.id] = it }
            if (withCamera && Prefs.camera.isNotBlank()) {
                withContext(Dispatchers.IO) { Ha.snapshot(Prefs.camera) }?.let { state.camera.value = it }
            }
        }
    }

    fun toggle(id: String) {
        // show it straight away, then confirm with Home Assistant
        state.entities[id]?.let { e -> state.entities[id] = e.copy(state = if (e.on) "off" else "on") }
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) { Ha.toggle(id) }
            if (!ok) toast("Home Assistant didn't respond")
            delay(800); refreshHa(withCamera = false)
        }
    }

    fun nudgeHeating(by: Double) {
        val e = state.entities[Prefs.heating] ?: return
        val now = e.attrs.optDouble("temperature", Double.NaN)
        if (now.isNaN()) return
        val t = ((now + by) * 2).let { Math.round(it) / 2.0 }.coerceIn(5.0, 25.0)
        e.attrs.put("temperature", t)
        state.entities[e.id] = e.copy()
        lifecycleScope.launch {
            if (!withContext(Dispatchers.IO) { Ha.setTemp(e.id, t) }) toast("Home Assistant didn't respond")
        }
    }

    fun openVault() {
        if (state.vault.value) return
        val mgr = getSystemService(android.hardware.biometrics.BiometricManager::class.java)
        val auth = Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL
        if (mgr?.canAuthenticate(auth) != android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS) {
            toast("Set up a fingerprint or screen lock first"); return
        }
        BiometricPrompt.Builder(this)
            .setTitle("Vault")
            .setAllowedAuthenticators(auth)
            .build()
            .authenticate(CancellationSignal(), mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    state.drawer.value = false
                    state.vault.value = true
                }
            })
    }

    fun checkUpdate(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - Prefs.lastUpdateCheck < 6 * 3600_000L) return
        Prefs.lastUpdateCheck = now
        lifecycleScope.launch {
            val u = withContext(Dispatchers.IO) { Updater.check() }
            state.update.value = u
            if (force && u == null) toast("You're on the latest version (${BuildConfig.VERSION_NAME})")
        }
    }

    fun installUpdate() {
        val u = state.update.value ?: return
        if (Updater.needsPermission(this)) {
            toast("Allow Fold to install its updates, then tap Update again")
            startActivity(Updater.permissionIntent(this)); return
        }
        state.updating.value = true
        lifecycleScope.launch {
            try {
                val f = withContext(Dispatchers.IO) { Updater.download(this@LauncherActivity, u) }
                Updater.install(this@LauncherActivity, f)
            } catch (e: Exception) {
                toast(e.message ?: "Update failed")
            } finally { state.updating.value = false }
        }
    }

    fun prefsChanged() {
        state.prefsTick.value++
        refreshHa()
    }

    fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    fun pullDownNotifications() {
        try {
            @Suppress("WrongConstant")
            val sb = getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(sb)
        } catch (_: Exception) { }
    }
}
