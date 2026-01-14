package com.ezcaring.px.aws

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import java.io.ByteArrayInputStream
import java.security.KeyFactory
import java.security.KeyStore
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory
import android.util.Base64

/**
 * AWS IoT Core MQTT 客戶端
 * 
 * 使用 X.509 證書認證連接 AWS IoT Core
 */
class AWSIoTMqttClient(private val context: Context) {
    
    companion object {
        private const val TAG = "AWSIoTMqttClient"
        private const val MQTT_PORT = 8883
        private const val CONNECTION_TIMEOUT = 30
        private const val KEEP_ALIVE_INTERVAL = 60
        
        // 【v3 新增】自動重連設定
        private const val AUTO_RECONNECT_DELAY_MS = 3000L  // 重連間隔 3 秒
        private const val MAX_RECONNECT_ATTEMPTS = 10      // 最大重試次數
    }
    
    private var mqttClient: MqttAsyncClient? = null
    
    // 【v3 新增】重連相關
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0
    private var subscribedTopics = mutableSetOf<String>()  // 記住已訂閱的 topic
    
    private val _connectionState = MutableStateFlow(MqttConnectionState.DISCONNECTED)
    val connectionState: StateFlow<MqttConnectionState> = _connectionState.asStateFlow()
    
    private val _messages = MutableSharedFlow<MqttMessage>(replay = 0, extraBufferCapacity = 20)
    val messages: SharedFlow<MqttMessage> = _messages.asSharedFlow()
    
    data class MqttMessage(
        val topic: String,
        val payload: String,
        val timestamp: Long = System.currentTimeMillis()
    )
    
    enum class MqttConnectionState {
        DISCONNECTED, CONNECTING, CONNECTED, CONNECTION_LOST
    }
    
    // ============== 連接 ==============
    
    suspend fun connect(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!AWSConfig.isIoTConfigured()) {
                return@withContext Result.failure(Exception("AWS IoT 尚未配置"))
            }
            
            _connectionState.value = MqttConnectionState.CONNECTING
            
            val serverUri = "ssl://${AWSConfig.IOT_ENDPOINT}:$MQTT_PORT"
            Log.d(TAG, "連接到: $serverUri")
            
            mqttClient = MqttAsyncClient(
                serverUri,
                AWSConfig.IOT_CLIENT_ID,
                MemoryPersistence()
            )
            
            mqttClient?.setCallback(createCallback())
            
            val options = MqttConnectOptions().apply {
                isCleanSession = true
                connectionTimeout = CONNECTION_TIMEOUT
                keepAliveInterval = KEEP_ALIVE_INTERVAL
                socketFactory = createSSLSocketFactory()
                isAutomaticReconnect = true  // 【v3 新增】啟用 Paho 內建自動重連
            }
            
            val token = mqttClient?.connect(options)
            token?.waitForCompletion()
            
            Log.d(TAG, "MQTT 連接成功")
            _connectionState.value = MqttConnectionState.CONNECTED
            reconnectAttempts = 0  // 【v3 新增】重置重連計數
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "MQTT 連接失敗: $e")
            _connectionState.value = MqttConnectionState.DISCONNECTED
            Result.failure(e)
        }
    }
    
    fun disconnect() {
        try {
            // 【v3 新增】取消自動重連
            reconnectJob?.cancel()
            reconnectJob = null
            
            mqttClient?.disconnect()
            mqttClient?.close()
            mqttClient = null
            _connectionState.value = MqttConnectionState.DISCONNECTED
            Log.d(TAG, "MQTT 已斷開")
        } catch (e: Exception) {
            Log.e(TAG, "斷開連接失敗: $e")
        }
    }
    
    // ============== 發布/訂閱 ==============
    
    suspend fun publish(topic: String, payload: String, qos: Int = 1): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                if (_connectionState.value != MqttConnectionState.CONNECTED) {
                    return@withContext Result.failure(Exception("MQTT 未連接"))
                }
                
                val message = org.eclipse.paho.client.mqttv3.MqttMessage(payload.toByteArray())
                message.qos = qos
                
                mqttClient?.publish(topic, message)?.waitForCompletion()
                Log.d(TAG, "發布到 $topic: $payload")
                Result.success(Unit)
                
            } catch (e: Exception) {
                Log.e(TAG, "發布失敗: $e")
                Result.failure(e)
            }
        }
    
    suspend fun subscribe(topic: String, qos: Int = 1): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                if (_connectionState.value != MqttConnectionState.CONNECTED) {
                    return@withContext Result.failure(Exception("MQTT 未連接"))
                }
                
                mqttClient?.subscribe(topic, qos)?.waitForCompletion()
                subscribedTopics.add(topic)  // 【v3 新增】記住訂閱
                Log.d(TAG, "訂閱: $topic")
                Result.success(Unit)
                
            } catch (e: Exception) {
                Log.e(TAG, "訂閱失敗: $e")
                Result.failure(e)
            }
        }
    
    suspend fun unsubscribe(topic: String): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                mqttClient?.unsubscribe(topic)?.waitForCompletion()
                subscribedTopics.remove(topic)  // 【v3 新增】移除訂閱記錄
                Log.d(TAG, "取消訂閱: $topic")
                Result.success(Unit)
            } catch (e: Exception) {
                Log.e(TAG, "取消訂閱失敗: $e")
                Result.failure(e)
            }
        }
    
    // ============== 裝置命令 (舊版相容) ==============
    
    /**
     * 發送進入測試命令 (啟動串流)
     */
    suspend fun sendEnterCommand(
        deviceId: String = AWSConfig.DEVICE_THING_NAME,
        testType: String = AWSConfig.TestType.SIT_STAND,
        streamName: String,
        streamMode: String = AWSConfig.StreamMode.WEBRTC
    ): Result<Unit> {
        val topic = AWSConfig.getCommandTopic(deviceId, testType, AWSConfig.Action.ENTER)
        val payload = """
            {
                "action": "enter",
                "device_id": "$deviceId",
                "stream_name": "$streamName",
                "stream_mode": "$streamMode"
            }
        """.trimIndent()
        
        return publish(topic, payload)
    }
    
    /**
     * 發送開始測試命令
     */
    suspend fun sendStartTestCommand(
        deviceId: String = AWSConfig.DEVICE_THING_NAME,
        testType: String = AWSConfig.TestType.SIT_STAND,
        testUlid: String
    ): Result<Unit> {
        val topic = AWSConfig.getCommandTopic(deviceId, testType, AWSConfig.Action.START)
        val payload = """
            {
                "action": "start",
                "device_id": "$deviceId",
                "test_ulid": "$testUlid"
            }
        """.trimIndent()
        
        return publish(topic, payload)
    }
    
    /**
     * 發送停止測試命令
     */
    suspend fun sendStopTestCommand(
        deviceId: String = AWSConfig.DEVICE_THING_NAME,
        testType: String = AWSConfig.TestType.SIT_STAND
    ): Result<Unit> {
        val topic = AWSConfig.getCommandTopic(deviceId, testType, AWSConfig.Action.STOP)
        val payload = """
            {
                "action": "stop",
                "device_id": "$deviceId"
            }
        """.trimIndent()
        
        return publish(topic, payload)
    }
    
    /**
     * 發送關閉串流命令
     */
    suspend fun sendStreamOffCommand(
        deviceId: String = AWSConfig.DEVICE_THING_NAME,
        testType: String = AWSConfig.TestType.SIT_STAND
    ): Result<Unit> {
        val topic = AWSConfig.getCommandTopic(deviceId, testType, AWSConfig.Action.STREAM_OFF)
        val payload = """
            {
                "action": "stream_off",
                "device_id": "$deviceId"
            }
        """.trimIndent()
        
        return publish(topic, payload)
    }
    
    /**
     * 訂閱裝置狀態
     */
    suspend fun subscribeToDeviceStatus(
        deviceId: String = AWSConfig.DEVICE_THING_NAME
    ): Result<Unit> {
        // 訂閱所有該裝置的訊息
        return subscribe(AWSConfig.getDeviceWildcardTopic(deviceId))
    }
    
    // ============== 【v2 新增】Jetson 設備控制 ==============
    
    /**
     * 發送重置 Jetson 環境的指令
     * 
     * 此指令會讓 Jetson：
     * 1. 釋放所有影片和記憶體資源
     * 2. 重新啟動 Pose Detection 服務
     * 3. 重置所有測試狀態
     * 
     * @param deviceId 設備 ID
     * @return Result 表示指令是否發送成功
     */
    suspend fun resetJetsonDevice(
        deviceId: String = AWSConfig.DEVICE_THING_NAME
    ): Result<Unit> {
        val topic = "px/$deviceId/command/restart"
        val payload = """
            {
                "action": "restart",
                "timestamp": ${System.currentTimeMillis()}
            }
        """.trimIndent()
        
        Log.d(TAG, "發送重置指令到: $topic")
        return publish(topic, payload)
    }
    
    /**
     * 訂閱 Jetson 狀態更新
     * 
     * 可監聽：
     * - px/{deviceId}/status/restarting - 正在重啟
     * - px/{deviceId}/status/online - 已上線（重啟完成）
     */
    suspend fun subscribeToJetsonStatus(
        deviceId: String = AWSConfig.DEVICE_THING_NAME
    ): Result<Unit> {
        return subscribe("px/$deviceId/status/#")
    }
    
    // ============== SSL 配置 ==============
    
    private fun createSSLSocketFactory(): SSLSocketFactory {
        // 解析證書
        val certFactory = CertificateFactory.getInstance("X.509")
        
        // Client Certificate
        val clientCert = certFactory.generateCertificate(
            ByteArrayInputStream(AWSConfig.IOT_CERTIFICATE.toByteArray())
        ) as X509Certificate
        
        // Root CA
        val rootCA = certFactory.generateCertificate(
            ByteArrayInputStream(AWSConfig.IOT_ROOT_CA.toByteArray())
        ) as X509Certificate
        
        // 解析私鑰
        val privateKey = loadPrivateKey(AWSConfig.IOT_PRIVATE_KEY)
        
        // 建立 KeyStore
        val keyStore = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setCertificateEntry("client-cert", clientCert)
            setKeyEntry("private-key", privateKey, charArrayOf(), arrayOf(clientCert))
        }
        
        // 建立 TrustStore
        val trustStore = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setCertificateEntry("root-ca", rootCA)
        }
        
        // 建立 KeyManager
        val keyManagerFactory = KeyManagerFactory.getInstance(
            KeyManagerFactory.getDefaultAlgorithm()
        ).apply {
            init(keyStore, charArrayOf())
        }
        
        // 建立 TrustManager
        val trustManagerFactory = TrustManagerFactory.getInstance(
            TrustManagerFactory.getDefaultAlgorithm()
        ).apply {
            init(trustStore)
        }
        
        // 建立 SSLContext
        val sslContext = SSLContext.getInstance("TLSv1.2").apply {
            init(
                keyManagerFactory.keyManagers,
                trustManagerFactory.trustManagers,
                null
            )
        }
        
        return sslContext.socketFactory
    }
    
    private fun loadPrivateKey(pemKey: String): java.security.PrivateKey {
        val keyContent = pemKey
            .replace("-----BEGIN RSA PRIVATE KEY-----", "")
            .replace("-----END RSA PRIVATE KEY-----", "")
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("\\s".toRegex(), "")
        
        val keyBytes = Base64.decode(keyContent, Base64.DEFAULT)
        val keySpec = PKCS8EncodedKeySpec(keyBytes)
        val keyFactory = KeyFactory.getInstance("RSA")
        
        return keyFactory.generatePrivate(keySpec)
    }
    
    // ============== Callback ==============
    
    private fun createCallback() = object : MqttCallbackExtended {
        override fun connectComplete(reconnect: Boolean, serverURI: String?) {
            Log.d(TAG, "連接完成 (reconnect=$reconnect)")
            _connectionState.value = MqttConnectionState.CONNECTED
            reconnectAttempts = 0
            
            // 【v3 新增】重連後自動重新訂閱
            if (reconnect && subscribedTopics.isNotEmpty()) {
                CoroutineScope(Dispatchers.IO).launch {
                    Log.d(TAG, "重新訂閱 ${subscribedTopics.size} 個 topic...")
                    subscribedTopics.forEach { topic ->
                        try {
                            mqttClient?.subscribe(topic, 1)?.waitForCompletion()
                            Log.d(TAG, "重新訂閱成功: $topic")
                        } catch (e: Exception) {
                            Log.e(TAG, "重新訂閱失敗: $topic - $e")
                        }
                    }
                }
            }
        }
        
        override fun connectionLost(cause: Throwable?) {
            Log.e(TAG, "連接丟失: $cause")
            _connectionState.value = MqttConnectionState.CONNECTION_LOST
            
            // 【v3 新增】啟動自動重連
            startAutoReconnect()
        }
        
        override fun messageArrived(topic: String?, message: org.eclipse.paho.client.mqttv3.MqttMessage?) {
            val payload = message?.payload?.let { String(it) } ?: return
            Log.d(TAG, "收到訊息 [$topic]: $payload")
            
            CoroutineScope(Dispatchers.Main).launch {
                _messages.emit(MqttMessage(
                    topic = topic ?: "",
                    payload = payload
                ))
            }
        }
        
        override fun deliveryComplete(token: IMqttDeliveryToken?) {
            Log.d(TAG, "訊息已送達")
        }
    }
    
    // ============== 【v3 新增】自動重連 ==============
    
    /**
     * 啟動自動重連
     */
    private fun startAutoReconnect() {
        // 取消之前的重連任務
        reconnectJob?.cancel()
        
        reconnectJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive && reconnectAttempts < MAX_RECONNECT_ATTEMPTS) {
                reconnectAttempts++
                Log.d(TAG, "嘗試重連 ($reconnectAttempts/$MAX_RECONNECT_ATTEMPTS)...")
                
                delay(AUTO_RECONNECT_DELAY_MS)
                
                try {
                    // 檢查是否已連接
                    if (_connectionState.value == MqttConnectionState.CONNECTED) {
                        Log.d(TAG, "已連接，停止重連")
                        break
                    }
                    
                    // 嘗試重新連接
                    val result = reconnect()
                    if (result.isSuccess) {
                        Log.d(TAG, "重連成功!")
                        break
                    } else {
                        Log.e(TAG, "重連失敗: ${result.exceptionOrNull()}")
                    }
                    
                } catch (e: Exception) {
                    Log.e(TAG, "重連異常: $e")
                }
            }
            
            if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
                Log.e(TAG, "達到最大重連次數，停止重連")
                _connectionState.value = MqttConnectionState.DISCONNECTED
            }
        }
    }
    
    /**
     * 執行重連
     */
    private suspend fun reconnect(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // 清理舊連接
            try {
                mqttClient?.disconnectForcibly(1000, 1000)
                mqttClient?.close()
            } catch (e: Exception) {
                // 忽略清理錯誤
            }
            
            val serverUri = "ssl://${AWSConfig.IOT_ENDPOINT}:$MQTT_PORT"
            Log.d(TAG, "重連到: $serverUri")
            
            mqttClient = MqttAsyncClient(
                serverUri,
                AWSConfig.IOT_CLIENT_ID,
                MemoryPersistence()
            )
            
            mqttClient?.setCallback(createCallback())
            
            val options = MqttConnectOptions().apply {
                isCleanSession = true
                connectionTimeout = CONNECTION_TIMEOUT
                keepAliveInterval = KEEP_ALIVE_INTERVAL
                socketFactory = createSSLSocketFactory()
                isAutomaticReconnect = true  // 【v3 新增】啟用 Paho 內建自動重連
            }
            
            val token = mqttClient?.connect(options)
            token?.waitForCompletion()
            
            Log.d(TAG, "重連成功")
            _connectionState.value = MqttConnectionState.CONNECTED
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "重連失敗: $e")
            Result.failure(e)
        }
    }
}
