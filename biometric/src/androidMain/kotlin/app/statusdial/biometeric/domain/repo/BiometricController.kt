package app.statusdial.biometeric.domain.repo

import app.statusdial.biometeric.domain.models.EncryptedData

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
