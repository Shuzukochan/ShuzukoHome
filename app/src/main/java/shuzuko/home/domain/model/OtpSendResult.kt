package shuzuko.home.domain.model

sealed class OtpSendResult {
    data class CodeSent(val verificationId: String) : OtpSendResult()
    data class AutoVerified(val user: User) : OtpSendResult()
    data class Error(val message: String) : OtpSendResult()
    object Loading : OtpSendResult()
}
