package app.biometric.authenticate.domain.models

data class Capability(
    val available: Boolean,
    val enrolled: Boolean,
    val type: BiometricType
)
