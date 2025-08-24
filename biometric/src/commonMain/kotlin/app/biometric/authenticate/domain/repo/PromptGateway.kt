package app.biometric.authenticate.domain.repo

import app.biometric.authenticate.domain.models.BiometricResult
import app.biometric.authenticate.domain.models.Capability
import app.biometric.authenticate.domain.models.EncryptedData
import app.biometric.authenticate.domain.models.PromptConfig

internal interface PromptGateway {
    suspend fun authenticate(promptConfig: PromptConfig): BiometricResult<Unit>

    suspend fun canAuthenticate(allowDeviceCredential: Boolean): Capability

    suspend fun encrypt(
        promptConfig: PromptConfig,
        keyAlias: String,
        data: ByteArray
    ): BiometricResult<EncryptedData>

    suspend fun decrypt(
        promptConfig: PromptConfig,
        keyAlias: String,
        encryptedData: EncryptedData
    ): BiometricResult<ByteArray>
}
