package com.ezcaring.px.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

/**
 * S3 影片播放器配置
 */
data class S3VideoPlayerConfig(
    val videoUrl: String,
    val autoPlay: Boolean = false,
    val showControls: Boolean = true
)

/**
 * S3 MP4 影片播放器組件
 * 使用 ExoPlayer 播放 S3 上的 MP4 影片
 */
@OptIn(UnstableApi::class)
@Composable
fun S3VideoPlayerView(
    config: S3VideoPlayerConfig,
    modifier: Modifier = Modifier,
    onPlaybackComplete: (() -> Unit)? = null,
    onError: ((Exception) -> Unit)? = null
) {
    val context = LocalContext.current
    
    // 播放狀態 - 使用 State 讓 Compose 能正確追蹤
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var hasError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isReady by remember { mutableStateOf(false) }
    var playbackState by remember { mutableIntStateOf(Player.STATE_IDLE) }
    
    // ExoPlayer 實例
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            // 【v16 修正】設置正常播放速度，避免快動作
            setPlaybackSpeed(1.0f)
            // 【v18 修正】預設不自動播放
            playWhenReady = false
        }
    }
    
    // 【v17 修正】使用 DisposableEffect 來註冊 listener，確保狀態更新能觸發重組
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                android.util.Log.d("S3VideoPlayer", "onPlaybackStateChanged: $state")
                playbackState = state
                when (state) {
                    Player.STATE_BUFFERING -> {
                        isBuffering = true
                    }
                    Player.STATE_READY -> {
                        isBuffering = false
                        isReady = true
                        android.util.Log.d("S3VideoPlayer", "STATE_READY: isReady=$isReady, isPlaying=$isPlaying")
                    }
                    Player.STATE_ENDED -> {
                        isPlaying = false
                        isReady = true  // 播放結束後仍然是 ready 狀態，可以重播
                        onPlaybackComplete?.invoke()
                    }
                    Player.STATE_IDLE -> {
                        isReady = false
                    }
                }
            }
            
            override fun onIsPlayingChanged(playing: Boolean) {
                android.util.Log.d("S3VideoPlayer", "onIsPlayingChanged: $playing")
                isPlaying = playing
            }
            
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                hasError = true
                errorMessage = error.message
                android.util.Log.e("S3VideoPlayer", "播放錯誤: ${error.message}", error)
                onError?.invoke(Exception(error.message))
            }
        }
        
        exoPlayer.addListener(listener)
        
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }
    
    // 設置媒體源 - 使用 ProgressiveMediaSource (適用於 MP4)
    LaunchedEffect(config.videoUrl) {
        // 【v11 修正】驗證 URL 是否有效（必須以 http 開頭）
        val isValidUrl = config.videoUrl.isNotEmpty() && config.videoUrl.startsWith("http")
        val isUploading = config.videoUrl == "uploading"
        
        if (isUploading) {
            android.util.Log.d("S3VideoPlayer", "影片上傳中，無法播放: ${config.videoUrl}")
            hasError = true
            errorMessage = "影片上傳中，請稍後再試"
            return@LaunchedEffect
        }
        
        if (!isValidUrl) {
            android.util.Log.e("S3VideoPlayer", "無效的影片 URL: ${config.videoUrl}")
            hasError = true
            errorMessage = "無效的影片地址"
            return@LaunchedEffect
        }
        
        if (config.videoUrl.isNotEmpty()) {
            try {
                android.util.Log.d("S3VideoPlayer", "準備播放: ${config.videoUrl}")
                hasError = false
                errorMessage = null
                isReady = false
                
                val dataSourceFactory = DefaultHttpDataSource.Factory()
                    .setConnectTimeoutMs(15000)
                    .setReadTimeoutMs(30000)
                    .setAllowCrossProtocolRedirects(true)
                
                // 使用 ProgressiveMediaSource 播放 MP4
                val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(config.videoUrl))
                
                exoPlayer.setMediaSource(mediaSource)
                
                // 【v18 修正】明確設定不自動播放
                exoPlayer.playWhenReady = false
                
                exoPlayer.prepare()
                
                // 【v16 修正】確保播放速度為正常速度
                exoPlayer.setPlaybackSpeed(1.0f)
                
                // 【v16 修正】autoPlay 現在改為不自動播放，讓使用者手動點擊
                // 這樣播放按鈕會顯示出來
                // 【Debug】等待播放器準備好後輸出影片資訊
                while (exoPlayer.playbackState != Player.STATE_READY) {
                    delay(100)
                    if (exoPlayer.playbackState == Player.STATE_IDLE && exoPlayer.playerError != null) {
                        break
                    }
                }
                
                // 輸出影片 metadata
                val format = exoPlayer.videoFormat
                android.util.Log.d("S3VideoPlayer", "========== 影片資訊 ==========")
                android.util.Log.d("S3VideoPlayer", "播放速度: ${exoPlayer.playbackParameters.speed}")
                android.util.Log.d("S3VideoPlayer", "影片時長: ${exoPlayer.duration} ms")
                android.util.Log.d("S3VideoPlayer", "影片格式: ${format?.sampleMimeType}")
                android.util.Log.d("S3VideoPlayer", "解析度: ${format?.width} x ${format?.height}")
                android.util.Log.d("S3VideoPlayer", "幀率: ${format?.frameRate}")
                android.util.Log.d("S3VideoPlayer", "================================")
                android.util.Log.d("S3VideoPlayer", "isReady=$isReady, isPlaying=$isPlaying, isBuffering=$isBuffering, hasError=$hasError")
                
                if (config.autoPlay) {
                    exoPlayer.play()
                }
            } catch (e: Exception) {
                android.util.Log.e("S3VideoPlayer", "設置媒體源失敗: ${e.message}", e)
                hasError = true
                errorMessage = e.message
                onError?.invoke(e)
            }
        }
    }
    
    // 更新播放進度
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            currentPosition = exoPlayer.currentPosition
            duration = exoPlayer.duration.coerceAtLeast(0)
            delay(500)
        }
    }
    
    // 釋放播放器
    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }
    
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
    ) {
        // 視頻畫面
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        
        // 錯誤顯示
        if (hasError) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        tint = Color.Red,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "播放失敗",
                        color = Color.White,
                        fontSize = 16.sp
                    )
                    errorMessage?.let {
                        Text(
                            text = it,
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    TextButton(
                        onClick = {
                            hasError = false
                            exoPlayer.prepare()
                        }
                    ) {
                        Text("重試", color = Color.White)
                    }
                }
            }
        }
        
        // 緩衝指示器
        if (isBuffering && !hasError) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
        
        // 自定義控制器
        if (config.showControls && !hasError) {
            VideoControls(
                isPlaying = isPlaying,
                currentPosition = currentPosition,
                duration = duration,
                onPlayPause = {
                    if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
                onSeek = { position ->
                    exoPlayer.seekTo(position)
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        
        // 中央播放按鈕（暫停時或準備好時顯示）
        // 【v17 修正】改善顯示條件
        val showPlayButton = !isPlaying && !isBuffering && !hasError && isReady
        android.util.Log.d("S3VideoPlayer", "PlayButton: show=$showPlayButton (isPlaying=$isPlaying, isBuffering=$isBuffering, hasError=$hasError, isReady=$isReady)")
        
        if (showPlayButton) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { 
                        android.util.Log.d("S3VideoPlayer", "點擊播放")
                        exoPlayer.play() 
                    },
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { 
                        android.util.Log.d("S3VideoPlayer", "按鈕點擊播放")
                        exoPlayer.play() 
                    },
                    modifier = Modifier
                        .size(72.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "播放",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
        }
        
        // 【v17 新增】播放中時，點擊暫停
        if (isPlaying) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { 
                        android.util.Log.d("S3VideoPlayer", "點擊暫停")
                        exoPlayer.pause() 
                    }
            )
        }
    }
}

/**
 * S3 影片播放器 - 簡化版
 * 直接傳入 S3 URL 播放
 */
@Composable
fun S3VideoPlayer(
    videoUrl: String?,
    autoPlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        // 【v11 修正】檢查 URL 是否有效
        val isValidUrl = !videoUrl.isNullOrEmpty() && videoUrl.startsWith("http")
        val isUploading = videoUrl == "uploading"
        
        when {
            isUploading -> {
                // 影片上傳中
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = Color(0xFF2196F3),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "影片上傳中",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "請稍後再試",
                        color = Color.Gray,
                        fontSize = 10.sp
                    )
                }
            }
            !isValidUrl -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "無影片",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }
            else -> {
                S3VideoPlayerView(
                    config = S3VideoPlayerConfig(
                        videoUrl = videoUrl,
                        autoPlay = autoPlay,
                        showControls = true
                    ),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * 通用影片播放器
 * 自動判斷是 S3 URL 還是 HLS URL 並使用對應播放器
 */
@Composable
fun VideoPlayer(
    s3VideoUrl: String? = null,
    hlsStreamName: String? = null,
    startTime: String? = null,
    endTime: String? = null,
    autoPlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    // 優先使用 S3 URL
    when {
        !s3VideoUrl.isNullOrEmpty() -> {
            S3VideoPlayer(
                videoUrl = s3VideoUrl,
                autoPlay = autoPlay,
                modifier = modifier
            )
        }
        !hlsStreamName.isNullOrEmpty() -> {
            // 向後兼容：使用 HLS 播放
            KVSHLSPlayer(
                streamName = hlsStreamName,
                startTime = startTime,
                endTime = endTime,
                autoPlay = autoPlay,
                modifier = modifier
            )
        }
        else -> {
            Box(
                modifier = modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "無影片",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
