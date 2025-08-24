package app.biometric.authenticate.data.dto

object Extras {
    internal const val EXTRA_REASON = "extra_reason"
    internal const val EXTRA_CONFIG_TITLE = "extra_config"
    internal const val EXTRA_CONFIG_DESCRIPTION = "extra_config_description"
    internal const val REQUEST_ID = "extra.request_id"
    internal const val EXTRA_CONFIG_NEGATIVE_BUTTON_TEXT = "extra_config_negative_button_text"
    internal const val EXTRA_CONFIG_ALLOW_DEVICE_CRED = "extra_config_allow_device_credential"
    internal const val EXTRA_RECEIVER = "extra_receiver"
    internal const val RESULT_CODE_SUCCESS = 1
    internal const val RESULT_CODE_CANCELED = 2
    internal const val RESULT_CODE_FAILED = 3
    internal const val KEY_ALIAS = "extra.key_alias"
    internal const val DATA_TO_ENCRYPT = "extra.data_to_encrypt"
    internal const val CIPHER_TEXT_TO_DECRYPT = "extra.cipher_text_to_decrypt"
    internal const val IV_PARAMETER = "extra.iv_parameter"
    internal const val BIOMETRIC_REQUEST_TYPE = "extra_biometric_request_type"
}

enum class BiometricRequestType {
    AUTHENTICATE,
    ENCRYPT,
    DECRYPT
}
