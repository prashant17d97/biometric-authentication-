package app.statusdial.biometeric.domain.usecase

import app.statusdial.biometeric.domain.models.BiometricResult
import app.statusdial.biometeric.domain.repo.BiometricAuthRepository

class Authenticate internal constructor(
    private val repo: BiometricAuthRepository
) {
    suspend operator fun invoke(): BiometricResult<Unit> = repo.authenticate()
}
