package app.statusdial.biometeric.di

import app.statusdial.biometeric.data.IosPayloadStore
import app.statusdial.biometeric.data.prompt.PromptGatewayIos
import app.statusdial.biometeric.domain.repo.PayloadStore
import app.statusdial.biometeric.domain.repo.PromptGateway

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
internal actual object Provider {
    internal actual fun promptGateway(): PromptGateway = PromptGatewayIos()

    internal actual fun payloadStore(): PayloadStore = IosPayloadStore()
}
