package com.prebot.forgepilot.data

/** The URL that serves the sync endpoints for a paired device. */
fun syncBase(paired: String): String {
    val value = paired.trim().trimEnd('/')
    if (value.startsWith("https://", ignoreCase = true)) return Net.enforce(value).trimEnd('/')

    val body = if (value.startsWith("http://", ignoreCase = true)) value.substring(7) else value
    val authorityEnd = body.indexOfAny(charArrayOf('/', '?', '#')).let { if (it < 0) body.length else it }
    val authority = body.substring(0, authorityEnd)
    val suffix = body.substring(authorityEnd)
    val (host, port) = when {
        authority.startsWith('[') -> {
            val end = authority.indexOf(']')
            if (end >= 0 && authority.getOrNull(end + 1) == ':') {
                authority.substring(0, end + 1) to authority.substring(end + 2).toIntOrNull()
            } else authority to null
        }
        authority.count { it == ':' } == 1 -> {
            val colon = authority.lastIndexOf(':')
            authority.substring(0, colon) to authority.substring(colon + 1).toIntOrNull()
        }
        else -> authority to null
    }
    val pairedPort = port ?: 4096
    val result = if (pairedPort >= 65535) value else "http://$host:${pairedPort + 1}$suffix"
    return Net.enforce(result).trimEnd('/')
}
