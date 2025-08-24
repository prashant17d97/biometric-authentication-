package app.biometric.authenticate.utils

import app.biometric.authenticate.data.models.BiometricTypeEnum
import kotlinx.cinterop.ExperimentalForeignApi
import platform.LocalAuthentication.LABiometryTypeFaceID
import platform.LocalAuthentication.LABiometryTypeNone
import platform.LocalAuthentication.LABiometryTypeOpticID
import platform.LocalAuthentication.LABiometryTypeTouchID
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual object BiometricUtils {
    actual val canUseBiometrics: Boolean
        get() = canAuthenticateWithBiometrics()

    actual fun getBiometricType(): BiometricTypeEnum =
        when (biometricChecker.biometryType) {
            LABiometryTypeTouchID -> BiometricTypeEnum.TOUCH_ID
            LABiometryTypeFaceID -> BiometricTypeEnum.FACE_ID
            LABiometryTypeOpticID -> BiometricTypeEnum.OPTIC_ID
            LABiometryTypeNone -> BiometricTypeEnum.UNAVAILABLE
            else -> BiometricTypeEnum.UNKNOWN
        }

    private val biometricChecker = LAContext()

    @OptIn(ExperimentalForeignApi::class)
    private fun canAuthenticateWithBiometrics(): Boolean =
        biometricChecker.canEvaluatePolicy(
            policy = LAPolicyDeviceOwnerAuthenticationWithBiometrics,
            error = null
        )
}
