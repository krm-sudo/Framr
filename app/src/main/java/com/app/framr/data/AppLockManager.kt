package com.app.framr.data

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Dual-mode security helper for Framr App Lock & Private Vault:
 * - Supports Android Face Unlock / Fingerprint + automatic fallback to Device PIN/Pattern/Password
 *   (BIOMETRIC_WEAK | DEVICE_CREDENTIAL on API 30+, setDeviceCredentialAllowed on API 29).
 * - Never combines setNegativeButtonText with DEVICE_CREDENTIAL (prevents IllegalArgumentException).
 * - Hashes custom 4-digit PINs with PBKDF2-HMAC-SHA256 + 16-byte random salt.
 */
object AppLockManager {

    private const val PBKDF2_ALGO = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256

    /** True while an internal BiometricPrompt or system intent is active so ON_STOP won't cause a re-lock loop. */
    @Volatile
    var suppressNextRelock: Boolean = false

    fun deviceCredentialAuthenticators(): Int {
        return BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
    }

    fun canUseDeviceLock(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val status = BiometricManager.from(context).canAuthenticate(deviceCredentialAuthenticators())
            status == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.isDeviceSecure == true
        }
    }

    fun canUseBiometricOnly(context: Context): Boolean {
        val status = BiometricManager.from(context)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        return status == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Launches Android's unified Face Unlock / Fingerprint prompt with automatic fallback
     * to the device's screen lock (PIN, Pattern, or Password) when biometrics fail in the dark
     * or with dirty/wet fingers.
     */
    fun authenticateWithDeviceLock(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String?) -> Unit = {}
    ) {
        if (!canUseDeviceLock(activity)) {
            onError("Aktifkan kunci layar HP (PIN/Pola/Biometrik) terlebih dulu di Pengaturan HP")
            return
        }
        suppressNextRelock = true
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    suppressNextRelock = false
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    suppressNextRelock = false
                    val isNeutralCancel = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    onError(if (isNeutralCancel) null else errString.toString())
                }
            }
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setConfirmationRequired(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(deviceCredentialAuthenticators())
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }

        try {
            prompt.authenticate(builder.build())
        } catch (t: Throwable) {
            suppressNextRelock = false
            onError(t.message ?: "Gagal membuka autentikasi perangkat")
        }
    }

    /**
     * Launches biometric-only quick unlock (Face ID / Fingerprint) for Custom 4-Digit PIN mode,
     * with a "Gunakan PIN" negative button that returns directly to the 4-digit keypad.
     */
    fun authenticateBiometricQuick(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onCancelOrFallback: () -> Unit = {}
    ) {
        if (!canUseBiometricOnly(activity)) {
            onCancelOrFallback()
            return
        }
        suppressNextRelock = true
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    suppressNextRelock = false
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    suppressNextRelock = false
                    onCancelOrFallback()
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setConfirmationRequired(false)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()

        try {
            prompt.authenticate(info)
        } catch (_: Throwable) {
            suppressNextRelock = false
            onCancelOrFallback()
        }
    }

    fun hashPin(pin: String): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val hash = pbkdf2(pin, salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(hash, Base64.NO_WRAP)
        return "$saltB64:$hashB64"
    }

    fun verifyPin(pin: String, stored: String): Boolean {
        val parts = stored.split(':')
        if (parts.size != 2) return false
        val salt = runCatching { Base64.decode(parts[0], Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(parts[1], Base64.NO_WRAP) }.getOrNull() ?: return false
        val actual = runCatching { pbkdf2(pin, salt) }.getOrNull() ?: return false
        if (actual.size != expected.size) return false
        var diff = 0
        for (i in actual.indices) {
            diff = diff or (actual[i].toInt() xor expected[i].toInt())
        }
        return diff == 0
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGO).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
