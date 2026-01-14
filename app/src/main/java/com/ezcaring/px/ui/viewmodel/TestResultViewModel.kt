package com.ezcaring.px.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ezcaring.px.data.local.entity.TestResultEntity
import com.ezcaring.px.data.local.repository.TestResultRepository
import com.ezcaring.px.data.model.ExamItem
import com.ezcaring.px.data.model.Gender
import com.ezcaring.px.ui.screens.result.ExamResultData
import com.ezcaring.px.ui.screens.result.RiskLevel
import com.ezcaring.px.ui.screens.result.TestResultRecord
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * 測試結果 ViewModel
 */
class TestResultViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = TestResultRepository.getInstance(application)
    private val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
    
    // 搜索關鍵字
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    
    // 測試結果列表
    private val _testResults = MutableStateFlow<List<TestResultRecord>>(emptyList())
    val testResults: StateFlow<List<TestResultRecord>> = _testResults.asStateFlow()
    
    // 加載狀態
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    // 錯誤訊息
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    // 選中的記錄
    private val _selectedRecord = MutableStateFlow<TestResultRecord?>(null)
    val selectedRecord: StateFlow<TestResultRecord?> = _selectedRecord.asStateFlow()
    
    init {
        loadResults()
    }
    
    /**
     * 加載測試結果
     */
    fun loadResults() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.getRecentResults(100)
                    .map { entities -> groupAndConvertResults(entities) }
                    .collect { records ->
                        _testResults.value = records
                        _isLoading.value = false
                    }
            } catch (e: Exception) {
                _errorMessage.value = "加載失敗: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    /**
     * 搜索測試結果
     */
    fun search(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _isLoading.value = true
            try {
                if (query.isEmpty()) {
                    loadResults()
                } else {
                    repository.searchResults(query)
                        .map { entities -> groupAndConvertResults(entities) }
                        .collect { records ->
                            _testResults.value = records
                            _isLoading.value = false
                        }
                }
            } catch (e: Exception) {
                _errorMessage.value = "搜索失敗: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    /**
     * 選擇記錄查看詳情
     */
    fun selectRecord(record: TestResultRecord) {
        _selectedRecord.value = record
    }
    
    /**
     * 清除選中
     */
    fun clearSelection() {
        _selectedRecord.value = null
    }
    
    /**
     * 刪除測試結果
     */
    fun deleteResult(id: Long) {
        viewModelScope.launch {
            try {
                repository.deleteResult(id)
                loadResults()
            } catch (e: Exception) {
                _errorMessage.value = "刪除失敗: ${e.message}"
            }
        }
    }
    
    /**
     * 清除錯誤訊息
     */
    fun clearError() {
        _errorMessage.value = null
    }
    
    /**
     * 將 Entity 列表轉換為 UI 需要的 Record 格式
     * 按受測者分組
     */
    private fun groupAndConvertResults(entities: List<TestResultEntity>): List<TestResultRecord> {
        // 按 subjectUlid 分組
        val grouped = entities.groupBy { it.subjectUlid }
        
        return grouped.map { (subjectUlid, results) ->
            val firstResult = results.first()
            val latestDate = results.maxByOrNull { it.createdAt }?.testDate ?: firstResult.testDate
            
            // 建立各測試項目的結果 Map（支持多次測試）
            val examResults = mutableMapOf<ExamItem, MutableList<ExamResultData>>()
            
            results.sortedByDescending { it.createdAt }.forEach { entity ->
                val examItem = mapTestTypeToExamItem(entity.testType)
                if (examItem != null) {
                    val resultData = ExamResultData(
                        id = entity.id,
                        value = entity.resultValue,
                        score = entity.score,
                        unit = entity.unit,
                        s3VideoUrl = entity.s3VideoUrl,        // S3 URL（優先）
                        hlsUrl = entity.hlsStreamName,          // HLS（向後兼容）
                        thumbnailUrl = null,
                        duration = calculateDuration(entity),
                        testDate = entity.testDate.replace("-", "/"),
                        testTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                            .format(java.util.Date(entity.createdAt)),
                        createdAt = entity.createdAt,
                        recordingStartTime = entity.recordingStartTime,
                        recordingEndTime = entity.recordingEndTime
                    )
                    examResults.getOrPut(examItem) { mutableListOf() }.add(resultData)
                }
            }
            
            // 計算 SPPB 分數（使用每項最新結果）
            val sppbScore = calculateSPPBFromResults(examResults)
            
            TestResultRecord(
                ulid = subjectUlid,
                subjectName = firstResult.subjectName,
                subjectAge = firstResult.subjectAge,
                gender = if (firstResult.gender == "female") Gender.FEMALE else Gender.MALE,
                testDate = latestDate.replace("-", "/"),
                sppbScore = sppbScore,
                riskLevel = getRiskLevelFromScore(sppbScore),
                hasVideo = results.any { it.hlsStreamName != null },
                results = examResults
            )
        }.sortedByDescending { it.testDate }
    }
    
    /**
     * 測試類型映射到 ExamItem
     */
    private fun mapTestTypeToExamItem(testType: String): ExamItem? {
        return when (testType) {
            "sit_stand" -> ExamItem.CHAIR_STAND
            "walk_speed" -> ExamItem.WALKING_SPEED
            "balance_foot", "balance_half_foot", "balance_heel_toe" -> ExamItem.BALANCE
            "one_leg_stand" -> ExamItem.SINGLE_LEG_STAND
            "functional_reach" -> ExamItem.FUNCTIONAL_REACH
            "gait_standing", "gait" -> ExamItem.GAIT_ANALYSIS
            else -> null
        }
    }
    
    /**
     * 構建 HLS URL（需要從 AWS KVS 獲取，這裡先用 stream name）
     */
    private fun buildHlsUrl(entity: TestResultEntity): String? {
        // 實際實現需要調用 AWS KVS GetHLSStreamingSessionURL API
        // 這裡暫時返回 stream name 作為佔位
        return entity.hlsStreamName?.let { 
            // TODO: 實際調用 AWS API 獲取 HLS URL
            "hls://${it}" 
        }
    }
    
    /**
     * 計算錄影時長
     */
    private fun calculateDuration(entity: TestResultEntity): String? {
        if (entity.recordingStartTime == null || entity.recordingEndTime == null) {
            return null
        }
        
        try {
            val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
            val start = format.parse(entity.recordingStartTime)
            val end = format.parse(entity.recordingEndTime)
            
            if (start != null && end != null) {
                val durationMs = end.time - start.time
                val seconds = (durationMs / 1000) % 60
                val minutes = (durationMs / 1000) / 60
                return String.format("%02d:%02d", minutes, seconds)
            }
        } catch (e: Exception) {
            // ignore
        }
        
        return null
    }
    
    /**
     * 從結果計算 SPPB 分數（使用每項最新結果）
     */
    private fun calculateSPPBFromResults(results: Map<ExamItem, List<ExamResultData>>): Int {
        val chairScore = results[ExamItem.CHAIR_STAND]?.firstOrNull()?.score ?: 0
        val walkScore = results[ExamItem.WALKING_SPEED]?.firstOrNull()?.score ?: 0
        val balanceScore = results[ExamItem.BALANCE]?.firstOrNull()?.score ?: 0
        
        return chairScore + walkScore + balanceScore
    }
    
    /**
     * 根據 SPPB 分數獲取風險等級
     */
    private fun getRiskLevelFromScore(score: Int?): RiskLevel {
        return when {
            score == null -> RiskLevel.MEDIUM
            score >= 10 -> RiskLevel.LOW
            score >= 7 -> RiskLevel.MEDIUM
            else -> RiskLevel.HIGH
        }
    }
}
