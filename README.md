# SANWay

**Every desire has a way.**

SANWay is the final project for the Mobile Programming course at Amirkabir University of Technology (Fall 1405). It is an Android super-app that combines ride-hailing and food delivery, supporting four user roles: customer, driver, restaurant, and courier.

Our vision is **Seamless Access to Needs** — a single, intuitive way to get where you need to go and order what you want.

## Current Status

The `main` branch contains the shared project foundation, including the Android project, Gradle Wrapper, architecture, Koin dependency injection, navigation, design system, English and Persian resources, custom adaptive launcher icon, and shared dependencies.

The initial screen displays the SANWay branding. Phase 1 features and the operational backend will be implemented on separate feature branches.

## Getting Started

1. Open the root `SANWay` directory in Android Studio (the directory containing `settings.gradle.kts`).
2. Configure the Gradle JDK to use JDK 17 or a compatible version. Install Android SDK Platform 35 and the required Build Tools.
3. Sync the project with Gradle.
4. Build and run the application on an Android emulator or physical device.

From the project root:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

On Windows, use `.\gradlew.bat` instead of `./gradlew` in PowerShell. The connected test command requires an emulator or a physical device.

The initial smoke test checks whether the foundation screen launches. Each feature owner is responsible for adding the required unit and integration tests.

## Technology Stack

| Component                | Technology                                               |
| ------------------------ | -------------------------------------------------------- |
| Android development      | Kotlin, Jetpack Compose, Material 3                      |
| Architecture             | Clean Architecture, MVVM, Unidirectional Data Flow (UDF) |
| Dependency injection     | Koin                                                     |
| Networking               | Retrofit, OkHttp, REST, JSON                             |
| Local persistence        | Room, DataStore                                          |
| Asynchronous programming | Kotlin Coroutines, Flow                                  |
| Pagination               | Paging 3                                                 |
| Backend                  | Node.js, Express, PostgreSQL (proposed)                  |
| Notifications            | Firebase Cloud Messaging (FCM, planned)                  |
| Authentication           | SMS-based OTP (planned)                                  |

Dependency versions are managed centrally in `gradle/libs.versions.toml`. Coordinate any version changes with the team.

KSP and the Room compiler are reserved for the Room implementation and should be enabled when the database entities and DAOs are introduced.

## Project Structure

```text
SANWay/
  app/src/main/java/ir/sanway/app/
    MainActivity.kt
    SANWayApplication.kt
    core/
      design/          # Theme, colors, typography, shapes, spacing
      di/              # Koin and shared dependencies
      navigation/      # Shared navigation entry point
      network/         # Shared networking foundation
      database/        # Shared local database foundation
    feature/
      auth/
      profile/
      notification/
      restaurant/
      search/
      cart/
      wallet/
      settings/
      ride/
      # Each feature contains data/, domain/, and ui/
  backend/             # Server-side development
  docs/                # Project requirements and development conventions
  gradle/
  README.md
  AGENTS.md
```

Each feature follows a three-layer architecture:

- **UI:** Compose screens, ViewModels, UI states, and events.
- **Domain:** Business models, repository contracts, and use cases.
- **Data:** Repository implementations, remote and local data sources, DTOs, and mappers.

## Project Roadmap

| Phase   | Planned Scope                                                                                                          |
| ------- | ---------------------------------------------------------------------------------------------------------------------- |
| Phase 1 | Account management, wallet, settings, restaurant menus, shopping cart, initial ride-request UI, and test notifications |
| Phase 2 | Ride requests and trip management                                                                                      |
| Phase 3 | Food ordering and delivery                                                                                             |
| Phase 4 | Remaining features, bug fixes, quality improvements, and final presentation                                            |

Each phase has a one-week development period. The required deliverables are an installable APK and a short demonstration video of the corresponding version.

Before each submission, the APK must be installed on a physical Android device and tested using test accounts for all four roles. Tests from previous phases must also be rerun.

## Development Standards

- Follow Clean Architecture and MVVM with UDF.
- Use Koin for dependency injection and StateFlow for screen state.
- Use localized string resources and shared design tokens.
- Support both English and Persian, including LTR and RTL layouts.
- Consider light and dark themes, loading states, empty states, errors, and retry behavior.
- Keep blocking network and database operations off the main thread.
- Enforce authentication, authorization, ownership, and account isolation on the server.
- Write meaningful unit and integration tests for each feature.

For more information:

- [Phase 1 requirements and checklist](docs/PHASE1.md)
- [Shared development conventions](docs/CONVENTIONS.md)
- [Backend development](backend/README.md)
- [AI-assisted development instructions](AGENTS.md)

## Foundation Validation

The Android resource structure, adaptive icon references, manifest, XML files, version catalog references, and Gradle Wrapper have been checked.

Gradle Sync and a successful Android build have not yet been independently verified in the preparation environment. The initial build was blocked by network access and the absence of the Android SDK. The team should complete the local build and smoke test before integrating feature branches.
