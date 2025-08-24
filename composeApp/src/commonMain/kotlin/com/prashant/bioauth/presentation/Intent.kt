package com.prashant.bioauth.presentation

import app.biometric.authenticate.domain.models.EncryptedData

sealed class Intent {
        object CheckCapability : Intent()
        object Authenticate : Intent()
        data class Encrypt(val alias: String, val plainText: String) : Intent()
        data class Decrypt(val alias: String, val data: EncryptedData) : Intent()
        data class SecureEncrypt(val alias: String, val plainText: String) : Intent()
        data class SecureDecrypt(val alias: String) : Intent()
        data class Delete(val alias: String) : Intent()
    }
