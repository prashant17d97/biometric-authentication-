package app.biometric.authenticate.data

import app.biometric.authenticate.domain.models.EncryptedData
import app.biometric.authenticate.domain.repo.PayloadStore

class SecureVaultRepository(
    private val store: PayloadStore
) {
    /** Encrypts and persists the payload. */
    suspend fun write(
        alias: String,
        payload: EncryptedData
    ): Result<Unit> =
        runCatching {
            store.save(alias, payload)
        }

    /** Loads the saved payload and decrypts it. */
    suspend fun read(alias: String): Result<EncryptedData> {
        val data = store.load(alias)
        return if (data != null) {
            Result.success(data)
        } else {
            Result.failure(NoSuchElementException("Failed to load data for alias: $alias"))
        }
    }

    /** Deletes persisted payload (and optionally the key). */
    suspend fun delete(alias: String,): Result<Unit> =
        runCatching {
            store.delete(alias)
        }
}
