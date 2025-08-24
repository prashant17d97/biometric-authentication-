package app.biometric.authenticate.domain.usecase

import app.biometric.authenticate.domain.models.Capability
import app.biometric.authenticate.domain.repo.BiometricAuthRepository

class GetCapability internal constructor(
    private val repo: BiometricAuthRepository
) {
    suspend operator fun invoke(): Capability = repo.getCapability()
}
