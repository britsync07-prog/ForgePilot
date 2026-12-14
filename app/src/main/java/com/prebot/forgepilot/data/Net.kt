package com.prebot.forgepilot.data

/** URL policy for local servers and public internet endpoints. */
object Net {
    /**
     * localhost, 127.0.0.0/8, ::1, 10/8, 172.16/12, 192.168/16, 169.254/16, *.local, single-label names.
     * Single-label names count as private because mDNS/NetBIOS resolves them on the LAN in practice.
     */
    fun isPrivate(host: String): Boolean {
        val value = host.trim().removeSurrounding("[", "]").trimEnd('.').lowercase()
        if (value == "localhost" || value == "::1" || value.endsWith(".local") || !value.contains('.')) return true
        val octets = value.split('.')
        if (octets.size != 4 || octets.any { it.toIntOrNull() == null }) return false
        val numbers = octets.map { it.toInt() }
        if (numbers.any { it !in 0..255 }) return false
        return numbers[0] == 127 ||
            numbers[0] == 10 ||
            (numbers[0] == 172 && numbers[1] in 16..31) ||
            (numbers[0] == 192 && numbers[1] == 168) ||
            (numbers[0] == 169 && numbers[1] == 254)
    }

    /** Returns the transport scheme for a host supplied by the user. */
    fun schemeFor(host: String): String = if (isPrivate(hostPart(host))) "http" else "https"

    /** Adds a scheme to a bare host and removes trailing slashes. */
    fun normalize(raw: String): String {
        val value = raw.trim().trimEnd('/')
        if (value.isEmpty() || hasScheme(value)) return value
        return "${schemeFor(hostPart(value))}://$value"
    }

    /** Returns false only for plaintext HTTP to a public host. */
    fun allows(url: String): Boolean {
        val scheme = url.substringBefore("://", "").lowercase()
        return scheme.isNotEmpty() && (scheme != "http" || isPrivate(hostPart(url)))
    }

    /** Upgrades plaintext HTTP to a public host; otherwise leaves the URL unchanged. */
    fun enforce(url: String): String {
        if (!hasScheme(url)) return normalize(url)
        return if (url.startsWith("http://", ignoreCase = true) && !isPrivate(hostPart(url))) {
            "https://${url.substringAfter("://") }"
        } else url
    }

    private fun hasScheme(value: String): Boolean = value.indexOf("://") > 0

    private fun hostPart(value: String): String {
        val authority = value.substringAfter("://", value).substringBefore('/').substringBefore('?').substringBefore('#')
            .substringAfterLast('@')
        if (authority.startsWith('[')) return authority.substringBefore(']').removePrefix("[")
        return if (authority.count { it == ':' } == 1) authority.substringBefore(':') else authority
    }
}
