package app.ocmobile.data

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.ocmobile.Graph
import app.ocmobile.api.OcJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Connecting to a computer by QR code. The code holds a link
 * `forgepilot://connect?n=<name>&u=<server address>&p=<password>`, shown by `tools/connect-qr.sh`,
 * or the JSON payload emitted by `opencode pair --remote`.
 * (and later by the desktop app). Scanned in the app or opened as a link:
 * first we ask "connect?", and only then add the device.
 */
object ConnectLink {
    /** [session]: the chat open on the computer when the code was shown; it opens right after connecting. */
    data class Offer(
        val name: String,
        val url: String,
        val password: String,
        val session: String? = null,
        val pairingCode: String? = null,
        val pairingUrls: List<String> = emptyList(),
    )

    /** Waits for confirmation in the dialog (Root). */
    var pending by mutableStateOf<Offer?>(null)

    fun parse(raw: String): Offer? = runCatching {
        val json = runCatching { OcJson.parseToJsonElement(raw.trim()) as? JsonObject }.getOrNull()
        if (json != null && json["code"] is JsonPrimitive && json["urls"] is JsonArray) {
            val code = (json["code"] as JsonPrimitive).content.takeIf { it.isNotBlank() } ?: return null
            val urls = (json["urls"] as JsonArray).mapNotNull { (it as? JsonPrimitive)?.content?.takeIf(String::isNotBlank) }
                .map(Devices::normalize)
            if (urls.isNotEmpty()) return Offer("OpenCode computer", urls.first(), "", pairingCode = code, pairingUrls = urls)
        }
        val u = Uri.parse(raw.trim())
        if (!u.scheme.equals("forgepilot", true) && !u.scheme.equals("cl0udly", true) || !u.host.equals("connect", true)) return null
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
        val (url, password) = if (o.pairingCode != null) {
            var last: Throwable? = null
            var result: Pair<String, String>? = null
            for (candidate in o.pairingUrls.ifEmpty { listOf(o.url) }) {
                runCatching {
                    val token = Graph.api.redeemPairing(candidate, o.pairingCode)
                    Graph.api.probe(candidate, token)
                    result = candidate to token
                }.onFailure { last = it }
                if (result != null) break
            }
            result ?: throw (last ?: IllegalStateException("Could not redeem pairing code"))
        } else {
            Graph.api.probe(o.url, o.password)
            o.url to o.password
        }
        Graph.devices.list.value.filter { it.url == url }.forEach { Graph.devices.remove(it.id) }
        val d = Graph.devices.add(o.name, url, password)
        Graph.devices.select(d.id)
        return d
    }
}
