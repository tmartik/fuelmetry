package org.tmar.fuelmetry.ui

import android.Manifest
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.tmar.fuelmetry.camera.rememberPhotoCapture
import org.tmar.fuelmetry.data.database.FuelmetryDatabase
import org.tmar.fuelmetry.data.database.entity.EventEntity
import org.tmar.fuelmetry.location.LocationProvider
import org.tmar.fuelmetry.parser.ParseQueue
import org.tmar.fuelmetry.ui.screens.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelmetryApp() {

    val context = LocalContext.current

    val database = remember(context) {
        FuelmetryDatabase.getInstance(context)
    }

    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable {
        mutableIntStateOf(0)
    }

    var showSettings by rememberSaveable {
        mutableStateOf(false)
    }

    var captureStatus by rememberSaveable {
        mutableStateOf("Ready to capture")
    }

    var gpsEnabled by remember {
        mutableStateOf(
            LocationProvider.hasPermission(context)
        )
    }

    var permissionRequested by rememberSaveable {
        mutableStateOf(false)
    }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    val capturePhoto = rememberPhotoCapture(

        onPhotoSaved = { file ->

            scope.launch {
                try {

                    captureStatus = "Getting location"

                    val location = try {

                        LocationProvider.getLocation(context)

                    } catch (e: CancellationException) {

                        throw e

                    } catch (e: Exception) {

                        Log.w(
                            "Fuelmetry",
                            "Location unavailable",
                            e
                        )

                        null
                    }

                    val event = EventEntity(

                        capturedAt = file.name
                            .substringBefore("_")
                            .toLongOrNull()
                            ?: System.currentTimeMillis(),

                        imageName = file.name,

                        latitude = location?.latitude,

                        longitude = location?.longitude
                    )

                    val eventId = database
                        .eventDao()
                        .insert(event)

                    captureStatus = "Event saved"

                    Log.d(
                        "Fuelmetry",
                        "Saved event: $eventId"
                    )

                    // Schedule background image parsing.
                    try {

                        ParseQueue.enqueue(
                            context,
                            eventId
                        )

                    } catch (e: Exception) {

                        captureStatus = "Parsing queue error"

                        Log.e(
                            "Fuelmetry",
                            "Failed to enqueue event: $eventId",
                            e
                        )
                    }

                } catch (e: CancellationException) {

                    throw e

                } catch (e: Exception) {

                    captureStatus = "Database error"

                    Log.e(
                        "Fuelmetry",
                        "Failed to save event",
                        e
                    )
                }
            }
        },

        onStatus = {
            captureStatus = it
        }
    )

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {

            gpsEnabled =
                LocationProvider.hasPermission(context)

            capturePhoto()
        }

    val onCapture: () -> Unit = {

        gpsEnabled =
            LocationProvider.hasPermission(context)

        if (!gpsEnabled && !permissionRequested) {

            permissionRequested = true

            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )

        } else {

            capturePhoto()
        }
    }

    val tabs = listOf(
        "Home",
        "History",
        "Statistics",
        "Vehicles"
    )

    val symbols = listOf(
        "⌂",
        "≡",
        "▥",
        "◇"
    )

    Scaffold(

        modifier = Modifier.fillMaxSize(),

        topBar = {

            TopAppBar(

                title = {
                    Text(
                        if (showSettings) {
                            "Settings"
                        } else {
                            "Fuelmetry"
                        }
                    )
                },

                navigationIcon = {

                    if (showSettings) {

                        TextButton(
                            onClick = {
                                showSettings = false
                            }
                        ) {
                            Text("‹ Back")
                        }
                    }
                },

                actions = {

                    if (!showSettings) {

                        TextButton(
                            onClick = {
                                showSettings = true
                            }
                        ) {
                            Text("Settings")
                        }
                    }
                }
            )
        },

        bottomBar = {

            if (!showSettings) {

                NavigationBar {

                    tabs.forEachIndexed { index, title ->

                        NavigationBarItem(

                            selected = selectedTab == index,

                            onClick = {
                                selectedTab = index
                            },

                            icon = {
                                Text(
                                    symbols[index],
                                    fontSize = 24.sp
                                )
                            },

                            label = {
                                Text(title)
                            }
                        )
                    }
                }
            }
        }

    ) { padding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            if (showSettings) {

                SettingsScreen()

            } else {

                when (selectedTab) {

                    0 -> HomeScreen(

                        captureStatus = captureStatus,

                        gpsEnabled = gpsEnabled,

                        onCapture = onCapture,

                        onHistory = {
                            selectedTab = 1
                        },

                        onVehicles = {
                            selectedTab = 3
                        }
                    )

                    1 -> HistoryScreen()

                    2 -> StatisticsScreen()

                    3 -> VehiclesScreen()
                }
            }
        }
    }
}