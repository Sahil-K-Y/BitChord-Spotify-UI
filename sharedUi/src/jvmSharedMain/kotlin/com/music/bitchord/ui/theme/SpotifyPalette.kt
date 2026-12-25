package com.music.bitchord.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Canonical design tokens for the Spotify-inspired mobile interface.
 *
 * Shared across `:sharedUi` and `:app` so every screen, card, chip, mini-player,
 * and transport control draws from the same charcoal surface hierarchy and
 * signature green accent.
 */
object SpotifyPalette {
    /** Primary signature accent (Play buttons, active track titles, liked badges, active chips). */
    val Green = Color(0xFF8B5CF6)

    /** Slightly brighter hover / pressed green highlight. */
    val GreenBright = Color(0xFFA78BFA)

    /** Deeper green tint used for ambient Home top washes fading into [Base]. */
    val GreenWash = Color(0xFF3B1F7A)

    /** True black chrome reserved for the docked bottom navigation bar and deep scrims. */
    val ChromeBlack = Color(0xFF000000)

    /** Primary dark page surface (#121212). */
    val Base = Color(0xFF121212)

    /** Elevated card and container surface (#181818). */
    val Elevated = Color(0xFF181818)

    /** Quick-pick tiles, unselected chips, secondary pills (#242424). */
    val SurfaceHigh = Color(0xFF242424)

    /** Mini-player fallback fill and pressed tile state (#282828). */
    val SurfaceHover = Color(0xFF282828)

    /** Subtle hairline divider matching dark Spotify lists (#2E2E2E). */
    val Outline = Color(0xFF2E2E2E)

    /** Crisp muted secondary text with strong contrast on [Base] (#B3B3B3). */
    val Subtext = Color(0xFFB3B3B3)

    /** Dimmer tertiary metadata text (#7F7F7F). */
    val SubtextDim = Color(0xFF7F7F7F)

    /** High-contrast white search field container used on the Search tab. */
    val LightSearchContainer = Color(0xFFFFFFFF)
    val LightSearchContent = Color(0xFF121212)

    /** Liked Songs gradient pair used in Library. */
    val LikedGradientStart = Color(0xFF450AF5)
    val LikedGradientEnd = Color(0xFFC4EFD9)

    /** Tight Spotify-style corners across covers, quick picks, and the floating mini-player. */
    val ArtShape = RoundedCornerShape(4.dp)
    val CardShape = RoundedCornerShape(6.dp)
    val TileShape = RoundedCornerShape(4.dp)
    val MiniPlayerShape = RoundedCornerShape(8.dp)
    val SearchFieldShape = RoundedCornerShape(6.dp)
    val CategoryShape = RoundedCornerShape(4.dp)
}
