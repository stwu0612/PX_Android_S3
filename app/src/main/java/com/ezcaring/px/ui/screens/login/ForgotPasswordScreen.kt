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

data class ForgotPasswordState(
    val email: String = "",
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(
    state: ForgotPasswordState = ForgotPasswordState(),
    onEmailChange: (String) -> Unit = {},
    onSubmitClick: () -> Unit = {},
    onBackToLoginClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var email by remember { mutableStateOf(state.email) }
    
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
            
            Spacer(modifier = Modifier.height(40.dp))
            
            // Icon
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(size = 20.dp))
                    .background(Primary100),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LockReset,
                    contentDescription = null,
                    tint = Primary600,
                    modifier = Modifier.size(40.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Title
            Text(
                text = "忘記密碼",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Grey900
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "請輸入您的電子信箱\n我們將發送重設密碼連結給您",
                fontSize = 14.sp,
                color = Grey500,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )
            
            Spacer(modifier = Modifier.height(40.dp))
            
            if (state.isSuccess) {
                // Success Message
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFECFDF5)
                    ),
                    shape = RoundedCornerShape(size = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(all = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Success500,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "郵件已發送！",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Grey900
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "請查看您的信箱 $email\n並點擊連結重設密碼",
                            fontSize = 14.sp,
                            color = Grey500,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                PrimaryButton(
                    text = "返回登入",
                    onClick = onBackToLoginClick,
                    style = ButtonStyle.Gradient,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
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
                
                // Email Field
                PrimaryTextField(
                    value = email,
                    onValueChange = { 
                        email = it
                        onEmailChange(it)
                    },
                    label = "電子信箱",
                    placeholder = "請輸入您註冊的電子信箱",
                    leadingIcon = Icons.Default.Email,
                    keyboardType = KeyboardType.Email,
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(32.dp))
                
                // Submit Button
                PrimaryButton(
                    text = "發送重設連結",
                    onClick = onSubmitClick,
                    isLoading = state.isLoading,
                    enabled = email.isNotBlank() && email.contains("@"),
                    style = ButtonStyle.Gradient,
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Back to Login
                TextButton(onClick = onBackToLoginClick) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = null,
                        tint = Primary600,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "返回登入",
                        fontSize = 14.sp,
                        color = Primary600
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
