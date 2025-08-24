# Biometric (Kotlin Multiplatform)

Note: This module README is a brief reference. For full installation, usage, and contribution guidelines, see the repository root README.md.

A production‑ready Kotlin Multiplatform (KMP) library offering a unified biometric authentication and crypto workflow on Android and iOS. It abstracts platform differences into a clean, coroutine‑friendly API and ships with a secure vault for storing encrypted payloads.

- Cross‑platform biometric authentication
- Biometric‑protected encryption and decryption
- Built‑in secure vault for storing encrypted payloads
- Configurable biometric prompts and device‑credential fallback
- Capability detection (availability, enrollment, type)
- Thread‑safe singleton API


## Table of Contents
- Overview
- Requirements
- Installation (monorepo)
- Quickstart
- Architecture and Call Flows
- API Reference
- Platform Notes
  - Android
  - iOS
- Error Model
- Security Considerations
- Advanced Usage
- Testing and Mocks
- Troubleshooting
- FAQ
- Contributing
- Versioning and Release
- License


## Overview
This library hides the complexities of LocalAuthentication (iOS) and AndroidX Biometric (Android) and exposes a common surface for:
- Authenticating the user with biometrics (and optionally device credential)
- Encrypting/decrypting data with a key protected by biometric factors
- Persisting encrypted payloads in a small secure vault abstraction

Entry point: `app.biometric.authenticate.BiometricManager`.


## Requirements
- Kotlin Multiplatform: Kotlin 1.9+ (per project setup)
- Android: minSdk 24 (per `gradle/libs.versions.toml`), AndroidX Biometric
- iOS: iOS 13+ recommended (simulators and devices supported via `iosX64`, `iosArm64`, `iosSimulatorArm64` targets)


## Installation (monorepo)
Add the biometric module as a dependency of your shared KMP module:

```kotlin
kotlin {
    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(project(":biometric"))
            }
        }
    }
}
```

Android requires a one‑time app context registration (see Platform Notes > Android).


## Quickstart

Configure and use `BiometricManager`:

```kotlin
val biometric = BiometricManager.getInstance()

// Optional prompt customization
biometric.updatePromptConfig {
    copy(
        title = "Secure Access",
        subtitle = "Please verify your identity",
        negativeButtonText = "Cancel",
        allowDeviceCredential = true
    )
}
```

Authenticate only:
```kotlin
val result = biometric.auth()
when (result) {
    is BiometricResult.Success -> { /* continue */ }
    is BiometricResult.Failed -> { /* show result.reason */ }
    BiometricResult.Canceled -> { /* user canceled */ }
}
```

Encrypt and store using Secure Vault (recommended):
```kotlin
val payload = "sensitive-token".encodeToByteArray()
val writeRes = biometric.encryptWithSecureVault("token_alias", payload)
```

Decrypt from Secure Vault:
```kotlin
val dec = biometric.decryptFromVault("token_alias")
dec.onSuccess { data ->
    val token = data.decodeToString()
}
```

Delete stored key/data:
```kotlin
val del = biometric.delete("token_alias")
```

Check capability:
```kotlin
val cap = biometric.capability()
if (!cap.available) {
    // Guide user to enroll biometrics
}
```


## Architecture and Call Flows

The library follows a layered, testable design.

- Gateway (platform): `PromptGateway`
  - Android: `PromptGatewayAndroid` (BiometricPrompt + internal Activity)
  - iOS: `PromptGatewayIos` (LocalAuthentication + Security)
- Domain repositories:
  - `BiometricAuthRepository` – authentication + capability
  - `BiometricCryptoRepository` – encrypt/decrypt + store/delete
- Use cases: thin, suspend operator functions
  - `Authenticate`, `GetCapability`, `Encrypt`, `EncryptWithSecureVault`, `Decrypt`, `DecryptFromVault`, `Delete`
- Secure vault: `SecureVaultRepository` built on `PayloadStore`
  - Android: `AndroidPayloadStore` (internal)
  - iOS: `IosPayloadStore` (internal)
- DI provider: `Provider` expect/actual binds gateway and payload store per platform

Text call flow (Encrypt with vault):
1) BiometricManager.encryptWithSecureVault(alias, data)
2) PromptGateway.encrypt prompts user -> produces EncryptedData(cipherText, iv)
3) SecureVaultRepository.write(alias, EncryptedData)
4) Result propagated as `BiometricResult<Unit>`

Text call flow (Decrypt from vault):
1) BiometricManager.decryptFromVault(alias)
2) SecureVaultRepository.read(alias) -> EncryptedData
3) PromptGateway.decrypt(alias, EncryptedData) -> ByteArray
4) Result propagated as `BiometricResult<ByteArray>`


## API Reference

BiometricManager (singleton, thread‑safe)
- getInstance(): BiometricManager
- createInstance(): BiometricManager
- resetInstance(): Unit

Configuration
- applyPromptConfig(config: PromptConfig): BiometricManager
- updatePromptConfig(block: PromptConfig.() -> PromptConfig): BiometricManager
- getPromptConfig(): PromptConfig
- resetPromptConfig(): BiometricManager

Use cases (all are `suspend`)
- auth(): BiometricResult<Unit>
- capability(): Capability
- encrypt(alias: String, data: ByteArray): BiometricResult<EncryptedData>
- encryptWithSecureVault(alias: String, data: ByteArray): BiometricResult<Unit>
- decrypt(alias: String, payload: EncryptedData): BiometricResult<ByteArray>
- decryptFromVault(alias: String): BiometricResult<ByteArray>
- delete(alias: String): BiometricResult<Unit>

Models
- PromptConfig(title: String = "Authenticate", subtitle: String? = null, negativeButtonText: String = "Cancel", allowDeviceCredential: Boolean = true)
- Capability(available: Boolean, enrolled: Boolean, type: BiometricType)
- BiometricType: NONE, WEAK, STRONG
- EncryptedData(cipherText: ByteArray, iv: ByteArray)
- BiometricResult<T>
  - Success(data: T)
  - Failed(code: Int = -1, reason: String? = null)
  - Canceled
  - Helpers: `getOrNull()`, `onSuccess {}`, `onFailure { code, reason -> }`, `fold(onSuccess, onFailure)`


## Platform Notes

### Android
- Internals use AndroidX Biometric with a translucent, internal `BiometricHostActivity` to host prompts and crypto sessions.
- The module contributes `android.permission.USE_BIOMETRIC` and the internal Activity in its AndroidManifest.
- Initialization required: registerBiometricContext the application context once, e.g. in `Application.onCreate()`:

```kotlin
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        registerBiometricContext()
    }
}
```

- Device credential fallback (PIN/Pattern/Password) is enabled when `PromptConfig.allowDeviceCredential = true`.
- Capability uses `BiometricManager.canAuthenticate(...)` choosing `BIOMETRIC_STRONG | DEVICE_CREDENTIAL` when allowed, else `BIOMETRIC_WEAK`.

### iOS
- Uses `LAContext` with `LAPolicyDeviceOwnerAuthentication` when device credential fallback is allowed; otherwise `LAPolicyDeviceOwnerAuthenticationWithBiometrics`.
- When `allowDeviceCredential` is false, the passcode fallback button is hidden by setting an empty `localizedFallbackTitle`.
- `localizedCancelTitle` is set from `PromptConfig.negativeButtonText` when provided.
- Crypto and storage are backed by Security/CommonCrypto and Keychain helpers within the module.


## Error Model
All operations return `BiometricResult<T>`:
- Success(data): operation succeeded
- Failed(code, reason): operation failed with platform error code/message (if available)
- Canceled: user or system canceled the prompt/session

Typical Android codes (examples, subject to AndroidX Biometric/Prompt):
- BIOMETRIC_ERROR_NONE_ENROLLED → capability.enrolled=false; operations may fail
- BIOMETRIC_ERROR_HW_UNAVAILABLE / BIOMETRIC_ERROR_NO_HARDWARE → capability.available=false
- BIOMETRIC_ERROR_LOCKOUT / LOCKOUT_PERMANENT → Failed(code, reason)
- User canceled → Canceled

Typical iOS codes (examples, via LAError):
- LAErrorUserCancel, LAErrorSystemCancel, LAErrorAppCancel → Canceled
- Other LAError.* → Failed(code, localizedDescription)

Consumer guidance:
```kotlin
val r = biometric.decryptFromVault("alias")
r.fold(
    onSuccess = { data -> /* use data */ },
    onFailure = { code, reason -> /* show message / route user */ }
)
```


## Security Considerations
- Keys and payloads are device‑bound by platform facilities. After app reinstall or enrollment changes, previous material may no longer decrypt; re‑provision when needed.
- `EncryptedData` contains `cipherText` and `iv`. Treat both as sensitive. Do not log.
- Avoid storing decrypted data; operate on it in memory and clear references as soon as possible.
- Do not run prompts while app is backgrounded. The module launches its own Activity on Android, but the user must be in foreground.
- Consider alias strategy: per user/account/session to support key rotation and revocation.


## Advanced Usage
- Prompt customization patterns:
```kotlin
biometric.updatePromptConfig {
    copy(
        title = "Approve payment",
        subtitle = "Pay $24.99 to ABC Ltd",
        negativeButtonText = "Deny",
        allowDeviceCredential = false
    )
}
```
- Multiple aliases for different payloads (e.g., access token vs. refresh token)
- Handling coroutine cancellation: library awaits Activity callbacks; cancel your coroutine if you want to ignore the result, but the prompt will still complete.
- Capability‑gated UX: hide biometric‑only actions when `capability().available` is false or `enrolled` is false.


## Testing and Mocks
- The public surface is asynchronous (suspend). Use `kotlinx-coroutines-test` to run unit tests around your logic that consumes the API.
- For integration tests in this repo, prefer `BiometricManager.createInstance()` for isolation and `resetInstance()` to clear state between tests.
- Stub your feature code by injecting a facade around `BiometricManager` so you can simulate `BiometricResult.Success/Failed/Canceled` without invoking platform prompts.

Example (consumer side fake):
```kotlin
class FakeBiometricFacade : BiometricLike {
    override suspend fun auth() = BiometricResult.Success(Unit)
    override suspend fun encryptWithSecureVault(alias: String, data: ByteArray) = BiometricResult.Success(Unit)
    // etc.
}
```


## Troubleshooting
- Android: crash/IllegalState → ensure `AndroidContextProvider.registerBiometricContext(this)` was called in `Application.onCreate()`.
- Prompt not showing → verify app is foreground; Do not trigger from background service.
- Decrypt fails after reinstall → expected by design; re‑encrypt and store again.
- No data for alias → `decryptFromVault` returns Failed with a message like "No encrypted data found for alias: <alias>".
- iOS fallback button still visible → ensure `allowDeviceCredential=false` and use non‑blank `negativeButtonText` only for cancel title.


## FAQ
- Do I need extra Android manifest entries?
  - No. The module ships `USE_BIOMETRIC` permission and an internal host Activity.
- Do I need iOS entitlements?
  - Standard Keychain access is sufficient; LocalAuthentication requires no special entitlements in typical setups.
- Can I store my own `EncryptedData`?
  - Yes. Use `encrypt(alias, data)` and persist the result yourself; later call `decrypt(alias, encryptedData)`.
- How to handle passcode fallback?
  - Set `allowDeviceCredential=true` (Android uses Device Credential, iOS uses device owner authentication policy).


## Contributing
- Code style: ktlint. Run `./run-ktlint.sh` before committing.
- Branching: `feature/your-feature-name`; open PR to `main` with a clear description and, if possible, screenshots/logs.
- Tests: add/adjust tests for new functionality and ensure existing ones pass across Android/iOS.
- Platform parity: keep Android and iOS behavior aligned where feasible.


## Versioning and Release
- Follows SemVer (MAJOR.MINOR.PATCH) after 1.0.0.
- Module path: `:biometric`. Framework base name for iOS targets: `biometericKit`.
- For external publication, adapt to your artifact repository and Gradle coordinates.


## License
This module is maintained as part of the StatusDial project. See the repository root for license information.
