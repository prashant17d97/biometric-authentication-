package app.statusdial.biometeric.di

import app.statusdial.biometeric.data.AndroidPayloadStore
import app.statusdial.biometeric.data.prompt.PromptGatewayAndroid
import app.statusdial.biometeric.domain.repo.PayloadStore
import app.statusdial.biometeric.domain.repo.PromptGateway

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
internal actual object Provider {
    internal actual fun promptGateway(): PromptGateway = PromptGatewayAndroid()

    internal actual fun payloadStore(): PayloadStore = AndroidPayloadStore()
}
