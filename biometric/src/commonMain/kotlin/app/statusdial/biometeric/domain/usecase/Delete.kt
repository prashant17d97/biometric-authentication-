package app.statusdial.biometeric.domain.usecase

import app.statusdial.biometeric.domain.repo.BiometricCryptoRepository

class Delete internal constructor(
    private val repo: BiometricCryptoRepository
) {
    suspend operator fun invoke(alias: String) = repo.deleteKey(alias)
}
