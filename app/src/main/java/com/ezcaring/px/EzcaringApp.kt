package com.ezcaring.px

import android.app.Application
import android.util.Log
import com.ezcaring.px.aws.AWSConfig
import com.ezcaring.px.aws.AWSIoTMqttClient
import com.ezcaring.px.data.api.NetworkConfig
import com.ezcaring.px.data.api.SyncConfig
import com.ezcaring.px.data.local.AppDatabase
import com.ezcaring.px.data.local.MqttResultHandler
import com.ezcaring.px.data.local.SubjectInfo
import com.ezcaring.px.data.model.Gender
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class EzcaringApp : Application() {
    
    companion object {
        private const val TAG = "EzcaringApp"
        private lateinit var instance: EzcaringApp
        
        fun getInstance(): EzcaringApp = instance
    }
    
    // 資料庫實例
    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }
    
    // MQTT 客戶端
    val mqttClient: AWSIoTMqttClient by lazy {
        AWSIoTMqttClient(this)
    }
    
    // MQTT 結果處理器
    val mqttResultHandler: MqttResultHandler by lazy {
        MqttResultHandler.getInstance(this)
    }
    
    // 當前受測者資訊（用於存儲測試結果）
    private var _currentSubject: SubjectInfo? = null
    val currentSubject: SubjectInfo? get() = _currentSubject
    
    // 應用範圍的 CoroutineScope
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    
    override fun onCreate() {
        super.onCreate()
        instance = this
        
        // 初始化網路配置
        NetworkConfig.init(this)
        
        // 初始化同步配置
        SyncConfig.init(this)
        
        // 設置 MQTT 結果處理器回調
        setupMqttResultHandler()
        
        Log.d(TAG, "EzcaringApp 已初始化")
    }
    
    /**
     * 設置 MQTT 結果處理器
     */
    private fun setupMqttResultHandler() {
        mqttResultHandler.onResultSaved = { testType, resultValue, id ->
            Log.d(TAG, "測試結果已存儲: type=$testType, value=$resultValue, id=$id")
        }
    }
    
    /**
     * 連接 MQTT 並訂閱裝置訊息
     */
    fun connectMqtt(deviceId: String = AWSConfig.DEVICE_THING_NAME) {
        appScope.launch {
            try {
                val result = mqttClient.connect()
                if (result.isSuccess) {
                    Log.d(TAG, "MQTT 連接成功")
                    
                    // 訂閱裝置訊息
                    mqttClient.subscribeToDeviceStatus(deviceId)
                    
                    // 開始監聽訊息
                    startMessageListener()
                } else {
                    Log.e(TAG, "MQTT 連接失敗: ${result.exceptionOrNull()}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "MQTT 連接異常: $e")
            }
        }
    }
    
    /**
     * 開始監聯 MQTT 訊息
     * 
     * 【v2 修正】不在這裡自動存入資料庫，避免重複存入
     * 測試結果的存入由 Navigation.kt 的 onSaveClick 統一處理
     * 【v11 新增】全局監聽 video_url 更新
     */
    private fun startMessageListener() {
        appScope.launch {
            mqttClient.messages.collect { message ->
                Log.d(TAG, "收到 MQTT 訊息: ${message.topic}")
                
                // 【v11 新增】處理 video_url 更新訊息（全局監聽）
                if (message.topic.endsWith("/video_url")) {
                    Log.d(TAG, "收到 video_url 更新，處理中...")
                    mqttResultHandler.handleVideoUrlUpdate(
                        topic = message.topic,
                        payload = message.payload
                    )
                }
                
                // 【v2 修正】result 訊息不在這裡處理
                // 由 Navigation.kt 的測試流程統一處理，避免重複存入
                if (message.topic.endsWith("/result")) {
                    Log.d(TAG, "收到測試結果，等待 UI 處理（不自動存入）")
                    // 移除 handleResult 呼叫，避免重複存入
                }
            }
        }
    }
    
    /**
     * 設置當前受測者（用於存儲測試結果）
     */
    fun setCurrentSubject(
        ulid: String,
        name: String,
        age: Int,
        gender: Gender
    ) {
        _currentSubject = SubjectInfo(
            ulid = ulid,
            name = name,
            age = age,
            gender = gender
        )
        Log.d(TAG, "設置當前受測者: $name")
    }
    
    /**
     * 清除當前受測者
     */
    fun clearCurrentSubject() {
        _currentSubject = null
    }
    
    /**
     * 斷開 MQTT 連接
     */
    fun disconnectMqtt() {
        mqttClient.disconnect()
        Log.d(TAG, "MQTT 已斷開")
    }
    
    override fun onTerminate() {
        super.onTerminate()
        disconnectMqtt()
        appScope.cancel()
    }
}
