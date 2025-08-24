package app.biometric.authenticate.domain.models

/**
 * Represents encrypted data consisting of cipher text and an initialization vector (IV).
 *
 * This data class is utilized for storing encrypted payloads and their associated IV.
 * It is commonly used in cryptographic operations like encryption and decryption,
 * ensuring secure data handling.
 *
 * The class overrides both `equals` and `hashCode` to provide proper equality
 * checks and consistent hash codes based on the content of the cipher text and IV
 * arrays.
 *
 * @property cipherText The byte array representing the encrypted data.
 * @property iv The byte array representing the initialization vector used during encryption.
 */
data class EncryptedData(
    val cipherText: ByteArray,
    val iv: ByteArray
) {
    /**
     * Compares this object with the specified object for equality.
     *
     * @param other the object to be compared for equality with this instance.
     * @return true if the specified object is equal to this instance, otherwise false.
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as EncryptedData

        if (!cipherText.contentEquals(other.cipherText)) return false
        if (!iv.contentEquals(other.iv)) return false

        return true
    }

    /**
     * Computes a hash code for the `EncryptedData` object based on the hash codes of its properties.
     *
     * @return an integer hash code representing the `EncryptedData` object, calculated using the hash codes of
     *         `cipherText` and `iv`.
     */
    override fun hashCode(): Int {
        var result = cipherText.contentHashCode()
        result = 31 * result + iv.contentHashCode()
        return result
    }
}
