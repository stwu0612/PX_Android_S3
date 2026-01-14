package com.ezcaring.px.ui.screens.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ezcaring.px.data.model.AppLanguage
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

data class PersonalSettingsState(
    val name: String = "",
    val email: String = "",
    val currentLanguage: AppLanguage = AppLanguage.CHINESE_TRADITIONAL,
    val isResettingDevice: Boolean = false  // 【v2 新增】
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalSettingsScreen(
    state: PersonalSettingsState,
    onEditProfileClick: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onLanguageSwitchClick: () -> Unit,
    onAppVersionClick: () -> Unit,
    onQnaClick: () -> Unit,
    onSupportClick: () -> Unit,
    onTermsClick: () -> Unit,
    onAboutUsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onResetDeviceClick: () -> Unit = {},  // 【v2 新增】重置遠端機器環境
    modifier: Modifier = Modifier
) {
    // 【v2 新增】重置確認對話框
    var showResetDialog by remember { mutableStateOf(false) }
    
    if (showResetDialog) {
        ResetDeviceConfirmDialog(
            isLoading = state.isResettingDevice,
            onConfirm = {
                onResetDeviceClick()
                // 延遲關閉對話框（等待操作完成）
            },
            onDismiss = { 
                if (!state.isResettingDevice) {
                    showResetDialog = false 
                }
            }
        )
    }
    
    // 【v2 新增】重置完成後關閉對話框
    LaunchedEffect(state.isResettingDevice) {
        if (!state.isResettingDevice && showResetDialog) {
            // 操作完成，延遲關閉
            kotlinx.coroutines.delay(500)
            showResetDialog = false
        }
    }
    
    Scaffold(
        topBar = {
            PrimaryToolbar(title = "個人設定")
        },
        containerColor = Color.White
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Header Background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Primary100, Color.White)
                        )
                    )
            )
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = (-64).dp)
            ) {
                // Profile Card
                ProfileCard(
                    name = state.name,
                    email = state.email,
                    onEditClick = onEditProfileClick,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Settings List
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            color = Color.White,
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        )
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // 【v2 新增】重置遠端機器環境
                    SettingsItem(
                        title = "重置遠端機器環境",
                        subtitle = "釋放 Jetson 資源並重新啟動服務",
                        icon = Icons.Default.Refresh,
                        iconTint = Warning500,
                        onClick = { showResetDialog = true }
                    )
                    PrimaryDivider()
                    
                    SettingsItem(
                        title = "修改密碼",
                        onClick = onChangePasswordClick
                    )
                    PrimaryDivider()
                    
                    SettingsItem(
                        title = "語言切換",
                        onClick = onLanguageSwitchClick,
                        trailingText = state.currentLanguage.displayName
                    )
                    PrimaryDivider()
                    
                    SettingsItem(
                        title = "APP 版本資訊",
                        onClick = onAppVersionClick
                    )
                    PrimaryDivider()
                    
                    SettingsItem(
                        title = "常見問題",
                        onClick = onQnaClick
                    )
                    PrimaryDivider()
                    
                    SettingsItem(
                        title = "客服與支援",
                        onClick = onSupportClick
                    )
                    PrimaryDivider()
                    
                    SettingsItem(
                        title = "服務條款",
                        onClick = onTermsClick
                    )
                    PrimaryDivider()
                    
                    SettingsItem(
                        title = "關於我們",
                        onClick = onAboutUsClick
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // Logout Button
                    PrimaryButton(
                        text = "登出",
                        onClick = onLogoutClick,
                        style = ButtonStyle.Outlined,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Delete Account
                    TextButton(
                        onClick = onDeleteAccountClick,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = "刪除帳號",
                            color = Error500,
                            fontSize = 14.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

/**
 * 【v2 新增】重置設備確認對話框
 */
@Composable
private fun ResetDeviceConfirmDialog(
    isLoading: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = { if (!isLoading) onDismiss() }) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 圖標
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(Warning100, RoundedCornerShape(32.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = Warning600,
                        modifier = Modifier.size(32.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "重置遠端機器環境",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Grey900
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = "此操作將會：\n• 釋放 Jetson 的影片和記憶體資源\n• 重新啟動 Pose Detection 服務\n• 重置所有測試狀態",
                    fontSize = 14.sp,
                    color = Grey600,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "此操作大約需要 30 秒完成",
                    fontSize = 12.sp,
                    color = Grey400
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                if (isLoading) {
                    // 重置中狀態
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Primary600,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "正在重置中...",
                            fontSize = 14.sp,
                            color = Primary600
                        )
                    }
                } else {
                    // 按鈕區
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                        
                        Button(
                            onClick = onConfirm,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Warning500
                            )
                        ) {
                            Text("確認重置", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(
    name: String,
    email: String,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Grey900
                )
                
                TextButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Primary600
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "編輯", color = Primary600, fontSize = 14.sp)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "電子信箱",
                    fontSize = 14.sp,
                    color = Grey500
                )
                Text(
                    text = email,
                    fontSize = 14.sp,
                    color = Grey900
                )
            }
        }
    }
}

/**
 * 【v2 修改】SettingsItem 支援 icon 和 subtitle
 */
@Composable
private fun SettingsItem(
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = Grey500,
    trailingText: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            
            Column {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    color = Grey900
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = Grey500
                    )
                }
            }
        }
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (trailingText != null) {
                Text(
                    text = trailingText,
                    fontSize = 14.sp,
                    color = Grey500
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Grey400
            )
        }
    }
}

// 【v2 新增】Warning 顏色
private val Warning100 = Color(0xFFFFF7ED)
private val Warning500 = Color(0xFFF97316)
private val Warning600 = Color(0xFFEA580C)

// ============== 編輯個人資料頁面 ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    name: String,
    onNameChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "編輯個人資料",
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(all = 16.dp)
        ) {
            PrimaryCard {
                PrimaryTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = "姓名",
                    placeholder = "請輸入姓名"
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            PrimaryButton(
                text = "儲存",
                onClick = onSaveClick,
                isLoading = isLoading,
                enabled = name.isNotEmpty()
            )
        }
    }
}

// ============== 修改密碼頁面 ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangePasswordScreen(
    currentPassword: String,
    newPassword: String,
    confirmPassword: String,
    onCurrentPasswordChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "修改密碼",
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(all = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            PrimaryCard {
                Column {
                    PrimaryTextField(
                        value = currentPassword,
                        onValueChange = onCurrentPasswordChange,
                        label = "目前密碼",
                        placeholder = "請輸入目前密碼",
                        isPassword = true
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    PrimaryTextField(
                        value = newPassword,
                        onValueChange = onNewPasswordChange,
                        label = "新密碼",
                        placeholder = "請輸入新密碼",
                        isPassword = true
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    PrimaryTextField(
                        value = confirmPassword,
                        onValueChange = onConfirmPasswordChange,
                        label = "確認新密碼",
                        placeholder = "請再次輸入新密碼",
                        isPassword = true,
                        isError = confirmPassword.isNotEmpty() && confirmPassword != newPassword,
                        errorMessage = if (confirmPassword.isNotEmpty() && confirmPassword != newPassword) "密碼不一致" else null
                    )
                }
            }
            
            errorMessage?.let {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = it,
                    color = Error500,
                    fontSize = 14.sp
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            PrimaryButton(
                text = "儲存",
                onClick = onSaveClick,
                isLoading = isLoading,
                enabled = currentPassword.isNotEmpty() && 
                         newPassword.isNotEmpty() && 
                         newPassword == confirmPassword
            )
        }
    }
}

// ============== 關於我們頁面 ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutUsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "關於我們",
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(all = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            
            // Logo
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(Primary600, RoundedCornerShape(size = 20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PX",
                    color = Color.White,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "EzCaring 體適能評估系統",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Grey900
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "版本 1.0.0",
                fontSize = 14.sp,
                color = Grey500
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            PrimaryCard {
                Column {
                    Text(
                        text = "EzCaring 致力於提供專業的體適能評估解決方案，透過先進的 AI 技術與精密的感測設備，幫助醫療機構與照護單位進行準確、有效率的體適能檢測。",
                        fontSize = 14.sp,
                        color = Grey700,
                        lineHeight = 22.sp
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row {
                        Text(text = "官方網站：", fontSize = 14.sp, color = Grey500)
                        Text(text = "www.ezcaring.com", fontSize = 14.sp, color = Primary600)
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row {
                        Text(text = "客服信箱：", fontSize = 14.sp, color = Grey500)
                        Text(text = "support@ezcaring.com", fontSize = 14.sp, color = Primary600)
                    }
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            Text(
                text = "© 2025 EzCaring. All rights reserved.",
                fontSize = 12.sp,
                color = Grey400
            )
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private val Grey700 = Color(0xFF374151)
