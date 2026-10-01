package shuzuko.home.ui.screens.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import shuzuko.home.domain.model.OtpSendResult
import shuzuko.home.domain.repository.AuthRepository

class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    fun onPhoneChanged(phone: String) {
        val filtered = phone.filter { it.isDigit() || it == '+' }
        _uiState.update { it.copy(phoneNumber = filtered, errorMessage = null) }
    }

    fun onOtpChanged(otp: String) {
        val digits = otp.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(otpCode = digits, errorMessage = null) }
    }

    fun onNameChanged(name: String) {
        _uiState.update { it.copy(userName = name, errorMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun backToPhoneInput() {
        countdownJob?.cancel()
        _uiState.update {
            it.copy(
                step = PhoneAuthStep.PHONE_INPUT,
                otpCode = "",
                errorMessage = null,
                isLoading = false
            )
        }
    }

    fun sendOtp(activity: Activity) {
        val raw = _uiState.value.phoneNumber.trim().replace(" ", "").replace("-", "")

        val isValid = (raw.startsWith("0") && raw.length == 10 && raw.all { it.isDigit() }) ||
                      (raw.startsWith("+84") && raw.length == 12 && raw.drop(1).all { it.isDigit() }) ||
                      (raw.startsWith("+") && raw.length in 10..15 && raw.drop(1).all { it.isDigit() })

        if (!isValid) {
            _uiState.update {
                it.copy(errorMessage = "Số điện thoại không hợp lệ (phải gồm 10 chữ số bắt đầu bằng số 0)")
            }
            return
        }

        // Tự động chuyển đổi đầu số 0 sang mã quốc tế +84 cho Firebase Authentication
        val e164Phone = when {
            raw.startsWith("+") -> raw
            raw.startsWith("0") -> "+84" + raw.substring(1)
            else -> "+84$raw"
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    phoneNumber = raw
                )
            }

            authRepository.sendPhoneOtp(e164Phone, activity).collect { result ->
                when (result) {
                    is OtpSendResult.Loading -> {
                        _uiState.update { it.copy(isLoading = true) }
                    }
                    is OtpSendResult.CodeSent -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                verificationId = result.verificationId,
                                step = PhoneAuthStep.OTP_VERIFICATION,
                                resendCountdown = 60,
                                isResendEnabled = false,
                                successMessage = "Mã OTP đã được gửi!"
                            )
                        }
                        startCountdown()
                    }
                    is OtpSendResult.AutoVerified -> {
                        val user = result.user
                        _uiState.update { it.copy(isLoading = false) }
                        if (user.displayName.isBlank()) {
                            _uiState.update { it.copy(step = PhoneAuthStep.NAME_SETUP) }
                        } else {
                            _uiState.update { it.copy(isSuccessNavigating = true) }
                        }
                    }
                    is OtpSendResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = result.message
                            )
                        }
                    }
                }
            }
        }
    }

    fun resendOtp(activity: Activity) {
        if (!_uiState.value.isResendEnabled) return
        sendOtp(activity)
    }

    fun verifyOtp() {
        val state = _uiState.value
        val otp = state.otpCode.trim()

        if (otp.length != 6) {
            _uiState.update { it.copy(errorMessage = "Vui lòng nhập đủ 6 chữ số mã OTP") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.verifyOtp(state.verificationId, otp)

            result.fold(
                onSuccess = { user ->
                    _uiState.update { it.copy(isLoading = false) }
                    if (user.displayName.isBlank()) {
                        // New user or has no name yet -> Ask to set name
                        _uiState.update { it.copy(step = PhoneAuthStep.NAME_SETUP) }
                    } else {
                        _uiState.update { it.copy(isSuccessNavigating = true) }
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Mã OTP không đúng hoặc đã hết hạn"
                        )
                    }
                }
            )
        }
    }

    fun submitName() {
        val name = _uiState.value.userName.trim()
        if (name.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Vui lòng nhập họ và tên của bạn") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.updateUserName(name)

            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSuccessNavigating = true,
                            successMessage = "Thiết lập thành công!"
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Không thể lưu thông tin"
                        )
                    }
                }
            )
        }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (sec in 60 downTo 1) {
                _uiState.update { it.copy(resendCountdown = sec, isResendEnabled = false) }
                delay(1000)
            }
            _uiState.update { it.copy(resendCountdown = 0, isResendEnabled = true) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoginViewModel(authRepository) as T
        }
    }
}
