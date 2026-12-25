package com.music.bitchord.ui.spotify

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.BuildConfig
import com.music.bitchord.ui.screens.SettingsCategory

/**
 * Flat authentic Spotify Android "Settings and privacy" screen — zero iOS grouped boxes.
 * Routes straight into each real settings category so no features are lost.
 */
@Composable
fun SpotifySettingsScreen(
    signedIn: Boolean,
    accountName: String?,
    accountEmail: String?,
    avatarUrl: String?,
    onBack: () -> Unit,
    onSignInOrOut: () -> Unit,
    onOpenSection: (SettingsCategory) -> Unit,
    onOpenEqualizer: () -> Unit,
    contentPadding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyTokens.Bg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpotifyTokens.Sheet)
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Settings",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.W700,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale()
                        .clickable(onClick = onSignInOrOut)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SpotifyAvatar(
                        avatarUrl = avatarUrl,
                        accountName = accountName,
                        size = 52.dp,
                        onClick = onSignInOrOut,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = accountName?.takeIf { it.isNotBlank() } ?: "Spotify",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.W700,
                        )
                        Text(
                            text = if (signedIn) (accountEmail ?: "Tap to manage or sign out")
                            else "Sign in to YouTube Music",
                            color = SpotifyTokens.TextSecondary,
                            fontSize = 13.sp,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = SpotifyTokens.TextSecondary,
                    )
                }
                HorizontalDivider(color = SpotifyTokens.Divider)
                Spacer(Modifier.height(6.dp))
            }

            item {
                SettingsRow(Icons.Outlined.AccountCircle, if (signedIn) "Account" else "Sign in", if (signedIn) "Manage YouTube Music session" else "Connect your account") {
                    onSignInOrOut()
                }
                SettingsRow(Icons.Outlined.PlayCircle, "Playback", "Gapless, crossfade, autoplay, speed") {
                    onOpenSection(SettingsCategory.PLAYBACK)
                }
                SettingsRow(Icons.Outlined.GraphicEq, "Audio quality", "Wi-Fi, mobile data, download quality") {
                    onOpenSection(SettingsCategory.DOWNLOADS)
                }
                SettingsRow(Icons.Outlined.Equalizer, "Equalizer", "Audio effects and tuning") {
                    onOpenEqualizer()
                }
                SettingsRow(Icons.Outlined.DownloadForOffline, "Downloads", "Offline tracks and quality") {
                    onOpenSection(SettingsCategory.DOWNLOADS)
                }
                SettingsRow(Icons.Outlined.FolderOpen, "Local files", "Play music stored on this phone") {
                    onOpenSection(SettingsCategory.LOCAL_MUSIC)
                }
                SettingsRow(Icons.Outlined.Storage, "Storage", "Cache size and offline files") {
                    onOpenSection(SettingsCategory.STORAGE)
                }
                SettingsRow(Icons.Outlined.Wifi, "Network & data saver", "Proxy and mobile data options") {
                    onOpenSection(SettingsCategory.NETWORK)
                }
                SettingsRow(Icons.Outlined.Language, "Languages", "App and music language") {
                    onOpenSection(SettingsCategory.LANGUAGE)
                }
                SettingsRow(Icons.Outlined.Palette, "Display & appearance", "Theme, layout, player controls") {
                    onOpenSection(SettingsCategory.APPEARANCE)
                }
                SettingsRow(Icons.Outlined.Tune, "Content preferences", "Video mode, filters, lyrics") {
                    onOpenSection(SettingsCategory.CONTENT_PREFERENCES)
                }
                SettingsRow(Icons.Outlined.DataUsage, "Performance", "Memory, blur, and smoothness") {
                    onOpenSection(SettingsCategory.PERFORMANCE)
                }
                SettingsRow(Icons.Outlined.Security, "Privacy & data", "History, backup, clear data") {
                    onOpenSection(SettingsCategory.YOUR_DATA)
                }
                SettingsRow(Icons.Outlined.Tune, "Other", "Notifications, misc options") {
                    onOpenSection(SettingsCategory.MISCELLANEOUS)
                }
            }

            item {
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        color = SpotifyTokens.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.W500,
                    )
                    Text(
                        text = "Standalone build · Music powered by YouTube Music",
                        color = SpotifyTokens.TextSecondary.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SpotifyTokens.TextSecondary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.W500,
            )
            Text(
                text = subtitle,
                color = SpotifyTokens.TextSecondary,
                fontSize = 12.5.sp,
            )
        }
    }
}
