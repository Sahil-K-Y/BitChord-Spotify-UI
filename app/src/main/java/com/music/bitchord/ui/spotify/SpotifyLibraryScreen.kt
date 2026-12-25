package com.music.bitchord.ui.spotify

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.LibraryPage
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.UiState
import com.music.bitchord.ui.screens.LibraryLink

private data class LibraryEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val item: ShelfItem,
    val gradient: Brush? = null,
    val icon: ImageVector? = null,
    val pinned: Boolean = false,
    val isArtist: Boolean = false,
    val category: String = "Playlists",
)

/**
 * Real Spotify Android "Your Library" screen:
 *  - [Avatar] Your Library  [Search] [+]
 *  - Dynamic filter pills (All / Playlists / Albums / Artists / Downloads)
 *  - Sort bar (↕ Recents / A–Z) + List/Grid toggle
 *  - Pinned Liked Songs purple-gradient heart tile with green thumbtack pin
 *  - Distinct gradient tiles for Downloads / Local / Cache + all YT Music collections
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpotifyLibraryScreen(
    state: UiState<LibraryPage>,
    links: List<LibraryLink>,
    deviceItems: List<ShelfItem>,
    listState: LazyListState,
    accountName: String?,
    avatarUrl: String?,
    onAvatarClick: () -> Unit,
    onSearchClick: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    contentPadding: PaddingValues,
) {
    var activeFilter by remember { mutableStateOf("All") }
    var sortAlpha by remember { mutableStateOf(false) }
    var gridMode by remember { mutableStateOf(false) }

    val page = (state as? UiState.Success)?.data
    val entries = remember(page, links, deviceItems, activeFilter, sortAlpha) {
        val list = ArrayList<LibraryEntry>()
        if (page != null) {
            list.add(
                LibraryEntry(
                    id = "pinned-liked",
                    title = "Liked Songs",
                    subtitle = "Playlist • ${page.likedSongs.size} songs",
                    item = ShelfItem(
                        title = "Liked Songs",
                        subtitle = "${page.likedSongs.size} songs",
                        thumbnailUrl = null,
                        videoId = null,
                        browseId = "VLLM",
                    ),
                    gradient = SpotifyTokens.LikedGradient,
                    icon = Icons.Rounded.Favorite,
                    pinned = true,
                    category = "Playlists",
                ),
            )
        }
        links.forEach { link ->
            val id = link.item.browseId.orEmpty()
            val grad = when (id) {
                "local:downloads" -> SpotifyTokens.DownloadsGradient
                "local:all" -> SpotifyTokens.LocalGradient
                "local:cache" -> SpotifyTokens.CacheGradient
                else -> SpotifyTokens.RadioGradient
            }
            val icon = when (id) {
                "local:downloads" -> Icons.Rounded.DownloadDone
                "local:cache" -> Icons.Rounded.Cached
                else -> Icons.Rounded.Folder
            }
            list.add(
                LibraryEntry(
                    id = "link-$id-${link.item.title}",
                    title = link.item.title,
                    subtitle = link.item.subtitle.ifBlank { "Device" },
                    item = link.item,
                    gradient = grad,
                    icon = icon,
                    category = "Downloads",
                ),
            )
        }
        deviceItems.forEach { item ->
            list.add(
                LibraryEntry(
                    id = "dev-${item.browseId ?: item.title}",
                    title = item.title,
                    subtitle = item.subtitle.ifBlank { "Playlist" },
                    item = item,
                    category = "Playlists",
                ),
            )
        }
        page?.shelves.orEmpty().forEach { shelf ->
            val cat = when {
                shelf.title.contains("Artist", ignoreCase = true) -> "Artists"
                shelf.title.contains("Album", ignoreCase = true) -> "Albums"
                else -> "Playlists"
            }
            shelf.items.forEach { item ->
                if (item.browseId != null) {
                    val artistCard = cat == "Artists" || item.browseId?.startsWith("UC") == true
                    list.add(
                        LibraryEntry(
                            id = "lib-${item.browseId}-${item.title}",
                            title = item.title,
                            subtitle = item.subtitle.ifBlank { cat.removeSuffix("s") },
                            item = item,
                            isArtist = artistCard,
                            category = if (artistCard) "Artists" else cat,
                        ),
                    )
                }
            }
        }
        val filtered = if (activeFilter == "All") list else list.filter { it.category == activeFilter }
        val pinned = filtered.filter { it.pinned }
        val rest = filtered.filterNot { it.pinned }
        val sortedRest = if (sortAlpha) rest.sortedBy { it.title.lowercase() } else rest
        pinned + sortedRest
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyTokens.Bg)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = SpotifyTokens.Gutter, end = 6.dp, top = 10.dp, bottom = 8.dp),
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
                text = "Your Library",
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.W700,
                letterSpacing = (-0.4).sp,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSearchClick) {
                Icon(Icons.Outlined.Search, contentDescription = "Search", tint = Color.White)
            }
            IconButton(onClick = onCreatePlaylist) {
                Icon(Icons.Outlined.Add, contentDescription = "Create playlist", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = SpotifyTokens.Gutter),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 4.dp),
        ) {
            items(listOf("All", "Playlists", "Albums", "Artists", "Downloads")) { chip ->
                val selected = activeFilter == chip
                Box(
                    modifier = Modifier
                        .clip(SpotifyTokens.PillShape)
                        .background(if (selected) SpotifyTokens.Green else SpotifyTokens.Card)
                        .pressScale()
                        .clickable { activeFilter = chip }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = chip,
                        color = if (selected) Color.Black else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.W600,
                    )
                }
            }
        }

        // Subtle sort + grid/list toggle row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = SpotifyTokens.Gutter, end = 6.dp, top = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .pressScale()
                    .clickable { sortAlpha = !sortAlpha }
                    .padding(vertical = 6.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = "Sort",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (sortAlpha) "Alphabetical" else "Recents",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.W600,
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { gridMode = !gridMode }) {
                Icon(
                    imageVector = if (gridMode) Icons.AutoMirrored.Rounded.FormatListBulleted else Icons.Outlined.GridView,
                    contentDescription = "Toggle layout",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
                top = 4.dp,
            ),
        ) {
            if (gridMode) {
                items(entries.chunked(2), key = { "g-${it.first().id}" }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SpotifyTokens.Gutter, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { entry ->
                            LibraryGridCard(
                                entry = entry,
                                onClick = { onItemClick(entry.item) },
                                onLongClick = { onItemLongPress(entry.item) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale()
                            .combinedClickable(
                                onClick = { onItemClick(entry.item) },
                                onLongClick = { onItemLongPress(entry.item) },
                            )
                            .padding(horizontal = SpotifyTokens.Gutter, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (entry.gradient != null && entry.icon != null) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(SpotifyTokens.ArtShape)
                                    .background(entry.gradient),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(entry.icon, null, tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                        } else {
                            SpotifyArtwork(
                                url = entry.item.thumbnailUrl,
                                cornerRadius = 4.dp,
                                circular = entry.isArtist,
                                modifier = Modifier.size(62.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                color = Color.White,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.W600,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (entry.pinned) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Pinned",
                                        tint = SpotifyTokens.Green,
                                        modifier = Modifier
                                            .size(13.dp)
                                            .padding(end = 3.dp),
                                    )
                                }
                                Text(
                                    text = entry.subtitle,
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
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryGridCard(
    entry: LibraryEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick),
        horizontalAlignment = if (entry.isArtist) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        if (entry.gradient != null && entry.icon != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(SpotifyTokens.ArtShape)
                    .background(entry.gradient),
                contentAlignment = Alignment.Center,
            ) {
                Icon(entry.icon, null, tint = Color.White, modifier = Modifier.size(54.dp))
            }
        } else {
            SpotifyArtwork(
                url = entry.item.thumbnailUrl,
                cornerRadius = 4.dp,
                circular = entry.isArtist,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = entry.title,
            color = Color.White,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.W600,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = entry.subtitle,
            color = SpotifyTokens.TextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
