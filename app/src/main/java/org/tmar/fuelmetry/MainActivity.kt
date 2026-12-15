package org.tmar.fuelmetry

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.tmar.fuelmetry.ui.FuelmetryApp
import org.tmar.fuelmetry.ui.theme.FuelmetryTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FuelmetryTheme {
                FuelmetryApp()
            }
        }
    }
}