package app.biometric.authenticate

import app.biometric.authenticate.BiometricManager.Companion.getInstance
import app.biometric.authenticate.data.SecureVaultRepository
import app.biometric.authenticate.di.Provider.payloadStore
import app.biometric.authenticate.di.Provider.promptGateway
import app.biometric.authenticate.domain.models.BiometricResult
import app.biometric.authenticate.domain.models.BiometricResults
import app.biometric.authenticate.domain.models.Capability
import app.biometric.authenticate.domain.models.EncryptedData
import app.biometric.authenticate.domain.models.PromptConfig
import app.biometric.authenticate.domain.repo.BiometricAuthRepository
import app.biometric.authenticate.domain.repo.BiometricCryptoRepository
import app.biometric.authenticate.domain.repo.PromptGateway
import app.biometric.authenticate.domain.usecase.Authenticate
import app.biometric.authenticate.domain.usecase.Decrypt
import app.biometric.authenticate.domain.usecase.DecryptFromVault
import app.biometric.authenticate.domain.usecase.Delete
import app.biometric.authenticate.domain.usecase.Encrypt
import app.biometric.authenticate.domain.usecase.EncryptWithSecureVault
import app.biometric.authenticate.domain.usecase.GetCapability
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.internal.SynchronizedObject
import kotlinx.coroutines.internal.synchronized

/**
 * A comprehensive biometric authentication and cryptographic operations manager for Kotlin Multiplatform.
 *
 * This class provides a unified interface for biometric authentication, data encryption/decryption,
 * and secure storage operations across different platforms (Android, iOS). It acts as the primary
 * entry point for all biometric-related functionality in your application.
 *
 * ## Key Features
 *
 * - **Cross-platform biometric authentication** - Works seamlessly on Android and iOS
 * - **Biometric-protected encryption/decryption** - Encrypt data that can only be decrypted with biometric verification
 * - **Secure vault integration** - Store encrypted data securely with automatic key management
 * - **Configurable prompts** - Customize biometric prompts with titles, subtitles, and button text
 * - **Capability detection** - Check biometric availability and enrollment status
 * - **Thread-safe singleton** - Single instance shared across your application
 *
 * ## Architecture
 *
 * The manager follows a clean architecture pattern with:
 * - **Repository Layer**: Abstracts biometric operations through `BiometricAuthRepository` and `BiometricCryptoRepository`
 * - **Use Case Layer**: Provides specific operations like `Authenticate`, `Encrypt`, `Decrypt`, etc.
 * - **Gateway Layer**: Platform-specific implementations for biometric prompts
 * - **Storage Layer**: Secure vault for encrypted data persistence
 *
 * ## Usage Examples
 *
 * ### Basic Authentication
 * ```kotlin
 * val manager = BiometricManager.getInstance()
 * val result = manager
 *     .applyPromptConfig(
 *         PromptConfig(
 *             title = "Login Required",
 *             subtitle = "Please authenticate to continue"
 *         )
 *     )
 *     .auth()
 *
 * when (result) {
 *     is BiometricResult.Success -> println("Authentication successful")
 *     is BiometricResult.Failed -> println("Failed: ${result.reason}")
 *     BiometricResult.Canceled -> println("User canceled")
 * }
 * ```
 *
 * ### Encrypt and Store Data
 * ```kotlin
 * val sensitiveData = "user_token_12345".encodeToByteArray()
 * val result = manager.encryptWithSecureVault("user_token", sensitiveData)
 * ```
 *
 * ### Decrypt from Secure Storage
 * ```kotlin
 * val result = manager.decryptFromVault("user_token")
 * result.onSuccess { decryptedData ->
 *     val token = decryptedData.decodeToString()
 *     // Use the decrypted token
 * }
 * ```
 *
 * ### Check Biometric Capability
 * ```kotlin
 * val capability = manager.capability()
 * if (capability.available) {
 *     // Proceed with biometric operations
 * }
 * ```
 *
 * ## Configuration
 *
 * The manager uses a `PromptConfig` to customize biometric prompts:
 *
 * ```kotlin
 * manager.updatePromptConfig {
 *     copy(
 *         title = "Secure Access",
 *         subtitle = "Verify your identity to continue",
 *         negativeButtonText = "Cancel",
 *         allowDeviceCredential = true
 *     )
 * }
 * ```
 *
 * ## Thread Safety
 *
 * This class is thread-safe and implements a singleton pattern. All operations can be safely
 * called from multiple threads or coroutines concurrently.
 *
 * ## Platform Support
 *
 * - **Android**: Uses AndroidX Biometric library with Logcat-like logging
 * - **iOS**: Uses LocalAuthentication framework with Xcode console logging
 * - **Other platforms**: Graceful fallback implementations
 *
 * ## Error Handling
 *
 * All operations return `BiometricResult<T>` which provides comprehensive error information:
 * - `Success<T>`: Operation completed successfully with result data
 * - `Failed`: Operation failed with error code and message
 * - `Canceled`: User canceled the biometric prompt
 *
 * ## Dependencies
 *
 * The manager lazily initializes its dependencies:
 * - `PromptGateway`: Platform-specific biometric prompt implementation
 * - `PayloadStore`: Secure storage backend
 * - `SecureVaultRepository`: High-level storage operations
 *
 * @see BiometricResult For result handling patterns
 * @see PromptConfig For prompt customization options
 * @see BiometricAuthRepository For authentication operations
 * @see BiometricCryptoRepository For cryptographic operations
 *
 * @since 1.0.0
 * @author Prashant Singh
 */
class BiometricManager private constructor() {
    private var promptConfig: PromptConfig = PromptConfig()

    private val prompt: PromptGateway by lazy { promptGateway() }
    private val store by lazy { payloadStore() }
    private val vault by lazy { SecureVaultRepository(store) }

    private val authRepo by lazy {
        object : BiometricAuthRepository {
            override suspend fun getCapability(): Capability =
                prompt.canAuthenticate(promptConfig.allowDeviceCredential)

            override suspend fun authenticate(): BiometricResult<Unit> = prompt.authenticate(promptConfig)
        }
    }

    private val cryptoRepo by lazy {
        object : BiometricCryptoRepository {
            override suspend fun encrypt(
                alias: String,
                data: ByteArray
            ): BiometricResult<EncryptedData> =
                prompt.encrypt(
                    promptConfig = promptConfig,
                    keyAlias = alias,
                    data = data,
                )

            override suspend fun encryptWithSecureVault(
                alias: String,
                data: ByteArray
            ): BiometricResult<Unit> {
                val encryptResponse =
                    prompt.encrypt(
                        promptConfig = promptConfig,
                        keyAlias = alias,
                        data
                    )
                return when (encryptResponse) {
                    is BiometricResult.Success -> {
                        try {
                            vault.write(alias, encryptResponse.data)
                            BiometricResult.Success(Unit)
                        } catch (e: Exception) {
                            BiometricResult.Failed(-1, "Failed to store encrypted data: ${e.message}")
                        }
                    }

                    is BiometricResult.Failed ->
                        BiometricResults.failed(
                            encryptResponse.code,
                            encryptResponse.reason
                        )

                    BiometricResult.Canceled -> BiometricResults.canceled()
                }
            }

            override suspend fun decrypt(
                alias: String,
                payload: EncryptedData
            ): BiometricResult<ByteArray> = prompt.decrypt(promptConfig, alias, payload)

            override suspend fun decryptFromSecureVault(alias: String): BiometricResult<ByteArray> {
                val encryptedData = vault.read(alias).getOrNull()
                encryptedData ?: return BiometricResult.Failed(
                    -1,
                    "No encrypted data found for alias: $alias"
                )
                return prompt.decrypt(promptConfig, alias, encryptedData)
            }

            override suspend fun deleteKey(alias: String): BiometricResult<Unit> =
                try {
                    vault.delete(alias)
                    BiometricResult.Success(Unit)
                } catch (e: Exception) {
                    BiometricResult.Failed(-1, "Failed to delete key or data: ${e.message}")
                }
        }
    }

    /**
     * Use case for biometric authentication operations.
     *
     * Provides simple authentication without data encryption/decryption.
     * Useful for login flows or access verification.
     */
    val auth: Authenticate by lazy { Authenticate(authRepo) }

    /**
     * Use case for checking biometric capability and availability.
     *
     * Use this to determine if biometric authentication is available,
     * enrolled, and what type of biometric authentication is supported.
     */
    val capability: GetCapability by lazy { GetCapability(authRepo) }

    /**
     * Use case for encrypting data with biometric protection.
     *
     * Returns the encrypted data that you must store yourself.
     * For automatic storage, use [encryptWithSecureVault] instead.
     */
    val encrypt: Encrypt by lazy { Encrypt(cryptoRepo) }

    /**
     * Use case for encrypting data and storing it in the secure vault.
     *
     * Combines encryption with automatic secure storage. The encrypted
     * data is stored using the provided alias and can be retrieved
     * later using [decryptFromVault].
     */
    val encryptWithSecureVault: EncryptWithSecureVault by lazy { EncryptWithSecureVault(cryptoRepo) }

    /**
     * Use case for decrypting data from the secure vault.
     *
     * Retrieves and decrypts data that was previously stored using
     * [encryptWithSecureVault]. Requires biometric authentication.
     */
    val decryptFromVault: DecryptFromVault by lazy { DecryptFromVault(cryptoRepo) }

    /**
     * Use case for decrypting externally stored encrypted data.
     *
     * Use this when you have encrypted data from [encrypt] that you
     * stored yourself, rather than using the secure vault.
     */
    val decrypt: Decrypt by lazy { Decrypt(cryptoRepo) }

    /**
     * Use case for deleting stored keys and encrypted data.
     *
     * Removes both the encryption key and any associated encrypted
     * data from the secure vault.
     */
    val delete: Delete by lazy { Delete(cryptoRepo) }

    companion object {
        private var instance: BiometricManager? = null

        @OptIn(InternalCoroutinesApi::class)
        private val lock = SynchronizedObject()

        /**
         * Returns the singleton instance of BiometricManager.
         *
         * This method is thread-safe and will create the instance on first access.
         * Subsequent calls will return the same instance.
         *
         * @return The singleton BiometricManager instance
         */
        @OptIn(InternalCoroutinesApi::class)
        fun getInstance(): BiometricManager =
            instance ?: synchronized(lock) {
                instance ?: BiometricManager().also { instance = it }
            }

        /**
         * Creates a new instance of BiometricManager.
         *
         * This bypasses the singleton pattern and creates a fresh instance.
         * Useful for testing or when you need isolated instances.
         *
         * @return A new BiometricManager instance
         */
        fun createInstance(): BiometricManager = BiometricManager()

        /**
         * Resets the singleton instance.
         *
         * This will cause the next call to [getInstance] to create a new instance.
         * Primarily useful for testing scenarios where you need a clean state.
         */
        @OptIn(InternalCoroutinesApi::class)
        fun resetInstance() {
            synchronized(lock) {
                instance = null
            }
        }
    }

    /**
     * Applies a new prompt configuration to this manager.
     *
     * This completely replaces the current prompt configuration with the provided one.
     * All subsequent biometric operations will use this new configuration.
     *
     * @param config The new prompt configuration to apply
     * @return This BiometricManager instance for method chaining
     *
     * @see updatePromptConfig For modifying the current configuration
     */
    fun applyPromptConfig(config: PromptConfig): BiometricManager {
        this.promptConfig = config
        return this
    }

    /**
     * Updates the current prompt configuration using a transformation function.
     *
     * This allows you to modify specific properties of the current configuration
     * while keeping others unchanged. More convenient than [applyPromptConfig]
     * when you only want to change a few properties.
     *
     * @param config A lambda that receives the current PromptConfig and returns a modified version
     * @return This BiometricManager instance for method chaining
     *
     * Example:
     * ```kotlin
     * manager.updatePromptConfig {
     *     copy(title = "New Title", allowDeviceCredential = true)
     * }
     * ```
     */
    fun updatePromptConfig(config: PromptConfig.() -> PromptConfig): BiometricManager {
        this.promptConfig = this.promptConfig.config()
        return this
    }

    /**
     * Returns a copy of the current prompt configuration.
     *
     * This provides read-only access to the current configuration without
     * allowing modification of the internal state.
     *
     * @return A copy of the current PromptConfig
     */
    fun getPromptConfig(): PromptConfig = promptConfig.copy()

    /**
     * Resets the prompt configuration to its default values.
     *
     * This will restore the default PromptConfig settings, clearing any
     * customizations that were applied through [applyPromptConfig] or
     * [updatePromptConfig].
     *
     * @return This BiometricManager instance for method chaining
     */
    fun resetPromptConfig(): BiometricManager {
        this.promptConfig = PromptConfig()
        return this
    }
}
