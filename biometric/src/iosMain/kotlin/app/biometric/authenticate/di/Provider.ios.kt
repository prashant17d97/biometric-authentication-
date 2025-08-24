package app.biometric.authenticate.di

import app.biometric.authenticate.data.IosPayloadStore
import app.biometric.authenticate.data.prompt.PromptGatewayIos
import app.biometric.authenticate.domain.repo.PayloadStore
import app.biometric.authenticate.domain.repo.PromptGateway

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
internal actual object Provider {
    internal actual fun promptGateway(): PromptGateway = PromptGatewayIos()

    internal actual fun payloadStore(): PayloadStore = IosPayloadStore()
}
