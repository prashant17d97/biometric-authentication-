package app.biometric.authenticate.domain.repo

import app.biometric.authenticate.domain.models.BiometricResult
import app.biometric.authenticate.domain.models.EncryptedData

/**
 * An interface for secure cryptographic operations using biometric authentication.
 *
 * This repository handles data encryption, decryption, and key management via
 * biometric or device-level security mechanisms. It integrates with secure storage
 * and key management systems to ensure robust protection for sensitive data.
 */
internal interface BiometricCryptoRepository {
    /**
     * Encrypts the provided data using a cryptographic key associated with the specified alias.
     *
     * The method performs an asynchronous encryption of the input data and produces
     * a result containing encrypted data on success or an error on failure.
     *
     * @param alias The alias identifying the key to be used for encryption.
     * @param data The byte array of data that needs to be encrypted.
     * @return A [Result] containing the resulting [EncryptedData] on success, or an error on failure.
     */
    suspend fun encrypt(
        alias: String,
        data: ByteArray
    ): BiometricResult<EncryptedData>

    /**
     * Encrypts the given data using a secure vault associated with the specified alias.
     *
     * This method uses advanced encryption mechanisms to securely store sensitive data in a
     * secure vault tied to the provided alias. The operation is asynchronous and returns a
     * result indicating success or failure.
     *
     * @param alias The alias identifying the key to be used for encryption.
     * @param data The byte array representing the data to be encrypted.
     * @return A [Result] instance containing [Unit] on success or an error on failure.
     */
    suspend fun encryptWithSecureVault(
        alias: String,
        data: ByteArray
    ): BiometricResult<Unit>

    /**
     * Decrypts the given encrypted payload using the specified alias.
     *
     * This method accepts an alias, which is associated with a key, and an encrypted payload,
     * which contains the cipher text and the initialization vector required for decryption.
     * It performs a cryptographic operation to decrypt the payload and returns the resulting plain data.
     *
     * @param alias The alias associated with the key used for decryption.
     * @param payload The encrypted data, consisting of cipher text and initialization vector, to be decrypted.
     * @return A `Result` containing the decrypted data as a `ByteArray` if successful, or an error if the operation fails.
     */
    suspend fun decrypt(
        alias: String,
        payload: EncryptedData
    ): BiometricResult<ByteArray>

    /**
     * Decrypts data stored in the secure vault associated with the specified alias.
     *
     * This method retrieves and decrypts data that has been encrypted and securely stored
     * in a secure vault under a given alias.
     *
     * @param alias The alias used to identify the cryptographic key and secure data in the vault.
     *              The alias must correspond to an existing key or secure data.
     * @return A [Result] containing the decrypted [ByteArray] on success, or an error if decryption fails.
     */
    suspend fun decryptFromSecureVault(alias: String): BiometricResult<ByteArray>

    /**
     * Deletes the cryptographic key associated with the specified alias.
     *
     * This method removes the key from the underlying key store, making it
     * unavailable for future cryptographic operations such as encryption or decryption.
     *
     * @param alias The unique identifier of the key to be deleted.
     */
    suspend fun deleteKey(alias: String): BiometricResult<Unit>
}
