package shuzuko.home.domain.repository

import android.app.Activity
import kotlinx.coroutines.flow.Flow
import shuzuko.home.domain.model.HomeAssistantConfig
import shuzuko.home.domain.model.OtpSendResult
import shuzuko.home.domain.model.User

interface AuthRepository {
    fun getCurrentUser(): Flow<User?>
    fun getSavedHaConfig(): Flow<HomeAssistantConfig?>

    suspend fun sendPhoneOtp(phoneNumber: String, activity: Activity): Flow<OtpSendResult>
    suspend fun verifyOtp(verificationId: String, otpCode: String): Result<User>
    suspend fun updateUserName(name: String): Result<User>
    suspend fun connectHomeAssistant(serverUrl: String, accessToken: String): Result<HomeAssistantConfig>
    suspend fun signOut()
    suspend fun deleteAccount(): Result<Unit>
}
