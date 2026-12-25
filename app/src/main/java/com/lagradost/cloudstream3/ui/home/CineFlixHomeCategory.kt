package com.lagradost.cloudstream3.ui.home

import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.TvType

/**
 * Routes category selection to an already enabled provider.
 * Language is a provider capability, not a title's country of origin.
 */
internal enum class CineFlixHomeCategory(val title: Int, val isLanguageBased: Boolean = false) {
    HOME(R.string.title_home),
    MOVIE(R.string.cineflix_category_movie),
    INDIAN(R.string.cineflix_category_indian, true),
    ASIAN(R.string.cineflix_category_asian),
    ANIME(R.string.cineflix_category_anime),
    WESTERN(R.string.cineflix_category_western, true);

    fun matches(provider: MainAPI): Boolean {
        if (!provider.hasMainPage) return false
        val types = provider.supportedTypes
        if (types.none { it != TvType.NSFW }) return false
        val language = provider.lang.lowercase().substringBefore('-').substringBefore('_')
        return when (this) {
            HOME -> true
            MOVIE -> TvType.Movie in types
            INDIAN -> language in setOf("hi", "bn", "ta", "te", "ml", "kn", "mr", "gu", "pa", "or", "as")
            ASIAN -> TvType.AsianDrama in types
            ANIME -> types.any { it in setOf(TvType.Anime, TvType.AnimeMovie, TvType.OVA) }
            WESTERN -> language in setOf("en", "fr", "es", "de", "it", "pt", "nl")
        }
    }
}
