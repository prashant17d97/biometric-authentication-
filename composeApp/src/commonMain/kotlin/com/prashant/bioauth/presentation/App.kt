package com.prashant.bioauth.presentation

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun App(
    viewModel: AppViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val scrollState = rememberScrollState()
    MaterialTheme {
        AppContent(
            state = state,
            scrollState = scrollState,
            onIntent = viewModel::dispatch
        )
    }
}


@Composable
@Preview
fun AppContent(
    state: State,
    scrollState: ScrollState,
    onIntent: (Intent) -> Unit,
) {
    Scaffold(modifier = Modifier.fillMaxSize()) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(scrollState)
        ) {
            // Loading indicator
            if (state.isLoading) {
                androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            SpacerSmall()

            // Capability section
            androidx.compose.material3.Text(text = "Capability:")
            val capText = state.capability?.let { c ->
                "available=${c.available}, enrolled=${c.enrolled}, type=${c.type}"
            } ?: "Unknown"
            androidx.compose.material3.Text(
                text = capText,
                style = MaterialTheme.typography.bodyMedium
            )
            SpacerSmall()
            androidx.compose.material3.Button(
                onClick = { onIntent(Intent.CheckCapability) },
                enabled = !state.isLoading
            ) { androidx.compose.material3.Text("Check Capability") }

            SpacerLarge()

            // Authentication
            androidx.compose.material3.Button(
                onClick = { onIntent(Intent.Authenticate) },
                enabled = !state.isLoading
            ) { androidx.compose.material3.Text("Authenticate") }

            SpacerLarge()

            // Inputs
            var alias by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("demo_alias") }
            var plain by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("Hello BioAuth") }

            androidx.compose.material3.OutlinedTextField(
                value = alias,
                onValueChange = { alias = it },
                singleLine = true,
                label = { androidx.compose.material3.Text("Alias") }
            )
            SpacerSmall()
            androidx.compose.material3.OutlinedTextField(
                value = plain,
                onValueChange = { plain = it },
                label = { androidx.compose.material3.Text("Plain text to encrypt") }
            )

            SpacerLarge()

            // Encrypt/Decrypt
            androidx.compose.material3.Button(
                onClick = { onIntent(Intent.Encrypt(alias, plain)) },
                enabled = !state.isLoading && alias.isNotBlank() && plain.isNotEmpty()
            ) { androidx.compose.material3.Text("Encrypt") }

            SpacerSmall()

            androidx.compose.material3.Button(
                onClick = {
                    state.encryptedData?.let { data -> onIntent(Intent.Decrypt(alias, data)) }
                },
                enabled = !state.isLoading && state.encryptedData != null && alias.isNotBlank()
            ) { androidx.compose.material3.Text("Decrypt (from above encrypted)") }

            SpacerLarge()

            // Secure Vault operations
            androidx.compose.material3.Button(
                onClick = { onIntent(Intent.SecureEncrypt(alias, plain)) },
                enabled = !state.isLoading && alias.isNotBlank() && plain.isNotEmpty()
            ) { androidx.compose.material3.Text("Secure Encrypt & Store") }

            SpacerSmall()

            androidx.compose.material3.Button(
                onClick = { onIntent(Intent.SecureDecrypt(alias)) },
                enabled = !state.isLoading && alias.isNotBlank()
            ) { androidx.compose.material3.Text("Secure Decrypt (from vault)") }

            SpacerSmall()

            androidx.compose.material3.Button(
                onClick = { onIntent(Intent.Delete(alias)) },
                enabled = !state.isLoading && alias.isNotBlank()
            ) { androidx.compose.material3.Text("Delete (key/data)") }

            SpacerLarge()

            // Feedback sections
            if (state.encryptedData != null) {
                val cipher = state.encryptedData.cipherText.size
                val iv = state.encryptedData.iv.size
                androidx.compose.material3.Text("Encrypted data: cipher=$cipher bytes, iv=$iv bytes")
            }
            if (!state.decryptedText.isNullOrBlank()) {
                androidx.compose.material3.Text("Decrypted: ${state.decryptedText}")
            }
            if (!state.lastMessage.isNullOrBlank()) {
                androidx.compose.material3.Text(
                    text = state.lastMessage,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (!state.error.isNullOrBlank()) {
                androidx.compose.material3.Text(
                    text = state.error,
                    color = MaterialTheme.colorScheme.error
                )
            }

            SpacerLarge()
        }
    }
}

@Composable
private fun SpacerSmall() = Spacer(modifier = Modifier.padding(vertical = 4.dp))


@Composable
private fun SpacerLarge() = Spacer(modifier = Modifier.padding(vertical = 8.dp))

