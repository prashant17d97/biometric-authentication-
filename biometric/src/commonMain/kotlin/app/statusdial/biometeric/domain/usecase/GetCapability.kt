package app.statusdial.biometeric.domain.usecase

import app.statusdial.biometeric.domain.models.Capability
import app.statusdial.biometeric.domain.repo.BiometricAuthRepository

class GetCapability internal constructor(
    private val repo: BiometricAuthRepository
) {
    suspend operator fun invoke(): Capability = repo.getCapability()
}
