package com.lagradost.cloudstream3.ui.player

/** A display host for the same GeneratorPlayer child and playback session. */
interface InlineEpisodePlayerHost {
    val inlinePlayerExpanded: Boolean
    fun setInlinePlayerExpanded(expanded: Boolean)
    fun closeInlinePlayer()
}
