package app.biometric.authenticate.domain.usecase

import app.biometric.authenticate.domain.models.BiometricResult
import app.biometric.authenticate.domain.models.EncryptedData
import app.biometric.authenticate.domain.repo.BiometricCryptoRepository

class Encrypt internal constructor(
    private val repo: BiometricCryptoRepository
) {
    suspend operator fun invoke(
        alias: String,
        data: ByteArray
    ): BiometricResult<EncryptedData> = repo.encrypt(alias, data)
}
