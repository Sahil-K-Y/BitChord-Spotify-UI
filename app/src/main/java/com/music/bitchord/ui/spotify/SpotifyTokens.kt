package com.music.bitchord.ui.spotify

import androidx.compose.animation.animateColorAsState
import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.music.bitchord.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

/**
 * Design tokens matched directly to Spotify's Encore mobile design system:
 * near-black neutral surfaces, album-art-driven accents, pill chips/buttons,
 * 4dp artwork corners, and functional Spotify Green (#1ED760).
 */
internal object SpotifyTokens {
    val Bg = Color(0xFF121212)
    val Elevated = Color(0xFF181818)
    val Sheet = Color(0xFF1F1F1F)
    val Card = Color(0xFF282828)
    val CardActive = Color(0xFF333333)
    val Green = Color(0xFF1ED760)
    val GreenDeep = Color(0xFF1DB954)
    val TextPrimary = Color.White
    val TextSecondary = Color(0xFFB3B3B3)
    val Divider = Color.White.opacity(0.08f)
    val Error = Color(0xFFF3727F)
    val Gutter = 16.dp

    val ArtShape = RoundedCornerShape(4.dp)
    val CardShape = RoundedCornerShape(6.dp)
    val LyricsCardShape = RoundedCornerShape(12.dp)
    val SheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    val PillShape = RoundedCornerShape(999.dp)

    val LikedGradient = Brush.linearGradient(
        listOf(Color(0xFF450AF5), Color(0xFF8E8EE5), Color(0xFFC4EFD9)),
    )
    val DownloadsGradient = Brush.linearGradient(
        listOf(Color(0xFF045143), Color(0xFF009D74)),
    )
    val LocalGradient = Brush.linearGradient(
        listOf(Color(0xFF943615), Color(0xFFF89B3E)),
    )
    val CacheGradient = Brush.linearGradient(
        listOf(Color(0xFF2E3757), Color(0xFF7464AC)),
    )
    val RadioGradient = Brush.linearGradient(
        listOf(Color(0xFF124D27), Color(0xFF1ED760)),
    )
}

internal fun Color.opacity(alpha: Float): Color = this.copy(alpha = alpha)

private val artworkColorCache = ConcurrentHashMap<String, Color>()

@Composable
internal fun rememberDominantColor(
    imageUrl: String?,
    fallback: Color = Color(0xFF2E3757),
): Color {
    val context = LocalContext.current
    var color by remember(imageUrl, fallback) {
        mutableStateOf(imageUrl?.let { artworkColorCache[it] } ?: fallback)
    }
    LaunchedEffect(imageUrl) {
        if (imageUrl.isNullOrBlank()) {
            color = fallback
            return@LaunchedEffect
        }
        artworkColorCache[imageUrl]?.let {
            color = it
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val loader = SingletonImageLoader.get(context)
                val req = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(48)
                    .allowHardware(false)
                    .build()
                val res = loader.execute(req) as? SuccessResult ?: return@runCatching null
                val bitmap = res.image.toBitmap()
                sampleMutedColor(bitmap)
            }.getOrNull()
        }
        if (extracted != null) {
            artworkColorCache[imageUrl] = extracted
            color = extracted
        }
    }
    val animated by animateColorAsState(color, tween(600), label = "artColor")
    return animated
}

private fun sampleMutedColor(bitmap: Bitmap): Color {
    val scaled = Bitmap.createScaledBitmap(bitmap, 8, 8, true)
    var rSum = 0.0
    var gSum = 0.0
    var bSum = 0.0
    var wSum = 0.0
    for (x in 0 until 8) {
        for (y in 0 until 8) {
            val px = scaled.getPixel(x, y)
            val r = ((px shr 16) and 0xFF) / 255.0
            val g = ((px shr 8) and 0xFF) / 255.0
            val b = (px and 0xFF) / 255.0
            val hi = max(r, max(g, b))
            val lo = min(r, min(g, b))
            val w = 0.35 + (hi - lo) * 1.8
            rSum += r * w
            gSum += g * w
            bSum += b * w
            wSum += w
        }
    }
    if (wSum <= 0.0) return Color(0xFF2E3757)
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        ((rSum / wSum) * 255).toInt().coerceIn(0, 255),
        ((gSum / wSum) * 255).toInt().coerceIn(0, 255),
        ((bSum / wSum) * 255).toInt().coerceIn(0, 255),
        hsv,
    )
    hsv[1] = hsv[1].coerceIn(0.28f, 0.72f)
    hsv[2] = hsv[2].coerceIn(0.28f, 0.56f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

@Composable
internal fun SpotifyAvatar(
    avatarUrl: String?,
    accountName: String?,
    size: Dp = 32.dp,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(SpotifyTokens.GreenDeep)
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .pressScale()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = accountName ?: "Profile",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (!accountName.isNullOrBlank()) {
            Text(
                text = accountName.trim().first().uppercase(),
                color = Color.Black,
                fontSize = (size.value * 0.44f).sp,
                fontWeight = FontWeight.W800,
            )
        } else {
            Image(
                painter = painterResource(R.drawable.ic_launcher_photo),
                contentDescription = "Profile",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
internal fun SpotifyArtwork(
    url: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 4.dp,
    circular: Boolean = false,
) {
    val shape = if (circular) CircleShape else RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(SpotifyTokens.Card),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = SpotifyTokens.TextSecondary.copy(alpha = 0.55f),
            modifier = Modifier.size(24.dp),
        )
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = highResArt(url),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

internal fun highResArt(url: String?): String? {
    if (url.isNullOrBlank()) return url
    if (url.contains("googleusercontent.com")) {
        return url.replace(Regex("=w\\d+-h\\d+[^&]*"), "=w600-h600-l90-rj")
    }
    return url
}

@Composable
internal fun SpotifyPlayingBars(
    isPlaying: Boolean,
    color: Color = SpotifyTokens.Green,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val p1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val p2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val p3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(370, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )
    val h1 = if (isPlaying) p1 else 0.35f
    val h2 = if (isPlaying) p2 else 0.65f
    val h3 = if (isPlaying) p3 else 0.45f
    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(h1, h2, h3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((14f * frac).dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(color),
            )
        }
    }
}

internal fun formatSpotifyTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L)) / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
