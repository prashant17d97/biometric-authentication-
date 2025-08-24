// androidMain/app/statusdial/biometric/data/prompt/PromptGatewayAndroid.kt
package app.statusdial.biometeric.data.prompt

import android.content.Context
import android.content.Intent
import androidx.biometric.BiometricManager
import app.statusdial.biometeric.BiometricHostActivity
import app.statusdial.biometeric.data.dto.BiometricRequestType
import app.statusdial.biometeric.data.dto.Extras.BIOMETRIC_REQUEST_TYPE
import app.statusdial.biometeric.data.dto.Extras.CIPHER_TEXT_TO_DECRYPT
import app.statusdial.biometeric.data.dto.Extras.DATA_TO_ENCRYPT
import app.statusdial.biometeric.data.dto.Extras.EXTRA_CONFIG_ALLOW_DEVICE_CRED
import app.statusdial.biometeric.data.dto.Extras.EXTRA_CONFIG_DESCRIPTION
import app.statusdial.biometeric.data.dto.Extras.EXTRA_CONFIG_NEGATIVE_BUTTON_TEXT
import app.statusdial.biometeric.data.dto.Extras.EXTRA_CONFIG_TITLE
import app.statusdial.biometeric.data.dto.Extras.IV_PARAMETER
import app.statusdial.biometeric.data.dto.Extras.KEY_ALIAS
import app.statusdial.biometeric.data.dto.Extras.REQUEST_ID
import app.statusdial.biometeric.domain.models.BiometricResult
import app.statusdial.biometeric.domain.models.BiometricResults
import app.statusdial.biometeric.domain.models.BiometricType
import app.statusdial.biometeric.domain.models.Capability
import app.statusdial.biometeric.domain.models.EncryptedData
import app.statusdial.biometeric.domain.models.PromptConfig
import app.statusdial.biometeric.domain.repo.PromptGateway
import app.statusdial.biometeric.utils.BiometricBridge
import app.statusdial.core.platform.AndroidContextProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume

internal class PromptGatewayAndroid : PromptGateway {
    private val appContext: Context by lazy {
        AndroidContextProvider.context
    }

    override suspend fun canAuthenticate(allowDeviceCredential: Boolean): Capability {
        val bm = BiometricManager.from(appContext)
        val authenticators =
            if (allowDeviceCredential) {
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            } else {
                BiometricManager.Authenticators.BIOMETRIC_WEAK
            }

        val r = bm.canAuthenticate(authenticators)
        val available = r == BiometricManager.BIOMETRIC_SUCCESS
        val enrolled = r != BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED
        val type =
            when {
                available -> BiometricType.STRONG
                enrolled -> BiometricType.WEAK
                else -> BiometricType.NONE
            }
        return Capability(available, enrolled, type)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun authenticate(promptConfig: PromptConfig): BiometricResult<Unit> {
        val requestId = UUID.randomUUID().toString()
        val deferred = CompletableDeferred<BiometricResult<Unit>>()
        BiometricBridge.register(
            requestId = requestId,
            onSucceeded = {
                print("authenticate: onSucceeded")
                deferred.complete(BiometricResults.success(Unit))
            },
            onError = { code, message ->
                print("authenticate: $code, $message")
                deferred.complete(BiometricResults.failed(code, message))
            },
            onFailed = {
                print("authenticate: onFailed")
                deferred.complete(BiometricResults.canceled())
            }
        )

        val intent =
            Intent(appContext, BiometricHostActivity::class.java).apply {
                putExtra(REQUEST_ID, requestId)
                putExtra(EXTRA_CONFIG_TITLE, promptConfig.title)
                putExtra(EXTRA_CONFIG_DESCRIPTION, promptConfig.subtitle)
                putExtra(EXTRA_CONFIG_NEGATIVE_BUTTON_TEXT, promptConfig.negativeButtonText)
                putExtra(EXTRA_CONFIG_ALLOW_DEVICE_CRED, promptConfig.allowDeviceCredential)
                putExtra(BIOMETRIC_REQUEST_TYPE, BiometricRequestType.AUTHENTICATE.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

        appContext.startActivity(intent)

        // Make it cancellable from the coroutine side (optional)
        return suspendCancellableCoroutine { cont ->
            deferred.invokeOnCompletion {
                if (cont.isActive) cont.resume(deferred.getCompleted())
            }
            cont.invokeOnCancellation {
                // no-op; Activity will finish on its own if user cancels
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun encrypt(
        promptConfig: PromptConfig,
        keyAlias: String,
        data: ByteArray
    ): BiometricResult<EncryptedData> {
        val requestId = UUID.randomUUID().toString()

        val deferred = CompletableDeferred<BiometricResult<EncryptedData>>()
        BiometricBridge.register(requestId = requestId, onSucceeded = {
            it?.let { value -> deferred.complete(BiometricResults.success(value)) } ?: deferred.complete(
                BiometricResults.failed()
            )
        }, onError = { code, message ->
            deferred.complete(BiometricResults.failed(code, message))
        }, onFailed = {
            deferred.complete(BiometricResults.canceled())
        })

        val intent =
            Intent(appContext, BiometricHostActivity::class.java).apply {
                putExtra(REQUEST_ID, requestId)
                putExtra(EXTRA_CONFIG_TITLE, promptConfig.title)
                putExtra(EXTRA_CONFIG_DESCRIPTION, promptConfig.subtitle)
                putExtra(EXTRA_CONFIG_NEGATIVE_BUTTON_TEXT, promptConfig.negativeButtonText)
                putExtra(EXTRA_CONFIG_ALLOW_DEVICE_CRED, promptConfig.allowDeviceCredential)
                putExtra(KEY_ALIAS, keyAlias)
                putExtra(DATA_TO_ENCRYPT, data)
                putExtra(BIOMETRIC_REQUEST_TYPE, BiometricRequestType.ENCRYPT.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

        appContext.startActivity(intent)

        // Make it cancellable from the coroutine side (optional)
        return suspendCancellableCoroutine { cont ->
            deferred.invokeOnCompletion {
                if (cont.isActive) cont.resume(deferred.getCompleted())
            }
            cont.invokeOnCancellation {
                // no-op; Activity will finish on its own if user cancels
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun decrypt(
        promptConfig: PromptConfig,
        keyAlias: String,
        encryptedData: EncryptedData
    ): BiometricResult<ByteArray> {
        val requestId = UUID.randomUUID().toString()

        val deferred = CompletableDeferred<BiometricResult<ByteArray>>()
        BiometricBridge.register(requestId = requestId, onSucceeded = {}, onDecryptedData = {
            it?.let { value -> deferred.complete(BiometricResults.success(value)) } ?: deferred.complete(
                BiometricResults.failed()
            )
        }, onError = { code, message ->
            deferred.complete(BiometricResults.failed(code, message))
        }, onFailed = {
            deferred.complete(BiometricResults.canceled())
        })

        val intent =
            Intent(appContext, BiometricHostActivity::class.java).apply {
                putExtra(REQUEST_ID, requestId)
                putExtra(EXTRA_CONFIG_TITLE, promptConfig.title)
                putExtra(EXTRA_CONFIG_DESCRIPTION, promptConfig.subtitle)
                putExtra(EXTRA_CONFIG_NEGATIVE_BUTTON_TEXT, promptConfig.negativeButtonText)
                putExtra(EXTRA_CONFIG_ALLOW_DEVICE_CRED, promptConfig.allowDeviceCredential)
                putExtra(KEY_ALIAS, keyAlias)
                putExtra(BIOMETRIC_REQUEST_TYPE, BiometricRequestType.DECRYPT.name)
                putExtra(IV_PARAMETER, encryptedData.iv)
                putExtra(CIPHER_TEXT_TO_DECRYPT, encryptedData.cipherText)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

        appContext.startActivity(intent)

        // Make it cancellable from the coroutine side (optional)
        return suspendCancellableCoroutine { cont ->
            deferred.invokeOnCompletion {
                if (cont.isActive) cont.resume(deferred.getCompleted())
            }
            cont.invokeOnCancellation {
                // no-op; Activity will finish on its own if user cancels
            }
        }
    }
}
