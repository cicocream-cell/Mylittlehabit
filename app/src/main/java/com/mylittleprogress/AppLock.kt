package com.mylittleprogress

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/** Kunci aplikasi: sidik jari, wajah, atau PIN/pola/sandi layar HP. */
object AppLock {
    private const val PREFS = "app_lock"
    private const val KEY = "enabled"

    // Android 9 dan 10 (API 28-29) tidak mendukung gabungan BIOMETRIC_STRONG dengan
    // DEVICE_CREDENTIAL, jadi di versi itu dipakai BIOMETRIC_WEAK.
    private val AUTH =
        (if (Build.VERSION.SDK_INT == 28 || Build.VERSION.SDK_INT == 29) {
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        } else {
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        }) or BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun isEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY, false)

    fun setEnabled(context: Context, on: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY, on)
            .apply()
    }

    /** True kalau HP punya kunci layar atau biometrik yang bisa dipakai. */
    fun isAvailable(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(AUTH) ==
            BiometricManager.BIOMETRIC_SUCCESS

    private const val BIO = BiometricManager.Authenticators.BIOMETRIC_STRONG

    /**
     * Tampilkan sidik jari/wajah lebih dulu (dengan tombol "Pakai PIN HP").
     * Kalau tombol itu ditekan, atau HP tidak punya biometrik, pakai PIN/pola/sandi layar.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String,
        onSuccess: () -> Unit,
        onFail: () -> Unit = {}
    ) {
        val biometricReady =
            BiometricManager.from(activity).canAuthenticate(BIO) == BiometricManager.BIOMETRIC_SUCCESS
        if (!biometricReady) {
            show(activity, title, AUTH, null, onSuccess) { onFail() }
            return
        }
        show(activity, title, BIO, "Pakai PIN HP", onSuccess) { code ->
            if (code == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                // Beri jeda singkat supaya dialog pertama selesai tertutup.
                Handler(Looper.getMainLooper()).post {
                    val credential =
                        if (Build.VERSION.SDK_INT >= 30) BiometricManager.Authenticators.DEVICE_CREDENTIAL
                        else AUTH
                    show(activity, title, credential, null, onSuccess) { onFail() }
                }
            } else {
                onFail()
            }
        }
    }

    private fun show(
        activity: FragmentActivity,
        title: String,
        authenticators: Int,
        negativeText: String?,
        onSuccess: () -> Unit,
        onError: (Int) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onError(errorCode)
            }
        }
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setAllowedAuthenticators(authenticators)
        if (negativeText != null) builder.setNegativeButtonText(negativeText)
        BiometricPrompt(activity, executor, callback).authenticate(builder.build())
    }
}
