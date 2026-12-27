package com.catatanfinansial.app

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object AppBiometric {

fun isAvailable(
    activity: FragmentActivity
): Boolean {

    val biometricManager =
        BiometricManager.from(activity)

    return biometricManager.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG
    ) == BiometricManager.BIOMETRIC_SUCCESS
}

fun authenticate(
    activity: FragmentActivity,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {

    val biometricManager =
        BiometricManager.from(activity)

    val result = biometricManager.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG
    )

    if (result != BiometricManager.BIOMETRIC_SUCCESS) {

        onError(
            when (result) {

                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                    "HP tidak mendukung autentikasi biometrik."

                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                    "Sensor sidik jari sedang tidak tersedia."

                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                    "Daftarkan sidik jari melalui pengaturan HP."

                else ->
                    "Autentikasi biometrik tidak tersedia."
            }
        )

        return
    }

    val executor =
        ContextCompat.getMainExecutor(activity)

    val prompt = BiometricPrompt(
        activity,
        executor,

        object : BiometricPrompt.AuthenticationCallback() {

            override fun onAuthenticationSucceeded(
                result: BiometricPrompt.AuthenticationResult
            ) {

                super.onAuthenticationSucceeded(result)

                onSuccess()
            }

            override fun onAuthenticationError(
                errorCode: Int,
                errString: CharSequence
            ) {

                super.onAuthenticationError(
                    errorCode,
                    errString
                )

                onError(errString.toString())
            }

            override fun onAuthenticationFailed() {

                super.onAuthenticationFailed()

                onError(
                    "Sidik jari tidak cocok. Silakan coba kembali."
                )
            }
        }
    )

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Keamanan Catatan Finansial")
        .setSubtitle("Gunakan sidik jari untuk membuka aplikasi")
        .setDescription(
            "Verifikasi identitas kamu untuk melanjutkan."
        )
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        )
        .setNegativeButtonText("Gunakan PIN")
        .build()

    prompt.authenticate(promptInfo)
}

}
