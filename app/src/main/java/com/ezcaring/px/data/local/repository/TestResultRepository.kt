package com.ezcaring.px.data.local.repository

import android.content.Context
import android.util.Log
import com.ezcaring.px.data.local.AppDatabase
import com.ezcaring.px.data.local.entity.SubjectEntity
import com.ezcaring.px.data.local.entity.TestResultEntity
import com.ezcaring.px.data.local.entity.TestSessionEntity
import com.ezcaring.px.data.model.ExamItem
import com.ezcaring.px.data.model.Gender
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.*

/**
 * 測試結果 Repository
 * 
 * 負責：
 * - 存儲從 MQTT 收到的測試結果
 * - 提供查詢歷史記錄的方法
 * - 計算 SPPB 分數
 */
class TestResultRepository private constructor(context: Context) {
    
    companion object {
        private const val TAG = "TestResultRepository"
        
        @Volatile
        private var INSTANCE: TestResultRepository? = null
        
        fun getInstance(context: Context): TestResultRepository {
            return INSTANCE ?: synchronized(this) {
                val instance = TestResultRepository(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
    
    private val database = AppDatabase.getInstance(context)
    private val testResultDao = database.testResultDao()
    private val testSessionDao = database.testSessionDao()
    private val subjectDao = database.subjectDao()
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    
    // ============== 測試結果 ==============
    
    /**
     * 存儲測試結果（從 MQTT 收到時調用）
     */
    suspend fun saveTestResult(
        subjectUlid: String,
        subjectName: String,
        subjectAge: Int,
        gender: Gender,
        testType: String,
        resultValue: Double,
        score: Int? = null,
        unit: String,
        deviceId: String,
        testUlid: String? = null,
        s3VideoUrl: String? = null,
        hlsStreamName: String? = null,  // 向後兼容
        recordingStartTime: String? = null,
        recordingEndTime: String? = null,
        extraData: String? = null
    ): Long {
        // 【v13 新增】對於平衡測試，優先使用錄影時長計算分數
        val effectiveValue = getEffectiveValueForScoring(
            testType, resultValue, recordingStartTime, recordingEndTime
        )
        
        val entity = TestResultEntity(
            subjectUlid = subjectUlid,
            subjectName = subjectName,
            subjectAge = subjectAge,
            gender = if (gender == Gender.MALE) "male" else "female",
            testType = testType,
            testUlid = testUlid,
            deviceId = deviceId,
            resultValue = resultValue,  // 保留原始值
            score = score ?: calculateScore(testType, effectiveValue),  // 用有效值計算分數
            unit = unit,
            s3VideoUrl = s3VideoUrl,
            hlsStreamName = hlsStreamName,  // 向後兼容
            recordingStartTime = recordingStartTime,
            recordingEndTime = recordingEndTime,
            extraData = extraData,
            testDate = dateFormat.format(Date())
        )
        return testResultDao.insert(entity)
    }
    
    /**
     * 取得用於計算分數的有效值
     * 【v13 修正】直接使用 Jetson 回傳的 duration，不再使用 HLS 時長
     */
    private fun getEffectiveValueForScoring(
        testType: String,
        resultValue: Double,
        recordingStartTime: String?,
        recordingEndTime: String?
    ): Double {
        // 直接使用 Jetson 回傳的 duration
        Log.d(TAG, "使用 Jetson duration 計算分數: $resultValue 秒")
        return resultValue
    }
    
    /**
     * 從 HLS 錄影時間計算時長（秒）
     * 注意：此方法目前未使用，保留供未來 HLS 回放功能使用
     */
    @Suppress("unused")
    private fun calculateHlsDuration(startTime: String?, endTime: String?): Double? {
        if (startTime.isNullOrEmpty() || endTime.isNullOrEmpty()) {
            return null
        }
        
        try {
            val formats = listOf(
                java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US),
                java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US),
                java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
            )
            
            var start: java.util.Date? = null
            var end: java.util.Date? = null
            
            for (format in formats) {
                format.timeZone = java.util.TimeZone.getTimeZone("UTC")
                try {
                    if (start == null) start = format.parse(startTime)
                } catch (e: Exception) { }
                try {
                    if (end == null) end = format.parse(endTime)
                } catch (e: Exception) { }
                
                if (start != null && end != null) break
            }
            
            if (start != null && end != null) {
                val durationMs = end.time - start.time
                return durationMs / 1000.0
            }
        } catch (e: Exception) {
            Log.e(TAG, "計算 HLS 時長失敗: ${e.message}")
        }
        
        return null
    }
    
    /**
     * 根據測試類型和結果計算分數
     * 
     * 評分標準（依據 SPPB 標準）：
     * - 椅子站立: 0-4 分
     * - 步行速度: 0-4 分
     * - 雙腳並排: 0-1 分
     * - 半腳並排: 0-1 分
     * - 足跟對足尖: 0-2 分
     * - 單腳站立: 0-1 分（不計入 SPPB）
     * - 功能性伸取: 0-1 分（不計入 SPPB）
     */
    private fun calculateScore(testType: String, value: Double): Int {
        return when (testType) {
            "sit_stand" -> calculateChairStandScore(value)
            "walk_speed" -> calculateWalkingSpeedScore(value)
            "balance_foot" -> calculateBalanceParallelScore(value)      // 雙腳並排 0-1
            "balance_half_foot" -> calculateBalanceSemiTandemScore(value) // 半腳並排 0-1
            "balance_heel_toe" -> calculateBalanceFullTandemScore(value)  // 足跟對足尖 0-2
            "one_leg_stand" -> calculateSingleLegStandScore(value)      // 0-1
            "functional_reach" -> calculateFunctionalReachScore(value)  // 0-1
            else -> 0
        }
    }
    
    /**
     * 椅子站立測試分數 (0-4分)
     * PDF 標準: <11秒=4, 11-13.9秒=3, 14-17秒=2, 17.9-60秒=1, >60秒=0
     */
    private fun calculateChairStandScore(seconds: Double): Int {
        return when {
            seconds <= 0 -> 0
            seconds < 11.0 -> 4
            seconds < 14.0 -> 3   // 11-13.9秒
            seconds < 17.0 -> 2   // 14-16.9秒
            seconds <= 60.0 -> 1  // 17-60秒
            else -> 0
        }
    }
    
    /**
     * 步行速度測試分數 (0-4分)
     * PDF 標準（4米步行時間）: <5秒=4, 5-6.20秒=3, 6.21-9秒=2, >9秒=1
     * 這裡 value 是速度 m/s，需要轉換
     */
    private fun calculateWalkingSpeedScore(speed: Double): Int {
        if (speed <= 0) return 0
        // 將速度轉換為4米步行時間
        val seconds = 4.0 / speed
        return when {
            seconds < 5.0 -> 4
            seconds <= 6.20 -> 3
            seconds <= 9.0 -> 2
            else -> 1
        }
    }
    
    /**
     * 平衡測試 - 雙腳並排站立分數 (0-1分)
     * PDF 標準: ≧10秒=1, <10秒=0
     */
    private fun calculateBalanceParallelScore(seconds: Double): Int {
        return if (seconds >= 10.0) 1 else 0
    }
    
    /**
     * 平衡測試 - 半腳並排站立分數 (0-1分)
     * PDF 標準: ≧10秒=1, <10秒=0
     */
    private fun calculateBalanceSemiTandemScore(seconds: Double): Int {
        return if (seconds >= 10.0) 1 else 0
    }
    
    /**
     * 平衡測試 - 足跟對足尖站立分數 (0-2分)
     * PDF 標準: >10秒=2, 3-10秒=1, <3秒=0
     */
    private fun calculateBalanceFullTandemScore(seconds: Double): Int {
        return when {
            seconds > 10.0 -> 2
            seconds >= 3.0 -> 1
            else -> 0
        }
    }
    
    /**
     * 單腳站立測試分數 (0-1分) - 不計入 SPPB 總分
     * PDF 標準: 男≧15秒/女≧9秒=1, 否則=0
     * 由於此處無性別資訊，使用較寬鬆的標準 ≧9秒=1
     */
    private fun calculateSingleLegStandScore(seconds: Double): Int {
        // 使用女性標準（較寬鬆）: ≧9秒=1
        return if (seconds >= 9.0) 1 else 0
    }
    
    /**
     * 功能性伸取測試分數 (0-1分) - 不計入 SPPB 總分
     * PDF 標準（依年齡性別）:
     * - Age 40-69: 男≧32cm/女≧29cm=1
     * - Age 70-87: 男≧29cm/女≧18cm=1
     * 由於此處無年齡性別資訊，使用較寬鬆的標準 ≧18cm=1
     */
    private fun calculateFunctionalReachScore(cm: Double): Int {
        // 使用最寬鬆標準: ≧18cm=1
        return if (cm >= 18.0) 1 else 0
    }
    
    /**
     * 獲取所有測試結果
     */
    fun getAllResults(): Flow<List<TestResultEntity>> {
        return testResultDao.getAllResults()
    }
    
    /**
     * 獲取最近的測試結果
     */
    fun getRecentResults(limit: Int = 50): Flow<List<TestResultEntity>> {
        return testResultDao.getRecentResults(limit)
    }
    
    /**
     * 根據受測者獲取測試結果
     */
    fun getResultsBySubject(subjectUlid: String): Flow<List<TestResultEntity>> {
        return testResultDao.getResultsBySubject(subjectUlid)
    }
    
    /**
     * 根據測試類型獲取結果
     */
    fun getResultsByType(testType: String): Flow<List<TestResultEntity>> {
        return testResultDao.getResultsByType(testType)
    }
    
    /**
     * 搜索測試結果
     */
    fun searchResults(keyword: String): Flow<List<TestResultEntity>> {
        return testResultDao.searchResults(keyword)
    }
    
    /**
     * 獲取某受測者某測試類型的最新結果
     */
    suspend fun getLatestResult(subjectUlid: String, testType: String): TestResultEntity? {
        return testResultDao.getLatestResult(subjectUlid, testType)
    }
    
    /**
     * 刪除測試結果
     */
    suspend fun deleteResult(id: Long) {
        testResultDao.deleteById(id)
    }
    
    /**
     * 【v11 新增】更新 video_url
     * 
     * 當收到 MQTT video_url 更新時，更新資料庫中對應記錄的 s3VideoUrl
     * 只更新最新一筆 s3VideoUrl 為 "uploading" 的記錄
     * 
     * @param testType 測試類型
     * @param s3VideoUrl 新的 S3 影片 URL
     * @return 更新的記錄數
     */
    suspend fun updateVideoUrl(testType: String, s3VideoUrl: String): Int {
        Log.d(TAG, "updateVideoUrl: testType=$testType, s3VideoUrl=$s3VideoUrl")
        
        // 找出最新一筆 s3VideoUrl 為 "uploading" 且 testType 匹配的記錄
        val result = testResultDao.getLatestUploadingResult(testType)
        
        if (result != null) {
            Log.d(TAG, "找到待更新的記錄: id=${result.id}, testType=${result.testType}")
            testResultDao.updateS3VideoUrl(result.id, s3VideoUrl)
            Log.d(TAG, "✓ 已更新 video_url")
            return 1
        } else {
            Log.w(TAG, "找不到 testType=$testType 且 s3VideoUrl=uploading 的記錄")
            return 0
        }
    }
    
    // ============== SPPB 計算 ==============
    
    /**
     * 計算受測者的 SPPB 總分
     * SPPB = 椅子坐站 + 步行速度 + 平衡測試（三項）
     */
    suspend fun calculateSPPBScore(subjectUlid: String): Int {
        val chairStand = testResultDao.getLatestResult(subjectUlid, "sit_stand")
        val walkSpeed = testResultDao.getLatestResult(subjectUlid, "walk_speed")
        val balanceFoot = testResultDao.getLatestResult(subjectUlid, "balance_foot")
        val balanceHalf = testResultDao.getLatestResult(subjectUlid, "balance_half_foot")
        val balanceHeel = testResultDao.getLatestResult(subjectUlid, "balance_heel_toe")
        
        val chairScore = chairStand?.score ?: 0
        val walkScore = walkSpeed?.score ?: 0
        val balanceScore = (balanceFoot?.score ?: 0) + 
                          (balanceHalf?.score ?: 0) + 
                          (balanceHeel?.score ?: 0)
        
        return chairScore + walkScore + balanceScore.coerceAtMost(4) // 平衡測試最高 4 分
    }
    
    /**
     * 根據 SPPB 分數判斷風險等級
     */
    fun getRiskLevel(sppbScore: Int): String {
        return when {
            sppbScore >= 10 -> "low"
            sppbScore >= 7 -> "medium"
            else -> "high"
        }
    }
    
    // ============== 測試會話 ==============
    
    /**
     * 創建測試會話
     */
    suspend fun createSession(
        subjectUlid: String,
        subjectName: String,
        sessionId: String,
        deviceId: String
    ): Long {
        val entity = TestSessionEntity(
            subjectUlid = subjectUlid,
            subjectName = subjectName,
            sessionId = sessionId,
            deviceId = deviceId,
            testDate = dateFormat.format(Date())
        )
        return testSessionDao.insert(entity)
    }
    
    /**
     * 更新會話 SPPB 分數
     */
    suspend fun updateSessionScore(sessionId: String) {
        val session = testSessionDao.getSessionById(sessionId) ?: return
        val sppbScore = calculateSPPBScore(session.subjectUlid)
        val riskLevel = getRiskLevel(sppbScore)
        
        testSessionDao.update(
            session.copy(
                sppbScore = sppbScore,
                riskLevel = riskLevel,
                updatedAt = System.currentTimeMillis()
            )
        )
    }
    
    fun getAllSessions(): Flow<List<TestSessionEntity>> {
        return testSessionDao.getAllSessions()
    }
    
    fun getSessionsBySubject(subjectUlid: String): Flow<List<TestSessionEntity>> {
        return testSessionDao.getSessionsBySubject(subjectUlid)
    }
    
    // ============== 受測者緩存 ==============
    
    suspend fun saveSubject(subject: SubjectEntity) {
        subjectDao.insert(subject)
    }
    
    suspend fun getSubject(ulid: String): SubjectEntity? {
        return subjectDao.getSubjectById(ulid)
    }
    
    fun getAllSubjects(): Flow<List<SubjectEntity>> {
        return subjectDao.getAllSubjects()
    }
    
    // ============== 數據匯出 ==============
    
    /**
     * 獲取所有測試結果（用於匯出）
     */
    suspend fun exportAllResults(): List<TestResultEntity> {
        var results = emptyList<TestResultEntity>()
        testResultDao.getAllResults().collect { results = it }
        return results
    }
    
    /**
     * 獲取測試結果統計
     */
    suspend fun getStatistics(): Map<String, Any> {
        return mapOf(
            "totalResults" to testResultDao.getResultCount(),
            "testedSubjects" to testResultDao.getAllTestedSubjectIds().size,
            "testDates" to testResultDao.getAllTestDates().size
        )
    }
    
    // ============== 清理 ==============
    
    suspend fun clearAllData() {
        testResultDao.deleteAll()
        testSessionDao.deleteAll()
        subjectDao.deleteAll()
    }
}
