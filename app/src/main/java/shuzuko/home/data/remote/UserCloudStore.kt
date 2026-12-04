package shuzuko.home.data.remote

import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import shuzuko.home.domain.model.ElectricityPricingConfig
import shuzuko.home.domain.model.ElectricityPricingMode
import shuzuko.home.domain.model.HomeAssistantConfig

/**
 * Cài đặt lưu theo tài khoản trên Cloud Firestore, trong tài liệu `users/{uid}`:
 *  - `homeAssistant`: máy chủ Home Assistant (URL + token)
 *  - `electricityPricing`: chế độ giá điện (cố định / EVN bậc thang) và đơn giá cố định
 *
 * Bảo mật: token được lưu dạng rõ, nên Firestore Security Rules BẮT BUỘC chỉ cho chủ tài khoản đọc/ghi:
 *   match /users/{uid} { allow read, write: if request.auth != null && request.auth.uid == uid; }
 */
class UserCloudStore(
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = try {
        FirebaseFirestore.getInstance(FirebaseApp.getInstance(), "shuzukodatabase")
    } catch (_: Exception) {
        FirebaseFirestore.getInstance()
    }
) {

    /** Cài đặt đọc được từ cloud; trường nào chưa từng lưu thì là null. */
    data class Settings(
        val haConfig: HomeAssistantConfig?,
        val pricing: ElectricityPricingConfig?
    )

    private fun userDoc(uid: String) = firestore.collection("users").document(uid)

    private fun currentUid(): String? = firebaseAuth.currentUser?.uid

    private fun merge(uid: String, field: String, value: Map<String, Any?>) {
        userDoc(uid).set(mapOf(field to value + ("updatedAt" to FieldValue.serverTimestamp())), SetOptions.merge())
            .addOnFailureListener { e -> Log.e(TAG, "Lưu $field lên cloud thất bại: ${e.message}") }
    }

    // ---------- Home Assistant ----------

    /** Ghi cấu hình HA lên cloud (không chặn UI; Firestore tự xếp hàng khi offline). */
    fun saveHaConfig(config: HomeAssistantConfig) {
        val uid = currentUid() ?: return
        if (!config.isConnected || config.serverUrl.isBlank() || config.accessToken.isBlank()) return
        merge(uid, FIELD_HA, mapOf(
            "serverUrl" to config.serverUrl,
            "accessToken" to config.accessToken,
            "serverVersion" to config.serverVersion
        ))
    }

    /** Xoá cấu hình HA khỏi cloud khi người dùng chủ động ngắt kết nối. */
    fun clearHaConfig() {
        val uid = currentUid() ?: return
        userDoc(uid).update(FIELD_HA, FieldValue.delete())
            .addOnFailureListener { e -> Log.e(TAG, "Xoá cấu hình HA trên cloud thất bại: ${e.message}") }
    }

    // ---------- Giá điện ----------

    fun savePricing(config: ElectricityPricingConfig) {
        val uid = currentUid() ?: return
        merge(uid, FIELD_PRICING, mapOf(
            "mode" to config.mode.name,
            "fixedPricePerKwh" to config.fixedPricePerKwh
        ))
    }

    // ---------- Đọc ----------

    /** Đọc toàn bộ cài đặt của tài khoản trong một lần; null nếu lỗi mạng hoặc quá thời gian chờ. */
    suspend fun load(uid: String, timeoutMs: Long = 4000L): Settings? = try {
        withTimeoutOrNull(timeoutMs) {
            val doc = userDoc(uid).get().await()
            Settings(haConfig = parseHa(doc), pricing = parsePricing(doc))
        }
    } catch (e: Exception) {
        Log.e(TAG, "Đọc cài đặt từ cloud thất bại: ${e.message}")
        null
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseHa(doc: DocumentSnapshot): HomeAssistantConfig? {
        val ha = doc.get(FIELD_HA) as? Map<String, Any?> ?: return null
        val url = (ha["serverUrl"] as? String).orEmpty()
        val token = (ha["accessToken"] as? String).orEmpty()
        if (url.isBlank() || token.isBlank()) return null
        return HomeAssistantConfig(
            serverUrl = url,
            accessToken = token,
            isConnected = true,
            serverVersion = (ha["serverVersion"] as? String).orEmpty()
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parsePricing(doc: DocumentSnapshot): ElectricityPricingConfig? {
        val p = doc.get(FIELD_PRICING) as? Map<String, Any?> ?: return null
        val mode = (p["mode"] as? String)?.let { name ->
            ElectricityPricingMode.entries.firstOrNull { it.name == name }
        } ?: return null
        val price = (p["fixedPricePerKwh"] as? Number)?.toDouble()?.takeIf { it > 0.0 }
            ?: ElectricityPricingConfig().fixedPricePerKwh
        return ElectricityPricingConfig(mode = mode, fixedPricePerKwh = price)
    }

    private companion object {
        const val TAG = "UserCloudStore"
        const val FIELD_HA = "homeAssistant"
        const val FIELD_PRICING = "electricityPricing"
    }
}
