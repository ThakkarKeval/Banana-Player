# Dependencies & Tooling

## SDK & Runtime Environment

- **Dart SDK constraint**: `^3.13.7` (verified on Dart `3.14.2`)
- **Flutter SDK constraint**: `>=3.47.0` (verified on Flutter `3.50.2` stable)
- **Android**:
  - `compileSdk`: `37` (`minorApiLevel = 1`, i.e. `37.1`)
  - `minSdk`: `24`
  - Java / Kotlin JVM Target: `17` (`JavaVersion.VERSION_17`, `JvmTarget.JVM_17`)
- **iOS**:
  - Minimum Deployment Target: `iOS 15.0` (`ios/banana_player.podspec` and `ios/banana_player/Package.swift`)
  - Swift Version: `5.0` (`swift-tools-version: 5.9` in `Package.swift`)

## Android Build & Library Versions

> **Important**: Android dependency versions are kept in sync across **both** `android/gradle/libs.versions.toml` and the `Versions` object in `android/build.gradle.kts` (plus `example/android/settings.gradle.kts` and `example/android/app/build.gradle.kts`), because host apps and `example/android` include `:banana_player` as a Gradle module without importing the plugin's `libs.versions.toml`. Always update all places together.

| Component | Version | Where Configured |
|---|---|---|
| **Gradle Wrapper** | `9.9.4` | `example/android/gradle/wrapper/gradle-wrapper.properties` |
| **Android Gradle Plugin (AGP)** | `9.5.3` | `android/gradle/libs.versions.toml`, `android/build.gradle.kts`, `example/android/settings.gradle.kts` |
| **Kotlin / KGP** | `2.5.0` | `android/gradle/libs.versions.toml`, `android/build.gradle.kts`, `example/android/settings.gradle.kts` |
| **AndroidX Media3** (`exoplayer`, `hls`, `dash`) | `1.11.2` | `android/gradle/libs.versions.toml`, `android/build.gradle.kts` |
| **Kotlinx Coroutines** (`android`, `test`) | `1.11.0` | `android/gradle/libs.versions.toml`, `android/build.gradle.kts` |
| **Mockito** (`mockito-core`) | `5.25.0` | `android/gradle/libs.versions.toml`, `android/build.gradle.kts` |
| **JUnit / Kotlin Test** | `org.jetbrains.kotlin:kotlin-test` (with `useJUnitPlatform()`) | `android/build.gradle.kts` |

## Flutter / Dart Dependencies

### Root Plugin (`pubspec.yaml`)
- `flutter`: SDK
- `meta`: `^1.19.0`
- Dev dependencies:
  - `flutter_test`: SDK
  - `material_ui`: `^1.0.0` (resolves to `1.14.0`; used only in tests, not in `lib/`)
  - `flutter_lints`: `^6.0.0`
  - `pigeon`: `^32.0.0` (regenerates Dart/Kotlin/Swift IPC bindings)

### Example App (`example/pubspec.yaml`)
- `banana_player`: `path: ../`
- `material_ui`: `^1.0.0` (resolves to `1.14.0`)
- `cupertino_icons`: `^2.0.0`
- Dev dependencies: `integration_test` (SDK), `flutter_test` (SDK), `flutter_lints: ^6.0.0`

## CI Workflow (`.github/workflows/ci.yml`)

Runs on push/PR to `main` (`ubuntu-latest`):
- `actions/checkout@v7`
- `subosito/flutter-action@v2` (`channel: 'stable'`, `cache: true`)
- Steps:
  1. `flutter pub get` (root & `example/`)
  2. `dart format --output=none --set-exit-if-changed .`
  3. `flutter analyze`
  4. `flutter test --coverage`
  5. `dart doc --dry-run`
  6. `cd example && flutter analyze && flutter test`
  7. `flutter pub publish --dry-run`
