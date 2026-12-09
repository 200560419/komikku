package eu.kanade.presentation.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.request.ImageRequest
import coil3.request.allowRgb565
import coil3.size.Precision
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.tachiyomi.ui.library.LibraryFolder
import eu.kanade.tachiyomi.ui.library.LibraryItem
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus
import kotlin.math.roundToInt
import tachiyomi.domain.manga.model.MangaCover as DomainMangaCover

@Composable
internal fun LibraryFolderGrid(
    folders: List<LibraryFolder>,
    contentPadding: PaddingValues,
    onFolderClick: (LibraryFolder) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding + PaddingValues(horizontal = 10.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(
            items = folders,
            key = { it.key },
            contentType = { "library_folder_item" },
        ) { folder ->
            LibraryFolderCard(
                folder = folder,
                onClick = { onFolderClick(folder) },
            )
        }
    }
}

@Composable
private fun LibraryFolderCard(
    folder: LibraryFolder,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StackedFolderCovers(
            items = folder.items.take(3),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = folder.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = stringResource(KMR.strings.zaimanhua_folder_count, folder.items.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StackedFolderCovers(
    items: List<LibraryItem>,
    modifier: Modifier = Modifier,
) {
    val coverShape = RoundedCornerShape(6.dp)
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(0.84f)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val density = LocalDensity.current
        val sideCoverWidthPx = with(density) { (maxWidth * 0.58f).roundToPx().coerceAtLeast(1) }
        val sideCoverHeightPx = (sideCoverWidthPx / MangaCover.Book.ratio).roundToInt().coerceAtLeast(1)
        val centerCoverWidthPx = with(density) { (maxWidth * 0.72f).roundToPx().coerceAtLeast(1) }
        val centerCoverHeightPx = (centerCoverWidthPx / MangaCover.Book.ratio).roundToInt().coerceAtLeast(1)

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(MangaCover.Book.ratio)
                    .clip(coverShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(32.dp),
                )
            }
        } else {
            // Left background cover (2nd item)
            items.getOrNull(1)?.let { secondItem ->
                val secondCoverRequest = rememberShelfCoverRequest(
                    cover = secondItem.libraryManga.manga.asMangaCover(),
                    widthPx = sideCoverWidthPx,
                    heightPx = sideCoverHeightPx,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.58f)
                        .align(Alignment.BottomStart)
                        .padding(bottom = 2.dp)
                        .zIndex(0f)
                        .graphicsLayer {
                            rotationZ = -6f
                            alpha = 0.85f
                        }
                        .clip(coverShape),
                ) {
                    MangaCover.Book(
                        data = secondCoverRequest,
                        modifier = Modifier.fillMaxWidth(),
                        shape = coverShape,
                        size = MangaCover.Size.Medium,
                    )
                }
            }

            // Right background cover (3rd item)
            items.getOrNull(2)?.let { thirdItem ->
                val thirdCoverRequest = rememberShelfCoverRequest(
                    cover = thirdItem.libraryManga.manga.asMangaCover(),
                    widthPx = sideCoverWidthPx,
                    heightPx = sideCoverHeightPx,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.58f)
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 2.dp)
                        .zIndex(1f)
                        .graphicsLayer {
                            rotationZ = 6f
                            alpha = 0.85f
                        }
                        .clip(coverShape),
                ) {
                    MangaCover.Book(
                        data = thirdCoverRequest,
                        modifier = Modifier.fillMaxWidth(),
                        shape = coverShape,
                        size = MangaCover.Size.Medium,
                    )
                }
            }

            // Center foreground cover (1st item)
            val centerCoverRequest = rememberShelfCoverRequest(
                cover = items[0].libraryManga.manga.asMangaCover(),
                widthPx = centerCoverWidthPx,
                heightPx = centerCoverHeightPx,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .align(Alignment.BottomCenter)
                    .zIndex(2f)
                    .shadow(elevation = 6.dp, shape = coverShape)
                    .clip(coverShape)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = coverShape,
                    ),
            ) {
                MangaCover.Book(
                    data = centerCoverRequest,
                    modifier = Modifier.fillMaxWidth(),
                    shape = coverShape,
                    size = MangaCover.Size.Medium,
                )
            }
        }
    }
}

@Composable
private fun rememberShelfCoverRequest(
    cover: DomainMangaCover,
    widthPx: Int,
    heightPx: Int,
): ImageRequest {
    val appContext = LocalContext.current.applicationContext
    return remember(appContext, cover, widthPx, heightPx) {
        ImageRequest.Builder(appContext)
            .data(cover)
            .size(widthPx, heightPx)
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .build()
    }
}
