package app.biometric.authenticate.domain.repo

import app.biometric.authenticate.domain.models.BiometricResult
import app.biometric.authenticate.domain.models.Capability

internal interface BiometricAuthRepository {
    suspend fun getCapability(): Capability

    suspend fun authenticate(): BiometricResult<Unit>
}
