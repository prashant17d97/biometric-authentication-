package app.biometric.authenticate.domain.repo

import app.biometric.authenticate.domain.models.EncryptedData

interface BiometricController {
    suspend fun authenticate(
        onSuccess: () -> Unit,
        onError: (Int, String) -> Unit,
        onFailed: () -> Unit,
    )

    suspend fun encryptAuthentication(
        onSuccess: (EncryptedData) -> Unit,
        onError: (Int, String) -> Unit,
        onFailed: () -> Unit,
    )

    suspend fun decryptAuthentication(
        onSuccess: (ByteArray) -> Unit,
        onError: (Int, String) -> Unit,
        onFailed: () -> Unit,
    )
}
