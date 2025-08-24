package app.statusdial.biometeric.domain.usecase

import app.statusdial.biometeric.domain.models.BiometricResult
import app.statusdial.biometeric.domain.models.EncryptedData
import app.statusdial.biometeric.domain.repo.BiometricCryptoRepository

class Decrypt internal constructor(
    private val repo: BiometricCryptoRepository
) {
    suspend operator fun invoke(
        alias: String,
        payload: EncryptedData
    ): BiometricResult<ByteArray> = repo.decrypt(alias, payload)
}
