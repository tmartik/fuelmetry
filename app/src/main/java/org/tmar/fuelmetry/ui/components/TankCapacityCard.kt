package org.tmar.fuelmetry.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.tmar.fuelmetry.settings.VehicleSettings

@Composable
fun TankCapacityCard() {

    val context = LocalContext.current

    var capacity by remember {
        mutableStateOf(
            VehicleSettings.getTankCapacity(context)
                ?.toString()
                ?: ""
        )
    }

    var status by remember {
        mutableStateOf("")
    }

    val numericCapacity = capacity
        .trim()
        .replace(',', '.')
        .toDoubleOrNull()

    val valid = numericCapacity != null &&
            numericCapacity.isFinite() &&
            numericCapacity > 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.surfaceContainer
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Text(
                text = "Fuel tank capacity",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = "Used to estimate remaining fuel " +
                        "and fuel consumption.",
                style = MaterialTheme.typography.bodyMedium
            )

            OutlinedTextField(
                value = capacity,

                onValueChange = {
                    capacity = it
                    status = ""
                },

                modifier = Modifier.fillMaxWidth(),

                label = {
                    Text("Tank capacity")
                },

                placeholder = {
                    Text("60")
                },

                suffix = {
                    Text("L")
                },

                singleLine = true,

                isError = capacity.isNotBlank() && !valid,

                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                )
            )

            Button(
                modifier = Modifier.fillMaxWidth(),

                enabled = valid,

                onClick = {
                    numericCapacity?.let {

                        VehicleSettings.setTankCapacity(
                            context,
                            it
                        )

                        status = "Tank capacity saved"
                    }
                }
            ) {
                Text("Save")
            }

            TextButton(
                onClick = {

                    VehicleSettings.removeTankCapacity(context)

                    capacity = ""
                    status = "Tank capacity removed"
                }
            ) {
                Text("Remove tank capacity")
            }

            if (status.isNotEmpty()) {

                Text(
                    text = status,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}