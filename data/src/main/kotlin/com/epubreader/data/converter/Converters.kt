package com.epubreader.data.converter

import androidx.room.TypeConverter
import com.epubreader.core.domain.*
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.DateTimeFormatter
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class LocalDateTimeConverter {
    @TypeConverter
    fun fromLocalDateTime(value: LocalDateTime?): String? = value?.toString()

    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? = value?.let { LocalDateTime.parse(it) }
}

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromReadingTheme(value: ReadingTheme?): String? = value?.let { json.encodeToString(ReadingTheme.serializer(), it) }

    @TypeConverter
    fun toReadingTheme(value: String?): ReadingTheme? = value?.let { safeDecode(ReadingTheme.serializer(), it) }

    @TypeConverter
    fun fromTextAlignment(value: TextAlignment?): String? = value?.let { json.encodeToString(TextAlignment.serializer(), it) }

    @TypeConverter
    fun toTextAlignment(value: String?): TextAlignment? = value?.let { safeDecode(TextAlignment.serializer(), it) }

    @TypeConverter
    fun fromPageTurnAnimation(value: PageTurnAnimation?): String? = value?.let { json.encodeToString(PageTurnAnimation.serializer(), it) }

    @TypeConverter
    fun toPageTurnAnimation(value: String?): PageTurnAnimation? = value?.let { safeDecode(PageTurnAnimation.serializer(), it) }

    @TypeConverter
    fun fromAnnotationColor(value: AnnotationColor?): String? = value?.let { json.encodeToString(AnnotationColor.serializer(), it) }

    @TypeConverter
    fun toAnnotationColor(value: String?): AnnotationColor? = value?.let { safeDecode(AnnotationColor.serializer(), it) }

    @TypeConverter
    fun fromSortBy(value: SortBy?): String? = value?.let { json.encodeToString(SortBy.serializer(), it) }

    @TypeConverter
    fun toSortBy(value: String?): SortBy? = value?.let { safeDecode(SortBy.serializer(), it) }

    @TypeConverter
    fun fromSortOrder(value: SortOrder?): String? = value?.let { json.encodeToString(SortOrder.serializer(), it) }

    @TypeConverter
    fun toSortOrder(value: String?): SortOrder? = value?.let { safeDecode(SortOrder.serializer(), it) }

    @TypeConverter
    fun fromReadingStatus(value: ReadingStatus?): String? = value?.let { json.encodeToString(ReadingStatus.serializer(), it) }

    @TypeConverter
    fun toReadingStatus(value: String?): ReadingStatus? = value?.let { safeDecode(ReadingStatus.serializer(), it) }

    @TypeConverter
    fun fromAppTheme(value: AppTheme?): String? = value?.let { json.encodeToString(AppTheme.serializer(), it) }

    @TypeConverter
    fun toAppTheme(value: String?): AppTheme? = value?.let { safeDecode(AppTheme.serializer(), it) }

    @TypeConverter
    fun fromBackupFrequency(value: BackupFrequency?): String? = value?.let { json.encodeToString(BackupFrequency.serializer(), it) }

    @TypeConverter
    fun toBackupFrequency(value: String?): BackupFrequency? = value?.let { safeDecode(BackupFrequency.serializer(), it) }

    /**
     * Safely decodes a JSON string to a Kotlin Serialization type.
     * Returns null if the data is corrupted or unreadable, preventing database corruption.
     */
    private fun <T> safeDecode(deserializer: kotlinx.serialization.KSerializer<T>, value: String): T? {
        return try {
            json.decodeFromString(deserializer, value)
        } catch (e: Exception) {
            // Corrupted or unknown serialized value - return null rather than crashing
            null
        }
    }
}

class ReadingSettingsConverter {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromReadingSettings(value: ReadingSettings?): String? = value?.let { json.encodeToString(ReadingSettings.serializer(), it) }

    @TypeConverter
    fun toReadingSettings(value: String?): ReadingSettings? = value?.let { json.decodeFromString(ReadingSettings.serializer(), it) }
}

class ListConverter {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: List<String>?): String? = value?.let { json.encodeToString(kotlinx.serialization.json.Json.array(String.serializer()), it) }

    @TypeConverter
    fun toStringList(value: String?): List<String> = value?.let { json.decodeFromString(kotlinx.serialization.json.Json.array(String.serializer()), it) } ?: emptyList()

    @TypeConverter
    fun fromAnnotationList(value: List<Annotation>?): String? = value?.let { json.encodeToString(kotlinx.serialization.json.Json.array(Annotation.serializer()), it) }

    @TypeConverter
    fun toAnnotationList(value: String?): List<Annotation> = value?.let { json.decodeFromString(kotlinx.serialization.json.Json.array(Annotation.serializer()), it) } ?: emptyList()

    @TypeConverter
    fun fromBookmarkList(value: List<Bookmark>?): String? = value?.let { json.encodeToString(kotlinx.serialization.json.Json.array(Bookmark.serializer()), it) }

    @TypeConverter
    fun toBookmarkList(value: String?): List<Bookmark> = value?.let { json.decodeFromString(kotlinx.serialization.json.Json.array(Bookmark.serializer()), it) } ?: emptyList()

    @TypeConverter
    fun fromEpubChapterList(value: List<EpubChapter>?): String? = value?.let { json.encodeToString(kotlinx.serialization.json.Json.array(EpubChapter.serializer()), it) }

    @TypeConverter
    fun toEpubChapterList(value: String?): List<EpubChapter> = value?.let { json.decodeFromString(kotlinx.serialization.json.Json.array(EpubChapter.serializer()), it) } ?: emptyList()

    @TypeConverter
    fun fromTocEntryList(value: List<TocEntry>?): String? = value?.let { json.encodeToString(kotlinx.serialization.json.Json.array(TocEntry.serializer()), it) }

    @TypeConverter
    fun toTocEntryList(value: String?): List<TocEntry> = value?.let { json.decodeFromString(kotlinx.serialization.json.Json.array(TocEntry.serializer()), it) } ?: emptyList()

    @TypeConverter
    fun fromManifestMap(value: Map<String, ManifestItem>?): String? = value?.let { json.encodeToString(kotlinx.serialization.json.Json.map(ManifestItem.serializer()), it) }

    @TypeConverter
    fun toManifestMap(value: String?): Map<String, ManifestItem> = value?.let { json.decodeFromString(kotlinx.serialization.json.Json.map(ManifestItem.serializer()), it) } ?: emptyMap()
}
