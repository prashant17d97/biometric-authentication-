package app.biometric.authenticate.data.models

/**
 * Enum class representing different types of biometric authentication methods.
 *
 * This class is used to categorize various biometric authentication options
 * available within the implementation. It includes supported, unsupported,
 * and unknown biometric types.
 */
enum class BiometricTypeEnum {
    /**
     * Represents a state where biometric authentication is unavailable.
     *
     * This type indicates that the device does not support or has not enabled any
     * biometric authentication method, or that the biometric capability is currently
     * not accessible.
     */
    UNAVAILABLE,

    /**
     * Represents the Face ID biometric authentication type.
     *
     * This type is used to identify devices that support biometric facial recognition
     * for authentication, commonly powered by hardware and software capabilities designed
     * for facial recognition.
     */
    FACE_ID,

    /**
     * Represents the "Touch ID" biometric authentication type.
     *
     * This type corresponds to fingerprint scanning technology, commonly used
     * in devices for secure authentication and unlocking mechanisms.
     *
     * It is typically utilized to identify devices equipped with fingerprint
     * sensors supporting biometric authentication.
     */
    TOUCH_ID,

    /**
     * Represents the type of biometric authentication based on optical recognition.
     *
     * This value indicates that the device supports biometric authentication using optics-based technology,
     * such as retina or iris scanning systems. The availability of `OPTIC_ID` depends on the hardware capabilities
     * of the device and the operating system's implemented APIs.
     */
    OPTIC_ID,

    /**
     * Represents a generic biometric authentication method.
     *
     * This type is used when the specific biometric modality is not distinct, or
     * when a general reference to biometric authentication is required.
     */
    BIOMETRIC,

    /**
     * Represents a biometric type that is not recognized or cannot be determined.
     *
     * This constant is used as a fallback for cases where a biometric type is
     * either unidentifiable or not explicitly mapped in the system. It can be
     * returned by methods such as [BiometricTypeEnum.Companion.fromString] when the
     * input does not match any known biometric type.
     */
    UNKNOWN;

    /**
     * Companion object for the BiometricType enum.
     *
     * Provides utility functions for converting string representations of biometric types
     * into their corresponding [BiometricTypeEnum] enum values.
     */
    companion object Companion {
        /**
         * Converts a string representation of a biometric type to a corresponding [BiometricTypeEnum] enum value.
         *
         * The conversion is case-insensitive and matches specific predefined string values to their respective
         * [BiometricTypeEnum].
         *
         * @param type The string representation of the biometric type.
         * @return The corresponding [BiometricTypeEnum] enum value. If the input string does not match any predefined type,
         *         the method will return [BiometricType.UNKNOWN].
         */
        fun fromString(type: String): BiometricTypeEnum =
            when (type.uppercase()) {
                "BIOMETRIC" -> BIOMETRIC
                "FACE ID" -> FACE_ID
                "TOUCH ID" -> TOUCH_ID
                "OPTIC ID" -> OPTIC_ID
                "NO BIOMETRIC TYPE" -> UNAVAILABLE
                else -> UNKNOWN
            }
    }
}
