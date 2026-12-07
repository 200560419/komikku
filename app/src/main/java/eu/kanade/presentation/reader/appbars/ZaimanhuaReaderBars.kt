package eu.kanade.presentation.reader.appbars

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.roundToInt

@Composable
internal fun ZaimanhuaReaderTopBar(
    mangaTitle: String?,
    chapterTitle: String?,
    navigateUp: () -> Unit,
    onClickTopAppBar: () -> Unit,
    bookmarked: Boolean,
    onToggleBookmarked: () -> Unit,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant
    val titleText = remember(mangaTitle, chapterTitle, subtitleColor) {
        buildAnnotatedString {
            val chapter = chapterTitle?.takeIf { it.isNotBlank() }
            val manga = mangaTitle?.takeIf { it.isNotBlank() }
            when {
                chapter != null && manga != null -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                        append(chapter)
                    }
                    withStyle(
                        SpanStyle(
                            color = subtitleColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    ) {
                        append(" · ")
                        append(manga)
                    }
                }
                chapter != null -> append(chapter)
                manga != null -> append(manga)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .clickable(onClick = onClickTopAppBar),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.statusBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .height(44.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = navigateUp,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(MR.strings.action_bar_up_description),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }

            Text(
                text = titleText,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
            )

            IconButton(
                onClick = onToggleBookmarked,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = if (bookmarked) {
                        Icons.Outlined.Bookmark
                    } else {
                        Icons.Outlined.BookmarkBorder
                    },
                    contentDescription = stringResource(
                        if (bookmarked) {
                            MR.strings.action_remove_bookmark
                        } else {
                            MR.strings.action_bookmark
                        },
                    ),
                    tint = if (bookmarked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        )
    }
}

@Composable
internal fun ZaimanhuaReaderBottomPanel(
    isRtl: Boolean,
    onNextChapter: () -> Unit,
    enabledNext: Boolean,
    onPreviousChapter: () -> Unit,
    enabledPrevious: Boolean,
    currentPage: Int,
    currentPageText: String,
    totalPages: Int,
    onPageIndexChange: (Int) -> Unit,
    onClickChapterList: () -> Unit,
    onClickWebView: (() -> Unit)?,
    readingMode: ReadingMode,
    onClickReadingMode: () -> Unit,
    onClickSettings: () -> Unit,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .pointerInput(Unit) {}
            .windowInsetsPadding(
                WindowInsets.navigationBars.union(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal),
                ),
            ),
    ) {
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        )

        if (totalPages > 0) {
            val displayPage = currentPageText.ifEmpty { currentPage.coerceAtLeast(0).toString() }
            val pageText = "$displayPage / $totalPages"
            val placeholderText = "$totalPages / $totalPages"
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (totalPages > 1) {
                        ZaimanhuaThinPageSlider(
                            currentPage = currentPage,
                            totalPages = totalPages,
                            isRtl = isRtl,
                            onPageIndexChange = onPageIndexChange,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(contentAlignment = Alignment.CenterEnd) {
                        Text(
                            text = placeholderText,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Transparent,
                            maxLines = 1,
                        )
                        Text(
                            text = pageText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        val activeTint = MaterialTheme.colorScheme.onSurface
        val disabledTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        val leftChapterEnabled = if (isRtl) enabledNext else enabledPrevious
        val rightChapterEnabled = if (isRtl) enabledPrevious else enabledNext

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    enabled = leftChapterEnabled,
                    onClick = if (isRtl) onNextChapter else onPreviousChapter,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SkipPrevious,
                        contentDescription = stringResource(
                            if (isRtl) MR.strings.action_next_chapter else MR.strings.action_previous_chapter,
                        ),
                        tint = if (leftChapterEnabled) activeTint else disabledTint,
                        modifier = Modifier.size(22.dp),
                    )
                }

                IconButton(
                    onClick = onClickChapterList,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatListNumbered,
                        contentDescription = stringResource(MR.strings.chapters),
                        tint = activeTint,
                        modifier = Modifier.size(22.dp),
                    )
                }

                if (onClickWebView != null) {
                    IconButton(
                        onClick = onClickWebView,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = stringResource(MR.strings.action_open_in_web_view),
                            tint = activeTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                } else {
                    IconButton(
                        onClick = onClickReadingMode,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            painter = painterResource(readingMode.iconRes),
                            contentDescription = stringResource(MR.strings.viewer),
                            tint = activeTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onClickSettings,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(MR.strings.action_settings),
                        tint = activeTint,
                        modifier = Modifier.size(22.dp),
                    )
                }

                IconButton(
                    enabled = rightChapterEnabled,
                    onClick = if (isRtl) onPreviousChapter else onNextChapter,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SkipNext,
                        contentDescription = stringResource(
                            if (isRtl) MR.strings.action_previous_chapter else MR.strings.action_next_chapter,
                        ),
                        tint = if (rightChapterEnabled) activeTint else disabledTint,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ZaimanhuaThinPageSlider(
    currentPage: Int,
    totalPages: Int,
    isRtl: Boolean,
    onPageIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thumbRadiusDp = 6.5.dp
    val thumbRadiusPx = with(density) { thumbRadiusDp.toPx() }
    val activeThumbRadiusPx = with(density) { 7.5.dp.toPx() }
    val trackHeightPx = with(density) { 3.5.dp.toPx() }

    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)

    var sliderWidthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragVisualFraction by remember { mutableFloatStateOf(0f) }

    val latestCurrentPage by rememberUpdatedState(currentPage)
    val latestOnPageIndexChange by rememberUpdatedState(onPageIndexChange)

    val maxIndex = (totalPages - 1).coerceAtLeast(1)
    val logicalFraction = ((currentPage - 1).toFloat() / maxIndex).coerceIn(0f, 1f)
    val displayVisualFraction = when {
        isDragging -> dragVisualFraction
        isRtl -> 1f - logicalFraction
        else -> logicalFraction
    }

    fun xToPageAndVisualFraction(x: Float): Pair<Int, Float> {
        val usableWidth = (sliderWidthPx - 2f * thumbRadiusPx).coerceAtLeast(1f)
        val visualFraction = ((x - thumbRadiusPx) / usableWidth).coerceIn(0f, 1f)
        val targetLogicalFraction = if (isRtl) 1f - visualFraction else visualFraction
        val page = (1 + (targetLogicalFraction * maxIndex).roundToInt()).coerceIn(1, totalPages)
        return page to visualFraction
    }

    Box(
        modifier = modifier
            .height(38.dp)
            .onSizeChanged { sliderWidthPx = it.width.toFloat() }
            .pointerInput(totalPages, isRtl) {
                detectTapGestures { offset ->
                    val (page, _) = xToPageAndVisualFraction(offset.x)
                    if (page != latestCurrentPage) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnPageIndexChange(page - 1)
                    }
                }
            }
            .pointerInput(totalPages, isRtl) {
                var lastReportedPage = latestCurrentPage
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val (page, visualFraction) = xToPageAndVisualFraction(offset.x)
                        dragVisualFraction = visualFraction
                        lastReportedPage = latestCurrentPage
                        if (page != lastReportedPage) {
                            lastReportedPage = page
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnPageIndexChange(page - 1)
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val (page, visualFraction) = xToPageAndVisualFraction(change.position.x)
                        dragVisualFraction = visualFraction
                        if (page != lastReportedPage) {
                            lastReportedPage = page
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnPageIndexChange(page - 1)
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                    },
                    onDragCancel = {
                        isDragging = false
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val trackStart = thumbRadiusPx
            val trackEnd = (size.width - thumbRadiusPx).coerceAtLeast(trackStart)
            val usableWidth = (trackEnd - trackStart).coerceAtLeast(0f)
            val trackTop = centerY - trackHeightPx / 2f
            val cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)

            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(trackStart, trackTop),
                size = Size(usableWidth, trackHeightPx),
                cornerRadius = cornerRadius,
            )

            val thumbX = trackStart + displayVisualFraction * usableWidth
            val activeStart = if (isRtl) thumbX else trackStart
            val activeEnd = if (isRtl) trackEnd else thumbX
            val activeWidth = (activeEnd - activeStart).coerceAtLeast(0f)
            if (activeWidth > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(activeStart, trackTop),
                    size = Size(activeWidth, trackHeightPx),
                    cornerRadius = cornerRadius,
                )
            }

            drawCircle(
                color = activeColor,
                radius = if (isDragging) activeThumbRadiusPx else thumbRadiusPx,
                center = Offset(thumbX, centerY),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ZaimanhuaReaderBarsPreview() {
    TachiyomiPreviewTheme {
        var currentPage by remember { mutableIntStateOf(10) }
        Surface {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                ZaimanhuaReaderTopBar(
                    mangaTitle = "我的未婚妻是京美人",
                    chapterTitle = "1话",
                    navigateUp = {},
                    onClickTopAppBar = {},
                    bookmarked = false,
                    onToggleBookmarked = {},
                    backgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                )
                ZaimanhuaReaderBottomPanel(
                    isRtl = false,
                    onNextChapter = {},
                    enabledNext = true,
                    onPreviousChapter = {},
                    enabledPrevious = false,
                    currentPage = currentPage,
                    currentPageText = currentPage.toString(),
                    totalPages = 46,
                    onPageIndexChange = { currentPage = it + 1 },
                    onClickChapterList = {},
                    onClickWebView = {},
                    readingMode = ReadingMode.DEFAULT,
                    onClickReadingMode = {},
                    onClickSettings = {},
                    backgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                )
            }
        }
    }
}
