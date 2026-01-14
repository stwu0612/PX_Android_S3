package com.ezcaring.px.ui.screens.subject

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

data class TestTakerDetailResource(
    val ulid: String = "",
    val name: String,
    val idNumber: String,
    val genderType: String,
    val birthDate: String,
    val age: Int,
    val height: Double,
    val weight: Double,
    val testAssistant: TestAssistantInfo? = null,
    val biometricRecord: BiometricInfo? = null
) {
    data class TestAssistantInfo(
        val name: String,
        val employeeIdNumber: String
    )
    
    data class BiometricInfo(
        val gripStrength: Double,
        val calfCircumference: Double
    )
}

enum class SubjectViewMode {
    EDITABLE,
    READ_ONLY,
    READ_ONLY_WITH_EXAM
}

data class SubjectDetailState(
    val subjectDetail: TestTakerDetailResource? = null,
    val viewMode: SubjectViewMode = SubjectViewMode.EDITABLE,
    val hasOngoingTest: Boolean = false,
    val isLoading: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
    state: SubjectDetailState,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onSarcfClick: () -> Unit,
    onBiometricClick: () -> Unit,
    onStartExamClick: () -> Unit,
    onEditAssistantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "受測者資料",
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
                state.subjectDetail?.let { detail ->
                    Column(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // 功能按鈕
                            RehabilitationButtons(
                                onSarcfClick = onSarcfClick,
                                onBiometricClick = onBiometricClick
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // 詳細資訊卡片
                            DetailCard(
                                detail = detail,
                                viewMode = state.viewMode,
                                onEditAssistantClick = onEditAssistantClick
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // 編輯/刪除按鈕
                            if (state.viewMode == SubjectViewMode.EDITABLE) {
                                ActionButtons(
                                    onEditClick = onEditClick,
                                    onDeleteClick = onDeleteClick
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                        
                        // 開始測試按鈕 - 永遠顯示
                        StartExamButton(
                            hasOngoingTest = state.hasOngoingTest,
                            onClick = onStartExamClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RehabilitationButtons(
    onSarcfClick: () -> Unit,
    onBiometricClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        RehabilitationButton(
            icon = Icons.Default.Accessibility,
            title = "SARCF 問卷",
            onClick = onSarcfClick,
            modifier = Modifier.weight(1f)
        )
        RehabilitationButton(
            icon = Icons.Default.MonitorHeart,
            title = "生理量測",
            onClick = onBiometricClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun RehabilitationButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(132.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(all = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = Primary600
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Grey900
            )
        }
    }
}

@Composable
private fun DetailCard(
    detail: TestTakerDetailResource,
    viewMode: SubjectViewMode,
    onEditAssistantClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(all = 20.dp)) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Avatar
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (detail.genderType == "male") Primary100 else Color(0xFFFCE7F3)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = if (detail.genderType == "male") Primary600 else Color(0xFFEC4899),
                        modifier = Modifier.size(32.dp)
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
                        text = "${detail.name} (${detail.age})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Grey900
                    )
                }
            }
            
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 16.dp),
                color = Grey100
            )
            
            // Info Items
            InfoItem(title = "身分證字號", value = maskIdNumber(detail.idNumber))
            InfoItem(title = "性別", value = Gender.fromValue(detail.genderType)?.displayName ?: "-")
            InfoItem(title = "生日", value = detail.birthDate)
            InfoItem(title = "年齡", value = "${detail.age}")
            InfoItem(title = "身高", value = "${detail.height}")
            InfoItem(title = "體重", value = "${detail.weight}")
            
            // 生理量測資料
            if (viewMode == SubjectViewMode.READ_ONLY_WITH_EXAM) {
                detail.biometricRecord?.let { biometric ->
                    InfoItem(title = "握力", value = "${biometric.gripStrength}")
                    InfoItem(title = "小腿圍", value = "${biometric.calfCircumference}")
                }
                
                detail.testAssistant?.let { assistant ->
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 16.dp),
                        color = Grey100
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(text = "測試人員", fontSize = 12.sp, color = Grey500)
                            Text(text = assistant.name, fontSize = 14.sp, color = Grey900)
                        }
                        
                        OutlinedButton(
                            onClick = onEditAssistantClick,
                            shape = RoundedCornerShape(size = 8.dp),
                            border = BorderStroke(1.dp, Grey200)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Grey500
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "編輯", color = Grey900, fontSize = 14.sp)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Column {
                        Text(text = "測試人員編號", fontSize = 12.sp, color = Grey500)
                        Text(text = assistant.employeeIdNumber, fontSize = 14.sp, color = Grey900)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoItem(title: String, value: String) {
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Text(text = title, fontSize = 12.sp, color = Grey500)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, fontSize = 14.sp, color = Grey900)
    }
}

@Composable
private fun ActionButtons(
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PrimaryButton(
            text = "編輯",
            onClick = onEditClick,
            leadingIcon = Icons.Default.Edit,
            style = ButtonStyle.Outlined
        )
        
        Button(
            onClick = onDeleteClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(size = 12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Error500)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "刪除", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun StartExamButton(
    hasOngoingTest: Boolean,
    onClick: () -> Unit
) {
    Column {
        HorizontalDivider(color = Grey200)
        
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = "六項功能測試",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Grey900,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(size = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasOngoingTest) Color.White else Color.Transparent
                ),
                border = if (hasOngoingTest) BorderStroke(1.dp, Primary600) else null
            ) {
                Box(
                    modifier = if (!hasOngoingTest) {
                        Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.horizontalGradient(listOf(GradientStart, GradientEnd)),
                                shape = RoundedCornerShape(size = 12.dp)
                            )
                    } else Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (hasOngoingTest) "繼續測試" else "開始測試",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasOngoingTest) Primary600 else Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (hasOngoingTest) Primary600 else Color.White
                        )
                    }
                }
            }
        }
    }
}

private fun maskIdNumber(idNumber: String): String {
    if (idNumber.length <= 10) return idNumber
    val prefix = idNumber.take(6)
    val suffix = idNumber.takeLast(4)
    val masked = "X".repeat(idNumber.length - 10)
    return "$prefix$masked$suffix"
}
