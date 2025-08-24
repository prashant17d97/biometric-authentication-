package app.statusdial.biometeric.domain.usecase

import app.statusdial.biometeric.domain.models.BiometricResult
import app.statusdial.biometeric.domain.repo.BiometricCryptoRepository

class DecryptFromVault internal constructor(
    private val repo: BiometricCryptoRepository
) {
    suspend operator fun invoke(alias: String): BiometricResult<ByteArray> = repo.decryptFromSecureVault(alias)
}
