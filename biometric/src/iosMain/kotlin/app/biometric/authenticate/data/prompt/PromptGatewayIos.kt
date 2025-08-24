package app.biometric.authenticate.data.prompt

import app.biometric.authenticate.domain.models.BiometricResult
import app.biometric.authenticate.domain.models.BiometricType
import app.biometric.authenticate.domain.models.Capability
import app.biometric.authenticate.domain.models.EncryptedData
import app.biometric.authenticate.domain.models.PromptConfig
import app.biometric.authenticate.domain.repo.PromptGateway
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.refTo
import kotlinx.cinterop.value
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.CoreCrypto.CCCrypt
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFDataGetBytes
import platform.CoreFoundation.CFDataGetLength
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFRangeMake
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.Foundation.NSError
import platform.LocalAuthentication.LABiometryTypeFaceID
import platform.LocalAuthentication.LABiometryTypeNone
import platform.LocalAuthentication.LABiometryTypeTouchID
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAErrorAppCancel
import platform.LocalAuthentication.LAErrorSystemCancel
import platform.LocalAuthentication.LAErrorUserCancel
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleWhenUnlockedThisDeviceOnly
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecRandomDefault
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.size_tVar

@OptIn(ExperimentalForeignApi::class)
internal class PromptGatewayIos : PromptGateway {
    override suspend fun authenticate(promptConfig: PromptConfig): BiometricResult<Unit> =
        suspendCancellableCoroutine { cont ->
            val ctx = LAContext()

            // If device credential fallback is NOT allowed, hide "Enter Passcode"
            if (!promptConfig.allowDeviceCredential) {
                // Empty string hides fallback button
                ctx.localizedFallbackTitle = ""
            }

            // Set custom cancel button text if provided
            if (promptConfig.negativeButtonText.isNotBlank()) {
                ctx.localizedCancelTitle = promptConfig.negativeButtonText
            }

            val policy =
                if (promptConfig.allowDeviceCredential) {
                    LAPolicyDeviceOwnerAuthentication
                } else {
                    LAPolicyDeviceOwnerAuthenticationWithBiometrics
                }

            val prompt =
                buildString {
                    append(promptConfig.title.takeIf { it.isNotBlank() } ?: "Authenticate")
                    if (promptConfig.subtitle?.isNotBlank() == true) {
                        append("\n${promptConfig.subtitle}")
                    }
                }

            ctx.evaluatePolicy(policy, prompt) { success: Boolean, error: NSError? ->
                if (!cont.isActive) return@evaluatePolicy

                if (success) {
                    cont.resume(BiometricResult.Success(Unit)) { _, _, _ -> }
                } else {
                    val code = error?.code?.toInt() ?: -1
                    val message = error?.localizedDescription ?: "Authentication failed"
                    println("LAError code: $code, message: ${error?.localizedDescription}")

                    val canceled =
                        when (code) {
                            LAErrorUserCancel.toInt(),
                            LAErrorSystemCancel.toInt(),
                            LAErrorAppCancel.toInt() -> true

                            else -> false
                        }

                    if (canceled) {
                        cont.resume(BiometricResult.Canceled) { _, _, _ -> }
                    } else {
                        cont.resume(BiometricResult.Failed(code, message)) { _, _, _ -> }
                    }
                }
            }
        }

    override suspend fun canAuthenticate(allowDeviceCredential: Boolean): Capability {
        val ctx = LAContext()
        val policy =
            if (allowDeviceCredential) {
                LAPolicyDeviceOwnerAuthentication
            } else {
                LAPolicyDeviceOwnerAuthenticationWithBiometrics
            }

        val available = ctx.canEvaluatePolicy(policy, null)
        val enrolled = ctx.biometryType != LABiometryTypeNone
        val type =
            when (ctx.biometryType) {
                LABiometryTypeFaceID -> BiometricType.STRONG
                LABiometryTypeTouchID -> BiometricType.STRONG // TouchID is also strong on iOS
                else -> BiometricType.NONE
            }

        return Capability(
            available = available,
            enrolled = enrolled,
            type = type
        )
    }

    override suspend fun encrypt(
        promptConfig: PromptConfig,
        keyAlias: String,
        data: ByteArray
    ): BiometricResult<EncryptedData> =
        suspendCancellableCoroutine { cont ->

            // First authenticate the user
            val ctx = LAContext()

            if (!promptConfig.allowDeviceCredential) {
                ctx.localizedFallbackTitle = ""
            }

            if (promptConfig.negativeButtonText.isNotBlank()) {
                ctx.localizedCancelTitle = promptConfig.negativeButtonText
            }

            val policy =
                if (promptConfig.allowDeviceCredential) {
                    LAPolicyDeviceOwnerAuthentication
                } else {
                    LAPolicyDeviceOwnerAuthenticationWithBiometrics
                }

            val prompt =
                buildString {
                    append(promptConfig.title.takeIf { it.isNotBlank() } ?: "Encrypt Data")
                    if (promptConfig.subtitle?.isNotBlank() == true) {
                        append("\n${promptConfig.subtitle}")
                    }
                }

            ctx.evaluatePolicy(policy, prompt) { success: Boolean, error: NSError? ->
                if (!cont.isActive) return@evaluatePolicy

                if (success) {
                    // Authentication successful, now perform encryption
                    try {
                        val encryptedData = performEncryption(keyAlias, data)
                        if (encryptedData != null) {
                            cont.resume(BiometricResult.Success(encryptedData)) { _, _, _ -> }
                        } else {
                            cont.resume(BiometricResult.Failed(-1, "Encryption failed")) { _, _, _ -> }
                        }
                    } catch (e: Exception) {
                        cont.resume(BiometricResult.Failed(-1, "Encryption error: ${e.message}")) { _, _, _ -> }
                    }
                } else {
                    val code = error?.code?.toInt() ?: -1
                    val message = error?.localizedDescription ?: "Authentication failed"
                    println("LAError enc code: $code, message: ${error?.localizedDescription}")

                    val canceled =
                        when (code) {
                            LAErrorUserCancel.toInt(),
                            LAErrorSystemCancel.toInt(),
                            LAErrorAppCancel.toInt() -> true

                            else -> false
                        }

                    if (canceled) {
                        cont.resume(BiometricResult.Canceled) { _, _, _ -> }
                    } else {
                        cont.resume(BiometricResult.Failed(code, message)) { _, _, _ -> }
                    }
                }
            }
        }

    override suspend fun decrypt(
        promptConfig: PromptConfig,
        keyAlias: String,
        encryptedData: EncryptedData
    ): BiometricResult<ByteArray> =
        suspendCancellableCoroutine { cont ->

            // First authenticate the user
            val ctx = LAContext()

            if (!promptConfig.allowDeviceCredential) {
                ctx.localizedFallbackTitle = ""
            }

            if (promptConfig.negativeButtonText.isNotBlank()) {
                ctx.localizedCancelTitle = promptConfig.negativeButtonText
            }

            // FIXED: Use the same policy logic as authenticate() method
            val policy =
                if (promptConfig.allowDeviceCredential) {
                    LAPolicyDeviceOwnerAuthentication
                } else {
                    LAPolicyDeviceOwnerAuthenticationWithBiometrics
                }

            val prompt =
                buildString {
                    append(promptConfig.title.takeIf { it.isNotBlank() } ?: "Decrypt Data")
                    if (promptConfig.subtitle?.isNotBlank() == true) {
                        append("\n${promptConfig.subtitle}")
                    }
                }

            ctx.evaluatePolicy(policy, prompt) { success: Boolean, error: NSError? ->
                if (!cont.isActive) return@evaluatePolicy

                if (success) {
                    // Authentication successful, now perform decryption
                    try {
                        val decryptedData = performDecryption(keyAlias, encryptedData)
                        if (decryptedData != null) {
                            cont.resume(BiometricResult.Success(decryptedData)) { _, _, _ -> }
                        } else {
                            cont.resume(BiometricResult.Failed(-1, "Decryption failed")) { _, _, _ -> }
                        }
                    } catch (e: Exception) {
                        cont.resume(BiometricResult.Failed(-1, "Decryption error: ${e.message}")) { _, _, _ -> }
                    }
                } else {
                    val code = error?.code?.toInt() ?: -1
                    val message = error?.localizedDescription ?: "Authentication failed"
                    println("LAError dec code: $code, message: ${error?.localizedDescription}")

                    val canceled =
                        when (code) {
                            LAErrorUserCancel.toInt(),
                            LAErrorSystemCancel.toInt(),
                            LAErrorAppCancel.toInt() -> true

                            else -> false
                        }

                    if (canceled) {
                        cont.resume(BiometricResult.Canceled) { _, _, _ -> }
                    } else {
                        cont.resume(BiometricResult.Failed(code, message)) { _, _, _ -> }
                    }
                }
            }
        }

    /**
     * Performs AES encryption using iOS Keychain Services
     */
    private fun performEncryption(
        keyAlias: String,
        data: ByteArray
    ): EncryptedData? {
        return try {
            // Create or get encryption key from Keychain
            val key = getOrCreateSymmetricKey(keyAlias) ?: return null

            // Generate random IV
            val iv = ByteArray(16) // AES block size
            SecRandomCopyBytes(kSecRandomDefault, iv.size.convert(), iv.refTo(0))

            // Perform encryption using CommonCrypto
            val encrypted = aesEncrypt(data, key, iv)

            if (encrypted != null) {
                EncryptedData(
                    cipherText = encrypted,
                    iv = iv
                )
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Performs AES decryption using iOS Keychain Services
     */
    private fun performDecryption(
        keyAlias: String,
        encryptedData: EncryptedData
    ): ByteArray? {
        return try {
            // Get encryption key from Keychain
            val key = getSymmetricKey(keyAlias) ?: return null

            // Perform decryption using CommonCrypto
            aesDecrypt(encryptedData.cipherText, key, encryptedData.iv)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Creates or retrieves a symmetric key from the iOS Keychain
     */
    private fun getOrCreateSymmetricKey(keyAlias: String): ByteArray? {
        // Try to get existing key first
        getSymmetricKey(keyAlias)?.let { return it }

        // Create new key if it doesn't exist
        return createSymmetricKey(keyAlias)
    }

    /**
     * Retrieves an existing symmetric key from the Keychain
     */
    private fun getSymmetricKey(keyAlias: String): ByteArray? {
        memScoped {
            val query = CFDictionaryCreateMutable(null, 0, null, null)

            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, keyAlias.toCFString())
            CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
            CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)

            val result = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, result.ptr)

            CFRelease(query)

            return if (status == errSecSuccess) {
                val data = result.value as CFDataRef?
                if (data != null) {
                    val length = CFDataGetLength(data).toInt()
                    val keyData = ByteArray(length)
                    memScoped {
                        val buffer = UByteArray(length)
                        CFDataGetBytes(data, CFRangeMake(0, length.convert()), buffer.refTo(0))
                        for (i in 0 until length) {
                            keyData[i] = buffer[i].toByte()
                        }
                    }
                    keyData
                } else {
                    null
                }
            } else {
                null
            }
        }
    }

    /**
     * Creates a new symmetric key and stores it in the Keychain
     */
    private fun createSymmetricKey(keyAlias: String): ByteArray? {
        memScoped {
            // Generate 256-bit (32 bytes) AES key
            val keyData = ByteArray(32)
            val status = SecRandomCopyBytes(kSecRandomDefault, keyData.size.convert(), keyData.refTo(0))

            if (status != errSecSuccess) return null

            // Store key in Keychain
            val addQuery = CFDictionaryCreateMutable(null, 0, null, null)

            CFDictionaryAddValue(addQuery, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(addQuery, kSecAttrService, keyAlias.toCFString())
            CFDictionaryAddValue(addQuery, kSecValueData, keyData.toCFData())
            CFDictionaryAddValue(addQuery, kSecAttrAccessible, kSecAttrAccessibleWhenUnlockedThisDeviceOnly)

            val addStatus = SecItemAdd(addQuery, null)
            CFRelease(addQuery)

            return if (addStatus == errSecSuccess) keyData else null
        }
    }

    /**
     * Performs AES-CBC encryption using CommonCrypto
     */
    private fun aesEncrypt(
        data: ByteArray,
        key: ByteArray,
        iv: ByteArray
    ): ByteArray? {
        memScoped {
            val outputSize = data.size + 16 // Add padding space
            val output = ByteArray(outputSize)
            val outputLength = alloc<size_tVar>()

            val status =
                CCCrypt(
                    CC_ENCRYPT.convert(),
                    AES_ALGORITHM.convert(),
                    CC_PKCS7_PADDING_OPTION.convert(),
                    key.refTo(0),
                    key.size.convert(),
                    iv.refTo(0),
                    data.refTo(0),
                    data.size.convert(),
                    output.refTo(0),
                    outputSize.convert(),
                    outputLength.ptr
                )

            return if (status == CC_SUCCESS_STATUS) {
                output.copyOf(outputLength.value.toInt())
            } else {
                null
            }
        }
    }

    /**
     * Performs AES-CBC decryption using CommonCrypto
     */
    private fun aesDecrypt(
        cipherText: ByteArray,
        key: ByteArray,
        iv: ByteArray
    ): ByteArray? {
        memScoped {
            val outputSize = cipherText.size
            val output = ByteArray(outputSize)
            val outputLength = alloc<size_tVar>()

            val status =
                CCCrypt(
                    CC_DECRYPT_OPERATION.convert(),
                    AES_ALGORITHM.convert(),
                    CC_PKCS7_PADDING_OPTION.convert(),
                    key.refTo(0),
                    key.size.convert(),
                    iv.refTo(0),
                    cipherText.refTo(0),
                    cipherText.size.convert(),
                    output.refTo(0),
                    outputSize.convert(),
                    outputLength.ptr
                )

            return if (status == CC_SUCCESS_STATUS) {
                output.copyOf(outputLength.value.toInt())
            } else {
                null
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun String.toCFString(): CFStringRef? = CFStringCreateWithCString(null, this, kCFStringEncodingUTF8)

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toCFData(): CFDataRef? {
    memScoped {
        val ubyteArray = this@toCFData.toUByteArray()
        return CFDataCreate(null, ubyteArray.refTo(0), this@toCFData.size.convert())
    }
}

private const val CC_SUCCESS_STATUS = 0
private const val CC_ENCRYPT = 0
private const val CC_DECRYPT_OPERATION = 1
private const val AES_ALGORITHM = 0
private const val CC_PKCS7_PADDING_OPTION = 1
