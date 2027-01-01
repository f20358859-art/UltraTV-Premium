
package com.ultratv.premium

data class TvChannel(
    val name: String,
    val url: String,
    val group: String = "",
    val logo: String = "",
    val isFavorite: Boolean = false
)

object ChannelCategories {
    const val HOME = "Home"
    const val LIVE = "TV in diretta"
    const val MOVIES = "Film"
    const val SERIES = "Serie TV"
    const val SPORTS = "Sport"
    const val KIDS = "Bambini"
    const val DOCS = "Documentari"
    const val FAVORITES = "Preferiti"

    val all = listOf(LIVE, MOVIES, SERIES, SPORTS, KIDS, DOCS, FAVORITES)

    fun of(channel: TvChannel): String {
        val text = "${channel.group} ${channel.name}".lowercase()
        return when {
            listOf("movie", "film", "cinema", "vod").any { text.contains(it) } -> MOVIES
            listOf("series", "serie", "tv show", "stagion").any { text.contains(it) } -> SERIES
            listOf("sport", "calcio", "football", "basket", "tennis", "formula 1").any { text.contains(it) } -> SPORTS
            listOf("kids", "bambini", "cartoon", "children", "ragazzi", "junior").any { text.contains(it) } -> KIDS
            listOf("documentary", "documentari", "natura", "storia").any { text.contains(it) } -> DOCS
            else -> LIVE
        }
    }
}
