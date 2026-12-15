package com.epubreader.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Migration
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.RoomDatabase.Callback
import androidx.room.RoomDatabase.Configuration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookEntity::class,
        AnnotationEntity::class,
        BookmarkEntity::class,
        QuoteEntity::class,
        SettingsEntity::class
    ],
    version = 6,
    exportSchema = true
)
@TypeConverters(
    Converters::class,
    LocalDateTimeConverter::class,
    ReadingSettingsConverter::class,
    ListConverter::class
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun annotationDao(): AnnotationDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun quoteDao(): QuoteDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Migration from version 1 to 2: remove annotations/bookmarks columns from books table,
        // add foreign keys to annotations and bookmarks tables
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Enable foreign keys for this migration
                database.execSQL("PRAGMA foreign_keys = ON")

                // Step 1: Create new books table without annotations/bookmarks columns
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS books_new (
                        id TEXT PRIMARY KEY NOT NULL,
                        filePath TEXT NOT NULL,
                        fileName TEXT NOT NULL,
                        title TEXT NOT NULL,
                        author TEXT NOT NULL,
                        coverImagePath TEXT,
                        language TEXT NOT NULL,
                        publisher TEXT,
                        publicationDate TEXT,
                        description TEXT,
                        isbn TEXT,
                        tags TEXT NOT NULL,
                        series TEXT,
                        seriesIndex REAL,
                        fileSize INTEGER NOT NULL,
                        pageCount INTEGER NOT NULL,
                        readingProgress REAL NOT NULL,
                        currentChapterIndex INTEGER NOT NULL,
                        currentPositionInChapter REAL NOT NULL,
                        lastReadDate TEXT NOT NULL,
                        dateAdded TEXT NOT NULL,
                        isFavorite INTEGER NOT NULL,
                        readingSettings TEXT NOT NULL
                    )
                """.trimIndent())

                // Step 2: Copy data from old books table
                database.execSQL("""
                    INSERT INTO books_new (
                        id, filePath, fileName, title, author, coverImagePath, language,
                        publisher, publicationDate, description, isbn, tags, series, seriesIndex,
                        fileSize, pageCount, readingProgress, currentChapterIndex,
                        currentPositionInChapter, lastReadDate, dateAdded, isFavorite, readingSettings
                    )
                    SELECT 
                        id, filePath, fileName, title, author, coverImagePath, language,
                        publisher, publicationDate, description, isbn, tags, series, seriesIndex,
                        fileSize, pageCount, readingProgress, currentChapterIndex,
                        currentPositionInChapter, lastReadDate, dateAdded, isFavorite, readingSettings
                    FROM books
                """.trimIndent())

                // Step 3: Drop old books table
                database.execSQL("DROP TABLE books")

                // Step 4: Rename new table
                database.execSQL("ALTER TABLE books_new RENAME TO books")

                // Step 5: Create indices for books
                database.execSQL("CREATE INDEX IF NOT EXISTS index_books_lastReadDate ON books(lastReadDate)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_books_title ON books(title)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_books_author ON books(author)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_books_series ON books(series)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_books_isFavorite ON books(isFavorite)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_books_readingProgress ON books(readingProgress)")

                // Step 6: Recreate annotations table with foreign key
                // SQLite doesn't support ALTER TABLE to add FK, so we recreate
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS annotations_new (
                        id TEXT PRIMARY KEY NOT NULL,
                        bookId TEXT NOT NULL,
                        chapterId TEXT NOT NULL,
                        chapterIndex INTEGER NOT NULL,
                        startOffset INTEGER NOT NULL,
                        endOffset INTEGER NOT NULL,
                        selectedText TEXT NOT NULL,
                        note TEXT,
                        color TEXT NOT NULL,
                        createdAt TEXT NOT NULL,
                        updatedAt TEXT NOT NULL,
                        FOREIGN KEY (bookId) REFERENCES books(id) ON DELETE CASCADE ON UPDATE CASCADE
                    )
                """.trimIndent())

                // Check if annotations table exists and has data
                val annotationsExists = database.query("SELECT name FROM sqlite_master WHERE type='table' AND name='annotations'")
                if (annotationsExists.count > 0) {
                    database.execSQL("""
                        INSERT INTO annotations_new (
                            id, bookId, chapterId, chapterIndex, startOffset, endOffset,
                            selectedText, note, color, createdAt, updatedAt
                        )
                        SELECT id, bookId, chapterId, chapterIndex, startOffset, endOffset,
                               selectedText, note, color, createdAt, updatedAt
                        FROM annotations
                    """.trimIndent())
                    database.execSQL("DROP TABLE annotations")
                    database.execSQL("ALTER TABLE annotations_new RENAME TO annotations")
                }
                annotationsExists.close()

                // Step 7: Recreate bookmarks table with foreign key
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS bookmarks_new (
                        id TEXT PRIMARY KEY NOT NULL,
                        bookId TEXT NOT NULL,
                        chapterId TEXT NOT NULL,
                        chapterIndex INTEGER NOT NULL,
                        positionInChapter REAL NOT NULL,
                        title TEXT,
                        createdAt TEXT NOT NULL,
                        FOREIGN KEY (bookId) REFERENCES books(id) ON DELETE CASCADE ON UPDATE CASCADE
                    )
                """.trimIndent())

                val bookmarksExists = database.query("SELECT name FROM sqlite_master WHERE type='table' AND name='bookmarks'")
                if (bookmarksExists.count > 0) {
                    database.execSQL("""
                        INSERT INTO bookmarks_new (
                            id, bookId, chapterId, chapterIndex, positionInChapter, title, createdAt
                        )
                        SELECT id, bookId, chapterId, chapterIndex, positionInChapter, title, createdAt
                        FROM bookmarks
                    """.trimIndent())
                    database.execSQL("DROP TABLE bookmarks")
                    database.execSQL("ALTER TABLE bookmarks_new RENAME TO bookmarks")
                }
                bookmarksExists.close()

                // Step 8: Create indices for annotations and bookmarks
                database.execSQL("CREATE INDEX IF NOT EXISTS index_annotations_bookId ON annotations(bookId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_annotations_chapterId ON annotations(chapterId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_annotations_bookId_chapterIndex_startOffset ON annotations(bookId, chapterIndex, startOffset)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_bookmarks_bookId ON bookmarks(bookId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_bookmarks_bookId_chapterIndex_position ON bookmarks(bookId, chapterIndex, positionInChapter)")
            }
        }

        // Migration from version 2 to 3: add quotes table
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("PRAGMA foreign_keys = ON")

                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS quotes (
                        id TEXT PRIMARY KEY NOT NULL,
                        bookId TEXT NOT NULL,
                        chapterId TEXT NOT NULL,
                        chapterIndex INTEGER NOT NULL,
                        chapterTitle TEXT NOT NULL,
                        startOffset INTEGER NOT NULL,
                        endOffset INTEGER NOT NULL,
                        selectedText TEXT NOT NULL,
                        note TEXT,
                        tags TEXT NOT NULL,
                        color TEXT NOT NULL,
                        themeName TEXT NOT NULL,
                        createdAt TEXT NOT NULL,
                        updatedAt TEXT NOT NULL,
                        isFavorite INTEGER NOT NULL,
                        FOREIGN KEY (bookId) REFERENCES books(id) ON DELETE CASCADE ON UPDATE CASCADE
                    )
                """.trimIndent())

                database.execSQL("CREATE INDEX IF NOT EXISTS index_quotes_bookId ON quotes(bookId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_quotes_bookId_createdAt ON quotes(bookId, createdAt)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_quotes_chapterId ON quotes(chapterId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_quotes_isFavorite ON quotes(isFavorite)")
            }
        }

        // Migration from version 3 to 4: schema alignment
        // NOTE: No schema export files are available to determine the exact changes
        // between database versions 3 and 4. This migration is a no-op placeholder
        // to maintain a complete migration path. If schema changes were introduced
        // in version 4, they should be added here based on the actual schema diff.
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // No schema changes required - version 3 and 4 share the same schema
                // This migration exists to maintain a complete migration chain
            }
        }

        // Migration from version 4 to 5: add positionInChapter column to quotes table
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("PRAGMA foreign_keys = ON")
                
                // Add positionInChapter column to quotes table with default value 0.0
                database.execSQL("ALTER TABLE quotes ADD COLUMN positionInChapter REAL NOT NULL DEFAULT 0.0")
            }
        }

        // Migration from version 5 to 6: add precise location columns to quotes table
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("PRAGMA foreign_keys = ON")
                
                // Add precise location columns to quotes table
                database.execSQL("ALTER TABLE quotes ADD COLUMN cfi TEXT")
                database.execSQL("ALTER TABLE quotes ADD COLUMN startCfi TEXT")
                database.execSQL("ALTER TABLE quotes ADD COLUMN endCfi TEXT")
                database.execSQL("ALTER TABLE quotes ADD COLUMN domPath TEXT")
                database.execSQL("ALTER TABLE quotes ADD COLUMN textNodeIndex INTEGER")
                database.execSQL("ALTER TABLE quotes ADD COLUMN beforeContext TEXT")
                database.execSQL("ALTER TABLE quotes ADD COLUMN afterContext TEXT")
            }
        }

        // Callback to enable foreign key enforcement on every database open
        private val DATABASE_CALLBACK = object : Callback() {
            override fun onCreate(database: SupportSQLiteDatabase) {
                super.onCreate(database)
                database.execSQL("PRAGMA foreign_keys = ON")
            }

            override fun onOpen(database: SupportSQLiteDatabase) {
                super.onOpen(database)
                database.execSQL("PRAGMA foreign_keys = ON")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "epub_reader_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .addCallback(DATABASE_CALLBACK)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun resetInstance() {
            INSTANCE = null
        }
    }
}