package shuzuko.home.data.repository

import android.app.Activity
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import shuzuko.home.data.local.PreferencesManager
import shuzuko.home.data.remote.UserCloudStore
import shuzuko.home.domain.model.HomeAssistantConfig
import shuzuko.home.domain.model.OtpSendResult
import shuzuko.home.domain.model.User
import shuzuko.home.domain.repository.AuthRepository
import java.util.concurrent.TimeUnit

class AuthRepositoryImpl(
    private val preferencesManager: PreferencesManager,
    private val cloudStore: UserCloudStore? = null,
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = try {
        FirebaseFirestore.getInstance(FirebaseApp.getInstance(), "shuzukodatabase")
    } catch (_: Exception) {
        FirebaseFirestore.getInstance()
    }
) : AuthRepository {

    override fun getCurrentUser(): Flow<User?> = preferencesManager.currentUserFlow

    override fun getSavedHaConfig(): Flow<HomeAssistantConfig?> = preferencesManager.haConfigFlow

    init {
        // Tự động đồng bộ người dùng hiện tại lên Cloud Firestore nếu đã đăng nhập và có tên
        val currentUser = preferencesManager.currentUserFlow.value
        val fbUser = firebaseAuth.currentUser
        val name = fbUser?.displayName ?: currentUser?.displayName
        val uid = fbUser?.uid ?: currentUser?.uid
        val phone = fbUser?.phoneNumber ?: currentUser?.phoneNumber ?: ""
        if (!uid.isNullOrBlank()) {
            // Tên trên Firestore là bản chính (đổi trong app hoặc sửa tay trên Firebase Console):
            // nếu đã có thì lấy về máy, chưa có thì mới đẩy tên trên máy lên — không ghi đè tên trên cloud.
            CoroutineScope(Dispatchers.IO).launch {
                val cloudName = try {
                    withTimeoutOrNull(5000L) {
                        firestore.collection("users").document(uid).get().await().getString("displayName")
                    }
                } catch (_: Exception) { null }
                when {
                    !cloudName.isNullOrBlank() && cloudName != name -> applyCloudName(cloudName)
                    cloudName.isNullOrBlank() && !name.isNullOrBlank() -> syncUserToFirestore(uid, phone, name)
                }
            }
        }
        // Người dùng cũ đã cài đặt trước khi có tính năng lưu cloud → đẩy cài đặt trên máy lên tài khoản,
        // nhưng CHỈ khi cloud chưa có (tránh máy cũ ghi đè cài đặt mới hơn từ máy khác)
        val store = cloudStore
        if (fbUser != null && store != null) {
            // Gắn FCM token của máy này vào tài khoản (token có thể đổi sau khi cài lại app)
            store.registerPushToken()
            CoroutineScope(Dispatchers.IO).launch {
                val cloud = store.load(fbUser.uid) ?: return@launch
                val localHa = preferencesManager.haConfigFlow.value
                if (cloud.haConfig == null && localHa?.isConnected == true) store.saveHaConfig(localHa)
                if (cloud.pricing == null) store.savePricing(preferencesManager.electricPricingFlow.value)
            }
        }
    }

    private fun normalizePhoneNumber(raw: String): String {
        val digits = raw.trim().replace(" ", "").replace("-", "")
        return when {
            digits.startsWith("+") -> digits
            digits.startsWith("84") -> "+$digits"
            digits.startsWith("0") -> "+84" + digits.substring(1)
            else -> "+84$digits"
        }
    }

    override suspend fun sendPhoneOtp(
        phoneNumber: String,
        activity: Activity
    ): Flow<OtpSendResult> = callbackFlow {
        val formattedPhone = normalizePhoneNumber(phoneNumber)

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                // Tự động nhận diện SMS / instant verification trên thiết bị Android
                val smsCode = credential.smsCode
                if (smsCode != null) {
                    trySend(OtpSendResult.CodeSent(smsCode))
                }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                trySend(OtpSendResult.Error(e.localizedMessage ?: "Gửi mã OTP qua Firebase thất bại"))
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                trySend(OtpSendResult.CodeSent(verificationId))
            }
        }

        try {
            val options = PhoneAuthOptions.newBuilder(firebaseAuth)
                .setPhoneNumber(formattedPhone)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)
                .build()

            PhoneAuthProvider.verifyPhoneNumber(options)
        } catch (e: Exception) {
            trySend(OtpSendResult.Error(e.localizedMessage ?: "Không thể khởi tạo gửi SMS qua Firebase"))
        }

        awaitClose {}
    }

    override suspend fun verifyOtp(verificationId: String, otpCode: String): Result<User> {
        val cleanCode = otpCode.trim()
        if (cleanCode.length != 6) {
            return Result.failure(IllegalArgumentException("Mã OTP phải gồm 6 chữ số"))
        }
        if (verificationId.isBlank()) {
            return Result.failure(IllegalArgumentException("Phiên xác thực không tồn tại. Vui lòng bấm gửi lại mã OTP"))
        }

        return try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            val authResult = firebaseAuth.signInWithCredential(credential).await()
            val fbUser = authResult.user
                ?: return Result.failure(IllegalStateException("Đăng nhập Firebase thất bại"))

            // Kiểm tra xem tài khoản đã từng lưu tên trên Firestore chưa
            var existingName = fbUser.displayName ?: ""
            try {
                withTimeoutOrNull(2000L) {
                    val doc = firestore.collection("users").document(fbUser.uid).get().await()
                    if (doc.exists()) {
                        val dbName = doc.getString("displayName")
                        if (!dbName.isNullOrBlank()) {
                            existingName = dbName
                        }
                    }
                }
            } catch (_: Exception) {}

            // Đồng bộ sang Cloud Firestore nếu đã có tên
            if (!existingName.isNullOrBlank()) {
                syncUserToFirestore(fbUser.uid, fbUser.phoneNumber ?: "", existingName)
            }

            // Khôi phục cài đặt theo tài khoản (trước khi vào màn hình chính để không bị nháy):
            // giá điện trước, để lần đồng bộ HA đầu tiên đã tính tiền theo đúng chế độ giá
            cloudStore?.load(fbUser.uid)?.let { cloud ->
                cloud.pricing?.let { preferencesManager.saveElectricPricingConfig(it) }
                if (preferencesManager.haConfigFlow.value?.isConnected != true) {
                    cloud.haConfig?.let { preferencesManager.saveHaConfig(it) }
                }
            }

            val user = User(
                uid = fbUser.uid,
                phoneNumber = fbUser.phoneNumber ?: "",
                displayName = existingName,
                isHomeAssistantConnected = preferencesManager.haConfigFlow.value?.isConnected == true,
                haBaseUrl = preferencesManager.haConfigFlow.value?.serverUrl ?: ""
            )
            preferencesManager.saveUser(user)
            cloudStore?.registerPushToken()
            Result.success(user)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(IllegalArgumentException("Mã OTP không chính xác hoặc đã hết hạn"))
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "Xác thực mã OTP thất bại"))
        }
    }

    override suspend fun updateUserName(name: String): Result<User> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập tên của bạn"))
        }

        val fbUser = firebaseAuth.currentUser
        val uid = fbUser?.uid ?: preferencesManager.currentUserFlow.value?.uid ?: ("user_" + System.currentTimeMillis())
        val phone = fbUser?.phoneNumber ?: preferencesManager.currentUserFlow.value?.phoneNumber ?: ""

        // 1. Cập nhật Firebase Auth Profile (lưu trên máy chủ Firebase Authentication)
        if (fbUser != null) {
            try {
                withTimeoutOrNull(2000L) {
                    fbUser.updateProfile(userProfileChangeRequest {
                        displayName = cleanName
                    }).await()
                }
                android.util.Log.d("AuthRepository", "Updated Firebase Auth profile: $cleanName")
            } catch (e: Exception) {
                android.util.Log.e("AuthRepository", "Failed to update Firebase Auth profile: ${e.message}")
            }
        }

        // 2. Lưu vào Firebase Firestore Database (đồng bộ ngầm lên cloud, không treo UI)
        syncUserToFirestore(uid, phone, cleanName)

        // 3. Cập nhật bộ nhớ cục bộ để vào màn hình chính ngay
        val updatedUser = User(
            uid = uid,
            phoneNumber = phone,
            displayName = cleanName,
            isHomeAssistantConnected = preferencesManager.haConfigFlow.value?.isConnected == true,
            haBaseUrl = preferencesManager.haConfigFlow.value?.serverUrl ?: ""
        )
        preferencesManager.saveUser(updatedUser)

        return Result.success(updatedUser)
    }

    /** Dùng tên lấy từ Firestore: cập nhật máy (giao diện đổi ngay) và hồ sơ Firebase Auth cho khớp. */
    private suspend fun applyCloudName(cloudName: String) {
        preferencesManager.currentUserFlow.value?.let { preferencesManager.saveUser(it.copy(displayName = cloudName)) }
        try {
            withTimeoutOrNull(5000L) {
                firebaseAuth.currentUser?.updateProfile(userProfileChangeRequest { displayName = cloudName })?.await()
            }
        } catch (_: Exception) {}
    }

    private fun syncUserToFirestore(uid: String, phone: String, displayName: String) {
        try {
            val userData = hashMapOf(
                "uid" to uid,
                "displayName" to displayName,
                "phoneNumber" to phone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(uid)
                .set(userData, SetOptions.merge())
                .addOnSuccessListener {
                    android.util.Log.d("AuthRepository", "Firestore document saved successfully for user: $uid")
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("AuthRepository", "Firestore write failed: ${e.message}", e)
                }
        } catch (e: Exception) {
            android.util.Log.e("AuthRepository", "Error initiating Firestore write: ${e.message}")
        }
    }

    override suspend fun connectHomeAssistant(
        serverUrl: String,
        accessToken: String
    ): Result<HomeAssistantConfig> {
        val cleanUrl = serverUrl.trim().trimEnd('/')
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("URL phải bắt đầu bằng http:// hoặc https://"))
        }
        if (accessToken.isBlank() || accessToken.length < 15) {
            return Result.failure(IllegalArgumentException("Token Home Assistant không hợp lệ"))
        }

        val config = HomeAssistantConfig(
            serverUrl = cleanUrl,
            accessToken = accessToken.trim(),
            isConnected = true,
            serverVersion = "Core 2026.3.2"
        )
        preferencesManager.saveHaConfig(config)
        return Result.success(config)
    }

    override suspend fun signOut() {
        // Gỡ FCM token khỏi tài khoản trước khi đăng xuất (cần còn đăng nhập để ghi Firestore)
        cloudStore?.unregisterPushToken()
        try {
            firebaseAuth.signOut()
        } catch (_: Exception) {}
        preferencesManager.clearUser()
        preferencesManager.clearHaConfig()
    }

    override suspend fun deleteAccount(): Result<Unit> {
        val fbUser = firebaseAuth.currentUser
            ?: return Result.failure(IllegalStateException("Bạn chưa đăng nhập"))
        val uid = fbUser.uid
        val docRef = firestore.collection("users").document(uid)

        // Sao lưu tạm tài liệu Firestore để khôi phục nếu Firebase Auth yêu cầu đăng nhập lại gần đây
        val backupData: Map<String, Any>? = try {
            withTimeoutOrNull(5000L) {
                docRef.get().await().data
            }
        } catch (_: Exception) {
            null
        }

        // 1. Xoá dữ liệu cloud trên Firestore trước khi mất phiên đăng nhập (Security Rules yêu cầu request.auth)
        try {
            val deletedCloud = withTimeoutOrNull(6000L) {
                docRef.delete().await()
                true
            } ?: false
            if (!deletedCloud) {
                return Result.failure(IllegalStateException("Hết thời gian kết nối máy chủ. Vui lòng thử lại"))
            }
        } catch (e: Exception) {
            return Result.failure(
                IllegalStateException("Không xoá được dữ liệu trên cloud: ${e.localizedMessage ?: "Lỗi mạng"}")
            )
        }

        // 2. Xoá vĩnh viễn tài khoản trên Firebase Authentication
        return try {
            fbUser.delete().await()
            preferencesManager.clearUser()
            preferencesManager.clearHaConfig()
            Result.success(Unit)
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            // Khôi phục lại tài liệu Firestore nếu cần xác thực lại để không mất cấu hình trước khi đăng nhập lại
            if (backupData != null) {
                try {
                    withTimeoutOrNull(4000L) { docRef.set(backupData).await() }
                } catch (_: Exception) {}
            }
            Result.failure(
                IllegalStateException("Vì lý do bảo mật, vui lòng đăng xuất và đăng nhập lại bằng OTP rồi thực hiện xoá tài khoản.")
            )
        } catch (e: Exception) {
            if (backupData != null) {
                try {
                    withTimeoutOrNull(4000L) { docRef.set(backupData).await() }
                } catch (_: Exception) {}
            }
            Result.failure(IllegalStateException(e.localizedMessage ?: "Không thể xoá tài khoản. Vui lòng thử lại"))
        }
    }
}
