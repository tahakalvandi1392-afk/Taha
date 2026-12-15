package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.RasaBrandMark
import com.example.ui.viewmodel.AuthStep
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.AuthViewModel

@Composable
fun AuthFlowRoot(
    uiState: AuthUiState,
    viewModel: AuthViewModel
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            when (uiState.step) {
                AuthStep.WELCOME -> WelcomeScreen(
                    onLoginClick = { viewModel.navigateTo(AuthStep.LOGIN) },
                    onSignUpClick = { viewModel.navigateTo(AuthStep.SIGNUP) }
                )
                AuthStep.LOGIN -> LoginScreen(
                    uiState = uiState,
                    onBack = { viewModel.navigateTo(AuthStep.WELCOME) },
                    onGoToSignUp = { viewModel.navigateTo(AuthStep.SIGNUP) },
                    onLogin = viewModel::login,
                    onRequestPasswordReset = viewModel::requestPasswordReset
                )
                AuthStep.SIGNUP -> SignUpScreen(
                    uiState = uiState,
                    onBack = { viewModel.navigateTo(AuthStep.WELCOME) },
                    onGoToLogin = { viewModel.navigateTo(AuthStep.LOGIN) },
                    onSubmitSignUp = viewModel::startSignUp
                )
            }
        }
    }

    // OTP Verification Dialog for Sign Up
    uiState.pendingSignUp?.let { pending ->
        var otpInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::cancelPendingSignUp,
            title = { Text("تأیید حساب کاربری") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "کد تأیید برای ${pending.email ?: pending.phone} صادر شد:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Text(
                            text = "کد تأیید شما: ${pending.verificationCode}",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = { otpInput = it },
                        label = { Text("کد ۶ رقمی را وارد کنید") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("signup_otp_input")
                    )
                    uiState.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmSignUpCode(otpInput) },
                    modifier = Modifier.testTag("signup_otp_confirm")
                ) {
                    Text("تأیید و ورود")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelPendingSignUp) {
                    Text("انصراف")
                }
            }
        )
    }

    // Two-Factor Auth Dialog
    uiState.pendingTwoFactorUser?.let { user ->
        var pinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::dismissTwoFactor,
            title = { Text("تأیید هویت دومرحله‌ای") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("لطفاً پین امنیتی حساب @${user.username} را وارد کنید:")
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text("پین دومرحله‌ای") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().testTag("two_fa_input")
                    )
                    uiState.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.verifyTwoFactor(pinInput) }) {
                    Text("تأیید ورود")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissTwoFactor) { Text("بازگشت") }
            }
        )
    }

    // Forgot Password Dialog
    uiState.forgotPasswordCode?.let { resetCode ->
        var codeInput by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::dismissForgotPassword,
            title = { Text("بازیابی رمز عبور") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Text(
                            text = "کد بازیابی امنیتی: $resetCode",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        label = { Text("کد بازیابی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("رمز عبور جدید (حداقل ۶ کاراکتر)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    uiState.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.completePasswordReset(codeInput, newPassword) }) {
                    Text("تغییر رمز")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissForgotPassword) { Text("بستن") }
            }
        )
    }
}

@Composable
private fun WelcomeScreen(
    onLoginClick: () -> Unit,
    onSignUpClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_welcome_hero),
                    contentDescription = "تصویر خوشامدگویی پیام‌رسان رسا",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xCC062E33))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RasaBrandMark(size = 48.dp, tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "پیام‌رسان رسا",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "سریع، مینیمال و امن برای گفتگوی روزمره و تیمی",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            FeatureHighlightCard(
                icon = Icons.Filled.Lock,
                title = "امنیت سرتاسری و حریم خصوصی کامل",
                subtitle = "احراز هویت امن، تأیید دومرحله‌ای، مدیریت نشست‌ها و رمزنگاری پیام‌ها"
            )
            Spacer(Modifier.height(10.dp))
            FeatureHighlightCard(
                icon = Icons.Filled.Bolt,
                title = "پیام‌رسانی لحظه‌ای و پشتیبانی آفلاین",
                subtitle = "ارسال پیام متنی، صوتی، نظرسنجی، فایل، موقعیت مکانی و زمان‌بندی ارسال"
            )
            Spacer(Modifier.height(10.dp))
            FeatureHighlightCard(
                icon = Icons.Filled.Groups,
                title = "گروه‌ها، کانال‌ها، تماس و مدیریت هوشمند",
                subtitle = "تماس صوتی و تصویری، بهینه‌سازی مصرف اینترنت و پنل مدیریت یکپارچه"
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onLoginClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("welcome_login_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("ورود به حساب کاربری", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onSignUpClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("welcome_signup_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("ساخت حساب جدید", style = MaterialTheme.typography.labelLarge)
            }
            Text(
                text = "حساب‌های آماده آزمایشی: admin@rasa.ir یا ali@rasa.ir (رمز: 123456)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun FeatureHighlightCard(icon: ImageVector, title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun LoginScreen(
    uiState: AuthUiState,
    onBack: () -> Unit,
    onGoToSignUp: () -> Unit,
    onLogin: (String, String, Boolean) -> Unit,
    onRequestPasswordReset: (String) -> Unit
) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(true) }
    var showForgotPrompt by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("login_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text("ورود به رسا", style = MaterialTheme.typography.headlineMedium)
        }

        Text(
            text = "با ایمیل، نام کاربری یا شماره تلفن وارد شوید.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        AnimatedVisibility(visible = uiState.infoMessage != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Text(
                    text = uiState.infoMessage.orEmpty(),
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        OutlinedTextField(
            value = identifier,
            onValueChange = { identifier = it },
            label = { Text("ایمیل، نام کاربری (@) یا شماره تلفن") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("login_identifier_input")
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("رمز عبور") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "نمایش یا مخفی‌کردن رمز"
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("login_password_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { rememberMe = !rememberMe }
            ) {
                Checkbox(checked = rememberMe, onCheckedChange = { rememberMe = it })
                Text("مرا به خاطر بسپار", style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = { showForgotPrompt = true }) {
                Text("فراموشی رمز عبور؟")
            }
        }

        uiState.errorMessage?.let { err ->
            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Button(
            onClick = { onLogin(identifier, password, rememberMe) },
            enabled = !uiState.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("login_submit_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Text("ورود به پیام‌رسان")
            }
        }

        // Quick account chips for easy testing of multiple real accounts
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ورود سریع با حساب‌های آماده (رمز 123456):", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onLogin("admin@rasa.ir", "123456", true) },
                        modifier = Modifier.weight(1f).testTag("quick_login_admin")
                    ) {
                        Text("سارا (مدیر)")
                    }
                    OutlinedButton(
                        onClick = { onLogin("ali@rasa.ir", "123456", true) },
                        modifier = Modifier.weight(1f).testTag("quick_login_ali")
                    ) {
                        Text("علی (کاربر)")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("حساب کاربری ندارید؟", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onGoToSignUp) { Text("ثبت‌نام کنید") }
        }
    }

    if (showForgotPrompt) {
        var resetId by remember { mutableStateOf(identifier) }
        AlertDialog(
            onDismissRequest = { showForgotPrompt = false },
            title = { Text("درخواست بازیابی رمز") },
            text = {
                OutlinedTextField(
                    value = resetId,
                    onValueChange = { resetId = it },
                    label = { Text("ایمیل، نام کاربری یا شماره تلفن") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    showForgotPrompt = false
                    onRequestPasswordReset(resetId)
                }) {
                    Text("ارسال کد بازیابی")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPrompt = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun SignUpScreen(
    uiState: AuthUiState,
    onBack: () -> Unit,
    onGoToLogin: () -> Unit,
    onSubmitSignUp: (String, String, String?, String?, String, String) -> Unit
) {
    var useEmail by remember { mutableStateOf(true) }
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var contactInput by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("signup_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text("ساخت حساب جدید", style = MaterialTheme.typography.headlineMedium)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = useEmail,
                onClick = { useEmail = true; contactInput = "" },
                label = { Text("ثبت‌نام با ایمیل") }
            )
            FilterChip(
                selected = !useEmail,
                onClick = { useEmail = false; contactInput = "" },
                label = { Text("ثبت‌نام با شماره تلفن") }
            )
        }

        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("نام و نام خانوادگی") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("signup_fullname_input")
        )

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("نام کاربری اختصاصی (انگلیسی بدون @)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("signup_username_input")
        )

        OutlinedTextField(
            value = contactInput,
            onValueChange = { contactInput = it },
            label = { Text(if (useEmail) "نشانی ایمیل" else "شماره تلفن همراه") },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (useEmail) KeyboardType.Email else KeyboardType.Phone
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("signup_contact_input")
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("رمز عبور (حداقل ۶ کاراکتر)") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "نمایش رمز"
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("signup_password_input")
        )

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("تکرار رمز عبور") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth().testTag("signup_confirm_password_input")
        )

        uiState.errorMessage?.let { err ->
            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Button(
            onClick = {
                onSubmitSignUp(
                    fullName,
                    username,
                    if (useEmail) contactInput else null,
                    if (!useEmail) contactInput else null,
                    password,
                    confirmPassword
                )
            },
            enabled = !uiState.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("signup_submit_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("ادامه و دریافت کد تأیید")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("قبلاً ثبت‌نام کرده‌اید؟", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onGoToLogin) { Text("وارد شوید") }
        }
    }
}
