package com.music.bitchord.ui.spotify

import android.view.WindowManager
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.music.bitchord.data.model.Song
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/** Small positions the content steps through each minute, against burn-in. */
private val BurnInShifts = listOf(0 to 0, 12 to -18, -10 to 14, 14 to 22, -14 to -12, 8 to 6)

/**
 * The app's own always-on screen: black, dim, screen kept awake.
 * Double tap or Back closes it.
 */
@Composable
internal fun AodScreen(
    song: Song,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                )
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                window.attributes = window.attributes.apply { screenBrightness = 0.05f }
                WindowCompat.getInsetsController(window, view).apply {
                    systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }
            onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        }

        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
        var step by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) {
            var lastMinute = now / 60_000
            while (true) {
                delay(1_000)
                now = System.currentTimeMillis()
                if (now / 60_000 != lastMinute) {
                    lastMinute = now / 60_000
                    step = (step + 1) % BurnInShifts.size
                }
            }
        }
        val dx by animateIntAsState(BurnInShifts[step].first, tween(1500), label = "aodX")
        val dy by animateIntAsState(BurnInShifts[step].second, tween(1500), label = "aodY")

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) { detectTapGestures(onDoubleTap = { onDismiss() }) },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.offset(dx.dp, dy.dp).padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    SimpleDateFormat("h:mm", Locale.getDefault()).format(Date(now)),
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 64.sp,
                    fontWeight = FontWeight.W500,
                )
                Text(
                    SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(now)),
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(48.dp))
                SpotifyArtwork(
                    url = song.thumbnailUrl,
                    cornerRadius = 16.dp,
                    modifier = Modifier.size(180.dp).alpha(0.55f),
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    song.title,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.W600,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Text(
                    song.artist,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    val tint = Color.White.copy(alpha = 0.6f)
                    IconButton(onClick = onPrevious) {
                        Icon(Icons.Rounded.SkipPrevious, "Previous", tint = tint)
                    }
                    IconButton(onClick = onPlayPause) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            if (isPlaying) "Pause" else "Play",
                            tint = tint,
                        )
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Rounded.SkipNext, "Next", tint = tint)
                    }
                }
                Spacer(Modifier.height(32.dp))
                Text("Double tap to exit", color = Color.White.copy(alpha = 0.25f), fontSize = 11.sp)
            }
        }
    }
}
