package app.biometric.authenticate

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import app.biometric.authenticate.data.dto.BiometricRequestType
import app.biometric.authenticate.data.dto.Extras
import app.biometric.authenticate.data.repo.BiometricControllerImpl
import app.biometric.authenticate.utils.BiometricBridge
import kotlinx.coroutines.launch

internal class BiometricHostActivity : FragmentActivity() {
    private val biometricController: BiometricControllerImpl by lazy {
        BiometricControllerImpl(
            intent = intent,
            activity = this@BiometricHostActivity
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            handleRequest()
        }
    }

    private suspend fun handleRequest() {
        when (intent.getStringExtra(Extras.BIOMETRIC_REQUEST_TYPE)) {
            BiometricRequestType.AUTHENTICATE.name -> authenticate()
            BiometricRequestType.ENCRYPT.name -> encrypt()
            BiometricRequestType.DECRYPT.name -> decrypt()
        }
    }

    private suspend fun encrypt() {
        biometricController.encryptAuthentication(
            onSuccess = {
                BiometricBridge.deliverEncryptedDataKey(getRequestId(), it)
                finish()
            },
            onError = { code, message ->
                BiometricBridge.deliverError(
                    getRequestId(),
                    code,
                    message
                )
                finish()
            },
            onFailed = {
                BiometricBridge.deliverError(
                    getRequestId(),
                    Extras.RESULT_CODE_FAILED,
                    "Encryption failed"
                )
                finish()
            }
        )
    }

    private suspend fun authenticate() {
        biometricController.authenticate(
            onSuccess = {
                BiometricBridge.deliverSuccess(getRequestId())
                println("authenticate: OnSuccess delivered")
                finish()
            },
            onFailed = {
                BiometricBridge.deliverFailed(
                    getRequestId(),
                )
                println("authenticate: OnFailed delivered")
                finish()
            },
            onError = { code, message ->
                println("authenticate: onError delivered: $code, $message")
                BiometricBridge.deliverError(getRequestId(), code, message)
                finish()
            },
        )
    }

    private suspend fun decrypt() {
        biometricController.decryptAuthentication(
            onSuccess = {
                BiometricBridge.deliverDecryptedData(
                    getRequestId(),
                    it
                )
                finish()
            },
            onError = { code, message ->
                BiometricBridge.deliverError(
                    getRequestId(),
                    code,
                    message
                )
                finish()
            },
            onFailed = {
                BiometricBridge.deliverFailed(
                    getRequestId()
                )
                finish()
            }
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        BiometricBridge.clearCallbacks()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        BiometricBridge.deliverError(
            getRequestId(),
            Extras.RESULT_CODE_CANCELED,
            "Biometric canceled"
        )
    }

    private fun getRequestId(): String =
        intent.getStringExtra(Extras.REQUEST_ID) ?: throw IllegalArgumentException("Request ID is missing")
}
