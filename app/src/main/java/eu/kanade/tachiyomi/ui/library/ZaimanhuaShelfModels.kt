package eu.kanade.tachiyomi.ui.library

import androidx.compose.runtime.Immutable
import tachiyomi.domain.category.model.Category

enum class ZaimanhuaShelfTab {
    Default,
    Updated,
    Category,
    Title,
}

@Immutable
data class LibraryFolder(
    val key: String,
    val name: String,
    val items: List<LibraryItem>,
    val category: Category? = null,
)

enum class ZaimanhuaUpdateBucket {
    LAST_WEEK,
    LAST_MONTH,
    LAST_THREE_MONTHS,
    LAST_HALF_YEAR,
    LAST_YEAR,
    EARLIER,
    UNKNOWN,
}

@Immutable
data class LibraryUpdateSection(
    val bucket: ZaimanhuaUpdateBucket,
    val items: List<LibraryItem>,
)
