package com.ezcaring.px.ui.screens.login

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

data class RegisterState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    state: RegisterState = RegisterState(),
    onNameChange: (String) -> Unit = {},
    onEmailChange: (String) -> Unit = {},
    onPasswordChange: (String) -> Unit = {},
    onConfirmPasswordChange: (String) -> Unit = {},
    onRegisterClick: () -> Unit = {},
    onBackToLoginClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf(state.name) }
    var email by remember { mutableStateOf(state.email) }
    var password by remember { mutableStateOf(state.password) }
    var confirmPassword by remember { mutableStateOf(state.confirmPassword) }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Primary100, Color.White),
                    startY = 0f,
                    endY = 600f
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))
            
            // Back Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(onClick = onBackToLoginClick) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "返回",
                        tint = Grey800
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Logo
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(size = 20.dp))
                    .background(Primary600),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PX",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Title
            Text(
                text = "建立帳號",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Grey900
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "請填寫以下資料完成註冊",
                fontSize = 14.sp,
                color = Grey500,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Error Message
            state.errorMessage?.let { error ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Error50),
                    shape = RoundedCornerShape(size = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(all = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = null,
                            tint = Error500,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = error,
                            color = Error500,
                            fontSize = 14.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // Name Field
            PrimaryTextField(
                value = name,
                onValueChange = { 
                    name = it
                    onNameChange(it)
                },
                label = "姓名",
                placeholder = "請輸入您的姓名",
                leadingIcon = Icons.Default.Person,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Email Field
            PrimaryTextField(
                value = email,
                onValueChange = { 
                    email = it
                    onEmailChange(it)
                },
                label = "電子信箱",
                placeholder = "請輸入電子信箱",
                leadingIcon = Icons.Default.Email,
                keyboardType = KeyboardType.Email,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Password Field
            PrimaryTextField(
                value = password,
                onValueChange = { 
                    password = it
                    onPasswordChange(it)
                },
                label = "密碼",
                placeholder = "請輸入密碼 (至少6位)",
                leadingIcon = Icons.Default.Lock,
                isPassword = true,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Confirm Password Field
            PrimaryTextField(
                value = confirmPassword,
                onValueChange = { 
                    confirmPassword = it
                    onConfirmPasswordChange(it)
                },
                label = "確認密碼",
                placeholder = "請再次輸入密碼",
                leadingIcon = Icons.Default.Lock,
                isPassword = true,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Password Requirements
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Grey50),
                shape = RoundedCornerShape(size = 8.dp)
            ) {
                Column(modifier = Modifier.padding(all = 12.dp)) {
                    Text(
                        text = "密碼要求：",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Grey800
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    PasswordRequirementRow(
                        text = "至少 6 個字元",
                        isMet = password.length >= 6
                    )
                    PasswordRequirementRow(
                        text = "包含英文字母",
                        isMet = password.any { it.isLetter() }
                    )
                    PasswordRequirementRow(
                        text = "包含數字",
                        isMet = password.any { it.isDigit() }
                    )
                    PasswordRequirementRow(
                        text = "密碼一致",
                        isMet = password.isNotEmpty() && password == confirmPassword
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Register Button
            PrimaryButton(
                text = "註冊",
                onClick = onRegisterClick,
                isLoading = state.isLoading,
                enabled = name.isNotBlank() && 
                         email.isNotBlank() && 
                         password.length >= 6 &&
                         password == confirmPassword,
                style = ButtonStyle.Gradient,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Back to Login
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "已經有帳號？",
                    fontSize = 14.sp,
                    color = Grey500
                )
                TextButton(onClick = onBackToLoginClick) {
                    Text(
                        text = "登入",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Primary600
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun PasswordRequirementRow(
    text: String,
    isMet: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Icon(
            imageVector = if (isMet) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isMet) Success500 else Grey400,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            color = if (isMet) Success500 else Grey500
        )
    }
}
