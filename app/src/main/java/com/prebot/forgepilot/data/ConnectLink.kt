package com.prebot.forgepilot.data

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.prebot.forgepilot.Graph
import com.prebot.forgepilot.api.OcJson

/**
 * Connecting to a computer by QR code. The code holds a link
 * `forgepilot://connect?n=<name>&u=<server address>&p=<password>`, shown by `tools/connect-qr.sh`
 * (and later by the desktop app). Scanned in the app or opened as a link:
 * first we ask "connect?", and only then add the device.
 */
object ConnectLink {
    /** [session]: the chat open on the computer when the code was shown; it opens right after connecting. */
    data class Offer(val name: String, val url: String, val password: String = "", val session: String? = null, val code: String? = null)

    /** Waits for confirmation in the dialog (Root). */
    var pending by mutableStateOf<Offer?>(null)

    fun parse(raw: String): Offer? = runCatching {
        // OpenCode `pair --remote` QR payload: {"code":"...","urls":["https://..."]}.
        val json = runCatching { OcJson.parseToJsonElement(raw.trim()) as? kotlinx.serialization.json.JsonObject }.getOrNull()
        val code = (json?.get("code") as? kotlinx.serialization.json.JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
        val serverUrl = ((json?.get("urls") as? kotlinx.serialization.json.JsonArray)?.firstOrNull() as? kotlinx.serialization.json.JsonPrimitive)?.content
        if (code != null && !serverUrl.isNullOrBlank()) return Offer("OpenCode", Devices.normalize(serverUrl), code = code)
        val u = Uri.parse(raw.trim())
        if (u.scheme.equals("http", true) || u.scheme.equals("https", true)) {
            val code = u.pathSegments.lastOrNull()?.takeIf { u.path?.contains("/auth/connect/") == true }
            if (code != null) return Offer("OpenCode", Devices.normalize(raw.substringBefore("/auth/connect/")), code = code)
        }
        if (!u.scheme.equals("forgepilot", true) || !u.host.equals("connect", true)) return null
        val url = u.getQueryParameter("u")?.takeIf { it.isNotBlank() } ?: return null
        Offer(u.getQueryParameter("n").orEmpty(), Devices.normalize(url), u.getQueryParameter("p").orEmpty(), u.getQueryParameter("s")?.takeIf { it.isNotBlank() })
    }.getOrNull()

    /** A link or text from a QR code; false means it isn't a connect code. */
    fun offer(raw: String): Boolean {
        val o = parse(raw) ?: return false
        pending = o
        return true
    }

    /** Checks the server, adds (or updates) the device and makes it active. */
    suspend fun accept(o: Offer): Device {
        val token = o.code?.let { Graph.api.redeemPairing(o.url, it) }
        Graph.api.probe(o.url, o.password, token)
        Graph.devices.list.value.filter { it.url == o.url }.forEach { Graph.devices.remove(it.id) }
        val d = Graph.devices.add(o.name, o.url, o.password, token)
        Graph.devices.select(d.id)
        return d
    }
}
