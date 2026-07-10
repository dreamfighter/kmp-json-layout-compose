package id.dreamfighter.kmp.json.layout.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import chaintech.videoplayer.model.PlayerConfig
import chaintech.videoplayer.ui.video.VideoPlayerView

// Using VideoPlayerView for audio playback with controls hidden.
// compose-multiplatform-media-player 1.0.25 API.
@Composable
actual fun AudioPlayer(
    modifier: Modifier,
    url: String,
    headers: Map<String, String>,
    autoPlay: Boolean,
    isLooping: Boolean
) {
    println(url)
    val playerConfig = remember {
        PlayerConfig(
            isPauseResumeEnabled = true,
            isSeekBarVisible = false,
            isDurationVisible = false,
            isMuteControlEnabled = false,
            isSpeedControlEnabled = false,
            isFullScreenEnabled = false,
            isScreenLockEnabled = false,
            loop = isLooping,
            showDesktopControls = false
        )
    }

    VideoPlayerView(
        modifier = modifier,
        url = url,
        playerConfig = playerConfig
    )
}
