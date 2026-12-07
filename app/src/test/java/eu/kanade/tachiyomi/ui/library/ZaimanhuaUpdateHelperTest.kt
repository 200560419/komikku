package eu.kanade.tachiyomi.ui.library

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.model.Manga

class ZaimanhuaUpdateHelperTest {

    private val now = 1_700_000_000_000L

    private fun libraryManga(
        latestUpload: Long = 0L,
        chapterFetchedAt: Long = 0L,
    ): LibraryManga {
        return LibraryManga(
            manga = Manga.create().copy(id = 1L, title = "Test"),
            categories = emptyList(),
            totalChapters = 0L,
            readCount = 0L,
            bookmarkCount = 0L,
            bookmarkReadCount = 0L,
            chapterFlags = 0L,
            latestUpload = latestUpload,
            chapterFetchedAt = chapterFetchedAt,
            lastRead = 0L,
        )
    }

    @Test
    fun `effectiveUpdateTime prefers latestUpload then chapterFetchedAt then zero`() {
        ZaimanhuaUpdateHelper.effectiveUpdateTime(libraryManga(latestUpload = 200L, chapterFetchedAt = 300L)) shouldBe 200L
        ZaimanhuaUpdateHelper.effectiveUpdateTime(libraryManga(latestUpload = 0L, chapterFetchedAt = 300L)) shouldBe 300L
        ZaimanhuaUpdateHelper.effectiveUpdateTime(libraryManga(latestUpload = 0L, chapterFetchedAt = 0L)) shouldBe 0L
    }

    @Test
    fun `bucketForTimestamp maps all seven ranges accurately`() {
        val day = ZaimanhuaUpdateHelper.DAY_MILLIS
        ZaimanhuaUpdateHelper.bucketForTimestamp(now - 7 * day, now) shouldBe ZaimanhuaUpdateBucket.LAST_WEEK
        ZaimanhuaUpdateHelper.bucketForTimestamp(now - 8 * day, now) shouldBe ZaimanhuaUpdateBucket.LAST_MONTH
        ZaimanhuaUpdateHelper.bucketForTimestamp(now - 30 * day, now) shouldBe ZaimanhuaUpdateBucket.LAST_MONTH
        ZaimanhuaUpdateHelper.bucketForTimestamp(now - 31 * day, now) shouldBe ZaimanhuaUpdateBucket.LAST_THREE_MONTHS
        ZaimanhuaUpdateHelper.bucketForTimestamp(now - 90 * day, now) shouldBe ZaimanhuaUpdateBucket.LAST_THREE_MONTHS
        ZaimanhuaUpdateHelper.bucketForTimestamp(now - 91 * day, now) shouldBe ZaimanhuaUpdateBucket.LAST_HALF_YEAR
        ZaimanhuaUpdateHelper.bucketForTimestamp(now - 180 * day, now) shouldBe ZaimanhuaUpdateBucket.LAST_HALF_YEAR
        ZaimanhuaUpdateHelper.bucketForTimestamp(now - 181 * day, now) shouldBe ZaimanhuaUpdateBucket.LAST_YEAR
        ZaimanhuaUpdateHelper.bucketForTimestamp(now - 365 * day, now) shouldBe ZaimanhuaUpdateBucket.LAST_YEAR
        ZaimanhuaUpdateHelper.bucketForTimestamp(now - 366 * day, now) shouldBe ZaimanhuaUpdateBucket.EARLIER
        ZaimanhuaUpdateHelper.bucketForTimestamp(0L, now) shouldBe ZaimanhuaUpdateBucket.UNKNOWN
    }

    @Test
    fun `computeRelativeTime formats all units`() {
        val min = ZaimanhuaUpdateHelper.MINUTE_MILLIS
        val hour = ZaimanhuaUpdateHelper.HOUR_MILLIS
        val day = ZaimanhuaUpdateHelper.DAY_MILLIS
        ZaimanhuaUpdateHelper.computeRelativeTime(0L, now) shouldBe ZaimanhuaUpdateHelper.RelativeTimeDisplay.Unknown
        ZaimanhuaUpdateHelper.computeRelativeTime(now - 20_000L, now) shouldBe ZaimanhuaUpdateHelper.RelativeTimeDisplay.JustNow
        ZaimanhuaUpdateHelper.computeRelativeTime(now - 5 * min, now) shouldBe ZaimanhuaUpdateHelper.RelativeTimeDisplay.MinutesAgo(5)
        ZaimanhuaUpdateHelper.computeRelativeTime(now - 3 * hour, now) shouldBe ZaimanhuaUpdateHelper.RelativeTimeDisplay.HoursAgo(3)
        ZaimanhuaUpdateHelper.computeRelativeTime(now - 10 * day, now) shouldBe ZaimanhuaUpdateHelper.RelativeTimeDisplay.DaysAgo(10)
        ZaimanhuaUpdateHelper.computeRelativeTime(now - 65 * day, now) shouldBe ZaimanhuaUpdateHelper.RelativeTimeDisplay.MonthsAgo(2)
        ZaimanhuaUpdateHelper.computeRelativeTime(now - 400 * day, now) shouldBe ZaimanhuaUpdateHelper.RelativeTimeDisplay.YearsAgo(1)
    }
}
