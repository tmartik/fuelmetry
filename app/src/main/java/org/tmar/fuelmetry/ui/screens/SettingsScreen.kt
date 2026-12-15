package org.tmar.fuelmetry.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.tmar.fuelmetry.settings.ApiKeyStorage
import org.tmar.fuelmetry.ui.components.TankCapacityCard
import org.tmar.fuelmetry.ui.components.FuelTypeCard

@Composable
fun SettingsScreen() {

    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    var apiKey by remember {
        mutableStateOf("")
    }

    var keyVisible by remember {
        mutableStateOf(false)
    }

    var keySaved by remember {
        mutableStateOf(false)
    }

    var busy by remember {
        mutableStateOf(true)
    }

    var status by remember {
        mutableStateOf("")
    }

    var isError by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        try {
            val savedKey = withContext(Dispatchers.IO) {
                ApiKeyStorage.get(context)
            }

            apiKey = savedKey.orEmpty()
            keySaved = savedKey != null

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {
            status = "Failed to load API key"
            isError = true

        } finally {
            busy = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Vehicle",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        FuelTypeCard()

        TankCapacityCard()

        Text(
            text = "Image parsing",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor =
                    MaterialTheme.colorScheme.surfaceContainer
            )
        ) {

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement =
                    Arrangement.spacedBy(16.dp)
            ) {

                Text(
                    text = "OpenAI API key",
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = "Used to automatically extract " +
                            "vehicle data from captured images.",
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        status = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("API key")
                    },
                    placeholder = {
                        Text("sk-...")
                    },
                    enabled = !busy,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password
                    ),
                    visualTransformation =
                        if (keyVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                    trailingIcon = {
                        TextButton(
                            onClick = {
                                keyVisible = !keyVisible
                            }
                        ) {
                            Text(
                                if (keyVisible) "Hide"
                                else "Show"
                            )
                        }
                    }
                )

                Text(
                    text = if (keySaved) {
                        "API key stored securely on this device"
                    } else {
                        "No API key stored"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = apiKey.isNotBlank() && !busy,
                    onClick = {

                        val key = apiKey.trim()

                        busy = true

                        scope.launch {
                            try {

                                withContext(Dispatchers.IO) {
                                    ApiKeyStorage.save(
                                        context,
                                        key
                                    )
                                }

                                apiKey = key
                                keySaved = true
                                keyVisible = false
                                status = "API key saved"
                                isError = false

                            } catch (e: CancellationException) {
                                throw e

                            } catch (e: Exception) {

                                status = "Failed to save API key"
                                isError = true

                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text("Save API key")
                }

                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    onClick = {

                        busy = true

                        scope.launch {
                            try {

                                withContext(Dispatchers.IO) {
                                    ApiKeyStorage.remove(context)
                                }

                                apiKey = ""
                                keySaved = false
                                keyVisible = false
                                status = "API key removed"
                                isError = false

                            } catch (e: CancellationException) {
                                throw e

                            } catch (e: Exception) {

                                status = "Failed to remove API key"
                                isError = true

                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text(
                        text = "Remove API key",
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (status.isNotEmpty()) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }
        }

        Text(
            text = "Your API usage is billed directly " +
                    "to your OpenAI account.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        TextButton(
            onClick = {
                uriHandler.openUri(
                    "https://platform.openai.com/api-keys"
                )
            }
        ) {
            Text("Get an API key")
        }
    }
}