package com.ezcaring.px.ui.screens.login

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

data class LoginState(
    val email: String = "",
    val password: String = "",
    val rememberMe: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@Composable
fun LoginScreen(
    state: LoginState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRememberMeChange: (Boolean) -> Unit,
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onSocialLoginClick: (SocialLoginType) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Grey50)
            .verticalScroll(scrollState)
    ) {
        // Header with Logo
        HeaderSection()
        
        // Input Fields
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
        ) {
            PrimaryTextField(
                value = state.email,
                onValueChange = onEmailChange,
                placeholder = "電子信箱",
                leadingIcon = Icons.Default.Email,
                keyboardType = KeyboardType.Email
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            PrimaryTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                placeholder = "密碼",
                leadingIcon = Icons.Default.Lock,
                isPassword = true
            )
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Remember Me & Forgot Password
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrimaryCheckbox(
                    text = "保持登入狀態",
                    checked = state.rememberMe,
                    onCheckedChange = onRememberMeChange
                )
                
                TextButton(onClick = onForgotPasswordClick) {
                    Text(
                        text = "忘記密碼？",
                        color = Primary600,
                        fontSize = 14.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(28.dp))
            
            // Login Button
            PrimaryButton(
                text = "登入",
                onClick = onLoginClick,
                isLoading = state.isLoading,
                style = ButtonStyle.Gradient
            )
            
            // Error Message
            state.errorMessage?.let {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = it,
                    color = Error500,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            Spacer(modifier = Modifier.height(28.dp))
            
            // Register Link
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = onRegisterClick) {
                    Text(
                        text = "註冊帳號",
                        color = Primary600,
                        fontSize = 14.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(28.dp))
            
            // Divider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = Grey200)
                Text(
                    text = "  其他登入方式  ",
                    color = Grey400,
                    fontSize = 12.sp
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = Grey200)
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Social Login Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                SocialLoginButton(
                    type = SocialLoginType.APPLE,
                    onClick = { onSocialLoginClick(SocialLoginType.APPLE) }
                )
                Spacer(modifier = Modifier.width(20.dp))
                SocialLoginButton(
                    type = SocialLoginType.GOOGLE,
                    onClick = { onSocialLoginClick(SocialLoginType.GOOGLE) }
                )
                Spacer(modifier = Modifier.width(20.dp))
                SocialLoginButton(
                    type = SocialLoginType.LINE,
                    onClick = { onSocialLoginClick(SocialLoginType.LINE) }
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun HeaderSection() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(375f / 240f)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Primary100, Grey50)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Logo placeholder
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(size = 16.dp))
                    .background(Primary600),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PX",
                    color = Color.White,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "EzCaring 體適能\n評估系統",
                color = Grey900,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                lineHeight = 26.sp
            )
        }
    }
}

@Composable
private fun SocialLoginButton(
    type: SocialLoginType,
    onClick: () -> Unit
) {
    val backgroundColor = when (type) {
        SocialLoginType.APPLE -> Color.Black
        SocialLoginType.GOOGLE -> Color.White
        SocialLoginType.LINE -> Color(0xFF00C300)
    }
    
    val textColor = when (type) {
        SocialLoginType.GOOGLE -> Grey900
        else -> Color.White
    }
    
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(
                width = if (type == SocialLoginType.GOOGLE) 1.dp else 0.dp,
                color = if (type == SocialLoginType.GOOGLE) Grey200 else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = when (type) {
                SocialLoginType.APPLE -> ""
                SocialLoginType.GOOGLE -> "G"
                SocialLoginType.LINE -> "L"
            },
            color = textColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

enum class SocialLoginType {
    APPLE, GOOGLE, LINE
}
