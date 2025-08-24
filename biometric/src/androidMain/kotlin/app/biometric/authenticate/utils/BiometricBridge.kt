package app.biometric.authenticate.utils

import app.biometric.authenticate.domain.models.EncryptedData
import java.util.concurrent.ConcurrentHashMap

internal object BiometricBridge {
    private data class Callbacks(
        val onSucceeded: (EncryptedData?) -> Unit,
        val onDecryptedData: ((ByteArray) -> Unit)?,
        val onError: (Int, String) -> Unit,
        val onFailed: () -> Unit
    )

    /**
     * A thread-safe map used to store callback functions associated with a unique identifier.
     * The key represents a unique identifier, while the value is an instance of [Callbacks].
     * These callbacks are used to handle different events such as success, decryption,
     * errors, and failure.
     */
    private val callbacks = ConcurrentHashMap<String, Callbacks>()

    /**
     * Registers callbacks for handling encrypted data and related events.
     *
     * @param requestId A unique identifier for the request. It serves as a key to associate the given callbacks.
     * @param onSucceeded A callback invoked when the encryption process succeeds, providing the resulting encrypted data.
     * @param onDecryptedData An optional callback invoked when data decryption is completed, providing the decrypted byte array.
     * @param onError A callback invoked in case of an error, with the error code and corresponding error message.
     * @param onFailed A callback invoked when the operation fails without yielding a specific result.
     */
    fun register(
        requestId: String,
        onSucceeded: (EncryptedData?) -> Unit,
        onDecryptedData: ((ByteArray?) -> Unit)? = null,
        onError: (Int, String) -> Unit,
        onFailed: () -> Unit
    ) {
        callbacks[requestId] = Callbacks(onSucceeded, onDecryptedData, onError, onFailed)
    }

    /**
     * Handles the delivery of a success result for a specific request.
     *
     * Removes the callback associated with the provided request ID and
     * invokes its success handling logic, if present.
     *
     * @param requestId The unique identifier of the request whose success callback should be invoked.
     */
    fun deliverSuccess(requestId: String) {
        callbacks.remove(requestId)?.onSucceeded?.invoke(null)
    }

    /**
     * Delivers an encrypted data key by invoking the success callback associated with the given request ID,
     * if such a callback exists, and passing the provided encrypted data to it.
     *
     * @param requestId The identifier for the request associated with the callback to be triggered.
     * @param encryptedData The encrypted data to be delivered to the callback.
     */
    fun deliverEncryptedDataKey(
        requestId: String,
        encryptedData: EncryptedData
    ) {
        callbacks.remove(requestId)?.onSucceeded?.invoke(encryptedData)
    }

    /**
     * Delivers the decrypted data to the corresponding callback identified by the request ID.
     * Removes the callback from the internal collection after invoking it.
     *
     * @param requestId A unique identifier for the request associated with the decrypted data.
     * @param encryptedData The decrypted data to be delivered to the callback.
     */
    fun deliverDecryptedData(
        requestId: String,
        encryptedData: ByteArray
    ) {
        callbacks.remove(requestId)?.onDecryptedData?.invoke(encryptedData)
    }

    /**
     * Delivers an error response to the callback associated with the given request ID.
     *
     * @param requestId The identifier of the request for which the error is being delivered.
     * @param code The error code indicating the type of error.
     * @param message The error message providing additional details about the error.
     */
    fun deliverError(
        requestId: String,
        code: Int,
        message: String
    ) {
        callbacks.remove(requestId)?.onError?.invoke(code, message)
    }

    /**
     * Handles the failure of a delivery request by removing the corresponding callback
     * and invoking its failure handler if available.
     *
     * @param requestId The unique identifier of the delivery request that has failed.
     */
    fun deliverFailed(requestId: String) {
        callbacks.remove(requestId)?.onFailed?.invoke()
    }

    /**
     * Clears all registered callbacks from the internal map.
     *
     * This method is typically used to reset the state of the biometric bridge,
     * ensuring that no callbacks remain registered.
     */
    fun clearCallbacks() {
        callbacks.clear()
    }
}
