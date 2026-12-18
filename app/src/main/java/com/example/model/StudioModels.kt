package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.HighlightMint
import com.example.ui.theme.HighlightPink
import com.example.ui.theme.HighlightYellow
import com.example.ui.theme.NoteBlush
import com.example.ui.theme.NoteButter
import com.example.ui.theme.NoteLavender

enum class StudioTab(val label: String) {
    STATUSES("Statuses"),
    PDF("PDF Editor"),
    STUDIO("Image Studio"),
}

enum class StatusFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    SAVED("Saved"),
}

enum class MediaKind {
    PHOTO,
    VIDEO,
}

enum class StatusSource {
    SAMPLE,
    SAF_TREE,
    IMPORTED_PICKER,
}

@Immutable
data class StatusItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: MediaKind,
    @DrawableRes val drawableRes: Int? = null,
    val uriString: String? = null,
    val mimeType: String = if (kind == MediaKind.VIDEO) "video/mp4" else "image/jpeg",
    val fileSizeBytes: Long = 0L,
    val lastModifiedMs: Long = 0L,
    val durationLabel: String? = null,
    val isSaved: Boolean = false,
    val isFavorite: Boolean = false,
    val showPlayBadge: Boolean = true,
    val source: StatusSource = StatusSource.SAMPLE,
)

@Immutable
data class StatusFolderGrant(
    val uriString: String,
    val displayLabel: String,
)

// PDF Reader & Editor Models
enum class PdfTool {
    PEN,
    HIGHLIGHTER,
    TEXT,
    STAMP,
    NONE,
}

@Immutable
data class RecentPdfEntry(
    val uriString: String,
    val fileName: String,
    val lastOpenedMs: Long,
)

@Immutable
data class NormPoint(
    val x: Float,
    val y: Float,
)

@Immutable
data class InkStroke(
    val id: String,
    val points: List<NormPoint>,
    val colorValue: Long,
    val strokeWidthNorm: Float,
    val isHighlighter: Boolean = false,
)

@Immutable
data class StickyNote(
    val id: String,
    val x: Float,
    val y: Float,
    val text: String,
    val backgroundColor: Color,
    val hasTape: Boolean = false,
    val hasArrowFromAbove: Boolean = false,
    val rotationDeg: Float = 0f,
    val isPlainText: Boolean = false,
)

enum class StampType(val label: String) {
    HEART("Heart"),
    STAR("Star"),
    CHECK("Check"),
    SPARKLE("Sparkle"),
}

@Immutable
data class PdfStamp(
    val id: String,
    val x: Float,
    val y: Float,
    val type: StampType,
    val colorValue: Long,
)

@Immutable
data class DocParagraphLine(
    val yNorm: Float,
    val widthFrac: Float,
    val xStartFrac: Float = 0.09f,
    val heightNorm: Float = 0.011f,
    val isHeading: Boolean = false,
    val highlightColor: Color? = null,
    val highlightStartFrac: Float = 0.09f,
    val highlightWidthFrac: Float = 0f,
    val highlightOffsetY: Float = 0.002f,
)

@Immutable
data class PdfPageData(
    val pageNumber: Int,
    val searchKeywords: String,
    val headerLabel: String,
    val lines: List<DocParagraphLine> = emptyList(),
    val strokes: List<InkStroke> = emptyList(),
    val stickyNotes: List<StickyNote> = emptyList(),
    val stamps: List<PdfStamp> = emptyList(),
    val isBookmarked: Boolean = false,
    val hasFoldedCorner: Boolean = false,
    val hasSignature: Boolean = false,
    val isRealPdfPage: Boolean = false,
    val realPdfPageIndex: Int = -1,
)

@Immutable
data class PdfDocumentState(
    val id: String,
    val fileName: String,
    val uriString: String? = null,
    val internalFilePath: String? = null,
    val pages: List<PdfPageData> = emptyList(),
    val currentPageIndex: Int = 2,
    val activeTool: PdfTool = PdfTool.PEN,
    val penColorValue: Long = 0xFF5C4B49,
    val penWidthNorm: Float = 0.008f,
    val highlighterColorValue: Long = 0x99F8E68C,
    val highlighterWidthNorm: Float = 0.044f,
    val activeStampType: StampType = StampType.HEART,
    val selectedNoteId: String? = null,
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val searchMatchPageIndices: List<Int> = emptyList(),
    val activeSearchMatchIdx: Int = 0,
    val recentPdfs: List<RecentPdfEntry> = emptyList(),
    // Per-page undo/redo stacks (keyed by page index)
    val pageUndoStacks: Map<Int, List<PdfPageData>> = emptyMap(),
    val pageRedoStacks: Map<Int, List<PdfPageData>> = emptyMap(),
    val isBusy: Boolean = false,
) {
    val currentPage: PdfPageData?
        get() = pages.getOrNull(currentPageIndex)

    val canUndoCurrentPage: Boolean
        get() = pageUndoStacks[currentPageIndex].orEmpty().isNotEmpty()

    val canRedoCurrentPage: Boolean
        get() = pageRedoStacks[currentPageIndex].orEmpty().isNotEmpty()
}

// Image Studio Models (Non-Destructive Layer Stack)
enum class StudioTool(val label: String) {
    CROP("Crop"),
    FILTERS("Filters"),
    STICKERS("Stickers"),
    TEXT("Text"),
    DOODLE("Doodle Brush"),
}

enum class CropRatio(val label: String, val ratio: Float?) {
    FREE("Free", null),
    SQUARE("1:1", 1f),
    FOUR_FIVE("4:5", 4f / 5f),
    THREE_FOUR("3:4", 3f / 4f),
    SIXTEEN_NINE("16:9", 16f / 9f),
}

enum class PhotoFilter(val label: String) {
    CREAMY("Creamy"),
    WARM_BLUSH("Warm Blush"),
    MATCHA("Matcha"),
    VINTAGE_PEACH("Vintage Peach"),
    ORIGINAL("Original"),
    SOFT_FILM("Soft Film"),
}

fun PhotoFilter.toColorMatrixArray(): FloatArray = when (this) {
    PhotoFilter.ORIGINAL -> floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilter.CREAMY -> floatArrayOf(
        1.03f, 0.03f, 0.01f, 0f, 10f,
        0.02f, 1.00f, 0.02f, 0f, 8f,
        0.01f, 0.02f, 0.94f, 0f, 6f,
        0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilter.WARM_BLUSH -> floatArrayOf(
        1.10f, 0.04f, 0.02f, 0f, 12f,
        0.01f, 0.96f, 0.02f, 0f, 2f,
        0.02f, 0.02f, 0.98f, 0f, 8f,
        0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilter.MATCHA -> floatArrayOf(
        0.92f, 0.05f, 0.01f, 0f, 4f,
        0.04f, 1.06f, 0.03f, 0f, 10f,
        0.02f, 0.06f, 0.90f, 0f, 2f,
        0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilter.VINTAGE_PEACH -> floatArrayOf(
        1.14f, 0.08f, 0.00f, 0f, 14f,
        0.05f, 0.98f, 0.02f, 0f, 6f,
        0.02f, 0.04f, 0.84f, 0f, 2f,
        0f, 0f, 0f, 1f, 0f,
    )
    PhotoFilter.SOFT_FILM -> floatArrayOf(
        0.96f, 0.04f, 0.04f, 0f, 16f,
        0.04f, 0.95f, 0.04f, 0f, 14f,
        0.04f, 0.05f, 0.96f, 0f, 18f,
        0f, 0f, 0f, 1f, 0f,
    )
}

enum class StickerKind(val label: String) {
    SMILE_STAR("Star"),
    SWEET_DAY("Sweet Day"),
    DAISY("Daisy"),
    HEART_PINK("Pink Heart"),
    HEART_MINT("Mint Heart"),
    SQUIGGLE("Squiggle"),
    SPARKLE("Sparkle"),
    RIBBON("Ribbon"),
    CLOUD("Cloud"),
    TEXT_LABEL("Text"),
}

@Immutable
data class CanvasSticker(
    val id: String,
    val kind: StickerKind,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val customText: String? = null,
    val colorValue: Long = 0xFFF5A7B3,
)

@Immutable
data class TextLayer(
    val id: String,
    val text: String,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val colorValue: Long = 0xFFE996A5,
    val hasPillBackground: Boolean = true,
    val isHandwritten: Boolean = false,
)

@Immutable
data class EditorSnapshot(
    val filter: PhotoFilter,
    val cropRatio: CropRatio,
    val rotationDegrees: Float,
    val stickers: List<CanvasSticker>,
    val textLayers: List<TextLayer>,
    val strokes: List<InkStroke>,
)

@Immutable
data class ImageEditorState(
    @DrawableRes val sourceDrawableRes: Int? = null,
    val sourceUriString: String? = null,
    val activeTool: StudioTool = StudioTool.FILTERS,
    val filter: PhotoFilter = PhotoFilter.WARM_BLUSH,
    val cropRatio: CropRatio = CropRatio.SQUARE,
    val rotationDegrees: Float = 0f,
    val stickers: List<CanvasSticker> = emptyList(),
    val textLayers: List<TextLayer> = emptyList(),
    val strokes: List<InkStroke> = emptyList(),
    val selectedStickerId: String? = null,
    val selectedTextLayerId: String? = null,
    val brushColorValue: Long = 0xFFFFFFFF,
    val brushWidthNorm: Float = 0.014f,
    val undoStack: List<EditorSnapshot> = emptyList(),
    val redoStack: List<EditorSnapshot> = emptyList(),
    val isProcessing: Boolean = false,
)

val PastelHighlighterSwatches = listOf(
    HighlightYellow,
    HighlightPink,
    HighlightMint,
)

val PastelNoteSwatches = listOf(
    NoteLavender,
    NoteButter,
    NoteBlush,
)
