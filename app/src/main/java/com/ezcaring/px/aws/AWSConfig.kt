package com.ezcaring.px.aws

import android.util.Base64
import com.ezcaring.px.BuildConfig

/**
 * AWS 憑證配置
 * 
 * 敏感資訊從 BuildConfig 讀取（來源：local.properties）
 */
object AWSConfig {
    
    // ============== AWS IoT Core (MQTT) ==============
    
    const val IOT_ENDPOINT = "a2ayumhjq0g3lh-ats.iot.ap-northeast-1.amazonaws.com"
    
    val IOT_CLIENT_ID = "android-app-${System.currentTimeMillis()}"
    
    /**
     * IoT 證書 - 從 BuildConfig 解碼
     */
    val IOT_CERTIFICATE: String by lazy {
        try {
            String(Base64.decode(BuildConfig.IOT_CERTIFICATE_BASE64, Base64.DEFAULT))
        } catch (e: Exception) {
            ""
        }
    }
    
    /**
     * IoT 私鑰 - 從 BuildConfig 解碼
     */
    val IOT_PRIVATE_KEY: String by lazy {
        try {
            String(Base64.decode(BuildConfig.IOT_PRIVATE_KEY_BASE64, Base64.DEFAULT))
        } catch (e: Exception) {
            ""
        }
    }
    
    /**
     * AWS Root CA (Amazon Root CA 1) - 這個是公開的，可以硬編碼
     */
    val IOT_ROOT_CA = """
-----BEGIN CERTIFICATE-----
MIIDQTCCAimgAwIBAgITBmyfz5m/jAo54vB4ikPmljZbyjANBgkqhkiG9w0BAQsF
ADA5MQswCQYDVQQGEwJVUzEPMA0GA1UEChMGQW1hem9uMRkwFwYDVQQDExBBbWF6
b24gUm9vdCBDQSAxMB4XDTE1MDUyNjAwMDAwMFoXDTM4MDExNzAwMDAwMFowOTEL
MAkGA1UEBhMCVVMxDzANBgNVBAoTBkFtYXpvbjEZMBcGA1UEAxMQQW1hem9uIFJv
b3QgQ0EgMTCCASIwDQYJKoZIhvcNAQEBBQADggEPADCCAQoCggEBALJ4gHHKeNXj
ca9HgFB0fW7Y14h29Jlo91ghYPl0hAEvrAIthtOgQ3pOsqTQNroBvo3bSMgHFzZM
9O6II8c+6zf1tRn4SWiw3te5djgdYZ6k/oI2peVKVuRF4fn9tBb6dNqcmzU5L/qw
IFAGbHrQgLKm+a/sRxmPUDgH3KKHOVj4utWp+UhnMJbulHheb4mjUcAwhmahRWa6
VOujw5H5SNz/0egwLX0tdHA114gk957EWW67c4cX8jJGKLhD+rcdqsq08p8kDi1L
93FcXmn/6pUCyziKrlA4b9v7LWIbxcceVOF34GfID5yHI9Y/QCB/IIDEgEw+OyQm
jgSubJrIqg0CAwEAAaNCMEAwDwYDVR0TAQH/BAUwAwEB/zAOBgNVHQ8BAf8EBAMC
AYYwHQYDVR0OBBYEFIQYzIU07LwMlJQuCFmcx7IQTgoIMA0GCSqGSIb3DQEBCwUA
A4IBAQCY8jdaQZChGsV2USggNiMOruYou6r4lK5IpDB/G/wkjUu0yKGX9rbxenDI
U5PMCCjjmCXPI6T53iHTfIUJrU6adTrCC2qJeHZERxhlbI1Bjjt/msv0tadQ1wUs
N+gDS63pYaACbvXy8MWy7Vu33PqUXHeeE6V/Uq2V8viTO96LXFvKWlJbYK8U90vv
o/ufQJVtMVT8QtPHRh8jrdkPSHCa2XV4cdFyQzR1bldZwgJcJmApzyMZFo6IQ6XU
5MsI+yMRQ+hDKXJioaldXgjUkK642M4UwtBV8ob2xJNDd2ZhwLnoQdeXeGADbkpy
rqXRfboQnoZsG4q5WTP468SQvvG5
-----END CERTIFICATE-----
    """.trimIndent()
    
    // ============== AWS KVS WebRTC ==============
    
    const val KVS_REGION = "ap-northeast-1"
    const val KVS_CHANNEL_NAME = "px-device-001-webrtc"
    const val KVS_CHANNEL_ARN = ""
    
    /**
     * AWS Access Key - 從 BuildConfig 讀取
     */
    val AWS_ACCESS_KEY_ID: String
        get() = BuildConfig.AWS_ACCESS_KEY_ID
    
    /**
     * AWS Secret Key - 從 BuildConfig 讀取
     */
    val AWS_SECRET_ACCESS_KEY: String
        get() = BuildConfig.AWS_SECRET_ACCESS_KEY
    
    const val AWS_SESSION_TOKEN = ""
    
    // ============== MQTT Topics ==============
    
    const val DEVICE_THING_NAME = "px-device-001"
    private const val TOPIC_PREFIX = "px"
    
    object TestType {
        const val SIT_STAND = "sit_stand"
        const val WALK_SPEED = "walk_speed"
        const val BALANCE_FOOT = "balance_foot"
        const val BALANCE_HALF = "balance_half_foot"
        const val BALANCE_HEEL = "balance_heel_toe"
        const val ONE_LEG_STAND = "one_leg_stand"
        const val FUNCTIONAL_REACH = "functional_reach"
        const val GAIT = "gait/standing"
    }
    
    object Action {
        const val ENTER = "enter"
        const val START = "start"
        const val STOP = "stop"
        const val STREAM_OFF = "stream_off"
        const val EXIT = "exit"
    }
    
    object StreamMode {
        const val WEBRTC = "webrtc"
        const val HLS = "hls"
        const val DUAL = "webrtc+hls"
    }
    
    fun getCommandTopic(
        deviceId: String = DEVICE_THING_NAME,
        testType: String = TestType.SIT_STAND,
        action: String
    ): String = "$TOPIC_PREFIX/$deviceId/$testType/$action"
    
    fun getStatusTopic(deviceId: String = DEVICE_THING_NAME): String = 
        "$TOPIC_PREFIX/$deviceId/status/#"
    
    fun getHeartbeatTopic(deviceId: String = DEVICE_THING_NAME): String = 
        "$TOPIC_PREFIX/$deviceId/heartbeat"
    
    fun getDeviceWildcardTopic(deviceId: String = DEVICE_THING_NAME): String =
        "$TOPIC_PREFIX/$deviceId/#"
    
    // ============== 驗證 ==============
    
    fun isIoTConfigured(): Boolean {
        return IOT_ENDPOINT.isNotEmpty() &&
               IOT_CERTIFICATE.contains("-----BEGIN CERTIFICATE-----") &&
               IOT_PRIVATE_KEY.contains("-----BEGIN")
    }
    
    fun isKVSConfigured(): Boolean {
        return KVS_CHANNEL_NAME.isNotEmpty() &&
               AWS_ACCESS_KEY_ID.isNotEmpty() &&
               AWS_SECRET_ACCESS_KEY.isNotEmpty()
    }
    
    fun isFullyConfigured(): Boolean = isIoTConfigured() && isKVSConfigured()
}
