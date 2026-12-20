package eu.kanade.presentation.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.manga.components.ChapterDownloadAction
import eu.kanade.presentation.manga.components.MangaChapterListItem
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.reader.chapter.ReaderChapterItem
import eu.kanade.tachiyomi.ui.reader.setting.ReaderSettingsScreenModel
import eu.kanade.tachiyomi.util.lang.toRelativeString
import exh.metadata.MetadataUtil
import exh.source.isEhBasedManga
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.source.local.isLocal
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun ChapterListDialog(
    onDismissRequest: () -> Unit,
    screenModel: ReaderSettingsScreenModel,
    chapters: ImmutableList<ReaderChapterItem>,
    onClickChapter: (Chapter) -> Unit,
    onBookmark: (Chapter) -> Unit,
    dateRelativeTime: Boolean,
    // KMK -->
    onDownloadAction: ((Chapter, ChapterDownloadAction) -> Unit)? = null,
    // KMK <--
) {
    val manga by screenModel.mangaFlow.collectAsState()
    val context = LocalContext.current
    var isReversed by remember { mutableStateOf(false) }
    var hasToggledSort by remember { mutableStateOf(false) }
    val displayedChapters = remember(chapters, isReversed) {
        if (isReversed) {
            chapters.asReversed()
        } else {
            chapters
        }
    }
    val state = rememberLazyListState(displayedChapters.indexOfFirst { it.isCurrent }.coerceAtLeast(0))
    LaunchedEffect(isReversed) {
        if (!hasToggledSort || displayedChapters.isEmpty()) return@LaunchedEffect
        val targetIndex = if (isReversed) {
            0
        } else {
            displayedChapters.indexOfFirst { it.isCurrent }.coerceAtLeast(0)
        }
        state.scrollToItem(targetIndex)
    }
    val downloadManager: DownloadManager = remember { Injekt.get() }
    val downloadQueueState by downloadManager.queueState.collectAsState()

    AdaptiveSheet(
        onDismissRequest = onDismissRequest,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(MR.strings.chapters),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            hasToggledSort = true
                            isReversed = !isReversed
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isReversed) {
                            Icons.Outlined.ArrowDownward
                        } else {
                            Icons.Outlined.ArrowUpward
                        },
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            if (isReversed) {
                                KMR.strings.reader_chapter_list_sort_desc
                            } else {
                                KMR.strings.reader_chapter_list_sort_asc
                            },
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            HorizontalDivider()
            LazyColumn(
                state = state,
                modifier = Modifier.heightIn(min = 200.dp, max = 500.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
            ) {
                items(
                    items = displayedChapters,
                    key = { "chapter-list-${it.chapter.id}" },
                ) { chapterItem ->
                    val activeDownload = downloadQueueState.find { it.chapter.id == chapterItem.chapter.id }
                    val progress = activeDownload?.let {
                        downloadManager.progressFlow()
                            .filter { it.chapter.id == chapterItem.chapter.id }
                            .map { it.progress }
                            .collectAsState(0).value
                    } ?: 0
                    val downloaded = if (chapterItem.manga.isLocal()) {
                        true
                    } else {
                        downloadManager.isChapterDownloaded(
                            chapterItem.chapter.name,
                            chapterItem.chapter.scanlator,
                            chapterItem.chapter.url,
                            chapterItem.manga.ogTitle,
                            chapterItem.manga.source,
                        )
                    }
                    val downloadState = when {
                        activeDownload != null -> activeDownload.status
                        downloaded -> Download.State.DOWNLOADED
                        else -> Download.State.NOT_DOWNLOADED
                    }
                    MangaChapterListItem(
                        title = chapterItem.chapter.name,
                        date = chapterItem.chapter.dateUpload
                            .takeIf { it > 0L }
                            ?.let {
                                // SY -->
                                if (manga?.isEhBasedManga() == true) {
                                    MetadataUtil.EX_DATE_FORMAT
                                        .format(
                                            ZonedDateTime.ofInstant(
                                                Instant.ofEpochMilli(it),
                                                ZoneId.systemDefault(),
                                            ),
                                        )
                                } else {
                                    LocalDate.ofInstant(
                                        Instant.ofEpochMilli(it),
                                        ZoneId.systemDefault(),
                                    ).toRelativeString(context, dateRelativeTime, chapterItem.dateFormat)
                                }
                                // SY <--
                            },
                        readProgress = null,
                        scanlator = chapterItem.chapter.scanlator,
                        sourceName = null,
                        read = chapterItem.chapter.read,
                        bookmark = chapterItem.chapter.bookmark,
                        selected = chapterItem.isCurrent,
                        // KMK -->
                        downloadIndicatorEnabled = onDownloadAction != null,
                        // KMK <--
                        downloadStateProvider = { downloadState },
                        downloadProgressProvider = { progress },
                        chapterSwipeStartAction = LibraryPreferences.ChapterSwipeAction.ToggleBookmark,
                        chapterSwipeEndAction = LibraryPreferences.ChapterSwipeAction.ToggleBookmark,
                        onLongClick = { /*TODO*/ },
                        onClick = { onClickChapter(chapterItem.chapter) },
                        // KMK -->
                        onDownloadClick = if (onDownloadAction != null) {
                            { action -> onDownloadAction(chapterItem.chapter, action) }
                        } else {
                            null
                        },
                        // KMK <--
                        onChapterSwipe = {
                            onBookmark(chapterItem.chapter)
                        },
                    )
                }
            }
        }
    }
}
