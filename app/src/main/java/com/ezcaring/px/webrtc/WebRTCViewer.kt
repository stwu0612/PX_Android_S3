package com.ezcaring.px.webrtc

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.webkit.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ezcaring.px.aws.AWSConfig
import com.ezcaring.px.data.model.WebRTCViewerConfig
import org.json.JSONObject
import java.util.UUID

enum class WebRTCConnectionState {
    DISCONNECTED, CONNECTING, CONNECTED, FAILED
}

interface WebRTCViewerListener {
    fun onWebViewReady()
    fun onStatusChange(status: String, isConnected: Boolean)
    fun onVideoReady()
    fun onIceStateChange(state: String)
    fun onError(error: String)
    fun onLog(level: String, message: String)
}

/**
 * 從 AWSConfig 建立 WebRTC 配置
 */
fun createWebRTCConfigFromAWSConfig(): WebRTCViewerConfig? {
    if (!AWSConfig.isKVSConfigured()) {
        return null
    }
    
    return WebRTCViewerConfig(
        channelArn = AWSConfig.KVS_CHANNEL_ARN,
        channelName = AWSConfig.KVS_CHANNEL_NAME,
        region = AWSConfig.KVS_REGION,
        accessKeyId = AWSConfig.AWS_ACCESS_KEY_ID,
        secretAccessKey = AWSConfig.AWS_SECRET_ACCESS_KEY,
        sessionToken = AWSConfig.AWS_SESSION_TOKEN,
        clientId = "android-viewer-${UUID.randomUUID().toString().take(8)}"
    )
}

@SuppressLint("SetJavaScriptEnabled")
class WebRTCViewerWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : WebView(context, attrs, defStyleAttr) {

    companion object {
        private const val TAG = "WebRTCViewer"
        private const val ASSET_URL = "file:///android_asset/webrtc_viewer.html"
    }

    var listener: WebRTCViewerListener? = null
    private var isWebViewReady = false
    private var pendingConfig: WebRTCViewerConfig? = null
    private var currentState = WebRTCConnectionState.DISCONNECTED

    init {
        setupWebView()
        loadUrl(ASSET_URL)
    }

    private fun setupWebView() {
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = true
            allowContentAccess = true
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            userAgentString = "$userAgentString KVSWebRTCViewer/1.0"
            // 視頻相關設置
            loadWithOverviewMode = true
            useWideViewPort = true
            // 緩存設置
            cacheMode = WebSettings.LOAD_NO_CACHE
            databaseEnabled = true
        }
        
        // 使用硬體加速（視頻需要）
        setLayerType(LAYER_TYPE_HARDWARE, null)
        
        // 確保背景透明
        setBackgroundColor(android.graphics.Color.TRANSPARENT)

        addJavascriptInterface(AndroidBridge(), "Android")

        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                Log.d(TAG, "Page loaded: $url")
            }
            
            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                super.onReceivedError(view, request, error)
                Log.e(TAG, "WebView error: ${error?.description} (code: ${error?.errorCode}) for ${request?.url}")
            }
            
            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: android.net.http.SslError?) {
                Log.w(TAG, "SSL error: ${error?.primaryError}, proceeding anyway")
                handler?.proceed() // 開發階段允許 SSL 錯誤
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest?) {
                request?.grant(request.resources)
            }
            
            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                consoleMessage?.let {
                    val level = when (it.messageLevel()) {
                        ConsoleMessage.MessageLevel.ERROR -> "ERROR"
                        ConsoleMessage.MessageLevel.WARNING -> "WARN"
                        else -> "INFO"
                    }
                    Log.d(TAG, "[JS] ${it.message()} (line ${it.lineNumber()})")
                }
                return true
            }
        }
    }

    fun connect(config: WebRTCViewerConfig) {
        if (!isWebViewReady) {
            pendingConfig = config
            return
        }
        currentState = WebRTCConnectionState.CONNECTING
        val configJson = JSONObject().apply {
            put("channelArn", config.channelArn)
            put("channelName", config.channelName)
            put("region", config.region)
            put("accessKeyId", config.accessKeyId)
            put("secretAccessKey", config.secretAccessKey)
            put("sessionToken", config.sessionToken)
            put("clientId", config.clientId)
        }
        post { evaluateJavascript("connect($configJson)") {} }
    }

    fun disconnect() {
        currentState = WebRTCConnectionState.DISCONNECTED
        post { evaluateJavascript("disconnect()") {} }
    }

    fun getConnectionState(): WebRTCConnectionState = currentState

    fun cleanup() {
        disconnect()
        removeJavascriptInterface("Android")
        destroy()
    }

    private inner class AndroidBridge {
        @JavascriptInterface
        fun onWebViewReady() {
            isWebViewReady = true
            listener?.onWebViewReady()
            pendingConfig?.let { config ->
                pendingConfig = null
                post { connect(config) }
            }
        }

        @JavascriptInterface
        fun onStatusChange(status: String, isConnected: Boolean) {
            currentState = if (isConnected) WebRTCConnectionState.CONNECTED else WebRTCConnectionState.CONNECTING
            listener?.onStatusChange(status, isConnected)
        }

        @JavascriptInterface
        fun onVideoReady() {
            currentState = WebRTCConnectionState.CONNECTED
            listener?.onVideoReady()
        }

        @JavascriptInterface
        fun onIceStateChange(state: String) {
            when (state) {
                "connected", "completed" -> currentState = WebRTCConnectionState.CONNECTED
                "failed" -> currentState = WebRTCConnectionState.FAILED
                "disconnected", "closed" -> currentState = WebRTCConnectionState.DISCONNECTED
            }
            listener?.onIceStateChange(state)
        }

        @JavascriptInterface
        fun onError(error: String) {
            currentState = WebRTCConnectionState.FAILED
            listener?.onError(error)
        }

        @JavascriptInterface
        fun onLog(level: String, message: String) {
            when (level) {
                "ERROR" -> Log.e(TAG, message)
                "WARN" -> Log.w(TAG, message)
                "INFO" -> Log.i(TAG, message)
                else -> Log.d(TAG, message)
            }
            listener?.onLog(level, message)
        }
    }
}

// ============== Compose 元件 ==============

@Composable
fun WebRTCViewer(
    config: WebRTCViewerConfig?,
    modifier: Modifier = Modifier,
    onConnected: () -> Unit = {},
    onDisconnected: () -> Unit = {},
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var connectionState by remember { mutableStateOf(WebRTCConnectionState.DISCONNECTED) }
    var statusText by remember { mutableStateOf("等待連線...") }
    
    val webView = remember {
        WebRTCViewerWebView(context).apply {
            listener = object : WebRTCViewerListener {
                override fun onWebViewReady() {}
                override fun onStatusChange(status: String, isConnected: Boolean) {
                    statusText = status
                    connectionState = if (isConnected) WebRTCConnectionState.CONNECTED else WebRTCConnectionState.CONNECTING
                }
                override fun onVideoReady() {
                    connectionState = WebRTCConnectionState.CONNECTED
                    statusText = "視頻播放中"
                    onConnected()
                }
                override fun onIceStateChange(state: String) {
                    when (state) {
                        "failed" -> { connectionState = WebRTCConnectionState.FAILED; onError("連線失敗") }
                        "disconnected", "closed" -> { connectionState = WebRTCConnectionState.DISCONNECTED; onDisconnected() }
                    }
                }
                override fun onError(error: String) {
                    connectionState = WebRTCConnectionState.FAILED
                    statusText = "錯誤: $error"
                    onError(error)
                }
                override fun onLog(level: String, message: String) {}
            }
        }
    }
    
    LaunchedEffect(config) {
        if (config != null) {
            connectionState = WebRTCConnectionState.CONNECTING
            statusText = "連線中..."
            webView.connect(config)
        } else {
            webView.disconnect()
            connectionState = WebRTCConnectionState.DISCONNECTED
            statusText = "等待連線..."
        }
    }
    
    DisposableEffect(Unit) {
        onDispose { webView.cleanup() }
    }
    
    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                webView.apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            }, 
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                view.layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
                view.requestLayout()
            }
        )
        
        // 只在未連線時顯示覆蓋層
        if (connectionState != WebRTCConnectionState.CONNECTED) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (connectionState == WebRTCConnectionState.CONNECTING) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Text(text = statusText, color = Color.White, fontSize = 14.sp)
                }
            }
        }
    }
}
