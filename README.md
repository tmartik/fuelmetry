# Fuelmetry

Fuelmetry is an Android application for tracking vehicle mileage, fuel consumption, refueling events, and fuel expenses through image-based data collection.

## Overview

Fuelmetry simplifies vehicle and fuel tracking by replacing manual data entry with automatic image recognition.

Users capture photos of vehicle instrument clusters, fuel pumps, and fuel receipts. The application extracts relevant information, maintains a vehicle activity history, and generates statistics based on available observations.

## Features

- Camera-based data collection
- Automatic image classification and data extraction
- Odometer and fuel level recognition
- Fuel pump and receipt recognition
- Refueling event detection
- Duplicate observation handling
- Odometer reading validation
- Fuel consumption and cost estimation
- Optional GPS location collection
- Local image and event storage
- Vehicle activity history and statistics

## Design Principles

- Minimize manual data entry.
- Preserve original images and observations.
- Support incomplete and independent observations.
- Validate extracted information before using it in calculations.
- Prefer reliable estimates over misleading precision.
- Keep the user in control of their data.

## Technology

- Kotlin
- Jetpack Compose
- Material Design 3
- Room
- WorkManager
- OpenAI API

## Getting Started

Clone the repository and open the project in Android Studio. Build and install the application on an Android device.

Automatic image recognition requires a user-provided OpenAI API key, which can be configured in the application settings. API usage is billed directly to the user's OpenAI account.

## Privacy

Captured images and vehicle activity data are stored locally on the device.

Images are sent to the AI service for automated analysis. Location collection is optional.

Fuelmetry does not require a dedicated application backend.

## Accuracy

Automatically extracted information may contain errors. Fuel consumption, fuel level, and other calculated statistics are estimates based on available observations.

## License

Fuelmetry is licensed under the MIT License.

See the [LICENSE](LICENSE) file for details.
