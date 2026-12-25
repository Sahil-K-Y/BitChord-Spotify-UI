package com.music.bitchord.ui.spotify

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Real Spotify Android slide-in left profile sidebar opened when tapping the user avatar
 * on Home, Search, or Your Library.
 */
@Composable
fun SpotifyProfileDrawer(
    visible: Boolean,
    accountName: String?,
    accountEmail: String?,
    avatarUrl: String?,
    signedIn: Boolean,
    onDismiss: () -> Unit,
    onOpenAccountOrSignIn: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenReplay: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally { -it },
            exit = slideOutHorizontally { -it },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.84f)
                    .background(SpotifyTokens.Sheet)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 18.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale()
                        .clickable { onDismiss(); onOpenAccountOrSignIn() }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SpotifyAvatar(
                        avatarUrl = avatarUrl,
                        accountName = accountName,
                        size = 46.dp,
                        onClick = { onDismiss(); onOpenAccountOrSignIn() },
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = accountName?.takeIf { it.isNotBlank() } ?: "Spotify",
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.W700,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (signedIn) (accountEmail?.takeIf { it.isNotBlank() } ?: "Connected to YouTube Music")
                            else "Sign in for your playlists",
                            color = SpotifyTokens.TextSecondary,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = SpotifyTokens.Divider)
                Spacer(Modifier.height(10.dp))

                DrawerRow(
                    icon = Icons.Outlined.History,
                    title = "Recents",
                    onClick = { onDismiss(); onOpenHistory() },
                )
                DrawerRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Your Sound Capsule",
                    onClick = { onDismiss(); onOpenReplay() },
                )
                DrawerRow(
                    icon = Icons.Outlined.DownloadForOffline,
                    title = "Downloads",
                    onClick = { onDismiss(); onOpenDownloads() },
                )
                if (!signedIn) {
                    DrawerRow(
                        icon = Icons.Outlined.Login,
                        title = "Sign in to YouTube Music",
                        onClick = { onDismiss(); onOpenAccountOrSignIn() },
                    )
                }
                DrawerRow(
                    icon = Icons.Outlined.Settings,
                    title = "Settings and privacy",
                    onClick = { onDismiss(); onOpenSettings() },
                )
            }
        }
    }
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(23.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.W500,
        )
    }
}
