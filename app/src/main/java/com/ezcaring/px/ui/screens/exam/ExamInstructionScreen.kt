package com.ezcaring.px.ui.screens.exam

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezcaring.px.data.model.*
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

/**
 * 測試說明頁面狀態
 */
data class ExamInstructionState(
    val examItem: ExamItem,
    val subjectName: String = "",
    val subjectAge: Int = 0,
    val assistantName: String = "",
    val assistantId: String = "",
    val previousResult: Double? = null,
    val previousResultDate: String? = null
)

/**
 * 測試前說明頁面 (對應設計稿各測試第1畫面)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamInstructionScreen(
    state: ExamInstructionState,
    onBackClick: () -> Unit,
    onEnterTestClick: () -> Unit,
    onViewPreviousResultClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = state.examItem.title,
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 主要內容
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // 測試結果標籤
                ResultStatusTag(
                    hasResult = state.previousResult != null
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 受測者資訊卡片
                SubjectInfoCard(
                    subjectName = state.subjectName,
                    subjectAge = state.subjectAge,
                    assistantName = state.assistantName,
                    assistantId = state.assistantId
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 測試項目資訊卡片
                ExamInfoCard(examItem = state.examItem)
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 歷史結果（如果有）
                state.previousResult?.let { result ->
                    PreviousResultCard(
                        examItem = state.examItem,
                        result = result,
                        resultDate = state.previousResultDate,
                        onViewClick = onViewPreviousResultClick
                    )
                }
            }
            
            // 底部按鈕
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(16.dp)
            ) {
                PrimaryButton(
                    text = "進入測試 >",
                    onClick = onEnterTestClick
                )
            }
        }
    }
}

@Composable
private fun ResultStatusTag(hasResult: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "測試結果",
            fontSize = 14.sp,
            color = Grey500
        )
        
        Box(
            modifier = Modifier
                .background(
                    if (hasResult) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                    RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (hasResult) "已完成測試" else "尚未測試",
                fontSize = 12.sp,
                color = if (hasResult) Color(0xFF16A34A) else Color(0xFFD97706)
            )
        }
    }
}

@Composable
private fun SubjectInfoCard(
    subjectName: String,
    subjectAge: Int,
    assistantName: String,
    assistantId: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 受測者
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
                        text = "受測者姓名（年齡）",
                        fontSize = 12.sp,
                        color = Grey500
                    )
                    Text(
                        text = "$subjectName ($subjectAge)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Grey900
                    )
                }
            }
            
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Grey200
            )
            
            // 協助測試者
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "協助測試者", fontSize = 12.sp, color = Grey500)
                    Text(text = assistantName, fontSize = 14.sp, color = Grey900)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "協助測試者編號", fontSize = 12.sp, color = Grey500)
                    Text(text = assistantId, fontSize = 14.sp, color = Grey900)
                }
            }
        }
    }
}

@Composable
private fun ExamInfoCard(examItem: ExamItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 測試項目標題
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Primary100, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = getExamIcon(examItem),
                        contentDescription = null,
                        tint = Primary600,
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Text(
                        text = examItem.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Grey900
                    )
                    Text(
                        text = examItem.description,
                        fontSize = 12.sp,
                        color = Grey500
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 測試說明
            Text(
                text = getExamInstructions(examItem),
                fontSize = 14.sp,
                color = Grey700,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun PreviousResultCard(
    examItem: ExamItem,
    result: Double,
    resultDate: String?,
    onViewClick: (() -> Unit)?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Primary50),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "上次測試結果",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Grey900
                )
                resultDate?.let {
                    Text(
                        text = it,
                        fontSize = 12.sp,
                        color = Grey500
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = String.format("%.2f", result),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Primary600
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = getExamUnit(examItem),
                        fontSize = 14.sp,
                        color = Grey500,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                
                onViewClick?.let {
                    TextButton(onClick = it) {
                        Text(
                            text = "查看詳情",
                            color = Primary600,
                            fontSize = 14.sp
                        )
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = Primary600
                        )
                    }
                }
            }
        }
    }
}

private fun getExamIcon(item: ExamItem): ImageVector {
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

private fun getExamInstructions(item: ExamItem): String {
    return when (item) {
        ExamItem.CHAIR_STAND -> 
            "請受測者坐在椅子上，雙手交叉放在胸前。測試開始後，請盡可能快速地重複坐下和站起的動作，完成5次後系統會自動計算時間。"
        ExamItem.WALKING_SPEED -> 
            "請受測者站在起點線後方。測試開始後，請以正常步速行走4公尺。系統會自動計算步行速度。"
        ExamItem.BALANCE -> 
            "平衡測試包含三個子測試：雙腳並排站立、半前後腳站立、前後腳站立。每個測試需維持姿勢最多10秒。"
        ExamItem.BALANCE_SEMI_TANDEM -> 
            "請受測者以半前後腳姿勢站立，一腳的腳跟靠在另一腳的足弓旁邊。測試時需維持姿勢最多10秒。"
        ExamItem.BALANCE_FULL_TANDEM -> 
            "請受測者以前後腳姿勢站立，一腳的腳跟緊靠另一腳的腳尖。測試時需維持姿勢最多10秒。"
        ExamItem.SINGLE_LEG_STAND -> 
            "請受測者單腳站立，另一腳離地。測試時間最長60秒，若腳落地或扶住支撐物則測試結束。"
        ExamItem.FUNCTIONAL_REACH -> 
            "請受測者站立，一手握拳向前平舉。測試開始後，請盡可能向前伸展，不可移動腳步。系統會測量前伸的距離。"
        ExamItem.GAIT_ANALYSIS -> 
            "請受測者正常行走，系統會分析步態特徵，包括上半身傾斜角度、步頻等指標。"
    }
}

private fun getExamUnit(item: ExamItem): String {
    return when (item) {
        ExamItem.CHAIR_STAND -> "秒"
        ExamItem.WALKING_SPEED -> "m/s"
        ExamItem.BALANCE -> "秒"
        ExamItem.BALANCE_SEMI_TANDEM -> "秒"
        ExamItem.BALANCE_FULL_TANDEM -> "秒"
        ExamItem.SINGLE_LEG_STAND -> "秒"
        ExamItem.FUNCTIONAL_REACH -> "cm"
        ExamItem.GAIT_ANALYSIS -> "度"
    }
}
