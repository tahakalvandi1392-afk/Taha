package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.DatabaseSeeder
import com.example.data.local.PreferencesManager
import com.example.data.local.RasaDatabase
import com.example.data.local.UserEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.LoginOutcome
import com.example.data.repository.PendingSignUp
import com.example.data.security.SecurityUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthStep {
    WELCOME,
    LOGIN,
    SIGNUP
}

data class AuthUiState(
    val isInitializing: Boolean = true,
    val step: AuthStep = AuthStep.WELCOME,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val pendingSignUp: PendingSignUp? = null,
    val pendingTwoFactorUser: UserEntity? = null,
    val pendingTwoFactorRemember: Boolean = true,
    val forgotPasswordCode: String? = null,
    val forgotPasswordIdentifier: String? = null
)

class AuthViewModel(
    private val db: RasaDatabase,
    private val prefs: PreferencesManager,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val appPreferences: StateFlow<AppPreferences> = prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    private val _authenticatedUserId = MutableStateFlow<String?>(null)
    val authenticatedUserId: StateFlow<String?> = _authenticatedUserId.asStateFlow()

    init {
        viewModelScope.launch {
            DatabaseSeeder.seedIfEmpty(db)
            val initialPrefs = prefs.preferencesFlow.first()
            val savedId = initialPrefs.activeUserId
            if (savedId != null && initialPrefs.rememberMe) {
                val user = db.userDao().getUserById(savedId)
                if (user != null && !user.isBlockedBySystem) {
                    _authenticatedUserId.value = user.id
                } else {
                    prefs.setSession(null, rememberMe = false)
                }
            }
            _uiState.update { it.copy(isInitializing = false) }
        }
    }

    fun navigateTo(step: AuthStep) {
        _uiState.update { it.copy(step = step, errorMessage = null, infoMessage = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun login(identifier: String, password: String, rememberMe: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val outcome = authRepository.login(identifier, password, rememberMe)) {
                is LoginOutcome.Success -> {
                    _authenticatedUserId.value = outcome.user.id
                    _uiState.update { it.copy(isLoading = false, pendingTwoFactorUser = null) }
                }
                is LoginOutcome.NeedsTwoFactor -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingTwoFactorUser = outcome.user,
                            pendingTwoFactorRemember = rememberMe
                        )
                    }
                }
                is LoginOutcome.Failure -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = outcome.message) }
                }
            }
        }
    }

    fun verifyTwoFactor(pin: String) {
        val user = _uiState.value.pendingTwoFactorUser ?: return
        val remember = _uiState.value.pendingTwoFactorRemember
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val outcome = authRepository.verifyTwoFactorAndLogin(user, pin, remember)) {
                is LoginOutcome.Success -> {
                    _authenticatedUserId.value = outcome.user.id
                    _uiState.update { it.copy(isLoading = false, pendingTwoFactorUser = null) }
                }
                is LoginOutcome.Failure -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = outcome.message) }
                }
                is LoginOutcome.NeedsTwoFactor -> Unit
            }
        }
    }

    fun dismissTwoFactor() {
        _uiState.update { it.copy(pendingTwoFactorUser = null, errorMessage = null) }
    }

    fun startSignUp(
        fullName: String,
        username: String,
        email: String?,
        phone: String?,
        password: String,
        confirmPassword: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.prepareSignUp(fullName, username, email, phone, password, confirmPassword)
            result.onSuccess { pending ->
                _uiState.update { it.copy(isLoading = false, pendingSignUp = pending) }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
            }
        }
    }

    fun confirmSignUpCode(code: String) {
        val pending = _uiState.value.pendingSignUp ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.completeSignUp(pending, code)
                .onSuccess { user ->
                    _authenticatedUserId.value = user.id
                    _uiState.update { it.copy(isLoading = false, pendingSignUp = null) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun cancelPendingSignUp() {
        _uiState.update { it.copy(pendingSignUp = null, errorMessage = null) }
    }

    fun requestPasswordReset(identifier: String) {
        viewModelScope.launch {
            val clean = identifier.trim().removePrefix("@")
            val user = db.userDao().findUserForLogin(clean)
            if (user == null) {
                _uiState.update { it.copy(errorMessage = "حساب کاربری با این مشخصات پیدا نشد") }
            } else {
                val otp = SecurityUtils.generateOtpCode()
                _uiState.update {
                    it.copy(
                        forgotPasswordCode = otp,
                        forgotPasswordIdentifier = clean,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun completePasswordReset(code: String, newPassword: String) {
        val expected = _uiState.value.forgotPasswordCode ?: return
        val identifier = _uiState.value.forgotPasswordIdentifier ?: return
        if (code.trim() != expected) {
            _uiState.update { it.copy(errorMessage = "کد بازیابی نادرست است") }
            return
        }
        viewModelScope.launch {
            authRepository.resetPassword(identifier, newPassword)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            forgotPasswordCode = null,
                            forgotPasswordIdentifier = null,
                            errorMessage = null,
                            infoMessage = "رمز عبور شما با موفقیت تغییر یافت. اکنون وارد شوید."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
        }
    }

    fun dismissForgotPassword() {
        _uiState.update { it.copy(forgotPasswordCode = null, forgotPasswordIdentifier = null, errorMessage = null) }
    }

    fun logout() {
        val currentId = _authenticatedUserId.value
        viewModelScope.launch {
            authRepository.logout(currentId)
            _authenticatedUserId.value = null
            _uiState.update { AuthUiState(isInitializing = false, step = AuthStep.WELCOME) }
        }
    }

    fun deleteAccount() {
        val currentId = _authenticatedUserId.value ?: return
        viewModelScope.launch {
            authRepository.deleteAccount(currentId)
            _authenticatedUserId.value = null
            _uiState.update { AuthUiState(isInitializing = false, step = AuthStep.WELCOME) }
        }
    }
}
