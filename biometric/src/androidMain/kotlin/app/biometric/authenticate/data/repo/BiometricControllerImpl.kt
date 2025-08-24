package app.biometric.authenticate.data.repo

import android.content.Intent
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import app.biometric.authenticate.data.dto.Extras
import app.biometric.authenticate.domain.models.EncryptedData
import app.biometric.authenticate.domain.models.PromptConfig
import app.biometric.authenticate.domain.repo.BiometricController
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec

class BiometricControllerImpl(
    private val intent: Intent,
    private val activity: FragmentActivity
) : BiometricController {
    override suspend fun authenticate(
        onSuccess: () -> Unit,
        onError: (Int, String) -> Unit,
        onFailed: () -> Unit
    ) {
        biometricPrompt(
            onSuccess = {
                onSuccess()
            },
            onError = onError,
            onFailed = onFailed
        ).authenticate(buildInfoBuilder())
    }

    override suspend fun encryptAuthentication(
        onSuccess: (EncryptedData) -> Unit,
        onError: (Int, String) -> Unit,
        onFailed: () -> Unit
    ) {
        val (data, keyname) = getEncryptRequestData()
        val cipher = getCipher(Cipher.ENCRYPT_MODE, keyName = keyname)

        biometricPrompt(
            onSuccess = {
                val encrypted = it.cryptoObject?.cipher?.doFinal(data)
                onSuccess(
                    EncryptedData(
                        encrypted!!,
                        cipher.iv
                    )
                )
            },
            onError = onError,
            onFailed = onFailed
        ).authenticate(buildInfoBuilder(), BiometricPrompt.CryptoObject(cipher))
    }

    override suspend fun decryptAuthentication(
        onSuccess: (ByteArray) -> Unit,
        onError: (Int, String) -> Unit,
        onFailed: () -> Unit
    ) {
        val (encryptedData, keyName) = getDecryptRequestData()
        val cipher =
            getCipher(
                Cipher.DECRYPT_MODE,
                encryptedData.iv,
                keyName
            )

        biometricPrompt(
            onSuccess = {
                val decrypted =
                    it.cryptoObject?.cipher?.doFinal(
                        encryptedData.cipherText
                    )
                decrypted?.let { byteArray ->
                    onSuccess(
                        byteArray
                    )
                } ?: onError(-1, "Decryption error")
            },
            onError = onError,
            onFailed = onFailed
        ).authenticate(buildInfoBuilder(), BiometricPrompt.CryptoObject(cipher))
    }

    private fun getPromptConfig(): PromptConfig =
        intent.getStringExtra(Extras.EXTRA_CONFIG_TITLE)?.let {
            PromptConfig(
                it,
                intent.getStringExtra(Extras.EXTRA_CONFIG_DESCRIPTION),
                intent.getStringExtra(Extras.EXTRA_CONFIG_NEGATIVE_BUTTON_TEXT) ?: "Cancel",
                intent.getBooleanExtra(Extras.EXTRA_CONFIG_ALLOW_DEVICE_CRED, false)
            )
        } ?: PromptConfig()

    private fun buildInfoBuilder(): BiometricPrompt.PromptInfo {
        val promptConfig = getPromptConfig()
        val infoBuilder =
            BiometricPrompt.PromptInfo
                .Builder()
                .setTitle(promptConfig.title)
                .apply { promptConfig.subtitle?.let { setSubtitle(it) } }

        if (promptConfig.allowDeviceCredential) {
            infoBuilder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            infoBuilder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            infoBuilder.setNegativeButtonText(promptConfig.negativeButtonText)
        }

        return infoBuilder.build()
    }

    private fun biometricPrompt(
        onSuccess: (BiometricPrompt.AuthenticationResult) -> Unit,
        onError: (Int, String) -> Unit,
        onFailed: () -> Unit
    ): BiometricPrompt =
        BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence
                ) {
                    onError(errorCode, errString.toString())
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess(result)
                }

                override fun onAuthenticationFailed() {
                    onFailed()
                }
            }
        )

    private fun getCipher(
        mode: Int,
        iv: ByteArray? = null,
        keyName: String
    ): Cipher {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

        // Generate key only if it does not exist
        if (!keyStore.containsAlias(keyName)) {
            val keyGen =
                KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    "AndroidKeyStore"
                )
            val builder =
                KeyGenParameterSpec
                    .Builder(
                        keyName,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                    ).setBlockModes(KeyProperties.BLOCK_MODE_CBC)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_PKCS7)
                    .setUserAuthenticationRequired(true)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setUserAuthenticationParameters(
                    0,
                    KeyProperties.AUTH_BIOMETRIC_STRONG
                )
            }

            keyGen.init(builder.build())
            keyGen.generateKey()
        }

        val secretKey = keyStore.getKey(keyName, null) as SecretKey

        return Cipher
            .getInstance(
                "${KeyProperties.KEY_ALGORITHM_AES}/" +
                    "${KeyProperties.BLOCK_MODE_CBC}/" +
                    KeyProperties.ENCRYPTION_PADDING_PKCS7
            ).apply {
                if (iv != null) {
                    init(mode, secretKey, IvParameterSpec(iv))
                } else {
                    init(mode, secretKey)
                }
            }
    }

    private fun getEncryptRequestData(): Pair<ByteArray, String> {
        val data =
            intent.getByteArrayExtra(
                Extras.DATA_TO_ENCRYPT
            ) ?: throw IllegalArgumentException("Key name is missing")

        val keyName =
            intent.getStringExtra(
                Extras.KEY_ALIAS
            ) ?: throw IllegalArgumentException("Data to encrypt is missing")
        return Pair(data, keyName)
    }

    private fun getDecryptRequestData(): Pair<EncryptedData, String> {
        val data =
            intent.getByteArrayExtra(
                Extras.CIPHER_TEXT_TO_DECRYPT
            ) ?: throw IllegalArgumentException("Cipher to decrypt is missing")

        val iv =
            intent.getByteArrayExtra(
                Extras.IV_PARAMETER
            ) ?: throw IllegalArgumentException("IV is missing")

        val keyName =
            intent.getStringExtra(
                Extras.KEY_ALIAS
            ) ?: throw IllegalArgumentException("Key name is missing")

        return EncryptedData(data, iv) to keyName
    }
}
