package app.statusdial.biometeric.domain.usecase

import app.statusdial.biometeric.domain.models.BiometricResult
import app.statusdial.biometeric.domain.models.EncryptedData
import app.statusdial.biometeric.domain.repo.BiometricCryptoRepository

class Encrypt internal constructor(
    private val repo: BiometricCryptoRepository
) {
    suspend operator fun invoke(
        alias: String,
        data: ByteArray
    ): BiometricResult<EncryptedData> = repo.encrypt(alias, data)
}
