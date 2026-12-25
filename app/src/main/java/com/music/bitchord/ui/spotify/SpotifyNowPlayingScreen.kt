package com.music.bitchord.ui.spotify

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.PlaybackPosition

/**
 * 100% authentic, scrollable Spotify Android Now Playing screen:
 *  - Header: ⌄ · PLAYING FROM / source · ⋮
 *  - Large square 8dp artwork (horizontal swipe to skip)
 *  - Bold 22sp title + clickable artist + green CheckCircle / AddCircleOutline
 *  - Draggable thin white scrubber + tabular (tnum) timestamps
 *  - 5-button transport row (Shuffle · Prev · 64dp White Play/Pause · Next · Repeat)
 *  - Utility row: Devices/Cast · Share · Queue
 *  - Scrollable cards BELOW controls:
 *      1. Colored Live Synced Lyrics card (tap for fullscreen lyrics!)
 *      2. About the artist card (opens artist page)
 *      3. Credits card
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyNowPlayingScreen(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    queue: List<Song>,
    queueIndex: Int,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    likeStatus: LikeStatus,
    lyrics: List<LyricLine>?,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenArtist: (String?, String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaybackSource: () -> Unit,
) {
    val context = LocalContext.current
    val dominant = rememberDominantColor(song.thumbnailUrl, fallback = Color(0xFF282828))
    val lyricsCardColor = remember(dominant) {
        Color(
            red = (dominant.red * 0.92f).coerceIn(0.18f, 0.72f),
            green = (dominant.green * 0.92f).coerceIn(0.18f, 0.72f),
            blue = (dominant.blue * 0.92f).coerceIn(0.18f, 0.72f),
            alpha = 1f,
        )
    }

    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var showFullLyrics by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showAod by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val posMs = position.positionMs
    val safeDur = durationMs.coerceAtLeast(1L)
    val liveFrac = (posMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val shownFrac = if (dragging) dragFraction else liveFrac

    val shareTrack: () -> Unit = {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "${song.title} — ${song.artist}\nhttps://music.youtube.com/watch?v=${song.videoId}",
            )
        }
        context.startActivity(Intent.createChooser(send, "Share song"))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyTokens.Bg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to dominant,
                        0.46f to Color(
                            red = dominant.red * 0.55f,
                            green = dominant.green * 0.55f,
                            blue = dominant.blue * 0.55f,
                            alpha = 1f,
                        ),
                        0.82f to SpotifyTokens.Bg,
                        1f to SpotifyTokens.Bg,
                    ),
                )
                .verticalScroll(scrollState)
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header bar: ⌄ · PLAYING FROM / source · ⋮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .pressScale()
                        .clickable(onClick = onOpenPlaybackSource)
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (song.radioName != null) "PLAYING FROM RADIO" else "PLAYING FROM",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.W600,
                        letterSpacing = 1.4.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = song.radioName ?: song.playbackSource ?: song.albumName ?: "Queue",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.W700,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
                IconButton(onClick = onOpenMenu, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More options",
                        tint = Color.White,
                        modifier = Modifier.size(23.dp),
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Large square album artwork with horizontal swipe skip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .aspectRatio(1f)
                    .shadow(24.dp, RoundedCornerShape(8.dp))
                    .trackGestures(
                        key = song.videoId,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onDoubleTap = { if (likeStatus != LikeStatus.LIKE) onToggleLike() },
                    ),
            ) {
                SpotifyArtwork(
                    url = song.thumbnailUrl,
                    cornerRadius = 8.dp,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(Modifier.height(34.dp))

            // Title / Artist / Save +
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.W700,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = song.artist,
                        color = Color.White.copy(alpha = 0.74f),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.W500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { onOpenArtist(song.artistId, song.artist) },
                    )
                }
                Spacer(Modifier.width(12.dp))
                IconButton(onClick = onToggleLike, modifier = Modifier.size(42.dp)) {
                    Icon(
                        imageVector = if (likeStatus == LikeStatus.LIKE) Icons.Rounded.CheckCircle else Icons.Outlined.AddCircleOutline,
                        contentDescription = if (likeStatus == LikeStatus.LIKE) "Saved" else "Save",
                        tint = if (likeStatus == LikeStatus.LIKE) SpotifyTokens.Green else Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Crisp Spotify hairline scrubber + tabular timestamps
            Slider(
                value = shownFrac,
                onValueChange = {
                    dragging = true
                    dragFraction = it
                },
                onValueChangeFinished = {
                    onSeekFraction(dragFraction)
                    dragging = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatSpotifyTime((shownFrac * safeDur).toLong()),
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.W500,
                        fontFeatureSettings = "tnum",
                    ),
                )
                Text(
                    text = "-${formatSpotifyTime((safeDur - (shownFrac * safeDur).toLong()).coerceAtLeast(0L))}",
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.W500,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }

            Spacer(Modifier.height(10.dp))

            // 5-button Spotify transport row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.size(44.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (shuffleEnabled) SpotifyTokens.Green else Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                        if (shuffleEnabled) {
                            Spacer(Modifier.height(2.dp))
                            Box(Modifier.size(4.dp).clip(CircleShape).background(SpotifyTokens.Green))
                        }
                    }
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .pressScale()
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.Black, strokeWidth = 2.5.dp, modifier = Modifier.size(26.dp))
                    } else {
                        AnimatedPlayIcon(isPlaying) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = Color.Black,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp),
                    )
                }
                val repeatActive = repeatMode != Player.REPEAT_MODE_OFF
                IconButton(onClick = onCycleRepeat, modifier = Modifier.size(44.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (repeatActive) SpotifyTokens.Green else Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                        if (repeatActive) {
                            Spacer(Modifier.height(2.dp))
                            Box(Modifier.size(4.dp).clip(CircleShape).background(SpotifyTokens.Green))
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Bottom utility row: Devices/Cast · Share · Queue
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onOpenMenu, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Cast,
                        contentDescription = "Devices",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { showAod = true }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DarkMode,
                        contentDescription = "AOD mode",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = shareTrack, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = { showQueueSheet = true }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Queue",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // --- Scrollable Spotify Card 1: Live Synced Lyrics Preview ---
            if (!lyrics.isNullOrEmpty()) {
                val activeIdx = remember(lyrics, posMs) {
                    lyrics.indexOfLast { it.timeMs <= posMs + 250L }.coerceAtLeast(0)
                }
                val startIdx = (activeIdx - 1).coerceAtLeast(0)
                val preview = lyrics.subList(startIdx, (startIdx + 5).coerceAtMost(lyrics.size))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SpotifyTokens.LyricsCardShape)
                        .background(lyricsCardColor)
                        .pressScale()
                        .clickable { showFullLyrics = true }
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Lyrics",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.W700,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Expand lyrics",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    preview.forEachIndexed { i, line ->
                        val isCurrent = (startIdx + i) == activeIdx
                        Text(
                            text = line.text.ifBlank { "♪" },
                            color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.62f),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.W700,
                            lineHeight = 26.sp,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // --- Scrollable Spotify Card 2: About the artist ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SpotifyTokens.LyricsCardShape)
                    .background(SpotifyTokens.Sheet)
                    .pressScale()
                    .clickable { onOpenArtist(song.artistId, song.artist) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                ) {
                    SpotifyArtwork(
                        url = song.thumbnailUrl,
                        cornerRadius = 0.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.45f),
                                    0.5f to Color.Transparent,
                                    1f to SpotifyTokens.Sheet,
                                ),
                            ),
                    )
                    Text(
                        text = "About the artist",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.W700,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(
                        text = song.artist,
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.W700,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tap to explore top songs, albums, and related releases.",
                        color = SpotifyTokens.TextSecondary,
                        fontSize = 13.5.sp,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // --- Scrollable Spotify Card 3: Credits ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SpotifyTokens.LyricsCardShape)
                    .background(SpotifyTokens.Sheet)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Credits",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.W700,
                )
                CreditRow(label = song.artist, role = "Main Artist") {
                    onOpenArtist(song.artistId, song.artist)
                }
                if (!song.albumName.isNullOrBlank()) {
                    CreditRow(label = song.albumName!!, role = "Album") {
                        song.albumId?.let(onOpenAlbum)
                    }
                }
                CreditRow(label = "YouTube Music", role = "Audio Source") {}
            }

            Spacer(Modifier.height(32.dp))
        }

        // Fullscreen Spotify Lyrics Modal
        AnimatedVisibility(
            visible = showFullLyrics && !lyrics.isNullOrEmpty(),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            if (!lyrics.isNullOrEmpty()) {
                FullscreenSpotifyLyrics(
                    song = song,
                    lyrics = lyrics,
                    posMs = posMs,
                    durationMs = safeDur,
                    isPlaying = isPlaying,
                    bgColor = lyricsCardColor,
                    onSeekFraction = onSeekFraction,
                    onPlayPause = onPlayPause,
                    onClose = { showFullLyrics = false },
                )
            }
        }
    }

    if (showAod) {
        AodScreen(
            song = song,
            isPlaying = isPlaying,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onPrevious = onPrevious,
            onDismiss = { showAod = false },
        )
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SpotifyTokens.Elevated,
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
            Column(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Queue",
                        color = Color.White,
                        fontSize = 18.sp,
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
                            .clickable {
                                onClearQueue()
                                showQueueSheet = false
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                HorizontalDivider(color = SpotifyTokens.Divider)
                LazyColumn(Modifier.fillMaxWidth().height(420.dp)) {
                    itemsIndexed(queue, key = { idx, s -> "$idx-${s.videoId}" }) { idx, item ->
                        val active = idx == queueIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale()
                                .clickable {
                                    onJumpToQueueIndex(idx)
                                    showQueueSheet = false
                                }
                                .padding(horizontal = 18.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpotifyArtwork(item.thumbnailUrl, Modifier.size(46.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    color = if (active) SpotifyTokens.Green else Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.W600,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.artist,
                                    color = SpotifyTokens.TextSecondary,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (active) {
                                SpotifyPlayingBars(isPlaying = isPlaying)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditRow(
    label: String,
    role: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.W600, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(role, color = SpotifyTokens.TextSecondary, fontSize = 12.5.sp)
        }
    }
}

@Composable
private fun FullscreenSpotifyLyrics(
    song: Song,
    lyrics: List<LyricLine>,
    posMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    bgColor: Color,
    onSeekFraction: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val activeIdx = remember(lyrics, posMs) {
        lyrics.indexOfLast { it.timeMs <= posMs + 250L }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text(song.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.W700, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onClose) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, "Close lyrics", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            itemsIndexed(lyrics) { idx, line ->
                val isCurrent = idx == activeIdx
                Text(
                    text = line.text.ifBlank { "♪" },
                    color = if (isCurrent) Color.White else Color.Black.copy(alpha = 0.65f),
                    fontSize = if (isCurrent) 25.sp else 22.sp,
                    fontWeight = FontWeight.W800,
                    lineHeight = 31.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (durationMs > 0L) {
                                onSeekFraction((line.timeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f))
                            }
                        },
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .pressScale()
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedPlayIcon(isPlaying) { playing ->
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }
    }
}
