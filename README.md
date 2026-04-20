# AuraMax-Zenith

AuraMax-Zenith is a professional-grade Android application designed for high-precision facial analysis and aesthetic diagnostics. Utilizing advanced computer vision and deep learning models, the application provides objective feedback on facial symmetry and geometric proportions.

## Features

- **Advanced Facial Mapping**: Real-time topological analysis using MediaPipe Vision Tasks.
- **Aesthetic Diagnostics**: Geometric analysis of facial proportions to provide objective aesthetic scores.
- **NVIDIA AI Integration**: Leverages cloud-based deep learning models for comprehensive aesthetic diagnostics.
- **Modern UI/UX**: Built entirely with Jetpack Compose for a high-performance, responsive interface.
- **CameraX Integration**: Optimized camera management for high-fidelity image capture.

## Technical Specification

- **Development Language**: Kotlin
- **UI Framework**: Jetpack Compose (Material 3)
- **Computer Vision**: Google MediaPipe Tasks Vision
- **Camera API**: Android CameraX
- **Networking**: OkHttp3 & GSON for secure API communication
- **Minimum SDK**: Android 8.0 (API 26)
- **Target SDK**: Android 15 (API 35)

## Getting Started

### Prerequisites

- Android Studio Koala or newer.
- JDK 17.
- An active NVIDIA API Key for premium diagnostics.

### Build Instructions

1. Clone the repository.
2. Create a `local.properties` file in the root directory.
3. Add your NVIDIA API key:
   ```properties
   NVIDIA_API_KEY="your_api_key_here"
   ```
4. Build the project using Gradle:
   ```bash
   ./gradlew assembleDebug
   ```

---
© 2026 PRIME X Analysis Division. All rights reserved.
