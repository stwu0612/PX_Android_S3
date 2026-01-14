package com.ezcaring.px.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

/**
 * HLS 播放器配置
 */
data class HLSPlayerConfig(
    val hlsUrl: String,
    val autoPlay: Boolean = false,
    val showControls: Boolean = true
)

/**
 * HLS 視頻播放器組件
 * 使用 ExoPlayer 播放 HLS 串流
 */
@OptIn(UnstableApi::class)
@Composable
fun HLSPlayerView(
    config: HLSPlayerConfig,
    modifier: Modifier = Modifier,
    onPlaybackComplete: (() -> Unit)? = null,
    onError: ((Exception) -> Unit)? = null
) {
    val context = LocalContext.current
    
    // 播放狀態
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var hasError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    // ExoPlayer 實例
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            // 設置播放器監聽器
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_BUFFERING -> isBuffering = true
                        Player.STATE_READY -> isBuffering = false
                        Player.STATE_ENDED -> {
                            isPlaying = false
                            onPlaybackComplete?.invoke()
                        }
                        Player.STATE_IDLE -> {}
                    }
                }
                
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }
                
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    hasError = true
                    errorMessage = error.message
                    onError?.invoke(Exception(error.message))
                }
            })
        }
    }
    
    // 設置媒體源
    LaunchedEffect(config.hlsUrl) {
        if (config.hlsUrl.isNotEmpty()) {
            try {
                hasError = false
                errorMessage = null
                
                val dataSourceFactory = DefaultHttpDataSource.Factory()
                    .setConnectTimeoutMs(15000)
                    .setReadTimeoutMs(15000)
                    .setAllowCrossProtocolRedirects(true)
                
                val hlsMediaSource = HlsMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(config.hlsUrl))
                
                exoPlayer.setMediaSource(hlsMediaSource)
                exoPlayer.prepare()
                
                if (config.autoPlay) {
                    exoPlayer.play()
                }
            } catch (e: Exception) {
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
                    useController = false // 使用自定義控制器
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
        
        // 中央播放按鈕（暫停時顯示）
        if (!isPlaying && !isBuffering && !hasError && duration > 0) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { exoPlayer.play() },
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
    }
}

@Composable
internal fun VideoControls(
    isPlaying: Boolean,
    currentPosition: Long,
    duration: Long,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showControls by remember { mutableStateOf(true) }
    
    // 自動隱藏控制器
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            delay(3000)
            showControls = false
        }
    }
    
    if (showControls || !isPlaying) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // 進度條
            Slider(
                value = if (duration > 0) currentPosition.toFloat() / duration else 0f,
                onValueChange = { value ->
                    onSeek((value * duration).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color(0xFF00BFA5),
                    inactiveTrackColor = Color.Gray
                ),
                modifier = Modifier.fillMaxWidth()
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 播放/暫停按鈕
                IconButton(onClick = onPlayPause) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "暫停" else "播放",
                        tint = Color.White
                    )
                }
                
                // 時間顯示
                Text(
                    text = "${formatTime(currentPosition)} / ${formatTime(duration)}",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
        }
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}

/**
 * LIVE HLS 播放器（即時預覽用）
 * 自動從 AWS KVS 獲取 LIVE HLS URL 並播放
 */
@Composable
fun LiveHLSPlayer(
    streamName: String,
    modifier: Modifier = Modifier
) {
    var isLoading by remember { mutableStateOf(true) }
    var hlsUrl by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCount by remember { mutableStateOf(0) }
    val maxRetries = 10  // HLS 需要等待 Jetson 開始推流
    
    // 獲取 LIVE HLS URL
    LaunchedEffect(streamName, retryCount) {
        if (streamName.isNotEmpty()) {
            isLoading = true
            errorMessage = null
            
            try {
                android.util.Log.d("LiveHLSPlayer", "獲取 LIVE HLS URL for: $streamName (retry: $retryCount)")
                val url = com.ezcaring.px.aws.KVSHLSService.getLiveHLSStreamingSessionURL(
                    streamName = streamName
                )
                
                if (url != null) {
                    android.util.Log.d("LiveHLSPlayer", "成功: $url")
                    hlsUrl = url
                    isLoading = false
                } else {
                    // HLS 需要等待 Jetson 開始推流，自動重試
                    if (retryCount < maxRetries) {
                        android.util.Log.d("LiveHLSPlayer", "等待串流就緒... (${retryCount + 1}/$maxRetries)")
                        delay(2000)  // 等待 2 秒後重試
                        retryCount++
                    } else {
                        errorMessage = "串流尚未就緒，請稍後"
                        isLoading = false
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("LiveHLSPlayer", "失敗: ${e.message}", e)
                if (retryCount < maxRetries) {
                    delay(2000)
                    retryCount++
                } else {
                    errorMessage = e.message
                    isLoading = false
                }
            }
        } else {
            isLoading = false
            errorMessage = "無串流名稱"
        }
    }
    
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoading -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (retryCount > 0) "等待串流就緒... (${retryCount}/$maxRetries)" else "連接中...",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "HLS 串流約有 3-5 秒延遲",
                        color = Color.Gray,
                        fontSize = 10.sp
                    )
                }
            }
            errorMessage != null -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        tint = Color.Red,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage ?: "連線失敗",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { retryCount = 0 }
                    ) {
                        Text("重試", color = Color.White)
                    }
                }
            }
            hlsUrl != null -> {
                HLSPlayerView(
                    config = HLSPlayerConfig(
                        hlsUrl = hlsUrl!!,
                        autoPlay = true,  // 自動播放
                        showControls = false  // 不顯示控制器
                    ),
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "等待連線...",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

/**
 * KVS HLS 播放器
 * 自動從 AWS KVS 獲取 HLS URL 並播放
 * 
 * @param streamName KVS Stream 名稱
 * @param startTime 錄影開始時間（ISO 8601 格式），用於指定播放範圍
 * @param endTime 錄影結束時間（ISO 8601 格式），用於指定播放範圍
 * @param autoPlay 是否自動播放
 */
@Composable
fun KVSHLSPlayer(
    streamName: String,
    startTime: String? = null,    // 【v11 新增】錄影開始時間
    endTime: String? = null,      // 【v11 新增】錄影結束時間
    autoPlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    var isLoading by remember { mutableStateOf(true) }
    var hlsUrl by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    // 獲取 HLS URL
    LaunchedEffect(streamName, startTime, endTime) {
        if (streamName.isNotEmpty()) {
            isLoading = true
            errorMessage = null
            
            try {
                android.util.Log.d("KVSHLSPlayer", "獲取 HLS URL for: $streamName")
                android.util.Log.d("KVSHLSPlayer", "時間範圍: $startTime ~ $endTime")
                
                // 【v11 修復】傳入正確的時間範圍
                val url = com.ezcaring.px.aws.KVSHLSService.getHLSStreamingSessionURL(
                    streamName = streamName,
                    startTime = startTime,
                    endTime = endTime
                )
                
                if (url != null) {
                    android.util.Log.d("KVSHLSPlayer", "成功: $url")
                    hlsUrl = url
                } else {
                    errorMessage = "無法獲取影片"
                }
            } catch (e: Exception) {
                android.util.Log.e("KVSHLSPlayer", "失敗: ${e.message}", e)
                errorMessage = e.message
            } finally {
                isLoading = false
            }
        } else {
            isLoading = false
            errorMessage = "無影片"
        }
    }
    
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoading -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "載入中...",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }
            }
            errorMessage != null -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        tint = Color.Red,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage ?: "載入失敗",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }
            hlsUrl != null -> {
                HLSPlayerView(
                    config = HLSPlayerConfig(
                        hlsUrl = hlsUrl!!,
                        autoPlay = autoPlay,
                        showControls = true
                    ),
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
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

/**
 * 簡化版播放器（用於列表預覽）
 */
@Composable
fun HLSPlayerPreview(
    thumbnailUrl: String?,
    duration: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black)
            .aspectRatio(16f / 9f)
    ) {
        // 縮圖或佔位符
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.VideoLibrary,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(48.dp)
            )
        }
        
        // 播放按鈕
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .align(Alignment.Center)
                .size(56.dp)
                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "播放",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
        
        // 時長標籤
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = duration,
                color = Color.White,
                fontSize = 12.sp
            )
        }
    }
}
