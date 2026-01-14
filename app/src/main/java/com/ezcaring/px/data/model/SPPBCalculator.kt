package com.ezcaring.px.data.model

import java.text.SimpleDateFormat
import java.util.*

/**
 * SPPB (Short Physical Performance Battery) 計算器
 * 
 * SPPB 總分 = 椅子站立測試 + 步行速度測試 + 平衡測試 (最高12分)
 * 
 * v13 更新：支援使用 HLS 錄影時長計算分數
 */
object SPPBCalculator {
    
    /**
     * 從 HLS 錄影時間計算實際錄影時長（秒）
     * 
     * 注意：此方法僅用於 HLS 回放時計算影片長度，
     * SPPB 分數計算應使用 Jetson 回傳的 duration
     * 
     * @param startTime 錄影開始時間 (ISO 格式)
     * @param endTime 錄影結束時間 (ISO 格式)
     * @return 時長（秒），如果無法計算則返回 null
     */
    fun calculateHlsDuration(startTime: String?, endTime: String?): Double? {
        if (startTime.isNullOrEmpty() || endTime.isNullOrEmpty()) {
            return null
        }
        
        try {
            // 嘗試多種時間格式
            val formats = listOf(
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US),
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US),
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US),
                SimpleDateFormat("yyyy~MM~dd'T'HH_mm_ss.SSS'Z'", Locale.US),  // URL encoded
                SimpleDateFormat("yyyy~MM~dd'T'HH_mm_ss'Z'", Locale.US)       // URL encoded
            )
            
            var start: Date? = null
            var end: Date? = null
            
            for (format in formats) {
                format.timeZone = TimeZone.getTimeZone("UTC")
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
            android.util.Log.e("SPPBCalculator", "計算 HLS 時長失敗: ${e.message}")
        }
        
        return null
    }
    
    /**
     * 取得有效時長（已棄用）
     * 
     * 注意：SPPB 分數計算現在直接使用 Jetson 回傳的 duration，
     * 此方法保留供未來可能的 HLS 回放時間計算使用
     */
    @Deprecated("SPPB 分數計算應直接使用 resultValue")
    fun getEffectiveDuration(
        resultValue: Double?,
        recordingStartTime: String?,
        recordingEndTime: String?
    ): Double? {
        // 優先使用 HLS 時長
        val hlsDuration = calculateHlsDuration(recordingStartTime, recordingEndTime)
        if (hlsDuration != null && hlsDuration > 0) {
            android.util.Log.d("SPPBCalculator", "使用 HLS 時長: $hlsDuration 秒")
            return hlsDuration
        }
        
        // Fallback 到 resultValue
        if (resultValue != null && resultValue > 0) {
            android.util.Log.d("SPPBCalculator", "使用 resultValue: $resultValue")
            return resultValue
        }
        
        return null
    }
    
    /**
     * 計算椅子站立測試分數 (0-4分)
     * @param seconds 完成5次坐站的時間（秒）
     * @param completed 是否完成測試
     */
    fun calculateChairStandScore(seconds: Double?, completed: Boolean = true): Int {
        if (!completed || seconds == null) return 0
        return when {
            seconds < 11.0 -> 4
            seconds < 14.0 -> 3  // 11-13.9秒
            seconds < 17.0 -> 2  // 14-16.9秒 (文件寫14-17秒)
            seconds <= 60.0 -> 1 // 17-60秒 (文件寫17.9-60秒，這裡用17)
            else -> 0
        }
    }
    
    /**
     * 計算步行速度測試分數 (0-4分)
     * @param seconds 完成4米步行的時間（秒）
     * @param completed 是否完成測試
     */
    fun calculateWalkingSpeedScore(seconds: Double?, completed: Boolean = true): Int {
        if (!completed || seconds == null) return 0
        return when {
            seconds < 5.0 -> 4
            seconds <= 6.20 -> 3  // 5-6.20秒
            seconds <= 9.0 -> 2   // 6.21-9秒
            else -> 1             // >9秒
        }
    }
    
    /**
     * 計算步行速度 (m/s)
     * @param seconds 完成4米步行的時間（秒）
     */
    fun calculateWalkingSpeedMps(seconds: Double?): Double? {
        if (seconds == null || seconds <= 0) return null
        return 4.0 / seconds
    }
    
    /**
     * 計算平衡測試-雙腳並排站立分數 (0-1分)
     * @param seconds 維持時間（秒）
     */
    fun calculateBalanceParallelScore(seconds: Double?): Int {
        if (seconds == null) return 0
        return if (seconds >= 10.0) 1 else 0
    }
    
    /**
     * 計算平衡測試-半腳並排站立分數 (0-1分)
     * @param seconds 維持時間（秒）
     */
    fun calculateBalanceSemiTandemScore(seconds: Double?): Int {
        if (seconds == null) return 0
        return if (seconds >= 10.0) 1 else 0
    }
    
    /**
     * 計算平衡測試-足跟對足尖站立分數 (0-2分)
     * @param seconds 維持時間（秒）
     */
    fun calculateBalanceFullTandemScore(seconds: Double?): Int {
        if (seconds == null) return 0
        return when {
            seconds > 10.0 -> 2
            seconds >= 3.0 -> 1  // 3-10秒
            else -> 0
        }
    }
    
    /**
     * 計算平衡測試總分 (0-4分)
     */
    fun calculateBalanceTotalScore(
        parallelSeconds: Double?,
        semiTandemSeconds: Double?,
        fullTandemSeconds: Double?
    ): Int {
        return calculateBalanceParallelScore(parallelSeconds) +
               calculateBalanceSemiTandemScore(semiTandemSeconds) +
               calculateBalanceFullTandemScore(fullTandemSeconds)
    }
    
    /**
     * 計算 SPPB 總分 (0-12分)
     */
    fun calculateSPPBScore(
        chairStandSeconds: Double?,
        walkingSeconds: Double?,
        balanceParallelSeconds: Double?,
        balanceSemiTandemSeconds: Double?,
        balanceFullTandemSeconds: Double?,
        chairStandCompleted: Boolean = true,
        walkingCompleted: Boolean = true
    ): Int {
        val chairStandScore = calculateChairStandScore(chairStandSeconds, chairStandCompleted)
        val walkingScore = calculateWalkingSpeedScore(walkingSeconds, walkingCompleted)
        val balanceScore = calculateBalanceTotalScore(
            balanceParallelSeconds,
            balanceSemiTandemSeconds,
            balanceFullTandemSeconds
        )
        return chairStandScore + walkingScore + balanceScore
    }
    
    /**
     * 計算單腳站立測試分數 (0-1分)
     * @param seconds 維持時間（秒）
     * @param isMale 是否為男性
     */
    fun calculateOneLegStandScore(seconds: Double?, isMale: Boolean): Int {
        if (seconds == null) return 0
        val threshold = if (isMale) 15.0 else 9.0
        return if (seconds >= threshold) 1 else 0
    }
    
    /**
     * 計算功能性伸取測試分數 (0-1分)
     * @param cm 伸取距離（公分）
     * @param age 年齡
     * @param isMale 是否為男性
     */
    fun calculateFunctionalReachScore(cm: Double?, age: Int, isMale: Boolean): Int {
        if (cm == null) return 0
        
        val threshold = when {
            age in 40..69 -> if (isMale) 32.0 else 29.0
            age in 70..87 -> if (isMale) 29.0 else 18.0
            age > 87 -> if (isMale) 29.0 else 18.0  // 使用70-87的標準
            else -> if (isMale) 32.0 else 29.0      // 使用40-69的標準
        }
        
        return if (cm >= threshold) 1 else 0
    }
    
    /**
     * 檢查握力是否達標
     * @param gripStrength 握力（kg）
     * @param isMale 是否為男性
     */
    fun isGripStrengthNormal(gripStrength: Double?, isMale: Boolean): Boolean {
        if (gripStrength == null) return false
        val threshold = if (isMale) 28.0 else 18.0
        return gripStrength >= threshold
    }
    
    /**
     * 檢查步行速度是否達標 (>= 0.8 m/s)
     */
    fun isWalkingSpeedNormal(walkingSpeedMps: Double?): Boolean {
        if (walkingSpeedMps == null) return false
        return walkingSpeedMps >= 0.8
    }
    
    /**
     * 檢查 SPPB 是否達標 (> 9)
     */
    fun isSPPBNormal(sppbScore: Int): Boolean {
        return sppbScore > 9
    }
}

/**
 * 風險等級
 */
enum class SarcopeniaRiskLevel(
    val displayText: String,
    val shortText: String,
    val description: String
) {
    LOW(
        displayText = "低風險",
        shortText = "低風險",
        description = "肌肉力量正常，步行速度和SPPB皆達標"
    ),
    MEDIUM(
        displayText = "中風險", 
        shortText = "中風險",
        description = "肌肉力量不足，但步行速度或SPPB其中一項達標"
    ),
    HIGH(
        displayText = "高風險",
        shortText = "高風險", 
        description = "肌肉力量不足，步行速度和SPPB皆不達標"
    ),
    ATYPICAL(
        displayText = "非典型",
        shortText = "非典型",
        description = "肌肉力量正常，但步行速度或SPPB不達標，可能有其他病症風險"
    ),
    INCOMPLETE(
        displayText = "資料不齊全",
        shortText = "待完成",
        description = "測試資料不完整，無法進行風險評估"
    );
}

/**
 * 風險等級計算器
 */
object RiskLevelCalculator {
    
    /**
     * 計算肌少症風險等級
     * 
     * @param gripStrength 握力（kg），null 表示未測試
     * @param walkingSpeedMps 步行速度（m/s），null 表示未測試
     * @param sppbScore SPPB 分數，null 表示未測試
     * @param isMale 是否為男性
     */
    fun calculateRiskLevel(
        gripStrength: Double?,
        walkingSpeedMps: Double?,
        sppbScore: Int?,
        isMale: Boolean
    ): SarcopeniaRiskLevel {
        // 檢查資料是否齊全
        if (gripStrength == null || walkingSpeedMps == null || sppbScore == null) {
            return SarcopeniaRiskLevel.INCOMPLETE
        }
        
        val gripNormal = SPPBCalculator.isGripStrengthNormal(gripStrength, isMale)
        val walkingNormal = SPPBCalculator.isWalkingSpeedNormal(walkingSpeedMps)
        val sppbNormal = SPPBCalculator.isSPPBNormal(sppbScore)
        
        return when {
            // 低風險：握力達標 AND 步行速度達標 AND SPPB達標
            gripNormal && walkingNormal && sppbNormal -> SarcopeniaRiskLevel.LOW
            
            // 高風險：握力不達標 AND 步行速度不達標 AND SPPB不達標
            !gripNormal && !walkingNormal && !sppbNormal -> SarcopeniaRiskLevel.HIGH
            
            // 非典型：握力達標 BUT (步行速度不達標 OR SPPB不達標)
            gripNormal && (!walkingNormal || !sppbNormal) -> SarcopeniaRiskLevel.ATYPICAL
            
            // 中風險：握力不達標 AND (步行速度達標 OR SPPB達標 - 至少一項達標)
            !gripNormal -> SarcopeniaRiskLevel.MEDIUM
            
            else -> SarcopeniaRiskLevel.INCOMPLETE
        }
    }
    
    /**
     * 簡化版風險計算（只用 SPPB 和握力）
     * 用於沒有精確步行速度時
     */
    fun calculateRiskLevelSimple(
        gripStrength: Double?,
        sppbScore: Int?,
        isMale: Boolean
    ): SarcopeniaRiskLevel {
        if (gripStrength == null || sppbScore == null) {
            return SarcopeniaRiskLevel.INCOMPLETE
        }
        
        val gripNormal = SPPBCalculator.isGripStrengthNormal(gripStrength, isMale)
        val sppbNormal = SPPBCalculator.isSPPBNormal(sppbScore)
        
        return when {
            gripNormal && sppbNormal -> SarcopeniaRiskLevel.LOW
            !gripNormal && !sppbNormal -> SarcopeniaRiskLevel.HIGH
            gripNormal && !sppbNormal -> SarcopeniaRiskLevel.ATYPICAL
            !gripNormal && sppbNormal -> SarcopeniaRiskLevel.MEDIUM
            else -> SarcopeniaRiskLevel.INCOMPLETE
        }
    }
}

/**
 * 測試總覽數據
 */
data class TestSummaryData(
    val sessionId: String,
    val testDate: String,
    val sppbScore: Int?,
    val gripStrength: Double?,
    val calfCircumference: Double?,
    val walkingSpeedMps: Double?,
    val riskLevel: SarcopeniaRiskLevel,
    
    // 各項測試的最佳成績
    val bestChairStandTime: Double? = null,
    val bestWalkingTime: Double? = null,
    val bestBalanceParallelTime: Double? = null,
    val bestBalanceSemiTandemTime: Double? = null,
    val bestBalanceFullTandemTime: Double? = null,
    val bestOneLegStandTime: Double? = null,
    val bestFunctionalReachDistance: Double? = null,
    
    // 各項分數
    val chairStandScore: Int? = null,
    val walkingScore: Int? = null,
    val balanceScore: Int? = null,
    val oneLegStandScore: Int? = null,
    val functionalReachScore: Int? = null,
    
    // 是否有測試結果
    val hasChairStand: Boolean = false,
    val hasWalking: Boolean = false,
    val hasBalanceParallel: Boolean = false,
    val hasBalanceSemiTandem: Boolean = false,
    val hasBalanceFullTandem: Boolean = false,
    val hasOneLegStand: Boolean = false,
    val hasFunctionalReach: Boolean = false,
    val hasGaitAnalysis: Boolean = false
) {
    /**
     * 檢查 SPPB 三項測試是否完整
     */
    val isSPPBComplete: Boolean
        get() = hasChairStand && hasWalking && 
                (hasBalanceParallel || hasBalanceSemiTandem || hasBalanceFullTandem)
    
    /**
     * 檢查是否可以計算風險等級
     */
    val canCalculateRisk: Boolean
        get() = sppbScore != null && gripStrength != null
}
