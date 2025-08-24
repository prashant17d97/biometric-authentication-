package app.statusdial.biometeric.domain.repo

import app.statusdial.biometeric.domain.models.BiometricResult
import app.statusdial.biometeric.domain.models.Capability

internal interface BiometricAuthRepository {
    suspend fun getCapability(): Capability

    suspend fun authenticate(): BiometricResult<Unit>
}
