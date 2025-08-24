package app.biometric.authenticate.domain.usecase

import app.biometric.authenticate.domain.models.BiometricResult
import app.biometric.authenticate.domain.models.EncryptedData
import app.biometric.authenticate.domain.repo.BiometricCryptoRepository

class Decrypt internal constructor(
    private val repo: BiometricCryptoRepository
) {
    suspend operator fun invoke(
        alias: String,
        payload: EncryptedData
    ): BiometricResult<ByteArray> = repo.decrypt(alias, payload)
}
