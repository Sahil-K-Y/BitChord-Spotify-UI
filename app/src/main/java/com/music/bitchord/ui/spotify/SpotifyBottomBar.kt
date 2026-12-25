package com.music.bitchord.ui.spotify

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.Song

/**
 * Full-width authentic Spotify Android MiniPlayer (solid darkened artwork color,
 * 4dp cover, bold title + muted artist, Cast, Save +, Play/Pause, flush 2dp progress).
 */
@Composable
fun SpotifyMiniPlayer(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    progress: () -> Float,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleLike: () -> Unit,
    onExpand: () -> Unit,
    onOpenDevices: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val dominant = rememberDominantColor(song.thumbnailUrl, fallback = Color(0xFF282828))
    val containerColor by animateColorAsState(
        targetValue = Color(
            red = dominant.red * 0.72f,
            green = dominant.green * 0.72f,
            blue = dominant.blue * 0.72f,
            alpha = 1f,
        ),
        animationSpec = tween(320),
        label = "miniColor",
    )
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .pressScale()
            .clickable(onClick = onExpand)
            .pointerInput(song.videoId) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        if (dragAccum < -90f) onNext()
                        else if (dragAccum > 90f) onPrevious()
                        dragAccum = 0f
                    },
                    onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                )
            },
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(start = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpotifyArtwork(
                    url = song.thumbnailUrl,
                    cornerRadius = 4.dp,
                    modifier = Modifier.size(40.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.W700,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = song.artist,
                        color = Color.White.copy(alpha = 0.74f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.W400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (onOpenDevices != null) {
                    IconButton(onClick = onOpenDevices, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Cast,
                            contentDescription = "Devices",
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                IconButton(onClick = onToggleLike, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.CheckCircle else Icons.Outlined.AddCircleOutline,
                        contentDescription = if (isLiked) "Saved" else "Add to Liked Songs",
                        tint = if (isLiked) SpotifyTokens.Green else Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(onClick = onPlayPause, modifier = Modifier.size(40.dp)) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        AnimatedPlayIcon(isPlaying) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(2.dp),
            ) {
                val frac = progress().coerceIn(0f, 1f)
                val r = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(color = Color.White.copy(alpha = 0.25f), cornerRadius = r)
                if (frac > 0f) {
                    drawRoundRect(
                        color = Color.White,
                        size = Size(size.width * frac, size.height),
                        cornerRadius = r,
                    )
                }
            }
        }
    }
}

/**
 * Flush full-width Spotify Android bottom navigation bar (4 tabs:
 * Home · Search · Your Library · Create) over a smooth black vertical fade.
 */
@Composable
fun SpotifyBottomNavBar(
    selectedTab: Int,
    homeTabIndex: Int,
    searchTabIndex: Int,
    libraryTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    onActiveTabTap: () -> Unit,
    onOpenCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barBrush = remember {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.22f to Color(0xE6000000),
            0.55f to Color(0xFA000000),
            1f to Color.Black,
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(barBrush)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 10.dp, bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            val isHome = selectedTab == homeTabIndex || selectedTab == 2
            val isSearch = selectedTab == searchTabIndex || selectedTab == 1
            val isLibrary = selectedTab == libraryTabIndex

            NavTabItem(
                label = "Home",
                selected = isHome,
                icon = if (isHome) Icons.Rounded.Home else Icons.Outlined.Home,
                onClick = { if (isHome) onActiveTabTap() else onSelectTab(homeTabIndex) },
                modifier = Modifier.weight(1f),
            )
            NavTabItem(
                label = "Search",
                selected = isSearch,
                icon = if (isSearch) Icons.Rounded.Search else Icons.Outlined.Search,
                onClick = { if (isSearch) onActiveTabTap() else onSelectTab(searchTabIndex) },
                modifier = Modifier.weight(1f),
            )
            NavTabItem(
                label = "Your Library",
                selected = isLibrary,
                icon = if (isLibrary) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic,
                onClick = { if (isLibrary) onActiveTabTap() else onSelectTab(libraryTabIndex) },
                modifier = Modifier.weight(1f),
            )
            NavTabItem(
                label = "Create",
                selected = false,
                icon = Icons.Outlined.Add,
                onClick = onOpenCreate,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NavTabItem(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint by animateColorAsState(
        targetValue = if (selected) Color.White else SpotifyTokens.TextSecondary,
        animationSpec = tween(140),
        label = "navTint",
    )
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(25.dp),
        )
        Text(
            text = label,
            color = tint,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.W700 else FontWeight.W400,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyCreateSheet(
    onDismiss: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenRadio: () -> Unit,
    onOpenLocalMusic: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpotifyTokens.Sheet,
        shape = SpotifyTokens.SheetShape,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(SpotifyTokens.PillShape)
                    .background(Color(0xFF535353)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CreateRow(
                icon = Icons.Rounded.PlaylistAdd,
                title = "Playlist",
                subtitle = "Build a playlist with songs or episodes",
                onClick = { onDismiss(); onCreatePlaylist() },
            )
            CreateRow(
                icon = Icons.Rounded.Radio,
                title = "Mix & Radio",
                subtitle = "Start a personalized radio mix",
                onClick = { onDismiss(); onOpenRadio() },
            )
            CreateRow(
                icon = Icons.Rounded.FolderOpen,
                title = "Local music",
                subtitle = "Play songs saved on your phone",
                onClick = { onDismiss(); onOpenLocalMusic() },
            )
        }
    }
}

@Composable
private fun CreateRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .pressScale()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(SpotifyTokens.Card),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.W700)
            Text(subtitle, color = SpotifyTokens.TextSecondary, fontSize = 13.sp)
        }
    }
}
