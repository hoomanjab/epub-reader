# EpubReader

A modern, feature-rich EPUB reader for Android built with Clean Architecture, MVVM, Jetpack Compose, and Hilt.

## 📱 Features

- **EPUB 3 Support**: Full support for EPUB 2 and 3 formats including navigation, TOC, and metadata
- **Customizable Reading Experience**:
  - Multiple themes (Light, Dark, Sepia, System, Custom)
  - Adjustable font family, size, line height, margins
  - Text alignment options (Left, Center, Right, Justified)
  - Page turn animations (Slide, Curl, Fade, None)
  - Swipe and tap navigation
- **Library Management**:
  - Grid/List view with cover thumbnails
  - Full-text search across title, author, tags
  - Filter by tags, authors, series, reading status
  - Sort by title, author, recently read, date added, progress, file size, series
  - Favorites support
- **Reading Features**:
  - Reading progress tracking (per chapter + overall)
  - Annotations/Highlights with multiple colors
  - Bookmarks with custom titles
  - Table of Contents navigation
  - Auto-save reading position
- **Settings**:
  - Global reading defaults
  - Library display preferences
  - App theme (Light/Dark/System)
  - Language selection
  - Auto-backup with configurable frequency

## 🏗 Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                         App Module                            │
│  (MainActivity, Hilt Setup, Navigation Graph)                │
└─────────────────────────────────────────────────────────────┘
                              │
         ┌────────────────────┼────────────────────┐
         ▼                    ▼                    ▼
┌───────────────┐    ┌───────────────┐    ┌───────────────┐
│  Library      │    │  Reader       │    │  Settings     │
│  (Feature)    │    │  (Feature)    │    │  (Feature)    │
│               │    │               │    │               │
│ ViewModels    │    │ ViewModels    │    │ ViewModels    │
│ UseCases      │    │ UseCases      │    │ UseCases      │
└───────┬───────┘    └───────┬───────┘    └───────┬───────┘
        │                    │                    │
        └────────────────────┼────────────────────┘
                             ▼
┌─────────────────────────────────────────────────────────────┐
│                      Core Module                              │
│  (Domain Models, Repository Interfaces, Parser Interface,    │
│   UseCase Base Classes, Result Type, DI Modules)             │
└─────────────────────────────────────────────────────────────┘
                             │
         ┌───────────────────┼───────────────────┐
         ▼                   ▼                   ▼
┌───────────────┐    ┌───────────────┐    ┌───────────────┐
│    Data       │    │   Reader      │    │     UI        │
│  (Impl)       │    │  (Impl)       │    │  (Components) │
│               │    │               │    │               │
│ Room DAOs     │    │ EpubParser    │    │ Theme         │
│ Repositories  │    │ EpubRenderer  │    │ Navigation    │
│ TypeConverters│    │ FileManager   │    │ Components    │
└───────────────┘    └───────────────┘    └───────────────┘
```

### Key Architectural Decisions

- **Clean Architecture**: Separation of concerns with Domain, Data, and Presentation layers
- **MVVM + StateFlow**: Unidirectional data flow with reactive UI
- **Hilt Dependency Injection**: Compile-time DI with scoped components
- **Room Database**: Local persistence with TypeConverters for complex types
- **Kotlin Serialization**: JSON serialization for settings and metadata
- **Coroutines + Flow**: Asynchronous programming with structured concurrency
- **Modularization**: Feature-based modules for maintainability

## 🛠 Tech Stack

| Category | Technology |
|----------|------------|
| Language | Kotlin 1.9.20 |
| Build | Gradle Kotlin DSL (KTS) |
| UI | Jetpack Compose, Material 3 |
| Architecture | Clean Architecture, MVVM |
| DI | Hilt |
| Database | Room |
| Navigation | Navigation Compose |
| Async | Kotlin Coroutines, Flow |
| Serialization | Kotlinx Serialization |
| Images | Coil |
| Network | OkHttp |
| Testing | JUnit, Truth, Turbine, Espresso, Compose Testing |
| Linting | ktlint, detekt |
| CI/CD | GitHub Actions |

## 📋 Requirements

- Android Studio Koala (2024.1.1) or later
- JDK 17
- Android SDK 34
- Minimum SDK: 24 (Android 7.0)
- Target SDK: 34 (Android 14)

## 🚀 Getting Started

### Clone the Repository

```bash
git clone https://github.com/yourusername/epub-reader.git
cd epub-reader
```

### Build with Gradle

```bash
# Debug build
./gradlew assembleDebug

# Release build (requires signing config)
./gradlew assembleRelease

# Run unit tests
./gradlew test

# Run instrumented tests (requires emulator/device)
./gradlew connectedAndroidTest

# Run lint checks
./gradlew ktlintCheck detekt
```

### Build with Docker

```bash
# Build the project
docker compose --profile build run --rm builder

# Run unit tests
docker compose --profile test run --rm builder ./gradlew test

# Run instrumented tests (starts emulator)
docker compose --profile instrumented up --abort-on-container-exit

# Run lint
docker compose --profile lint run --rm lint-runner

# Development shell
docker compose --profile dev run --rm builder-interactive
```

### Open in Android Studio

1. File → Open → Select the `epub-reader` directory
2. Wait for Gradle sync to complete
3. Run the `app` configuration on an emulator or device

## 🧪 Testing

### Unit Tests (JVM)
```bash
./gradlew test
```
Located in `app/src/test/`, `core/src/test/`, etc.

### Instrumented Tests (Android)
```bash
# Requires running emulator or connected device
./gradlew connectedAndroidTest
```
Located in `app/src/androidTest/`, `data/src/androidTest/`, etc.

### Test Coverage
```bash
./gradlew jacocoTestReport
```
Reports in `build/reports/jacoco/`

## 🔧 Configuration

### Signing Config (for Release Builds)

Create `app/keystore.properties`:
```properties
storeFile=release.keystore
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

Place your `release.keystore` in the `app/` directory.

### Environment Variables for CI

| Variable | Description |
|----------|-------------|
| `KEYSTORE_BASE64` | Base64 encoded release keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |
| `PLAY_SERVICE_ACCOUNT_JSON` | Google Play service account JSON |
| `DOCKERHUB_USERNAME` | Docker Hub username |
| `DOCKERHUB_TOKEN` | Docker Hub access token |

## 📦 Project Structure

```
epub-reader/
├── .github/workflows/       # GitHub Actions workflows
├── app/                     # Main application module
├── core/                    # Domain layer (models, interfaces)
├── data/                    # Data layer (Room, Repositories)
├── reader/                  # EPUB parsing & rendering
├── library/                 # Library feature module
├── settings/                # Settings feature module
├── ui/                      # Shared UI components
├── gradle/                  # Gradle wrapper & version catalogs
├── Dockerfile               # Multi-stage Docker build
├── docker-compose.yml       # Local CI/CD services
├── build.gradle.kts         # Root build config
├── settings.gradle.kts      # Module includes
├── gradle.properties        # Version constants
└── README.md
```

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Make your changes
4. Run tests and lint: `./gradlew test ktlintCheck detekt`
5. Commit your changes (`git commit -m 'Add amazing feature'`)
6. Push to the branch (`git push origin feature/amazing-feature`)
7. Open a Pull Request

### Code Style

- Follow [Kotlin Coding Conventions](https://kotlinlang.org/docs/coding-conventions.html)
- Use ktlint for formatting: `./gradlew ktlintFormat`
- Run detekt for static analysis: `./gradlew detekt`

### Commit Messages

Follow [Conventional Commits](https://www.conventionalcommits.org/):
```
feat: add new reading theme
fix: resolve bookmark sync issue
docs: update architecture diagram
test: add unit tests for LibraryFilter
```

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🙏 Acknowledgments

- [EPUBParser](https://github.com/your-repo/epubparser) for EPUB parsing reference
- [Material 3](https://m3.material.io/) for design system
- [Jetpack Compose](https://developer.android.com/jetpack/compose) for modern UI toolkit
- All open-source libraries used in this project

## 📸 Screenshots

<!-- Add screenshots here -->
| Library | Reader | Settings |
|---------|--------|----------|
| ![Library](docs/screenshots/library.png) | ![Reader](docs/screenshots/reader.png) | ![Settings](docs/screenshots/settings.png) |

---

Made with ❤️ for book lovers everywhere.