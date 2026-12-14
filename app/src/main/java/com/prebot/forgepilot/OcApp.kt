package com.prebot.forgepilot

import com.prebot.forgepilot.data.Sync
import com.prebot.forgepilot.data.BugReport
import com.prebot.forgepilot.runtime.OcUpdater
import com.prebot.forgepilot.data.I18n
import android.app.Application
import com.prebot.forgepilot.api.EventHub
import com.prebot.forgepilot.api.OpenCodeApi
import com.prebot.forgepilot.data.Brain
import com.prebot.forgepilot.data.Catalog
import com.prebot.forgepilot.data.LiveNotify
import com.prebot.forgepilot.data.PhoneBridge
import com.prebot.forgepilot.data.Devices
import com.prebot.forgepilot.data.ChatHub
import com.prebot.forgepilot.data.Memory
import com.prebot.forgepilot.data.Prefs
import com.prebot.forgepilot.data.Scheduler
import com.prebot.forgepilot.data.UsageTracker
import com.prebot.forgepilot.runtime.RuntimeController
import com.prebot.forgepilot.runtime.RuntimePaths
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.prebot.forgepilot.data.Vault

class OcApp : Application() {
    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    override fun onCreate() {
        // our own toolbar over selected text (Copy / Select all / Reply / Read aloud), via LocalTextToolbar
        androidx.compose.foundation.ComposeFoundationFlags.isNewContextMenuEnabled = false
        super.onCreate()
        Graph.init(this)
    }
}

/** Single place where dependencies are wired up: the app is small, no DI framework needed. */
object Graph {
    lateinit var app: Application
    // one failed background job (a dropped connection, a file gone) shows as a toast instead of closing the app
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + kotlinx.coroutines.CoroutineExceptionHandler { _, e ->
        android.util.Log.e("ForgePilot", "background job failed", e) // i18n-ignore
        if (::chats.isInitialized) chats.toasts.tryEmit(e.message?.take(200) ?: "Something went wrong")
    })
    lateinit var prefs: Prefs
    /** False in UI previews, where the app never started. */
    fun isPrefsReady() = ::prefs.isInitialized
    lateinit var paths: RuntimePaths
    lateinit var runtime: RuntimeController
    lateinit var devices: Devices
    lateinit var api: OpenCodeApi
    lateinit var events: EventHub
    lateinit var chats: ChatHub
    lateinit var usage: UsageTracker
    lateinit var catalog: Catalog
    lateinit var ocUpdater: OcUpdater

    fun init(a: Application) {
        app = a
        BugReport.recordCrashes(a)
        prefs = Prefs(a)
        I18n.lang = prefs.language
        paths = RuntimePaths(a)
        devices = Devices(prefs)
        api = OpenCodeApi(prefs)
        runtime = RuntimeController(a, paths, prefs, api)
        // a fresh install gets the welcome even when Android brought the settings back from its backup (they carry
        // "onboarded" from the old install, so the first launch went straight to the home screen). An update doesn't
        // count: only an install whose first and last install times are the same. The mark lives outside the backup.
        val install = a.getSharedPreferences("install", android.content.Context.MODE_PRIVATE)
        if (!install.getBoolean("seen", false)) {
            runCatching { a.packageManager.getPackageInfo(a.packageName, 0) }.getOrNull()?.let { if (it.firstInstallTime == it.lastUpdateTime) prefs.onboarded = false }
            install.edit().putBoolean("seen", true).apply()
        }
        // people who used the app before the welcome screen existed don't see it again
        if (!prefs.onboarded && paths.rootfsReady && prefs.loginSeen) prefs.onboarded = true
        // no local server on this phone: no sign-in screen for it, but the welcome is shown (it used to be skipped,
        // which left these phones without one; those that skipped it and never gave a name get it once now)
        if (!paths.localSupported) {
            prefs.loginSeen = true
            if (!prefs.welcomeOffered) { if (prefs.userName.isBlank()) prefs.onboarded = false; prefs.welcomeOffered = true }
        }
        events = EventHub(api, runtime)
        chats = ChatHub(api, events, prefs)
        usage = UsageTracker(a, api, prefs, events)
        catalog = Catalog(api, prefs, events)
        events.start(scope)
        chats.start()
        catalog.start()
        usage.start()
        ocUpdater = OcUpdater(runtime, scope).also { it.start() }
        Sync.start(a)
        Scheduler.load(a)
        PhoneBridge.start()
        LiveNotify.start()
        // the server is up: connect the "phone" MCP to it (the config entry changes only when needed)
        scope.launch { runtime.state.collect { if (it is com.prebot.forgepilot.runtime.RuntimeState.Running) PhoneBridge.register() } }
        Memory.sync()
        if (!Brain.install()) runtime.logLine("Brain plugin install failed")
        Vault.restore()
        Vault.reconcileAccount()
        scope.launch(Dispatchers.IO) { while (true) { Vault.save(); Vault.reconcileAccount(); delay(30_000) } }
    }
}
