package app.biometric.authenticate.utils

import app.biometric.authenticate.data.models.BiometricTypeEnum

/**
 * Utility object for handling biometric-related operations.
 *
 * This object facilitates checking the availability of biometric authentication
 * and determining the type of biometric authentication supported by the device.
 */
@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect object BiometricUtils {
    val canUseBiometrics: Boolean

    /**
     * Retrieves the type of biometric authentication available on the device.
     *
     * @return [app.biometric.authenticate.data.models.BiometricTypeEnum] representing the type of biometric authentication.
     */
    fun getBiometricType(): BiometricTypeEnum
}
