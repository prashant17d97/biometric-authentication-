package app.biometric.authenticate.domain.usecase

import app.biometric.authenticate.domain.repo.BiometricCryptoRepository

class Delete internal constructor(
    private val repo: BiometricCryptoRepository
) {
    suspend operator fun invoke(alias: String) = repo.deleteKey(alias)
}
