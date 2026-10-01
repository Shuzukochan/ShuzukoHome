package shuzuko.home.ui.screens.auth

enum class PhoneAuthStep {
    PHONE_INPUT,
    OTP_VERIFICATION,
    NAME_SETUP
}

data class LoginUiState(
    val step: PhoneAuthStep = PhoneAuthStep.PHONE_INPUT,
    val phoneNumber: String = "",
    val otpCode: String = "",
    val verificationId: String = "",
    val userName: String = "",
    val resendCountdown: Int = 60,
    val isResendEnabled: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isSuccessNavigating: Boolean = false
)
