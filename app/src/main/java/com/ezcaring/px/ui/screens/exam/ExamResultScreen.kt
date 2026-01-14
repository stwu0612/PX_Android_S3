package com.ezcaring.px.ui.screens.exam

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ezcaring.px.data.model.*
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

/**
 * 測試結果頁面狀態
 */
data class ExamResultState(
    val examItem: ExamItem = ExamItem.CHAIR_STAND,
    val isCompleted: Boolean = true,  // true = 已完成, false = 無法完成
    val resultValue: Double? = null,
    val s3VideoUrl: String? = null,              // S3 影片 URL
    val hlsStreamName: String? = null,           // 向後兼容
    val recordingStartTime: String? = null,
    val recordingEndTime: String? = null,
    val subjectName: String? = null,
    val subjectAge: Int? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null
)

/**
 * 測試結果頁面
 * 顯示測試結果、HLS錄影回放、可選擇儲存/重新測試/離開
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamResultScreen(
    state: ExamResultState,
    onSaveClick: () -> Unit,
    onRetestClick: () -> Unit,
    onBackClick: () -> Unit,
    onConfirmLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var showLeaveDialog by remember { mutableStateOf(false) }
    
    // 離開確認對話框
    if (showLeaveDialog) {
        LeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onConfirmLeave()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
    
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = state.subjectName?.let { "$it - ${state.examItem.title}" } 
                    ?: state.examItem.title,
                onBackClick = { showLeaveDialog = true }
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 主要內容區
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(all = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 測試結果狀態卡片
                ResultStatusCard(
                    isCompleted = state.isCompleted,
                    isSaved = state.isSaved
                )
                
                // 影片回放卡片（優先使用 S3）
                VideoPlaybackCard(
                    s3VideoUrl = state.s3VideoUrl,
                    hlsStreamName = state.hlsStreamName,
                    startTime = state.recordingStartTime,
                    endTime = state.recordingEndTime,
                    examItem = state.examItem
                )
                
                // 測試結果數據卡片 (只在測試完成時顯示)
                if (state.isCompleted && state.resultValue != null) {
                    ResultDataCard(
                        examItem = state.examItem,
                        resultValue = state.resultValue
                    )
                }
            }
            
            // 底部按鈕區
            ActionButtonsSection(
                isCompleted = state.isCompleted,
                isSaving = state.isSaving,
                isSaved = state.isSaved,
                onSaveClick = onSaveClick,
                onRetestClick = {
                    showLeaveDialog = false
                    onRetestClick()
                },
                onLeaveClick = { showLeaveDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Grey50)
                    .padding(all = 16.dp)
            )
        }
    }
}

/**
 * 結果狀態卡片 - 顯示測試是否完成
 */
@Composable
private fun ResultStatusCard(
    isCompleted: Boolean,
    isSaved: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) Primary50 else Color(0xFFFFF3E0)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 狀態圖標
            Icon(
                imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.Cancel,
                contentDescription = null,
                tint = if (isCompleted) Primary600 else Color(0xFFFF9800),
                modifier = Modifier.size(32.dp)
            )
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "測試結果",
                    fontSize = 14.sp,
                    color = Grey500
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isCompleted) "已完成" else "無法完成",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) Primary700 else Color(0xFFE65100)
                    )
                    if (isSaved) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Primary100
                        ) {
                            Text(
                                text = "已儲存",
                                fontSize = 12.sp,
                                color = Primary700,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 影片回放卡片
 */
@Composable
private fun VideoPlaybackCard(
    s3VideoUrl: String? = null,
    hlsStreamName: String? = null,
    startTime: String? = null,
    endTime: String? = null,
    examItem: ExamItem,
    modifier: Modifier = Modifier
) {
    val hasVideo = !s3VideoUrl.isNullOrEmpty() || !hlsStreamName.isNullOrEmpty()
    
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(all = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "錄影回放",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Grey900
                )
                
                if (hasVideo) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Primary50
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                tint = Primary600,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "可播放",
                                fontSize = 12.sp,
                                color = Primary600
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // 影片播放器區域（優先使用 S3）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(size = 12.dp))
                    .background(Color.Black)
            ) {
                if (hasVideo) {
                    VideoPlayer(
                        s3VideoUrl = s3VideoUrl,
                        hlsStreamName = hlsStreamName,
                        startTime = startTime,
                        endTime = endTime,
                        autoPlay = false,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // 無影片狀態
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideocamOff,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "無錄影資料",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
            
            // HLS Stream 名稱（Debug 用，可選擇顯示）
            if (hlsStreamName != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Stream: $hlsStreamName",
                    fontSize = 10.sp,
                    color = Grey400
                )
            }
        }
    }
}

/**
 * 測試結果數據卡片 - 顯示原始數值、SPPB 分數和計分標準
 */
@Composable
private fun ResultDataCard(
    examItem: ExamItem,
    resultValue: Double,
    modifier: Modifier = Modifier
) {
    // 計算 SPPB 分數
    val score = when (examItem) {
        ExamItem.CHAIR_STAND -> SPPBCalculator.calculateChairStandScore(resultValue)
        ExamItem.WALKING_SPEED -> SPPBCalculator.calculateWalkingSpeedScore(resultValue)
        ExamItem.BALANCE -> SPPBCalculator.calculateBalanceParallelScore(resultValue)
        ExamItem.BALANCE_SEMI_TANDEM -> SPPBCalculator.calculateBalanceSemiTandemScore(resultValue)
        ExamItem.BALANCE_FULL_TANDEM -> SPPBCalculator.calculateBalanceFullTandemScore(resultValue)
        ExamItem.SINGLE_LEG_STAND -> 0 // 單腳站立需要性別資訊
        ExamItem.FUNCTIONAL_REACH -> 0 // 功能性伸取需要年齡和性別
        ExamItem.GAIT_ANALYSIS -> 0 // 步態分析無 SPPB 分數
    }
    
    // 取得計分標準說明
    val scoringCriteria = getScoringCriteria(examItem)
    val maxScore = getMaxScore(examItem)
    
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(all = 16.dp)) {
            Text(
                text = "測試數據",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Grey900
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Jetson 回傳的原始數值
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Grey50, RoundedCornerShape(size = 12.dp))
                    .padding(all = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Jetson 回傳數值",
                        fontSize = 12.sp,
                        color = Grey400
                    )
                    Text(
                        text = examItem.getMetricTitle(),
                        fontSize = 14.sp,
                        color = Grey500
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format("%.2f", resultValue),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Primary700
                    )
                }
                
                // 結果圖標
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(Primary100, RoundedCornerShape(size = 12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (examItem) {
                            ExamItem.CHAIR_STAND -> Icons.Default.EventSeat
                            ExamItem.WALKING_SPEED -> Icons.Default.DirectionsWalk
                            ExamItem.BALANCE, ExamItem.BALANCE_SEMI_TANDEM, ExamItem.BALANCE_FULL_TANDEM -> Icons.Default.Balance
                            ExamItem.SINGLE_LEG_STAND -> Icons.Default.Accessibility
                            ExamItem.FUNCTIONAL_REACH -> Icons.Default.OpenWith
                            ExamItem.GAIT_ANALYSIS -> Icons.Default.DirectionsRun
                        },
                        contentDescription = null,
                        tint = Primary600,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            
            // SPPB 分數（如果適用）
            if (maxScore > 0) {
                Spacer(modifier = Modifier.height(16.dp))
                
                // SPPB 分數顯示
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (score > 0) Primary50 else Color(0xFFFFF3E0),
                            RoundedCornerShape(size = 12.dp)
                        )
                        .padding(all = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SPPB 分數",
                            fontSize = 14.sp,
                            color = Grey500
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$score",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (score > 0) Primary700 else Color(0xFFE65100)
                            )
                            Text(
                                text = "/ $maxScore 分",
                                fontSize = 16.sp,
                                color = Grey500,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    
                    // 分數狀態
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (score > 0) Primary100 else Color(0xFFFFE0B2)
                    ) {
                        Text(
                            text = if (score > 0) "達標" else "未達標",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (score > 0) Primary700 else Color(0xFFE65100),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 計分標準說明
                Text(
                    text = "計分標準",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Grey700
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // 計分標準表格
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Grey50, RoundedCornerShape(size = 8.dp))
                        .padding(all = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scoringCriteria.forEach { (criteria, points) ->
                        val isCurrentScore = points == score
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isCurrentScore) {
                                        Modifier
                                            .background(Primary100, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    } else {
                                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    }
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = criteria,
                                fontSize = 13.sp,
                                color = if (isCurrentScore) Primary700 else Grey600,
                                fontWeight = if (isCurrentScore) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = "$points 分",
                                fontSize = 13.sp,
                                color = if (isCurrentScore) Primary700 else Grey600,
                                fontWeight = if (isCurrentScore) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                
                // 當前數值的計算說明
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Grey100
                ) {
                    Text(
                        text = getScoreExplanation(examItem, resultValue, score),
                        fontSize = 12.sp,
                        color = Grey600,
                        modifier = Modifier.padding(all = 12.dp)
                    )
                }
            }
        }
    }
}

/**
 * 取得計分標準
 */
private fun getScoringCriteria(examItem: ExamItem): List<Pair<String, Int>> {
    return when (examItem) {
        ExamItem.CHAIR_STAND -> listOf(
            "< 11 秒" to 4,
            "11 ~ 13.9 秒" to 3,
            "14 ~ 16.9 秒" to 2,
            "17 ~ 60 秒" to 1,
            "> 60 秒或無法完成" to 0
        )
        ExamItem.WALKING_SPEED -> listOf(
            "< 5 秒" to 4,
            "5 ~ 6.2 秒" to 3,
            "6.21 ~ 9 秒" to 2,
            "> 9 秒" to 1
        )
        ExamItem.BALANCE -> listOf(
            "≥ 10 秒" to 1,
            "< 10 秒" to 0
        )
        ExamItem.BALANCE_SEMI_TANDEM -> listOf(
            "≥ 10 秒" to 1,
            "< 10 秒" to 0
        )
        ExamItem.BALANCE_FULL_TANDEM -> listOf(
            "> 10 秒" to 2,
            "3 ~ 10 秒" to 1,
            "< 3 秒" to 0
        )
        else -> emptyList()
    }
}

/**
 * 取得最高分數
 */
private fun getMaxScore(examItem: ExamItem): Int {
    return when (examItem) {
        ExamItem.CHAIR_STAND -> 4
        ExamItem.WALKING_SPEED -> 4
        ExamItem.BALANCE -> 1
        ExamItem.BALANCE_SEMI_TANDEM -> 1
        ExamItem.BALANCE_FULL_TANDEM -> 2
        else -> 0
    }
}

/**
 * 取得分數計算說明
 */
private fun getScoreExplanation(examItem: ExamItem, resultValue: Double, score: Int): String {
    val formattedValue = String.format("%.2f", resultValue)
    return when (examItem) {
        ExamItem.CHAIR_STAND -> {
            val range = when (score) {
                4 -> "< 11 秒"
                3 -> "11 ~ 13.9 秒"
                2 -> "14 ~ 16.9 秒"
                1 -> "17 ~ 60 秒"
                else -> "> 60 秒"
            }
            "📊 計算說明：完成 5 次坐站時間 $formattedValue 秒，落在「$range」區間，得 $score 分"
        }
        ExamItem.WALKING_SPEED -> {
            val range = when (score) {
                4 -> "< 5 秒"
                3 -> "5 ~ 6.2 秒"
                2 -> "6.21 ~ 9 秒"
                else -> "> 9 秒"
            }
            "📊 計算說明：完成 4 公尺步行時間 $formattedValue 秒，落在「$range」區間，得 $score 分"
        }
        ExamItem.BALANCE -> {
            "📊 計算說明：雙腳並排站立 $formattedValue 秒，${if (score > 0) "≥ 10 秒達標" else "< 10 秒未達標"}，得 $score 分"
        }
        ExamItem.BALANCE_SEMI_TANDEM -> {
            "📊 計算說明：半前後腳站立 $formattedValue 秒，${if (score > 0) "≥ 10 秒達標" else "< 10 秒未達標"}，得 $score 分"
        }
        ExamItem.BALANCE_FULL_TANDEM -> {
            val desc = when (score) {
                2 -> "> 10 秒，滿分"
                1 -> "3 ~ 10 秒"
                else -> "< 3 秒"
            }
            "📊 計算說明：前後腳站立 $formattedValue 秒，$desc，得 $score 分"
        }
        else -> "📊 測試結果：$formattedValue"
    }
}

/**
 * 底部操作按鈕區
 */
@Composable
private fun ActionButtonsSection(
    isCompleted: Boolean,
    isSaving: Boolean,
    isSaved: Boolean,
    onSaveClick: () -> Unit,
    onRetestClick: () -> Unit,
    onLeaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 儲存按鈕
        if (!isSaved) {
            PrimaryButton(
                text = if (isSaving) "儲存中..." else "儲存結果",
                onClick = onSaveClick,
                enabled = !isSaving,
                leadingIcon = if (isSaving) null else Icons.Default.Save
            )
        }
        
        // 重新測試按鈕 (只在測試完成時顯示)
        if (isCompleted) {
            PrimaryButton(
                text = "重新測試",
                onClick = onRetestClick,
                leadingIcon = Icons.Default.Refresh,
                style = ButtonStyle.Outlined
            )
        }
        
        // 離開按鈕
        PrimaryButton(
            text = if (isSaved) "完成" else "離開",
            onClick = onLeaveClick,
            leadingIcon = if (isSaved) Icons.Default.Done else Icons.Default.ExitToApp,
            style = if (isSaved) ButtonStyle.Filled else ButtonStyle.Outlined
        )
    }
}

/**
 * 離開確認對話框
 */
@Composable
private fun LeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(size = 16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(all = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 警告圖標
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.size(48.dp)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 標題
                Text(
                    text = "確認要離開嗎？",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Grey900
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // 說明文字
                Text(
                    text = "此操作將會清除本次測試紀錄",
                    fontSize = 14.sp,
                    color = Grey500,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // 按鈕區
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 取消按鈕
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Grey700
                        )
                    ) {
                        Text("取消")
                    }
                    
                    // 確認按鈕
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF9800)
                        )
                    ) {
                        Text("確認", color = Color.White)
                    }
                }
            }
        }
    }
}
