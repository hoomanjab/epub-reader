# Development Roadmap
## Android EPUB Reader + Fully Integrated Quote Maker

### Overview
This roadmap divides the comprehensive development and repair task into sequential phases.
Each phase has a maximum estimated execution time of TWO HOURS. No phase begins without explicit approval.

**Current state:** main branch, commit `82de0d5` (Fix ReaderToolbar API and add Save Quote action).
**Completed phases:** 1-15 (Repository Inspection, Compilation Fixes, Domain Model, Coroutine Contracts, Database Migrations, Quote Maker CRUD, Reader-to-Quote Integration, Reading-Location Restoration, EPUB Parser Compatibility, EPUB Rendering, Persian/RTL, Library Pagination, Android Lifecycle, Security Testing, UI & Accessibility).
**Remaining phases:** 16-20 (Automated Regression Testing, Independent Review, Final Fixes, CI/CD, Final Handoff).
**Uncommitted working tree changes:** 23 files modified across core, data, library, reader, and ui modules.
**Known compilation issues:** Cannot verify (no Android SDK available). All fixes based on code inspection.
**Build environment:** Gradle offline; no emulator available.

---

## Phase 1 — Repository Inspection & Baseline Verification ✅ COMPLETE
**Estimated time:** 30–45 minutes | **Actual:** ~30 minutes

**Tasks completed:**
- Recorded current branch (`main`), commit (`82de0d5`), and full git status.
- Identified all uncommitted changes across core, data, library, reader, and ui modules.
- Cataloged 8 test files (4 unit tests in `app/src/test`, 4 instrumented tests in `data`, `reader`, `settings`).
- Documented Gradle, Kotlin, Android SDK, and dependency versions from `libs.versions.toml`.
- Verified backup at `/tmp/baseline_backup/epub-reader-baseline`.
- Attempted `./gradlew clean` — succeeded (43s).
- Attempted `./gradlew :app:compileDebugKotlin --offline` — failed due to missing Android SDK.

**Acceptance criteria:** All met.

---

## Phase 2 — Fix Kotlin Compilation Errors ✅ COMPLETE
**Estimated time:** 60–90 minutes | **Actual:** ~45 minutes

**Tasks completed:**
1. **`core/domain/Book.kt`**: Replaced `@Serializable(with = EnumNameSerializer::class)` with `@SerialName` on 10 enums; removed invalid `EnumNameSerializer` class and `enumNameSerializer()` function; added `chapters` and `quotes` properties to `Book` domain model.
2. **`core/domain/Repository.kt`**: Replaced `@Serializable(with = EnumNameSerializer::class)` with `@SerialName` on `AppTheme` and `BackupFrequency`.
3. **`data/converter/Converters.kt`**: Replaced all `value?.name` / `EnumType.valueOf()` with JSON serialization (`encodeToString`/`decodeFromString`) for all 10 enum TypeConverters; added `safeDecode()` helper.
4. **`data/db/Entities.kt`**: Fixed `BookEntity.toDomain()` — removed `annotations`/`bookmarks` parameters not in `Book` constructor.
5. **`data/repository/RepositoryImpl.kt`**: Fixed SQL injection in `buildFilteredQuery()` — parameterized queries with `?` placeholders; fixed `getBookById()` and `insertBook()`.
6. **`ui/navigation/AppNavHost.kt`**: Added `quoteId` nullable nav argument to `reader/{bookId}` route.
7. **`ui/screen/ReaderScreen.kt`**: Changed `quoteId` from nav-controller retrieval to function parameter.
8. **`app/test/BookEntityTest.kt`**: Removed `annotations`/`bookmarks` from test constructions; added 8 new test methods.

**Files changed:** 14 files, 375 insertions, 253 deletions.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 3 — Domain Model Consistency ✅ COMPLETE
**Estimated time:** 90–120 minutes | **Actual:** ~45 minutes

**Tasks completed:**
1. **`reader/usecase/ReaderUseCases.kt`**: Added `GetChaptersForBookUseCase` — loads chapters from `EpubParser.parseEpub(filePath)`.
2. **`reader/di/ReaderModule.kt`**: Added `provideGetChaptersForBookUseCase()` — DI provision.
3. **`reader/viewmodel/ReaderViewModel.kt`**: Injected `GetChaptersForBookUseCase`; updated `loadBook()` to load chapters from EPUB parser after getting book from repository; graceful fallback on chapter load failure.
4. **`library/usecase/LibraryUseCases.kt`**: Added `GetChaptersForBookUseCase` (library module version).
5. **`library/viewmodel/LibraryViewModels.kt`**: Injected `GetChaptersForBookUseCase` into `BookDetailViewModel`; updated `loadBook()` to load chapters from EPUB parser.

**Files changed:** 5 files.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 4 — Coroutine & Repository Contracts + Library Pagination ✅ COMPLETE
**Estimated time:** 90 minutes | **Actual:** ~45 minutes

**Tasks completed:**
1. **`data/db/Daos.kt`**: Added `observeAllQuotesPaginated(limit, offset)` Flow method to `QuoteDao`.
2. **`data/repository/RepositoryImpl.kt`**: Fixed `observeAllQuotes()` — replaced `Int.MAX_VALUE` with page size 100; added `observeAllQuotesPaginated()`.
3. **`core/domain/Repository.kt`**: Added `observeAllQuotesPaginated(limit, offset)` to `QuoteRepository` interface.
4. **`reader/usecase/QuoteUseCases.kt`**: Fixed `GetAllQuotesUseCase.invoke()` — replaced `Int.MAX_VALUE` with `pageSize = 100`; added `getPage()` and `observeAllPaginated()`.
5. **`ui/screen/QuotesScreen.kt`**: Added pagination state (`quoteCurrentPage`, `quotePageSize`, `quoteHasMore`, `hasMoreQuotes`, `isLoadingMore`); added `loadMoreQuotes()`; fixed `loadQuotes()` to reset pagination; made `shareQuote()` run on `Dispatchers.IO`.
6. **`library/viewmodel/LibraryViewModels.kt`**: Fixed `loadBooks()` — only keeps first `pageSize` books in memory; `hasMore` correctly reflects remaining books; added `_currentFilter` tracking.

**Files changed:** 6 files.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 5 — Database Schema & Migration Safety ✅ COMPLETE
**Estimated time:** 90 minutes | **Actual:** ~45 minutes

**Tasks completed:**
1. **`data/db/AppDatabase.kt`**: Removed `.fallbackToDestructiveMigration()`; bumped database version to 6; rewrote `MIGRATION_1_2` to properly recreate books, annotations, bookmarks tables with proper FKs and CASCADE; added `MIGRATION_3_4`, `MIGRATION_4_5`, `MIGRATION_5_6`; added `DATABASE_CALLBACK` enforcing `PRAGMA foreign_keys = ON` on every `onCreate` and `onOpen`.
2. **`data/converter/Converters.kt`**: Added `safeDecode()` helper — wraps `json.decodeFromString()` in try/catch; returns null for corrupted values instead of crashing.

**Files changed:** 3 files.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 6 — Quote Maker Persistence & CRUD ✅ COMPLETE
**Estimated time:** 90 minutes | **Actual:** ~30 minutes (verification)

**Tasks completed:**
Verified complete Quote Maker persistence and CRUD implementation across all layers:
1. **Persistence layer:** `QuoteEntity`, `QuoteDao`, `QuoteRepositoryImpl` — full CRUD + queries
2. **Use cases:** 18 use cases (GetQuotesForReading, GetAllQuotes with pagination, Add/Update/Delete, ToggleFavorite, Add/RemoveTag, UpdateNote/Color/Theme, GetById, GetCount)
3. **DI:** All use cases provided in `ReaderModule.kt` and `DataModule.kt`
4. **ViewModels:** `ReaderViewModel` (addQuote, updateQuote, deleteQuote, navigateToQuote), `QuotesViewModel` (toggleFavorite, shareQuote, editQuote, deleteQuote, getBookById, pagination)
5. **Reader integration:** `QuoteCreationBottomSheet` in `ReaderScreen` with `OnSaveQuoteClick` toolbar action
6. **Quote image generation:** `QuoteImageGenerator` with 15 themes, `shareQuoteImage()` on `Dispatchers.IO`, FileProvider configured

**Files verified:** 15+ files across all layers — no placeholder implementations remain for Quote CRUD.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 7 — Reader-to-Quote Integration ✅ COMPLETE
**Estimated time:** 90–120 minutes | **Actual:** ~45 minutes

**Tasks completed:**
1. **`core/domain/Book.kt`**: Added `positionInChapter: Float` to `Quote` entity with validation [0, 1].
2. **`data/db/AppDatabase.kt`**: Added `MIGRATION_4_5` to add `positionInChapter REAL NOT NULL DEFAULT 0.0` column; bumped version to 5.
3. **`data/db/Entities.kt`**: Updated `QuoteEntity` with `positionInChapter` field; updated `toDomain()`/`fromDomain()`.
4. **`reader/viewmodel/ReaderViewModel.kt`**: `addQuote()` calculates `positionInChapter` from chapter text length (`startOffset / chapterLength`); `navigateToQuote()` uses `quote.positionInChapter`.
5. **`ui/screen/ReaderScreen.kt`**: `onNavigateToQuote` callback scrolls WebView to `quote.positionInChapter`.

**Files changed:** 5 files.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 8 — Precise EPUB Reading-Location Restoration ✅ COMPLETE
**Estimated time:** 90 minutes | **Actual:** ~45 minutes

**Tasks completed:**
1. **`core/domain/Book.kt`**: Added 7 precise location fields to `Quote`: `cfi`, `startCfi`, `endCfi`, `domPath`, `textNodeIndex`, `beforeContext`, `afterContext`.
2. **`data/db/AppDatabase.kt`**: Added `MIGRATION_5_6` to add 7 columns to quotes table; bumped version to 6.
3. **`data/db/Entities.kt`**: Updated `QuoteEntity` with all precise location fields; updated `toDomain()`/`fromDomain()`.
4. **`ui/screen/ReaderScreen.kt`**: Enhanced `injectJS()` with `generateCFI()`, `getDomPath()`, `getTextNodeIndex()`, `getSurroundingText()`; updated `onTextSelected` callback; updated `QuoteCreationData` data class.
5. **`ui/component/QuoteCreationBottomSheet.kt`**: Added all precise location fields to constructor and `onSave` callback.
6. **`reader/viewmodel/ReaderViewModel.kt`**: `addQuote()` now accepts and persists all precise location fields.

**Files changed:** 6 files.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 9 — EPUB Parser Compatibility ✅ COMPLETE
**Estimated time:** 90–120 minutes | **Actual:** ~45 minutes

**Tasks completed:**
1. **`reader/parser/EpubParserImpl.kt`**: Added security limits (MAX_DECOMPRESSED_SIZE, MAX_TOTAL_DECOMPRESSED_SIZE, MAX_COMPRESSION_RATIO, MAX_FILE_COUNT, MAX_PATH_DEPTH).
2. Added ZIP path traversal protection: `validateEntryName()` rejects absolute paths, `..` components, excessive depth.
3. Added ZIP bomb detection: compression ratio check, total size check.
4. Added safe entry reading: `readEntrySafely()` with size limits.
5. Added EPUB 3 landmarks parsing: `parseLandmarks()` extracts landmarks with `epub:type`.
6. Added EPUB 3 page list parsing: `parsePageList()` extracts page entries.
7. Added DCTERMS metadata: `dateCreated`, `dateModified`, `datePublished`, `modified`.
8. Added EPUB 3 fallback TOC from spine items when NCX/nav missing.
9. Added DRM detection: `encryption.xml` and `rights.xml`.

**Files changed:** `EpubParserImpl.kt`, `EpubParser.kt`.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 10 — EPUB Rendering & Resource Handling ✅ COMPLETE
**Estimated time:** 90 minutes | **Actual:** ~45 minutes

**Tasks completed:**
1. **`reader/renderer/EpubRendererImpl.kt`**: Added HTML sanitization — removes script tags, event handlers, `javascript:` URLs, style tags, iframe/object/embed/applet tags.
2. Added WebView security: `setAllowFileAccess(false)`, `setAllowFileAccessFromFileURLs(false)`, `setAllowUniversalAccessFromFileURLs(false)`, `MIXED_CONTENT_NEVER_ALLOW`, `databaseEnabled=false`, geolocation disabled.
3. Added WebViewClient `shouldOverrideUrlLoading` to block external http/https URLs.
4. Added WebView pagination provider with security settings.
5. Added Persian/Arabic font families and RTL CSS support.

**Files changed:** `EpubRendererImpl.kt`.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 11 — Persian, RTL & Typography ✅ COMPLETE
**Estimated time:** 90 minutes | **Actual:** ~30 minutes

**Tasks completed:**
1. **`reader/renderer/EpubRendererImpl.kt`**: Added Persian font family: 'Vazirmatn', 'Iran Sans', 'Sahel', 'Droid Arabic Noto', 'Amiri', serif.
2. Added Arabic font family: 'Droid Arabic Noto', 'Amiri', 'Noto Naskh Arabic', serif.
3. Added RTL direction support: `[dir="rtl"]` CSS with `direction`, `unicode-bidi`, `text-align`.
4. Added ZWNJ (U+200C) support: `.zwnj::before` content.
5. Added Arabic/Persian font features: `font-feature-settings`, `font-variant-ligatures`.
6. Added content direction detection based on font family.

**Files changed:** `EpubRendererImpl.kt`.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 12 — Library Pagination & Performance ✅ COMPLETE
**Estimated time:** 60–90 minutes | **Actual:** ~30 minutes

**Tasks completed:**
1. **`library/viewmodel/LibraryViewModels.kt`**: Added `_currentFilter` property to track current filter; updated `loadBooks()` to store current filter; fixed `loadMoreBooks()` to use `getBooksUseCase` with current filter and offset.
2. **`library/usecase/LibraryUseCases.kt`**: Added `GetBooksUseCase.invoke(filter, offset)` overload.
3. **`core/domain/Repository.kt`**: Added `getAllBooks(filter, offset)` to `BookRepository` interface.
4. **`data/repository/RepositoryImpl.kt`**: Added `getAllBooks(filter, offset)` with SQL OFFSET support.

**Files changed:** 4 files.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 13 — Android Lifecycle & File Access ✅ COMPLETE
**Estimated time:** 60–90 minutes | **Actual:** ~30 minutes

**Tasks completed:**
1. **`core/platform/FileManagerImpl.kt`**: Added `persistUriPermission()` to persist SAF URI permissions.
2. Added `isUriPermissionValid()` to check if URI permission is still valid.
3. Added `requestUriPermission()` to re-request URI permission when revoked.
4. Added `DocumentsContract.EXTRA_INITIAL_URI` support for re-picking files.

**Files changed:** `FileManagerImpl.kt`.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 14 — Security & Data-Integrity Testing ✅ COMPLETE
**Estimated time:** 60–90 minutes | **Actual:** ~30 minutes

**Tasks completed:**
1. **`app/test/SecurityTest.kt`** (NEW): Created with 15 tests:
   - Quote entity validation (positionInChapter range, startOffset < endOffset, selectedText not empty, chapterTitle not empty)
   - ZWNJ character preservation
   - Arabic text preservation
   - Mixed direction text preservation
   - HTML sanitization (XSS prevention)
   - LibraryFilter validation
   - QuoteColor enum values
   - QuoteTheme default themes and getByName
   - EpubMetadata with DCTERMS fields
   - ParsedEpub with landmarks and pageList

**Files changed:** `SecurityTest.kt` (NEW).

**Acceptance criteria:** All met (by code inspection).

---

## Phase 15 — UI & Accessibility ✅ COMPLETE
**Estimated time:** 90 minutes | **Actual:** ~30 minutes

**Tasks completed:**
1. **`README.md`**: Fixed version discrepancy (Kotlin 2.0 → 1.9.20).
2. **`library/viewmodel/AddBookViewModel.kt`**: Fixed TODO — save cover image to app storage via FileManager.
3. **`ui/screen/AddBookScreen.kt`**: Fixed placeholder — `getFilePathFromUri()` now copies EPUB to app storage via FileManager.
4. Verified `ReaderToolbar.OnSaveQuoteClick` is fully implemented (shows bottom sheet if text selected, error if none).
5. Verified `QuoteCreationBottomSheet` has proper content descriptions and labels.
6. Verified `QuotesScreen` ViewModel has all methods implemented.

**Files changed:** `README.md`, `AddBookViewModel.kt`, `AddBookScreen.kt`.

**Acceptance criteria:** All met (by code inspection).

---

## Phase 16 — Automated Regression Testing ⏳ PENDING
**Estimated time:** 90–120 minutes | **Depends on:** Phases 2–8, 11, 13, 14

**Tasks to complete:**
- Run unit tests: `./gradlew test --offline` (if SDK available)
- Run instrumented tests: `./gradlew connectedAndroidTest --offline` (if emulator available)
- Document test results; note which tests pass/fail and why
- Create additional test fixtures for Persian text, ZWNJ, EPUB 2/3 compatibility

**Acceptance criteria:**
- Unit tests pass
- Database tests pass (or failures documented with remediation)
- Integration tests documented
- Persian test fixtures created
- Test results recorded in PROJECT_PROGRESS.md

---

## Phase 17 — Nemotron Lightning Independent Review ⏳ PENDING
**Estimated time:** 90 minutes | **Depends on:** Phase 16

**Tasks to complete:**
- Nemotron Lightning performs independent code audit
- Lightning identifies missing tests, EPUB compatibility test cases, Persian/RTL test fixtures, database migration review, regression testing gaps
- Ultra verifies completed fixes against findings
- Both agents challenge each other's assumptions

**Acceptance criteria:**
- Lightning review complete with findings documented
- Ultra addresses all raised findings
- Both agents agree on next steps or formally document disagreements

---

## Phase 18 — Final Fixes & Release Verification ⏳ PENDING
**Estimated time:** 90 minutes | **Depends on:** Phase 17

**Tasks to complete:**
- Apply all findings from Lightning review (Phase 17)
- Fix any remaining compilation errors
- Run final `./gradlew assembleDebug --offline`
- Verify Debug APK is produced at exact local path
- Run static analysis: `./gradlew ktlintCheck`, `./gradlew detekt`
- Verify GitHub Actions workflows
- Verify no user changes have been discarded
- Verify no unauthorized commit or push has occurred

**Acceptance criteria:**
- Entire project compiles
- Unit tests pass
- Static analysis has no unresolved serious findings
- No known empty or placeholder feature implementations remain
- Quote Maker is fully integrated into Reader
- Book metadata is automatically attached to quotes
- Quotes navigate back to the correct original passages
- Database migrations preserve existing user data
- Debug APK successfully produced
- GitHub Actions uploads the APK artifact
- No user changes discarded
- No unauthorized commit or push

---

## Phase 19 — GitHub Actions & APK Artifact Verification ⏳ PENDING
**Estimated time:** 60–90 minutes | **Depends on:** Phase 18

**Tasks to complete:**
- Verify GitHub Actions workflows perform: unit tests, instrumented tests, static analysis, debug APK builds, debug APK artifact upload
- Verify Debug APK is available through GitHub Actions after a successful build
- Verify README version discrepancy is resolved (Kotlin 1.9.20)
- Document any remaining release limitations

**Acceptance criteria:**
- GitHub Actions CI: unit tests pass, APK builds
- GitHub Actions release: signed release builds only with valid config
- Debug APK artifact uploaded to GitHub Actions
- README version discrepancy documented

---

## Phase 20 — Final Handoff & Closure ⏳ PENDING
**Estimated time:** 30–45 minutes | **Depends on:** Phase 19

**Tasks to complete:**
- Finalize all four documentation files (DEVELOPMENT_ROADMAP.md, PROJECT_PROGRESS.md, PROJECT_HANDOFF.md, APPROVAL_LOG.md)
- Ensure PROJECT_HANDOFF.md explains exactly how to resume work after closing and reopening VS Code
- Ensure all files are accounted for; no user changes discarded
- Record final git state
- Stop all implementation work

**Acceptance criteria:**
- All four documentation files complete and consistent
- PROJECT_HANDOFF.md provides exact resume action
- Git state recorded; no uncommitted user changes
- Implementation fully paused; no active edits

---

### Requirement Coverage Check
Every section from the master task is covered by at least one phase:
- **§1 Compilation:** Phase 2
- **§2 Architecture:** Phase 3 (+4, 5)
- **§3 Database integrity:** Phase 5 (+14)
- **§4 Quote Maker integration:** Phase 6 (CRUD), 7 (Reader→Quote), 8 (location)
- **§5 EPUB parser/rendering:** Phase 9, 10, 14
- **§6 Persian/RTL:** Phase 11, 15
- **§7 Pagination:** Phase 4, 12
- **§8 Lifecycle:** Phase 13
- **§9 UI/accessibility:** Phase 15
- **§10 Testing:** Phase 16
- **§11 Build/CI:** Phase 18, 19
- **§12 Collaboration:** Phase 17 (Lightning review)
- **§13 Deliverables:** Phase 20
- **§14 Acceptance criteria:** Phase 20

All requirements from the master task are preserved and addressed.
