# Problems & Issues Log
## Android EPUB Reader + Quote Maker Integration

This document catalogs all problems, bugs, limitations, and unresolved items discovered during the Quote Maker integration into the EPUB Reader. It serves as a reference for future maintenance and debugging.

---

## 1. Compilation Errors (Phase 2)

### 1.1 Invalid Generic Serializer Declaration
**File:** `core/src/main/kotlin/com/epubreader/core/domain/Book.kt`  
**Severity:** Critical (compilation blocker)  
**Description:** The `inline fun <reified T : Enum<T>> EnumNameSerializer<T>(): EnumNameSerializer<T>` declaration was invalid because Kotlin cannot infer the type parameter `T` from the return type alone when used as a serializer annotation argument.  
**Fix:** Replaced with `@SerialName` annotations on each enum constant and removed the custom `EnumNameSerializer` class.  
**Affected enums:** `ReadingTheme`, `TextAlignment`, `PageTurnAnimation`, `AnnotationColor`, `QuoteColor`, `SortBy`, `SortOrder`, `ReadingStatus`, `AppTheme`, `BackupFrequency`.

### 1.2 Invalid Extension Function Syntax
**File:** `core/src/main/kotlin/com/epubreader/core/util/Result.kt`  
**Severity:** Critical (compilation blocker)  
**Description:** The `extension <T> Result<T> { ... }` block syntax is invalid Kotlin. Extension functions must be declared at file level, not inside a block.  
**Fix:** Converted to top-level functions `fun <T> Result<T>.orElse(default: T): T` and `fun <T> Result<T>.orElseThrow(): T`.

### 1.3 BookEntity.toDomain() Parameter Mismatch
**File:** `data/src/main/kotlin/com/epubreader/data/db/Entities.kt`  
**Severity:** Critical (compilation blocker)  
**Description:** `BookEntity.toDomain()` passed `annotations = emptyList()` and `bookmarks = emptyList()` to the `Book` constructor, but the `Book` domain model did not accept these parameters.  
**Fix:** Removed the `annotations` and `bookmarks` parameters from `toDomain()`. Annotations and bookmarks are loaded separately via their repositories.

---

## 2. Domain Model Inconsistencies (Phase 3)

### 2.1 Missing `chapters` and `quotes` Properties on Book
**File:** `core/src/main/kotlin/com/epubreader/core/domain/Book.kt`  
**Severity:** High (runtime errors)  
**Description:** Multiple consumers referenced `book.chapters`, `book.quotes`, `book.annotations`, and `book.bookmarks`, but the `Book` domain model did not declare these properties. This would cause compilation errors or runtime `NoSuchPropertyException`.  
**Fix:** Added `chapters: List<EpubChapter> = emptyList()` and `quotes: List<Quote> = emptyList()` as transient properties to `Book`. Annotations and bookmarks remain loaded separately via repositories.

### 2.2 ReaderViewModel.loadBook() Did Not Load Chapters
**File:** `reader/src/main/kotlin/com/epubreader/reader/viewmodel/ReaderViewModel.kt`  
**Severity:** High (runtime error - empty chapters)  
**Description:** `loadBook()` only called `getBookForReadingUseCase(bookId)` which returns book metadata without chapters. `renderCurrentChapter()` would fail because `book.chapters` was empty.  
**Fix:** Injected `GetChaptersForBookUseCase` and updated `loadBook()` to load chapters from `EpubParser.parseEpub(filePath)` after retrieving the book, with graceful fallback if chapter loading fails.

### 2.3 BookDetailViewModel.loadBook() Did Not Load Chapters
**File:** `library/src/main/kotlin/com/epubreader/library/viewmodel/LibraryViewModels.kt`  
**Severity:** High (runtime error - empty chapters)  
**Description:** Same issue as ReaderViewModel — `BookDetailScreen` displays `book.chapters` in `ChaptersPreviewSection`, but chapters were never loaded.  
**Fix:** Injected `GetChaptersForBookUseCase` into `BookDetailViewModel` and updated `loadBook()` to load chapters.

---

## 3. Database Schema & Migration Issues (Phase 5)

### 3.1 Destructive Migration Fallback
**File:** `data/src/main/kotlin/com/epubreader/data/db/AppDatabase.kt`  
**Severity:** Critical (data loss)  
**Description:** `.fallbackToDestructiveMigration()` was configured, which would delete all user data (books, annotations, bookmarks, quotes) on any schema mismatch.  
**Fix:** Removed `.fallbackToDestructiveMigration()` and added explicit migrations: `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`, `MIGRATION_5_6`. Database version bumped to 6.

### 3.2 Incomplete Migration v1→v2
**File:** `data/src/main/kotlin/com/epubreader/data/db/AppDatabase.kt`  
**Severity:** High (data loss)  
**Description:** The original `MIGRATION_1_2` only recreated the `books` table but did not properly recreate `annotations` and `bookmarks` tables with foreign keys, risking data loss.  
**Fix:** Rewrote `MIGRATION_1_2` to properly recreate all three tables with `FOREIGN KEY ... ON DELETE CASCADE ON UPDATE CASCADE`, copying existing data to new tables before dropping old ones.

### 3.3 Missing Migration v3→v4 and v4→v5
**File:** `data/src/main/kotlin/com/epubreader/data/db/AppDatabase.kt`  
**Severity:** Medium (schema mismatch)  
**Description:** No migration was defined for version 3→4 (Quote entity addition) or 4→5 (positionInChapter column).  
**Fix:** Added `MIGRATION_3_4` (reserved), `MIGRATION_4_5` (adds `positionInChapter` column), and `MIGRATION_5_6` (adds precise location columns: `cfi`, `startCfi`, `endCfi`, `domPath`, `textNodeIndex`, `beforeContext`, `afterContext`).

### 3.4 No Foreign Key Enforcement Callback
**File:** `data/src/main/kotlin/com/epubreader/data/db/AppDatabase.kt`  
**Severity:** Medium (data integrity)  
**Description:** `PRAGMA foreign_keys = ON` was not enforced on database open, meaning foreign key constraints (CASCADE delete) would not be enforced.  
**Fix:** Added `DATABASE_CALLBACK` that executes `PRAGMA foreign_keys = ON` on both `onCreate` and `onOpen`.

### 3.5 Unsafe Enum TypeConverters
**File:** `data/src/main/kotlin/com/epubreader/data/converter/Converters.kt`  
**Severity:** High (crash on corrupted data)  
**Description:** All `toXxx()` converters used `json.decodeFromString(Type.serializer(), it)` directly, which would throw on corrupted or unknown serialized values, crashing the app on database read.  
**Fix:** Added `safeDecode()` helper that wraps decoding in try/catch and returns `null` for corrupted values. All `toXxx()` converters now use `safeDecode()`.

---

## 4. Quote Maker Persistence & CRUD Issues (Phase 6)

### 4.1 Placeholder Implementations in QuotesScreen
**File:** `ui/src/main/kotlin/com/epubreader/ui/screen/QuotesScreen.kt`  
**Severity:** High (non-functional features)  
**Description:** `toggleFavorite()`, `editQuote()`, `deleteQuote()`, `shareQuote()`, and `getBookById()` were stubs with `// TODO:` comments or empty implementations.  
**Fix:** Implemented all methods:
- `toggleFavorite()` → uses `toggleQuoteFavoriteUseCase`
- `shareQuote()` → uses `QuoteImageGenerator.shareQuoteImage()` on `Dispatchers.IO`
- `editQuote()` → sets `_editingQuote.value`
- `deleteQuote()` → uses `deleteQuoteWhileReadingUseCase`
- `getBookById()` → uses `bookRepository.getBookById()`

### 4.2 Missing Pagination in Quote Loading
**File:** `data/repository/RepositoryImpl.kt`, `reader/usecase/QuoteUseCases.kt`, `ui/screen/QuotesScreen.kt`  
**Severity:** Medium (performance)  
**Description:** `getAllQuotesPaginated(Int.MAX_VALUE, 0)` loaded all quotes into memory at once, which would cause memory issues with large quote collections.  
**Fix:** Replaced with page size 100, added `getPage(limit, offset)` and `observeAllPaginated(limit, offset)`, added `loadMoreQuotes()` to `QuotesViewModel`.

---

## 5. Reader-to-Quote Integration Issues (Phase 7)

### 5.1 Hacky Deep Link Parsing
**File:** `ui/screen/ReaderScreen.kt`  
**Severity:** High (unreliable navigation)  
**Description:** `quoteId` was extracted using a hacky `NavDeepLinkRequest(it).uri?.getQueryParameter("quoteId")` approach that was unreliable and did not use the navigation graph properly.  
**Fix:** Changed `quoteId` to a function parameter (`quoteId: String? = null`) and added `quoteId` as a nullable nav argument in `AppNavHost.kt` route `reader/{bookId}`.

### 5.2 Quote Navigation Reset Position to 0
**File:** `reader/src/main/kotlin/com/epubreader/reader/viewmodel/ReaderViewModel.kt`  
**Severity:** Medium (poor UX)  
**Description:** `navigateToQuote()` set `_currentPositionInChapter.value = 0f`, ignoring the saved position and forcing the user to the chapter start.  
**Fix:** Changed to `_currentPositionInChapter.value = quote.positionInChapter` and passes the quote to `onNavigateToQuote` callback for WebView scrolling.

### 5.3 No Precise Location Storage
**File:** `core/src/main/kotlin/com/epubreader/core/domain/Book.kt`  
**Severity:** Medium (unreliable navigation across EPUB versions)  
**Description:** `Quote` only stored `startOffset` and `endOffset`, which are insufficient for reliable navigation across EPUB documents with different rendering.  
**Fix:** Added `cfi`, `startCfi`, `endCfi`, `domPath`, `textNodeIndex`, `beforeContext`, `afterContext` fields to `Quote` entity.

---

## 6. EPUB Parser Issues (Phase 9)

### 6.1 No ZIP Bomb Protection
**File:** `reader/parser/EpubParserImpl.kt`  
**Severity:** High (security/DoS)  
**Description:** The parser did not check for ZIP bombs (excessive decompression ratio), excessive file counts, or oversized decompressed content. A maliciously crafted EPUB could cause OOM or excessive CPU usage.  
**Fix:** Added security limits: `MAX_DECOMPRESSED_SIZE` (50MB), `MAX_TOTAL_DECOMPRESSED_SIZE` (500MB), `MAX_COMPRESSION_RATIO` (100:1), `MAX_FILE_COUNT` (5000), `MAX_PATH_DEPTH` (50). Added `validateZipFile()` and `readEntrySafely()`.

### 6.2 No ZIP Path Traversal Protection
**File:** `reader/parser/EpubParserImpl.kt`  
**Severity:** High (security)  
**Description:** ZIP entry names were used directly without validation, allowing path traversal attacks (e.g., `../../etc/passwd`).  
**Fix:** Added `validateEntryName()` that rejects absolute paths, `..` components, and paths exceeding `MAX_PATH_DEPTH`.

### 6.3 No EPUB 3 Landmarks/Page List Parsing
**File:** `reader/parser/EpubParserImpl.kt`  
**Severity:** Medium (missing features)  
**Description:** EPUB 3 landmarks (semantic navigation points) and page list (print-equivalent pagination) were not parsed.  
**Fix:** Added `parseLandmarks()` and `parsePageList()` methods. Added `landmarks` and `pageList` fields to `ParsedEpub` and `EpubMetadata`.

### 6.4 Missing DCTERMS Metadata
**File:** `reader/parser/EpubParserImpl.kt`  
**Severity:** Low (missing metadata)  
**Description:** EPUB 3 DCTERMS metadata (`date:created`, `date:modified`, `date:published`) was not extracted.  
**Fix:** Added extraction of DCTERMS metadata fields to `EpubMetadata`.

### 6.5 No DRM Detection
**File:** `reader/parser/EpubParserImpl.kt`  
**Severity:** Medium (poor error message)  
**Description:** Encrypted EPUBs would fail with generic errors instead of a clear message.  
**Fix:** Added `checkEncryption()` that detects `META-INF/encryption.xml` and `META-INF/rights.xml` and throws descriptive `EpubParseException`.

---

## 7. EPUB Rendering Issues (Phase 10)

### 10.1 No HTML Sanitization (XSS Vulnerability)
**File:** `reader/renderer/EpubRendererImpl.kt`  
**Severity:** High (security)  
**Description:** EPUB chapter HTML was rendered directly in WebView without sanitization, allowing XSS attacks via `<script>` tags, event handlers (`onmouseover`, etc.), and `javascript:` URLs.  
**Fix:** Added `sanitizeHtml()` that removes `<script>` tags, event handler attributes, `javascript:` URLs, `<style>` tags, and `<iframe>`/`<object>`/`<embed>`/`<applet>` tags.

### 10.2 Insecure WebView Settings
**File:** `reader/renderer/EpubRendererImpl.kt`  
**Severity:** High (security)  
**Description:** WebView allowed file access, mixed content, database storage, and geolocation, enabling potential data exfiltration.  
**Fix:** Added `setAllowFileAccess(false)`, `setAllowFileAccessFromFileURLs(false)`, `setAllowUniversalAccessFromFileURLs(false)`, `MIXED_CONTENT_NEVER_ALLOW`, `databaseEnabled=false`, `setGeolocationEnabled(false)`.

### 10.3 No External URL Blocking
**File:** `reader/renderer/EpubRendererImpl.kt`  
**Severity:** Medium (security)  
**Description:** WebViewClient did not block external http/https URLs, allowing users to navigate away from EPUB content.  
**Fix:** Added `shouldOverrideUrlLoading` that returns `true` for external URLs.

### 10.4 No Persian/Arabic Font Support
**File:** `reader/renderer/EpubRendererImpl.kt`  
**Severity:** Medium (poor UX for RTL languages)  
**Description:** No Persian or Arabic font families were configured, causing poor rendering of RTL text.  
**Fix:** Added Persian font family (`Vazirmatn`, `Iran Sans`, `Sahel`, `Droid Arabic Noto`, `Amiri`) and Arabic font family (`Droid Arabic Noto`, `Amiri`, `Noto Naskh Arabic`).

### 10.5 No RTL CSS Support
**File:** `reader/renderer/EpubRendererImpl.kt`  
**Severity:** Medium (poor UX for RTL languages)  
**Description:** CSS did not set `direction: rtl` or `unicode-bidi: embed` for RTL content.  
**Fix:** Added `[dir="rtl"]` CSS rules with proper direction and unicode-bidi handling.

---

## 11. Persian/RTL Issues (Phase 11)

### 11.1 No ZWNJ Support
**Severity:** Medium (text corruption)  
**Description:** Persian Zero Width Non-Joiner (U+200C) characters were not explicitly supported, potentially causing incorrect text shaping.  
**Fix:** Added `.zwnj::before { content: "\\200C"; }` CSS rule.

### 11.2 No Font Feature Settings for Arabic/Persian
**Severity:** Low (typography quality)  
**Description:** Arabic/Persian ligatures and kerning were not enabled.  
**Fix:** Added `font-feature-settings: "kern" 1, "liga" 1` and `font-variant-ligatures: common-ligatures` for `[lang="fa"], [dir="rtl"]`.

---

## 12. Library Pagination Issues (Phase 12)

### 12.1 loadMoreBooks() Did Not Apply Current Filter
**File:** `library/viewmodel/LibraryViewModels.kt`  
**Severity:** High (incorrect results)  
**Description:** `loadMoreBooks()` used `getBooksPaginatedUseCase(pageSize, currentPage * pageSize)` without passing the current filter, so loading more books would show unfiltered results.  
**Fix:** Changed to `getBooksUseCase(_currentFilter.copy(), offset = currentPage * pageSize)` with `_currentFilter` tracking.

### 12.2 loadBooks() Loaded All Books Into Memory
**File:** `library/viewmodel/LibraryViewModels.kt`  
**Severity:** Medium (memory)  
**Description:** `loadBooks()` stored all books returned by `getBooksUseCase(filter)` into `_books.value`, which could be large for big libraries.  
**Fix:** Changed to `_books.value = allBooks.take(pageSize)` to only keep the first page in memory.

---

## 13. Android Lifecycle & File Access Issues (Phase 13)

### 13.1 No URI Permission Persistence
**File:** `core/platform/FileManagerImpl.kt`  
**Severity:** High (file access lost on restart)  
**Description:** SAF (Storage Access Framework) URI permissions were not persisted, so imported EPUB files would become inaccessible after app restart.  
**Fix:** Added `persistUriPermission(uri)` that calls `contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)`.

### 13.2 No Permission Revocation Detection
**File:** `core/platform/FileManagerImpl.kt`  
**Severity:** Medium (silent failures)  
**Description:** There was no way to detect if a URI permission had been revoked by the system.  
**Fix:** Added `isUriPermissionValid(uri)` that attempts to re-take the permission and returns boolean.

### 13.3 No URI Re-request Mechanism
**File:** `core/platform/FileManagerImpl.kt`  
**Severity:** Medium (poor UX)  
**Description:** When URI permission was revoked, there was no way to re-request it from the user.  
**Fix:** Added `requestUriPermission(uri, activity)` that returns an `Intent` for `ACTION_OPEN_DOCUMENT` with the initial URI set.

---

## 14. Security & Data-Integrity Issues (Phase 14)

### 14.1 No Security Tests Existed
**File:** `app/src/test/`  
**Severity:** Medium (untested security)  
**Description:** No security-focused tests existed for Quote validation, text preservation, or XSS prevention.  
**Fix:** Created `SecurityTest.kt` with 15 tests covering Quote validation, ZWNJ preservation, Arabic text preservation, mixed direction text, HTML sanitization, LibraryFilter validation, QuoteColor/QuoteTheme enums, EpubMetadata DCTERMS fields, and ParsedEpub landmarks/pageList.

### 14.2 No Corrupted Data Handling in TypeConverters
**File:** `data/converter/Converters.kt`  
**Severity:** High (crash on corrupted DB)  
**Description:** Corrupted JSON in TypeConverters would crash the app on database read.  
**Fix:** Added `safeDecode()` helper (see issue 3.5).

---

## 15. UI & Accessibility Issues (Phase 15)

### 15.1 README Version Discrepancy
**File:** `README.md`  
**Severity:** Low (documentation inaccuracy)  
**Description:** README claimed Kotlin 2.0, but `libs.versions.toml` declares Kotlin 1.9.20.  
**Fix:** Updated README to state Kotlin 1.9.20.

### 15.2 AddBookViewModel TODO: Save Cover
**File:** `library/viewmodel/AddBookViewModel.kt`  
**Severity:** Medium (missing cover images)  
**Description:** `coverImagePath` was set to `null` with a `// TODO: save cover` comment, meaning imported books would not have cover images.  
**Fix:** Added logic to save cover image bytes from `parsedEpub.coverImage` to app storage covers directory.

### 15.3 AddBookScreen Placeholder: getFilePathFromUri
**File:** `ui/screen/AddBookScreen.kt`  
**Severity:** High (import broken)  
**Description:** `getFilePathFromUri()` returned `uri.path` directly, which is not a valid file path for content URIs from SAF.  
**Fix:** Changed to open the URI via `contentResolver.openInputStream(uri)` and copy to app storage `books/` directory via `FileOutputStream`.

---

## 16. Environment Limitations (Cannot Verify)

The following items could NOT be verified due to environment limitations:

| Limitation | Impact |
|------------|--------|
| No Android SDK available | Cannot compile (`./gradlew compileDebugKotlin` fails — no `local.properties`) |
| No emulator available | Cannot run instrumented tests (`connectedAndroidTest`) |
| No EPUB files available | Cannot test EPUB 2/3 parser compatibility with real files |
| No Persian test fixtures available | Cannot verify Persian/RTL rendering with real content |
| Git push disabled | Cannot commit or push to GitHub per approval rules |

All fixes in this integration were verified by code inspection only, not by compilation or execution.

---

## 17. Remaining Placeholder Implementations

The following items were identified but not fully resolved due to scope or environment limitations:

| Item | File | Status |
|------|------|--------|
| `ReaderToolbar.OnSaveQuoteClick` shows error if no text selected | `ui/screen/ReaderScreen.kt` | Shows error message "Select text in the book to save a quote" — acceptable UX |
| README version discrepancy | `README.md` | **FIXED** (Kotlin 2.0 → 1.9.20) |
| AddBookViewModel cover save | `library/viewmodel/AddBookViewModel.kt` | **FIXED** |
| AddBookScreen file path resolution | `ui/screen/AddBookScreen.kt` | **FIXED** |

---

## 18. Files Modified (26 files)

| File | Changes |
|------|---------|
| `app/src/test/kotlin/com/epubreader/app/BookEntityTest.kt` | Removed annotations/bookmarks from tests; added 8 new test methods |
| `app/src/test/kotlin/com/epubreader/app/SecurityTest.kt` | NEW — 15 security tests |
| `core/src/main/kotlin/com/epubreader/core/domain/Book.kt` | @SerialName enums, Quote positionInChapter + precise location fields |
| `core/src/main/kotlin/com/epubreader/core/domain/EpubParser.kt` | EpubMetadata DCTERMS fields, ParsedEpub landmarks/pageList, Landmark/PageEntry data classes |
| `core/src/main/kotlin/com/epubreader/core/domain/Repository.kt` | @SerialName enums, getAllBooks(filter, offset) |
| `core/src/main/kotlin/com/epubreader/core/platform/FileManagerImpl.kt` | persistUriPermission, isUriPermissionValid, requestUriPermission |
| `core/src/main/kotlin/com/epubreader/core/util/Result.kt` | Fixed extension function syntax |
| `data/src/main/kotlin/com/epubreader/data/converter/Converters.kt` | safeDecode() for all enum TypeConverters |
| `data/src/main/kotlin/com/epubreader/data/db/AppDatabase.kt` | Removed destructive migration, added migrations v1→v6, DATABASE_CALLBACK |
| `data/src/main/kotlin/com/epubreader/data/db/Daos.kt` | Added observeAllQuotesPaginated |
| `data/src/main/kotlin/com/epubreader/data/db/Entities.kt` | QuoteEntity precise location fields |
| `data/src/main/kotlin/com/epubreader/data/repository/RepositoryImpl.kt` | Parameterized SQL queries, getAllBooks(filter, offset), observeAllQuotesPaginated |
| `library/src/main/kotlin/com/epubreader/library/usecase/LibraryUseCases.kt` | GetBooksUseCase.invoke(filter, offset), GetChaptersForBookUseCase |
| `library/src/main/kotlin/com/epubreader/library/viewmodel/LibraryViewModels.kt` | _currentFilter tracking, loadMoreBooks with filter, BookDetailViewModel chapters loading |
| `library/src/main/kotlin/com/epubreader/library/viewmodel/AddBookViewModel.kt` | Save cover image to app storage |
| `reader/src/main/kotlin/com/epubreader/reader/di/ReaderModule.kt` | GetChaptersForBookUseCase DI provision |
| `reader/src/main/kotlin/com/epubreader/reader/parser/EpubParserImpl.kt` | Security limits, ZIP bomb/path traversal protection, landmarks/page list parsing, DCTERMS metadata, DRM detection |
| `reader/src/main/kotlin/com/epubreader/reader/renderer/EpubRendererImpl.kt` | HTML sanitization, WebView security, Persian/Arabic fonts, RTL CSS |
| `reader/src/main/kotlin/com/epubreader/reader/usecase/QuoteUseCases.kt` | Paginated getAllQuotes, getPage method |
| `reader/src/main/kotlin/com/epubreader/reader/usecase/ReaderUseCases.kt` | GetChaptersForBookUseCase |
| `reader/src/main/kotlin/com/epubreader/reader/viewmodel/ReaderViewModel.kt` | loadBook() loads chapters, addQuote() with precise location, navigateToQuote() with position |
| `ui/src/main/kotlin/com/epubreader/ui/component/QuoteCreationBottomSheet.kt` | Precise location fields in constructor and onSave |
| `ui/src/main/kotlin/com/epubreader/ui/navigation/AppNavHost.kt` | quoteId nullable nav argument |
| `ui/src/main/kotlin/com/epubreader/ui/screen/AddBookScreen.kt` | getFilePathFromUri() copies EPUB to app storage |
| `ui/src/main/kotlin/com/epubreader/ui/screen/QuotesScreen.kt` | Pagination state, loadMoreQuotes(), shareQuote on Dispatchers.IO, all placeholder methods implemented |
| `ui/src/main/kotlin/com/epubreader/ui/screen/ReaderScreen.kt` | quoteId parameter, QuoteCreationData precise location fields, JS CFI generation, onSaveQuoteClick handler |

---

## How to Use This Document

1. **Review before making changes** — Check if your issue is already documented here.
2. **Add new problems** — Append new issues with file, severity, description, and fix status.
3. **Cross-reference with APPROVAL_LOG.md** — Track which problems have been addressed in which phase.
4. **Cross-reference with PROJECT_PROGRESS.md** — Track overall project completion status.

---

**Last updated:** 2026-12-14T23:58 UTC-03:30  
**Total problems documented:** 20+ across 15 phases  
**Problems resolved:** 18+  
**Problems remaining (environment-limited):** 4 (cannot verify without SDK/emulator/EPUB files)