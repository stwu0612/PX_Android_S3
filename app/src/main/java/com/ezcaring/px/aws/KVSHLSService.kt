package com.ezcaring.px.aws

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * AWS KVS HLS 服務
 * 用於獲取 HLS 串流播放 URL
 */
object KVSHLSService {
    
    private const val TAG = "KVSHLSService"
    private const val SERVICE = "kinesisvideo"
    private const val ALGORITHM = "AWS4-HMAC-SHA256"
    
    /**
     * 獲取 HLS 播放 URL
     * 
     * @param streamName KVS Stream Name (例如: exam-1766481412883)
     * @param startTime 錄影開始時間 (ISO 8601 格式，可選)
     * @param endTime 錄影結束時間 (ISO 8601 格式，可選)
     * @return HLS URL 或 null
     */
    suspend fun getHLSStreamingSessionURL(
        streamName: String,
        startTime: String? = null,
        endTime: String? = null
    ): String? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "獲取 HLS URL for stream: $streamName")
            
            // Step 1: 獲取 Data Endpoint
            val dataEndpoint = getDataEndpoint(streamName, "GET_HLS_STREAMING_SESSION_URL")
            if (dataEndpoint == null) {
                Log.e(TAG, "無法獲取 Data Endpoint")
                return@withContext null
            }
            Log.d(TAG, "Data Endpoint: $dataEndpoint")
            
            // Step 2: 調用 GetHLSStreamingSessionURL
            val hlsUrl = callGetHLSStreamingSessionURL(dataEndpoint, streamName, startTime, endTime)
            Log.d(TAG, "HLS URL: $hlsUrl")
            
            hlsUrl
        } catch (e: Exception) {
            Log.e(TAG, "獲取 HLS URL 失敗: ${e.message}", e)
            null
        }
    }
    
    /**
     * 獲取 KVS Data Endpoint
     */
    private fun getDataEndpoint(streamName: String, apiName: String): String? {
        val region = AWSConfig.KVS_REGION
        val host = "kinesisvideo.$region.amazonaws.com"
        val endpoint = "https://$host"
        val uri = "/getDataEndpoint"
        
        val payload = JSONObject().apply {
            put("StreamName", streamName)
            put("APIName", apiName)
        }.toString()
        
        val headers = signRequest(
            method = "POST",
            service = SERVICE,
            host = host,
            region = region,
            uri = uri,
            payload = payload,
            contentType = "application/json"
        )
        
        val response = makeHttpRequest("$endpoint$uri", "POST", headers, payload)
        
        return try {
            val json = JSONObject(response)
            json.optString("DataEndpoint", null)
        } catch (e: Exception) {
            Log.e(TAG, "解析 DataEndpoint 失敗: ${e.message}")
            null
        }
    }

    /**
     * 獲取 LIVE HLS 播放 URL（即時預覽用）
     */
    suspend fun getLiveHLSStreamingSessionURL(
        streamName: String
    ): String? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "獲取 LIVE HLS URL for stream: $streamName")

            val dataEndpoint = getDataEndpoint(streamName, "GET_HLS_STREAMING_SESSION_URL")
            if (dataEndpoint == null) {
                Log.e(TAG, "無法獲取 Data Endpoint")
                return@withContext null
            }

            val url = URL(dataEndpoint)
            val host = url.host
            val region = AWSConfig.KVS_REGION
            val uri = "/getHLSStreamingSessionURL"

            val payload = JSONObject().apply {
                put("StreamName", streamName)
                put("PlaybackMode", "LIVE")
                put("ContainerFormat", "FRAGMENTED_MP4")
                put("DiscontinuityMode", "ALWAYS")
                put("DisplayFragmentTimestamp", "NEVER")
                put("Expires", 3600)
            }.toString()

            val headers = signRequest("POST", SERVICE, host, region, uri, payload, "application/json")
            val response = makeHttpRequest("$dataEndpoint$uri", "POST", headers, payload)

            JSONObject(response).optString("HLSStreamingSessionURL", null)
        } catch (e: Exception) {
            Log.e(TAG, "獲取 LIVE HLS URL 失敗: ${e.message}", e)
            null
        }
    }
    
    /**
     * 調用 GetHLSStreamingSessionURL API (LIVE 模式)
     */
    private fun callGetLiveHLSStreamingSessionURL(
        dataEndpoint: String,
        streamName: String
    ): String? {
        val url = URL(dataEndpoint)
        val host = url.host
        val region = AWSConfig.KVS_REGION
        val uri = "/getHLSStreamingSessionURL"
        
        // 構建請求 payload - LIVE 模式
        val payload = JSONObject().apply {
            put("StreamName", streamName)
            put("PlaybackMode", "LIVE")  // 即時串流模式
            
            // HLS 配置
            put("ContainerFormat", "FRAGMENTED_MP4")
            put("DiscontinuityMode", "ALWAYS")
            put("DisplayFragmentTimestamp", "NEVER")
            put("Expires", 3600) // URL 有效期 1 小時
        }.toString()
        
        val headers = signRequest(
            method = "POST",
            service = SERVICE,
            host = host,
            region = region,
            uri = uri,
            payload = payload,
            contentType = "application/json"
        )
        
        val response = makeHttpRequest("$dataEndpoint$uri", "POST", headers, payload)
        
        return try {
            val json = JSONObject(response)
            json.optString("HLSStreamingSessionURL", null)
        } catch (e: Exception) {
            Log.e(TAG, "解析 LIVE HLS URL 失敗: ${e.message}")
            null
        }
    }
    
    /**
     * 調用 GetHLSStreamingSessionURL API
     */
    private fun callGetHLSStreamingSessionURL(
        dataEndpoint: String,
        streamName: String,
        startTime: String?,
        endTime: String?
    ): String? {
        val url = URL(dataEndpoint)
        val host = url.host
        val region = AWSConfig.KVS_REGION
        val uri = "/getHLSStreamingSessionURL"
        
        // 構建請求 payload
        val payload = JSONObject().apply {
            put("StreamName", streamName)
            
            // 如果有時間範圍，使用 ON_DEMAND 模式播放錄影
            if (startTime != null && endTime != null) {
                put("PlaybackMode", "ON_DEMAND")
                put("HLSFragmentSelector", JSONObject().apply {
                    put("FragmentSelectorType", "SERVER_TIMESTAMP")
                    put("TimestampRange", JSONObject().apply {
                        put("StartTimestamp", parseISOTimestamp(startTime))
                        put("EndTimestamp", parseISOTimestamp(endTime))
                    })
                })
            } else {
                // 沒有時間範圍，嘗試播放最近的錄影
                put("PlaybackMode", "ON_DEMAND")
                put("HLSFragmentSelector", JSONObject().apply {
                    put("FragmentSelectorType", "SERVER_TIMESTAMP")
                    put("TimestampRange", JSONObject().apply {
                        // 播放最近 1 小時的錄影
                        val now = System.currentTimeMillis()
                        put("StartTimestamp", (now - 3600000) / 1000.0)
                        put("EndTimestamp", now / 1000.0)
                    })
                })
            }
            
            // HLS 配置
            put("ContainerFormat", "FRAGMENTED_MP4")
            put("DiscontinuityMode", "ALWAYS")
            put("DisplayFragmentTimestamp", "ALWAYS")
            put("Expires", 3600) // URL 有效期 1 小時
            put("MaxMediaPlaylistFragmentResults", 5000)
        }.toString()
        
        val headers = signRequest(
            method = "POST",
            service = SERVICE,
            host = host,
            region = region,
            uri = uri,
            payload = payload,
            contentType = "application/json"
        )
        
        val response = makeHttpRequest("$dataEndpoint$uri", "POST", headers, payload)
        
        return try {
            val json = JSONObject(response)
            json.optString("HLSStreamingSessionURL", null)
        } catch (e: Exception) {
            Log.e(TAG, "解析 HLS URL 失敗: ${e.message}")
            null
        }
    }
    
    /**
     * 解析 ISO 8601 時間戳為 Unix timestamp (秒)
     */
    private fun parseISOTimestamp(isoTime: String): Double {
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            format.timeZone = TimeZone.getTimeZone("UTC")
            val date = format.parse(isoTime)
            (date?.time ?: System.currentTimeMillis()) / 1000.0
        } catch (e: Exception) {
            System.currentTimeMillis() / 1000.0
        }
    }
    
    /**
     * AWS Signature Version 4 簽名
     */
    private fun signRequest(
        method: String,
        service: String,
        host: String,
        region: String,
        uri: String,
        payload: String,
        contentType: String
    ): Map<String, String> {
        val accessKey = AWSConfig.AWS_ACCESS_KEY_ID
        val secretKey = AWSConfig.AWS_SECRET_ACCESS_KEY
        
        val now = Date()
        val dateFormat = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US)
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")
        val amzDate = dateFormat.format(now)
        
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(now)
        
        // Create canonical request
        val payloadHash = sha256Hex(payload)
        val canonicalHeaders = "content-type:$contentType\n" +
                "host:$host\n" +
                "x-amz-date:$amzDate\n"
        val signedHeaders = "content-type;host;x-amz-date"
        
        val canonicalRequest = "$method\n$uri\n\n$canonicalHeaders\n$signedHeaders\n$payloadHash"
        
        // Create string to sign
        val credentialScope = "$dateStamp/$region/$service/aws4_request"
        val stringToSign = "$ALGORITHM\n$amzDate\n$credentialScope\n${sha256Hex(canonicalRequest)}"
        
        // Calculate signature
        val signingKey = getSignatureKey(secretKey, dateStamp, region, service)
        val signature = hmacSha256Hex(signingKey, stringToSign)
        
        // Create authorization header
        val authorizationHeader = "$ALGORITHM Credential=$accessKey/$credentialScope, " +
                "SignedHeaders=$signedHeaders, Signature=$signature"
        
        return mapOf(
            "Content-Type" to contentType,
            "Host" to host,
            "X-Amz-Date" to amzDate,
            "Authorization" to authorizationHeader
        )
    }
    
    private fun getSignatureKey(key: String, dateStamp: String, region: String, service: String): ByteArray {
        val kDate = hmacSha256("AWS4$key".toByteArray(), dateStamp)
        val kRegion = hmacSha256(kDate, region)
        val kService = hmacSha256(kRegion, service)
        return hmacSha256(kService, "aws4_request")
    }
    
    private fun hmacSha256(key: ByteArray, data: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data.toByteArray(Charsets.UTF_8))
    }
    
    private fun hmacSha256Hex(key: ByteArray, data: String): String {
        return hmacSha256(key, data).joinToString("") { "%02x".format(it) }
    }
    
    private fun sha256Hex(data: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(data.toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }
    
    /**
     * 發送 HTTP 請求
     */
    private fun makeHttpRequest(
        url: String,
        method: String,
        headers: Map<String, String>,
        body: String
    ): String {
        val connection = URL(url).openConnection() as java.net.HttpURLConnection
        
        try {
            connection.requestMethod = method
            connection.doOutput = true
            connection.doInput = true
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            
            headers.forEach { (key, value) ->
                connection.setRequestProperty(key, value)
            }
            
            connection.outputStream.use { os ->
                os.write(body.toByteArray(Charsets.UTF_8))
            }
            
            val responseCode = connection.responseCode
            Log.d(TAG, "HTTP Response: $responseCode for $url")
            
            val inputStream = if (responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            
            val response = inputStream.bufferedReader().use { it.readText() }
            
            if (responseCode !in 200..299) {
                Log.e(TAG, "HTTP Error $responseCode: $response")
            }
            
            return response
        } finally {
            connection.disconnect()
        }
    }
}
