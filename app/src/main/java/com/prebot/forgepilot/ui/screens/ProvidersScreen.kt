package com.prebot.forgepilot.ui.screens

import androidx.compose.animation.core.tween
import com.prebot.forgepilot.ui.theme.Mo

import com.prebot.forgepilot.ui.theme.screenBackdrop
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prebot.forgepilot.Graph
import com.prebot.forgepilot.api.AllProvider
import com.prebot.forgepilot.api.AuthMethod
import com.prebot.forgepilot.api.str
import com.prebot.forgepilot.ui.Nav
import com.prebot.forgepilot.ui.components.Chip
import com.prebot.forgepilot.ui.components.IconBtn
import com.prebot.forgepilot.ui.components.OcDialog
import com.prebot.forgepilot.ui.components.OcSheet
import com.prebot.forgepilot.ui.components.OcTextField
import com.prebot.forgepilot.ui.components.Pill
import com.prebot.forgepilot.ui.components.SectionLabel
import com.prebot.forgepilot.ui.components.SettingsGroup
import com.prebot.forgepilot.ui.components.SettingsRow
import com.prebot.forgepilot.ui.components.SmallButton
import com.prebot.forgepilot.ui.components.Spinner
import com.prebot.forgepilot.ui.components.TopBar
import com.prebot.forgepilot.ui.components.Txt
import com.prebot.forgepilot.ui.theme.Ic
import com.prebot.forgepilot.ui.theme.Oc
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.launch

private val popular = listOf("opencode-go", "opencode", "anthropic", "openai", "github-copilot", "google", "openrouter", "xai", "deepseek", "groq", "mistral", "zai", "moonshotai")

@Composable
fun ProvidersScreen(nav: Nav) {
    val c = Oc.c
    val scope = rememberCoroutineScope()
    val connected by Graph.catalog.providers.collectAsState()
    var all by remember { mutableStateOf<List<AllProvider>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var connect by remember { mutableStateOf<AllProvider?>(null) }
    var disconnect by remember { mutableStateOf<String?>(null) }
    // "custom" for your own server, "pollinations" for its key
    var custom by remember { mutableStateOf<String?>(null) }
    var addTo by remember { mutableStateOf<Pair<String, String>?>(null) }
    // disconnected ones leave the list at once; the server's own work takes seconds and goes on behind
    var gone by remember { mutableStateOf(emptySet<String>()) }

    suspend fun load() { all = runCatching { Graph.api.allProviders().all }.getOrDefault(emptyList()); loading = false }
    LaunchedEffect(Unit) { load() }

    val shown = connected.filter { it.id !in gone }
    val connectedIds = connected.map { it.id }.toSet()
    val available = all.filter { it.id !in connectedIds && (query.isBlank() || it.name.contains(query, true) || it.id.contains(query, true)) }
        .sortedWith(compareBy({ popular.indexOf(it.id).let { i -> if (i < 0) 999 else i } }, { it.name.lowercase() }))

    Column(Modifier.fillMaxSize().screenBackdrop("ProvidersScreen1")) {
        TopBar("Providers", left = { IconBtn(Ic.Back, { nav.pop() }) })
        LazyColumn(Modifier.weight(1f).navigationBarsPadding(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)) {
            item {
                Box(Modifier.padding(top = 4.dp)) {
                    SettingsGroup {
                        SettingsRow("Free models", subtitle = "Copilot and OpenCode's free ones", icon = Ic.Sparkle, chevron = true, onClick = { nav.push(com.prebot.forgepilot.ui.Route.Login) })
                        SettingsRow("Your own server", subtitle = "Ollama, vLLM, LM Studio, any OpenAI or Anthropic API", icon = Ic.Server, chevron = true, onClick = { custom = "custom" })
                        SettingsRow("Pollinations key", subtitle = "Pollinations works again with a key", icon = Ic.Key, chevron = true, onClick = { custom = "pollinations" })
                    }
                }
            }
            item { SectionLabel("Connected") }
            item {
                if (shown.isEmpty()) Txt("Nothing connected yet", Modifier.padding(horizontal = 20.dp), size = 16.sp, color = c.textDim)
                else SettingsGroup {
                    shown.forEach { p ->
                        SettingsRow(p.name.ifBlank { p.id }, subtitle = "${p.models.size} models", leading = { com.prebot.forgepilot.ui.components.Monogram(p.id, p.name.ifBlank { p.id }) }, onClick = { addTo = p.id to p.name.ifBlank { p.id } }, trailing = {
                            if (p.id == "opencode-go") Chip("Go", color = c.bg, bg = c.text)
                            // a quiet text button: the red is saved for the confirmation
                            Txt("Disconnect", Modifier.clip(Oc.pill).clickable { disconnect = p.id }.padding(horizontal = 10.dp, vertical = 12.dp), size = 14.sp, color = c.textDim)
                        })
                    }
                }
            }
            item {
                SectionLabel("Add provider")
                Box(Modifier.padding(horizontal = 16.dp)) { OcTextField(query, { query = it }, placeholder = "Search providers") }
                Spacer(Modifier.height(12.dp))
            }
            if (loading) item(key = "loading") { com.prebot.forgepilot.ui.components.Skeleton(Modifier.animateItem(fadeInSpec = tween(Mo.SMALL, easing = Mo.Out), placementSpec = null, fadeOutSpec = tween(Mo.TAP, easing = Mo.Out)).padding(horizontal = 20.dp, vertical = 8.dp), lines = 5, height = 44.dp) }
            item {
                SettingsGroup {
                    available.take(60).forEach { p ->
                        SettingsRow(p.name.ifBlank { p.id }, subtitle = p.id, leading = { com.prebot.forgepilot.ui.components.Monogram(p.id, p.name.ifBlank { p.id }) }, chevron = true, onClick = { connect = p })
                    }
                }
            }
        }
    }

    custom?.let { k -> CustomProviderSheet(k == "pollinations") { custom = null; scope.launch { load() } } }
    // a tap on a connected provider: its address and key changed in place, models added by their id
    addTo?.let { (id, name) ->
        var ids by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var key by remember { mutableStateOf("") }
        var saving by remember { mutableStateOf(false) }
        LaunchedEffect(id) { runCatching { com.prebot.forgepilot.data.CustomProviders.baseUrl(id) }.getOrNull()?.let { url = it } }
        val oauth = id == com.prebot.forgepilot.data.FreeModels.COPILOT_ID || id == com.prebot.forgepilot.data.FreeModels.POLLINATIONS_ID
        OcDialog(name, { addTo = null }, if (saving) "Saving…" else "Save", if (ids.isBlank() && key.isBlank() && url.isBlank() || saving) null else ({
            saving = true
            scope.launch {
                val list = ids.split(',', '\n', ' ').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                runCatching {
                    com.prebot.forgepilot.data.CustomProviders.edit(id, url, key)
                    if (list.isNotEmpty()) com.prebot.forgepilot.data.CustomProviders.addModels(id, list)
                    else { runCatching { Graph.api.disposeAll() }; runCatching { Graph.catalog.refresh() } }
                }
                    .onSuccess { Graph.chats.toasts.tryEmit(if (list.isNotEmpty()) com.prebot.forgepilot.data.I18n.t("Added to the model menu") + ": " + list.joinToString(", ") else com.prebot.forgepilot.data.I18n.t("Saved")); addTo = null; load() }
                    .onFailure { Graph.chats.toasts.tryEmit(it.message ?: "Couldn't save") }
                saving = false
            }
        }), dismissText = "Cancel") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!oauth) {
                    Txt("Address (base URL). Empty uses the provider's own.", size = 15.sp, color = c.textDim, lineHeight = 21.sp)
                    OcTextField(url, { url = it }, placeholder = "https://…/v1", mono = true)
                    Txt("New API key. Empty keeps the current one.", size = 15.sp, color = c.textDim, lineHeight = 21.sp)
                    OcTextField(key, { key = it }, placeholder = "Paste key", password = true, mono = true)
                }
                Txt("Add models by their ID, as the provider names them. Separate several with commas.", size = 15.sp, color = c.textDim, lineHeight = 21.sp)
                OcTextField(ids, { ids = it }, placeholder = "e.g. gpt-4.1-mini", mono = true)
            }
        }
    }
    connect?.let { p ->
        ConnectSheet(p, onDone = { connect = null; scope.launch { load() } })
    }
    disconnect?.let { id ->
        val name = connected.firstOrNull { it.id == id }?.name?.ifBlank { null } ?: id
        OcDialog("Disconnect $name?", { disconnect = null }, "Disconnect", {
            disconnect = null
            gone = gone + id
            // the app's scope: leaving the screen mustn't stop it halfway
            Graph.scope.launch {
                if (id == com.prebot.forgepilot.data.FreeModels.COPILOT_ID || id == com.prebot.forgepilot.data.FreeModels.POLLINATIONS_ID) com.prebot.forgepilot.data.FreeModels.disable(id)
                else if (com.prebot.forgepilot.data.CustomProviders.isCustom(id, runCatching { Graph.api.config() }.getOrNull())) com.prebot.forgepilot.data.CustomProviders.remove(id)
                else runCatching { Graph.api.removeAuth(id); Graph.api.disposeAll() }
                runCatching { Graph.catalog.refresh() }; runCatching { load() }
                gone = gone - id
            }
        }, danger = true) { Txt("Its key or sign-in is removed from the phone, and its models leave the model list. Chats stay.", size = 16.sp, color = Oc.c.textDim) }
    }
}

@Composable
private fun ConnectSheet(p: AllProvider, onDone: () -> Unit) {
    val c = Oc.c
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var methods by remember { mutableStateOf<List<AuthMethod>?>(null) }
    var key by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var oauthIndex by remember { mutableStateOf<Int?>(null) }
    var oauthHint by remember { mutableStateOf<String?>(null) }
    var oauthMode by remember { mutableStateOf("code") }
    var code by remember { mutableStateOf("") }

    LaunchedEffect(p.id) {
        methods = runCatching { Graph.api.providerAuthMethods()[p.id] }.getOrNull().orEmpty().ifEmpty { listOf(AuthMethod("api", "API key")) }
    }

    fun finish() { scope.launch { runCatching { Graph.api.disposeAll() }; Graph.catalog.refresh(); Graph.chats.toasts.tryEmit("${p.name} connected"); onDone() } }

    OcSheet(onDone, p.name.ifBlank { p.id }, skipHalf = false) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (methods == null) Box(Modifier.fillMaxWidth().padding(24.dp)) { Spinner(26.dp) }
            methods?.forEachIndexed { i, m ->
                if (m.type == "api") {
                    Txt(m.label.ifBlank { "API key" }, size = 16.sp, color = c.textDim)
                    OcTextField(key, { key = it }, placeholder = "Paste key", password = true, mono = true)
                    if (p.id == "opencode-go" || p.id == "opencode") {
                        Txt("Get a key at opencode.ai/console (Go and Zen use the same console).", size = 14.sp, color = c.textDim)
                        SmallButton("Open console", { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://opencode.ai/console")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) })
                    }
                    Pill(if (busy) "Connecting…" else "Connect", {
                        busy = true; error = null
                        scope.launch {
                            runCatching { Graph.api.setApiKey(p.id, key.trim()) }.onSuccess { finish() }.onFailure { error = it.message }
                            busy = false
                        }
                    }, enabled = key.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth())
                } else {
                    Pill(m.label.ifBlank { "Sign in" }, {
                        busy = true; error = null
                        scope.launch {
                            runCatching { Graph.api.oauthAuthorize(p.id, i) }.onSuccess { r ->
                                oauthIndex = i
                                oauthMode = r.str("method") ?: "code"
                                oauthHint = r.str("instructions")
                                r.str("url")?.let { u -> ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                if (oauthMode == "auto") {
                                    runCatching { Graph.api.oauthCallback(p.id, i, null) }.onSuccess { finish() }.onFailure { error = it.message }
                                }
                            }.onFailure { error = it.message }
                            busy = false
                        }
                    }, filled = false, modifier = Modifier.fillMaxWidth(), enabled = !busy)
                }
            }
            oauthHint?.let { Txt(it, size = 15.sp, color = c.textDim) }
            if (oauthIndex != null && oauthMode == "code") {
                OcTextField(code, { code = it }, placeholder = "Paste the code from the browser", mono = true)
                Pill("Complete sign-in", {
                    busy = true
                    scope.launch {
                        runCatching { Graph.api.oauthCallback(p.id, oauthIndex!!, code.trim()) }.onSuccess { finish() }.onFailure { error = it.message }
                        busy = false
                    }
                }, enabled = code.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth())
            }
            error?.let { Txt(it, size = 15.sp, color = c.danger) }
        }
    }
}
