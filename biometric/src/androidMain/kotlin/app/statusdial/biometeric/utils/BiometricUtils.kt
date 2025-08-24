package app.statusdial.biometeric.utils

import androidx.biometric.BiometricManager
import app.statusdial.biometeric.data.models.BiometricTypeEnum
import app.statusdial.core.platform.AndroidContextProvider

/**
 * Utility object for handling biometric operations on the platform.
 * Provides functionality to determine the availability of biometric authentication
 * and to identify the type of biometric mechanism supported by the device.
 */
@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual object BiometricUtils {
    /**
     * Indicates whether biometric authentication can be used on the current device.
     *
     * The variable checks the device's biometric capabilities by interacting with the system's
     * [androidx.biometric.BiometricManager]. It determines whether the device supports biometric authentication
     * with a strong level of validation, such as fingerprint or facial recognition, and if it
     * is available and properly enrolled.
     *
     * Returns:
     * - `true` if biometric authentication is supported, available, and some biometric data
     *   is enrolled on the device.
     * - `false` otherwise, such as when biometric hardware is unavailable, not configured,
     *   or currently unfit for use.
     */
    actual val canUseBiometrics: Boolean
        get() {
            val biometricManager = BiometricManager.from(AndroidContextProvider.context)
            return when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
                BiometricManager.BIOMETRIC_SUCCESS -> true

                else -> false
            }
        }

    /**
     * Determines and returns the type of biometric authentication supported on the device.
     * The types may include strong biometric authentication (e.g., fingerprint, face ID) or indicate unavailability or unknown status.
     *
     * @return A [app.statusdial.biometeric.data.models.BiometricTypeEnum] enumeration value representing the type of biometric authentication available:
     * - BIOMETRIC: Indicates strong biometric authentication is supported.
     * - UNAVAILABLE: Indicates biometric authentication is not available due to lack of hardware, unavailability, or unenrolled users.
     * - UNKNOWN: Indicates the biometric status is unsupported or indeterminate.
     */
    actual fun getBiometricType(): BiometricTypeEnum =
        when (
            BiometricManager
                .from(AndroidContextProvider.context)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        ) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricTypeEnum.BIOMETRIC
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricTypeEnum.UNAVAILABLE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricTypeEnum.UNAVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricTypeEnum.UNAVAILABLE
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricTypeEnum.UNKNOWN
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED -> BiometricTypeEnum.UNKNOWN
            else -> BiometricTypeEnum.UNKNOWN
        }
}
