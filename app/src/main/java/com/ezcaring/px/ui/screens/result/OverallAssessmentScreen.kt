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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezcaring.px.data.model.*
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

// 風險等級
enum class RiskLevel(
    val displayText: String,
    val foregroundColor: Color,
    val backgroundColor: Color
) {
    LOW("低風險", Success500, Color(0xFFDCFCE7)),
    MEDIUM("中風險", Warning500, Color(0xFFFEF3C7)),
    HIGH("高風險", Error500, Color(0xFFFEE2E2));
    
    fun getExamEvaluation(): String = when (this) {
        LOW -> "您的身體機能評估結果良好，維持目前的運動習慣，持續保持健康的生活方式。"
        MEDIUM -> "您的部分身體機能需要加強，建議增加適度的運動訓練，特別是針對下肢肌力和平衡能力的訓練。"
        HIGH -> "您的身體機能評估顯示有跌倒風險，建議尋求專業醫療協助，並在安全環境下進行復健運動。"
    }
    
    fun getProfessionalAdvice(): String = when (this) {
        LOW -> "建議維持每週至少150分鐘的中等強度運動，並注意均衡飲食和充足睡眠。"
        MEDIUM -> "建議每週進行3-5次的肌力訓練和平衡訓練，並定期追蹤身體狀況。"
        HIGH -> "建議儘快就醫進行詳細評估，並在專業人員指導下進行安全的復健運動。"
    }
}

data class AssessmentData(
    val chairStandTime: Double? = null,
    val chairStandScore: Int? = null,
    val walkingSpeed: Double? = null,
    val walkingSpeedScore: Int? = null,
    val balanceParallelTime: Double? = null,
    val balanceParallelScore: Int? = null,
    val balanceSemiTandemTime: Double? = null,
    val balanceSemiTandemScore: Int? = null,
    val balanceFullTandemTime: Double? = null,
    val balanceFullTandemScore: Int? = null,
    val sppbScore: Int = 0,
    val gripStrength: Double = 0.0,
    val calfCircumference: Double = 0.0,
    val riskLevel: RiskLevel = RiskLevel.LOW
)

data class OverallAssessmentState(
    val subjectName: String = "",
    val subjectAge: Int = 0,
    val gender: Gender = Gender.MALE,
    val testDate: String? = null,
    val assistantName: String = "",
    val assistantId: String = "",
    val assessmentData: AssessmentData? = null,
    val isLoading: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverallAssessmentScreen(
    state: OverallAssessmentState,
    onBackClick: () -> Unit,
    onViewAllResultsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "整體評估",
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Primary100, Grey50)
                        )
                    )
            )
            
            if (state.isLoading) {
                LoadingView()
            } else {
                state.assessmentData?.let { assessment ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // 受測者資訊
                        SubjectInfoCard(
                            name = state.subjectName,
                            age = state.subjectAge,
                            gender = state.gender,
                            testDate = state.testDate,
                            assistantName = state.assistantName,
                            assistantId = state.assistantId
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // 測試項目與分數
                        TestItemsCard(
                            assessment = assessment,
                            onViewAllClick = onViewAllResultsClick
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // SPPB 總分
                        SPPBScoreCard(sppbScore = assessment.sppbScore)
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // 握力
                        MeasurementCard(
                            title = "握力",
                            value = String.format("%.0f", assessment.gripStrength),
                            unit = "kg"
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // 小腿圍
                        MeasurementCard(
                            title = "小腿圍",
                            value = String.format("%.1f", assessment.calfCircumference),
                            unit = "cm"
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // 總體評估與建議
                        EvaluationCard(riskLevel = assessment.riskLevel)
                        
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectInfoCard(
    name: String,
    age: Int,
    gender: Gender,
    testDate: String?,
    assistantName: String,
    assistantId: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(all = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (gender == Gender.MALE) Primary100 else Color(0xFFFCE7F3)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = if (gender == Gender.MALE) Primary600 else Color(0xFFEC4899),
                        modifier = Modifier.size(32.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Text(text = "受測者姓名（年齡）", fontSize = 12.sp, color = Grey500)
                    Text(text = "$name ($age)", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Grey900)
                }
            }
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = Grey200)
            
            testDate?.let {
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    Text(text = "測試日期", fontSize = 12.sp, color = Grey500)
                    Text(text = it, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Grey900)
                }
            }
            
            Column {
                Text(text = "測試人員姓名（編號）", fontSize = 12.sp, color = Grey500)
                Text(text = "$assistantName（$assistantId）", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Grey900)
            }
        }
    }
}

@Composable
private fun TestItemsCard(
    assessment: AssessmentData,
    onViewAllClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(all = 20.dp)) {
            Text(
                text = "測試項目與分數",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Grey900
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 椅子坐站
            TestItemSection(
                title = "椅子坐站測試",
                items = listOf(
                    TestItemScore("完成時間", assessment.chairStandTime?.let { "${it.toInt()}" } ?: "-", "秒", assessment.chairStandScore)
                )
            )
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Grey200)
            
            // 步行速度
            TestItemSection(
                title = "步行速度測試",
                items = listOf(
                    TestItemScore("4公尺步行速度", assessment.walkingSpeed?.let { "${it.toInt()}" } ?: "-", "m/s", assessment.walkingSpeedScore)
                )
            )
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Grey200)
            
            // 平衡測試
            TestItemSection(
                title = "平衡測試",
                items = listOf(
                    TestItemScore("雙腳併攏站立", assessment.balanceParallelTime?.let { "${it.toInt()}" } ?: "-", "秒", assessment.balanceParallelScore),
                    TestItemScore("半前後腳站立", assessment.balanceSemiTandemTime?.let { "${it.toInt()}" } ?: "-", "秒", assessment.balanceSemiTandemScore),
                    TestItemScore("前後腳站立", assessment.balanceFullTandemTime?.let { "${it.toInt()}" } ?: "-", "秒", assessment.balanceFullTandemScore)
                )
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedButton(
                onClick = onViewAllClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(size = 8.dp),
                border = BorderStroke(1.dp, Primary600)
            ) {
                Text(text = "查看所有測試結果", color = Primary600)
            }
        }
    }
}

data class TestItemScore(
    val title: String,
    val value: String,
    val unit: String,
    val score: Int?
)

@Composable
private fun TestItemSection(
    title: String,
    items: List<TestItemScore>
) {
    Column {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Primary600
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = item.title, fontSize = 14.sp, color = Grey900)
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.value,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Grey900
                    )
                    Text(
                        text = " ${item.unit}",
                        fontSize = 12.sp,
                        color = Grey500
                    )
                    
                    item.score?.let { score ->
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .background(Grey100, RoundedCornerShape(size = 4.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "$score 分",
                                fontSize = 12.sp,
                                color = Grey900
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SPPBScoreCard(sppbScore: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "SPPB 總分", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Grey900)
                Text(text = "（三項分數加總）", fontSize = 12.sp, color = Grey400)
            }
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .background(Grey50, RoundedCornerShape(size = 8.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "$sppbScore",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Grey900
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = "分", fontSize = 14.sp, color = Grey500)
            }
        }
    }
}

@Composable
private fun MeasurementCard(
    title: String,
    value: String,
    unit: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, fontSize = 14.sp, color = Grey900)
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .background(Grey50, RoundedCornerShape(size = 8.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Grey900)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = unit, fontSize = 14.sp, color = Grey500)
            }
        }
    }
}

@Composable
private fun EvaluationCard(riskLevel: RiskLevel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(all = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "總體評估與建議", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Grey900)
                TextButton(onClick = { /* TODO */ }) {
                    Text(text = "測試結果評估表", fontSize = 12.sp, color = Primary600)
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 測試結果
            Column {
                Text(text = "測試結果", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Primary600)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (riskLevel) {
                            RiskLevel.LOW -> Icons.Default.CheckCircle
                            RiskLevel.MEDIUM -> Icons.Default.Warning
                            RiskLevel.HIGH -> Icons.Default.Error
                        },
                        contentDescription = null,
                        tint = riskLevel.foregroundColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = riskLevel.displayText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = riskLevel.foregroundColor
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // 測試建議
            Column {
                Text(text = "測試建議", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Primary600)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = riskLevel.getExamEvaluation(), fontSize = 14.sp, color = Grey900, lineHeight = 22.sp)
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // 專業建議
            Column {
                Text(text = "專業建議", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Primary600)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = riskLevel.getProfessionalAdvice(), fontSize = 14.sp, color = Grey900, lineHeight = 22.sp)
            }
        }
    }
}
