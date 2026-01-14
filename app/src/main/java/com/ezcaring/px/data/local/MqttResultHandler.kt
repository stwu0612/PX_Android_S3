package com.ezcaring.px.data.local

import android.content.Context
import android.util.Log
import com.ezcaring.px.data.local.repository.TestResultRepository
import com.ezcaring.px.data.model.ApiResult
import com.ezcaring.px.data.model.Gender
import com.ezcaring.px.data.repository.SyncRepository
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * MQTT 測試結果處理器
 * 
 * 當收到 MQTT result 訊息時，解析並存入本地資料庫，同時同步到後端
 * 
 * 使用方式：
 * ```kotlin
 * val handler = MqttResultHandler(context)
 * 
 * // 在 MQTT 回調中
 * mqttClient.subscribe("px/+/+/result") { topic, payload ->
 *     handler.handleResult(topic, payload)
 * }
 * ```
 */
class MqttResultHandler(context: Context) {
    
    private val repository = TestResultRepository.getInstance(context)
    private val syncRepository = SyncRepository()
    private val gson = Gson()
    private val scope = CoroutineScope(Dispatchers.IO)
    
    companion object {
        private const val TAG = "MqttResultHandler"
        
        @Volatile
        private var INSTANCE: MqttResultHandler? = null
        
        fun getInstance(context: Context): MqttResultHandler {
            return INSTANCE ?: synchronized(this) {
                val instance = MqttResultHandler(context)
                INSTANCE = instance
                instance
            }
        }
    }
    
    /**
     * 處理 MQTT result 訊息
     * 
     * @param topic MQTT topic，格式: px/{device_id}/{test_type}/result
     * @param payload JSON 格式的結果數據
     * @param subjectInfo 受測者資訊（如果有的話）
     */
    fun handleResult(
        topic: String,
        payload: String,
        subjectInfo: SubjectInfo? = null
    ) {
        scope.launch {
            try {
                Log.d(TAG, "========================================")
                Log.d(TAG, "收到測試結果: $topic")
                Log.d(TAG, "Payload: $payload")
                Log.d(TAG, "SubjectInfo: ${subjectInfo?.name ?: "null"}, ulid=${subjectInfo?.ulid ?: "null"}")
                
                // 解析 topic
                val parts = topic.split("/")
                Log.d(TAG, "Topic parts: $parts, size=${parts.size}")
                
                if (parts.size < 4) {
                    Log.e(TAG, "Invalid topic format: $topic")
                    return@launch
                }
                
                val deviceId = parts[1]
                // test_type 可能包含子路徑，如 gait/standing
                val testType = if (parts.size > 4) {
                    parts.subList(2, parts.size - 1).joinToString("/")
                } else {
                    parts[2]
                }
                
                Log.d(TAG, "deviceId: $deviceId, testType: $testType")
                
                // 解析 payload
                Log.d(TAG, "開始解析 JSON...")
                val json = gson.fromJson(payload, JsonObject::class.java)
                Log.d(TAG, "JSON 解析成功")
                
                // 檢查是否成功
                val success = json.get("success")?.asBoolean ?: true
                Log.d(TAG, "success: $success")
                if (!success) {
                    Log.w(TAG, "測試未成功完成")
                }
                
                // 提取 test_id
                val testId = json.get("test_id")?.asString
                Log.d(TAG, "testId: $testId")
                
                // 提取結果值（Jetson 的結果可能在 result 對象中，也可能直接是數字）
                val resultElement = json.get("result")
                Log.d(TAG, "resultElement: $resultElement, type: ${resultElement?.javaClass?.simpleName}")
                
                val resultValue: Double
                if (resultElement != null && resultElement.isJsonObject) {
                    val resultObj = resultElement.asJsonObject
                    resultValue = extractResultValue(testType, resultObj)
                } else if (resultElement != null && resultElement.isJsonPrimitive) {
                    resultValue = resultElement.asDouble
                } else {
                    resultValue = extractResultValue(testType, json)
                }
                
                val unit = getUnitForTestType(testType)
                Log.d(TAG, "resultValue: $resultValue, unit: $unit")
                
                // 提取錄影資訊（支援 S3 和舊版 HLS）
                val recording = json.getAsJsonObject("recording")
                val s3VideoUrl = recording?.get("s3_video_url")?.asString 
                    ?: json.get("s3_video_url")?.asString  // 也檢查頂層欄位
                val hlsStreamName = recording?.get("hls_stream_name")?.asString  // 向後兼容
                val startTime = recording?.get("start_time")?.asString
                val endTime = recording?.get("end_time")?.asString
                Log.d(TAG, "recording: s3VideoUrl=$s3VideoUrl, hlsStreamName=$hlsStreamName")
                
                // 生成 ULID
                val resultUlid = syncRepository.generateUlid()
                
                // 存入資料庫
                Log.d(TAG, ">>> 準備存入資料庫...")
                val id = repository.saveTestResult(
                    subjectUlid = subjectInfo?.ulid ?: "unknown",
                    subjectName = subjectInfo?.name ?: "未知受測者",
                    subjectAge = subjectInfo?.age ?: 0,
                    gender = subjectInfo?.gender ?: Gender.MALE,
                    testType = testType,
                    resultValue = resultValue,
                    unit = unit,
                    deviceId = deviceId,
                    testUlid = resultUlid,
                    s3VideoUrl = s3VideoUrl,
                    hlsStreamName = hlsStreamName,  // 向後兼容
                    recordingStartTime = startTime,
                    recordingEndTime = endTime,
                    extraData = payload
                )
                Log.d(TAG, ">>> 資料庫插入完成, id=$id")
                
                Log.d(TAG, "========================================")
                Log.d(TAG, "✓ 測試結果已存入資料庫")
                Log.d(TAG, "  id=$id")
                Log.d(TAG, "  subjectUlid=${subjectInfo?.ulid ?: "unknown"}")
                Log.d(TAG, "  subjectName=${subjectInfo?.name ?: "未知受測者"}")
                Log.d(TAG, "  testType=$testType")
                Log.d(TAG, "  resultValue=$resultValue $unit")
                Log.d(TAG, "  s3VideoUrl=$s3VideoUrl")
                Log.d(TAG, "========================================")
                
                // 同步到後端
                syncToBackend(
                    resultUlid = resultUlid,
                    subjectUlid = subjectInfo?.ulid ?: "unknown",
                    subjectName = subjectInfo?.name ?: "未知受測者",
                    subjectAge = subjectInfo?.age ?: 0,
                    subjectGender = when (subjectInfo?.gender) {
                        Gender.MALE -> "male"
                        Gender.FEMALE -> "female"
                        else -> "male"
                    },
                    testType = testType,
                    resultValue = resultValue,
                    unit = unit,
                    s3VideoUrl = s3VideoUrl,
                    recordingStartTime = startTime,
                    recordingEndTime = endTime
                )
                
                // 通知監聽者
                onResultSaved?.invoke(testType, resultValue, id)
                
            } catch (e: Exception) {
                Log.e(TAG, "========================================")
                Log.e(TAG, "❌ 處理測試結果失敗!")
                Log.e(TAG, "錯誤類型: ${e.javaClass.simpleName}")
                Log.e(TAG, "錯誤訊息: ${e.message}")
                Log.e(TAG, "堆疊追蹤:", e)
                Log.e(TAG, "========================================")
            }
        }
    }
    
    /**
     * 同步測試結果到後端
     */
    private suspend fun syncToBackend(
        resultUlid: String,
        subjectUlid: String,
        subjectName: String,
        subjectAge: Int,
        subjectGender: String,
        testType: String,
        resultValue: Double,
        unit: String,
        s3VideoUrl: String?,
        recordingStartTime: String?,
        recordingEndTime: String?
    ) {
        try {
            Log.d(TAG, ">>> 開始同步到後端...")
            Log.d(TAG, "  resultUlid=$resultUlid")
            Log.d(TAG, "  subjectUlid=$subjectUlid")
            Log.d(TAG, "  subjectName=$subjectName")
            Log.d(TAG, "  subjectAge=$subjectAge")
            Log.d(TAG, "  subjectGender=$subjectGender")
            Log.d(TAG, "  testType=$testType")
            Log.d(TAG, "  s3VideoUrl=$s3VideoUrl")
            
            val result = syncRepository.syncTestResult(
                testResultUlid = resultUlid,
                subjectUlid = subjectUlid,
                subjectName = subjectName,
                subjectAge = subjectAge,
                subjectGender = subjectGender,
                testType = testType,
                testName = getTestNameForType(testType),
                resultValue = resultValue,
                resultUnit = unit,
                s3VideoUrl = s3VideoUrl,
                recordingStartTime = recordingStartTime,
                recordingEndTime = recordingEndTime
            )
            
            when (result) {
                is ApiResult.Success -> {
                    Log.d(TAG, "✓ 後端同步成功!")
                }
                is ApiResult.Error -> {
                    Log.e(TAG, "✗ 後端同步失敗: ${result.message}")
                }
                else -> {
                    Log.w(TAG, "後端同步狀態未知")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "✗ 後端同步異常: ${e.message}", e)
        }
    }
    
    /**
     * 從 JSON 中提取結果值
     */
    private fun extractResultValue(testType: String, json: JsonObject): Double {
        return when (testType) {
            "sit_stand" -> json.get("duration")?.asDouble ?: 0.0
            "walk_speed" -> json.get("speed")?.asDouble ?: json.get("duration")?.asDouble ?: 0.0
            "balance_foot", "balance_half_foot", "balance_heel_toe" -> 
                json.get("duration")?.asDouble ?: 0.0
            "one_leg_stand" -> json.get("duration")?.asDouble ?: 0.0
            "functional_reach" -> json.get("distance")?.asDouble 
                ?: json.get("delta")?.asDouble ?: 0.0
            "gait/standing", "gait_standing" -> json.get("angle")?.asDouble ?: json.get("tilt_angle")?.asDouble ?: 0.0
            else -> json.get("duration")?.asDouble ?: json.get("result")?.asDouble ?: 0.0
        }
    }
    
    /**
     * 獲取測試類型對應的單位
     */
    private fun getUnitForTestType(testType: String): String {
        return when (testType) {
            "sit_stand" -> "秒"
            "walk_speed" -> "m/s"
            "balance_foot", "balance_half_foot", "balance_heel_toe" -> "秒"
            "one_leg_stand" -> "秒"
            "functional_reach" -> "cm"
            "gait/standing", "gait_standing" -> "度"
            else -> ""
        }
    }
    
    /**
     * 獲取測試類型對應的名稱
     */
    private fun getTestNameForType(testType: String): String {
        return when (testType) {
            "sit_stand" -> "坐站測試"
            "walk_speed" -> "行走速度"
            "balance_foot" -> "平衡測試-雙腳並排"
            "balance_half_foot" -> "平衡測試-半前後腳"
            "balance_heel_toe" -> "平衡測試-前後腳"
            "one_leg_stand" -> "單腳站立"
            "functional_reach" -> "功能性伸取"
            "gait/standing", "gait_standing" -> "步態分析"
            else -> testType
        }
    }
    
    /**
     * 設置結果存儲完成回調
     */
    var onResultSaved: ((testType: String, resultValue: Double, id: Long) -> Unit)? = null
    
    /**
     * 處理無法完成的測試
     */
    suspend fun handleUnableToComplete(
        testType: String,
        subjectInfo: SubjectInfo?,
        s3VideoUrl: String?
    ) {
        try {
            Log.d(TAG, "========================================")
            Log.d(TAG, "記錄無法完成的測試")
            Log.d(TAG, "testType: $testType")
            Log.d(TAG, "subjectInfo: ${subjectInfo?.name ?: "null"}")
            
            val resultUlid = syncRepository.generateUlid()
            
            val id = repository.saveTestResult(
                subjectUlid = subjectInfo?.ulid ?: "unknown",
                subjectName = subjectInfo?.name ?: "未知受測者",
                subjectAge = subjectInfo?.age ?: 0,
                gender = subjectInfo?.gender ?: Gender.MALE,
                testType = testType,
                resultValue = -1.0,
                unit = "",
                deviceId = "unknown",
                testUlid = resultUlid,
                s3VideoUrl = s3VideoUrl,
                hlsStreamName = null,
                recordingStartTime = null,
                recordingEndTime = null,
                extraData = """{"unable_to_complete": true}"""
            )
            
            Log.d(TAG, "✓ 無法完成記錄已存入資料庫, id=$id")
            
            // 同步無法完成的記錄到後端
            syncToBackend(
                resultUlid = resultUlid,
                subjectUlid = subjectInfo?.ulid ?: "unknown",
                subjectName = subjectInfo?.name ?: "未知受測者",
                subjectAge = subjectInfo?.age ?: 0,
                subjectGender = when (subjectInfo?.gender) {
                    Gender.MALE -> "male"
                    Gender.FEMALE -> "female"
                    else -> "male"
                },
                testType = testType,
                resultValue = -1.0,
                unit = "",
                s3VideoUrl = s3VideoUrl,
                recordingStartTime = null,
                recordingEndTime = null
            )
            
            Log.d(TAG, "========================================")
            
        } catch (e: Exception) {
            Log.e(TAG, "記錄無法完成測試失敗: ${e.message}", e)
        }
    }
    
    /**
     * 【v11 新增】處理 MQTT video_url 更新訊息
     * 
     * @param topic MQTT topic，格式: px/{device_id}/{test_type}/video_url
     * @param payload JSON 格式，包含 s3_video_url
     */
    fun handleVideoUrlUpdate(
        topic: String,
        payload: String
    ) {
        scope.launch {
            try {
                Log.d(TAG, "========================================")
                Log.d(TAG, "收到 video_url 更新: $topic")
                Log.d(TAG, "Payload: $payload")
                
                // 解析 topic: px/{device_id}/{test_type}/video_url
                val parts = topic.split("/")
                if (parts.size < 4) {
                    Log.e(TAG, "Invalid topic format: $topic")
                    return@launch
                }
                
                val deviceId = parts[1]
                val testType = parts[2]
                
                // 解析 payload
                val json = gson.fromJson(payload, JsonObject::class.java)
                val s3VideoUrl = json.get("s3_video_url")?.asString
                
                if (s3VideoUrl.isNullOrEmpty()) {
                    Log.e(TAG, "s3_video_url 為空")
                    return@launch
                }
                
                Log.d(TAG, "更新 video_url: testType=$testType, s3VideoUrl=$s3VideoUrl")
                
                // 更新資料庫中最新一筆該 testType 且 s3VideoUrl 為 "uploading" 的記錄
                val updatedCount = repository.updateVideoUrl(testType, s3VideoUrl)
                
                Log.d(TAG, "✓ 已更新 $updatedCount 筆記錄的 video_url")
                Log.d(TAG, "========================================")
                
            } catch (e: Exception) {
                Log.e(TAG, "處理 video_url 更新失敗: ${e.message}", e)
            }
        }
    }
}

/**
 * 受測者資訊
 */
data class SubjectInfo(
    val ulid: String,
    val name: String,
    val age: Int,
    val gender: Gender
)
