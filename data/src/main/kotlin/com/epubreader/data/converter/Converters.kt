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
    fun fromReadingTheme(value: ReadingTheme?): String? = value?.name

    @TypeConverter
    fun toReadingTheme(value: String?): ReadingTheme? = value?.let { ReadingTheme.valueOf(it) }

    @TypeConverter
    fun fromTextAlignment(value: TextAlignment?): String? = value?.name

    @TypeConverter
    fun toTextAlignment(value: String?): TextAlignment? = value?.let { TextAlignment.valueOf(it) }

    @TypeConverter
    fun fromPageTurnAnimation(value: PageTurnAnimation?): String? = value?.name

    @TypeConverter
    fun toPageTurnAnimation(value: String?): PageTurnAnimation? = value?.let { PageTurnAnimation.valueOf(it) }

    @TypeConverter
    fun fromAnnotationColor(value: AnnotationColor?): String? = value?.name

    @TypeConverter
    fun toAnnotationColor(value: String?): AnnotationColor? = value?.let { AnnotationColor.valueOf(it) }

    @TypeConverter
    fun fromSortBy(value: SortBy?): String? = value?.name

    @TypeConverter
    fun toSortBy(value: String?): SortBy? = value?.let { SortBy.valueOf(it) }

    @TypeConverter
    fun fromSortOrder(value: SortOrder?): String? = value?.let { SortOrder.valueOf(it) }

    @TypeConverter
    fun fromReadingStatus(value: ReadingStatus?): String? = value?.name

    @TypeConverter
    fun toReadingStatus(value: String?): ReadingStatus? = value?.let { ReadingStatus.valueOf(it) }

    @TypeConverter
    fun fromAppTheme(value: AppTheme?): String? = value?.name

    @TypeConverter
    fun toAppTheme(value: String?): AppTheme? = value?.let { AppTheme.valueOf(it) }

    @TypeConverter
    fun fromBackupFrequency(value: BackupFrequency?): String? = value?.name

    @TypeConverter
    fun toBackupFrequency(value: String?): BackupFrequency? = value?.let { BackupFrequency.valueOf(it) }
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