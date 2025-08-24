package com.prashant.bioauth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.biometric.authenticate.BiometricManager
import app.biometric.authenticate.domain.models.BiometricResult
import app.biometric.authenticate.domain.models.EncryptedData
import com.prashant.bioauth.utils.MutableHelper.update
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * AppViewModel implements a simple MVI (Model-View-Intent) setup around the biometric use cases.
 *
 * Intents expose operations:
 *  - Authenticate
 *  - Encrypt/Decrypt
 *  - SecureEncrypt/SecureDecrypt (via internal secure vault)
 *  - CheckCapability
 */
class AppViewModel : ViewModel() {
    private val biometricManager by lazy { BiometricManager.getInstance() }


    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()


    fun dispatch(intent: Intent) {
        when (intent) {
            is Intent.CheckCapability -> checkCapability()
            is Intent.Authenticate -> authenticate()
            is Intent.Encrypt -> encrypt(intent.alias, intent.plainText)
            is Intent.Decrypt -> decrypt(intent.alias, intent.data)
            is Intent.SecureEncrypt -> secureEncrypt(intent.alias, intent.plainText)
            is Intent.SecureDecrypt -> secureDecrypt(intent.alias)
            is Intent.Delete -> delete(intent.alias)
        }
    }

    private fun setLoading(loading: Boolean) =
        _state.update { it.copy(isLoading = loading, error = null, lastMessage = null) }

    private fun setError(message: String?) = _state.update { it.copy(isLoading = false, error = message) }

    private fun setMessage(message: String?) = _state.update { it.copy(isLoading = false, lastMessage = message) }

    private fun checkCapability() {
        viewModelScope.launch {
            setLoading(true)
            val result = biometricManager.capability()
            _state.update { it.copy(isLoading = false, capability = result) }
        }
    }

    private fun authenticate() {
        viewModelScope.launch {
            setLoading(true)
            when (val result = biometricManager.auth()) {
                is BiometricResult.Success -> setMessage("Authenticated")
                is BiometricResult.Canceled -> setError("User canceled")
                is BiometricResult.Failed -> setError(result.reason ?: "Authentication failed")
            }
        }
    }

    private fun encrypt(alias: String, plainText: String) {
        viewModelScope.launch {
            setLoading(true)
            val data = plainText.encodeToByteArray()
            when (val result = biometricManager.encrypt(alias, data)) {
                is BiometricResult.Success -> _state.update {
                    it.copy(
                        isLoading = false,
                        encryptedData = result.data,
                        lastMessage = "Encrypted"
                    )
                }

                is BiometricResult.Canceled -> setError("User canceled")
                is BiometricResult.Failed -> setError(result.reason ?: "Encrypt failed")
            }
        }
    }

    private fun decrypt(alias: String, payload: EncryptedData) {
        viewModelScope.launch {
            setLoading(true)
            when (val result = biometricManager.decrypt(alias, payload)) {
                is BiometricResult.Success -> {
                    val text = result.data.decodeToString()
                    _state.update { it.copy(isLoading = false, decryptedText = text, lastMessage = "Decrypted") }
                }

                is BiometricResult.Canceled -> setError("User canceled")
                is BiometricResult.Failed -> setError(result.reason ?: "Decrypt failed")
            }
        }
    }

    private fun secureEncrypt(alias: String, plainText: String) {
        viewModelScope.launch {
            setLoading(true)
            val data = plainText.encodeToByteArray()
            when (val result = biometricManager.encryptWithSecureVault(alias, data)) {
                is BiometricResult.Success -> setMessage("Securely encrypted & stored")
                is BiometricResult.Canceled -> setError("User canceled")
                is BiometricResult.Failed -> setError(result.reason ?: "Secure encrypt failed")
            }
        }
    }

    private fun secureDecrypt(alias: String) {
        viewModelScope.launch {
            setLoading(true)
            when (val result = biometricManager.decryptFromVault(alias)) {
                is BiometricResult.Success -> {
                    val text = result.data.decodeToString()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            decryptedText = text,
                            lastMessage = "Securely decrypted"
                        )
                    }
                }

                is BiometricResult.Canceled -> setError("User canceled")
                is BiometricResult.Failed -> setError(result.reason ?: "Secure decrypt failed")
            }
        }
    }

    private fun delete(alias: String) {
        viewModelScope.launch {
            setLoading(true)
            when (val result = biometricManager.delete(alias)) {
                is BiometricResult.Success -> setMessage("Deleted")
                is BiometricResult.Canceled -> setError("User canceled")
                is BiometricResult.Failed -> setError(result.reason ?: "Delete failed")
            }
        }
    }
}
