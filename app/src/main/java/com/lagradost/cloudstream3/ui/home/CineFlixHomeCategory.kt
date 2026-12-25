package com.lagradost.cloudstream3.ui.home

import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.TvType

/** Routes category selection to an already enabled provider by media type. */
internal enum class CineFlixHomeCategory(val title: Int) {
    HOME(R.string.title_home),
    MOVIE(R.string.cineflix_category_movie),
    SERIES(R.string.cineflix_category_series),
    ANIME(R.string.cineflix_category_anime),
    ASIAN(R.string.cineflix_category_asian);

    fun matches(provider: MainAPI): Boolean {
        if (!provider.hasMainPage) return false
        val types = provider.supportedTypes
        if (types.none { it != TvType.NSFW }) return false
        return when (this) {
            HOME -> true
            MOVIE -> TvType.Movie in types
            SERIES -> TvType.TvSeries in types || TvType.AsianDrama in types
            ANIME -> types.any { it in setOf(TvType.Anime, TvType.AnimeMovie, TvType.OVA) }
            ASIAN -> TvType.AsianDrama in types
        }
    }
}
