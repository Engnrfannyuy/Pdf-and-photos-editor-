package com.example.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.R
import com.example.model.CanvasSticker
import com.example.model.CropRatio
import com.example.model.DocParagraphLine
import com.example.model.ImageEditorState
import com.example.model.MediaKind
import com.example.model.PdfDocumentState
import com.example.model.PdfPageData
import com.example.model.PhotoFilter
import com.example.model.RecentPdfEntry
import com.example.model.StatusFolderGrant
import com.example.model.StatusItem
import com.example.model.StatusSource
import com.example.model.StickerKind
import com.example.model.StickyNote
import com.example.model.StudioTool
import com.example.ui.theme.HighlightMint
import com.example.ui.theme.HighlightPink
import com.example.ui.theme.HighlightYellow
import com.example.ui.theme.NoteBlush
import com.example.ui.theme.NoteButter
import com.example.ui.theme.NoteLavender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class StudioRepository(
    private val context: Context,
    val dataStore: StudioDataStore = StudioDataStore(context),
) {

    val recentPdfsFlow: Flow<List<RecentPdfEntry>> = dataStore.recentPdfsFlow
    val statusTreeUrisFlow: Flow<Set<String>> = dataStore.statusTreeUrisFlow

    suspend fun loadSavedIds(): Set<String> = dataStore.getSavedStatusIds()
    suspend fun saveSavedIds(ids: Set<String>) = dataStore.setSavedStatusIds(ids)

    suspend fun loadFavoriteIds(): Set<String> = dataStore.getFavoriteStatusIds()
    suspend fun saveFavoriteIds(ids: Set<String>) = dataStore.setFavoriteStatusIds(ids)

    suspend fun loadBookmarkedPages(): Set<Int> = dataStore.getBookmarkedPages()
    suspend fun saveBookmarkedPages(pages: Set<Int>) = dataStore.setBookmarkedPages(pages)

    suspend fun addGrantedFolderUri(uriString: String) = dataStore.addStatusTreeUri(uriString)
    suspend fun removeGrantedFolderUri(uriString: String) = dataStore.removeStatusTreeUri(uriString)
    suspend fun getGrantedFolderUris(): Set<String> = dataStore.getStatusTreeUris()

    suspend fun recordRecentPdf(uriString: String, fileName: String) {
        dataStore.recordRecentPdf(
            RecentPdfEntry(
                uriString = uriString,
                fileName = fileName,
                lastOpenedMs = System.currentTimeMillis(),
            ),
        )
    }

    fun describeGrantedFolders(uris: Set<String>): List<StatusFolderGrant> = uris.map { uriStr ->
        val decoded = Uri.decode(uriStr)
        val label = when {
            decoded.contains("w4b", ignoreCase = true) || decoded.contains("Business", ignoreCase = true) ->
                "WhatsApp Business .Statuses"
            decoded.contains("Statuses", ignoreCase = true) ->
                "WhatsApp .Statuses"
            else -> decoded.substringAfterLast(':').substringAfterLast('/').ifBlank { "Linked Folder" }
        }
        StatusFolderGrant(uriString = uriStr, displayLabel = label)
    }

    /**
     * Scans all SAF-granted `.Statuses` directories using DocumentFile on Dispatchers.IO.
     * Supports `.jpg`, `.jpeg`, `.png`, and `.mp4` files with zero broad storage permissions.
     */
    suspend fun scanSafStatuses(
        savedIds: Set<String>,
        favoriteIds: Set<String>,
    ): List<StatusItem> = withContext(Dispatchers.IO) {
        val grantedUris = dataStore.getStatusTreeUris()
        if (grantedUris.isEmpty()) return@withContext emptyList()

        val supportedExtensions = setOf("jpg", "jpeg", "png", "mp4")
        val collected = mutableListOf<StatusItem>()

        grantedUris.forEach { treeUriStr ->
            runCatching {
                val treeUri = Uri.parse(treeUriStr)
                val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@forEach
                val files = root.listFiles()
                files.forEach { doc ->
                    if (!doc.isFile) return@forEach
                    val name = doc.name ?: return@forEach
                    if (name.startsWith(".nomedia", ignoreCase = true)) return@forEach
                    val ext = name.substringAfterLast('.', "").lowercase()
                    if (ext !in supportedExtensions) return@forEach

                    val isVideo = ext == "mp4" || doc.type?.startsWith("video/") == true
                    val docUriStr = doc.uri.toString()
                    val stableId = "saf_${docUriStr.hashCode()}"
                    val cleanTitle = name.substringBeforeLast('.').take(28).ifBlank { if (isVideo) "Status Video" else "Status Photo" }

                    collected.add(
                        StatusItem(
                            id = stableId,
                            title = cleanTitle,
                            subtitle = if (isVideo) "WhatsApp Video Status" else "WhatsApp Photo Status",
                            kind = if (isVideo) MediaKind.VIDEO else MediaKind.PHOTO,
                            drawableRes = null,
                            uriString = docUriStr,
                            mimeType = doc.type ?: if (isVideo) "video/mp4" else "image/jpeg",
                            fileSizeBytes = doc.length(),
                            lastModifiedMs = doc.lastModified(),
                            isSaved = stableId in savedIds,
                            isFavorite = stableId in favoriteIds,
                            showPlayBadge = isVideo,
                            source = StatusSource.SAF_TREE,
                        ),
                    )
                }
            }
        }
        collected.sortedByDescending { it.lastModifiedMs }
    }

    suspend fun loadSampleStatuses(): List<StatusItem> {
        val saved = loadSavedIds()
        val favs = loadFavoriteIds()
        return sampleStatuses(saved, favs)
    }

    fun initialSampleStatusesSync(): List<StatusItem> = sampleStatuses(emptySet(), setOf("status_puppy"))

    private fun sampleStatuses(saved: Set<String>, favs: Set<String>): List<StatusItem> = listOf(
        StatusItem(
            id = "status_cafe",
            title = "Morning Cafe",
            subtitle = "Sunlit wood interior & plants",
            kind = MediaKind.VIDEO,
            drawableRes = R.drawable.img_status_cafe,
            mimeType = "image/jpeg",
            durationLabel = "0:12",
            isSaved = "status_cafe" in saved,
            isFavorite = "status_cafe" in favs,
            showPlayBadge = true,
            source = StatusSource.SAMPLE,
        ),
        StatusItem(
            id = "status_puppy",
            title = "Sleepy Puppy",
            subtitle = "Cozy knit blanket nap",
            kind = MediaKind.PHOTO,
            drawableRes = R.drawable.img_status_puppy,
            mimeType = "image/jpeg",
            isSaved = "status_puppy" in saved,
            isFavorite = "status_puppy" in favs,
            showPlayBadge = true,
            source = StatusSource.SAMPLE,
        ),
        StatusItem(
            id = "status_sunset",
            title = "Pastel Sunset",
            subtitle = "Soft pink & lavender clouds",
            kind = MediaKind.VIDEO,
            drawableRes = R.drawable.img_status_sunset,
            mimeType = "image/jpeg",
            durationLabel = "0:08",
            isSaved = "status_sunset" in saved,
            isFavorite = "status_sunset" in favs,
            showPlayBadge = true,
            source = StatusSource.SAMPLE,
        ),
        StatusItem(
            id = "status_latte",
            title = "Cream Latte",
            subtitle = "Fresh tulip pour coffee",
            kind = MediaKind.PHOTO,
            drawableRes = R.drawable.img_status_latte,
            mimeType = "image/jpeg",
            isSaved = "status_latte" in saved,
            isFavorite = "status_latte" in favs,
            showPlayBadge = true,
            source = StatusSource.SAMPLE,
        ),
        StatusItem(
            id = "status_kitten",
            title = "Sweet Kitten",
            subtitle = "Warm blush bedroom morning",
            kind = MediaKind.VIDEO,
            drawableRes = R.drawable.img_studio_kitten,
            mimeType = "image/jpeg",
            durationLabel = "0:15",
            isSaved = "status_kitten" in saved,
            isFavorite = "status_kitten" in favs,
            showPlayBadge = true,
            source = StatusSource.SAMPLE,
        ),
        StatusItem(
            id = "status_cafe_corner",
            title = "Coffee Corner",
            subtitle = "Warm minimalist table notes",
            kind = MediaKind.PHOTO,
            drawableRes = R.drawable.img_status_cafe,
            mimeType = "image/jpeg",
            isSaved = "status_cafe_corner" in saved,
            isFavorite = "status_cafe_corner" in favs,
            showPlayBadge = true,
            source = StatusSource.SAMPLE,
        ),
    )

    fun initialDesignNotesPdf(bookmarks: Set<Int> = setOf(3), recentPdfs: List<RecentPdfEntry> = emptyList()): PdfDocumentState {
        val pages = (1..12).map { pageNum ->
            when (pageNum) {
                3 -> PdfPageData(
                    pageNumber = 3,
                    searchKeywords = "design notes palette spacing badges typography color harmony layout pastel tone contrast",
                    headerLabel = "Color & Note System",
                    hasFoldedCorner = true,
                    hasSignature = true,
                    isBookmarked = 3 in bookmarks,
                    lines = listOf(
                        DocParagraphLine(yNorm = 0.085f, widthFrac = 0.36f, heightNorm = 0.014f, isHeading = true),
                        DocParagraphLine(
                            yNorm = 0.132f,
                            widthFrac = 0.56f,
                            highlightColor = HighlightYellow,
                            highlightStartFrac = 0.30f,
                            highlightWidthFrac = 0.32f,
                        ),
                        DocParagraphLine(
                            yNorm = 0.172f,
                            widthFrac = 0.44f,
                            highlightColor = HighlightYellow,
                            highlightStartFrac = 0.09f,
                            highlightWidthFrac = 0.31f,
                        ),
                        DocParagraphLine(yNorm = 0.212f, widthFrac = 0.52f),
                        DocParagraphLine(yNorm = 0.292f, widthFrac = 0.30f, heightNorm = 0.013f, isHeading = true),
                        DocParagraphLine(
                            yNorm = 0.338f,
                            widthFrac = 0.68f,
                            highlightColor = HighlightPink,
                            highlightStartFrac = 0.22f,
                            highlightWidthFrac = 0.52f,
                        ),
                        DocParagraphLine(
                            yNorm = 0.378f,
                            widthFrac = 0.64f,
                            highlightColor = HighlightPink,
                            highlightStartFrac = 0.14f,
                            highlightWidthFrac = 0.45f,
                        ),
                        DocParagraphLine(yNorm = 0.418f, widthFrac = 0.54f),
                        DocParagraphLine(
                            yNorm = 0.505f,
                            widthFrac = 0.42f,
                            heightNorm = 0.013f,
                            isHeading = true,
                            highlightColor = HighlightMint,
                            highlightStartFrac = 0.09f,
                            highlightWidthFrac = 0.36f,
                        ),
                        DocParagraphLine(yNorm = 0.553f, widthFrac = 0.50f),
                        DocParagraphLine(yNorm = 0.593f, widthFrac = 0.45f),
                        DocParagraphLine(yNorm = 0.633f, widthFrac = 0.48f),
                        DocParagraphLine(yNorm = 0.720f, widthFrac = 0.38f, heightNorm = 0.013f, isHeading = true),
                        DocParagraphLine(yNorm = 0.766f, widthFrac = 0.34f, xStartFrac = 0.48f),
                        DocParagraphLine(yNorm = 0.806f, widthFrac = 0.32f, xStartFrac = 0.48f),
                    ),
                    stickyNotes = listOf(
                        StickyNote(
                            id = "note_lavender",
                            x = 0.80f,
                            y = 0.21f,
                            text = "Pastel tone\nonly for soft\nui badges",
                            backgroundColor = NoteLavender,
                            rotationDeg = -2.5f,
                        ),
                        StickyNote(
                            id = "note_butter",
                            x = 0.77f,
                            y = 0.58f,
                            text = "Badge keeps\nsoft warm color\nand borders",
                            backgroundColor = NoteButter,
                            hasArrowFromAbove = true,
                            rotationDeg = 3.0f,
                        ),
                        StickyNote(
                            id = "note_blush",
                            x = 0.23f,
                            y = 0.77f,
                            text = "Example of\nsoft contrast\non cream bg.",
                            backgroundColor = NoteBlush,
                            hasTape = true,
                            rotationDeg = -1.8f,
                        ),
                    ),
                )
                else -> buildTemplatePage(pageNum, pageNum in bookmarks)
            }
        }
        return PdfDocumentState(
            id = "doc_design_notes",
            fileName = "design_notes.pdf",
            pages = pages,
            currentPageIndex = 2,
            recentPdfs = recentPdfs,
        )
    }

    private fun buildTemplatePage(pageNum: Int, isBookmarked: Boolean): PdfPageData {
        val topics = listOf(
            "Cover Overview",
            "Moodboard Grid",
            "Color & Note System",
            "Typography Scale",
            "Sticker Outlines",
            "Filter Recipes",
            "Corner Radii",
            "Icon Weights",
            "Card Spacing",
            "Print Export",
            "Review Notes",
            "Final Checklist",
        )
        val label = topics.getOrElse(pageNum - 1) { "Design Sheet $pageNum" }
        val accentHighlight = when (pageNum % 3) {
            0 -> HighlightMint
            1 -> HighlightYellow
            else -> HighlightPink
        }
        val noteBg = when (pageNum % 3) {
            0 -> NoteBlush
            1 -> NoteButter
            else -> NoteLavender
        }
        return PdfPageData(
            pageNumber = pageNum,
            searchKeywords = "${label.lowercase()} pastel studio notes layout spacing page $pageNum",
            headerLabel = label,
            isBookmarked = isBookmarked,
            hasFoldedCorner = pageNum % 2 == 1,
            hasSignature = pageNum == 12,
            lines = listOf(
                DocParagraphLine(yNorm = 0.10f, widthFrac = 0.44f, heightNorm = 0.015f, isHeading = true),
                DocParagraphLine(yNorm = 0.15f, widthFrac = 0.76f, highlightColor = accentHighlight, highlightStartFrac = 0.12f, highlightWidthFrac = 0.40f),
                DocParagraphLine(yNorm = 0.19f, widthFrac = 0.70f),
                DocParagraphLine(yNorm = 0.23f, widthFrac = 0.62f),
                DocParagraphLine(yNorm = 0.31f, widthFrac = 0.35f, heightNorm = 0.013f, isHeading = true),
                DocParagraphLine(yNorm = 0.36f, widthFrac = 0.74f),
                DocParagraphLine(yNorm = 0.40f, widthFrac = 0.66f, highlightColor = HighlightMint, highlightStartFrac = 0.09f, highlightWidthFrac = 0.36f),
                DocParagraphLine(yNorm = 0.44f, widthFrac = 0.58f),
                DocParagraphLine(yNorm = 0.54f, widthFrac = 0.72f),
                DocParagraphLine(yNorm = 0.58f, widthFrac = 0.64f),
                DocParagraphLine(yNorm = 0.62f, widthFrac = 0.48f),
            ),
            stickyNotes = if (pageNum % 4 == 1) {
                listOf(
                    StickyNote(
                        id = "note_p$pageNum",
                        x = 0.75f,
                        y = 0.74f,
                        text = "$label\nready to review",
                        backgroundColor = noteBg,
                        hasTape = true,
                        rotationDeg = -2f,
                    ),
                )
            } else emptyList(),
        )
    }

    fun initialImageEditorState(): ImageEditorState = ImageEditorState(
        sourceDrawableRes = R.drawable.img_studio_kitten,
        sourceUriString = null,
        activeTool = StudioTool.FILTERS,
        filter = PhotoFilter.WARM_BLUSH,
        cropRatio = CropRatio.SQUARE,
        rotationDegrees = 0f,
        stickers = listOf(
            CanvasSticker(
                id = "st_star",
                kind = StickerKind.SMILE_STAR,
                x = 0.21f,
                y = 0.23f,
                scale = 1.05f,
                rotationDeg = -8f,
            ),
            CanvasSticker(
                id = "st_sweet_day",
                kind = StickerKind.SWEET_DAY,
                x = 0.77f,
                y = 0.23f,
                scale = 1.0f,
                rotationDeg = 4f,
                customText = "Sweet\nDay",
            ),
            CanvasSticker(
                id = "st_daisy",
                kind = StickerKind.DAISY,
                x = 0.17f,
                y = 0.72f,
                scale = 1.02f,
                rotationDeg = -6f,
            ),
            CanvasSticker(
                id = "st_heart_mint",
                kind = StickerKind.HEART_MINT,
                x = 0.79f,
                y = 0.62f,
                scale = 0.90f,
                rotationDeg = -10f,
            ),
            CanvasSticker(
                id = "st_heart_pink",
                kind = StickerKind.HEART_PINK,
                x = 0.87f,
                y = 0.56f,
                scale = 0.76f,
                rotationDeg = 14f,
            ),
            CanvasSticker(
                id = "st_squiggle",
                kind = StickerKind.SQUIGGLE,
                x = 0.74f,
                y = 0.82f,
                scale = 1.05f,
                rotationDeg = -4f,
            ),
        ),
    )
}
