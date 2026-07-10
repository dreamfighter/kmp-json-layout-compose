package id.dreamfighter.kmp.json.layout.compose

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import chaintech.videoplayer.model.PlayerConfig
import chaintech.videoplayer.ui.video.VideoPlayerView

@OptIn(ExperimentalFoundationApi::class)
@Composable
actual fun VideoPlayer(
    modifier: Modifier,
    uris: List<String>,
    headers: List<Map<String, String>>,
    listener: (Int, String?) -> Unit
) {
    val mediaUri = uris.firstOrNull() ?: return
    println(mediaUri)
    val playerConfig = remember {
        PlayerConfig(
            isPauseResumeEnabled = true,
            isSeekBarVisible = false,
            isDurationVisible = false,
            isMuteControlEnabled = false,
            isSpeedControlEnabled = false,
            isFullScreenEnabled = false,
            isScreenLockEnabled = false,
            loop = true,
            showDesktopControls = false
        )
    }

    LaunchedEffect(Unit) {
        // Muting is handled via PlayerConfig.isMute
    }

    VideoPlayerView(
        modifier = modifier,
        url = mediaUri,
        playerConfig = playerConfig
    )
}
