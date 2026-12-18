package `in`.raahi.app.data

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import java.security.MessageDigest
import java.util.UUID

/**
 * Provides a stable per-device identifier for enforcing Raahi's one-account-per-phone policy
 * and tracks the locally bound account on this physical device.
 */
object DeviceIdentityProvider {
    private const val PREFS = "raahi_device_identity"
    private const val KEY_FALLBACK_ID = "fallback_device_id"
    private const val KEY_BOUND_USER_ID = "bound_user_id"
    private const val KEY_BOUND_PHONE_LAST10 = "bound_phone_last10"

    @SuppressLint("HardwareIds")
    fun getDeviceId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.trim()?.takeIf { it.isNotBlank() && it != "9774d56d682e549c" }

        val raw = androidId ?: run {
            prefs.getString(KEY_FALLBACK_ID, null) ?: UUID.randomUUID().toString().also { generated ->
                prefs.edit().putString(KEY_FALLBACK_ID, generated).apply()
            }
        }
        return "dev_${sha256Prefix(raw)}"
    }

    fun normalizeLast10(rawPhone: String?): String {
        val digits = rawPhone.orEmpty().filter(Char::isDigit)
        return if (digits.length >= 10) digits.takeLast(10) else digits
    }

    fun recordSignedInAccount(context: Context, userId: String, phone: String?) {
        val last10 = normalizeLast10(phone)
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_BOUND_USER_ID, userId)
        if (last10.length == 10) {
            editor.putString(KEY_BOUND_PHONE_LAST10, last10)
        }
        editor.apply()
    }

    fun getBoundPhoneLast10(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_BOUND_PHONE_LAST10, null)
            ?.takeIf { it.length == 10 }

    /**
     * Returns an error message if this device is already bound to a different phone number,
     * or null if login is allowed.
     */
    fun checkPhoneAllowedOnDevice(context: Context, rawPhone: String?): String? {
        val boundLast10 = getBoundPhoneLast10(context) ?: return null
        val candidate = normalizeLast10(rawPhone)
        if (candidate.length == 10 && candidate != boundLast10) {
            return "Only one Raahi account is allowed per phone. This phone is already registered to another account."
        }
        return null
    }

    private fun sha256Prefix(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
