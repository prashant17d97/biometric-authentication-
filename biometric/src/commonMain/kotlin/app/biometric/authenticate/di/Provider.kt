package app.biometric.authenticate.di

import app.biometric.authenticate.domain.repo.PayloadStore
import app.biometric.authenticate.domain.repo.PromptGateway

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
internal expect object Provider {
    internal fun promptGateway(): PromptGateway

    internal fun payloadStore(): PayloadStore
}
