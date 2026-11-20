package com.theriders.data.remote.chat.socket

/**
 * Minimal STOMP 1.2 frame codec — just what the chat needs (CONNECT, SUBSCRIBE, SEND, DISCONNECT out; CONNECTED,
 * MESSAGE, RECEIPT, ERROR in). Header values are escaped per the spec except on CONNECT / CONNECTED frames.
 */
data class StompFrame(
    val command: String,
    val headers: Map<String, String> = emptyMap(),
    val body: String = "",
) {
    fun encode(): String = buildString {
        append(command).append('\n')
        val escape = command != CONNECT && command != CONNECTED
        headers.forEach { (name, value) ->
            append(if (escape) escape(name) else name).append(':')
                .append(if (escape) escape(value) else value).append('\n')
        }
        if (body.isNotEmpty() && "content-length" !in headers) {
            append("content-length:").append(body.toByteArray(Charsets.UTF_8).size).append('\n')
        }
        append('\n')
        append(body)
        append(NULL)
    }

    companion object {
        const val CONNECT = "CONNECT"
        const val CONNECTED = "CONNECTED"
        const val SUBSCRIBE = "SUBSCRIBE"
        const val SEND = "SEND"
        const val DISCONNECT = "DISCONNECT"
        const val MESSAGE = "MESSAGE"
        const val ERROR = "ERROR"
        const val NULL = '\u0000'

        /**
         * Splits one WebSocket text message into frames. Heart-beats (bare EOLs) yield nothing. Frames are assumed
         * to be complete within one message, which is how Spring's STOMP broker sends them.
         */
        fun decodeAll(text: String): List<StompFrame> {
            val frames = mutableListOf<StompFrame>()
            var rest = text
            while (true) {
                rest = rest.trimStart('\n', '\r')
                if (rest.isEmpty()) break
                val end = rest.indexOf(NULL)
                val raw = if (end >= 0) rest.substring(0, end) else rest
                decode(raw)?.let(frames::add)
                if (end < 0) break
                rest = rest.substring(end + 1)
            }
            return frames
        }

        private fun decode(raw: String): StompFrame? {
            val headerEnd = raw.indexOf("\n\n").takeIf { it >= 0 }
                ?: raw.indexOf("\r\n\r\n").takeIf { it >= 0 }
                ?: return null
            val separatorLength = if (raw.startsWith("\r\n", headerEnd)) 4 else 2
            val lines = raw.substring(0, headerEnd).split('\n').map { it.trimEnd('\r') }
            val command = lines.firstOrNull()?.takeIf { it.isNotBlank() } ?: return null
            val unescape = command != CONNECTED
            val headers = LinkedHashMap<String, String>()
            lines.drop(1).forEach { line ->
                val colon = line.indexOf(':')
                if (colon <= 0) return@forEach
                val name = line.substring(0, colon).let { if (unescape) unescape(it) else it }
                // STOMP: the first occurrence of a repeated header wins.
                if (name !in headers) headers[name] =
                    line.substring(colon + 1).let { if (unescape) unescape(it) else it }
            }
            return StompFrame(command, headers, raw.substring(headerEnd + separatorLength))
        }

        private fun escape(value: String): String = buildString(value.length) {
            value.forEach { c ->
                when (c) {
                    '\\' -> append("\\\\")
                    ':' -> append("\\c")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    else -> append(c)
                }
            }
        }

        private fun unescape(value: String): String {
            if ('\\' !in value) return value
            val out = StringBuilder(value.length)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '\\' && i + 1 < value.length) {
                    when (value[i + 1]) {
                        '\\' -> out.append('\\')
                        'c' -> out.append(':')
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        else -> out.append(value[i + 1])
                    }
                    i += 2
                } else {
                    out.append(c)
                    i++
                }
            }
            return out.toString()
        }
    }
}
