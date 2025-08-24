# Architecture Diagram (Mermaid)

This diagram illustrates how the demo clients (Compose Multiplatform app and SwiftUI iOS app) interact with the Biometric KMP Library layers on Android and iOS, and how those map to OS services.

```mermaid
flowchart TD
    %% Demo Clients
    subgraph "Demo Clients"
        subgraph "ComposeApp (Multiplatform MVI)"
            direction TB
            Intent["Intent"]:::ui
            State["State"]:::ui
            AppViewModel["AppViewModel"]:::ui
            AppUI["App.kt"]:::ui
            Intent -->|dispatches| AppViewModel
            AppViewModel -->|"updates"| State
            AppUI -->|"renders"| State
            AppViewModel -->|calls| BiometricManager
        end
        subgraph "ComposeApp Android Driver"
            direction TB
            BioAuthApp["BioAuthApplication"]:::android
            MainActivity["MainActivity"]:::android
            BioAuthApp --> MainActivity
            MainActivity -->|launches| AppUI
        end
        subgraph "ComposeApp iOS Driver"
            direction TB
            MainVC["MainViewController"]:::ios
            MainVC -->|hosts| AppUI
        end
        subgraph "iosApp (SwiftUI Client)"
            direction TB
            IOSApp["iOSApp.swift"]:::ui
            ContentView["ContentView.swift"]:::ui
            IOSApp --> ContentView
            ContentView -->|calls| BiometricManager
        end
    end

    %% Biometric Library Layers
    subgraph "Biometric KMP Library"
        direction TB
        BiometricManager["BiometricManager"]:::common

        subgraph "Use-Case Layer"
            direction TB
            Authenticate["Authenticate"]:::common
            Encrypt["Encrypt"]:::common
            Decrypt["Decrypt"]:::common
            EncryptVault["EncryptWithSecureVault"]:::common
            DecryptVault["DecryptFromVault"]:::common
            Delete["Delete"]:::common
            GetCapability["GetCapability"]:::common
        end

        SecureVaultRepo["SecureVaultRepository"]:::common

        subgraph "Domain Repositories"
            direction TB
            AuthRepo["BiometricAuthRepository"]:::common
            CryptoRepo["BiometricCryptoRepository"]:::common
            PromptInterface["PromptGateway"]:::common
            PayloadInterface["PayloadStore"]:::common
        end

        subgraph "Android Implementation" 
            direction TB
            PromptAndroid["PromptGatewayAndroid"]:::android
            PayloadAndroid["AndroidPayloadStore"]:::android
            ControllerImpl["BiometricControllerImpl"]:::android
        end

        subgraph "iOS Implementation"
            direction TB
            PromptiOS["PromptGatewayIos"]:::ios
            PayloadiOS["IosPayloadStore"]:::ios
        end

        %% Connections in library
        BiometricManager -->|"invokes"| Authenticate
        BiometricManager --> Encrypt
        BiometricManager --> Decrypt
        BiometricManager --> EncryptVault
        BiometricManager --> DecryptVault
        BiometricManager --> Delete
        BiometricManager --> GetCapability

        Authenticate --> AuthRepo
        Encrypt --> CryptoRepo
        Decrypt --> CryptoRepo
        EncryptVault --> SecureVaultRepo
        DecryptVault --> SecureVaultRepo
        Delete --> AuthRepo
        GetCapability --> PromptInterface

        SecureVaultRepo --> CryptoRepo
        SecureVaultRepo --> PayloadInterface

        AuthRepo --> ControllerImpl
        PromptInterface --> PromptAndroid
        PayloadInterface --> PayloadAndroid

        AuthRepo --> BiometricControllerImpl
        ControllerImpl -->|uses| AndroidBiometric
        PromptAndroid -->|shows prompt via| AndroidBiometric
        PayloadAndroid -->|stores blob to| AndroidKeystore

        PromptInterface --> PromptiOS
        PayloadInterface --> PayloadiOS
        PromptiOS -->|shows prompt via| IosLocalAuth
        PayloadiOS -->|stores blob to| IosKeychain
    end

    %% External OS Services
    subgraph "OS Services"
        direction TB
        AndroidBiometric["AndroidX Biometric"]:::external
        AndroidKeystore["Android Keystore"]:::external
        IosLocalAuth["iOS LocalAuthentication"]:::external
        IosKeychain["iOS Keychain/Secure Enclave"]:::external
    end

    %% Legend
    subgraph "Legend"
        direction LR
        C["Common"]:::common
        A["Android"]:::android
        I["iOS"]:::ios
        U["UI"]:::ui
        E["External"]:::external
    end

    %% Click Events
    click BiometricManager "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/BiometricManager.kt"
    click Authenticate "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/domain/usecase/Authenticate.kt"
    click Encrypt "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/domain/usecase/Encrypt.kt"
    click Decrypt "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/domain/usecase/Decrypt.kt"
    click EncryptVault "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/domain/usecase/EncryptWithSecureVault.kt"
    click DecryptVault "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/domain/usecase/DecryptFromVault.kt"
    click Delete "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/domain/usecase/Delete.kt"
    click GetCapability "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/domain/usecase/GetCapability.kt"
    click AuthRepo "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/domain/repo/BiometricAuthRepository.kt"
    click CryptoRepo "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/domain/repo/BiometricCryptoRepository.kt"
    click PromptInterface "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/domain/repo/PromptGateway.kt"
    click PayloadInterface "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/domain/repo/PayloadStore.kt"
    click SecureVaultRepo "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/commonMain/kotlin/app/biometric/authenticate/data/SecureVaultRepository.kt"
    click PromptAndroid "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/androidMain/kotlin/app/biometric/authenticate/data/prompt/PromptGatewayAndroid.kt"
    click PayloadAndroid "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/androidMain/kotlin/app/biometric/authenticate/data/AndroidPayloadStore.kt"
    click ControllerImpl "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/androidMain/kotlin/app/biometric/authenticate/data/repo/BiometricControllerImpl.kt"
    click PromptiOS "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/iosMain/kotlin/app/biometric/authenticate/data/prompt/PromptGatewayIos.kt"
    click PayloadiOS "https://github.com/prashant17d97/biometric-authentication-/blob/master/biometric/src/iosMain/kotlin/app/biometric/authenticate/data/IosPayloadStore.kt"
    click AppUI "https://github.com/prashant17d97/biometric-authentication-/blob/master/composeApp/src/commonMain/kotlin/com/prashant/bioauth/presentation/App.kt"
    click AppViewModel "https://github.com/prashant17d97/biometric-authentication-/blob/master/composeApp/src/commonMain/kotlin/com/prashant/bioauth/presentation/AppViewModel.kt"
    click Intent "https://github.com/prashant17d97/biometric-authentication-/blob/master/composeApp/src/commonMain/kotlin/com/prashant/bioauth/presentation/Intent.kt"
    click State "https://github.com/prashant17d97/biometric-authentication-/blob/master/composeApp/src/commonMain/kotlin/com/prashant/bioauth/presentation/State.kt"
    click BioAuthApp "https://github.com/prashant17d97/biometric-authentication-/blob/master/composeApp/src/androidMain/kotlin/com/prashant/bioauth/BioAuthApplication.kt"
    click MainActivity "https://github.com/prashant17d97/biometric-authentication-/blob/master/composeApp/src/androidMain/kotlin/com/prashant/bioauth/MainActivity.kt"
    click MainVC "https://github.com/prashant17d97/biometric-authentication-/blob/master/composeApp/src/iosMain/kotlin/com/prashant/bioauth/MainViewController.kt"
    click IOSApp "https://github.com/prashant17d97/biometric-authentication-/blob/master/iosApp/iosApp/iOSApp.swift"
    click ContentView "https://github.com/prashant17d97/biometric-authentication-/blob/master/iosApp/iosApp/ContentView.swift"

    %% Styles
    classDef common fill:#ADD8E6,stroke:#333,stroke-width:1px
    classDef android fill:#90EE90,stroke:#333,stroke-width:1px
    classDef ios fill:#FFA500,stroke:#333,stroke-width:1px
    classDef ui fill:#D8BFD8,stroke:#333,stroke-width:1px
    classDef external fill:#D3D3D3,stroke:#333,stroke-width:1px
```
