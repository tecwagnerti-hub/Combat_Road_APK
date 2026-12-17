# Combat Road — Native Android Arcade Combat Racing

**Combat Road** is an adrenaline-fueled 3D arcade combat racing game built natively for Android using **Kotlin**, **Jetpack Compose**, and **OpenGL ES 3.0**. Inspired by arcade legends like *Blur* and *Split/Second*, it combines high-speed racing, aggressive drifting, and tactical vehicle combat with 12 cars on track.

---

## Features

### 🏎️ Game Modes
- **Carreira Mundial (Career Mode):** 12-stage global championship with specific track missions, medal tiers (Bronze, Prata, Ouro), and progressive car unlocks.
- **Copa Horizon (Tournament):** 4-race cup format with cumulative points, podium awards, and trophy records.
- **Corrida Rápida (Quick Race):** Instant action with customizable laps, weather, AI difficulty, and car selection.
- **Racha de Rua (Street Drag & Sprint):** High-stakes Brazilian street races featuring traffic, police pursuit, and street legends.
- **Tela Dividida (Split-Screen Multiplayer):** Local 2- to 4-player split-screen with tabletop flip-screen mode and gamepad support.

### 🚗 Vehicle Catalog
- Over 50 handcrafted vehicles across multiple classes:
  - **Brazuka Classics:** Fiat Uno com Escada, Fusca 1600, Gol Quadrado GTi, Opala SS 4100, Chevette Turbo, Caravan 6cc, Brasília Dourada, and more.
  - **Tuner & JDM:** Silvia S15, Skyline R34, RX-7 Spirit R, Supra MK4, NSX Type R.
  - **Muscle & Supercars:** Mustang GT, Camaro SS, Viper GTS, Corvette C8, Porsche 911 GT3, Ferrari F40.
  - **Hyper & Off-Road:** Chiron Pur Sport, Senna GTR, Defender 110, F-150 Raptor.
- Multi-color factory and racing liveries for every vehicle.
- Dynamic damage modeling, ghost health indicators, and wreck recovery.

### ⚡ Tactical Combat & Power-Ups
- **Shunt:** Homing energy projectile that seeks the racer ahead.
- **Nitro / Boost:** Explosive surge of speed with camera motion blur.
- **Shield:** Temporary barrier absorbing projectile impacts and collisions.
- **Mines:** Explosive hazards dropped behind to deter pursuers.
- **Bolt:** Triple straight-line kinetic rounds to disable rivals.
- **Shockwave:** Radial blast wave knocking back surrounding opponents.
- Bi-directional firing (forward and rearward) and strategic 3-slot inventory cycling.

### 🏁 Tracks & Dynamic Weather
- 12 unique tracks featuring loops, viaducts, tunnels, jumps, and split paths.
- Diverse dynamic weather environments: Clear Day, Sunset Horizon, Night Run, Heavy Rain, Dense Fog, and Thunderstorm.
- Interactive hazards: Brazilian street traffic, police cruisers, and road obstacles.

### 🎮 Controls & Technical Highlights
- **Jetpack Compose UI:** Fluid Material 3 menus, customizable garage showcase with 3D touch orbital inspection, and telemetry HUD overlays.
- **Native OpenGL ES 3.0 Engine:** Custom shaders for vehicle lighting, specular highlights, headlights, brake glow, slipstream draft lines, and tire smoke particles.
- **Full Input Support:** Virtual on-screen touch controls with customizable layouts, plus Bluetooth/USB gamepads and keyboards.
- **Procedural Audio Synthesizer:** Real-time multi-oscillator engine audio, tire squeals, nitro whoosh, and combat SFX.

---

## Architecture & Tech Stack

- **Target SDK:** Android 36 (minSdk 24)
- **UI Framework:** Jetpack Compose with Material Design 3
- **Graphics:** OpenGL ES 3.0 via `GLSurfaceView` with hardware acceleration
- **Language:** Kotlin 2.x
- **Build System:** Gradle Kotlin DSL (`build.gradle.kts`)

---

## Building and Running

To build and run on an Android device or emulator:

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

The compiled APK will be located at:
`app/build/outputs/apk/debug/app-debug.apk`
