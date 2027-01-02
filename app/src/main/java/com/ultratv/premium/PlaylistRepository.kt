package com.ultratv.premium

import java.net.HttpURLConnection
import java.net.URL

object M3uParser {
    private val attributeRegex = Regex("""([\w-]+)\s*=\s*"([^"]*)"""")

    fun parse(text: String): List<TvChannel> {
        val lines = text.removePrefix("\uFEFF").lineSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .toList()

        val result = mutableListOf<TvChannel>()
        var pendingName: String? = null
        var pendingGroup = ""
        var pendingLogo = ""

        for (line in lines) {
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val comma = line.indexOf(',')
                    pendingName = if (comma >= 0) {
                        line.substring(comma + 1).trim()
                    } else {
                        "Canale"
                    }

                    val attrs = attributeRegex.findAll(line.substringBefore(',', line))
                        .associate {
                            it.groupValues[1].lowercase() to it.groupValues[2]
                        }

                    pendingGroup = attrs["group-title"].orEmpty()
                    pendingLogo = attrs["tvg-logo"].orEmpty()
                }

                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    pendingGroup = line.substringAfter(':').trim()
                }

                line.startsWith("#") -> Unit

                pendingName != null &&
                    (line.startsWith("https://", true) ||
                     line.startsWith("http://", true)) -> {

                    result += TvChannel(
                        name = pendingName!!.ifBlank { "Canale" },
                        url = line,
                        group = pendingGroup,
                        logo = pendingLogo
                    )

                    pendingName = null
                    pendingGroup = ""
                    pendingLogo = ""
                }
            }
        }

        return result.distinctBy { it.url }
    }
}

object PlaylistRepository {

    fun fetch(urlText: String): List<TvChannel> {
        val parsed = URL(urlText)

        require(parsed.protocol.equals("https", true)) {
            "Per sicurezza sono accettati solo indirizzi HTTPS."
        }

        val connection = (parsed.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 25_000
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "UltraTV-Premium/1.1 Android")
            setRequestProperty(
                "Accept",
                "application/x-mpegURL, audio/x-mpegurl, text/plain, */*"
            )
        }

        try {
            val code = connection.responseCode

            if (code !in 200..299) {
                error("Il server ha risposto con codice HTTP $code.")
            }

            val body = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            require(body.length <= 20 * 1024 * 1024) {
                "La playlist supera il limite di 20 MB."
            }

            return M3uParser.parse(body)

        } finally {
            connection.disconnect()
        }
    }
}
