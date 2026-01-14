package com.ezcaring.px.data.model

import java.util.UUID

// ============== 使用者相關 ==============

data class UserCredentials(
    val email: String,
    val password: String,
    val rememberMe: Boolean = false
)

data class ProfileResource(
    val ulid: String = "",
    val name: String,
    val email: String,
    val avatarUrl: String? = null
)

data class AuthToken(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long
)

// ============== 設備相關 ==============

data class DeviceResource(
    val ulid: String,
    val deviceId: String,
    val name: String,
    val deviceModelCode: DeviceModelCode,
    val isOnline: Boolean = false,
    val firmwareVersion: String? = null
) {
    val id: String get() = ulid
}

enum class DeviceModelCode(val code: String, val displayName: String) {
    EZLC_P11("EZLC-P1-1", "EZLC-P1-1"),
    EZLC_P2X1("EZLC-P2X-1", "EZLC-P2X-1"),
    EZB_P11("EZB-P1-1", "EZB-P1-1"),
    EZB_P21("EZB-P2-1", "EZB-P2-1"),
    PX("PX", "PX"),
    PX_AI("PX-AI", "PX-AI"),
    UNKNOWN("UNKNOWN", "Unknown");
    
    companion object {
        fun fromCode(code: String): DeviceModelCode {
            return entries.find { it.code.equals(code, ignoreCase = true) } ?: UNKNOWN
        }
    }
}

data class IsTestingDeviceResponse(
    val ulid: String,
    val deviceId: String,
    val name: String,
    val deviceModelCode: DeviceModelCode
)

// QR Code 結構（掃描裝置用）
data class BLEQRCode(
    val deviceModelCode: String,  // device_model_code
    val bleName: String,          // BLE 廣播名稱
    val version: String           // 版本
) {
    companion object {
        fun fromJson(json: String): BLEQRCode? {
            return try {
                val jsonObj = org.json.JSONObject(json)
                BLEQRCode(
                    deviceModelCode = jsonObj.getString("device_model_code"),
                    bleName = jsonObj.getString("bleName"),
                    version = jsonObj.optString("version", "1.0")
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

// 舊的 QRCode 保留相容
data class DeviceQRCode(
    val deviceId: String,
    val macAddress: String,
    val model: String?
)

// ============== 受測者相關 ==============

data class TestTakerResource(
    val ulid: String,
    val name: String,
    val genderType: String,
    val birthDate: String,
    val age: Int,
    val height: Double? = null,
    val weight: Double? = null,
    val photoUrl: String? = null,
    val testAssistants: List<TestAssistantInfo> = emptyList()
) {
    val id: String get() = ulid
    
    data class TestAssistantInfo(
        val name: String,
        val employeeIdNumber: String,
        val testDate: String
    )
}

data class TestAssistantResource(
    val ulid: String,
    val name: String,
    val employeeIdNumber: String,
    val isAssistingTesting: Boolean = false
) {
    val id: String get() = ulid
}

enum class Gender(val value: String, val displayName: String) {
    MALE("male", "男性"),
    FEMALE("female", "女性");
    
    companion object {
        fun fromValue(value: String): Gender? = entries.find { it.value == value }
    }
}

// ============== 生理量測 ==============

data class BiometricRecord(
    val ulid: String,
    val testTakerUlid: String,
    val height: Double?,
    val weight: Double?,
    val bloodPressureSystolic: Int?,
    val bloodPressureDiastolic: Int?,
    val heartRate: Int?,
    val recordDate: String
)

// ============== 測試相關 ==============

enum class ExamItem(
    val id: String,
    val title: String,
    val description: String
) {
    CHAIR_STAND("chair_stand", "椅子坐站測試", "測試下肢肌力"),
    WALKING_SPEED("walking_speed", "步行速度測試", "測量 4 公尺步行速度"),
    BALANCE("balance", "平衡測試", "站立平衡能力評估"),
    BALANCE_SEMI_TANDEM("balance_semi_tandem", "半前後腳站立", "半前後腳平衡測試"),
    BALANCE_FULL_TANDEM("balance_full_tandem", "前後腳站立", "前後腳平衡測試"),
    SINGLE_LEG_STAND("single_leg_stand", "單腳站立測試", "單腳平衡能力"),
    FUNCTIONAL_REACH("functional_reach", "功能性前伸測試", "前伸距離測量"),
    GAIT_ANALYSIS("gait_analysis", "步態分析", "步態與姿勢分析");
    
    fun getMetricTitle(): String = when (this) {
        CHAIR_STAND -> "總時間（秒）"
        WALKING_SPEED -> "4公尺步行速度"
        BALANCE -> "站立測試（秒）"
        BALANCE_SEMI_TANDEM -> "半前後腳站立（秒）"
        BALANCE_FULL_TANDEM -> "前後腳站立（秒）"
        SINGLE_LEG_STAND -> "單腳站立時間（秒）"
        FUNCTIONAL_REACH -> "前伸距離（公分）"
        GAIT_ANALYSIS -> "上半身傾斜角度"
    }
}

enum class BalanceSubtest(val id: String, val title: String) {
    STAND_FEET_SIDE_BY_SIDE("stand_feet_side_by_side", "雙腳併攏站立"),
    SEMI_TANDEM_STANCE("semi_tandem_stance", "半前後腳站立"),
    FULL_TANDEM_STANCE("full_tandem_stance", "前後腳站立")
}

enum class ExamExecutionMode {
    PREPARATION,
    RECORDING,
    COMPLETED
}

data class ExamExecutionData(
    val isCompleted: Boolean? = null,
    val mediaUrl: String? = null,
    val metricValue: Double? = null
)

data class ExamSession(
    val ulid: String,
    val testTakerUlid: String,
    val testAssistantUlid: String?,
    val startTime: String,
    val endTime: String?,
    val status: ExamSessionStatus,
    val results: Map<ExamItem, ExamExecutionData> = emptyMap()
)

enum class ExamSessionStatus {
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}

// ============== WebRTC 相關 ==============

data class WebRTCViewerConfig(
    val channelArn: String = "",
    val channelName: String = "",
    val region: String,
    val accessKeyId: String,
    val secretAccessKey: String,
    val sessionToken: String = "",
    val clientId: String = UUID.randomUUID().toString()
)

data class TestingUnitWebRTCResource(
    val channelArn: String?,
    val region: String?,
    val credentials: AWSCredentials?
) {
    fun isReady(): Boolean = 
        channelArn != null && 
        region != null && 
        credentials != null &&
        credentials.accessKeyId.isNotEmpty() &&
        credentials.secretAccessKey.isNotEmpty() &&
        credentials.sessionToken.isNotEmpty()
    
    fun toWebRTCConfig(clientId: String? = null): WebRTCViewerConfig? {
        if (!isReady()) return null
        return WebRTCViewerConfig(
            channelArn = channelArn!!,
            region = region!!,
            accessKeyId = credentials!!.accessKeyId,
            secretAccessKey = credentials.secretAccessKey,
            sessionToken = credentials.sessionToken,
            clientId = clientId ?: UUID.randomUUID().toString()
        )
    }
}

data class AWSCredentials(
    val accessKeyId: String,
    val secretAccessKey: String,
    val sessionToken: String
)

data class CompletionResult(
    val result: Double?
)

// ============== 測試單元 ==============

sealed class TestingUnit(val id: String) {
    data object ChairStand : TestingUnit("chair_stand")
    data object WalkingSpeed : TestingUnit("walking_speed")
    data object StandWithFeetSideBySide : TestingUnit("stand_feet_side_by_side")
    data object SemiTandemStance : TestingUnit("semi_tandem_stance")
    data object FullTandemStance : TestingUnit("full_tandem_stance")
    data object SingleLegStand : TestingUnit("single_leg_stand")
    data object FunctionalReach : TestingUnit("functional_reach")
    data object StandingPosture : TestingUnit("standing_posture")
}

fun ExamItem.toTestingUnit(subtest: BalanceSubtest? = null): TestingUnit = when (this) {
    ExamItem.CHAIR_STAND -> TestingUnit.ChairStand
    ExamItem.WALKING_SPEED -> TestingUnit.WalkingSpeed
    ExamItem.BALANCE -> when (subtest) {
        BalanceSubtest.STAND_FEET_SIDE_BY_SIDE -> TestingUnit.StandWithFeetSideBySide
        BalanceSubtest.SEMI_TANDEM_STANCE -> TestingUnit.SemiTandemStance
        BalanceSubtest.FULL_TANDEM_STANCE -> TestingUnit.FullTandemStance
        null -> TestingUnit.StandWithFeetSideBySide
    }
    ExamItem.BALANCE_SEMI_TANDEM -> TestingUnit.SemiTandemStance
    ExamItem.BALANCE_FULL_TANDEM -> TestingUnit.FullTandemStance
    ExamItem.SINGLE_LEG_STAND -> TestingUnit.SingleLegStand
    ExamItem.FUNCTIONAL_REACH -> TestingUnit.FunctionalReach
    ExamItem.GAIT_ANALYSIS -> TestingUnit.StandingPosture
}

// ============== 分頁相關 ==============

data class PagingState<T>(
    val list: List<T> = emptyList(),
    val currentPage: Int = 0,
    val hasMore: Boolean = true,
    val isLoading: Boolean = false,
    val error: String? = null
)

// ============== API 回應 ==============

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>()
    data object Loading : ApiResult<Nothing>()
}

// ============== 語言設定 ==============

enum class AppLanguage(val code: String, val displayName: String) {
    CHINESE_TRADITIONAL("zh-TW", "繁體中文"),
    ENGLISH("en", "English"),
    JAPANESE("ja", "日本語")
}
