package com.ezcaring.px.ui.screens.subject

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

data class BiometricState(
    val height: String = "",
    val weight: String = "",
    val bloodPressureSystolic: String = "",
    val bloodPressureDiastolic: String = "",
    val heartRate: String = "",
    val gripStrength: String = "",
    val calfCircumference: String = "",
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BiometricScreen(
    subjectName: String,
    state: BiometricState,
    onHeightChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onSystolicChange: (String) -> Unit,
    onDiastolicChange: (String) -> Unit,
    onHeartRateChange: (String) -> Unit,
    onGripStrengthChange: (String) -> Unit,
    onCalfCircumferenceChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "生理量測",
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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(all = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 受測者名稱
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(size = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = Primary50)
                ) {
                    Row(
                        modifier = Modifier.padding(all = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Primary600
                        )
                        Text(
                            text = "受測者：$subjectName",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Primary800
                        )
                    }
                }
                
                // 身體基本數據
                SectionTitle(title = "身體基本數據")
                
                BiometricInputCard(
                    icon = Icons.Default.Height,
                    title = "身高",
                    value = state.height,
                    onValueChange = onHeightChange,
                    unit = "cm",
                    placeholder = "請輸入身高"
                )
                
                BiometricInputCard(
                    icon = Icons.Default.MonitorWeight,
                    title = "體重",
                    value = state.weight,
                    onValueChange = onWeightChange,
                    unit = "kg",
                    placeholder = "請輸入體重"
                )
                
                // 心血管數據
                SectionTitle(title = "心血管數據")
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(size = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(all = 16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = Primary600
                            )
                            Text(
                                text = "血壓",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Grey700
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = state.bloodPressureSystolic,
                                onValueChange = onSystolicChange,
                                modifier = Modifier.weight(1f),
                                label = { Text("收縮壓") },
                                suffix = { Text("mmHg") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Primary600,
                                    focusedLabelColor = Primary600
                                )
                            )
                            
                            OutlinedTextField(
                                value = state.bloodPressureDiastolic,
                                onValueChange = onDiastolicChange,
                                modifier = Modifier.weight(1f),
                                label = { Text("舒張壓") },
                                suffix = { Text("mmHg") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Primary600,
                                    focusedLabelColor = Primary600
                                )
                            )
                        }
                    }
                }
                
                BiometricInputCard(
                    icon = Icons.Default.MonitorHeart,
                    title = "心率",
                    value = state.heartRate,
                    onValueChange = onHeartRateChange,
                    unit = "bpm",
                    placeholder = "請輸入心率"
                )
                
                // 肌力數據
                SectionTitle(title = "肌力數據")
                
                BiometricInputCard(
                    icon = Icons.Default.FitnessCenter,
                    title = "握力",
                    value = state.gripStrength,
                    onValueChange = onGripStrengthChange,
                    unit = "kg",
                    placeholder = "請輸入握力"
                )
                
                BiometricInputCard(
                    icon = Icons.Default.Straighten,
                    title = "小腿圍",
                    value = state.calfCircumference,
                    onValueChange = onCalfCircumferenceChange,
                    unit = "cm",
                    placeholder = "請輸入小腿圍"
                )
                
                // 錯誤訊息
                state.errorMessage?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 14.sp
                    )
                }
                
                // 成功訊息
                if (state.isSaved) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(size = 12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                    ) {
                        Row(
                            modifier = Modifier.padding(all = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF4CAF50)
                            )
                            Text(
                                text = "資料已儲存",
                                color = Color(0xFF2E7D32),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(20.dp))
            }
            
            // 儲存按鈕
            Button(
                onClick = onSaveClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .height(52.dp),
                enabled = !state.isLoading,
                shape = RoundedCornerShape(size = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Primary600)
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "儲存",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = Grey800,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun BiometricInputCard(
    icon: ImageVector,
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    unit: String,
    placeholder: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(all = 16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Primary600
                )
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Grey700
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(placeholder) },
                suffix = { Text(unit) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary600,
                    focusedLabelColor = Primary600
                )
            )
        }
    }
}
