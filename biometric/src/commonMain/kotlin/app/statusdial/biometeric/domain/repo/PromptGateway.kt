package app.statusdial.biometeric.domain.repo

import app.statusdial.biometeric.domain.models.BiometricResult
import app.statusdial.biometeric.domain.models.Capability
import app.statusdial.biometeric.domain.models.EncryptedData
import app.statusdial.biometeric.domain.models.PromptConfig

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
