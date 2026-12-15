package org.tmar.fuelmetry.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.tmar.fuelmetry.settings.VehicleSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelTypeCard() {

    val context = LocalContext.current

    var fuelType by remember {
        mutableStateOf(
            VehicleSettings.getFuelType(context)
        )
    }

    var expanded by remember {
        mutableStateOf(false)
    }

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
                text = "Fuel type",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = "Select the fuel used by your vehicle.",
                style = MaterialTheme.typography.bodyMedium
            )

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = {
                    expanded = it
                }
            ) {

                OutlinedTextField(
                    value = fuelType ?: "",
                    onValueChange = {},
                    readOnly = true,

                    label = {
                        Text("Fuel type")
                    },

                    placeholder = {
                        Text("Select fuel type")
                    },

                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(
                            expanded = expanded
                        )
                    },

                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = {
                        expanded = false
                    }
                ) {

                    VehicleSettings.fuelTypes.forEach { type ->

                        DropdownMenuItem(
                            text = {
                                Text(type)
                            },

                            onClick = {

                                VehicleSettings.setFuelType(
                                    context,
                                    type
                                )

                                fuelType = type
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}