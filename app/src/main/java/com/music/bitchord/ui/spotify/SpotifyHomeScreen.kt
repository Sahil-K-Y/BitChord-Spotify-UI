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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.HomeChip
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState

/**
 * Real Spotify Android Home screen:
 *  - Inline [Avatar] + horizontal filter chips (All / Music / mood chips / Radio)
 *  - Subtle top wash tinted dynamically from the first quick-pick artwork
 *  - 2x4 compact #282828 shortcut grid with flush left square cover + green equalizer
 *  - Horizontal shelves with 152dp 4dp-radius covers (circles for artists)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SpotifyHomeScreen(
    state: UiState<List<HomeShelf>>,
    listState: LazyListState,
    chips: List<HomeChip>,
    selectedChip: HomeChip?,
    onChipSelect: (HomeChip?) -> Unit,
    currentSong: Song?,
    isPlaying: Boolean,
    accountName: String?,
    avatarUrl: String?,
    refreshing: Boolean,
    pullState: PullToRefreshState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onAvatarClick: () -> Unit,
    onOpenRadio: () -> Unit,
    onItemClick: (ShelfItem, String) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onLoadMore: () -> Unit,
    loadingMore: Boolean,
    contentPadding: PaddingValues,
    signedIn: Boolean,
    onSignIn: () -> Unit,
) {
    val shelves = (state as? UiState.Success)?.data.orEmpty()
    val quickPicks = remember(shelves) {
        val seen = HashSet<String>()
        val list = ArrayList<Pair<ShelfItem, String>>(8)
        for (shelf in shelves) {
            for (item in shelf.items) {
                val key = item.videoId ?: item.browseId ?: item.title
                if (seen.add(key)) {
                    list.add(item to shelf.title)
                    if (list.size >= 8) break
                }
            }
            if (list.size >= 8) break
        }
        list
    }
    val remainingShelves = remember(shelves, quickPicks) {
        val used = quickPicks.mapNotNull { it.first.videoId ?: it.first.browseId }.toSet()
        shelves.mapNotNull { shelf ->
            val filtered = shelf.items.filter { (it.videoId ?: it.browseId) !in used }
            if (filtered.size >= 2) shelf.copy(items = filtered) else shelf
        }
    }
    val firstArt = quickPicks.firstOrNull()?.first?.thumbnailUrl
    val topTint = rememberDominantColor(firstArt, fallback = Color(0xFF1F3B2B))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyTokens.Bg),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .background(
                    Brush.verticalGradient(
                        0f to topTint.copy(alpha = 0.56f),
                        0.45f to topTint.copy(alpha = 0.16f),
                        1f to Color.Transparent,
                    ),
                ),
        )

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = onRefresh,
            state = pullState,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 18.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                item(key = "sp-home-header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.width(SpotifyTokens.Gutter))
                        SpotifyAvatar(
                            avatarUrl = avatarUrl,
                            accountName = accountName,
                            size = 32.dp,
                            onClick = onAvatarClick,
                        )
                        Spacer(Modifier.width(10.dp))
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = SpotifyTokens.Gutter),
                        ) {
                            item {
                                HomePillChip(
                                    label = "All",
                                    selected = selectedChip == null,
                                    onClick = { onChipSelect(null) },
                                )
                            }
                            items(chips, key = { it.params }) { chip ->
                                HomePillChip(
                                    label = chip.title,
                                    selected = selectedChip?.params == chip.params,
                                    onClick = {
                                        onChipSelect(if (selectedChip?.params == chip.params) null else chip)
                                    },
                                )
                            }
                            item {
                                HomePillChip(
                                    label = "Radio",
                                    selected = false,
                                    onClick = onOpenRadio,
                                )
                            }
                        }
                    }
                }

                when (state) {
                    is UiState.Loading -> {
                        item(key = "sp-home-loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = SpotifyTokens.Green, strokeWidth = 2.5.dp)
                            }
                        }
                    }
                    is UiState.Error -> {
                        item(key = "sp-home-error") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Couldn't load your feed",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.W700,
                                )
                                Text(
                                    text = state.message,
                                    color = SpotifyTokens.TextSecondary,
                                    fontSize = 13.5.sp,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(SpotifyTokens.PillShape)
                                        .background(Color.White)
                                        .pressScale()
                                        .clickable(onClick = onRetry)
                                        .padding(horizontal = 24.dp, vertical = 10.dp),
                                ) {
                                    Text("Retry", color = Color.Black, fontWeight = FontWeight.W700, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                    is UiState.Success -> {
                        if (quickPicks.isNotEmpty() && selectedChip == null) {
                            item(key = "sp-quick-grid") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = SpotifyTokens.Gutter),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    quickPicks.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            pair.forEach { (item, shelfTitle) ->
                                                val isActive = currentSong != null &&
                                                    item.videoId != null &&
                                                    item.videoId == currentSong.videoId
                                                QuickPickTile(
                                                    item = item,
                                                    isActive = isActive,
                                                    isPlaying = isActive && isPlaying,
                                                    onClick = { onItemClick(item, shelfTitle) },
                                                    onLongClick = { onItemLongPress(item) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        if (!signedIn && selectedChip == null) {
                            item(key = "sp-signin-nudge") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = SpotifyTokens.Gutter)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SpotifyTokens.Elevated)
                                        .pressScale()
                                        .clickable(onClick = onSignIn)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "Personalize your Home",
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.W700,
                                        )
                                        Text(
                                            "Sign in with YouTube Music for your mixes & likes",
                                            color = SpotifyTokens.TextSecondary,
                                            fontSize = 12.5.sp,
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(SpotifyTokens.PillShape)
                                            .background(SpotifyTokens.Green)
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                    ) {
                                        Text("Sign in", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.W700)
                                    }
                                }
                            }
                        }

                        items(
                            items = if (selectedChip == null) remainingShelves else shelves,
                            key = { "${it.title}-${it.items.firstOrNull()?.videoId ?: it.items.firstOrNull()?.browseId}" },
                        ) { shelf ->
                            SpotifyShelfSection(
                                shelf = shelf,
                                currentSong = currentSong,
                                isPlaying = isPlaying,
                                onItemClick = { item -> onItemClick(item, shelf.title) },
                                onItemLongPress = onItemLongPress,
                            )
                        }

                        if (loadingMore) {
                            item(key = "sp-home-more") {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = SpotifyTokens.Green, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                }
                            }
                        } else {
                            item(key = "sp-home-trigger") {
                                Spacer(Modifier.height(1.dp))
                                androidx.compose.runtime.LaunchedEffect(shelves.size) {
                                    if (shelves.isNotEmpty()) onLoadMore()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(SpotifyTokens.PillShape)
            .background(if (selected) SpotifyTokens.Green else SpotifyTokens.Card)
            .pressScale()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.W600,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickPickTile(
    item: ShelfItem,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(SpotifyTokens.Card.copy(alpha = 0.92f))
            .pressScale()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpotifyArtwork(
            url = item.thumbnailUrl,
            cornerRadius = 0.dp,
            modifier = Modifier.size(56.dp),
        )
        Text(
            text = item.title,
            color = if (isActive) SpotifyTokens.Green else Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.W700,
            lineHeight = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )
        if (isActive) {
            SpotifyPlayingBars(
                isPlaying = isPlaying,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpotifyShelfSection(
    shelf: HomeShelf,
    currentSong: Song?,
    isPlaying: Boolean,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = shelf.title,
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.W700,
            letterSpacing = (-0.4).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = SpotifyTokens.Gutter),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = SpotifyTokens.Gutter),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(shelf.items) { item ->
                val isArtistCard = item.browseId?.startsWith("UC") == true && item.videoId == null
                val isCurrent = currentSong != null && item.videoId != null && item.videoId == currentSong.videoId
                Column(
                    modifier = Modifier
                        .width(150.dp)
                        .pressScale()
                        .combinedClickable(
                            onClick = { onItemClick(item) },
                            onLongClick = { onItemLongPress(item) },
                        ),
                    horizontalAlignment = if (isArtistCard) Alignment.CenterHorizontally else Alignment.Start,
                ) {
                    Box {
                        SpotifyArtwork(
                            url = item.thumbnailUrl,
                            cornerRadius = 4.dp,
                            circular = isArtistCard,
                            modifier = Modifier.size(150.dp),
                        )
                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 5.dp, vertical = 4.dp),
                            ) {
                                SpotifyPlayingBars(isPlaying = isPlaying)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.title,
                        color = if (isCurrent) SpotifyTokens.Green else Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.W600,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.subtitle.isNotBlank()) {
                        Text(
                            text = item.subtitle,
                            color = SpotifyTokens.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 15.sp,
                        )
                    }
                }
            }
        }
    }
}
