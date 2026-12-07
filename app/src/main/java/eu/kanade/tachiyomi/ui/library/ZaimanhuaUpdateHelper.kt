package eu.kanade.tachiyomi.ui.library

import tachiyomi.domain.library.model.LibraryManga

internal object ZaimanhuaUpdateHelper {
    const val MINUTE_MILLIS = 60_000L
    const val HOUR_MILLIS = 3_600_000L
    const val DAY_MILLIS = 86_400_000L

    sealed interface RelativeTimeDisplay {
        data object Unknown : RelativeTimeDisplay
        data object JustNow : RelativeTimeDisplay
        data class MinutesAgo(val value: Long) : RelativeTimeDisplay
        data class HoursAgo(val value: Long) : RelativeTimeDisplay
        data class DaysAgo(val value: Long) : RelativeTimeDisplay
        data class MonthsAgo(val value: Long) : RelativeTimeDisplay
        data class YearsAgo(val value: Long) : RelativeTimeDisplay
    }

    fun effectiveUpdateTime(libraryManga: LibraryManga): Long {
        return when {
            libraryManga.latestUpload > 0L -> libraryManga.latestUpload
            libraryManga.chapterFetchedAt > 0L -> libraryManga.chapterFetchedAt
            else -> 0L
        }
    }

    fun bucketForTimestamp(timestampMillis: Long, nowMillis: Long): ZaimanhuaUpdateBucket {
        if (timestampMillis <= 0L) return ZaimanhuaUpdateBucket.UNKNOWN
        val diffDays = (nowMillis - timestampMillis).coerceAtLeast(0L) / DAY_MILLIS
        return when {
            diffDays <= 7L -> ZaimanhuaUpdateBucket.LAST_WEEK
            diffDays <= 30L -> ZaimanhuaUpdateBucket.LAST_MONTH
            diffDays <= 90L -> ZaimanhuaUpdateBucket.LAST_THREE_MONTHS
            diffDays <= 180L -> ZaimanhuaUpdateBucket.LAST_HALF_YEAR
            diffDays <= 365L -> ZaimanhuaUpdateBucket.LAST_YEAR
            else -> ZaimanhuaUpdateBucket.EARLIER
        }
    }

    fun buildUpdateSections(
        sortedUpdatedItems: List<LibraryItem>,
        nowMillis: Long,
    ): List<LibraryUpdateSection> {
        if (sortedUpdatedItems.isEmpty()) return emptyList()
        val grouped = sortedUpdatedItems.groupBy { item ->
            bucketForTimestamp(effectiveUpdateTime(item.libraryManga), nowMillis)
        }
        return ZaimanhuaUpdateBucket.entries.mapNotNull { bucket ->
            val bucketItems = grouped[bucket].orEmpty()
            if (bucketItems.isEmpty()) {
                null
            } else {
                LibraryUpdateSection(
                    bucket = bucket,
                    items = bucketItems,
                )
            }
        }
    }

    fun computeRelativeTime(timestampMillis: Long, nowMillis: Long): RelativeTimeDisplay {
        if (timestampMillis <= 0L) return RelativeTimeDisplay.Unknown
        val diffMillis = (nowMillis - timestampMillis).coerceAtLeast(0L)
        val minutes = diffMillis / MINUTE_MILLIS
        if (minutes < 1L) return RelativeTimeDisplay.JustNow
        if (minutes < 60L) return RelativeTimeDisplay.MinutesAgo(minutes)
        val hours = diffMillis / HOUR_MILLIS
        if (hours < 24L) return RelativeTimeDisplay.HoursAgo(hours)
        val days = diffMillis / DAY_MILLIS
        if (days < 30L) return RelativeTimeDisplay.DaysAgo(days)
        if (days < 365L) {
            return RelativeTimeDisplay.MonthsAgo((days / 30L).coerceIn(1L, 11L))
        }
        return RelativeTimeDisplay.YearsAgo((days / 365L).coerceAtLeast(1L))
    }
}
