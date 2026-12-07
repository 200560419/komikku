package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.library.LibraryUpdateSection
import eu.kanade.tachiyomi.ui.library.ZaimanhuaUpdateBucket
import eu.kanade.tachiyomi.ui.library.ZaimanhuaUpdateHelper
import eu.kanade.tachiyomi.ui.library.ZaimanhuaUpdateHelper.RelativeTimeDisplay
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.model.MangaCover
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.FastScrollLazyVerticalGrid
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus

@Composable
internal fun LibraryUpdatedGrid(
    sections: List<LibraryUpdateSection>,
    contentPadding: PaddingValues,
    hasActiveFilters: Boolean,
    selection: Set<Long>,
    searchQuery: String?,
    onGlobalSearchClicked: () -> Unit,
    onClickManga: (LibraryManga) -> Unit,
    onLongClickManga: (LibraryManga) -> Unit,
    onClickContinueReading: ((LibraryManga) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (sections.isEmpty()) {
        LibraryPagerEmptyScreen(
            searchQuery = searchQuery,
            hasActiveFilters = hasActiveFilters,
            contentPadding = contentPadding,
            onGlobalSearchClicked = onGlobalSearchClicked,
        )
        return
    }

    val nowMillis = remember(sections) { System.currentTimeMillis() }

    FastScrollLazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding + PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(CommonMangaItemDefaults.GridVerticalSpacer),
        horizontalArrangement = Arrangement.spacedBy(CommonMangaItemDefaults.GridHorizontalSpacer),
    ) {
        sections.forEachIndexed { sectionIndex, section ->
            item(
                key = "header:${section.bucket.name}",
                span = { GridItemSpan(maxLineSpan) },
                contentType = { "zaimanhua_update_section_header" },
            ) {
                ZaimanhuaUpdateSectionHeader(
                    title = sectionTitle(section.bucket),
                    count = section.items.size,
                    subtitle = sectionSubtitle(section.bucket),
                    modifier = Modifier.padding(
                        top = if (sectionIndex == 0) 4.dp else 12.dp,
                        bottom = 4.dp,
                        start = 4.dp,
                        end = 4.dp,
                    ),
                )
            }

            items(
                items = section.items,
                key = { "item:${section.bucket.name}:${it.id}" },
                contentType = { "zaimanhua_update_item" },
            ) { libraryItem ->
                val manga = libraryItem.libraryManga.manga
                val updateTime = ZaimanhuaUpdateHelper.effectiveUpdateTime(libraryItem.libraryManga)
                val relativeTimeText = formatRelativeTime(updateTime, nowMillis)
                MangaComfortableGridItem(
                    isSelected = manga.id in selection,
                    title = manga.title,
                    titleMinLines = 1,
                    titleMaxLines = 1,
                    subtitle = relativeTimeText,
                    coverData = MangaCover(
                        mangaId = manga.id,
                        sourceId = manga.source,
                        isMangaFavorite = manga.favorite,
                        ogUrl = manga.thumbnailUrl,
                        lastModified = manga.coverLastModified,
                    ),
                    coverBadgeStart = {
                        DownloadsBadge(count = libraryItem.downloadCount)
                        UnreadBadge(count = libraryItem.unreadCount)
                    },
                    coverBadgeEnd = {
                        LanguageBadge(
                            isLocal = libraryItem.isLocal,
                            sourceLanguage = libraryItem.sourceLanguage,
                            useLangIcon = libraryItem.useLangIcon,
                        )
                        SourceIconBadge(source = libraryItem.source)
                    },
                    onLongClick = { onLongClickManga(libraryItem.libraryManga) },
                    onClick = { onClickManga(libraryItem.libraryManga) },
                    onClickContinueReading = if (onClickContinueReading != null && libraryItem.unreadCount > 0) {
                        { onClickContinueReading(libraryItem.libraryManga) }
                    } else {
                        null
                    },
                    usePanoramaCover = false,
                )
            }
        }
    }
}

@Composable
private fun ZaimanhuaUpdateSectionHeader(
    title: String,
    count: Int,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = "$title ($count)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun sectionTitle(bucket: ZaimanhuaUpdateBucket): String {
    return when (bucket) {
        ZaimanhuaUpdateBucket.LAST_WEEK -> stringResource(KMR.strings.zaimanhua_update_bucket_week)
        ZaimanhuaUpdateBucket.LAST_MONTH -> stringResource(KMR.strings.zaimanhua_update_bucket_month)
        ZaimanhuaUpdateBucket.LAST_THREE_MONTHS -> stringResource(KMR.strings.zaimanhua_update_bucket_three_months)
        ZaimanhuaUpdateBucket.LAST_HALF_YEAR -> stringResource(KMR.strings.zaimanhua_update_bucket_half_year)
        ZaimanhuaUpdateBucket.LAST_YEAR -> stringResource(KMR.strings.zaimanhua_update_bucket_year)
        ZaimanhuaUpdateBucket.EARLIER -> stringResource(KMR.strings.zaimanhua_update_bucket_earlier)
        ZaimanhuaUpdateBucket.UNKNOWN -> stringResource(KMR.strings.zaimanhua_update_bucket_unknown)
    }
}

@Composable
private fun sectionSubtitle(bucket: ZaimanhuaUpdateBucket): String {
    return when (bucket) {
        ZaimanhuaUpdateBucket.LAST_WEEK -> stringResource(KMR.strings.zaimanhua_update_subtitle_week)
        ZaimanhuaUpdateBucket.LAST_MONTH -> stringResource(KMR.strings.zaimanhua_update_subtitle_month)
        ZaimanhuaUpdateBucket.LAST_THREE_MONTHS -> stringResource(KMR.strings.zaimanhua_update_subtitle_three_months)
        ZaimanhuaUpdateBucket.LAST_HALF_YEAR -> stringResource(KMR.strings.zaimanhua_update_subtitle_half_year)
        ZaimanhuaUpdateBucket.LAST_YEAR -> stringResource(KMR.strings.zaimanhua_update_subtitle_year)
        ZaimanhuaUpdateBucket.EARLIER -> stringResource(KMR.strings.zaimanhua_update_subtitle_earlier)
        ZaimanhuaUpdateBucket.UNKNOWN -> stringResource(KMR.strings.zaimanhua_update_subtitle_unknown)
    }
}

@Composable
private fun formatRelativeTime(timestampMillis: Long, nowMillis: Long): String {
    return when (val display = ZaimanhuaUpdateHelper.computeRelativeTime(timestampMillis, nowMillis)) {
        RelativeTimeDisplay.Unknown -> stringResource(KMR.strings.zaimanhua_time_unknown)
        RelativeTimeDisplay.JustNow -> stringResource(KMR.strings.zaimanhua_time_just_now)
        is RelativeTimeDisplay.MinutesAgo -> stringResource(KMR.strings.zaimanhua_time_minutes_ago, display.value.toInt())
        is RelativeTimeDisplay.HoursAgo -> stringResource(KMR.strings.zaimanhua_time_hours_ago, display.value.toInt())
        is RelativeTimeDisplay.DaysAgo -> stringResource(KMR.strings.zaimanhua_time_days_ago, display.value.toInt())
        is RelativeTimeDisplay.MonthsAgo -> stringResource(KMR.strings.zaimanhua_time_months_ago, display.value.toInt())
        is RelativeTimeDisplay.YearsAgo -> stringResource(KMR.strings.zaimanhua_time_years_ago, display.value.toInt())
    }
}
