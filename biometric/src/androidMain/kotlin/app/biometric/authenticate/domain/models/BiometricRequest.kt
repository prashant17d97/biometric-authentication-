package app.biometric.authenticate.domain.models

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt

/**
 * Represents a request for initiating biometric authentication or cryptographic operations.
 *
 * @property requestId A unique identifier for the biometric request.
 * @property isSecurityRequest Flag indicating whether the request is a security-related operation.
 * @property encryptionMode The encryption mode used for cryptographic operations.
 * @property byteArrayData Optional binary data associated with the request.
 * @property iv Optional initialization vector used for cryptographic processes.
 * @property keyName Optional name of the cryptographic key to be used.
 * @property cipherText Optional*/
data class BiometricRequest(
    val requestId: String,
    val isSecurityRequest: Boolean,
    val encryptionMode: String,
    val byteArrayData: ByteArray?,
    val iv: ByteArray?,
    val keyName: String?,
    val cipherText: ByteArray?,
    val title: String,
    val subtitle: String?,
    val negative: String?
) {
    fun toPromptInfo(): BiometricPrompt.PromptInfo =
        BiometricPrompt.PromptInfo
            .Builder()
            .setTitle(title)
            .apply {
                subtitle?.takeIf { it.isNotBlank() }?.let { setSubtitle(it) }
                negative?.takeIf { it.isNotBlank() }?.let { setNegativeButtonText(it) }
            }.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            ).build()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as BiometricRequest

        if (isSecurityRequest != other.isSecurityRequest) return false
        if (requestId != other.requestId) return false
        if (encryptionMode != other.encryptionMode) return false
        if (!byteArrayData.contentEquals(other.byteArrayData)) return false
        if (!iv.contentEquals(other.iv)) return false
        if (keyName != other.keyName) return false
        if (!cipherText.contentEquals(other.cipherText)) return false
        if (title != other.title) return false
        if (subtitle != other.subtitle) return false
        if (negative != other.negative) return false

        return true
    }

    override fun hashCode(): Int {
        var result = isSecurityRequest.hashCode()
        result = 31 * result + requestId.hashCode()
        result = 31 * result + encryptionMode.hashCode()
        result = 31 * result + (byteArrayData?.contentHashCode() ?: 0)
        result = 31 * result + (iv?.contentHashCode() ?: 0)
        result = 31 * result + (keyName?.hashCode() ?: 0)
        result = 31 * result + (cipherText?.contentHashCode() ?: 0)
        result = 31 * result + title.hashCode()
        result = 31 * result + (subtitle?.hashCode() ?: 0)
        result = 31 * result + (negative?.hashCode() ?: 0)
        return result
    }
}
