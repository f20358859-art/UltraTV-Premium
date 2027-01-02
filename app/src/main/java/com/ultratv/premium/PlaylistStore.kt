
package com.ultratv.premium

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PlaylistSource(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val enabled: Boolean = true
)

object PlaylistStore {

    private const val PREFS = "ultratv_store"
    private const val KEY_CHANNELS = "channels"
    private const val KEY_PLAYLIST_URL = "playlist_url"
    private const val KEY_PLAYLISTS = "playlists"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // Carica tutte le playlist salvate sul telefono
    fun loadPlaylists(context: Context): List<PlaylistSource> {
        val preferences = prefs(context)

        val saved = preferences.getString(KEY_PLAYLISTS, null)

        if (saved == null) {
            val oldUrl = preferences.getString(KEY_PLAYLIST_URL, null)

            if (oldUrl.isNullOrBlank()) return emptyList()

            val migrated = listOf(
                PlaylistSource(
                    name = "Playlist principale",
                    url = oldUrl
                )
            )

            savePlaylists(context, migrated)
            return migrated
        }

        return try {
            val array = JSONArray(saved)
            val result = mutableListOf<PlaylistSource>()

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)

                result.add(
                    PlaylistSource(
                        id = item.optString("id"),
                        name = item.optString("name", "Playlist"),
                        url = item.optString("url"),
                        enabled = item.optBoolean("enabled", true)
                    )
                )
            }

            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    // Salva tutte le playlist
    fun savePlaylists(
        context: Context,
        playlists: List<PlaylistSource>
    ) {
        val array = JSONArray()

        playlists.forEach { playlist ->
            val item = JSONObject()
            item.put("id", playlist.id)
            item.put("name", playlist.name)
            item.put("url", playlist.url)
            item.put("enabled", playlist.enabled)
            array.put(item)
        }

        prefs(context).edit()
            .putString(KEY_PLAYLISTS, array.toString())
            .apply()
    }

    // Aggiunge una nuova playlist
    fun addPlaylist(
        context: Context,
        name: String,
        url: String
    ): Boolean {
        val cleanUrl = url.trim()

        if (!cleanUrl.startsWith("https://", true)) {
            return false
        }

        val current = loadPlaylists(context)

        if (current.any { it.url == cleanUrl }) {
            return false
        }

        val newPlaylist = PlaylistSource(
            name = name.trim().ifBlank { "Playlist ${current.size + 1}" },
            url = cleanUrl
        )

        savePlaylists(context, current + newPlaylist)
        return true
    }

    // Rimuove una playlist tramite ID
    fun removePlaylist(context: Context, id: String) {
        val updated = loadPlaylists(context)
            .filterNot { it.id == id }

        savePlaylists(context, updated)
    }

    // Compatibilità con il vecchio codice dell'app
    fun playlistUrl(context: Context): String? =
        loadPlaylists(context)
            .firstOrNull { it.enabled }
            ?.url

    fun savePlaylistUrl(context: Context, url: String) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("https://", true)) return

        val current = loadPlaylists(context)

        val updated = if (current.isEmpty()) {
            listOf(
                PlaylistSource(
                    name = "Playlist principale",
                    url = cleanUrl
                )
            )
        } else {
            current.toMutableList().apply {
                this[0] = this[0].copy(url = cleanUrl)
            }
        }

        savePlaylists(context, updated)
    }

    fun clearPlaylistUrl(context: Context) {
        savePlaylists(context, emptyList())

        prefs(context).edit()
            .remove(KEY_PLAYLIST_URL)
            .apply()
    }

    // Salva i canali
    fun saveChannels(context: Context, channels: List<TvChannel>) {
        val array = JSONArray()

        channels.forEach { channel ->
            val item = JSONObject()
            item.put("name", channel.name)
            item.put("url", channel.url)
            item.put("group", channel.group)
            item.put("logo", channel.logo)
            item.put("favorite", channel.isFavorite)
            array.put(item)
        }

        prefs(context).edit()
            .putString(KEY_CHANNELS, array.toString())
            .apply()
    }

    // Carica i canali
    fun loadChannels(context: Context): List<TvChannel> {
        val saved = prefs(context).getString(KEY_CHANNELS, null)
            ?: return emptyList()

        return try {
            val array = JSONArray(saved)
            val channels = mutableListOf<TvChannel>()

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)

                channels.add(
                    TvChannel(
                        name = item.optString("name"),
                        url = item.optString("url"),
                        group = item.optString("group"),
                        logo = item.optString("logo"),
                        isFavorite = item.optBoolean("favorite", false)
                    )
                )
            }

            channels
        } catch (_: Exception) {
            emptyList()
        }
    }

    // Mantiene i preferiti dopo gli aggiornamenti
    fun preserveFavorites(
        context: Context,
        updated: List<TvChannel>
    ): List<TvChannel> {
        val favorites = loadChannels(context)
            .filter { it.isFavorite }
            .map { it.url }
            .toSet()

        return updated.map { channel ->
            channel.copy(
                isFavorite = channel.url in favorites
            )
        }
    }
}
