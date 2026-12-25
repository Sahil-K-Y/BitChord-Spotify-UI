package com.music.bitchord.ui.spotify

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nightlife
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.EntityType
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchHistoryEntity
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState

private data class SpotifyBrowseTile(
    val title: String,
    val query: String,
    val color: Color,
    val icon: ImageVector,
)

private val browseTiles = listOf(
    SpotifyBrowseTile("Bollywood", "Bollywood hits", Color(0xFFDC148C), Icons.Rounded.Star),
    SpotifyBrowseTile("Punjabi", "Punjabi top hits", Color(0xFFE8115B), Icons.Rounded.LocalFireDepartment),
    SpotifyBrowseTile("Pop", "Pop hits", Color(0xFF148A08), Icons.Rounded.MusicNote),
    SpotifyBrowseTile("Hip-Hop", "Hip Hop rap hits", Color(0xFFBC5900), Icons.Rounded.GraphicEq),
    SpotifyBrowseTile("Chill", "Chill lo-fi songs", Color(0xFF0D73EC), Icons.Rounded.Cloud),
    SpotifyBrowseTile("Workout", "Workout gym music", Color(0xFF777777), Icons.Rounded.Bolt),
    SpotifyBrowseTile("Party", "Party dance hits", Color(0xFF8D67AB), Icons.Rounded.Nightlife),
    SpotifyBrowseTile("Love", "Romantic love songs", Color(0xFFE91429), Icons.Rounded.Favorite),
    SpotifyBrowseTile("Focus", "Focus study music", Color(0xFF503750), Icons.Rounded.Headphones),
    SpotifyBrowseTile("Devotional", "Bhakti devotional songs", Color(0xFFC67B00), Icons.Rounded.WbSunny),
    SpotifyBrowseTile("Indie", "Indian indie songs", Color(0xFFE13300), Icons.Rounded.Spa),
    SpotifyBrowseTile("90s Hits", "90s Bollywood classics", Color(0xFF1E3264), Icons.Rounded.Star),
)

/**
 * Real Spotify Android Search screen:
 *  - [Avatar] Search header
 *  - Full-width crisp white search box ("What do you want to listen to?")
 *  - Recent searches with × delete & Clear all
 *  - 2-column colored Browse all cards with tilted bottom-right cover squares
 *  - Live YouTube Music search results with Top result + filter pills + ⋮ menu
 */
@Composable
fun SpotifySearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    filter: SearchFilter,
    onFilterChange: (SearchFilter) -> Unit,
    results: UiState<List<SearchResult>>?,
    history: List<SearchHistoryEntity>,
    onHistoryClick: (SearchHistoryEntity) -> Unit,
    onHistoryRemove: (String) -> Unit,
    onHistoryClear: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMenu: (Song) -> Unit,
    onBrowseClick: (BrowseItem) -> Unit,
    currentSong: Song?,
    isPlaying: Boolean,
    accountName: String?,
    avatarUrl: String?,
    onAvatarClick: () -> Unit,
    listState: LazyListState,
    contentPadding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyTokens.Bg)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SpotifyTokens.Gutter, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpotifyAvatar(
                avatarUrl = avatarUrl,
                accountName = accountName,
                size = 32.dp,
                onClick = onAvatarClick,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Search",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.W700,
                letterSpacing = (-0.4).sp,
            )
        }

        // Crisp white Spotify search field
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SpotifyTokens.Gutter)
                .height(48.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = Color(0xFF121212),
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "What do you want to listen to?",
                        color = Color(0xFF535353),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.W500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color(0xFF121212),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.W500,
                    ),
                    cursorBrush = SolidColor(SpotifyTokens.GreenDeep),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = Color(0xFF535353),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        if (query.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = SpotifyTokens.Gutter),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    listOf(
                        SearchFilter.ALL,
                        SearchFilter.SONGS,
                        SearchFilter.ALBUMS,
                        SearchFilter.ARTISTS,
                        SearchFilter.PLAYLISTS,
                    ),
                ) { item ->
                    val selected = item == filter
                    Box(
                        modifier = Modifier
                            .clip(SpotifyTokens.PillShape)
                            .background(if (selected) SpotifyTokens.Green else SpotifyTokens.Card)
                            .pressScale()
                            .clickable { onFilterChange(item) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = item.label,
                            color = if (selected) Color.Black else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.W600,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 20.dp),
        ) {
            if (query.isBlank()) {
                if (history.isNotEmpty()) {
                    item(key = "sp-recent-header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SpotifyTokens.Gutter, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Recent searches",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.W700,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Clear",
                                color = SpotifyTokens.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.W600,
                                modifier = Modifier
                                    .pressScale()
                                    .clickable(onClick = onHistoryClear)
                                    .padding(vertical = 4.dp, horizontal = 6.dp),
                            )
                        }
                    }
                    items(history.take(6), key = { "hist-${it.id}" }) { entity ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale()
                                .clickable { onHistoryClick(entity) }
                                .padding(horizontal = SpotifyTokens.Gutter, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpotifyArtwork(
                                url = entity.artworkUrl,
                                cornerRadius = 4.dp,
                                circular = entity.entityType == EntityType.ARTIST,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = entity.title,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.W600,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append(entity.entityType.name.lowercase().replaceFirstChar(Char::uppercase))
                                        if (entity.subtitle.isNotBlank()) append(" • ${entity.subtitle}")
                                    },
                                    color = SpotifyTokens.TextSecondary,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onHistoryRemove(entity.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove",
                                    tint = SpotifyTokens.TextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }

                item(key = "sp-browse-title") {
                    Text(
                        text = "Browse all",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.W700,
                        modifier = Modifier.padding(horizontal = SpotifyTokens.Gutter, vertical = 8.dp),
                    )
                }
                items(browseTiles.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SpotifyTokens.Gutter, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { tile ->
                            BrowseCategoryCard(
                                tile = tile,
                                onClick = {
                                    onQueryChange(tile.query)
                                    onSubmit()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                when (results) {
                    is UiState.Loading -> {
                        item {
                            Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = SpotifyTokens.Green, strokeWidth = 2.5.dp)
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Text(
                                text = results.message,
                                color = SpotifyTokens.TextSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(24.dp),
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (results.data.isEmpty()) {
                            item {
                                Text(
                                    text = "No results found for \"$query\"",
                                    color = SpotifyTokens.TextSecondary,
                                    fontSize = 15.sp,
                                    modifier = Modifier.padding(24.dp),
                                )
                            }
                        } else {
                            items(results.data) { result ->
                                when (result) {
                                    is SearchResult.TopTrack -> SearchSongRow(
                                        song = result.song,
                                        isActive = currentSong?.videoId == result.song.videoId,
                                        isPlaying = isPlaying,
                                        onClick = { onSongClick(result.song) },
                                        onMenu = { onSongMenu(result.song) },
                                    )
                                    is SearchResult.Track -> SearchSongRow(
                                        song = result.song,
                                        isActive = currentSong?.videoId == result.song.videoId,
                                        isPlaying = isPlaying,
                                        onClick = { onSongClick(result.song) },
                                        onMenu = { onSongMenu(result.song) },
                                    )
                                    is SearchResult.Browse -> Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .pressScale()
                                            .clickable { onBrowseClick(result.item) }
                                            .padding(horizontal = SpotifyTokens.Gutter, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        SpotifyArtwork(
                                            url = result.item.thumbnailUrl,
                                            cornerRadius = 4.dp,
                                            circular = result.item.type == BrowseType.ARTIST,
                                            modifier = Modifier.size(50.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = result.item.title,
                                                color = Color.White,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.W600,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = buildString {
                                                    append(result.item.type.name.lowercase().replaceFirstChar(Char::uppercase))
                                                    if (result.item.subtitle.isNotBlank()) append(" • ${result.item.subtitle}")
                                                },
                                                color = SpotifyTokens.TextSecondary,
                                                fontSize = 12.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    null -> Unit
                }
            }
        }
    }
}

@Composable
private fun SearchSongRow(
    song: Song,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMenu: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale()
            .clickable(onClick = onClick)
            .padding(start = SpotifyTokens.Gutter, end = 6.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpotifyArtwork(
            url = song.thumbnailUrl,
            cornerRadius = 4.dp,
            modifier = Modifier.size(50.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = if (isActive) SpotifyTokens.Green else Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.W600,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isActive) {
                    SpotifyPlayingBars(isPlaying = isPlaying, modifier = Modifier.padding(end = 6.dp))
                }
                Text(
                    text = "Song • ${song.artist}",
                    color = SpotifyTokens.TextSecondary,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onMenu) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "More options",
                tint = SpotifyTokens.TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun BrowseCategoryCard(
    tile: SpotifyBrowseTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(98.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(tile.color)
            .pressScale()
            .clickable(onClick = onClick),
    ) {
        Text(
            text = tile.title,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.W700,
            maxLines = 2,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 12.dp, start = 12.dp, end = 64.dp),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 8.dp)
                .size(64.dp)
                .rotate(24f)
                .shadow(8.dp, RoundedCornerShape(4.dp))
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = tile.icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
