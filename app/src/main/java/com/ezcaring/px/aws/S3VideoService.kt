package com.ezcaring.px.aws

import android.util.Log

/**
 * S3 影片服務
 * S3 URL 可以直接播放，不需要像 KVS HLS 那樣需要獲取 Session URL
 */
object S3VideoService {
    
    private const val TAG = "S3VideoService"
    
    /**
     * S3 影片資訊
     */
    data class S3VideoInfo(
        val bucket: String,
        val key: String,
        val region: String,
        val videoUrl: String
    )
    
    /**
     * 從 MQTT 訊息解析 S3 影片資訊
     */
    fun parseS3VideoInfo(recording: Map<String, Any?>?): S3VideoInfo? {
        if (recording == null) return null
        
        val available = recording["available"] as? Boolean ?: false
        if (!available) return null
        
        val videoUrl = recording["s3_video_url"] as? String
        if (videoUrl.isNullOrEmpty()) return null
        
        // 從 URL 解析 bucket 和 key
        // 格式: https://{bucket}.s3.{region}.amazonaws.com/{key}
        val bucket = extractBucketFromUrl(videoUrl)
        val key = extractKeyFromUrl(videoUrl)
        val region = extractRegionFromUrl(videoUrl) ?: AWSConfig.KVS_REGION
        
        return S3VideoInfo(
            bucket = bucket ?: "ezcaring-px-videos",
            key = key ?: "",
            region = region,
            videoUrl = videoUrl
        )
    }
    
    /**
     * 驗證 S3 URL 是否可用
     * 簡單的格式檢查，實際播放時會由 ExoPlayer 處理錯誤
     */
    fun isValidS3Url(url: String?): Boolean {
        if (url.isNullOrEmpty()) return false
        return url.startsWith("https://") && 
               (url.contains(".s3.") || url.contains("s3.amazonaws.com"))
    }
    
    /**
     * 構建 S3 URL
     */
    fun buildS3Url(bucket: String, key: String, region: String = AWSConfig.KVS_REGION): String {
        return "https://$bucket.s3.$region.amazonaws.com/$key"
    }
    
    private fun extractBucketFromUrl(url: String): String? {
        return try {
            // https://{bucket}.s3.{region}.amazonaws.com/{key}
            val regex = Regex("https://([^.]+)\\.s3\\.")
            regex.find(url)?.groupValues?.get(1)
        } catch (e: Exception) {
            Log.e(TAG, "解析 bucket 失敗: ${e.message}")
            null
        }
    }
    
    private fun extractKeyFromUrl(url: String): String? {
        return try {
            // https://{bucket}.s3.{region}.amazonaws.com/{key}
            val regex = Regex("amazonaws\\.com/(.+)$")
            regex.find(url)?.groupValues?.get(1)
        } catch (e: Exception) {
            Log.e(TAG, "解析 key 失敗: ${e.message}")
            null
        }
    }
    
    private fun extractRegionFromUrl(url: String): String? {
        return try {
            // https://{bucket}.s3.{region}.amazonaws.com/{key}
            val regex = Regex("\\.s3\\.([^.]+)\\.amazonaws\\.com")
            regex.find(url)?.groupValues?.get(1)
        } catch (e: Exception) {
            Log.e(TAG, "解析 region 失敗: ${e.message}")
            null
        }
    }
}
