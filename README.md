# Biometric (Kotlin Multiplatform)

A Kotlin Multiplatform (Android + iOS) library that provides a unified, coroutine-friendly API for biometric authentication and biometric-protected cryptography. It also includes a small secure vault abstraction to persist encrypted payloads. This repository contains:
- biometric: the reusable KMP library module
- composeApp: a demo app showcasing all features with a simple MVI ViewModel and a vertical Compose UI


Highlights
- One API, two platforms: Android and iOS
- Authenticate with biometrics (optional device credential fallback)
- Encrypt/Decrypt with keys protected by biometrics
- Secure vault: encrypt-and-store + read-and-decrypt flows
- Clean Architecture, SOLID, and MVI in the sample app


Supported platforms
- Android: minSdk 24, AndroidX Biometric
- iOS: iOS 13+ (iosX64, iosArm64, iosSimulatorArm64)


Installation
Monorepo usage (this repo)
Add the biometric module as a dependency in your shared module or app:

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

Maven Central (planned)
When published, you will be able to depend on it via:
```kotlin
// implementation("group:artifact:version")  // Coming soon
```


Android initialization
Register the application context once (typically in your Application.onCreate):

```kotlin
// In your Application class
// import app.biometric.authenticate.utils.ContextProvider.registerBiometricContext

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        registerBiometricContext()
    }
}
```

Then declare your Application class in AndroidManifest.xml:
```xml
<application
    android:name=".MyApp">
</application>
```

Note: The demo app includes a ready-made BioAuthApplication that does this.


iOS initialization
No special initialization is required on iOS.


Quick start
Obtain the manager and optionally customize the prompt:

```kotlin
// import app.biometric.authenticate.BiometricManager
// import app.biometric.authenticate.domain.models.BiometricResult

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

Check capability
```kotlin
val capability = biometric.capability()
// capability.available, capability.enrolled, capability.type
```

Authenticate
```kotlin
when (val result = biometric.auth()) {
    is BiometricResult.Success -> { /* proceed */ }
    is BiometricResult.Failed -> { /* show result.reason */ }
    BiometricResult.Canceled -> { /* user canceled */ }
}
```

Encrypt/Decrypt (manual storage)
```kotlin
val toEncrypt = "secret".encodeToByteArray()
val enc = biometric.encrypt("demo_alias", toEncrypt)
if (enc is BiometricResult.Success) {
    val encrypted = enc.data
    // store encrypted.cipherText + encrypted.iv somewhere safe
    val dec = biometric.decrypt("demo_alias", encrypted)
}
```

Secure Vault (recommended)
```kotlin
// Encrypt and store
val writeRes = biometric.encryptWithSecureVault("token_alias", "sensitive-token".encodeToByteArray())
```

```kotlin
// Read and decrypt later
val readRes = biometric.decryptFromVault("token_alias")
readRes.onSuccess { data ->
    val token = data.decodeToString()
}
```

Delete key/data
```kotlin
biometric.delete("token_alias")
```


Error model
All operations return BiometricResult:
- Success(data)
- Failed(code, reason)
- Canceled

Helper extensions exist: onSuccess, onFailure, fold, and getOrNull.


Demo app (composeApp)
The sample demonstrates MVI with a ViewModel exposing intents:
- CheckCapability, Authenticate, Encrypt, Decrypt, SecureEncrypt, SecureDecrypt, Delete
The vertical Compose UI allows you to run each operation and see the output.

Run on Android
- Open the project in Android Studio
- Select the Android run configuration and press Run

Run on iOS
- Open iosApp in Xcode or run the iOS run configuration from Android Studio (KMP/Compose Multiplatform)


Architecture overview (library)
- BiometricManager: facade exposing use cases
- Use cases: Authenticate, GetCapability, Encrypt, Decrypt, EncryptWithSecureVault, DecryptFromVault, Delete
- Repositories (interfaces): BiometricAuthRepository, BiometricCryptoRepository, PromptGateway, PayloadStore
- Platform implementations: PromptGatewayAndroid/iOS, AndroidPayloadStore/IosPayloadStore
- SecureVaultRepository: high-level persistence of EncryptedData

The demo app follows Clean Architecture boundaries and MVI.

Architecture Diagram
- View the end-to-end architecture diagram (Mermaid): [docs/architecture.md](docs/architecture.md)

Contributing
- Issues and feature requests are welcome via GitHub Issues
- Fork and submit PRs with a clear description and minimal scope
- Code style: see .editorconfig
- Linting: run ./run-ktlint.sh before pushing
- Tests: include tests where meaningful (KMP unit tests preferred)
- Commit messages: concise and conventional where possible


Versioning and release
- Semantic Versioning (SemVer) will be used starting with 1.0.0 when published
- Changelog will be maintained in CHANGELOG.md once releases begin


Security considerations
- Never log secrets or decrypted data
- Always use unique aliases per logical secret
- Avoid storing raw EncryptedData outside secure storage unless necessary
- Prefer the secure vault helpers for persist/restore flows


License
- License file to be added upon public release
