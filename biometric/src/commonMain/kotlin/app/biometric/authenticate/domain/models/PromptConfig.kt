package app.biometric.authenticate.domain.models

data class PromptConfig(
    val title: String = "Authenticate",
    val subtitle: String? = null,
    val negativeButtonText: String = "Cancel",
    val allowDeviceCredential: Boolean = true
)
