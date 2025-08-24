package app.biometric.authenticate.domain.usecase

import app.biometric.authenticate.domain.models.BiometricResult
import app.biometric.authenticate.domain.repo.BiometricCryptoRepository

class DecryptFromVault internal constructor(
    private val repo: BiometricCryptoRepository
) {
    suspend operator fun invoke(alias: String): BiometricResult<ByteArray> = repo.decryptFromSecureVault(alias)
}
