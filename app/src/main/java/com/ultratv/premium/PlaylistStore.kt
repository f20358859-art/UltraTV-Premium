package com.ultratv.premium

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object PlaylistStore {

    private const val PREFS = "ultratv_store"
    private const val KEY_CHANNELS = "channels"
    private const val KEY_PLAYLIST_URL = "playlist_url"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun playlistUrl(context: Context): String? =
        prefs(context).getString(KEY_PLAYLIST_URL, null)

    fun savePlaylistUrl(context: Context, url: String) {
        prefs(context).edit()
            .putString(KEY_PLAYLIST_URL, url)
            .apply()
    }

    fun clearPlaylistUrl(context: Context) {
        prefs(context).edit()
            .remove(KEY_PLAYLIST_URL)
            .apply()
    }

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
