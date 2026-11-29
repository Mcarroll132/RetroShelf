package com.example.retroshelf.util

// Reference: GenAI (Claude, Anthropic) helped write the IGDB / Twitch network code in this file.

import androidx.annotation.StringRes
import com.example.retroshelf.R

/** Sort orders offered on the Browse screen. IGDB has no prices, so there is no price sort. */
enum class BrowseSort(@param:StringRes val label: Int) {
    POPULAR(R.string.browse_sort_popular),
    TITLE_ASC(R.string.sort_title_asc),
    TITLE_DESC(R.string.sort_title_desc),
    RATING_DESC(R.string.browse_sort_rating_desc),
    RATING_ASC(R.string.browse_sort_rating_asc),
    NEWEST(R.string.browse_sort_newest),
    OLDEST(R.string.browse_sort_oldest)
}
