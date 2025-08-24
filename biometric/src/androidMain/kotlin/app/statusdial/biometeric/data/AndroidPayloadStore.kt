package app.statusdial.biometeric.data

import android.content.Context
import android.util.Base64
import androidx.core.content.edit
import app.statusdial.biometeric.domain.models.EncryptedData
import app.statusdial.biometeric.domain.repo.PayloadStore
import app.statusdial.core.platform.AndroidContextProvider

class AndroidPayloadStore(
    prefsName: String = "secure_payloads"
) : PayloadStore {
    private val context: Context by lazy {
        AndroidContextProvider.context
    }
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override suspend fun save(
        alias: String,
        payload: EncryptedData
    ) {
        val ivB64 = Base64.encodeToString(payload.iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(payload.cipherText, Base64.NO_WRAP)
        prefs.edit {
            putString("${alias}_iv", ivB64)
                .putString("${alias}_ct", ctB64)
        }
    }

    override suspend fun load(alias: String): EncryptedData? {
        val ivB64 = prefs.getString("${alias}_iv", null) ?: return null
        val ctB64 = prefs.getString("${alias}_ct", null) ?: return null
        return EncryptedData(
            iv = Base64.decode(ivB64, Base64.NO_WRAP),
            cipherText = Base64.decode(ctB64, Base64.NO_WRAP)
        )
    }

    override suspend fun delete(alias: String) {
        prefs.edit { remove("${alias}_iv").remove("${alias}_ct") }
    }
}
