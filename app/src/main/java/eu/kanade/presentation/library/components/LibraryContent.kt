package eu.kanade.presentation.library.components

// KMK-ZAIMANHUA-SHELF -->
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
// KMK-ZAIMANHUA-SHELF <--
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
// KMK-ZAIMANHUA-SHELF -->
import androidx.compose.runtime.mutableIntStateOf
// KMK-ZAIMANHUA-SHELF <--
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
// KMK-ZAIMANHUA-SHELF -->
import androidx.compose.ui.platform.LocalConfiguration
// KMK-ZAIMANHUA-SHELF <--
import androidx.compose.ui.platform.LocalLayoutDirection
import eu.kanade.core.preference.PreferenceMutableState
// KMK-ZAIMANHUA-SHELF -->
import eu.kanade.tachiyomi.ui.library.LibraryFolder
// KMK-ZAIMANHUA-SHELF <--
import eu.kanade.tachiyomi.ui.library.LibraryItem
// KMK-ZAIMANHUA-SHELF -->
import eu.kanade.tachiyomi.ui.library.LibraryScreenModel
import eu.kanade.tachiyomi.ui.library.ZaimanhuaShelfTab
// KMK-ZAIMANHUA-SHELF <--
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.presentation.core.components.material.PullRefresh
import kotlin.time.Duration.Companion.seconds

@Composable
fun LibraryContent(
    categories: List<Category>,
    // KMK -->
    activeCategoryIndex: Int,
    // KMK <--
    searchQuery: String?,
    selection: Set<Long>,
    contentPadding: PaddingValues,
    currentPage: Int,
    hasActiveFilters: Boolean,
    showPageTabs: Boolean,
    onChangeCurrentPage: (Int) -> Unit,
    onClickManga: (Long) -> Unit,
    onContinueReadingClicked: ((LibraryManga) -> Unit)?,
    onToggleSelection: (Category, LibraryManga) -> Unit,
    onToggleRangeSelection: (Category, LibraryManga) -> Unit,
    onRefresh: () -> Boolean,
    onGlobalSearchClicked: () -> Unit,
    getItemCountForCategory: (Category) -> Int?,
    getDisplayMode: (Int) -> PreferenceMutableState<LibraryDisplayMode>,
    getColumnsForOrientation: (Boolean) -> PreferenceMutableState<Int>,
    getItemsForCategory: (Category) -> List<LibraryItem>,
    // KMK-ZAIMANHUA-SHELF -->
    zaimanhuaShelfMode: Boolean = false,
    zaimanhuaTab: ZaimanhuaShelfTab = ZaimanhuaShelfTab.Default,
    zaimanhuaData: LibraryScreenModel.ZaimanhuaShelfData = LibraryScreenModel.ZaimanhuaShelfData(),
    zaimanhuaSelectedFolder: LibraryFolder? = null,
    onSelectZaimanhuaTab: (ZaimanhuaShelfTab) -> Unit = {},
    onOpenZaimanhuaFolder: (LibraryFolder) -> Unit = {},
    onCloseZaimanhuaFolder: () -> Unit = {},
    // KMK-ZAIMANHUA-SHELF <--
) {
    Column(
        modifier = Modifier.padding(
            top = contentPadding.calculateTopPadding(),
            start = contentPadding.calculateStartPadding(LocalLayoutDirection.current),
            end = contentPadding.calculateEndPadding(LocalLayoutDirection.current),
        ),
    ) {
        // KMK-ZAIMANHUA-SHELF -->
        val scope = rememberCoroutineScope()
        if (zaimanhuaShelfMode && searchQuery.isNullOrEmpty()) {
            var isZaimanhuaRefreshing by remember(zaimanhuaTab, zaimanhuaSelectedFolder?.key) { mutableStateOf(false) }
            val activeFolder = zaimanhuaSelectedFolder
            if (activeFolder != null) {
                BackHandler(enabled = selection.isEmpty()) {
                    onCloseZaimanhuaFolder()
                }
                ZaimanhuaFolderHeader(
                    folderName = activeFolder.name,
                    itemCount = activeFolder.items.size,
                    onBackClick = onCloseZaimanhuaFolder,
                )
            } else {
                ZaimanhuaShelfTabBar(
                    selectedTab = zaimanhuaTab,
                    onSelectTab = onSelectZaimanhuaTab,
                )
            }

            PullRefresh(
                refreshing = isZaimanhuaRefreshing,
                enabled = selection.isEmpty(),
                onRefresh = {
                    val started = onRefresh()
                    if (!started) return@PullRefresh
                    scope.launch {
                        isZaimanhuaRefreshing = true
                        delay(1.seconds)
                        isZaimanhuaRefreshing = false
                    }
                },
            ) {
                val bottomContentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding())
                val rootCategory = remember {
                    Category(
                        id = 0L,
                        name = "",
                        order = 0L,
                        flags = 0L,
                        hidden = false,
                    )
                }
                if (activeFolder == null && (zaimanhuaTab == ZaimanhuaShelfTab.Category || zaimanhuaTab == ZaimanhuaShelfTab.Title)) {
                    val folders = if (zaimanhuaTab == ZaimanhuaShelfTab.Category) {
                        zaimanhuaData.categoryFolders
                    } else {
                        zaimanhuaData.titleFolders
                    }
                    LibraryFolderGrid(
                        folders = folders,
                        contentPadding = bottomContentPadding,
                        onFolderClick = onOpenZaimanhuaFolder,
                    )
                } else if (activeFolder == null && zaimanhuaTab == ZaimanhuaShelfTab.Updated) {
                    LibraryUpdatedGrid(
                        sections = zaimanhuaData.updatedSections,
                        contentPadding = bottomContentPadding,
                        hasActiveFilters = hasActiveFilters,
                        selection = selection,
                        searchQuery = searchQuery,
                        onGlobalSearchClicked = onGlobalSearchClicked,
                        onClickManga = { manga ->
                            if (selection.isNotEmpty()) {
                                onToggleSelection(rootCategory, manga)
                            } else {
                                onClickManga(manga.manga.id)
                            }
                        },
                        onLongClickManga = { manga ->
                            onToggleRangeSelection(rootCategory, manga)
                        },
                        onClickContinueReading = onContinueReadingClicked,
                    )
                } else {
                    val displayMode by getDisplayMode(0)
                    val columns by if (displayMode != LibraryDisplayMode.List) {
                        val configuration = LocalConfiguration.current
                        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                        remember(isLandscape) { getColumnsForOrientation(isLandscape) }
                    } else {
                        remember { mutableIntStateOf(0) }
                    }
                    val items = activeFolder?.items ?: zaimanhuaData.defaultItems
                    val targetCategory = activeFolder?.category ?: rootCategory
                    LibraryMangaItemsContent(
                        items = items,
                        displayMode = displayMode,
                        columns = columns,
                        contentPadding = bottomContentPadding,
                        hasActiveFilters = hasActiveFilters,
                        selection = selection,
                        searchQuery = searchQuery,
                        onGlobalSearchClicked = onGlobalSearchClicked,
                        onClickManga = { manga ->
                            if (selection.isNotEmpty()) {
                                onToggleSelection(targetCategory, manga)
                            } else {
                                onClickManga(manga.manga.id)
                            }
                        },
                        onLongClickManga = { manga ->
                            onToggleRangeSelection(targetCategory, manga)
                        },
                        onClickContinueReading = onContinueReadingClicked,
                    )
                }
            }
        } else {
            val pagerState = rememberPagerState(currentPage) { categories.size }

            var isRefreshing by remember(pagerState.currentPage) { mutableStateOf(false) }

            if (showPageTabs && categories.isNotEmpty() && (categories.size > 1 || !categories.first().isSystemCategory)) {
                LaunchedEffect(categories) {
                    // KMK -->
                    val targetPage = when {
                        categories.isEmpty() -> 0
                        activeCategoryIndex != pagerState.currentPage -> activeCategoryIndex.coerceAtMost(categories.size - 1)
                        pagerState.currentPage >= categories.size -> categories.size - 1
                        else -> pagerState.currentPage
                    }
                    if (targetPage != pagerState.currentPage) {
                        pagerState.scrollToPage(targetPage)
                    }
                    // KMK <--
                }
                LibraryTabs(
                    categories = categories,
                    pagerState = pagerState,
                    getItemCountForCategory = getItemCountForCategory,
                    onTabItemClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(it)
                        }
                    },
                )
            }

            PullRefresh(
                refreshing = isRefreshing,
                enabled = selection.isEmpty(),
                onRefresh = {
                    val started = onRefresh()
                    if (!started) return@PullRefresh
                    scope.launch {
                        // Fake refresh status but hide it after a second as it's a long running task
                        isRefreshing = true
                        delay(1.seconds)
                        isRefreshing = false
                    }
                },
            ) {
                LibraryPager(
                    state = pagerState,
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                    hasActiveFilters = hasActiveFilters,
                    selection = selection,
                    searchQuery = searchQuery,
                    onGlobalSearchClicked = onGlobalSearchClicked,
                    getCategoryForPage = { page -> categories[page] },
                    getDisplayMode = getDisplayMode,
                    getColumnsForOrientation = getColumnsForOrientation,
                    getItemsForCategory = getItemsForCategory,
                    onClickManga = { category, manga ->
                        if (selection.isNotEmpty()) {
                            onToggleSelection(category, manga)
                        } else {
                            onClickManga(manga.manga.id)
                        }
                    },
                    onLongClickManga = onToggleRangeSelection,
                    onClickContinueReading = onContinueReadingClicked,
                )
            }

            LaunchedEffect(pagerState.currentPage) {
                onChangeCurrentPage(pagerState.currentPage)
            }
        }
        // KMK-ZAIMANHUA-SHELF <--
    }
}
