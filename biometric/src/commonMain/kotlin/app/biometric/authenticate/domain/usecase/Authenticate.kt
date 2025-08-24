package app.biometric.authenticate.domain.usecase

import app.biometric.authenticate.domain.models.BiometricResult
import app.biometric.authenticate.domain.repo.BiometricAuthRepository

class Authenticate internal constructor(
    private val repo: BiometricAuthRepository
) {
    suspend operator fun invoke(): BiometricResult<Unit> = repo.authenticate()
}
