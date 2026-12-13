# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Initial project structure with Clean Architecture
- Core domain models (Book, ReadingSettings, LibraryFilter, etc.)
- EPUB parsing implementation (EpubParserImpl)
- Room database with DAOs for books, annotations, bookmarks, reading progress
- Repository implementations for data access
- Hilt dependency injection setup
- Library feature module with ViewModels and UseCases
- Reader feature module with rendering capabilities
- Settings feature module with preferences management
- Shared UI components (Theme, Navigation, BookCoverCard, ReaderToolbar)
- Unit tests for domain models and utilities
- Instrumented tests for database, repositories, parser, and settings
- GitHub Actions CI workflow (lint, test, build)
- GitHub Actions Release workflow (signed AAB, GitHub Release, Docker)
- Multi-stage Dockerfile for CI/CD
- Docker Compose for local development and testing
- Comprehensive documentation

### Changed
- N/A

### Deprecated
- N/A

### Removed
- N/A

### Fixed
- N/A

### Security
- N/A

---

## [1.0.0] - 2024-XX-XX

### Added
- First stable release
- Complete EPUB reading functionality
- Library management with filtering and sorting
- Customizable reading experience
- Annotations and bookmarks
- Settings persistence
- Material 3 theming
- Offline-first architecture

---

## Version History

### Versioning Scheme
- **Major**: Breaking changes to API or architecture
- **Minor**: New features, backwards compatible
- **Patch**: Bug fixes, backwards compatible

### Release Types
- **Stable**: `vX.Y.Z` (e.g., `v1.0.0`)
- **Release Candidate**: `vX.Y.Z-rc.N` (e.g., `v1.0.0-rc.1`)
- **Beta**: `vX.Y.Z-beta.N` (e.g., `v1.0.0-beta.1`)
- **Alpha**: `vX.Y.Z-alpha.N` (e.g., `v1.0.0-alpha.1`)

### Release Process
1. Update version in `gradle.properties`
2. Update CHANGELOG.md with release notes
3. Create and push tag: `git tag v1.0.0 && git push origin v1.0.0`
4. GitHub Actions builds signed AAB and creates GitHub Release
5. Optionally promote to Google Play Internal Testing

---

## Template for New Entries

```markdown
## [X.Y.Z] - YYYY-MM-DD

### Added
- New feature descriptions

### Changed
- Changes to existing functionality

### Deprecated
- Soon-to-be removed features

### Removed
- Removed features

### Fixed
- Bug fixes

### Security
- Security improvements
```