package app.statusdial.biometeric.domain.models

data class Capability(
    val available: Boolean,
    val enrolled: Boolean,
    val type: BiometricType
)
