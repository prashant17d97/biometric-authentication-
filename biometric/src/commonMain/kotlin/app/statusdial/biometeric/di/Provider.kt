package app.statusdial.biometeric.di

import app.statusdial.biometeric.domain.repo.PayloadStore
import app.statusdial.biometeric.domain.repo.PromptGateway

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
internal expect object Provider {
    internal fun promptGateway(): PromptGateway

    internal fun payloadStore(): PayloadStore
}
