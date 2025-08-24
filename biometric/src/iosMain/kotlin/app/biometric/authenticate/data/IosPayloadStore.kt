package app.biometric.authenticate.data

import app.biometric.authenticate.domain.models.EncryptedData
import app.biometric.authenticate.domain.repo.PayloadStore
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSUserDefaults
import platform.Foundation.base64EncodedStringWithOptions
import platform.Foundation.create

class IosPayloadStore : PayloadStore {
    private val d = NSUserDefaults.standardUserDefaults

    override suspend fun save(
        alias: String,
        payload: EncryptedData
    ) {
        d.setObject(payload.iv.toNSData().base64EncodedStringWithOptions(0u), forKey = "iv.$alias")
        d.setObject(payload.cipherText.toNSData().base64EncodedStringWithOptions(0u), forKey = "ct.$alias")
        d.synchronize()
    }

    @OptIn(BetaInteropApi::class)
    override suspend fun load(alias: String): EncryptedData? {
        val ivB64 = d.stringForKey("iv.$alias") ?: return null
        val ctB64 = d.stringForKey("ct.$alias") ?: return null

        val ivData = NSData.create(base64Encoding = ivB64) ?: return null
        val ctData = NSData.create(base64Encoding = ctB64) ?: return null

        return EncryptedData(
            iv = ivData.toByteArray(),
            cipherText = ctData.toByteArray()
        )
    }

    override suspend fun delete(alias: String) {
        d.removeObjectForKey("iv.$alias")
        d.removeObjectForKey("ct.$alias")
        d.synchronize()
    }
}

// tiny helpers
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun ByteArray.toNSData(): NSData =
    this.usePinned { NSData.create(bytes = it.addressOf(0), length = this.size.toULong()) }

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val out = ByteArray(length.toInt())
    out.usePinned { pinned -> platform.posix.memcpy(pinned.addressOf(0), bytes, length) }
    return out
}
