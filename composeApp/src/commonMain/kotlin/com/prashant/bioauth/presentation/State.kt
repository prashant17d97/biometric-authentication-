package com.prashant.bioauth.presentation

import app.biometric.authenticate.domain.models.Capability
import app.biometric.authenticate.domain.models.EncryptedData

data class State(
    val isLoading: Boolean = false,
    val capability: Capability? = null,
    val encryptedData: EncryptedData? = null,
    val decryptedText: String? = null,
    val lastMessage: String? = null,
    val error: String? = null
)
