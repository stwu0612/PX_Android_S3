package com.ezcaring.px.ui.screens.result

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezcaring.px.data.model.*
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

/**
 * 測試結果詳情狀態
 */
data class TestResultDetailState(
    val record: TestResultRecord? = null,
    val selectedExamItem: ExamItem? = null,
    val isLoading: Boolean = false,
    val isPlayingVideo: Boolean = false,
    val errorMessage: String? = null
)

/**
 * 測試結果詳情頁面 (對應設計稿 A-13-4, A-13-5)
 * 
 * 【v7 新增】時間校正滑桿，可即時調整並查看 SPPB 分數變化
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestResultDetailScreen(
    state: TestResultDetailState,
    onBackClick: () -> Unit,
    onExamItemClick: (ExamItem) -> Unit,
    onPlayVideo: (ExamItem) -> Unit,
    onDeleteResult: (Long) -> Unit = {},  // 刪除單筆測試結果
    modifier: Modifier = Modifier
) {
    val record = state.record
    
    // 刪除確認對話框狀態
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteTargetId by remember { mutableStateOf<Long?>(null) }
    var deleteTargetInfo by remember { mutableStateOf("") }
    
    // 【v7 新增】時間校正比例（用於即時預覽）
    var timeCorrection by remember { mutableStateOf(1.0f) }
    
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "測試結果回放",
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Primary600)
            }
        } else if (record == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text("無法載入測試結果", color = Grey500)
            }
        } else {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
            ) {
                // 受測者資訊卡片
                SubjectInfoSection(record = record)
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 【v7 新增】時間校正區塊
                TimeCorrectionSection(
                    timeCorrection = timeCorrection,
                    onTimeCorrectionChange = { timeCorrection = it },
                    record = record
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 測試項目列表
                TestItemsSection(
                    record = record,
                    selectedItem = state.selectedExamItem,
                    onItemClick = onExamItemClick,
                    onPlayVideo = onPlayVideo,
                    onDeleteClick = { id, info ->
                        deleteTargetId = id
                        deleteTargetInfo = info
                        showDeleteDialog = true
                    },
                    timeCorrection = timeCorrection  // 【v7 新增】傳遞校正值
                )
                
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
    
    // 刪除確認對話框
    if (showDeleteDialog && deleteTargetId != null) {
        AlertDialog(
            onDismissRequest = { 
                showDeleteDialog = false
                deleteTargetId = null
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = Color(0xFFDC2626)
                )
            },
            title = { Text("確認刪除") },
            text = { 
                Text("確定要刪除這筆測試紀錄嗎？\n\n$deleteTargetInfo\n\n此操作無法復原。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTargetId?.let { onDeleteResult(it) }
                        showDeleteDialog = false
                        deleteTargetId = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color(0xFFDC2626)
                    )
                ) {
                    Text("刪除")
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showDeleteDialog = false
                    deleteTargetId = null
                }) {
                    Text("取消")
                }
            }
        )
    }
    
    // 視頻播放全屏 Dialog
    if (state.isPlayingVideo && state.selectedExamItem != null) {
        val examResultData = state.record?.results?.get(state.selectedExamItem)?.firstOrNull()
        VideoPlaybackDialog(
            examItem = state.selectedExamItem,
            s3VideoUrl = examResultData?.s3VideoUrl,   // S3 URL（優先）
            hlsUrl = examResultData?.hlsUrl ?: "",      // HLS（向後兼容）
            startTime = examResultData?.recordingStartTime,
            endTime = examResultData?.recordingEndTime,
            onDismiss = { /* handled by parent */ }
        )
    }
}

@Composable
private fun SubjectInfoSection(record: TestResultRecord) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 標題
            Text(
                text = record.testDate,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Primary600
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // 受測者信息
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Primary100),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Primary600,
                        modifier = Modifier.size(28.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Text(
                        text = "${record.subjectName} (${record.subjectAge})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Grey900
                    )
                    Text(
                        text = "測試日期：${record.testDate}",
                        fontSize = 12.sp,
                        color = Grey500
                    )
                }
            }
            
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Grey200
            )
            
            // 協助測試者
            Row {
                Text(text = "測試協助者/機構", fontSize = 12.sp, color = Grey500)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "醫生 陳", fontSize = 14.sp, color = Grey900)
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // 身分證字號
            Row {
                Text(text = "身分證字號", fontSize = 12.sp, color = Grey500)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "F229XXXXXX", fontSize = 14.sp, color = Grey900)
            }
        }
    }
}

/**
 * 【v7 新增】時間校正區塊
 * 可調整時間校正比例，即時顯示校正後的分數
 * 
 * 三個獨立的校正值：
 * - 椅子坐站
 * - 步行速度
 * - 平衡測試（共用於三個平衡子項）
 */
@Composable
private fun TimeCorrectionSection(
    timeCorrection: Float,
    onTimeCorrectionChange: (Float) -> Unit,
    record: TestResultRecord
) {
    // 【v7 修改】三個獨立的校正值
    var chairStandCorrection by remember { mutableStateOf(1.0f) }
    var walkingCorrection by remember { mutableStateOf(1.0f) }
    var balanceCorrection by remember { mutableStateOf(1.0f) }
    
    // 計算校正後的 SPPB 分數
    val correctedSppbScore = remember(chairStandCorrection, walkingCorrection, balanceCorrection, record) {
        calculateCorrectedSppbScore(record, chairStandCorrection, walkingCorrection, balanceCorrection)
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 標題和 SPPB 總分
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "時間校正預覽",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Grey900
                )
                
                // 即時 SPPB 分數
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SPPB: ",
                        fontSize = 14.sp,
                        color = Grey600
                    )
                    Text(
                        text = "${correctedSppbScore.totalScore}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            correctedSppbScore.totalScore > 9 -> Color(0xFF16A34A)  // 綠色
                            correctedSppbScore.totalScore > 6 -> Color(0xFFCA8A04)  // 黃色
                            else -> Color(0xFFDC2626)  // 紅色
                        }
                    )
                    Text(
                        text = " / 12",
                        fontSize = 14.sp,
                        color = Grey500
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 椅子坐站校正
            CorrectionSliderRow(
                title = "椅子坐站",
                value = chairStandCorrection,
                onValueChange = { chairStandCorrection = it },
                originalValue = correctedSppbScore.chairStandOriginal,
                correctedValue = correctedSppbScore.chairStandCorrected,
                score = correctedSppbScore.chairStandScore,
                maxScore = 4,
                unit = "秒"
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // 步行速度校正
            CorrectionSliderRow(
                title = "步行速度",
                value = walkingCorrection,
                onValueChange = { walkingCorrection = it },
                originalValue = correctedSppbScore.walkingOriginal,
                correctedValue = correctedSppbScore.walkingCorrected,
                score = correctedSppbScore.walkingScore,
                maxScore = 4,
                unit = "秒"
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // 平衡測試校正（共用）
            CorrectionSliderRow(
                title = "平衡測試",
                value = balanceCorrection,
                onValueChange = { balanceCorrection = it },
                originalValue = null,
                correctedValue = null,
                score = correctedSppbScore.balanceScore,
                maxScore = 4,
                unit = "",
                subtitle = "（含三項平衡）"
            )
            
            // 平衡測試明細
            if (correctedSppbScore.hasBalanceData) {
                Spacer(modifier = Modifier.height(8.dp))
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp)
                        .background(Grey50, RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    // 並排站立
                    BalanceDetailRow(
                        title = "並排站立",
                        originalValue = correctedSppbScore.balanceParallelOriginal,
                        correctedValue = correctedSppbScore.balanceParallelCorrected,
                        score = correctedSppbScore.balanceParallelScore,
                        maxScore = 1
                    )
                    
                    // 半前後腳
                    BalanceDetailRow(
                        title = "半前後腳",
                        originalValue = correctedSppbScore.balanceSemiOriginal,
                        correctedValue = correctedSppbScore.balanceSemiCorrected,
                        score = correctedSppbScore.balanceSemiScore,
                        maxScore = 1
                    )
                    
                    // 前後腳
                    BalanceDetailRow(
                        title = "前後腳",
                        originalValue = correctedSppbScore.balanceFullOriginal,
                        correctedValue = correctedSppbScore.balanceFullCorrected,
                        score = correctedSppbScore.balanceFullScore,
                        maxScore = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun CorrectionSliderRow(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    originalValue: Double?,
    correctedValue: Double?,
    score: Int,
    maxScore: Int,
    unit: String,
    subtitle: String? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // 標題行
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Grey900
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = Grey500
                    )
                }
            }
            
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 校正後的值
                if (originalValue != null && correctedValue != null) {
                    Text(
                        text = String.format("%.1f→%.1f%s", originalValue, correctedValue, unit),
                        fontSize = 12.sp,
                        color = Grey500
                    )
                }
                
                // 分數
                Box(
                    modifier = Modifier
                        .background(
                            if (score > 0) Primary100 else Grey100,
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$score/$maxScore",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (score > 0) Primary600 else Grey500
                    )
                }
            }
        }
        
        // 滑桿
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format("%.1f", value),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Primary600,
                modifier = Modifier.width(36.dp)
            )
            
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = 0.1f..2.0f,
                steps = 18,
                colors = SliderDefaults.colors(
                    thumbColor = Primary600,
                    activeTrackColor = Primary600,
                    inactiveTrackColor = Grey200
                ),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BalanceDetailRow(
    title: String,
    originalValue: Double?,
    correctedValue: Double?,
    score: Int,
    maxScore: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            color = Grey600,
            modifier = Modifier.weight(1f)
        )
        
        if (originalValue != null && correctedValue != null) {
            Text(
                text = String.format("%.1f→%.1f秒", originalValue, correctedValue),
                fontSize = 12.sp,
                color = Grey500,
                modifier = Modifier.weight(1f)
            )
        } else {
            Text(
                text = "無資料",
                fontSize = 12.sp,
                color = Grey400,
                modifier = Modifier.weight(1f)
            )
        }
        
        Text(
            text = "$score/$maxScore",
            fontSize = 12.sp,
            color = if (score > 0) Primary600 else Grey400
        )
    }
}

@Composable
private fun CorrectedScoreRow(
    title: String,
    originalValue: Double?,
    correctedValue: Double?,
    score: Int,
    maxScore: Int,
    unit: String,
    showValues: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            color = Grey700,
            modifier = Modifier.weight(1f)
        )
        
        if (showValues && originalValue != null && correctedValue != null) {
            Text(
                text = String.format("%.1f → %.1f %s", originalValue, correctedValue, unit),
                fontSize = 12.sp,
                color = Grey500,
                modifier = Modifier.weight(1.5f)
            )
        } else if (!showValues) {
            Text(
                text = "（含三項平衡）",
                fontSize = 12.sp,
                color = Grey500,
                modifier = Modifier.weight(1.5f)
            )
        } else {
            Text(
                text = "無資料",
                fontSize = 12.sp,
                color = Grey400,
                modifier = Modifier.weight(1.5f)
            )
        }
        
        Box(
            modifier = Modifier
                .background(
                    if (score > 0) Primary100 else Grey100,
                    RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = "$score / $maxScore",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (score > 0) Primary600 else Grey500
            )
        }
    }
}

/**
 * 校正後的 SPPB 分數數據
 */
private data class CorrectedSppbScoreData(
    val chairStandOriginal: Double?,
    val chairStandCorrected: Double?,
    val chairStandScore: Int,
    val walkingOriginal: Double?,
    val walkingCorrected: Double?,
    val walkingScore: Int,
    // 平衡測試明細
    val balanceParallelOriginal: Double?,
    val balanceParallelCorrected: Double?,
    val balanceParallelScore: Int,
    val balanceSemiOriginal: Double?,
    val balanceSemiCorrected: Double?,
    val balanceSemiScore: Int,
    val balanceFullOriginal: Double?,
    val balanceFullCorrected: Double?,
    val balanceFullScore: Int,
    val balanceScore: Int,
    val totalScore: Int,
    val hasBalanceData: Boolean
)

/**
 * 計算校正後的 SPPB 分數（三個獨立校正值）
 */
private fun calculateCorrectedSppbScore(
    record: TestResultRecord,
    chairStandCorrection: Float,
    walkingCorrection: Float,
    balanceCorrection: Float
): CorrectedSppbScoreData {
    // 取得各項測試的原始值
    val chairStandResult = record.results[ExamItem.CHAIR_STAND]?.firstOrNull()
    val walkingResult = record.results[ExamItem.WALKING_SPEED]?.firstOrNull()
    val balanceResult = record.results[ExamItem.BALANCE]?.firstOrNull()
    val balanceSemiResult = record.results[ExamItem.BALANCE_SEMI_TANDEM]?.firstOrNull()
    val balanceFullResult = record.results[ExamItem.BALANCE_FULL_TANDEM]?.firstOrNull()
    
    // 椅子站立 - 套用獨立校正
    val chairStandOriginal = chairStandResult?.value
    val chairStandCorrected = chairStandOriginal?.times(chairStandCorrection)
    val chairStandScore = com.ezcaring.px.data.model.SPPBCalculator.calculateChairStandScore(chairStandCorrected)
    
    // 步行速度 - 套用獨立校正
    val walkingOriginal = walkingResult?.value
    val walkingCorrected = walkingOriginal?.times(walkingCorrection)
    val walkingScore = com.ezcaring.px.data.model.SPPBCalculator.calculateWalkingSpeedScore(walkingCorrected)
    
    // 平衡測試 - 共用校正值
    val balanceParallelOriginal = balanceResult?.value
    val balanceParallelCorrected = balanceParallelOriginal?.times(balanceCorrection)
    val balanceParallelScore = com.ezcaring.px.data.model.SPPBCalculator.calculateBalanceParallelScore(balanceParallelCorrected)
    
    val balanceSemiOriginal = balanceSemiResult?.value
    val balanceSemiCorrected = balanceSemiOriginal?.times(balanceCorrection)
    val balanceSemiScore = com.ezcaring.px.data.model.SPPBCalculator.calculateBalanceSemiTandemScore(balanceSemiCorrected)
    
    val balanceFullOriginal = balanceFullResult?.value
    val balanceFullCorrected = balanceFullOriginal?.times(balanceCorrection)
    val balanceFullScore = com.ezcaring.px.data.model.SPPBCalculator.calculateBalanceFullTandemScore(balanceFullCorrected)
    
    val balanceScore = balanceParallelScore + balanceSemiScore + balanceFullScore
    val totalScore = chairStandScore + walkingScore + balanceScore
    
    val hasBalanceData = balanceParallelOriginal != null || balanceSemiOriginal != null || balanceFullOriginal != null
    
    return CorrectedSppbScoreData(
        chairStandOriginal = chairStandOriginal,
        chairStandCorrected = chairStandCorrected,
        chairStandScore = chairStandScore,
        walkingOriginal = walkingOriginal,
        walkingCorrected = walkingCorrected,
        walkingScore = walkingScore,
        balanceParallelOriginal = balanceParallelOriginal,
        balanceParallelCorrected = balanceParallelCorrected,
        balanceParallelScore = balanceParallelScore,
        balanceSemiOriginal = balanceSemiOriginal,
        balanceSemiCorrected = balanceSemiCorrected,
        balanceSemiScore = balanceSemiScore,
        balanceFullOriginal = balanceFullOriginal,
        balanceFullCorrected = balanceFullCorrected,
        balanceFullScore = balanceFullScore,
        balanceScore = balanceScore,
        totalScore = totalScore,
        hasBalanceData = hasBalanceData
    )
}

@Composable
private fun TestItemsSection(
    record: TestResultRecord,
    selectedItem: ExamItem?,
    onItemClick: (ExamItem) -> Unit,
    onPlayVideo: (ExamItem) -> Unit,
    onDeleteClick: (Long, String) -> Unit = { _, _ -> },
    timeCorrection: Float = 1.0f  // 【v7 新增】
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 測試項目列表
            ExamItem.entries.forEach { item ->
                val resultList = record.results[item] ?: emptyList()
                TestItemResultCard(
                    item = item,
                    resultList = resultList,
                    isSelected = item == selectedItem,
                    onClick = { onItemClick(item) },
                    onPlayVideo = { onPlayVideo(item) },
                    onDeleteClick = onDeleteClick
                )
                
                if (item != ExamItem.entries.last()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = Grey100
                    )
                }
            }
        }
    }
}

@Composable
private fun TestItemResultCard(
    item: ExamItem,
    resultList: List<ExamResultData>,
    isSelected: Boolean,
    onClick: () -> Unit,
    onPlayVideo: () -> Unit,
    onDeleteClick: (Long, String) -> Unit = { _, _ -> }
) {
    val hasResult = resultList.isNotEmpty()
    // 【v18 修正】同時檢查 hlsUrl 和 s3VideoUrl
    val hasVideo = resultList.any { it.hlsUrl != null || it.s3VideoUrl != null }
    val latestResult = resultList.firstOrNull()  // 已按時間排序，第一個是最新的
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(
                if (isSelected) Primary50 else Color.Transparent,
                RoundedCornerShape(8.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // 項目圖示
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            if (hasResult) Primary100 else Grey100,
                            RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = getExamItemIcon(item),
                        contentDescription = null,
                        tint = if (hasResult) Primary600 else Grey400,
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Grey900
                        )
                        if (resultList.size > 1) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .background(Primary100, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${resultList.size}次",
                                    fontSize = 10.sp,
                                    color = Primary600
                                )
                            }
                        }
                    }
                    
                    if (hasResult) {
                        Text(
                            text = "最新: ${latestResult?.value} ${latestResult?.unit ?: ""}",
                            fontSize = 12.sp,
                            color = Grey500
                        )
                    } else {
                        Text(
                            text = "尚未測試",
                            fontSize = 12.sp,
                            color = Grey400
                        )
                    }
                }
            }
            
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 分數
                latestResult?.score?.let { score ->
                    Box(
                        modifier = Modifier
                            .background(Grey100, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$score 分",
                            fontSize = 12.sp,
                            color = Grey900
                        )
                    }
                }
                
                // 播放按鈕
                if (hasVideo) {
                    IconButton(
                        onClick = onPlayVideo,
                        modifier = Modifier
                            .size(36.dp)
                            .background(Primary600, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "播放",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                
                // 箭頭
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Grey400
                )
            }
        }
        
        // 展開顯示歷史記錄（有結果時才顯示）
        if (isSelected && resultList.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 52.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (resultList.size > 1) "歷史紀錄 (${resultList.size})" else "測試紀錄",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Grey600
                    )
                    Text(
                        text = "左滑刪除",
                        fontSize = 10.sp,
                        color = Grey400
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                resultList.forEach { result ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${result.testDate ?: ""} ${result.testTime ?: ""}",
                                fontSize = 12.sp,
                                color = Grey500
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${result.value} ${result.unit}",
                                fontSize = 12.sp,
                                color = Grey900
                            )
                            // 刪除按鈕
                            IconButton(
                                onClick = { 
                                    onDeleteClick(
                                        result.id, 
                                        "${item.title}\n${result.testDate} ${result.testTime}\n${result.value} ${result.unit}"
                                    )
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "刪除",
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getExamItemIcon(item: ExamItem): ImageVector {
    return when (item) {
        ExamItem.CHAIR_STAND -> Icons.Default.EventSeat
        ExamItem.WALKING_SPEED -> Icons.Default.DirectionsWalk
        ExamItem.BALANCE -> Icons.Default.Balance
        ExamItem.BALANCE_SEMI_TANDEM -> Icons.Default.Balance
        ExamItem.BALANCE_FULL_TANDEM -> Icons.Default.Balance
        ExamItem.SINGLE_LEG_STAND -> Icons.Default.Accessibility
        ExamItem.FUNCTIONAL_REACH -> Icons.Default.OpenWith
        ExamItem.GAIT_ANALYSIS -> Icons.Default.DirectionsRun
    }
}

// ============== 視頻播放 Dialog ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPlaybackDialog(
    examItem: ExamItem,
    s3VideoUrl: String? = null,     // S3 影片 URL（優先使用）
    hlsUrl: String = "",            // HLS stream name（向後兼容）
    startTime: String? = null,
    endTime: String? = null,
    onDismiss: () -> Unit
) {
    // 狀態
    var isLoading by remember { mutableStateOf(true) }
    var videoUrl by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    // 決定使用 S3 還是 HLS
    LaunchedEffect(s3VideoUrl, hlsUrl) {
        isLoading = true
        errorMessage = null
        
        when {
            // 檢查 S3 URL 是否為 "uploading" 占位符
            s3VideoUrl == "uploading" -> {
                android.util.Log.d("VideoPlayback", "影片上傳中，尚無法播放")
                errorMessage = "影片上傳中，請稍後再試"
                isLoading = false
            }
            // 優先使用 S3 URL（必須是有效的 URL）
            !s3VideoUrl.isNullOrEmpty() && s3VideoUrl.startsWith("http") -> {
                android.util.Log.d("VideoPlayback", "使用 S3 URL: $s3VideoUrl")
                videoUrl = s3VideoUrl
                isLoading = false
            }
            // 向後兼容：使用 HLS
            hlsUrl.isNotEmpty() -> {
                try {
                    android.util.Log.d("VideoPlayback", "獲取 HLS URL for stream: $hlsUrl")
                    android.util.Log.d("VideoPlayback", "時間範圍: $startTime ~ $endTime")
                    
                    val url = com.ezcaring.px.aws.KVSHLSService.getHLSStreamingSessionURL(
                        streamName = hlsUrl,
                        startTime = startTime,
                        endTime = endTime
                    )
                    
                    if (url != null) {
                        android.util.Log.d("VideoPlayback", "成功獲取 HLS URL: $url")
                        videoUrl = url
                    } else {
                        android.util.Log.e("VideoPlayback", "無法獲取 HLS URL")
                        errorMessage = "無法獲取影片播放地址"
                    }
                } catch (e: Exception) {
                    android.util.Log.e("VideoPlayback", "獲取 HLS URL 失敗: ${e.message}", e)
                    errorMessage = "獲取影片失敗: ${e.message}"
                } finally {
                    isLoading = false
                }
            }
            else -> {
                isLoading = false
                errorMessage = "沒有可用的影片"
            }
        }
    }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.95f)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column {
                // 標題列
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = examItem.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Grey900
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "關閉")
                    }
                }
                
                // 視頻播放器區域
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .padding(horizontal = 16.dp)
                        .background(Color.Black, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> {
                            // 加載中
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "正在獲取影片...",
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        errorMessage != null -> {
                            // 區分「上傳中」和「錯誤」
                            val isUploading = errorMessage?.contains("上傳中") == true
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (isUploading) Icons.Default.CloudUpload else Icons.Default.Error,
                                    contentDescription = null,
                                    tint = if (isUploading) Color(0xFF2196F3) else Color.Red,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = errorMessage ?: "未知錯誤",
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                                if (isUploading) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "影片正在處理中，稍後會自動更新",
                                        color = Color.Gray,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                // 只有非上傳中狀態才顯示重試按鈕
                                if (!isUploading) {
                                    TextButton(
                                        onClick = {
                                            // 重試
                                            isLoading = true
                                            errorMessage = null
                                        }
                                    ) {
                                        Text("重試", color = Color.White)
                                    }
                                }
                            }
                        }
                        videoUrl != null -> {
                            // 播放器（自動判斷 S3 或 HLS）
                            // 【v11 修正】檢查 s3VideoUrl 是有效的 URL（不是 uploading）
                            if (s3VideoUrl != null && s3VideoUrl.startsWith("http")) {
                                // S3 MP4 播放 - 【v16 修正】不自動播放，讓使用者點擊播放
                                S3VideoPlayerView(
                                    config = S3VideoPlayerConfig(
                                        videoUrl = videoUrl!!,
                                        autoPlay = false,  // 改為不自動播放
                                        showControls = true
                                    ),
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                // HLS 播放（向後兼容）
                                HLSPlayerView(
                                    config = HLSPlayerConfig(
                                        hlsUrl = videoUrl!!,
                                        autoPlay = false,  // 改為不自動播放
                                        showControls = true
                                    ),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        else -> {
                            // 無影片
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.VideocamOff,
                                    contentDescription = null,
                                    tint = Color.Gray,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "無可用的回放影片",
                                    color = Color.Gray,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// ============== 單項測試詳情頁面 (對應設計稿 A-13-5) ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleTestResultScreen(
    examItem: ExamItem,
    record: TestResultRecord?,
    onBackClick: () -> Unit,
    onHistoryPlayVideo: (String) -> Unit = {},  // 播放歷史記錄的視頻
    modifier: Modifier = Modifier
) {
    val resultList = record?.results?.get(examItem) ?: emptyList()
    val latestResult = resultList.firstOrNull()
    
    // 視頻播放狀態（改為保存完整的 ExamResultData）
    var playingResult by remember { mutableStateOf<ExamResultData?>(null) }
    
    // 視頻播放 Dialog
    playingResult?.let { result ->
        VideoPlaybackDialog(
            examItem = examItem,
            s3VideoUrl = result.s3VideoUrl,           // S3 URL（優先）
            hlsUrl = result.hlsUrl ?: "",              // HLS（向後兼容）
            startTime = result.recordingStartTime,
            endTime = result.recordingEndTime,
            onDismiss = { playingResult = null }
        )
    }
    
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = examItem.title,
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // 受測者信息
            record?.let {
                SubjectBriefCard(record = it)
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 視頻回放區域
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "測試影片回放",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Grey900
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // 【v11 修正】優先使用 S3，其次 HLS，檢查 uploading 狀態
                    val s3Url = latestResult?.s3VideoUrl
                    val isS3UrlValid = !s3Url.isNullOrEmpty() && s3Url.startsWith("http")
                    val isUploading = s3Url == "uploading"
                    
                    when {
                        isUploading -> {
                            // 影片上傳中
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(Color.Black, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.CloudUpload,
                                        contentDescription = null,
                                        tint = Color(0xFF2196F3),
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "影片上傳中，請稍後再試",
                                        color = Color.White,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "影片正在處理中，稍後會自動更新",
                                        color = Color.Gray,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        isS3UrlValid -> {
                            // S3 MP4 播放
                            S3VideoPlayerView(
                                config = S3VideoPlayerConfig(
                                    videoUrl = s3Url!!,
                                    autoPlay = false,
                                    showControls = true
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            )
                        }
                        latestResult?.hlsUrl != null -> {
                            // HLS 播放器（向後兼容）
                            KVSHLSPlayer(
                                streamName = latestResult.hlsUrl,
                                startTime = latestResult.recordingStartTime,
                                endTime = latestResult.recordingEndTime,
                                autoPlay = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            )
                        }
                        else -> {
                            // 無影片佔位符
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(Color.Black, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.VideoLibrary,
                                        contentDescription = null,
                                        tint = Color.Gray,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "尚無回放影片",
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 測試結果
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "測試結果",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Grey900
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // 結果數值
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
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
                                text = latestResult?.value?.let { 
                                    String.format("%.2f", it) 
                                } ?: "-",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = Primary600
                            )
                            Text(
                                text = latestResult?.unit ?: "",
                                fontSize = 14.sp,
                                color = Grey500
                            )
                        }
                        
                        // 分數
                        latestResult?.score?.let { score ->
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "SPPB 評分",
                                    fontSize = 14.sp,
                                    color = Grey500
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .background(Primary100, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "$score 分",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Primary600
                                    )
                                }
                            }
                        }
                    }
                    
                    // 計分標準區塊
                    latestResult?.let { result ->
                        val maxScore = getMaxScoreForExamItem(examItem)
                        if (maxScore > 0) {
                            Spacer(modifier = Modifier.height(20.dp))
                            HorizontalDivider(color = Grey100)
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // 計分標準標題
                            Text(
                                text = "計分標準",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Grey700
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // 計分標準表格
                            val scoringCriteria = getScoringCriteriaForExamItem(examItem)
                            val currentScore = result.score ?: 0
                            
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Grey50, RoundedCornerShape(8.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                scoringCriteria.forEach { (criteria, points) ->
                                    val isCurrentScore = points == currentScore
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
                            
                            // 計算說明
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Grey100, RoundedCornerShape(8.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = getScoreExplanationForExamItem(examItem, result.value ?: 0.0, currentScore),
                                    fontSize = 12.sp,
                                    color = Grey600
                                )
                            }
                        }
                    }
                }
            }
            
            // 歷史紀錄
            if (resultList.size > 1) {
                Spacer(modifier = Modifier.height(16.dp))
                
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "歷史紀錄 (${resultList.size}次)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Grey900
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        resultList.forEachIndexed { index, result ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${result.testDate ?: ""} ${result.testTime ?: ""}",
                                        fontSize = 14.sp,
                                        color = Grey900
                                    )
                                    if (index == 0) {
                                        Text(
                                            text = "最新",
                                            fontSize = 10.sp,
                                            color = Primary600
                                        )
                                    }
                                }
                                
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${result.value} ${result.unit}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (index == 0) Primary600 else Grey900
                                    )
                                    
                                    // 播放按鈕（如果有視頻）
                                    // 【v18 修正】同時檢查 hlsUrl 和 s3VideoUrl
                                    if (result.hlsUrl != null || result.s3VideoUrl != null) {
                                        IconButton(
                                            onClick = { playingResult = result },  // 【修改】保存完整結果
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayCircleOutline,
                                                contentDescription = "播放",
                                                tint = Primary600,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (index < resultList.size - 1) {
                                HorizontalDivider(color = Grey100)
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SubjectBriefCard(record: TestResultRecord) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Primary100),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Primary600
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.subjectName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Grey900
                )
                Text(
                    text = "${record.subjectAge}歲 · ${record.testDate}",
                    fontSize = 12.sp,
                    color = Grey500
                )
            }
            
            // 測試狀態標籤
            Box(
                modifier = Modifier
                    .background(Success100, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "已完成",
                    fontSize = 12.sp,
                    color = Success600
                )
            }
        }
    }
}

// 顏色定義補充
private val Success100 = Color(0xFFDCFCE7)
private val Success600 = Color(0xFF16A34A)

/**
 * 取得測試項目的計分標準
 */
private fun getScoringCriteriaForExamItem(examItem: ExamItem): List<Pair<String, Int>> {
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
 * 取得測試項目的最高分數
 */
private fun getMaxScoreForExamItem(examItem: ExamItem): Int {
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
private fun getScoreExplanationForExamItem(examItem: ExamItem, resultValue: Double, score: Int): String {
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
