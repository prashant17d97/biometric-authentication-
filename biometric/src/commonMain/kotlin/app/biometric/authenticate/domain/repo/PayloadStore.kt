package app.biometric.authenticate.domain.repo

import app.biometric.authenticate.domain.models.EncryptedData

/**
 * Provides an interface for storing, retrieving, and deleting encrypted payloads.
 *
 * The `PayloadStore` is designed for secure management of encrypted data, which can
 * be saved, loaded, or removed using an alias as a unique identifier. It serves as a
 * contract to be implemented by components responsible for handling secure data storage.
 */
interface PayloadStore {
    /**
     * Persists the given encrypted payload associated with the specified alias.
     *
     * This method stores the encrypted data in a secure manner, allowing it to be retrieved
     * or deleted in the future using the same alias. It ensures that the alias and the associated
     * encrypted payload are reliably stored in the underlying payload storage mechanism.
     *
     * @param alias The unique identifier used to associate with the encrypted payload.
     * @param payload The encrypted data, consisting of cipher text and the initialization vector, to be saved.
     */
    suspend fun save(
        alias: String,
        payload: EncryptedData
    )

    /**
     * Loads encrypted data associated with the given alias.
     *
     * This method retrieves the stored `EncryptedData` for the specified alias. If no data
     * is found for the alias, it returns `null`.
     *
     * @param alias The unique identifier for the encrypted data to be retrieved.
     * @return The `EncryptedData` corresponding to the alias, or `null` if no data is found.
     */
    suspend fun load(alias: String): EncryptedData?

    /**
     * Deletes the persisted encrypted payload associated with the specified alias.
     *
     * This method removes the stored encrypted data linked to the provided alias, rendering it
     * inaccessible for future retrieval or decryption. It does not affect the cryptographic key
     * associated with the alias.
     *
     * @param alias The unique identifier of the payload to be deleted.
     */
    suspend fun delete(alias: String)
}
